package br.com.pitinga.widgetweather.route

import br.com.pitinga.widgetweather.model.GeoPoint
import br.com.pitinga.widgetweather.model.Municipality
import br.com.pitinga.widgetweather.model.RouteGeometry

/**
 * Pluggable road-geometry provider contract. Implementations must respect fair-use limits
 * and return real road coordinates, distance (km), duration (min), and blocked-city audit info.
 */
interface RouteGeometryProvider {
    val id: String

    fun fetchRoute(
        waypoints: List<GeoPoint>,
        blockedCities: List<Municipality>,
        excludeUnpaved: Boolean = true
    ): Result<RouteGeometry>
}

/**
 * Tries providers in order (e.g., Valhalla -> OSRM -> Haversine offline fallback).
 */
class FallbackChainRouteGeometryProvider(
    private val providers: List<RouteGeometryProvider>
) : RouteGeometryProvider {

    override val id: String = "fallback_chain"

    override fun fetchRoute(
        waypoints: List<GeoPoint>,
        blockedCities: List<Municipality>,
        excludeUnpaved: Boolean
    ): Result<RouteGeometry> {
        var lastError: Throwable? = null
        for (provider in providers) {
            val result = provider.fetchRoute(waypoints, blockedCities, excludeUnpaved)
            if (result.isSuccess) return result
            lastError = result.exceptionOrNull()
        }
        return Result.failure(lastError ?: IllegalStateException("Nenhum provedor de rota disponível"))
    }
}

/**
 * Audits whether a decoded polyline passes close to any blocked municipality center.
 */
internal object BlockedProximityAuditor {
    const val DEFAULT_WARN_RADIUS_KM = 5.0

    fun findNearbyBlockedCities(
        polyline: List<GeoPoint>,
        blockedCities: List<Municipality>,
        radiusKm: Double = DEFAULT_WARN_RADIUS_KM
    ): List<String> {
        if (polyline.size < 2 || blockedCities.isEmpty()) return emptyList()
        val warnings = mutableListOf<String>()
        for (blocked in blockedCities) {
            val center = blocked.toGeoPoint()
            var minDist = Double.MAX_VALUE
            for (i in 0 until polyline.size - 1) {
                val d = GeoMath.pointToSegmentDistanceKm(center, polyline[i], polyline[i + 1])
                if (d < minDist) minDist = d
                if (minDist <= radiusKm) break
            }
            if (minDist <= radiusKm) {
                warnings.add(blocked.name)
            }
        }
        return warnings
    }
}
