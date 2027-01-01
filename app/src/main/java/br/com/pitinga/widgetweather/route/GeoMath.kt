package br.com.pitinga.widgetweather.route

import br.com.pitinga.widgetweather.model.GeoPoint
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Pure JVM geographic calculations for region hulls, buffering, distances,
 * and Valhalla exclusion polygon generation.
 */
object GeoMath {

    private const val EARTH_RADIUS_KM = 6371.0088
    private const val KM_PER_DEG_LAT = 111.32

    fun haversineKm(a: GeoPoint, b: GeoPoint): Double {
        val dLat = Math.toRadians(b.latitude - a.latitude)
        val dLon = Math.toRadians(b.longitude - a.longitude)
        val lat1 = Math.toRadians(a.latitude)
        val lat2 = Math.toRadians(b.latitude)
        val sinDLat = sin(dLat / 2.0)
        val sinDLon = sin(dLon / 2.0)
        val h = sinDLat * sinDLat + cos(lat1) * cos(lat2) * sinDLon * sinDLon
        return 2.0 * EARTH_RADIUS_KM * atan2(sqrt(h), sqrt(max(0.0, 1.0 - h)))
    }

    fun bearingDegrees(from: GeoPoint, to: GeoPoint): Double {
        val lat1 = Math.toRadians(from.latitude)
        val lat2 = Math.toRadians(to.latitude)
        val dLon = Math.toRadians(to.longitude - from.longitude)
        val y = sin(dLon) * cos(lat2)
        val x = cos(lat1) * sin(lat2) - sin(lat1) * cos(lat2) * cos(dLon)
        val deg = Math.toDegrees(atan2(y, x))
        return (deg + 360.0) % 360.0
    }

    /**
     * Monotone Chain convex hull ordered counter-clockwise in (lon, lat) space.
     */
    fun convexHull(points: List<GeoPoint>): List<GeoPoint> {
        val unique = points.distinctBy { "%.6f,%.6f".format(it.latitude, it.longitude) }
            .sortedWith(compareBy<GeoPoint> { it.longitude }.thenBy { it.latitude })
        if (unique.size <= 2) return unique

        val lower = mutableListOf<GeoPoint>()
        for (p in unique) {
            while (lower.size >= 2 && cross(lower[lower.size - 2], lower.last(), p) <= 0.0) {
                lower.removeAt(lower.lastIndex)
            }
            lower.add(p)
        }

        val upper = mutableListOf<GeoPoint>()
        for (i in unique.indices.reversed()) {
            val p = unique[i]
            while (upper.size >= 2 && cross(upper[upper.size - 2], upper.last(), p) <= 0.0) {
                upper.removeAt(upper.lastIndex)
            }
            upper.add(p)
        }

        lower.removeAt(lower.lastIndex)
        upper.removeAt(upper.lastIndex)
        return lower + upper
    }

    fun polygonAreaApproxKm2(polygon: List<GeoPoint>): Double {
        if (polygon.size < 3) return 0.0
        val avgLat = polygon.map { it.latitude }.average()
        val cosLat = max(0.01, cos(Math.toRadians(avgLat)))
        var sum = 0.0
        for (i in polygon.indices) {
            val a = polygon[i]
            val b = polygon[(i + 1) % polygon.size]
            val ax = a.longitude * KM_PER_DEG_LAT * cosLat
            val ay = a.latitude * KM_PER_DEG_LAT
            val bx = b.longitude * KM_PER_DEG_LAT * cosLat
            val by = b.latitude * KM_PER_DEG_LAT
            sum += ax * by - bx * ay
        }
        return abs(sum) / 2.0
    }

