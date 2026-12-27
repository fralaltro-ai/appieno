package io.github.fralaltro_ai.appieno.domain.util

import io.github.fralaltro_ai.appieno.domain.model.RouteLine
import io.github.fralaltro_ai.appieno.domain.model.RoutePoint
import io.github.fralaltro_ai.appieno.domain.model.RouteProjection
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

data class BoundingBox(
    val minLat: Double,
    val maxLat: Double,
    val minLon: Double,
    val maxLon: Double
) {
    val centerLat: Double get() = (minLat + maxLat) / 2.0
    val centerLon: Double get() = (minLon + maxLon) / 2.0
    val diagonalKm: Double get() = GeoMath.haversineKm(minLat, minLon, maxLat, maxLon)

    fun contains(lat: Double, lon: Double): Boolean = lat in minLat..maxLat && lon in minLon..maxLon
}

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

    fun distanceToPolylineKm(lat: Double, lon: Double, polyline: List<RoutePoint>): Double =
        when (polyline.size) {
            0 -> Double.POSITIVE_INFINITY
            1 -> haversineKm(lat, lon, polyline[0].lat, polyline[0].lon)
            else -> projectOnRoute(lat, lon, RouteLine(polyline, cumulativeKm(polyline))).distanceKm
        }

    /** Nearest point of the route: how far it is, and at which kilometre of the trip. */
    fun projectOnRoute(lat: Double, lon: Double, line: RouteLine): RouteProjection {
        val kmPerDegLon = kmPerDegLon(lat)
        val px = lon * kmPerDegLon
        val py = lat * KM_PER_DEG_LAT

        var bestDistSq = Double.POSITIVE_INFINITY
        var bestAlongKm = 0.0
        for (i in 0 until line.points.lastIndex) {
            val a = line.points[i]
            val b = line.points[i + 1]
            val t = segmentFraction(px, py, a, b, kmPerDegLon)
            val dx = px - (a.lon + t * (b.lon - a.lon)) * kmPerDegLon
            val dy = py - (a.lat + t * (b.lat - a.lat)) * KM_PER_DEG_LAT
            val distSq = dx * dx + dy * dy
            if (distSq < bestDistSq) {
                bestDistSq = distSq
                bestAlongKm = line.cumulativeKm[i] + t * (line.cumulativeKm[i + 1] - line.cumulativeKm[i])
            }
        }
        return RouteProjection(distanceKm = sqrt(bestDistSq), alongKm = bestAlongKm)
    }

    /** Drops the points that move the line by less than [toleranceKm] (Douglas-Peucker). */
    fun routeLine(points: List<RoutePoint>, toleranceKm: Double = 0.05): RouteLine {
        val cumulative = cumulativeKm(points)
        if (points.size <= 2) return RouteLine(points, cumulative)

        val keep = BooleanArray(points.size)
        keep[0] = true
        keep[points.lastIndex] = true
        val pending = ArrayDeque(listOf(0 to points.lastIndex))
        while (pending.isNotEmpty()) {
            val (from, to) = pending.removeLast()
            var farthest = -1
            var farthestKm = toleranceKm
            for (i in from + 1 until to) {
                val km = distanceToSegmentKm(points[i], points[from], points[to])
                if (km > farthestKm) {
                    farthest = i
                    farthestKm = km
                }
            }
            if (farthest >= 0) {
                keep[farthest] = true
                pending.addLast(from to farthest)
                pending.addLast(farthest to to)
            }
        }
        val kept = points.indices.filter { keep[it] }
        return RouteLine(kept.map { points[it] }, DoubleArray(kept.size) { cumulative[kept[it]] })
    }

    private fun cumulativeKm(points: List<RoutePoint>): DoubleArray {
        val total = DoubleArray(points.size)
        for (i in 1..points.lastIndex) {
            val a = points[i - 1]
            val b = points[i]
            total[i] = total[i - 1] + haversineKm(a.lat, a.lon, b.lat, b.lon)
        }
        return total
    }

    private fun distanceToSegmentKm(p: RoutePoint, a: RoutePoint, b: RoutePoint): Double {
        val kmPerDegLon = kmPerDegLon(p.lat)
        val px = p.lon * kmPerDegLon
        val py = p.lat * KM_PER_DEG_LAT
        val t = segmentFraction(px, py, a, b, kmPerDegLon)
        val dx = px - (a.lon + t * (b.lon - a.lon)) * kmPerDegLon
        val dy = py - (a.lat + t * (b.lat - a.lat)) * KM_PER_DEG_LAT
        return sqrt(dx * dx + dy * dy)
    }

    /** Position (0..1) along a-b of the point nearest to (px, py), on a local flat projection. */
    private fun segmentFraction(px: Double, py: Double, a: RoutePoint, b: RoutePoint, kmPerDegLon: Double): Double {
        val ax = a.lon * kmPerDegLon
        val ay = a.lat * KM_PER_DEG_LAT
        val abx = b.lon * kmPerDegLon - ax
        val aby = b.lat * KM_PER_DEG_LAT - ay
        val lengthSq = abx * abx + aby * aby
        if (lengthSq <= 1e-12) return 0.0
        return (((px - ax) * abx + (py - ay) * aby) / lengthSq).coerceIn(0.0, 1.0)
    }

    private fun kmPerDegLon(lat: Double): Double =
        KM_PER_DEG_LAT * cos(Math.toRadians(lat)).coerceAtLeast(0.01)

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
