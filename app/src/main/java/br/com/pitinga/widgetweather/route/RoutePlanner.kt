package br.com.pitinga.widgetweather.route

import br.com.pitinga.widgetweather.model.CityDayWeather
import br.com.pitinga.widgetweather.model.DayRouteBundle
import br.com.pitinga.widgetweather.model.GeoPoint
import br.com.pitinga.widgetweather.model.PlannedRoute
import br.com.pitinga.widgetweather.model.RouteConfig
import br.com.pitinga.widgetweather.model.RouteGeometry
import br.com.pitinga.widgetweather.model.RouteGeometrySource
import br.com.pitinga.widgetweather.model.RouteStrategy
import br.com.pitinga.widgetweather.model.ScoredCity
import kotlin.math.atan2
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Pure JVM deterministic route planner supporting round-trip loops (2-opt closed)
 * and point-to-point trips (2-opt open), generating up to 3 distinct strategy options per day.
 */
object RoutePlanner {

    private const val ROAD_FACTOR = 1.28
    private const val AVG_TOURING_KMH = 58.0

    fun planForDay(
        config: RouteConfig,
        isoDate: String,
        dayLabel: String,
        candidatesWeather: List<CityDayWeather>
    ): List<PlannedRoute> {
        val byIbge = candidatesWeather.associateBy { it.municipality.ibgeId }
        val originWeather = byIbge[config.origin.ibgeId] ?: return emptyList()
        val destWeather = byIbge[config.destination.ibgeId] ?: originWeather

        val intermediatePool = candidatesWeather.filter { w ->
            val id = w.municipality.ibgeId
            id !in config.blockedIbgeIds &&
                id != config.origin.ibgeId &&
                id != config.destination.ibgeId
        }

        val usedStopSets = mutableSetOf<List<Int>>()
        val routes = mutableListOf<PlannedRoute>()

        for (strategy in listOf(
            RouteStrategy.RECOMMENDED,
            RouteStrategy.DRIEST,
            RouteStrategy.COOLEST_SHORT
        )) {
            val scored = intermediatePool
                .map { RouteWeatherScorer.scoreCity(it, config.criteria, strategy) }
                .sortedWith(compareByDescending<ScoredCity> { it.totalScore }.thenBy { it.weather.municipality.ibgeId })

            val minIntermediateNeeded = max(1, config.criteria.minStops - if (config.isRoundTrip) 1 else 2)
            val (filteredPool, relaxedWarning) = applyProgressiveRelaxation(
                scored = scored,
                config = config,
                minNeeded = minIntermediateNeeded
            )

            val desiredTotalStops = when (strategy) {
                RouteStrategy.COOLEST_SHORT -> max(config.criteria.minStops, min(5, config.criteria.maxStops))
                else -> min(config.criteria.maxStops, max(config.criteria.minStops, 6))
            }
            val desiredIntermediates = max(0, desiredTotalStops - if (config.isRoundTrip) 1 else 2)

            val chosenIntermediates = chooseStops(
                ranked = filteredPool,
                desiredCount = desiredIntermediates,
                origin = config.origin.toGeoPoint(),
                destination = config.destination.toGeoPoint(),
                isRoundTrip = config.isRoundTrip,
                targetMaxKm = config.criteria.targetMaxKm,
                strategy = strategy,
                avoidSignature = if (routes.isNotEmpty()) usedStopSets else emptySet()
            )

            val orderedStops = if (config.isRoundTrip) {
                orderRoundTripLoop(originWeather, chosenIntermediates)
            } else {
                orderOpenPath(originWeather, chosenIntermediates, destWeather)
            }

            val signature = orderedStops.map { it.municipality.ibgeId }
            if (routes.isNotEmpty() && !usedStopSets.add(signature)) {
                continue
            }
            usedStopSets.add(signature)

            val waypoints = if (config.isRoundTrip && orderedStops.size >= 2) {
                orderedStops.map { it.municipality.toGeoPoint() } + orderedStops.first().municipality.toGeoPoint()
            } else {
                orderedStops.map { it.municipality.toGeoPoint() }
            }
            val rawDistKm = pathDistanceKm(waypoints)
            val estRoadKm = rawDistKm * ROAD_FACTOR
            val estMinutes = ((estRoadKm / AVG_TOURING_KMH) * 60.0).roundToInt().coerceAtLeast(15)

            val stopScores = orderedStops.map { RouteWeatherScorer.scoreCity(it, config.criteria, strategy).totalScore }
            val avgScore = if (stopScores.isNotEmpty()) stopScores.average() else 0.0
            val avgMaxTemp = orderedStops.map { it.forecast.maxTemp }.average()
            val maxRain = orderedStops.maxOfOrNull { RouteWeatherScorer.peakRainProbability(it.forecast) } ?: 0

            val geometry = RouteGeometry(
                coordinates = waypoints,
                distanceKm = estRoadKm,
                durationMinutes = estMinutes,
                source = RouteGeometrySource.HAVERSINE_FALLBACK,
                avoidedBlockedCitiesStrictly = true
            )
            val summary = RouteSummaryFormatter.formatSummary(dayLabel, orderedStops, avgMaxTemp, maxRain)

            routes.add(
                PlannedRoute(
                    strategy = strategy,
                    isoDate = isoDate,
                    dayLabel = dayLabel,
                    stops = orderedStops,
                    geometry = geometry,
                    averageScore = avgScore,
                    averageMaxTempC = avgMaxTemp,
                    maxRainPct = maxRain,
                    summaryText = summary,
                    relaxedWeatherWarning = relaxedWarning
                )
            )
        }
        return routes
    }

