package io.github.fralaltro_ai.appieno.domain.util

import io.github.fralaltro_ai.appieno.domain.model.RoutePoint
import kotlin.math.cos
import kotlin.math.hypot

/** Where the prices exist and how far the map goes: the only place to change to cover other countries. */
object Coverage {
    val ITALY = BoundingBox(minLat = 35.4, maxLat = 47.1, minLon = 6.6, maxLon = 18.6)

    /**
     * Where the centre of the map may stay, as latitude to longitude: Italy, its seas and islands,
     * about 15 km past the land borders. Drawn by hand, so it is no border of any country.
     */
    private val OUTLINE = listOf(
        // French and Swiss borders, from the Ligurian coast northwards and then east
        43.62 to 7.36, 43.90 to 7.33, 44.05 to 7.20, 44.08 to 6.95, 44.35 to 6.68, 44.65 to 6.82,
        44.95 to 6.48, 45.15 to 6.45, 45.30 to 6.72, 45.65 to 6.68, 45.90 to 6.68, 46.00 to 7.15,
        46.12 to 7.66, 46.10 to 7.95, 46.35 to 8.05, 46.60 to 8.35, 46.22 to 8.72, 46.12 to 8.95,
        46.25 to 9.15, 46.65 to 9.30, 46.60 to 9.75, 46.75 to 10.10, 46.75 to 10.35,
        // Austrian and Slovenian borders
        47.00 to 10.50, 47.05 to 11.00, 47.17 to 11.50, 47.24 to 12.20, 46.90 to 12.45,
        46.80 to 13.00, 46.68 to 13.75, 46.45 to 13.85, 46.15 to 13.65, 45.95 to 13.78,
        45.65 to 14.00, 45.50 to 13.85,
        // Adriatic and Ionian seas
        45.60 to 13.40, 45.20 to 13.10, 44.50 to 13.30, 43.60 to 14.30, 42.60 to 15.60,
        42.10 to 16.60, 41.30 to 17.70, 40.60 to 18.50, 40.10 to 18.72, 39.65 to 18.60,
        39.60 to 18.30, 39.30 to 17.40, 38.80 to 17.40, 37.80 to 16.20, 36.55 to 15.35,
        // Sicily channel, Sardinia and the sea between Corsica and Tuscany
        36.20 to 14.40, 35.35 to 12.90, 35.40 to 12.25, 36.65 to 11.75, 37.80 to 11.80,
        38.65 to 8.40, 39.10 to 8.00, 40.90 to 7.95, 41.20 to 8.10, 41.32 to 9.05, 41.34 to 9.45,
        41.15 to 9.90, 42.00 to 9.90, 42.80 to 9.75, 43.10 to 9.65, 43.50 to 9.55, 43.60 to 8.20
    ).map { (lat, lon) -> RoutePoint(lat, lon) }

    val OUTLINE_BOUNDS = BoundingBox(
        minLat = OUTLINE.minOf { it.lat },
        maxLat = OUTLINE.maxOf { it.lat },
        minLon = OUTLINE.minOf { it.lon },
        maxLon = OUTLINE.maxOf { it.lon }
    )

    /** How far past [ITALY] a wide view may reach, in degrees. */
    private const val VIEW_MARGIN = 1.0

    /** About 1 km: a point brought back stays clearly inside, not on the edge. */
    private const val INSET = 0.01

    fun isInside(lat: Double, lon: Double): Boolean {
        var inside = false
        var previous = OUTLINE.last()
        for (point in OUTLINE) {
            if ((point.lat > lat) != (previous.lat > lat)) {
                val crossing = previous.lon + (lat - previous.lat) / (point.lat - previous.lat) * (point.lon - previous.lon)
                if (lon < crossing) inside = !inside
            }
            previous = point
        }
        return inside
    }

    /**
     * Where the centre of the map must go back to after a gesture, [center] itself when it is fine.
     * A view wider than the country is centred on it, and in any case the centre ends inside the outline.
     */
    fun allowedCenter(center: RoutePoint, visible: BoundingBox): RoutePoint {
        val lat = center.lat +
            shift(visible.minLat, visible.maxLat, ITALY.minLat - VIEW_MARGIN, ITALY.maxLat + VIEW_MARGIN)
        val lon = center.lon +
            shift(visible.minLon, visible.maxLon, ITALY.minLon - VIEW_MARGIN, ITALY.maxLon + VIEW_MARGIN)
        return if (isInside(lat, lon)) RoutePoint(lat, lon) else nearestInside(lat, lon)
    }

    /** How much the side from [low] to [high] has to move to stay between [min] and [max]. */
    private fun shift(low: Double, high: Double, min: Double, max: Double): Double = when {
        high - low >= max - min -> (min + max - low - high) / 2.0
        low < min -> min - low
        high > max -> max - high
        else -> 0.0
    }

    private fun nearestInside(lat: Double, lon: Double): RoutePoint {
        // A degree of longitude is shorter than one of latitude: compare distances on the same scale.
        val scale = cos(Math.toRadians(lat))
        var bestX = 0.0
        var bestY = 0.0
        var best = Double.POSITIVE_INFINITY
        var previous = OUTLINE.last()
        for (point in OUTLINE) {
            val fromX = previous.lon * scale
            val dx = point.lon * scale - fromX
            val dy = point.lat - previous.lat
            val along = (((lon * scale - fromX) * dx + (lat - previous.lat) * dy) / (dx * dx + dy * dy))
                .coerceIn(0.0, 1.0)
            val x = fromX + along * dx
            val y = previous.lat + along * dy
            val distance = hypot(x - lon * scale, y - lat)
            if (distance < best) {
                best = distance
                bestX = x
                bestY = y
            }
            previous = point
        }
        // A little further on the same way, which leads inside.
        val step = if (best > 0.0) INSET / best else 0.0
        return RoutePoint(
            lat = bestY + (bestY - lat) * step,
            lon = (bestX + (bestX - lon * scale) * step) / scale
        )
    }
}
