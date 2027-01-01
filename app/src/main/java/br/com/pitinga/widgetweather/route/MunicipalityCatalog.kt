package br.com.pitinga.widgetweather.route

import br.com.pitinga.widgetweather.model.City
import br.com.pitinga.widgetweather.model.GeoPoint
import br.com.pitinga.widgetweather.model.Municipality
import br.com.pitinga.widgetweather.model.RouteConfig
import java.text.Normalizer

/**
 * Offline Brazilian municipality catalog (IBGE dataset) with accent-insensitive search
 * and deterministic spatial sampling to cap regional weather queries safely.
 */
object MunicipalityCatalog {

    private val COMBINING_MARKS = Regex("\\p{M}+")

    fun parseCsv(csvContent: String): List<Municipality> {
        val cleaned = csvContent.removePrefix("\uFEFF")
        val result = ArrayList<Municipality>(5600)
        val lines = cleaned.lineSequence()
        for ((index, rawLine) in lines.withIndex()) {
            val line = rawLine.trim()
            if (line.isEmpty()) continue
            if (index == 0 && line.startsWith("ibge_id", ignoreCase = true)) continue
            val cols = splitCsvLine(line)
            if (cols.size < 5) continue
            val ibgeId = cols[0].toIntOrNull() ?: continue
            val name = cols[1].trim()
            val uf = cols[2].trim().uppercase()
            val lat = cols[3].toDoubleOrNull() ?: continue
            val lon = cols[4].toDoubleOrNull() ?: continue
            result.add(
                Municipality(
                    ibgeId = ibgeId,
                    name = name,
                    uf = uf,
                    latitude = lat,
                    longitude = lon
                )
            )
        }
        return result
    }

    fun normalize(text: String): String =
        Normalizer.normalize(text.trim(), Normalizer.Form.NFD)
            .replace(COMBINING_MARKS, "")
            .lowercase()

    fun search(
        all: List<Municipality>,
        query: String,
        limit: Int = 30
    ): List<Municipality> {
        val normQuery = normalize(query)
        if (normQuery.isEmpty()) return all.take(limit)

        val tokens = normQuery.split(Regex("\\s+")).filter { it.isNotEmpty() }
        val prefixMatches = mutableListOf<Municipality>()
        val containsMatches = mutableListOf<Municipality>()

        for (m in all) {
            val normName = normalize(m.name)
            val normCombined = "$normName ${m.uf.lowercase()}"
            if (tokens.all { tok -> normCombined.contains(tok) }) {
                if (normName.startsWith(tokens.first())) {
                    prefixMatches.add(m)
                } else {
                    containsMatches.add(m)
                }
            }
        }
        return (prefixMatches + containsMatches).take(limit)
    }

    fun findByNameAndUf(all: List<Municipality>, name: String, uf: String): Municipality? {
        val targetName = normalize(name)
        val targetUf = uf.trim().uppercase()
        return all.firstOrNull { normalize(it.name) == targetName && it.uf.equals(targetUf, ignoreCase = true) }
    }

    fun findNearest(all: List<Municipality>, point: GeoPoint, maxDistanceKm: Double = 25.0): Municipality? {
        var best: Municipality? = null
        var bestDist = Double.MAX_VALUE
        for (m in all) {
            val d = GeoMath.haversineKm(point, m.toGeoPoint())
            if (d < bestDist && d <= maxDistanceKm) {
                bestDist = d
                best = m
            }
        }
        return best
    }

