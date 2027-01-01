package br.com.pitinga.widgetweather.route

import br.com.pitinga.widgetweather.model.GeoPoint
import br.com.pitinga.widgetweather.model.Municipality
import br.com.pitinga.widgetweather.model.RouteGeometry
import br.com.pitinga.widgetweather.model.RouteGeometrySource
import kotlin.math.roundToInt

/**
 * Always-available offline fallback estimating road distance/duration via Haversine.
 */
class HaversineFallbackRouteProvider : RouteGeometryProvider {

    override val id: String = "haversine_fallback"

    override fun fetchRoute(
        waypoints: List<GeoPoint>,
        blockedCities: List<Municipality>,
        excludeUnpaved: Boolean
    ): Result<RouteGeometry> = runCatching {
        require(waypoints.size >= 2) { "Pelo menos 2 pontos são necessários" }
        var rawKm = 0.0
        for (i in 0 until waypoints.size - 1) {
            rawKm += GeoMath.haversineKm(waypoints[i], waypoints[i + 1])
        }
        val estimatedRoadKm = rawKm * ROAD_FACTOR
        val minutes = ((estimatedRoadKm / AVG_TOURING_KMH) * 60.0).roundToInt().coerceAtLeast(10)
        val warnings = BlockedProximityAuditor.findNearbyBlockedCities(waypoints, blockedCities)
        RouteGeometry(
            coordinates = waypoints,
            distanceKm = estimatedRoadKm,
            durationMinutes = minutes,
            source = RouteGeometrySource.HAVERSINE_FALLBACK,
            avoidedBlockedCitiesStrictly = warnings.isEmpty(),
            blockedProximityWarnings = warnings
        )
    }

    companion object {
        private const val ROAD_FACTOR = 1.28
        private const val AVG_TOURING_KMH = 58.0
    }
}
