package io.github.fralaltro_ai.appieno.domain.util

import io.github.fralaltro_ai.appieno.data.remote.PhotonGeocoder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchAreaTest {
    /** What a phone shows around Milan at zoom 12, about 5 by 8 km. */
    private val visible = BoundingBox(minLat = 45.43, maxLat = 45.50, minLon = 9.16, maxLon = 9.22)

    private fun needsSearch(searched: SearchArea?, lat: Double = visible.centerLat, box: BoundingBox = visible) =
        needsNewSearch(searched, radiusKm = 10.0, centerLat = lat, centerLon = visible.centerLon, visible = box)

    @Test
    fun `a new search is offered after a move or a wider view, not for what was already searched`() {
        val around = SearchArea(visible.centerLat, visible.centerLon)
        val wider = BoundingBox(minLat = 45.2, maxLat = 45.7, minLon = 9.0, maxLon = 9.4)

        assertTrue(needsSearch(null))
        listOf(around, around.copy(box = visible)).forEach { searched ->
            assertFalse(needsSearch(searched))
            // 0.33 km and 0.56 km to the north
            assertFalse(needsSearch(searched, lat = visible.centerLat + 0.003))
            assertTrue(needsSearch(searched, lat = visible.centerLat + 0.005))
            assertTrue(needsSearch(searched, box = wider))
        }
        // Zooming in or a rounding error is not a wider view.
        assertFalse(needsSearch(around.copy(box = wider)))
        assertFalse(needsSearch(around.copy(box = visible), box = visible.copy(maxLat = visible.maxLat + 0.001)))
    }

    @Test
    fun `area limit allows the widest radius of the filters but not a region`() {
        val widestRadius = GeoMath.boundingBox(45.46, 9.19, 50.0)
        assertTrue(widestRadius.diagonalKm < MAX_SEARCH_DIAGONAL_KM)
        assertTrue(BoundingBox(44.0, 45.5, 9.0, 10.5).diagonalKm > MAX_SEARCH_DIAGONAL_KM)
        assertTrue(Coverage.ITALY.diagonalKm > MAX_SEARCH_DIAGONAL_KM)
    }

    @Test
    fun `coverage reaches the edges of Italy and the map goes past them`() {
        val edges = listOf(
            35.49 to 12.60, // Lampedusa
            47.09 to 12.18, // Predoi
            45.10 to 6.63, // Bardonecchia
            40.11 to 18.52, // Otranto
            45.83 to 9.03 // Chiasso
        )
        edges.forEach { (lat, lon) -> assertTrue("$lat $lon", Coverage.ITALY.contains(lat, lon)) }
        // Innsbruck is only on the map, Paris is not even there.
        assertFalse(Coverage.ITALY.contains(47.27, 11.39))
        assertTrue(Coverage.MAP_CENTER.contains(47.27, 11.39))
        assertFalse(Coverage.MAP_CENTER.contains(48.86, 2.35))
    }

    @Test
    fun `address search keeps the same bounds`() {
        assertEquals("6.6,35.4,18.6,47.1", PhotonGeocoder.ITALY_BBOX)
    }
}
