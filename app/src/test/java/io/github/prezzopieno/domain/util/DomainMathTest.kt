package io.github.prezzopieno.domain.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DomainMathTest {

    @Test
    fun `haversine distance Milano to Torino is roughly 126 km`() {
        val dist = GeoMath.haversineKm(45.4642, 9.1900, 45.0703, 7.6869)
        assertTrue("Expected ~126km, got $dist", dist in 120.0..132.0)
    }

    @Test
    fun `boundingBox encloses radius accurately`() {
        val box = GeoMath.boundingBox(45.4642, 9.1900, 10.0)
        assertTrue(box.minLat < 45.4642 && box.maxLat > 45.4642)
        assertTrue(box.minLon < 9.1900 && box.maxLon > 9.1900)
        val edgeDist = GeoMath.haversineKm(45.4642, 9.1900, box.maxLat, 9.1900)
        assertTrue("Expected ~10km, got $edgeDist", edgeDist in 9.5..10.5)
    }

    @Test
    fun `convenience calculator applies detour round trip factor 1_25`() {
        // price=1.0, liters=35, distance=14km, consumption=14km/L
        // detour fuel = (14 * 2 * 1.25) / 14 = 2.5 L -> total = 35 + 2.5 = 37.5
        val total = ConvenienceCalculator.estimatedTotalCost(
            pricePerLiter = 1.0,
            liters = 35,
            distanceKm = 14.0,
            consumptionKmPerL = 14.0
        )
        assertEquals(37.5, total, 0.0001)
    }
}
