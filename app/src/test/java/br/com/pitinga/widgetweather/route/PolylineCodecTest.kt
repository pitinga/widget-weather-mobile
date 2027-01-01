package br.com.pitinga.widgetweather.route

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PolylineCodecTest {

    @Test
    fun decode_precision5_knownGoogleVector() {
        // Classic Google Polyline5 example: (38.5, -120.2), (40.7, -120.95), (43.252, -126.453)
        val decoded = PolylineCodec.decode("_p~iF~ps|U_ulLnnqC_mqNvxq`@", precision = 5)
        assertEquals(3, decoded.size)
        assertEquals(38.5, decoded[0].latitude, 1e-4)
        assertEquals(-120.2, decoded[0].longitude, 1e-4)
        assertEquals(40.7, decoded[1].latitude, 1e-4)
        assertEquals(-120.95, decoded[1].longitude, 1e-4)
        assertEquals(43.252, decoded[2].latitude, 1e-4)
        assertEquals(-126.453, decoded[2].longitude, 1e-4)
    }

    @Test
    fun decode_precision6_scalesByOneMillion() {
        // Same polyline characters decoded at precision 6 scale deltas by 1e6 instead of 1e5.
        val decoded = PolylineCodec.decode("_p~iF~ps|U_ulLnnqC", precision = 6)
        assertEquals(2, decoded.size)
        assertEquals(3.85, decoded[0].latitude, 1e-5)
        assertEquals(-12.02, decoded[0].longitude, 1e-5)
    }

    @Test
    fun decode_emptyString_returnsEmptyList() {
        assertTrue(PolylineCodec.decode("").isEmpty())
    }
}
