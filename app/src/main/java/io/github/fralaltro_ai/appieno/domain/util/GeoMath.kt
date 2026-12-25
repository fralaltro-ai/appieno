package io.github.fralaltro_ai.appieno.domain.util

import io.github.fralaltro_ai.appieno.domain.model.RoutePoint
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

data class BoundingBox(
    val minLat: Double,
    val maxLat: Double,
    val minLon: Double,
    val maxLon: Double
)

object GeoMath {
    private const val EARTH_RADIUS_KM = 6371.0
    private const val KM_PER_DEG_LAT = 111.32

    fun haversineKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val rLat1 = Math.toRadians(lat1)
        val rLat2 = Math.toRadians(lat2)

        val a = sin(dLat / 2.0) * sin(dLat / 2.0) +
            cos(rLat1) * cos(rLat2) * sin(dLon / 2.0) * sin(dLon / 2.0)
        val c = 2.0 * atan2(sqrt(a), sqrt((1.0 - a).coerceAtLeast(0.0)))
        return EARTH_RADIUS_KM * c
    }

    fun boundingBox(lat: Double, lon: Double, radiusKm: Double): BoundingBox {
        val latDelta = radiusKm / KM_PER_DEG_LAT
        val cosLat = cos(Math.toRadians(lat)).coerceAtLeast(0.01)
        val lonDelta = radiusKm / (KM_PER_DEG_LAT * cosLat)
        return BoundingBox(
            minLat = lat - latDelta,
            maxLat = lat + latDelta,
            minLon = lon - lonDelta,
            maxLon = lon + lonDelta
        )
    }

    fun polylineBoundingBox(points: List<RoutePoint>, marginKm: Double): BoundingBox {
        require(points.isNotEmpty()) { "Polyline must not be empty" }
        var minLat = Double.POSITIVE_INFINITY
        var maxLat = Double.NEGATIVE_INFINITY
        var minLon = Double.POSITIVE_INFINITY
        var maxLon = Double.NEGATIVE_INFINITY
        for (p in points) {
            if (p.lat < minLat) minLat = p.lat
            if (p.lat > maxLat) maxLat = p.lat
            if (p.lon < minLon) minLon = p.lon
            if (p.lon > maxLon) maxLon = p.lon
        }
        val midLat = (minLat + maxLat) / 2.0
        val latDelta = marginKm / KM_PER_DEG_LAT
        val cosLat = cos(Math.toRadians(midLat)).coerceAtLeast(0.01)
        val lonDelta = marginKm / (KM_PER_DEG_LAT * cosLat)
        return BoundingBox(
            minLat = minLat - latDelta,
            maxLat = maxLat + latDelta,
            minLon = minLon - lonDelta,
            maxLon = maxLon + lonDelta
        )
    }

    fun distanceToPolylineKm(lat: Double, lon: Double, polyline: List<RoutePoint>): Double {
        if (polyline.isEmpty()) return Double.POSITIVE_INFINITY
        if (polyline.size == 1) return haversineKm(lat, lon, polyline[0].lat, polyline[0].lon)

        val cosRefLat = cos(Math.toRadians(lat)).coerceAtLeast(0.01)
        val kmPerDegLon = KM_PER_DEG_LAT * cosRefLat
        val px = lon * kmPerDegLon
        val py = lat * KM_PER_DEG_LAT

        var minDistSq = Double.POSITIVE_INFINITY
        for (i in 0 until polyline.lastIndex) {
            val p1 = polyline[i]
            val p2 = polyline[i + 1]
            val ax = p1.lon * kmPerDegLon
            val ay = p1.lat * KM_PER_DEG_LAT
            val bx = p2.lon * kmPerDegLon
            val by = p2.lat * KM_PER_DEG_LAT

            val abx = bx - ax
            val aby = by - ay
            val abLenSq = abx * abx + aby * aby
            val t = if (abLenSq <= 1e-12) {
                0.0
            } else {
                (((px - ax) * abx + (py - ay) * aby) / abLenSq).coerceIn(0.0, 1.0)
            }
            val cx = ax + t * abx
            val cy = ay + t * aby
            val dx = px - cx
            val dy = py - cy
            val distSq = dx * dx + dy * dy
            if (distSq < minDistSq) {
                minDistSq = distSq
            }
        }
        return sqrt(minDistSq)
    }

    fun interpolateLine(start: RoutePoint, end: RoutePoint, steps: Int = 24): List<RoutePoint> {
        val safeSteps = steps.coerceAtLeast(1)
        return (0..safeSteps).map { i ->
            val t = i.toDouble() / safeSteps.toDouble()
            RoutePoint(
                lat = start.lat + (end.lat - start.lat) * t,
                lon = start.lon + (end.lon - start.lon) * t
            )
        }
    }
}
