package io.github.fralaltro_ai.appieno.domain.model

import io.github.fralaltro_ai.appieno.domain.util.BoundingBox

data class Station(
    val idImpianto: Long,
    val gestore: String,
    val bandiera: String,
    val tipoImpianto: String,
    val nomeImpianto: String,
    val indirizzo: String,
    val comune: String,
    val provincia: String,
    val lat: Double,
    val lon: Double,
    val isWhitePump: Boolean
) {
    val isHighway: Boolean
        get() = tipoImpianto.equals("Autostradale", ignoreCase = true)

    val fullAddress: String
        get() = buildString {
            if (indirizzo.isNotBlank()) append(indirizzo)
            if (comune.isNotBlank()) {
                if (isNotEmpty()) append(", ")
                append(comune)
            }
            if (provincia.isNotBlank()) {
                if (isNotEmpty()) append(" ($provincia)") else append(provincia)
            }
        }
}

data class FuelPrice(
    val idImpianto: Long,
    val descCarburante: String,
    val fuelCategory: FuelCategory,
    val isSpecial: Boolean,
    val price: Double,
    val isSelf: Boolean,
    val updatedAtMillis: Long
)

data class StationWithPrice(
    val station: Station,
    val selectedPrice: FuelPrice,
    val distanceKm: Double?,
    /** Kilometres from the start of the active route, when there is one. */
    val routeKm: Double? = null,
    val deltaFromAverage: Double?,
    val priceTier: PriceTier,
    val estimatedTotalCost: Double?,
    val isFavorite: Boolean
)

data class ZoneStats(
    val count: Int,
    val averagePrice: Double?,
    val minPrice: Double?,
    val maxPrice: Double?,
    val p25: Double?,
    val p75: Double?
)

data class FilterResult(
    val items: List<StationWithPrice>,
    val stats: ZoneStats,
    val gplSelfFallbackActive: Boolean,
    val availableBrands: List<String>,
    /** False when nobody sells this fuel in the area, whatever the filters say. */
    val hasStationsInArea: Boolean
)

data class StationDetail(
    val station: Station,
    val prices: List<FuelPrice>,
    val isFavorite: Boolean
)

data class UserPreferences(
    val onboardingCompleted: Boolean = false,
    val primaryFuel: FuelCategory = FuelCategory.GPL,
    val secondaryFuel: FuelCategory? = FuelCategory.BENZINA,
    val activeFuel: FuelCategory = FuelCategory.GPL,
    val includeSpecialFuels: Boolean = false,
    val serviceFilter: ServiceFilter = ServiceFilter.ALL,
    val radiusKm: Int = 10,
    val roadTypeFilter: RoadTypeFilter = RoadTypeFilter.ALL,
    val selectedBrands: Set<String> = emptySet(),
    val whitePumpsOnly: Boolean = false,
    val freshnessFilter: FreshnessFilter = FreshnessFilter.ALL,
    val maxPrice: Double? = null,
    val sortMode: SortMode = SortMode.PRICE_ASC,
    val tankLiters: Int = 35,
    val consumptionKmPerL: Double = 14.0,
    val dailyWifiSyncEnabled: Boolean = false,
    val preferredNavPackage: String? = null,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    /** Until the notice about the online services used for routes is accepted, nothing is sent to them. */
    val routeNoticeAccepted: Boolean = false,
    /** The same for the search of a place, which has its own notice. */
    val placeNoticeAccepted: Boolean = false,
    /** Results while typing, in the route planner and in the search of a place. */
    val routeSuggestions: Boolean = false,
    /** The app asks for the location by itself only once. */
    val locationAsked: Boolean = false,
    /** Last area searched by hand without the location permission. Never the position of the user. */
    val lastArea: BoundingBox? = null
)

data class SyncInfo(
    val extractionDate: String?,
    val syncedAtMillis: Long,
    val stationCount: Int,
    val priceCount: Int
)

data class GeocodingResult(
    val displayName: String,
    val subtitle: String,
    val lat: Double,
    val lon: Double
)

data class LiveStationPrice(
    val descCarburante: String,
    val price: Double,
    val isSelf: Boolean
)

data class LiveStationInfo(
    val idImpianto: Long,
    val lastUpdatedMillis: Long?,
    val prices: List<LiveStationPrice>
)

data class RoutePoint(
    val lat: Double,
    val lon: Double
)

/**
 * Route geometry prepared once for filtering: [points] keep the shape of the road within a few
 * metres, [cumulativeKm] is the real distance travelled at each of them.
 */
class RouteLine(
    val points: List<RoutePoint>,
    val cumulativeKm: DoubleArray
)

data class RouteProjection(
    val distanceKm: Double,
    val alongKm: Double
)

data class ActiveRoute(
    /** Null when the destination is a point picked on the map. */
    val destinationLabel: String?,
    val points: List<RoutePoint>,
    val line: RouteLine,
    val corridorKm: Double,
    val routeDistanceKm: Double,
    /** Set when [points] is only a straight line, because the road could not be calculated. */
    val fallbackReason: NetworkError? = null
)
