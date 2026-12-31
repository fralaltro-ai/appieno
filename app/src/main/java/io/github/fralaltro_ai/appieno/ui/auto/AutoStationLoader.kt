package io.github.fralaltro_ai.appieno.ui.auto

import androidx.annotation.StringRes
import io.github.fralaltro_ai.appieno.AppContainer
import io.github.fralaltro_ai.appieno.R
import io.github.fralaltro_ai.appieno.data.local.StationPriceRow
import io.github.fralaltro_ai.appieno.data.local.toDomain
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
import io.github.fralaltro_ai.appieno.domain.util.Coverage
import io.github.fralaltro_ai.appieno.domain.util.GeoMath
import io.github.fralaltro_ai.appieno.domain.util.NavigationUriBuilder
import io.github.fralaltro_ai.appieno.ui.explore.RADIUS_CHOICES_KM
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.util.Locale

enum class AutoStationBadge(@StringRes val labelRes: Int) {
    BEST(R.string.auto_badge_best),
    CHEAPEST(R.string.auto_badge_cheapest),
    CLOSEST(R.string.auto_badge_closest),
    BEST_VALUE(R.string.auto_badge_best_value),
    TIER_LOW(R.string.auto_badge_price_low),
    TIER_MEDIUM(R.string.auto_badge_price_medium),
    TIER_HIGH(R.string.auto_badge_price_high)
}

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
        val favoritesOnly: Boolean,
        val badges: Map<Long, AutoStationBadge> = emptyMap()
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

/** Short all-caps words that are real acronyms; anything else, like "DI" or "VIA", is a normal word. */
private val LABEL_ACRONYMS =
    setOf("IP", "ENI", "API", "ERG", "SRL", "SPA", "SNC", "SAS", "SS", "SP", "SR", "GPL")
private val ROMAN_NUMERAL = Regex("X{0,3}(IX|IV|V?I{0,3})")
private val WORD = Regex("\\p{L}+")

/** Title case for the all-caps MIMIT texts. Mixed case is kept as received. */
internal fun formatAutoLabel(raw: String, locale: Locale = Locale.ITALIAN): String {
    val text = raw.trim().replace(Regex("\\s+"), " ")
    val allUpper = text.none(Char::isLowerCase)
    val allLower = text.none(Char::isUpperCase)
    if (!allUpper && !allLower) return text

    return text.split(" ").joinToString(" ") { token ->
        if (token.contains('.') || token.any(Char::isDigit)) {
            token
        } else {
            WORD.replace(token) { match ->
                val word = match.value
                val upper = word.uppercase(Locale.ROOT)
                val isProvince = word.length == 2 && token.contains("($word)")
                if (isProvince || upper in LABEL_ACRONYMS || ROMAN_NUMERAL.matches(upper)) {
                    upper
                } else {
                    word.lowercase(locale).replaceFirstChar { it.uppercase(locale) }
                }
            }
        }
    }
}

/**
 * Badges compare every station found, so [items] must be the full list and not only the rows shown.
 * [includeTiers] is false where the price tier is not computed, as in the favorites.
 */
internal fun computeAutoBadges(
    items: List<StationWithPrice>,
    sortMode: SortMode,
    includeTiers: Boolean = true
): Map<Long, AutoStationBadge> {
    if (items.size < 2) return emptyMap()

    val cheapestId = items.minWithOrNull(
        compareBy<StationWithPrice>({ it.selectedPrice.price }, { it.distanceKm ?: Double.MAX_VALUE })
    )?.station?.idImpianto

    val closestId = items
        .filter { it.distanceKm != null }
        .minByOrNull { it.distanceKm!! }
        ?.station?.idImpianto

    val bestValueId = if (sortMode == SortMode.CONVENIENCE_ASC) {
        items.filter { it.estimatedTotalCost != null }
            .minByOrNull { it.estimatedTotalCost!! }
            ?.station?.idImpianto
    } else {
        null
    }

    return items.mapNotNull { item ->
        val id = item.station.idImpianto
        val badge = when {
            id == bestValueId -> AutoStationBadge.BEST_VALUE
            id == cheapestId && id == closestId -> AutoStationBadge.BEST
            id == cheapestId -> AutoStationBadge.CHEAPEST
            id == closestId -> AutoStationBadge.CLOSEST
            !includeTiers -> return@mapNotNull null
            else -> when (item.priceTier) {
                PriceTier.CHEAP -> AutoStationBadge.TIER_LOW
                PriceTier.MEDIUM -> AutoStationBadge.TIER_MEDIUM
                PriceTier.EXPENSIVE -> AutoStationBadge.TIER_HIGH
            }
        }
        id to badge
    }.toMap()
}

/** Same choices as the phone, because the preference is shared. */
internal fun nextRadiusKm(current: Int): Int =
    RADIUS_CHOICES_KM.firstOrNull { it > current } ?: RADIUS_CHOICES_KM.first()

/** LPG skips self-service, which the mandatory rule would turn into attended anyway. */
internal fun nextServiceFilter(current: ServiceFilter, fuel: FuelCategory): ServiceFilter = when (current) {
    ServiceFilter.ALL ->
        if (fuel == FuelCategory.GPL) ServiceFilter.SERVED_ONLY else ServiceFilter.SELF_ONLY
    ServiceFilter.SELF_ONLY ->
        if (fuel == FuelCategory.GPL) ServiceFilter.ALL else ServiceFilter.SERVED_ONLY
    ServiceFilter.SERVED_ONLY -> ServiceFilter.ALL
}

internal fun filterNearbyCandidates(
    useCase: FilterStationsUseCase,
    candidates: List<StationPriceCandidate>,
    prefs: UserPreferences,
    centerLat: Double,
    centerLon: Double,
    favoriteIds: Set<Long>
): Pair<List<StationWithPrice>, Boolean> {
    val result = useCase.execute(
        candidates = candidates,
        prefs = prefs,
        centerLat = centerLat,
        centerLon = centerLon,
        favoriteIds = favoriteIds
    )
    return result.items to result.gplSelfFallbackActive
}

internal fun selectFavoriteItems(
    stations: List<Station>,
    prices: List<FuelPrice>,
    prefs: UserPreferences,
    location: UserLocation?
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
    return sorted to gplSelfFallbackActive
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
            favoriteIds = favoriteIds
        )
        AutoStationsState.Loaded(
            items = items.take(maxItems),
            prefs = prefs,
            extractionDate = extractionDate,
            gplSelfFallbackActive = gplFallback,
            favoritesOnly = false,
            badges = computeAutoBadges(items, prefs.sortMode)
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
            location = location
        )
        AutoStationsState.Loaded(
            items = items.take(maxItems),
            prefs = prefs,
            extractionDate = extractionDate,
            gplSelfFallbackActive = gplFallback,
            favoritesOnly = true,
            badges = computeAutoBadges(items, prefs.sortMode, includeTiers = false)
        )
    }
}