    fun pickBestWindow(bundles: List<DayRouteBundle>): List<DayRouteBundle> {
        if (bundles.isEmpty()) return emptyList()
        val bestIdx = bundles.indices.maxByOrNull { bundles[it].bestScore } ?: 0
        return bundles.mapIndexed { idx, bundle ->
            bundle.copy(isBestWindow = idx == bestIdx)
        }
    }

    private fun applyProgressiveRelaxation(
        scored: List<ScoredCity>,
        config: RouteConfig,
        minNeeded: Int
    ): Pair<List<ScoredCity>, String?> {
        if (scored.isEmpty()) return emptyList<ScoredCity>() to null
        val strict = scored.filter { it.passedStrictFilters }
        if (strict.size >= minNeeded || strict.size == scored.size) {
            return strict to null
        }

        val relaxed = scored.filter { sc ->
            val peakRain = RouteWeatherScorer.peakRainProbability(sc.weather.forecast)
            peakRain <= 65 && sc.weather.forecast.maxTemp <= config.criteria.idealMaxTempC + 8
        }
        if (relaxed.size >= minNeeded || relaxed.size == scored.size) {
            return relaxed to "Poucas cidades no limite estrito — critérios flexibilizados para montar a melhor rota."
        }
        return scored to "Previsão desfavorável na região — exibindo a opção menos chuvosa e mais amena disponível."
    }

    private fun chooseStops(
        ranked: List<ScoredCity>,
        desiredCount: Int,
        origin: GeoPoint,
        destination: GeoPoint,
        isRoundTrip: Boolean,
        targetMaxKm: Int,
        strategy: RouteStrategy,
        avoidSignature: Set<List<Int>>
    ): List<CityDayWeather> {
        if (ranked.isEmpty() || desiredCount <= 0) return emptyList()

        // Slight offset on secondary strategies when plenty of good options exist to encourage diversity.
        val workingPool = if (strategy != RouteStrategy.RECOMMENDED && ranked.size > desiredCount + 1) {
            val shifted = ranked.drop(1) + ranked.take(1)
            shifted
        } else {
            ranked
        }

        val picked = mutableListOf<CityDayWeather>()
        for (candidate in workingPool) {
            if (picked.size >= desiredCount) break
            val point = candidate.weather.municipality.toGeoPoint()
            val tooCloseToExisting = picked.any {
                GeoMath.haversineKm(it.municipality.toGeoPoint(), point) < 7.0
            }
            if (tooCloseToExisting && workingPool.size > desiredCount + 2) continue

            // Respect rough distance envelope once we already have at least 2 intermediate stops.
            if (picked.size >= 2) {
                val tentative = picked + candidate.weather
                val roughPoints = if (isRoundTrip) {
                    listOf(origin) + tentative.map { it.municipality.toGeoPoint() } + origin
                } else {
                    listOf(origin) + tentative.map { it.municipality.toGeoPoint() } + destination
                }
                if (pathDistanceKm(roughPoints) * ROAD_FACTOR > targetMaxKm * 1.35) {
                    continue
                }
            }
            picked.add(candidate.weather)
        }

        // If diversity filter still yielded the exact same set as a previous strategy, swap the last stop.
        if (avoidSignature.isNotEmpty() && workingPool.size > picked.size && picked.isNotEmpty()) {
            val pickedIds = picked.map { it.municipality.ibgeId }.toSet()
            if (avoidSignature.any { sig -> pickedIds.all { it in sig } && sig.size - (if (isRoundTrip) 1 else 2) == pickedIds.size }) {
                val alt = workingPool.firstOrNull { it.weather.municipality.ibgeId !in pickedIds }?.weather
                if (alt != null) {
                    picked[picked.lastIndex] = alt
                }
            }
        }
        return picked
    }

