package io.github.prezzopieno.domain.usecase

import io.github.prezzopieno.domain.model.FreshnessFilter
import io.github.prezzopieno.domain.model.FuelCategory
import io.github.prezzopieno.domain.model.FuelPrice
import io.github.prezzopieno.domain.model.PriceTier
import io.github.prezzopieno.domain.model.RoadTypeFilter
import io.github.prezzopieno.domain.model.ServiceFilter
import io.github.prezzopieno.domain.model.SortMode
import io.github.prezzopieno.domain.model.Station
import io.github.prezzopieno.domain.model.UserPreferences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FilterStationsUseCaseTest {
    private val useCase = FilterStationsUseCase()
    private val now = 1_766_476_800_000L // fixed reference millis
    private val centerLat = 45.4642
    private val centerLon = 9.1900

    private fun station(
        id: Long,
        bandiera: String = "Eni",
        tipo: String = "Stradale",
        lat: Double = centerLat,
        lon: Double = centerLon,
        white: Boolean = false
    ) = Station(
        idImpianto = id,
        gestore = "Gestore $id",
        bandiera = bandiera,
        tipoImpianto = tipo,
        nomeImpianto = "Impianto $id",
        indirizzo = "Via Test $id",
        comune = "Milano",
        provincia = "MI",
        lat = lat,
        lon = lon,
        isWhitePump = white
    )

    private fun price(
        id: Long,
        cat: FuelCategory,
        value: Double,
        isSelf: Boolean,
        isSpecial: Boolean = false,
        ageDays: Long = 0
    ) = FuelPrice(
        idImpianto = id,
        descCarburante = cat.label,
        fuelCategory = cat,
        isSpecial = isSpecial,
        price = value,
        isSelf = isSelf,
        updatedAtMillis = now - ageDays * 24L * 60L * 60L * 1000L
    )

    @Test
    fun `GPL with SELF_ONLY filter automatically falls back to served with flag active`() {
        val candidates = listOf(
            StationPriceCandidate(station(1), price(1, FuelCategory.GPL, 0.689, isSelf = false)),
            StationPriceCandidate(station(2), price(2, FuelCategory.GPL, 0.719, isSelf = false))
        )
        val prefs = UserPreferences(
            activeFuel = FuelCategory.GPL,
            serviceFilter = ServiceFilter.SELF_ONLY
        )

        val result = useCase.execute(candidates, prefs, centerLat, centerLon, emptySet(), now)

        assertTrue(result.gplSelfFallbackActive)
        assertEquals(2, result.items.size)
        assertEquals(0.689, result.items.first().selectedPrice.price, 0.0001)
    }

    @Test
    fun `specials excluded by default and included when enabled`() {
        val candidates = listOf(
            StationPriceCandidate(station(1), price(1, FuelCategory.BENZINA, 1.799, isSelf = true, isSpecial = false)),
            StationPriceCandidate(station(2), price(2, FuelCategory.BENZINA, 1.749, isSelf = true, isSpecial = true))
        )
        val withoutSpecial = useCase.execute(
            candidates,
            UserPreferences(activeFuel = FuelCategory.BENZINA, includeSpecialFuels = false),
            centerLat,
            centerLon,
            emptySet(),
            now
        )
        assertEquals(1, withoutSpecial.items.size)
        assertEquals(1L, withoutSpecial.items.first().station.idImpianto)

        val withSpecial = useCase.execute(
            candidates,
            UserPreferences(activeFuel = FuelCategory.BENZINA, includeSpecialFuels = true),
            centerLat,
            centerLon,
            emptySet(),
            now
        )
        assertEquals(2, withSpecial.items.size)
        assertEquals(2L, withSpecial.items.first().station.idImpianto)
    }

    @Test
    fun `tiers, road type, white pumps and freshness filters work accurately`() {
        val candidates = listOf(
            StationPriceCandidate(station(1, bandiera = "Pompe Bianche", white = true), price(1, FuelCategory.GASOLIO, 1.60, true, ageDays = 1)),
            StationPriceCandidate(station(2, bandiera = "Eni"), price(2, FuelCategory.GASOLIO, 1.70, true, ageDays = 1)),
            StationPriceCandidate(station(3, bandiera = "Q8"), price(3, FuelCategory.GASOLIO, 1.80, true, ageDays = 1)),
            StationPriceCandidate(station(4, bandiera = "IP", tipo = "Autostradale"), price(4, FuelCategory.GASOLIO, 1.95, true, ageDays = 1)),
            StationPriceCandidate(station(5, bandiera = "Tamoil"), price(5, FuelCategory.GASOLIO, 1.50, true, ageDays = 10))
        )
        val prefs = UserPreferences(
            activeFuel = FuelCategory.GASOLIO,
            roadTypeFilter = RoadTypeFilter.STRADALE,
            freshnessFilter = FreshnessFilter.LAST_3_DAYS,
            sortMode = SortMode.PRICE_ASC
        )
        val result = useCase.execute(candidates, prefs, centerLat, centerLon, setOf(2L), now)

        assertFalse(result.gplSelfFallbackActive)
        assertEquals(3, result.items.size)
        assertEquals(PriceTier.CHEAP, result.items[0].priceTier)
        assertEquals(PriceTier.MEDIUM, result.items[1].priceTier)
        assertEquals(PriceTier.EXPENSIVE, result.items[2].priceTier)
        assertTrue(result.items[1].isFavorite)

        val whiteOnly = useCase.execute(
            candidates,
            prefs.copy(whitePumpsOnly = true),
            centerLat,
            centerLon,
            emptySet(),
            now
        )
        assertEquals(1, whiteOnly.items.size)
        assertEquals(1L, whiteOnly.items.first().station.idImpianto)
    }

    @Test
    fun `sort by convenience prefers closer station when detour wipes out savings`() {
        val near = station(1, lat = centerLat + 0.002, lon = centerLon) // ~0.2 km
        val far = station(2, lat = centerLat + 0.08, lon = centerLon) // ~8.9 km
        val candidates = listOf(
            StationPriceCandidate(near, price(1, FuelCategory.BENZINA, 1.75, true)),
            StationPriceCandidate(far, price(2, FuelCategory.BENZINA, 1.72, true))
        )
        val prefs = UserPreferences(
            activeFuel = FuelCategory.BENZINA,
            radiusKm = 20,
            sortMode = SortMode.CONVENIENCE_ASC,
            tankLiters = 35,
            consumptionKmPerL = 14.0
        )
        val result = useCase.execute(candidates, prefs, centerLat, centerLon, emptySet(), now)
        assertEquals(1L, result.items.first().station.idImpianto)
    }
}
