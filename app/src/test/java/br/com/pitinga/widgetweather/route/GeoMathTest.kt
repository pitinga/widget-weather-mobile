package br.com.pitinga.widgetweather.route

import br.com.pitinga.widgetweather.model.GeoPoint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GeoMathTest {

    private val poa = GeoPoint(-30.0346, -51.2177)
    private val gramado = GeoPoint(-29.3746, -50.8764)
    private val caxias = GeoPoint(-29.1678, -51.1794)
    private val saoChico = GeoPoint(-29.4472, -50.5836)
    private val montenegro = GeoPoint(-29.6889, -51.4608)

    @Test
    fun haversineKm_poaToGramado_isExpectedRange() {
        val dist = GeoMath.haversineKm(poa, gramado)
        assertTrue("Expected ~80 km, got $dist", dist in 75.0..90.0)
    }

    @Test
    fun convexHull_crossedOrder_producesSameValidFourVertexHull() {
        val orderA = listOf(poa, caxias, saoChico, montenegro)
        val orderB = listOf(poa, saoChico, montenegro, caxias) // bow-tie order

        val hullA = GeoMath.convexHull(orderA)
        val hullB = GeoMath.convexHull(orderB)

        assertEquals(4, hullA.size)
        assertEquals(hullA, hullB)
        assertTrue("Area should be large regional hull", GeoMath.polygonAreaApproxKm2(hullA) > 3000.0)
        assertTrue(GeoMath.isPointInPolygonOrBuffer(gramado, hullB, bufferKm = 0.0))
    }

    @Test
    fun buildRegionPolygon_collinearAnchors_fallsBackToExpandedBox() {
        val collinear = listOf(
            GeoPoint(-30.0, -51.0),
            GeoPoint(-29.8, -51.0),
            GeoPoint(-29.6, -51.0),
            GeoPoint(-29.4, -51.0)
        )
        val polygon = GeoMath.buildRegionPolygon(collinear, fallbackMarginKm = 20.0)
        assertEquals(4, polygon.size)
        assertTrue(GeoMath.polygonAreaApproxKm2(polygon) > 2000.0)
        // Point 10km east of the line should be inside the 20km fallback box.
        assertTrue(GeoMath.isPointInPolygonOrBuffer(GeoPoint(-29.7, -50.90), polygon, bufferKm = 0.0))
    }

    @Test
    fun isPointInPolygonOrBuffer_respectsBufferAndExcludesFarPoints() {
        val hull = GeoMath.buildRegionPolygon(listOf(poa, caxias, saoChico, montenegro))
        // Gramado sits inside the hull.
        assertTrue(GeoMath.isPointInPolygonOrBuffer(gramado, hull, bufferKm = 0.0))
        // Point slightly east of Sao Francisco de Paula (~6 km away) only passes with buffer >= 10 km.
        val nearEast = GeoPoint(-29.4472, -50.5200)
        assertFalse(GeoMath.isPointInPolygonOrBuffer(nearEast, hull, bufferKm = 0.0))
        assertTrue(GeoMath.isPointInPolygonOrBuffer(nearEast, hull, bufferKm = 10.0))
        // Far city (Curitiba) is excluded.
        assertFalse(GeoMath.isPointInPolygonOrBuffer(GeoPoint(-25.4284, -49.2733), hull, bufferKm = 10.0))
    }

    @Test
    fun pointToSegmentDistanceKm_findsPerpendicularDistance() {
        val a = GeoPoint(-30.0, -51.0)
        val b = GeoPoint(-30.0, -50.0)
        // ~0.05 deg north is ~5.56 km.
        val d = GeoMath.pointToSegmentDistanceKm(GeoPoint(-29.95, -50.5), a, b)
        assertTrue("Expected ~5.56 km, got $d", d in 5.2..5.9)
    }

    @Test
    fun circlePolygonLonLat_returnsClosedRingInLonLatOrder() {
        val ring = GeoMath.circlePolygonLonLat(poa, radiusKm = 2.5, vertices = 8)
        assertEquals(9, ring.size)
        assertEquals(ring.first(), ring.last())
        // First element is lon (~ -51.2) and second is lat (~ -30.0).
        assertTrue(ring.first().first < -50.0)
        assertTrue(ring.first().second > -31.0 && ring.first().second < -29.0)
    }
}
