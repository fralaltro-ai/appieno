package io.github.fralaltro_ai.appieno.domain.util

import io.github.fralaltro_ai.appieno.domain.model.RoutePoint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.sin

class RouteLineTest {
    // A winding road of about 80 km with a point every 40 m or so.
    private val road = (0..2_000).map { RoutePoint(45.0 + 0.02 * sin(it / 60.0), 9.0 + it * 0.0005) }

    @Test
    fun `simplified route stays within 50 metres of the real one`() {
        val line = GeoMath.routeLine(road)
        assertTrue("Kept ${line.points.size} points", line.points.size < road.size / 5)
        val worst = road.maxOf { GeoMath.projectOnRoute(it.lat, it.lon, line).distanceKm }
        assertTrue("Strayed $worst km", worst <= 0.0501)
    }

    @Test
    fun `kilometres are measured on the real road, not on the simplified one`() {
        val realKm = road.zipWithNext { a, b -> GeoMath.haversineKm(a.lat, a.lon, b.lat, b.lon) }.sum()
        val line = GeoMath.routeLine(road)
        val end = road.last()
        assertEquals(realKm, GeoMath.projectOnRoute(end.lat, end.lon, line).alongKm, 0.001)
        assertEquals(0.0, GeoMath.projectOnRoute(road[0].lat, road[0].lon, line).alongKm, 0.001)

        val kms = road.filterIndexed { i, _ -> i % 100 == 0 }
            .map { GeoMath.projectOnRoute(it.lat, it.lon, line).alongKm }
        assertEquals(kms.sorted(), kms)
    }
}
