package io.github.fralaltro_ai.appieno.ui.components

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.github.fralaltro_ai.appieno.R
import io.github.fralaltro_ai.appieno.domain.model.FreshnessFilter
import io.github.fralaltro_ai.appieno.domain.model.FuelCategory
import io.github.fralaltro_ai.appieno.domain.model.NetworkError
import io.github.fralaltro_ai.appieno.domain.model.PriceTier
import io.github.fralaltro_ai.appieno.domain.model.RoadTypeFilter
import io.github.fralaltro_ai.appieno.domain.model.ServiceFilter
import io.github.fralaltro_ai.appieno.domain.model.SortMode
import io.github.fralaltro_ai.appieno.domain.model.Station
import io.github.fralaltro_ai.appieno.domain.model.ThemeMode

@get:StringRes
val FuelCategory.labelRes: Int
    get() = when (this) {
        FuelCategory.BENZINA -> R.string.fuel_petrol
        FuelCategory.GASOLIO -> R.string.fuel_diesel
        FuelCategory.GPL -> R.string.fuel_lpg
        FuelCategory.METANO -> R.string.fuel_cng
        FuelCategory.ALTRO -> R.string.fuel_other
    }

@get:StringRes
val ServiceFilter.labelRes: Int
    get() = when (this) {
        ServiceFilter.ALL -> R.string.service_all
        ServiceFilter.SELF_ONLY -> R.string.service_self
        ServiceFilter.SERVED_ONLY -> R.string.service_attended
    }

@StringRes
fun serviceLabelRes(isSelf: Boolean): Int = if (isSelf) R.string.service_self else R.string.service_attended

@get:StringRes
val RoadTypeFilter.labelRes: Int
    get() = when (this) {
        RoadTypeFilter.ALL -> R.string.road_all
        RoadTypeFilter.STRADALE -> R.string.road_local
        RoadTypeFilter.AUTOSTRADALE -> R.string.road_highway
    }

@get:StringRes
val FreshnessFilter.labelRes: Int
    get() = when (this) {
        FreshnessFilter.ALL -> R.string.freshness_all
        FreshnessFilter.LAST_3_DAYS -> R.string.freshness_3_days
        FreshnessFilter.LAST_7_DAYS -> R.string.freshness_7_days
    }

@get:StringRes
val SortMode.labelRes: Int
    get() = when (this) {
        SortMode.PRICE_ASC -> R.string.sort_price
        SortMode.DISTANCE_ASC -> R.string.sort_distance
        SortMode.CONVENIENCE_ASC -> R.string.sort_convenience
        SortMode.UPDATED_DESC -> R.string.sort_updated
    }

@get:StringRes
val PriceTier.labelRes: Int
    get() = when (this) {
        PriceTier.CHEAP -> R.string.tier_low
        PriceTier.MEDIUM -> R.string.tier_medium
        PriceTier.EXPENSIVE -> R.string.tier_high
    }

@get:StringRes
val ThemeMode.labelRes: Int
    get() = when (this) {
        ThemeMode.SYSTEM -> R.string.option_system
        ThemeMode.LIGHT -> R.string.theme_light
        ThemeMode.DARK -> R.string.theme_dark
    }

@get:StringRes
val NetworkError.messageRes: Int
    get() = when (this) {
        NetworkError.OFFLINE -> R.string.error_offline
        NetworkError.BUSY -> R.string.error_busy
        NetworkError.UNAVAILABLE -> R.string.error_unavailable
        NetworkError.INVALID_RESPONSE -> R.string.error_invalid_response
        NetworkError.NO_ROUTE -> R.string.error_no_route
    }

/** The official station name, or a translated description when MIMIT has none. */
fun Station.displayName(context: Context): String = nomeImpianto.ifBlank {
    if (isWhitePump) context.getString(R.string.brand_independent)
    else bandiera.ifBlank { context.getString(R.string.station_generic) }
}

/** Date of the ministry file and the reminder about the pump price, which the data licence wants beside the prices. */
@Composable
fun dataNotice(extractionDate: String?): String =
    if (extractionDate == null) {
        stringResource(R.string.data_notice_undated)
    } else {
        stringResource(R.string.data_notice, Formatters.date(extractionDate, appLocale()))
    }
