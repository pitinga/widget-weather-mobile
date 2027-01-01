package br.com.pitinga.widgetweather.route

import br.com.pitinga.widgetweather.model.GeoPoint
import br.com.pitinga.widgetweather.model.Municipality
import br.com.pitinga.widgetweather.model.RouteGeometrySource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OsrmRouteProviderTest {

    private val poa = GeoPoint(-30.0346, -51.2177)
    private val gramado = GeoPoint(-29.3746, -50.8764)

    @Test
    fun buildUrl_usesLonLatOrderAndPolyline6() {
        val provider = OsrmRouteProvider()
        val url = provider.buildUrl(listOf(poa, gramado))
        assertTrue(url.contains("-51.21770,-30.03460;-50.87640,-29.37460"))
        assertTrue(url.contains("geometries=polyline6"))
    }

    @Test
    fun fetchRoute_flagsBlockedCityNearPolyline() {
        // Encode two points at precision 6 near (3.85, -12.02) -> (-12.02 lon).
        val sampleJson = """
            {
              "code": "Ok",
              "routes": [
                {
                  "geometry": "_p~iF~ps|U_ulLnnqC",
                  "distance": 124500.0,
                  "duration": 7200.0
                }
              ]
            }
        """.trimIndent()
        val nearStart = Municipality(1, "CidadeBloqueada", "RS", 3.855, -12.02)
        val provider = OsrmRouteProvider(getJson = { sampleJson })
        val result = provider.fetchRoute(listOf(poa, gramado), listOf(nearStart))
        assertTrue(result.isSuccess)
        val geom = result.getOrThrow()
        assertEquals(RouteGeometrySource.OSRM, geom.source)
        assertEquals(124.5, geom.distanceKm, 0.01)
        assertEquals(120, geom.durationMinutes)
        assertFalse(geom.avoidedBlockedCitiesStrictly)
        assertTrue(geom.blockedProximityWarnings.contains("CidadeBloqueada"))
    }
}