    internal fun orderRoundTripLoop(
        origin: CityDayWeather,
        intermediates: List<CityDayWeather>
    ): List<CityDayWeather> {
        if (intermediates.size <= 2) return listOf(origin) + intermediates

        val allPoints = listOf(origin) + intermediates
        val avgLat = allPoints.map { it.municipality.latitude }.average()
        val avgLon = allPoints.map { it.municipality.longitude }.average()

        // Polar angle sort around centroid prevents bow-tie crossings right from initialization.
        val sortedLoop = allPoints.sortedBy {
            atan2(it.municipality.latitude - avgLat, it.municipality.longitude - avgLon)
        }.toMutableList()

        // Rotate so origin is index 0.
        val originIdx = sortedLoop.indexOfFirst { it.municipality.ibgeId == origin.municipality.ibgeId }
        val rotated = (sortedLoop.drop(originIdx) + sortedLoop.take(originIdx)).toMutableList()

        // Closed-loop 2-opt refinement keeping index 0 fixed at origin.
        var improved = true
        var iterations = 0
        while (improved && iterations < 50) {
            improved = false
            iterations++
            for (i in 1 until rotated.size - 1) {
                for (j in i + 1 until rotated.size) {
                    val a = rotated[i - 1].municipality.toGeoPoint()
                    val b = rotated[i].municipality.toGeoPoint()
                    val c = rotated[j].municipality.toGeoPoint()
                    val d = rotated[(j + 1) % rotated.size].municipality.toGeoPoint()
                    val before = GeoMath.haversineKm(a, b) + GeoMath.haversineKm(c, d)
                    val after = GeoMath.haversineKm(a, c) + GeoMath.haversineKm(b, d)
                    if (after + 1e-4 < before) {
                        reverseSublist(rotated, i, j)
                        improved = true
                    }
                }
            }
        }
        return rotated
    }

    internal fun orderOpenPath(
        origin: CityDayWeather,
        intermediates: List<CityDayWeather>,
        destination: CityDayWeather
    ): List<CityDayWeather> {
        if (intermediates.isEmpty()) {
            return if (origin.municipality.ibgeId == destination.municipality.ibgeId) {
                listOf(origin)
            } else {
                listOf(origin, destination)
            }
        }

        // Cheapest insertion between origin and destination.
        val route = mutableListOf(origin, destination)
        for (stop in intermediates) {
            val sp = stop.municipality.toGeoPoint()
            var bestPos = 1
            var bestDelta = Double.MAX_VALUE
            for (pos in 1 until route.size) {
                val a = route[pos - 1].municipality.toGeoPoint()
                val b = route[pos].municipality.toGeoPoint()
                val delta = GeoMath.haversineKm(a, sp) + GeoMath.haversineKm(sp, b) - GeoMath.haversineKm(a, b)
                if (delta < bestDelta) {
                    bestDelta = delta
                    bestPos = pos
                }
            }
            route.add(bestPos, stop)
        }

        // Open-path 2-opt keeping origin (0) and destination (lastIndex) fixed.
        var improved = true
        var iterations = 0
        while (improved && iterations < 50) {
            improved = false
            iterations++
            for (i in 1 until route.size - 2) {
                for (j in i + 1 until route.size - 1) {
                    val a = route[i - 1].municipality.toGeoPoint()
                    val b = route[i].municipality.toGeoPoint()
                    val c = route[j].municipality.toGeoPoint()
                    val d = route[j + 1].municipality.toGeoPoint()
                    val before = GeoMath.haversineKm(a, b) + GeoMath.haversineKm(c, d)
                    val after = GeoMath.haversineKm(a, c) + GeoMath.haversineKm(b, d)
                    if (after + 1e-4 < before) {
                        reverseSublist(route, i, j)
                        improved = true
                    }
                }
            }
        }
        return route
    }

    private fun reverseSublist(list: MutableList<CityDayWeather>, start: Int, end: Int) {
        var l = start
        var r = end
        while (l < r) {
            val tmp = list[l]
            list[l] = list[r]
            list[r] = tmp
            l++
            r--
        }
    }

    private fun pathDistanceKm(points: List<GeoPoint>): Double {
        if (points.size < 2) return 0.0
        var sum = 0.0
        for (i in 0 until points.size - 1) {
            sum += GeoMath.haversineKm(points[i], points[i + 1])
        }
        return sum
    }
}
