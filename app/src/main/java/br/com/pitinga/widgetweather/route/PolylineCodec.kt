package br.com.pitinga.widgetweather.route

import br.com.pitinga.widgetweather.model.GeoPoint
import kotlin.math.pow

/**
 * Pure JVM decoder for Google Encoded Polyline format (precision 5 for OSRM, precision 6 for Valhalla).
 */
object PolylineCodec {

    fun decode(encoded: String, precision: Int = 6): List<GeoPoint> {
        if (encoded.isEmpty()) return emptyList()
        val factor = 10.0.pow(precision.toDouble())
        val path = mutableListOf<GeoPoint>()
        var index = 0
        var lat = 0
        var lng = 0

        while (index < encoded.length) {
            val latDelta = decodeNextValue(encoded, index) ?: break
            lat += latDelta.first
            index = latDelta.second

            val lngDelta = decodeNextValue(encoded, index) ?: break
            lng += lngDelta.first
            index = lngDelta.second

            path.add(GeoPoint(lat / factor, lng / factor))
        }
        return path
    }

    private fun decodeNextValue(encoded: String, startIndex: Int): Pair<Int, Int>? {
        var index = startIndex
        var shift = 0
        var result = 0
        while (index < encoded.length) {
            val b = encoded[index++].code - 63
            if (b < 0) return null
            result = result or ((b and 0x1f) shl shift)
            shift += 5
            if (b < 0x20) {
                val delta = if ((result and 1) != 0) (result shr 1).inv() else (result shr 1)
                return delta to index
            }
        }
        return null
    }
}
