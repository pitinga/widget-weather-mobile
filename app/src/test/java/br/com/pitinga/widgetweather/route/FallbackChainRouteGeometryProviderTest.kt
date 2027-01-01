package br.com.pitinga.widgetweather.route

import br.com.pitinga.widgetweather.model.GeoPoint
import br.com.pitinga.widgetweather.model.Municipality
import br.com.pitinga.widgetweather.model.RouteGeometry
import br.com.pitinga.widgetweather.model.RouteGeometrySource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FallbackChainRouteGeometryProviderTest {

    private val waypoints = listOf(GeoPoint(-30.0346, -51.2177), GeoPoint(-29.3746, -50.8764))

    private fun failing(id: String) = object : RouteGeometryProvider {
        override val id: String = id
        override fun fetchRoute(
            waypoints: List<GeoPoint>,
            blockedCities: List<Municipality>,
            excludeUnpaved: Boolean
        ): Result<RouteGeometry> = Result.failure(RuntimeException("$id down"))
    }

    private fun succeeding(id: String, source: RouteGeometrySource) = object : RouteGeometryProvider {
        override val id: String = id
        override fun fetchRoute(
            waypoints: List<GeoPoint>,
            blockedCities: List<Municipality>,
            excludeUnpaved: Boolean
        ): Result<RouteGeometry> = Result.success(
            RouteGeometry(waypoints, distanceKm = 100.0, durationMinutes = 90, source = source, avoidedBlockedCitiesStrictly = true)
        )
    }

    @Test
    fun chain_fallsBackFromValhallaToOsrm() {
        val chain = FallbackChainRouteGeometryProvider(
            listOf(failing("valhalla"), succeeding("osrm", RouteGeometrySource.OSRM), HaversineFallbackRouteProvider())
        )
        val result = chain.fetchRoute(waypoints, emptyList())
        assertTrue(result.isSuccess)
        assertEquals(RouteGeometrySource.OSRM, result.getOrThrow().source)
    }

    @Test
    fun chain_fallsBackToHaversineWhenAllNetworkProvidersFail() {
        val chain = FallbackChainRouteGeometryProvider(
            listOf(failing("valhalla"), failing("osrm"), HaversineFallbackRouteProvider())
        )
        val result = chain.fetchRoute(waypoints, emptyList())
        assertTrue(result.isSuccess)
        assertEquals(RouteGeometrySource.HAVERSINE_FALLBACK, result.getOrThrow().source)
        assertTrue(result.getOrThrow().distanceKm > 90.0)
    }
}
