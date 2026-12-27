package io.github.fralaltro_ai.appieno.domain.usecase

import io.github.fralaltro_ai.appieno.domain.model.FreshnessFilter
import io.github.fralaltro_ai.appieno.domain.model.FuelCategory
import io.github.fralaltro_ai.appieno.domain.model.FuelPrice
import io.github.fralaltro_ai.appieno.domain.model.PriceTier
import io.github.fralaltro_ai.appieno.domain.model.RoadTypeFilter
import io.github.fralaltro_ai.appieno.domain.model.RoutePoint
import io.github.fralaltro_ai.appieno.domain.model.ServiceFilter
import io.github.fralaltro_ai.appieno.domain.model.SortMode
import io.github.fralaltro_ai.appieno.domain.model.Station
import io.github.fralaltro_ai.appieno.domain.model.UserPreferences
import io.github.fralaltro_ai.appieno.domain.util.BoundingBox
import io.github.fralaltro_ai.appieno.domain.util.GeoMath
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
        descCarburante = cat.name,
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

    @Test
    fun `route corridor filters stations within distance from polyline`() {
        val route = listOf(
            RoutePoint(45.0, 9.0),
            RoutePoint(45.0, 10.0)
        )
        val onRoute = station(1, lat = 45.008, lon = 9.5) // ~0.9 km north of route
        val offRoute = station(2, lat = 45.06, lon = 9.5) // ~6.7 km north of route
        val candidates = listOf(
            StationPriceCandidate(onRoute, price(1, FuelCategory.GPL, 0.719, isSelf = false)),
            StationPriceCandidate(offRoute, price(2, FuelCategory.GPL, 0.689, isSelf = false))
        )
        val prefs = UserPreferences(activeFuel = FuelCategory.GPL, radiusKm = 2)
        val result = useCase.execute(
            candidates = candidates,
            prefs = prefs,
            centerLat = 45.0,
            centerLon = 9.0,
            favoriteIds = emptySet(),
            nowMillis = now,
            routeLine = GeoMath.routeLine(route),
            routeCorridorKm = 2.0
        )

        assertEquals(1, result.items.size)
        assertEquals(1L, result.items.first().station.idImpianto)
        assertTrue((result.items.first().distanceKm ?: 99.0) <= 2.0)
    }

    @Test
    fun `distance sort follows the travel order along a route`() {
        val route = listOf(RoutePoint(45.0, 9.0), RoutePoint(45.0, 10.0))
        val late = station(1, lat = 45.0, lon = 9.8) // on the road, but near the end
        val early = station(2, lat = 45.008, lon = 9.2) // 0.9 km off the road, met first
        val result = useCase.execute(
            candidates = listOf(late, early).map {
                StationPriceCandidate(it, price(it.idImpianto, FuelCategory.GASOLIO, 1.7, isSelf = true))
            },
            prefs = UserPreferences(activeFuel = FuelCategory.GASOLIO, sortMode = SortMode.DISTANCE_ASC),
            centerLat = 45.0,
            centerLon = 9.0,
            favoriteIds = emptySet(),
            nowMillis = now,
            routeLine = GeoMath.routeLine(route),
            routeCorridorKm = 2.0
        )

        assertEquals(listOf(2L, 1L), result.items.map { it.station.idImpianto })
        assertEquals(15.7, result.items[0].routeKm ?: 0.0, 0.2)
        assertEquals(0.89, result.items[0].distanceKm ?: 0.0, 0.02)
    }

    @Test
    fun `framed area replaces the radius and keeps the GPL rule`() {
        val box = BoundingBox(minLat = 45.0, maxLat = 46.0, minLon = 9.0, maxLon = 9.5)
        val candidates = listOf(
            // About 45 km away: outside the radius, inside the area.
            StationPriceCandidate(station(1, lat = 45.87), price(1, FuelCategory.GPL, 0.689, isSelf = false)),
            // About 24 km away on the other side of the edge.
            StationPriceCandidate(station(2, lon = 9.51), price(2, FuelCategory.GPL, 0.6, isSelf = false))
        )
        val prefs = UserPreferences(serviceFilter = ServiceFilter.SELF_ONLY, radiusKm = 30)

        val framed = useCase.execute(candidates, prefs, centerLat, centerLon, emptySet(), now, searchBox = box)
        assertEquals(listOf(1L), framed.items.map { it.station.idImpianto })
        assertTrue(framed.gplSelfFallbackActive)

        val around = useCase.execute(candidates, prefs, centerLat, centerLon, emptySet(), now)
        assertEquals(listOf(2L), around.items.map { it.station.idImpianto })
    }

    @Test
    fun `an area without stations is told apart from filters that hide them all`() {
        val candidates = listOf(StationPriceCandidate(station(1), price(1, FuelCategory.GPL, 0.7, isSelf = false)))
        fun find(prefs: UserPreferences, lat: Double = centerLat) =
            useCase.execute(candidates, prefs, lat, centerLon, emptySet(), now)

        val tooStrict = find(UserPreferences(maxPrice = 0.5))
        assertTrue(tooStrict.items.isEmpty())
        assertTrue(tooStrict.hasStationsInArea)

        val elsewhere = find(UserPreferences(), lat = 47.0)
        assertTrue(elsewhere.items.isEmpty())
        assertFalse(elsewhere.hasStationsInArea)
    }
}
