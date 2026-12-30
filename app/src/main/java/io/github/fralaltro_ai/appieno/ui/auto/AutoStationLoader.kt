package io.github.fralaltro_ai.appieno.ui.auto

import androidx.car.app.model.Distance
import io.github.fralaltro_ai.appieno.AppContainer
import io.github.fralaltro_ai.appieno.data.local.StationPriceRow
import io.github.fralaltro_ai.appieno.data.local.toDomain
import io.github.fralaltro_ai.appieno.data.location.UserLocation
import io.github.fralaltro_ai.appieno.domain.model.FuelCategory
import io.github.fralaltro_ai.appieno.domain.model.FuelPrice
import io.github.fralaltro_ai.appieno.domain.model.PriceTier
import io.github.fralaltro_ai.appieno.domain.model.ServiceFilter
import io.github.fralaltro_ai.appieno.domain.model.Station
import io.github.fralaltro_ai.appieno.domain.model.StationWithPrice
import io.github.fralaltro_ai.appieno.domain.model.UserPreferences
import io.github.fralaltro_ai.appieno.domain.usecase.FilterStationsUseCase
import io.github.fralaltro_ai.appieno.domain.usecase.StationPriceCandidate
import io.github.fralaltro_ai.appieno.domain.util.Coverage
import io.github.fralaltro_ai.appieno.domain.util.GeoMath
import io.github.fralaltro_ai.appieno.domain.util.NavigationUriBuilder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

sealed interface AutoStationsState {
    data object Loading : AutoStationsState
    data object NoData : AutoStationsState
    data object PermissionDenied : AutoStationsState
    data object ProviderDisabled : AutoStationsState
    data object Unavailable : AutoStationsState
    data object OutsideItaly : AutoStationsState

    data class Loaded(
        val items: List<StationWithPrice>,
        val prefs: UserPreferences,
        val extractionDate: String?,
        val gplSelfFallbackActive: Boolean,
        val centerLocation: UserLocation?,
        val favoritesOnly: Boolean
    ) : AutoStationsState
}

internal fun StationPriceRow.toCandidate(): StationPriceCandidate = StationPriceCandidate(
    station = Station(
        idImpianto = idImpianto,
        gestore = gestore,
        bandiera = bandiera,
        tipoImpianto = tipoImpianto,
        nomeImpianto = nomeImpianto,
        indirizzo = indirizzo,
        comune = comune,
        provincia = provincia,
        lat = lat,
        lon = lon,
        isWhitePump = isWhitePump
    ),
    price = FuelPrice(
        idImpianto = idImpianto,
        descCarburante = descCarburante,
        fuelCategory = FuelCategory.entries.firstOrNull { it.name == fuelCategory } ?: FuelCategory.ALTRO,
        isSpecial = isSpecial,
        price = price,
        isSelf = isSelf,
        updatedAtMillis = updatedAtMillis
    )
)

internal fun buildNavigationGeoUri(station: Station, label: String): String =
    NavigationUriBuilder.buildGeoUriString(station.lat, station.lon, label)

internal fun distanceSpec(distanceKm: Double): Pair<Double, Int> =
    if (distanceKm < 1.0) {
        (distanceKm * 1000.0).coerceAtLeast(10.0) to Distance.UNIT_METERS
    } else {
        distanceKm to Distance.UNIT_KILOMETERS_P1
    }

internal fun filterNearbyCandidates(
    useCase: FilterStationsUseCase,
    candidates: List<StationPriceCandidate>,
    prefs: UserPreferences,
    centerLat: Double,
    centerLon: Double,
    favoriteIds: Set<Long>,
    maxItems: Int
): Pair<List<StationWithPrice>, Boolean> {
    val result = useCase.execute(
        candidates = candidates,
        prefs = prefs,
        centerLat = centerLat,
        centerLon = centerLon,
        favoriteIds = favoriteIds
    )
    return result.items.take(maxItems.coerceAtLeast(1)) to result.gplSelfFallbackActive
}

