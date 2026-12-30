package io.github.fralaltro_ai.appieno.ui.auto

import androidx.car.app.model.Distance
import io.github.fralaltro_ai.appieno.data.local.StationPriceRow
import io.github.fralaltro_ai.appieno.data.location.UserLocation
import io.github.fralaltro_ai.appieno.domain.model.FuelCategory
import io.github.fralaltro_ai.appieno.domain.model.FuelPrice
import io.github.fralaltro_ai.appieno.domain.model.ServiceFilter
import io.github.fralaltro_ai.appieno.domain.model.Station
import io.github.fralaltro_ai.appieno.domain.model.UserPreferences
import io.github.fralaltro_ai.appieno.domain.usecase.FilterStationsUseCase
import io.github.fralaltro_ai.appieno.domain.usecase.StationPriceCandidate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AutoStationLoaderTest {

    private val centerLat = 45.4642
    private val centerLon = 9.1900

    private fun station(id: Long, lat: Double, lon: Double, name: String = "Stazione $id") = Station(
        idImpianto = id,
        gestore = "Gestore $id",
        bandiera = "Indipendente",
        tipoImpianto = "Stradale",
        nomeImpianto = name,
        indirizzo = "Via Roma $id",
        comune = "Milano",
        provincia = "MI",
        lat = lat,
        lon = lon,
        isWhitePump = true
    )

    private fun price(
        id: Long,
        fuel: FuelCategory,
        value: Double,
        isSelf: Boolean
    ) = FuelPrice(
        idImpianto = id,
        descCarburante = fuel.name,
        fuelCategory = fuel,
        isSpecial = false,
        price = value,
        isSelf = isSelf,
        updatedAtMillis = 1_700_000_000_000L
    )

    @Test
    fun `toCandidate preserves station and price fields`() {
        val row = StationPriceRow(
            idImpianto = 42L,
            gestore = "Mario Rossi",
            bandiera = "Q8",
            tipoImpianto = "Stradale",
            nomeImpianto = "Q8 Centro",
            indirizzo = "Corso Italia 10",
            comune = "Milano",
            provincia = "MI",
            lat = 45.46,
            lon = 9.19,
            isWhitePump = false,
            descCarburante = "Benzina",
            fuelCategory = FuelCategory.BENZINA.name,
            isSpecial = false,
            price = 1.789,
            isSelf = true,
            updatedAtMillis = 123456L
        )

        val candidate = row.toCandidate()
        assertEquals(42L, candidate.station.idImpianto)
        assertEquals("Q8 Centro", candidate.station.nomeImpianto)
        assertEquals(FuelCategory.BENZINA, candidate.price.fuelCategory)
        assertEquals(1.789, candidate.price.price, 0.0001)
        assertTrue(candidate.price.isSelf)
    }

    @Test
    fun `filterNearbyCandidates applies GPL self fallback and circular radius and maxItems`() {
        val useCase = FilterStationsUseCase()
        val prefs = UserPreferences(
            activeFuel = FuelCategory.GPL,
            serviceFilter = ServiceFilter.SELF_ONLY,
            radiusKm = 5
        )
        // Corner inside ~5km bounding box but >5km away by Haversine (~6.9km NE).
        val outsideCircle = station(id = 1, lat = centerLat + 0.044, lon = centerLon + 0.060)
        val near1 = station(id = 2, lat = centerLat + 0.005, lon = centerLon)
        val near2 = station(id = 3, lat = centerLat + 0.006, lon = centerLon)

        val candidates = listOf(
            StationPriceCandidate(outsideCircle, price(1, FuelCategory.GPL, 0.650, isSelf = false)),
            StationPriceCandidate(near1, price(2, FuelCategory.GPL, 0.720, isSelf = false)),
            StationPriceCandidate(near2, price(3, FuelCategory.GPL, 0.710, isSelf = false))
        )

        val (items, fallback) = filterNearbyCandidates(
            useCase = useCase,
            candidates = candidates,
            prefs = prefs,
            centerLat = centerLat,
            centerLon = centerLon,
            favoriteIds = emptySet(),
            maxItems = 1
        )

        assertTrue(fallback)
        assertEquals(1, items.size)
        assertEquals(3L, items.first().station.idImpianto)
    }

    @Test
    fun `selectFavoriteItems applies GPL fallback and sorts with location`() {
        val prefs = UserPreferences(
            activeFuel = FuelCategory.GPL,
            serviceFilter = ServiceFilter.SELF_ONLY
        )
        val s1 = station(id = 10, lat = centerLat, lon = centerLon)
        val s2 = station(id = 20, lat = centerLat + 0.01, lon = centerLon)
        val prices = listOf(
            price(10, FuelCategory.GPL, 0.750, isSelf = false),
            price(20, FuelCategory.GPL, 0.699, isSelf = false),
            price(20, FuelCategory.BENZINA, 1.800, isSelf = true)
        )
        val loc = UserLocation(centerLat, centerLon, 10f, 1_700_000_000_000L)

        val (items, fallback) = selectFavoriteItems(listOf(s1, s2), prices, prefs, loc, maxItems = 6)

        assertTrue(fallback)
        assertEquals(listOf(20L, 10L), items.map { it.station.idImpianto })
        assertTrue(items.all { it.distanceKm != null })
    }

    @Test
    fun `selectFavoriteItems returns no fallback for petrol`() {
        val prefs = UserPreferences(activeFuel = FuelCategory.BENZINA, serviceFilter = ServiceFilter.SELF_ONLY)
        val s1 = station(id = 10, lat = centerLat, lon = centerLon)
        val prices = listOf(price(10, FuelCategory.BENZINA, 1.800, isSelf = true))

        val (items, fallback) = selectFavoriteItems(listOf(s1), prices, prefs, location = null, maxItems = 6)

        assertFalse(fallback)
        assertEquals(1, items.size)
        assertEquals(null, items.first().distanceKm)
    }

    @Test
    fun `distanceSpec selects meters below 1km and km above`() {
        val (meters, meterUnit) = distanceSpec(0.45)
        assertEquals(450.0, meters, 0.1)
        assertEquals(Distance.UNIT_METERS, meterUnit)

        val (km, kmUnit) = distanceSpec(2.3)
        assertEquals(2.3, km, 0.001)
        assertEquals(Distance.UNIT_KILOMETERS_P1, kmUnit)
    }

    @Test
    fun `buildNavigationGeoUri returns geo scheme with station coordinates`() {
        val uri = buildNavigationGeoUri(station(1, 45.4642, 9.1900), "Stazione Prova")
        assertTrue(uri.startsWith("geo:45.464200,9.190000?q=45.464200,9.190000("))
    }
}
