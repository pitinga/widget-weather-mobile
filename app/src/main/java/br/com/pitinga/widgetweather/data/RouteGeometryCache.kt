package br.com.pitinga.widgetweather.data

import android.content.Context
import br.com.pitinga.widgetweather.model.GeoPoint
import br.com.pitinga.widgetweather.model.Municipality
import br.com.pitinga.widgetweather.model.RouteGeometry
import br.com.pitinga.widgetweather.model.RouteGeometrySource
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest
import java.util.Locale

/**
 * 7-day disk cache for real road geometries (Valhalla/OSRM) to protect community routing servers
 * and keep route switches instantaneous.
 */
class RouteGeometryCache(
    context: Context,
    private val ttlMillis: Long = DEFAULT_TTL_MS,
    private val maxEntries: Int = MAX_ENTRIES
) {
    private val cacheDir = File(context.cacheDir, CACHE_DIR_NAME).apply { mkdirs() }

    fun get(
        waypoints: List<GeoPoint>,
        blockedCities: List<Municipality>,
        excludeUnpaved: Boolean
    ): RouteGeometry? = runCatching {
        val file = File(cacheDir, "${buildKey(waypoints, blockedCities, excludeUnpaved)}.json")
        if (!file.exists()) return null
        val root = JSONObject(file.readText(Charsets.UTF_8))
        val savedAt = root.optLong("savedAtMillis", 0L)
        if (System.currentTimeMillis() - savedAt > ttlMillis) {
            file.delete()
            return null
        }
        val coordsArr = root.getJSONArray("coordinates")
        val coords = (0 until coordsArr.length()).map { i ->
            val p = coordsArr.getJSONArray(i)
            GeoPoint(p.getDouble(0), p.getDouble(1))
        }
        val warningsArr = root.optJSONArray("warnings") ?: JSONArray()
        val warnings = (0 until warningsArr.length()).map { warningsArr.getString(it) }
        val source = runCatching {
            RouteGeometrySource.valueOf(root.getString("source"))
        }.getOrDefault(RouteGeometrySource.VALHALLA)

        // Touch mtime so eviction removes least recently used entries.
        file.setLastModified(System.currentTimeMillis())
        RouteGeometry(
            coordinates = coords,
            distanceKm = root.getDouble("distanceKm"),
            durationMinutes = root.getInt("durationMinutes"),
            source = source,
            avoidedBlockedCitiesStrictly = root.optBoolean("avoidedBlockedCitiesStrictly", true),
            blockedProximityWarnings = warnings
        )
    }.getOrNull()

    fun put(
        waypoints: List<GeoPoint>,
        blockedCities: List<Municipality>,
        excludeUnpaved: Boolean,
        geometry: RouteGeometry
    ) {
        // Never cache offline fallback lines so the app retries real routing once online.
        if (geometry.source == RouteGeometrySource.HAVERSINE_FALLBACK) return
        runCatching {
            val coordsArr = JSONArray()
            geometry.coordinates.forEach { p ->
                coordsArr.put(JSONArray().put(p.latitude).put(p.longitude))
            }
            val warningsArr = JSONArray()
            geometry.blockedProximityWarnings.forEach { warningsArr.put(it) }

            val obj = JSONObject()
                .put("savedAtMillis", System.currentTimeMillis())
                .put("distanceKm", geometry.distanceKm)
                .put("durationMinutes", geometry.durationMinutes)
                .put("source", geometry.source.name)
                .put("avoidedBlockedCitiesStrictly", geometry.avoidedBlockedCitiesStrictly)
                .put("warnings", warningsArr)
                .put("coordinates", coordsArr)

            val key = buildKey(waypoints, blockedCities, excludeUnpaved)
            File(cacheDir, "$key.json").writeText(obj.toString(), Charsets.UTF_8)
            evictIfNeeded()
        }
    }

    private fun evictIfNeeded() {
        val files = cacheDir.listFiles { f -> f.isFile && f.name.endsWith(".json") } ?: return
        if (files.size <= maxEntries) return
        val sorted = files.sortedBy { it.lastModified() }
        val toRemove = sorted.size - maxEntries
        for (i in 0 until toRemove) {
            sorted[i].delete()
        }
    }

    private fun buildKey(
        waypoints: List<GeoPoint>,
        blockedCities: List<Municipality>,
        excludeUnpaved: Boolean
    ): String {
        val wpKey = waypoints.joinToString(";") {
            "%.4f,%.4f".format(Locale.US, it.latitude, it.longitude)
        }
        val blkKey = blockedCities.map { it.ibgeId }.sorted().joinToString(",")
        val raw = "v1|unpaved=$excludeUnpaved|wp=$wpKey|blk=$blkKey"
        val digest = MessageDigest.getInstance("SHA-256").digest(raw.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }.take(32)
    }

    companion object {
        private const val CACHE_DIR_NAME = "route_geometry_cache"
        private const val DEFAULT_TTL_MS = 7L * 24L * 60L * 60L * 1000L
        private const val MAX_ENTRIES = 50
    }
}
