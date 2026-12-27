package io.github.fralaltro_ai.appieno.domain.util

import io.github.fralaltro_ai.appieno.domain.model.Station
import io.github.fralaltro_ai.appieno.domain.model.FuelCategory
import io.github.fralaltro_ai.appieno.domain.model.RoutePoint
import io.github.fralaltro_ai.appieno.domain.model.SortMode
import io.github.fralaltro_ai.appieno.domain.model.UserPreferences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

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

    @Test
    fun `polylineBoundingBox expands bounds by marginKm`() {
        val points = listOf(
            RoutePoint(45.0, 9.0),
            RoutePoint(45.5, 9.5)
        )
        val box = GeoMath.polylineBoundingBox(points, 10.0)
        assertTrue(box.minLat < 45.0 && box.maxLat > 45.5)
        assertTrue(box.minLon < 9.0 && box.maxLon > 9.5)
    }

    @Test
    fun `distanceToPolylineKm calculates perpendicular distance accurately`() {
        val line = listOf(
            RoutePoint(45.0, 9.0),
            RoutePoint(45.0, 10.0)
        )
        // Point directly north of midpoint by ~0.01 deg (~1.113 km)
        val onLine = GeoMath.distanceToPolylineKm(45.0, 9.5, line)
        val offset = GeoMath.distanceToPolylineKm(45.01, 9.5, line)
        assertTrue("Expected ~0 km, got $onLine", onLine < 0.01)
        assertTrue("Expected ~1.11 km, got $offset", offset in 1.0..1.25)

        // Point beyond segment end uses endpoint distance
        val beyond = GeoMath.distanceToPolylineKm(45.0, 10.1, line)
        val endpointDist = GeoMath.haversineKm(45.0, 10.1, 45.0, 10.0)
        assertEquals(endpointDist, beyond, 0.15)
    }

    @Test
    fun `interpolateLine creates evenly spaced points including start and end`() {
        val start = RoutePoint(45.0, 9.0)
        val end = RoutePoint(46.0, 10.0)
        val points = GeoMath.interpolateLine(start, end, steps = 4)
        assertEquals(5, points.size)
        assertEquals(start, points.first())
        assertEquals(end, points.last())
        assertEquals(45.5, points[2].lat, 0.0001)
        assertEquals(9.5, points[2].lon, 0.0001)
    }

    @Test
    fun `NavigationUriBuilder sanitizes label and uses US locale decimals`() {
        val cleaned = NavigationUriBuilder.sanitizeLabel("Eni (Roma/Nord), Km. 12+500 & Co.")
        assertFalse(cleaned.contains("("))
        assertFalse(cleaned.contains(")"))
        assertFalse(cleaned.contains(","))
        assertFalse(cleaned.contains("/"))
        assertFalse(cleaned.contains("+"))
        assertFalse(cleaned.contains("&"))
        assertFalse(cleaned.contains("."))
        assertEquals("Eni Roma Nord Km 12 500 Co", cleaned)

        val geoUri = NavigationUriBuilder.buildGeoUriString(
            lat = 45.4642123,
            lon = 9.1900456,
            label = "Eni (Milano) / Centro"
        )
        assertEquals(
            "geo:45.464212,9.190046?q=45.464212,9.190046(Eni%20Milano%20Centro)",
            geoUri
        )

    }

    @Test
    fun `Google Maps link previews the route without starting navigation in every locale`() {
        val previous = Locale.getDefault()
        try {
            listOf(Locale.ITALY, Locale.FRANCE, Locale.US).forEach { locale ->
                Locale.setDefault(locale)
                val url = NavigationUriBuilder.buildGoogleDirectionsUrl(45.4642123, 9.1900456)
                assertEquals(
                    "https://www.google.com/maps/dir/?api=1&destination=45.464212%2C9.190046&travelmode=driving",
                    url
                )
                assertFalse(url.contains("dir_action"))
            }
        } finally {
            Locale.setDefault(previous)
        }
    }

    @Test
    fun `address is used for directions only when it has a street and a house number`() {
        fun address(street: String, type: String = "Stradale") = NavigationUriBuilder.postalAddress(
            Station(1L, "", "Q8", type, "", street, "MONZA", "MB", 45.58, 9.27, false)
        )
        assertEquals("VIA PARINI 8, 20900 MONZA MB", address("VIA PARINI 8 20900"))
        assertEquals("V.le Roma 286/B, 20900 MONZA MB", address("V.le Roma  286/B  20900"))
        assertEquals("VIA ROMA 11/C, 20900 MONZA MB", address("VIA ROMA 11/C 20900, MONZA (MB) 11/C 20900"))
        assertEquals("C.SO MILANO, 42, MONZA MB", address("C.SO MILANO, 42"))

        listOf(
            "S.S.120 KM 80+676 90024",
            "Via Selice Km 8 40026",
            "Via Prenestina KM. 47,650 03010",
            "STRADA PROVINCIALE 240 70018",
            "Via Adriatica SS16 66023",
            "VIA TORINO SNC 73049",
            "VIA 4 NOVEMBRE S.N.C. 73049",
            "VIA 4 NOVEMBRE 73049",
            "Via Laurentina",
            "BERGAMO 439 24045",
            ""
        ).forEach { assertNull(it, address(it)) }
        assertNull(address("VIA PARINI 8 20900", type = "Autostradale"))

        assertEquals(
            "https://www.google.com/maps/dir/?api=1&destination=VIA+PARINI+8%2C+20900+MONZA+MB&travelmode=driving",
            NavigationUriBuilder.buildGoogleDirectionsUrl(45.58, 9.27, address("VIA PARINI 8 20900"))
        )
    }

    @Test
    fun `results key changes with filters, center and route but not with unrelated preferences`() {
        val prefs = UserPreferences()
        val area = SearchArea(45.0, 9.0)
        val base = resultsKey(prefs, area, null)

        assertEquals(base, resultsKey(prefs.copy(preferredNavPackage = "x", dailyWifiSyncEnabled = true), area, null))
        listOf(
            resultsKey(prefs.copy(activeFuel = FuelCategory.GASOLIO), area, null),
            resultsKey(prefs.copy(sortMode = SortMode.DISTANCE_ASC), area, null),
            resultsKey(prefs.copy(radiusKm = 20), area, null),
            resultsKey(prefs.copy(selectedBrands = setOf("Q8")), area, null),
            resultsKey(prefs, area.copy(lat = 45.1), null),
            resultsKey(prefs, area.copy(box = Coverage.ITALY), null),
            resultsKey(prefs, null, null)
        ).forEach { assertNotEquals(base, it) }
    }
}
