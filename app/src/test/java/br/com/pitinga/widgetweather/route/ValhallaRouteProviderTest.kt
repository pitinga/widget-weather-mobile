package br.com.pitinga.widgetweather.route

import br.com.pitinga.widgetweather.model.GeoPoint
import br.com.pitinga.widgetweather.model.Municipality
import br.com.pitinga.widgetweather.model.RouteGeometrySource
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ValhallaRouteProviderTest {

    private val poa = GeoPoint(-30.0346, -51.2177)
    private val gramado = GeoPoint(-29.3746, -50.8764)
    private val blocked = Municipality(4309209, "Gravataí", "RS", -29.9422, -50.9928)

    private val sampleValhallaResponse = """
        {
          "trip": {
            "legs": [
              { "shape": "_p~iF~ps|U_ulLnnqC" }
            ],
            "summary": {
              "length": 115.4,
              "time": 6300.0
            }
          }
        }
    """.trimIndent()

    @Test
    fun buildRequestJson_usesMotorcycleCostingAndLonLatExclusionPolygons() {
        val provider = ValhallaRouteProvider(minIntervalMs = 0L)
        val json = JSONObject(
            provider.buildRequestJson(
                waypoints = listOf(poa, gramado, poa),
                blockedCities = listOf(blocked),
                excludeUnpaved = true,
                includeExclusions = true
            )
        )
        assertEquals("motorcycle", json.getString("costing"))
        assertEquals(1, json.getJSONObject("costing_options").getJSONObject("motorcycle").getInt("exclude_unpaved"))
        assertEquals(1, json.getJSONArray("exclude_locations").length())
        val firstVertex = json.getJSONArray("exclude_polygons").getJSONArray(0).getJSONArray(0)
        // GeoJSON polygon ring order is [lon, lat].
        assertTrue(firstVertex.getDouble(0) < -50.0)
        assertTrue(firstVertex.getDouble(1) > -31.0 && firstVertex.getDouble(1) < -29.0)
    }

    @Test
    fun fetchRoute_http422WithBlockedCity_retriesWithoutExclusionsAndWarns() {
        val payloads = mutableListOf<String>()
        val provider = ValhallaRouteProvider(
            minIntervalMs = 0L,
            postJson = { _, body ->
                payloads.add(body)
                if (payloads.size == 1) 422 to """{"error":"no route"}"""
                else 200 to sampleValhallaResponse
            }
        )

        val result = provider.fetchRoute(listOf(poa, gramado), listOf(blocked), excludeUnpaved = true)
        assertTrue(result.isSuccess)
        assertEquals(2, payloads.size)
        val geom = result.getOrThrow()
        assertEquals(RouteGeometrySource.VALHALLA, geom.source)
        assertFalse(geom.avoidedBlockedCitiesStrictly)
        assertTrue(geom.blockedProximityWarnings.contains("Gravataí"))
        assertEquals(115.4, geom.distanceKm, 0.01)
        assertEquals(105, geom.durationMinutes)
    }
}
