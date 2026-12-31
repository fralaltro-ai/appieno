package io.github.fralaltro_ai.appieno.ui.auto

import io.github.fralaltro_ai.appieno.data.local.StationPriceRow
import io.github.fralaltro_ai.appieno.data.location.UserLocation
import io.github.fralaltro_ai.appieno.domain.model.FuelCategory
import io.github.fralaltro_ai.appieno.domain.model.FuelPrice
import io.github.fralaltro_ai.appieno.domain.model.PriceTier
import io.github.fralaltro_ai.appieno.domain.model.ServiceFilter
import io.github.fralaltro_ai.appieno.domain.model.SortMode
import io.github.fralaltro_ai.appieno.domain.model.Station
import io.github.fralaltro_ai.appieno.domain.model.StationWithPrice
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
    fun `filterNearbyCandidates applies GPL self fallback and circular radius`() {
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
            favoriteIds = emptySet()
        )

        assertTrue(fallback)
        assertEquals(listOf(3L, 2L), items.map { it.station.idImpianto })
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

        val (items, fallback) = selectFavoriteItems(listOf(s1, s2), prices, prefs, loc)

        assertTrue(fallback)
        assertEquals(listOf(20L, 10L), items.map { it.station.idImpianto })
        assertTrue(items.all { it.distanceKm != null })
    }

    @Test
    fun `selectFavoriteItems returns no fallback for petrol`() {
        val prefs = UserPreferences(activeFuel = FuelCategory.BENZINA, serviceFilter = ServiceFilter.SELF_ONLY)
        val s1 = station(id = 10, lat = centerLat, lon = centerLon)
        val prices = listOf(price(10, FuelCategory.BENZINA, 1.800, isSelf = true))

        val (items, fallback) = selectFavoriteItems(listOf(s1), prices, prefs, location = null)

        assertFalse(fallback)
        assertEquals(1, items.size)
        assertEquals(null, items.first().distanceKm)
    }

    private fun item(
        id: Long,
        p: Double,
        km: Double?,
        tier: PriceTier,
        total: Double? = null
    ) = StationWithPrice(
        station = station(id, centerLat, centerLon),
        selectedPrice = price(id, FuelCategory.BENZINA, p, isSelf = true),
        distanceKm = km,
        routeKm = null,
        deltaFromAverage = null,
        priceTier = tier,
        estimatedTotalCost = total,
        isFavorite = false
    )

    @Test
    fun `computeAutoBadges marks best, cheapest, closest and tiers`() {
        val sameBest = listOf(
            item(1, 1.70, 1.0, PriceTier.CHEAP),
            item(2, 1.85, 3.0, PriceTier.EXPENSIVE)
        )
        assertEquals(AutoStationBadge.BEST, computeAutoBadges(sameBest, SortMode.PRICE_ASC)[1L])
        assertEquals(AutoStationBadge.TIER_HIGH, computeAutoBadges(sameBest, SortMode.PRICE_ASC)[2L])

        val distinct = listOf(
            item(1, 1.70, 5.0, PriceTier.CHEAP),
            item(2, 1.75, 1.0, PriceTier.MEDIUM, total = 59.0),
            item(3, 1.80, 3.0, PriceTier.MEDIUM, total = 62.0),
            item(4, 1.95, 4.0, PriceTier.EXPENSIVE, total = 68.0)
        )
        val byPrice = computeAutoBadges(distinct, SortMode.PRICE_ASC)
        assertEquals(AutoStationBadge.CHEAPEST, byPrice[1L])
        assertEquals(AutoStationBadge.CLOSEST, byPrice[2L])
        assertEquals(AutoStationBadge.TIER_MEDIUM, byPrice[3L])
        assertEquals(AutoStationBadge.TIER_HIGH, byPrice[4L])

        val withBestValue = listOf(
            item(1, 1.70, 8.0, PriceTier.CHEAP, total = 65.0),
            item(2, 1.90, 1.0, PriceTier.EXPENSIVE, total = 64.0),
            item(3, 1.75, 2.0, PriceTier.MEDIUM, total = 60.0)
        )
        val byConvenience = computeAutoBadges(withBestValue, SortMode.CONVENIENCE_ASC)
        assertEquals(AutoStationBadge.CHEAPEST, byConvenience[1L])
        assertEquals(AutoStationBadge.CLOSEST, byConvenience[2L])
        assertEquals(AutoStationBadge.BEST_VALUE, byConvenience[3L])
    }

    @Test
    fun `computeAutoBadges puts best value first when sorting by total cost`() {
        val items = listOf(
            item(1, 1.70, 1.0, PriceTier.CHEAP, total = 60.0),
            item(2, 1.85, 3.0, PriceTier.EXPENSIVE, total = 65.0)
        )
        assertEquals(AutoStationBadge.BEST_VALUE, computeAutoBadges(items, SortMode.CONVENIENCE_ASC)[1L])
        assertEquals(AutoStationBadge.BEST, computeAutoBadges(items, SortMode.PRICE_ASC)[1L])
    }

    @Test
    fun `computeAutoBadges needs two stations and hides tiers for favorites`() {
        val single = listOf(item(1, 1.70, 1.0, PriceTier.CHEAP))
        assertTrue(computeAutoBadges(single, SortMode.PRICE_ASC).isEmpty())

        val favorites = listOf(
            item(1, 1.70, null, PriceTier.MEDIUM),
            item(2, 1.85, null, PriceTier.MEDIUM)
        )
        assertEquals(
            mapOf(1L to AutoStationBadge.CHEAPEST),
            computeAutoBadges(favorites, SortMode.PRICE_ASC, includeTiers = false)
        )
    }

    @Test
    fun `nextRadiusKm and nextServiceFilter cycle values`() {
        assertEquals(listOf(5, 10, 20, 50, 2), listOf(2, 5, 10, 20, 50).map(::nextRadiusKm))

        val petrol = FuelCategory.BENZINA
        assertEquals(ServiceFilter.SELF_ONLY, nextServiceFilter(ServiceFilter.ALL, petrol))
        assertEquals(ServiceFilter.SERVED_ONLY, nextServiceFilter(ServiceFilter.SELF_ONLY, petrol))
        assertEquals(ServiceFilter.ALL, nextServiceFilter(ServiceFilter.SERVED_ONLY, petrol))

        val lpg = FuelCategory.GPL
        assertEquals(ServiceFilter.SERVED_ONLY, nextServiceFilter(ServiceFilter.ALL, lpg))
        assertEquals(ServiceFilter.ALL, nextServiceFilter(ServiceFilter.SELF_ONLY, lpg))
        assertEquals(ServiceFilter.ALL, nextServiceFilter(ServiceFilter.SERVED_ONLY, lpg))
    }

    @Test
    fun `buildNavigationGeoUri returns geo scheme with station coordinates`() {
        val uri = buildNavigationGeoUri(station(1, 45.4642, 9.1900), "Stazione Prova")
        assertTrue(uri.startsWith("geo:45.464200,9.190000?q=45.464200,9.190000("))
    }

    @Test
    fun `formatAutoLabel normalizes uniform case and preserves acronyms and mixed case`() {
        assertEquals("Cernusco Lombardone", formatAutoLabel("CERNUSCO LOMBARDONE"))
        assertEquals("L'Aquila", formatAutoLabel("L'AQUILA"))
        assertEquals("Luca", formatAutoLabel("luca"))
        assertEquals("G.S.S.", formatAutoLabel("G.S.S."))
        assertEquals("IP", formatAutoLabel("IP"))
        assertEquals("Q8", formatAutoLabel("Q8"))
        assertEquals("ENI", formatAutoLabel("ENI"))
        assertEquals("Esso Express", formatAutoLabel("Esso Express"))
        assertEquals("", formatAutoLabel("  "))
    }

    @Test
    fun `formatAutoLabel treats short words as words and keeps numerals and provinces`() {
        assertEquals("Sesto San Giovanni", formatAutoLabel("SESTO SAN GIOVANNI"))
        assertEquals("Via Roma, 12", formatAutoLabel("VIA ROMA, 12"))
        assertEquals("La Spezia", formatAutoLabel("LA SPEZIA"))
        assertEquals("Stazione (MI)", formatAutoLabel("STAZIONE (MI)"))
        assertEquals("Bolzano/Bozen", formatAutoLabel("BOLZANO/BOZEN"))
        assertEquals("Via XX Settembre", formatAutoLabel("VIA XX SETTEMBRE"))
        assertEquals("Tamoil SRL", formatAutoLabel("TAMOIL SRL"))
    }
}
