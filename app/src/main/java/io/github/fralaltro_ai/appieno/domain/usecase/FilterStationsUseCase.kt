package io.github.fralaltro_ai.appieno.domain.usecase

import io.github.fralaltro_ai.appieno.domain.model.FilterResult
import io.github.fralaltro_ai.appieno.domain.model.FuelCategory
import io.github.fralaltro_ai.appieno.domain.model.FuelPrice
import io.github.fralaltro_ai.appieno.domain.model.PriceTier
import io.github.fralaltro_ai.appieno.domain.model.RoadTypeFilter
import io.github.fralaltro_ai.appieno.domain.model.RouteLine
import io.github.fralaltro_ai.appieno.domain.model.ServiceFilter
import io.github.fralaltro_ai.appieno.domain.model.SortMode
import io.github.fralaltro_ai.appieno.domain.model.Station
import io.github.fralaltro_ai.appieno.domain.model.StationWithPrice
import io.github.fralaltro_ai.appieno.domain.model.UserPreferences
import io.github.fralaltro_ai.appieno.domain.model.ZoneStats
import io.github.fralaltro_ai.appieno.domain.util.BoundingBox
import io.github.fralaltro_ai.appieno.domain.util.ConvenienceCalculator
import io.github.fralaltro_ai.appieno.domain.util.GeoMath

data class StationPriceCandidate(
    val station: Station,
    val price: FuelPrice
)

class FilterStationsUseCase {

    private data class Match(
        val station: Station,
        val price: FuelPrice,
        val distanceKm: Double,
        val routeKm: Double?
    )

