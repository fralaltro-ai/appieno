package io.github.fralaltro_ai.appieno.domain.util

import io.github.fralaltro_ai.appieno.domain.model.RoutePoint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CoverageTest {
    private val inside = listOf(
        "Lampedusa" to RoutePoint(35.50, 12.61),
        "Pantelleria" to RoutePoint(36.83, 11.94),
        "Ustica" to RoutePoint(38.71, 13.19),
        "Marettimo" to RoutePoint(37.97, 12.06),
        "Otranto" to RoutePoint(40.15, 18.49),
        "Santa Maria di Leuca" to RoutePoint(39.80, 18.36),
        "La Maddalena" to RoutePoint(41.21, 9.41),
        "Asinara" to RoutePoint(41.06, 8.28),
        "Capraia" to RoutePoint(43.05, 9.84),
        "Tremiti" to RoutePoint(42.12, 15.50),
        "Ventimiglia" to RoutePoint(43.79, 7.61),
        "Menton" to RoutePoint(43.78, 7.50),
        "Bardonecchia" to RoutePoint(45.08, 6.70),
        "Courmayeur" to RoutePoint(45.79, 6.97),
        "Domodossola" to RoutePoint(46.12, 8.29),
        "Chiasso" to RoutePoint(45.83, 9.03),
        "Campione" to RoutePoint(45.97, 8.97),
        "Livigno" to RoutePoint(46.54, 10.14),
        "Predoi" to RoutePoint(47.04, 12.11),
        "Tarvisio" to RoutePoint(46.50, 13.58),
        "Trieste" to RoutePoint(45.65, 13.78),
        "San Marino" to RoutePoint(43.94, 12.45),
        "Vatican" to RoutePoint(41.90, 12.45),
        "Tyrrhenian Sea" to RoutePoint(40.0, 11.5)
    )

    private val outside = listOf(
        "Nice" to RoutePoint(43.70, 7.27),
        "Bastia" to RoutePoint(42.70, 9.45),
        "Bonifacio" to RoutePoint(41.39, 9.16),
        "Ajaccio" to RoutePoint(41.93, 8.74),
        "Split" to RoutePoint(43.51, 16.44),
        "Pula" to RoutePoint(44.87, 13.85),
        "Ljubljana" to RoutePoint(46.05, 14.51),
        "Innsbruck" to RoutePoint(47.27, 11.39),
        "Lausanne" to RoutePoint(46.52, 6.63),
        "Tunis" to RoutePoint(36.81, 10.18),
        "Valletta" to RoutePoint(35.90, 14.51),
        "Gozo" to RoutePoint(36.05, 14.25),
        "Paris" to RoutePoint(48.86, 2.35)
    )

    private fun around(point: RoutePoint, halfDegrees: Double = 0.05) = BoundingBox(
        point.lat - halfDegrees, point.lat + halfDegrees, point.lon - halfDegrees, point.lon + halfDegrees
    )

    @Test
    fun `the outline holds Italy and leaves out its neighbours`() {
        inside.forEach { (name, point) -> assertTrue(name, Coverage.isInside(point.lat, point.lon)) }
        outside.forEach { (name, point) -> assertFalse(name, Coverage.isInside(point.lat, point.lon)) }
    }

    @Test
    fun `a close view stays where it is inside Italy and comes back from outside`() {
        inside.filter { it.first != "Tyrrhenian Sea" }.forEach { (name, point) ->
            assertEquals(name, point, Coverage.allowedCenter(point, around(point)))
        }
        outside.forEach { (name, point) ->
            val back = Coverage.allowedCenter(point, around(point))
            assertTrue(name, Coverage.isInside(back.lat, back.lon))
        }
        // Back to the nearest side, not across the country.
        val fromSplit = Coverage.allowedCenter(RoutePoint(43.51, 16.44), around(RoutePoint(43.51, 16.44)))
        assertTrue(fromSplit.toString(), GeoMath.haversineKm(fromSplit.lat, fromSplit.lon, 43.51, 16.44) < 200.0)
    }

    @Test
    fun `a view wider than the country is centred on it`() {
        val overFrance = RoutePoint(46.0, 3.0)
        val back = Coverage.allowedCenter(overFrance, around(overFrance, halfDegrees = 9.0))
        assertEquals(Coverage.ITALY.centerLat, back.lat, 0.01)
        assertEquals(Coverage.ITALY.centerLon, back.lon, 0.01)
    }

    @Test
    fun `a medium view does not wander over the neighbours`() {
        val nearNice = RoutePoint(43.9, 8.0)
        val back = Coverage.allowedCenter(nearNice, around(nearNice, halfDegrees = 3.0))
        // Its west side stops one degree past Italy.
        assertEquals(Coverage.ITALY.minLon - 1.0 + 3.0, back.lon, 0.01)
    }
}