internal fun selectFavoriteItems(
    stations: List<Station>,
    prices: List<FuelPrice>,
    prefs: UserPreferences,
    location: UserLocation?,
    maxItems: Int
): Pair<List<StationWithPrice>, Boolean> {
    val gplSelfFallbackActive =
        prefs.activeFuel == FuelCategory.GPL && prefs.serviceFilter == ServiceFilter.SELF_ONLY
    val effectiveService =
        if (gplSelfFallbackActive) ServiceFilter.SERVED_ONLY else prefs.serviceFilter

    val pricesByStation = prices.groupBy { it.idImpianto }
    val items = stations.mapNotNull { station ->
        val matching = pricesByStation[station.idImpianto].orEmpty()
            .filter { it.fuelCategory == prefs.activeFuel }
            .filter { prefs.includeSpecialFuels || !it.isSpecial }
            .filter {
                when (effectiveService) {
                    ServiceFilter.ALL -> true
                    ServiceFilter.SELF_ONLY -> it.isSelf
                    ServiceFilter.SERVED_ONLY -> !it.isSelf
                }
            }
        val bestPrice = matching.minWithOrNull(
            compareBy<FuelPrice>({ it.price }, { if (it.isSelf) 0 else 1 }, { -it.updatedAtMillis })
        ) ?: return@mapNotNull null

        val distanceKm = location?.let {
            GeoMath.haversineKm(it.lat, it.lon, station.lat, station.lon)
        }
        StationWithPrice(
            station = station,
            selectedPrice = bestPrice,
            distanceKm = distanceKm,
            routeKm = null,
            deltaFromAverage = null,
            priceTier = PriceTier.MEDIUM,
            estimatedTotalCost = null,
            isFavorite = true
        )
    }

    val sorted = items.sortedWith(
        compareBy<StationWithPrice>({ it.selectedPrice.price }, { it.distanceKm ?: Double.MAX_VALUE })
    )
    return sorted.take(maxItems.coerceAtLeast(1)) to gplSelfFallbackActive
}

object AutoStationLoader {

    suspend fun loadNearby(
        container: AppContainer,
        location: UserLocation,
        maxItems: Int
    ): AutoStationsState = withContext(Dispatchers.IO) {
        if (container.fuelDao.getStationCount() == 0) {
            return@withContext AutoStationsState.NoData
        }
        if (!Coverage.isInside(location.lat, location.lon)) {
            return@withContext AutoStationsState.OutsideItaly
        }
        val prefs = container.preferencesRepository.preferences.first()
        val favoriteIds = container.fuelDao.getFavoriteIds().toSet()
        val extractionDate = container.fuelDao.getSyncMetadata()?.extractionDate
        val box = GeoMath.boundingBox(location.lat, location.lon, prefs.radiusKm.toDouble())
        val candidates = container.fuelDao.getStationsWithPricesInBounds(
            minLat = box.minLat,
            maxLat = box.maxLat,
            minLon = box.minLon,
            maxLon = box.maxLon,
            fuelCategory = prefs.activeFuel.name
        ).map { it.toCandidate() }

        val (items, gplFallback) = filterNearbyCandidates(
            useCase = container.filterStationsUseCase,
            candidates = candidates,
            prefs = prefs,
            centerLat = location.lat,
            centerLon = location.lon,
            favoriteIds = favoriteIds,
            maxItems = maxItems
        )
        AutoStationsState.Loaded(
            items = items,
            prefs = prefs,
            extractionDate = extractionDate,
            gplSelfFallbackActive = gplFallback,
            centerLocation = location,
            favoritesOnly = false
        )
    }

    suspend fun loadFavorites(
        container: AppContainer,
        location: UserLocation?,
        maxItems: Int
    ): AutoStationsState = withContext(Dispatchers.IO) {
        if (container.fuelDao.getStationCount() == 0) {
            return@withContext AutoStationsState.NoData
        }
        val prefs = container.preferencesRepository.preferences.first()
        val extractionDate = container.fuelDao.getSyncMetadata()?.extractionDate
        val stations = container.fuelDao.observeFavoriteStations().first().map { it.toDomain() }
        val prices = container.fuelDao.observeFavoritePrices().first().map { it.toDomain() }

        val (items, gplFallback) = selectFavoriteItems(
            stations = stations,
            prices = prices,
            prefs = prefs,
            location = location,
            maxItems = maxItems
        )
        AutoStationsState.Loaded(
            items = items,
            prefs = prefs,
            extractionDate = extractionDate,
            gplSelfFallbackActive = gplFallback,
            centerLocation = location,
            favoritesOnly = true
        )
    }
}
