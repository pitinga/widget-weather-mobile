package br.com.pitinga.widgetweather.route

import br.com.pitinga.widgetweather.model.GeoPoint
import br.com.pitinga.widgetweather.model.Municipality
import br.com.pitinga.widgetweather.model.RouteGeometry
import br.com.pitinga.widgetweather.model.RouteGeometrySource
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Fallback road routing provider using public OSRM API (geometries=polyline6).
 * Performs post-route geometric proximity audit against blocked municipalities.
 */
class OsrmRouteProvider(
    private val baseUrl: String = DEFAULT_BASE_URL,
    private val getJson: (String) -> String? = ::defaultHttpGet
) : RouteGeometryProvider {

    override val id: String = "osrm"

    override fun fetchRoute(
        waypoints: List<GeoPoint>,
        blockedCities: List<Municipality>,
        excludeUnpaved: Boolean
    ): Result<RouteGeometry> = runCatching {
        require(waypoints.size >= 2) { "Pelo menos 2 pontos são necessários" }
        val url = buildUrl(waypoints)
        val body = getJson(url)?.takeIf { it.isNotBlank() } ?: error("OSRM indisponível")
        val parsed = parseResponseJson(body)
        val warnings = BlockedProximityAuditor.findNearbyBlockedCities(parsed.coordinates, blockedCities)
        parsed.copy(
            avoidedBlockedCitiesStrictly = warnings.isEmpty(),
            blockedProximityWarnings = warnings
        )
    }

    internal fun buildUrl(waypoints: List<GeoPoint>): String {
        val coordStr = waypoints.joinToString(";") { wp ->
            "%.5f,%.5f".format(Locale.US, wp.longitude, wp.latitude)
        }
        return "$baseUrl/route/v1/driving/$coordStr?overview=full&geometries=polyline6&steps=false"
    }

    internal fun parseResponseJson(jsonBody: String): RouteGeometry {
        val root = JSONObject(jsonBody)
        val code = root.optString("code", "")
        require(code.equals("Ok", ignoreCase = true)) { "OSRM status: $code" }
        val routes = root.getJSONArray("routes")
        require(routes.length() > 0) { "OSRM retornou zero rotas" }
        val route = routes.getJSONObject(0)
        val geometry = route.getString("geometry")
        val coords = PolylineCodec.decode(geometry, precision = 6)
        val distanceKm = route.getDouble("distance") / 1000.0
        val durationMin = (route.getDouble("duration") / 60.0).roundToInt().coerceAtLeast(1)

        return RouteGeometry(
            coordinates = coords,
            distanceKm = distanceKm,
            durationMinutes = durationMin,
            source = RouteGeometrySource.OSRM,
            avoidedBlockedCitiesStrictly = true
        )
    }

    companion object {
        const val DEFAULT_BASE_URL = "https://router.project-osrm.org"

        internal fun defaultHttpGet(urlStr: String): String? = runCatching {
            val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 10_000
                readTimeout = 10_000
                setRequestProperty("User-Agent", "rota-clima-rs/1.1.0-dev")
            }
            try {
                if (conn.responseCode !in 200..299) return null
                BufferedReader(InputStreamReader(conn.inputStream, Charsets.UTF_8)).use { it.readText() }
            } finally {
                conn.disconnect()
            }
        }.getOrNull()
    }
}
