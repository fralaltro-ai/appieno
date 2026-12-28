package io.github.fralaltro_ai.appieno.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import io.github.fralaltro_ai.appieno.domain.model.FreshnessFilter
import io.github.fralaltro_ai.appieno.domain.model.FuelCategory
import io.github.fralaltro_ai.appieno.domain.model.RoadTypeFilter
import io.github.fralaltro_ai.appieno.domain.model.ServiceFilter
import io.github.fralaltro_ai.appieno.domain.model.SortMode
import io.github.fralaltro_ai.appieno.domain.model.ThemeMode
import io.github.fralaltro_ai.appieno.domain.model.UserPreferences
import io.github.fralaltro_ai.appieno.domain.util.BoundingBox
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "user_preferences")

class UserPreferencesRepository(
    private val context: Context
) {
    private object Keys {
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val PRIMARY_FUEL = stringPreferencesKey("primary_fuel")
        val SECONDARY_FUEL = stringPreferencesKey("secondary_fuel")
        val ACTIVE_FUEL = stringPreferencesKey("active_fuel")
        val INCLUDE_SPECIAL = booleanPreferencesKey("include_special_fuels")
        val SERVICE_FILTER = stringPreferencesKey("service_filter")
        val RADIUS_KM = intPreferencesKey("radius_km")
        val ROAD_TYPE = stringPreferencesKey("road_type_filter")
        val SELECTED_BRANDS = stringSetPreferencesKey("selected_brands")
        val WHITE_PUMPS_ONLY = booleanPreferencesKey("white_pumps_only")
        val FRESHNESS = stringPreferencesKey("freshness_filter")
        val MAX_PRICE = doublePreferencesKey("max_price")
        val SORT_MODE = stringPreferencesKey("sort_mode")
        val TANK_LITERS = intPreferencesKey("tank_liters")
        val CONSUMPTION = doublePreferencesKey("consumption_km_per_l")
        val DAILY_WIFI_SYNC = booleanPreferencesKey("daily_wifi_sync_enabled")
        val PREFERRED_NAV_PACKAGE = stringPreferencesKey("preferred_nav_package")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ROUTE_NOTICE_ACCEPTED = booleanPreferencesKey("route_notice_accepted")
        val ROUTE_SUGGESTIONS = booleanPreferencesKey("route_suggestions")
        val PLACE_NOTICE_ACCEPTED = booleanPreferencesKey("place_notice_accepted")
        val LOCATION_ASKED = booleanPreferencesKey("location_asked")
        val LAST_AREA = stringPreferencesKey("last_area")
    }

    val preferences: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        val primary = parseEnum(prefs[Keys.PRIMARY_FUEL], FuelCategory.GPL)
        val secondaryRaw = prefs[Keys.SECONDARY_FUEL]
        val secondary = when {
            secondaryRaw == null -> FuelCategory.BENZINA
            secondaryRaw.isEmpty() -> null
            else -> FuelCategory.entries.firstOrNull { it.name == secondaryRaw }
        }
        val active = parseEnum(prefs[Keys.ACTIVE_FUEL], primary)

        UserPreferences(
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            primaryFuel = primary,
            secondaryFuel = secondary,
            activeFuel = active,
            includeSpecialFuels = prefs[Keys.INCLUDE_SPECIAL] ?: false,
            serviceFilter = parseEnum(prefs[Keys.SERVICE_FILTER], ServiceFilter.ALL),
            radiusKm = prefs[Keys.RADIUS_KM] ?: 10,
            roadTypeFilter = parseEnum(prefs[Keys.ROAD_TYPE], RoadTypeFilter.ALL),
            selectedBrands = prefs[Keys.SELECTED_BRANDS] ?: emptySet(),
            whitePumpsOnly = prefs[Keys.WHITE_PUMPS_ONLY] ?: false,
            freshnessFilter = parseEnum(prefs[Keys.FRESHNESS], FreshnessFilter.ALL),
            maxPrice = prefs[Keys.MAX_PRICE]?.takeIf { it > 0.0 },
            sortMode = parseEnum(prefs[Keys.SORT_MODE], SortMode.PRICE_ASC),
            tankLiters = (prefs[Keys.TANK_LITERS] ?: 35).coerceIn(5, 150),
            consumptionKmPerL = (prefs[Keys.CONSUMPTION] ?: 14.0).coerceIn(3.0, 50.0),
            dailyWifiSyncEnabled = prefs[Keys.DAILY_WIFI_SYNC] ?: false,
            preferredNavPackage = prefs[Keys.PREFERRED_NAV_PACKAGE]?.takeIf { it.isNotBlank() },
            themeMode = parseEnum(prefs[Keys.THEME_MODE], ThemeMode.SYSTEM),
            routeNoticeAccepted = prefs[Keys.ROUTE_NOTICE_ACCEPTED] ?: false,
            placeNoticeAccepted = prefs[Keys.PLACE_NOTICE_ACCEPTED] ?: false,
            routeSuggestions = prefs[Keys.ROUTE_SUGGESTIONS] ?: false,
            locationAsked = prefs[Keys.LOCATION_ASKED] ?: false,
            lastArea = prefs[Keys.LAST_AREA]?.let(::parseArea)
        )
    }

    suspend fun completeOnboarding(primary: FuelCategory, secondary: FuelCategory?) {
        context.dataStore.edit { prefs ->
            prefs[Keys.ONBOARDING_COMPLETED] = true
            prefs[Keys.PRIMARY_FUEL] = primary.name
            prefs[Keys.SECONDARY_FUEL] = secondary?.name ?: ""
            prefs[Keys.ACTIVE_FUEL] = primary.name
        }
    }

    suspend fun setFuelProfile(primary: FuelCategory, secondary: FuelCategory?) {
        context.dataStore.edit { prefs ->
            prefs[Keys.PRIMARY_FUEL] = primary.name
            prefs[Keys.SECONDARY_FUEL] = secondary?.name ?: ""
            val currentActive = parseEnum(prefs[Keys.ACTIVE_FUEL], primary)
            if (currentActive != primary && currentActive != secondary) {
                prefs[Keys.ACTIVE_FUEL] = primary.name
            }
        }
    }

    suspend fun setActiveFuel(fuel: FuelCategory) {
        context.dataStore.edit { prefs ->
            prefs[Keys.ACTIVE_FUEL] = fuel.name
        }
    }

    suspend fun setIncludeSpecialFuels(include: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.INCLUDE_SPECIAL] = include
        }
    }

    suspend fun setServiceFilter(filter: ServiceFilter) {
        context.dataStore.edit { prefs ->
            prefs[Keys.SERVICE_FILTER] = filter.name
        }
    }

    suspend fun setRadiusKm(radiusKm: Int) {
        context.dataStore.edit { prefs ->
            prefs[Keys.RADIUS_KM] = radiusKm
        }
    }

    suspend fun setRoadTypeFilter(filter: RoadTypeFilter) {
        context.dataStore.edit { prefs ->
            prefs[Keys.ROAD_TYPE] = filter.name
        }
    }

    suspend fun setSelectedBrands(brands: Set<String>) {
        context.dataStore.edit { prefs ->
            prefs[Keys.SELECTED_BRANDS] = brands
        }
    }

    suspend fun setWhitePumpsOnly(only: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.WHITE_PUMPS_ONLY] = only
        }
    }

    suspend fun setFreshnessFilter(filter: FreshnessFilter) {
        context.dataStore.edit { prefs ->
            prefs[Keys.FRESHNESS] = filter.name
        }
    }

    suspend fun setMaxPrice(maxPrice: Double?) {
        context.dataStore.edit { prefs ->
            if (maxPrice == null || maxPrice <= 0.0) {
                prefs.remove(Keys.MAX_PRICE)
            } else {
                prefs[Keys.MAX_PRICE] = maxPrice
            }
        }
    }

    suspend fun setSortMode(mode: SortMode) {
        context.dataStore.edit { prefs ->
            prefs[Keys.SORT_MODE] = mode.name
        }
    }

    suspend fun setVehicleParams(tankLiters: Int, consumptionKmPerL: Double) {
        context.dataStore.edit { prefs ->
            prefs[Keys.TANK_LITERS] = tankLiters.coerceIn(5, 150)
            prefs[Keys.CONSUMPTION] = consumptionKmPerL.coerceIn(3.0, 50.0)
        }
    }

    suspend fun setDailyWifiSyncEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.DAILY_WIFI_SYNC] = enabled
        }
    }

    suspend fun setPreferredNavPackage(pkg: String?) {
        context.dataStore.edit { prefs ->
            if (pkg.isNullOrBlank()) {
                prefs.remove(Keys.PREFERRED_NAV_PACKAGE)
            } else {
                prefs[Keys.PREFERRED_NAV_PACKAGE] = pkg
            }
        }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode.name
        }
    }

    suspend fun acceptRouteNotice() {
        context.dataStore.edit { prefs ->
            prefs[Keys.ROUTE_NOTICE_ACCEPTED] = true
        }
    }

    suspend fun acceptPlaceNotice() {
        context.dataStore.edit { prefs ->
            prefs[Keys.PLACE_NOTICE_ACCEPTED] = true
        }
    }

    suspend fun setRouteSuggestions(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.ROUTE_SUGGESTIONS] = enabled
        }
    }

    suspend fun setLocationAsked() {
        context.dataStore.edit { prefs ->
            prefs[Keys.LOCATION_ASKED] = true
        }
    }

    /** Null forgets it. */
    suspend fun setLastArea(area: BoundingBox?) {
        context.dataStore.edit { prefs ->
            if (area == null) {
                prefs.remove(Keys.LAST_AREA)
            } else {
                prefs[Keys.LAST_AREA] = with(area) { listOf(minLat, maxLat, minLon, maxLon) }.joinToString(",")
            }
        }
    }

    private fun parseArea(raw: String): BoundingBox? {
        val sides = raw.split(",").mapNotNull { it.toDoubleOrNull() }
        return if (sides.size == 4) BoundingBox(sides[0], sides[1], sides[2], sides[3]) else null
    }

    suspend fun resetFilters() {
        context.dataStore.edit { prefs ->
            prefs[Keys.SERVICE_FILTER] = ServiceFilter.ALL.name
            prefs[Keys.INCLUDE_SPECIAL] = false
            prefs[Keys.RADIUS_KM] = 10
            prefs[Keys.ROAD_TYPE] = RoadTypeFilter.ALL.name
            prefs[Keys.SELECTED_BRANDS] = emptySet()
            prefs[Keys.WHITE_PUMPS_ONLY] = false
            prefs[Keys.FRESHNESS] = FreshnessFilter.ALL.name
            prefs.remove(Keys.MAX_PRICE)
        }
    }

    private inline fun <reified T : Enum<T>> parseEnum(raw: String?, default: T): T =
        enumValues<T>().firstOrNull { it.name == raw } ?: default
}