    /**
     * Returns `(regionPolygon, selectedCandidates)` for weather scoring.
     * Always includes `origin` and `destination`, excludes `blockedIbgeIds` from
     * intermediates, and applies deterministic farthest-point spatial sampling
     * when the region holds more than [maxCandidates] municipalities.
     */
    fun selectCandidatesInRegion(
        all: List<Municipality>,
        config: RouteConfig,
        savedCities: List<City> = emptyList(),
        maxCandidates: Int = 35
    ): Pair<List<GeoPoint>, List<Municipality>> {
        val polygon = GeoMath.buildRegionPolygon(
            config.regionAnchors.map { it.toGeoPoint() }.ifEmpty {
                listOf(config.origin.toGeoPoint(), config.destination.toGeoPoint())
            }
        )
        val favoriteMatches = mapSavedCitiesToMunicipalities(all, savedCities)
        val favoriteIds = favoriteMatches.map { it.ibgeId }.toSet()

        val rawPool = if (config.useOnlySavedCities && favoriteMatches.isNotEmpty()) {
            favoriteMatches
        } else {
            all
        }

        val inRegion = rawPool.filter { m ->
            GeoMath.isPointInPolygonOrBuffer(m.toGeoPoint(), polygon, config.criteria.regionBufferKm)
        }.map { m ->
            val savedMatch = favoriteMatches.firstOrNull { it.ibgeId == m.ibgeId }
            if (savedMatch != null && savedMatch.cptecId != 0) m.copy(cptecId = savedMatch.cptecId) else m
        }

        val eligibleIntermediates = inRegion.filter { m ->
            m.ibgeId !in config.blockedIbgeIds &&
                m.ibgeId != config.origin.ibgeId &&
                m.ibgeId != config.destination.ibgeId
        }

        val selected = linkedMapOf<Int, Municipality>()
        selected[config.origin.ibgeId] = config.origin
        selected[config.destination.ibgeId] = config.destination

        // Keep user favorites inside the region first.
        for (fav in eligibleIntermediates.filter { it.ibgeId in favoriteIds }) {
            if (selected.size >= maxCandidates) break
            selected[fav.ibgeId] = fav
        }

        // Also keep anchor cities if not blocked.
        for (anchor in config.regionAnchors) {
            if (selected.size >= maxCandidates) break
            if (anchor.ibgeId !in config.blockedIbgeIds && anchor.ibgeId !in selected) {
                selected[anchor.ibgeId] = anchor
            }
        }

        val remaining = eligibleIntermediates.filter { it.ibgeId !in selected }
        if (selected.size + remaining.size <= maxCandidates) {
            remaining.forEach { selected[it.ibgeId] = it }
        } else {
            val pool = remaining.toMutableList()
            while (selected.size < maxCandidates && pool.isNotEmpty()) {
                val chosenPoints = selected.values.map { it.toGeoPoint() }
                var bestIdx = 0
                var bestMinDist = -1.0
                for (i in pool.indices) {
                    val p = pool[i].toGeoPoint()
                    val minDist = chosenPoints.minOf { cp -> GeoMath.haversineKm(p, cp) }
                    if (minDist > bestMinDist ||
                        (minDist == bestMinDist && pool[i].ibgeId < pool[bestIdx].ibgeId)
                    ) {
                        bestMinDist = minDist
                        bestIdx = i
                    }
                }
                val picked = pool.removeAt(bestIdx)
                selected[picked.ibgeId] = picked
            }
        }

        return polygon to selected.values.toList()
    }

    private fun mapSavedCitiesToMunicipalities(
        all: List<Municipality>,
        savedCities: List<City>
    ): List<Municipality> {
        val mapped = mutableListOf<Municipality>()
        for (city in savedCities) {
            val normCity = normalize(city.name)
            val match = all.filter { normalize(it.name) == normCity }
                .minByOrNull { GeoMath.haversineKm(GeoPoint(city.latitude, city.longitude), it.toGeoPoint()) }
                ?: findNearest(all, GeoPoint(city.latitude, city.longitude), maxDistanceKm = 18.0)
            if (match != null) {
                mapped.add(match.copy(cptecId = city.cptecId))
            }
        }
        return mapped.distinctBy { it.ibgeId }
    }

    private fun splitCsvLine(line: String): List<String> {
        val fields = mutableListOf<String>()
        val sb = StringBuilder()
        var inQuotes = false
        for (ch in line) {
            when {
                ch == '"' -> inQuotes = !inQuotes
                ch == ',' && !inQuotes -> {
                    fields.add(sb.toString())
                    sb.clear()
                }
                else -> sb.append(ch)
            }
        }
        fields.add(sb.toString())
        return fields
    }
}