    /**
     * Builds a non-self-intersecting polygon from anchor cities. If anchors are collinear
     * or cover nearly zero area, falls back to an expanded bounding box.
     */
    fun buildRegionPolygon(anchors: List<GeoPoint>, fallbackMarginKm: Double = 20.0): List<GeoPoint> {
        if (anchors.isEmpty()) return emptyList()
        val hull = convexHull(anchors)
        if (hull.size >= 3 && polygonAreaApproxKm2(hull) >= 25.0) {
            return hull
        }
        val minLat = anchors.minOf { it.latitude }
        val maxLat = anchors.maxOf { it.latitude }
        val minLon = anchors.minOf { it.longitude }
        val maxLon = anchors.maxOf { it.longitude }
        val avgLat = (minLat + maxLat) / 2.0
        val dLat = fallbackMarginKm / KM_PER_DEG_LAT
        val dLon = fallbackMarginKm / (KM_PER_DEG_LAT * max(0.1, cos(Math.toRadians(avgLat))))
        return listOf(
            GeoPoint(minLat - dLat, minLon - dLon),
            GeoPoint(minLat - dLat, maxLon + dLon),
            GeoPoint(maxLat + dLat, maxLon + dLon),
            GeoPoint(maxLat + dLat, minLon - dLon)
        )
    }

    fun isPointInPolygonOrBuffer(point: GeoPoint, polygon: List<GeoPoint>, bufferKm: Double): Boolean {
        if (polygon.isEmpty()) return false
        if (polygon.size == 1) return haversineKm(point, polygon[0]) <= bufferKm
        if (polygon.size == 2) return pointToSegmentDistanceKm(point, polygon[0], polygon[1]) <= bufferKm

        if (isPointInsidePolygon(point, polygon)) return true
        if (bufferKm <= 0.0) return false

        for (i in polygon.indices) {
            val a = polygon[i]
            val b = polygon[(i + 1) % polygon.size]
            if (pointToSegmentDistanceKm(point, a, b) <= bufferKm) {
                return true
            }
        }
        return false
    }

    private fun isPointInsidePolygon(point: GeoPoint, polygon: List<GeoPoint>): Boolean {
        var inside = false
        var j = polygon.lastIndex
        for (i in polygon.indices) {
            val pi = polygon[i]
            val pj = polygon[j]
            val intersects = ((pi.latitude > point.latitude) != (pj.latitude > point.latitude)) &&
                (point.longitude < (pj.longitude - pi.longitude) *
                    (point.latitude - pi.latitude) / (pj.latitude - pi.latitude + 1e-12) + pi.longitude)
            if (intersects) inside = !inside
            j = i
        }
        return inside
    }

    /**
     * Local equirectangular point-to-segment distance in km (accurate for regional routes).
     */
    fun pointToSegmentDistanceKm(point: GeoPoint, segStart: GeoPoint, segEnd: GeoPoint): Double {
        val refLatRad = Math.toRadians((point.latitude + segStart.latitude + segEnd.latitude) / 3.0)
        val scaleX = KM_PER_DEG_LAT * max(0.01, cos(refLatRad))
        val scaleY = KM_PER_DEG_LAT

        val px = (point.longitude - segStart.longitude) * scaleX
        val py = (point.latitude - segStart.latitude) * scaleY
        val dx = (segEnd.longitude - segStart.longitude) * scaleX
        val dy = (segEnd.latitude - segStart.latitude) * scaleY

        val lenSq = dx * dx + dy * dy
        if (lenSq <= 1e-12) return hypot(px, py)

        val t = min(1.0, max(0.0, (px * dx + py * dy) / lenSq))
        val projX = t * dx
        val projY = t * dy
        return hypot(px - projX, py - projY)
    }

    /**
     * Closed ring of (lon, lat) vertices approximating a circle around [center]
     * for Valhalla's `exclude_polygons` parameter.
     */
    fun circlePolygonLonLat(
        center: GeoPoint,
        radiusKm: Double,
        vertices: Int = 8
    ): List<Pair<Double, Double>> {
        val count = max(4, vertices)
        val dLat = radiusKm / KM_PER_DEG_LAT
        val dLon = radiusKm / (KM_PER_DEG_LAT * max(0.1, cos(Math.toRadians(center.latitude))))
        val ring = mutableListOf<Pair<Double, Double>>()
        for (i in 0 until count) {
            val angle = 2.0 * PI * i / count
            val lon = center.longitude + cos(angle) * dLon
            val lat = center.latitude + sin(angle) * dLat
            ring.add(lon to lat)
        }
        ring.add(ring.first())
        return ring
    }

    private fun cross(o: GeoPoint, a: GeoPoint, b: GeoPoint): Double =
        (a.longitude - o.longitude) * (b.latitude - o.latitude) -
            (a.latitude - o.latitude) * (b.longitude - o.longitude)
}