    fun execute(
        candidates: List<StationPriceCandidate>,
        prefs: UserPreferences,
        centerLat: Double,
        centerLon: Double,
        favoriteIds: Set<Long>,
        nowMillis: Long = System.currentTimeMillis(),
        routeLine: RouteLine? = null,
        routeCorridorKm: Double = 0.0,
        /** Area framed on the map: it replaces the radius of the filters. */
        searchBox: BoundingBox? = null
    ): FilterResult {
        // Mandatory Italy GPL rule: if user selected "Solo Self" on GPL,
        // automatically fall back to "Servito" instead of showing an empty list.
        val gplSelfFallbackActive =
            prefs.activeFuel == FuelCategory.GPL && prefs.serviceFilter == ServiceFilter.SELF_ONLY

        val effectiveServiceFilter = if (gplSelfFallbackActive) {
            ServiceFilter.SERVED_ONLY
        } else {
            prefs.serviceFilter
        }

        val maxAgeMillis = prefs.freshnessFilter.maxAgeDays?.let { it * 24L * 60L * 60L * 1000L }

        var hasStationsInArea = false

        // Available brands inside radius & fuel category before brand filter is applied
        val baseFiltered = candidates.mapNotNull { candidate ->
            val price = candidate.price
            if (price.fuelCategory != prefs.activeFuel) return@mapNotNull null

            val station = candidate.station
            val projection = routeLine?.let { GeoMath.projectOnRoute(station.lat, station.lon, it) }
            val distanceKm = projection?.distanceKm
                ?: GeoMath.haversineKm(centerLat, centerLon, station.lat, station.lon)
            val isInArea = when {
                routeLine != null -> distanceKm <= routeCorridorKm
                searchBox != null -> searchBox.contains(station.lat, station.lon)
                else -> distanceKm <= prefs.radiusKm
            }
            if (!isInArea) return@mapNotNull null
            hasStationsInArea = true

            if (!prefs.includeSpecialFuels && price.isSpecial) return@mapNotNull null

            when (prefs.roadTypeFilter) {
                RoadTypeFilter.ALL -> Unit
                RoadTypeFilter.STRADALE -> if (station.isHighway) return@mapNotNull null
                RoadTypeFilter.AUTOSTRADALE -> if (!station.isHighway) return@mapNotNull null
            }

            if (prefs.whitePumpsOnly && !station.isWhitePump) return@mapNotNull null

            if (maxAgeMillis != null && price.updatedAtMillis > 0L) {
                if (nowMillis - price.updatedAtMillis > maxAgeMillis) return@mapNotNull null
            }

            if (prefs.maxPrice != null && price.price > prefs.maxPrice) return@mapNotNull null

            Match(station, price, distanceKm, projection?.alongKm)
        }

        val availableBrands = baseFiltered
            .map { it.station.bandiera }
            .filter { it.isNotBlank() }
            .distinct()
            .sorted()

        val brandAndServiceFiltered = baseFiltered.filter { (station, price) ->
            val matchesBrand = if (prefs.selectedBrands.isEmpty() || prefs.whitePumpsOnly) {
                true
            } else {
                station.bandiera in prefs.selectedBrands
            }
            val matchesService = when (effectiveServiceFilter) {
                ServiceFilter.ALL -> true
                ServiceFilter.SELF_ONLY -> price.isSelf
                ServiceFilter.SERVED_ONLY -> !price.isSelf
            }
            matchesBrand && matchesService
        }

        // Keep best (lowest) matching price per station
        val bestPerStation = brandAndServiceFiltered
            .groupBy { it.station.idImpianto }
            .values
            .map { group ->
                group.minWith(
                    compareBy<Match>(
                        { it.price.price },
                        { if (it.price.isSelf) 0 else 1 },
                        { -it.price.updatedAtMillis }
                    )
                )
            }

        if (bestPerStation.isEmpty()) {
            return FilterResult(
                items = emptyList(),
                stats = ZoneStats(0, null, null, null, null, null),
                gplSelfFallbackActive = gplSelfFallbackActive,
                availableBrands = availableBrands,
                hasStationsInArea = hasStationsInArea
            )
        }

        val sortedPrices = bestPerStation.map { it.price.price }.sorted()
        val avg = sortedPrices.average()
        val min = sortedPrices.first()
        val max = sortedPrices.last()
        val p25 = percentile(sortedPrices, 0.25)
        val p75 = percentile(sortedPrices, 0.75)

        val items = bestPerStation.map { (station, price, distanceKm, routeKm) ->
            val tier = when {
                sortedPrices.size <= 2 -> if (price.price <= avg) PriceTier.CHEAP else PriceTier.EXPENSIVE
                price.price <= p25 -> PriceTier.CHEAP
                price.price >= p75 -> PriceTier.EXPENSIVE
                else -> PriceTier.MEDIUM
            }
            val estimatedTotal = ConvenienceCalculator.estimatedTotalCost(
                pricePerLiter = price.price,
                liters = prefs.tankLiters,
                distanceKm = distanceKm,
                consumptionKmPerL = prefs.consumptionKmPerL
            )
            StationWithPrice(
                station = station,
                selectedPrice = price,
                distanceKm = distanceKm,
                routeKm = routeKm,
                deltaFromAverage = price.price - avg,
                priceTier = tier,
                estimatedTotalCost = estimatedTotal,
                isFavorite = station.idImpianto in favoriteIds
            )
        }

        val sortedItems = when (prefs.sortMode) {
            SortMode.PRICE_ASC ->
                items.sortedWith(compareBy({ it.selectedPrice.price }, { it.distanceKm ?: Double.MAX_VALUE }))
            SortMode.DISTANCE_ASC ->
                items.sortedWith(compareBy({ it.routeKm ?: it.distanceKm ?: Double.MAX_VALUE }, { it.selectedPrice.price }))
            SortMode.CONVENIENCE_ASC ->
                items.sortedWith(compareBy({ it.estimatedTotalCost ?: Double.MAX_VALUE }, { it.selectedPrice.price }))
            SortMode.UPDATED_DESC ->
                items.sortedWith(compareByDescending<StationWithPrice> { it.selectedPrice.updatedAtMillis }.thenBy { it.selectedPrice.price })
        }

        return FilterResult(
            items = sortedItems,
            stats = ZoneStats(
                count = sortedItems.size,
                averagePrice = avg,
                minPrice = min,
                maxPrice = max,
                p25 = p25,
                p75 = p75
            ),
            gplSelfFallbackActive = gplSelfFallbackActive,
            availableBrands = availableBrands,
            hasStationsInArea = hasStationsInArea
        )
    }

    private fun percentile(sorted: List<Double>, p: Double): Double {
        if (sorted.isEmpty()) return 0.0
        if (sorted.size == 1) return sorted[0]
        val idx = p * (sorted.size - 1)
        val low = idx.toInt()
        val high = (low + 1).coerceAtMost(sorted.lastIndex)
        val weight = idx - low
        return sorted[low] * (1.0 - weight) + sorted[high] * weight
    }
}
