package br.com.pitinga.widgetweather.route

import br.com.pitinga.widgetweather.model.GeoPoint
import br.com.pitinga.widgetweather.model.Municipality
import br.com.pitinga.widgetweather.model.RouteGeometry
import br.com.pitinga.widgetweather.model.RouteGeometrySource
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.roundToInt

/**
 * Primary road routing provider using the community FOSSGIS Valhalla instance.
 * Supports `motorcycle` costing, `exclude_unpaved`, and native `exclude_locations`/`exclude_polygons`.
 * Strictly enforces >= 1.15s spacing between calls to honor public fair-use limits.
 */
class ValhallaRouteProvider(
    private val endpointUrl: String = DEFAULT_ENDPOINT,
    private val minIntervalMs: Long = 1_150L,
    private val clockMs: () -> Long = { System.currentTimeMillis() },
    private val sleeper: (Long) -> Unit = { ms -> runCatching { Thread.sleep(ms) } },
    private val postJson: (url: String, body: String) -> Pair<Int, String?> = ::defaultHttpPost
) : RouteGeometryProvider {

    override val id: String = "valhalla"

    override fun fetchRoute(
        waypoints: List<GeoPoint>,
        blockedCities: List<Municipality>,
        excludeUnpaved: Boolean
    ): Result<RouteGeometry> = runCatching {
        require(waypoints.size >= 2) { "Pelo menos 2 pontos são necessários" }

        val strictPayload = buildRequestJson(waypoints, blockedCities, excludeUnpaved, includeExclusions = true)
        val (strictCode, strictBody) = throttledPost(strictPayload)

        if (strictCode in 200..299 && !strictBody.isNullOrBlank()) {
            val parsed = parseResponseJson(strictBody)
            val warnings = BlockedProximityAuditor.findNearbyBlockedCities(parsed.coordinates, blockedCities)
            return@runCatching parsed.copy(
                avoidedBlockedCitiesStrictly = warnings.isEmpty(),
                blockedProximityWarnings = warnings
            )
        }

        // Review Focus #4: if a blocked city sits on the only highway bottleneck (HTTP 400/422),
        // retry once without hard exclusions and report exact cities the route still passes near.
        if (blockedCities.isNotEmpty() && strictCode in listOf(400, 422)) {
            val relaxedPayload = buildRequestJson(waypoints, emptyList(), excludeUnpaved, includeExclusions = false)
            val (relaxedCode, relaxedBody) = throttledPost(relaxedPayload)
            if (relaxedCode in 200..299 && !relaxedBody.isNullOrBlank()) {
                val parsed = parseResponseJson(relaxedBody)
                val warnings = BlockedProximityAuditor.findNearbyBlockedCities(parsed.coordinates, blockedCities)
                return@runCatching parsed.copy(
                    avoidedBlockedCitiesStrictly = false,
                    blockedProximityWarnings = warnings.ifEmpty { blockedCities.map { it.name } }
                )
            }
            error("Valhalla indisponível após tentativa sem exclusão (HTTP $relaxedCode)")
        }

        error("Falha Valhalla (HTTP $strictCode)")
    }

    internal fun buildRequestJson(
        waypoints: List<GeoPoint>,
        blockedCities: List<Municipality>,
        excludeUnpaved: Boolean,
        includeExclusions: Boolean
    ): String {
        val locationsArr = JSONArray()
        for (idx in waypoints.indices) {
            val wp = waypoints[idx]
            locationsArr.put(
                JSONObject()
                    .put("lat", wp.latitude)
                    .put("lon", wp.longitude)
                    .put("type", "break")
            )
        }

        val motorcycleOpts = JSONObject()
            .put("exclude_unpaved", if (excludeUnpaved) 1 else 0)
        val costingOptions = JSONObject()
            .put("motorcycle", motorcycleOpts)

        val root = JSONObject()
            .put("locations", locationsArr)
            .put("costing", "motorcycle")
            .put("costing_options", costingOptions)
            .put("directions_type", "none")
            .put("units", "kilometers")

        if (includeExclusions && blockedCities.isNotEmpty()) {
            val limitedBlocked = blockedCities.take(MAX_EXCLUDE_POLYGONS)
            val excludeLocs = JSONArray()
            val excludePolys = JSONArray()
            for (city in limitedBlocked) {
                excludeLocs.put(
                    JSONObject()
                        .put("lat", city.latitude)
                        .put("lon", city.longitude)
                )
                val ring = GeoMath.circlePolygonLonLat(city.toGeoPoint(), radiusKm = 2.5, vertices = 8)
                val ringArr = JSONArray()
                for ((lon, lat) in ring) {
                    ringArr.put(JSONArray().put(lon).put(lat))
                }
                excludePolys.put(ringArr)
            }
            root.put("exclude_locations", excludeLocs)
            root.put("exclude_polygons", excludePolys)
        }
        return root.toString()
    }

    internal fun parseResponseJson(jsonBody: String): RouteGeometry {
        val root = JSONObject(jsonBody)
        val trip = root.getJSONObject("trip")
        val legs = trip.getJSONArray("legs")
        val coords = mutableListOf<GeoPoint>()
        for (i in 0 until legs.length()) {
            val shape = legs.getJSONObject(i).getString("shape")
            val legPoints = PolylineCodec.decode(shape, precision = 6)
            if (coords.isNotEmpty() && legPoints.isNotEmpty() && coords.last() == legPoints.first()) {
                coords.addAll(legPoints.drop(1))
            } else {
                coords.addAll(legPoints)
            }
        }
        val summary = trip.getJSONObject("summary")
        val lengthKm = summary.getDouble("length")
        val timeSeconds = summary.getDouble("time")
        val minutes = (timeSeconds / 60.0).roundToInt().coerceAtLeast(1)

        return RouteGeometry(
            coordinates = coords,
            distanceKm = lengthKm,
            durationMinutes = minutes,
            source = RouteGeometrySource.VALHALLA,
            avoidedBlockedCitiesStrictly = true
        )
    }

    private fun throttledPost(body: String): Pair<Int, String?> {
        synchronized(throttleLock) {
            val now = clockMs()
            val elapsed = now - lastRequestAtMs
            if (lastRequestAtMs > 0L && elapsed < minIntervalMs) {
                sleeper(minIntervalMs - elapsed)
            }
            lastRequestAtMs = clockMs()
        }
        return postJson(endpointUrl, body)
    }

    companion object {
        const val DEFAULT_ENDPOINT = "https://valhalla1.openstreetmap.de/route"
        private const val MAX_EXCLUDE_POLYGONS = 6
        private val throttleLock = Any()
        @Volatile
        private var lastRequestAtMs: Long = 0L

        internal fun defaultHttpPost(urlStr: String, jsonBody: String): Pair<Int, String?> = runCatching {
            val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                connectTimeout = 12_000
                readTimeout = 12_000
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                setRequestProperty("User-Agent", "rota-clima-rs/1.1.0-dev")
                setRequestProperty("X-Client-Id", "rota-clima-android")
            }
            try {
                OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { writer ->
                    writer.write(jsonBody)
                    writer.flush()
                }
                val code = conn.responseCode
                val stream = if (code in 200..299) conn.inputStream else conn.errorStream
                val text = stream?.let { BufferedReader(InputStreamReader(it, Charsets.UTF_8)).use { r -> r.readText() } }
                code to text
            } finally {
                conn.disconnect()
            }
        }.getOrElse { -1 to null }
    }
}
