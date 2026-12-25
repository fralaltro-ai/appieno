package io.github.fralaltro_ai.appieno.ui.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.fralaltro_ai.appieno.AppContainer
import io.github.fralaltro_ai.appieno.BuildConfig
import io.github.fralaltro_ai.appieno.R
import io.github.fralaltro_ai.appieno.data.preferences.UserPreferencesRepository
import io.github.fralaltro_ai.appieno.data.sync.DailySyncWorker
import io.github.fralaltro_ai.appieno.domain.model.FuelCategory
import io.github.fralaltro_ai.appieno.domain.model.ServiceFilter
import io.github.fralaltro_ai.appieno.domain.model.SortMode
import io.github.fralaltro_ai.appieno.domain.model.ThemeMode
import io.github.fralaltro_ai.appieno.domain.model.UserPreferences
import io.github.fralaltro_ai.appieno.ui.applyThemeMode
import io.github.fralaltro_ai.appieno.ui.chooseLanguage
import io.github.fralaltro_ai.appieno.ui.chosenLanguage
import io.github.fralaltro_ai.appieno.ui.components.Formatters
import io.github.fralaltro_ai.appieno.ui.components.appLocale
import io.github.fralaltro_ai.appieno.ui.components.labelRes
import io.github.fralaltro_ai.appieno.ui.explore.RADIUS_CHOICES_KM
import kotlinx.coroutines.launch

const val SOURCE_CODE_URL = "https://github.com/fralaltro-ai/appieno"

private enum class SettingsTab(@StringRes val label: Int) {
    SEARCH(R.string.settings_search),
    APP(R.string.settings_app)
}

@Composable
fun SettingsScreen(
    container: AppContainer,
    onManualSync: () -> Unit,
    isSyncing: Boolean,
    onOpenAboutLegal: () -> Unit,
    modifier: Modifier = Modifier
) {
    var tab by rememberSaveable { mutableStateOf(SettingsTab.SEARCH) }
    val prefs by container.preferencesRepository.preferences.collectAsState(initial = UserPreferences())

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 24.dp)
    ) {
        Text(
            text = stringResource(R.string.settings),
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier
                .padding(16.dp)
                .semantics { heading() }
        )
        TabSelector(tab, onSelect = { tab = it })
        when (tab) {
            SettingsTab.SEARCH -> SearchSettings(prefs, container.preferencesRepository)
            SettingsTab.APP -> AppSettings(prefs, container, onManualSync, isSyncing, onOpenAboutLegal)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TabSelector(selected: SettingsTab, onSelect: (SettingsTab) -> Unit) {
    SingleChoiceSegmentedButtonRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
    ) {
        SettingsTab.entries.forEachIndexed { index, tab ->
            SegmentedButton(
                selected = tab == selected,
                onClick = { onSelect(tab) },
                shape = SegmentedButtonDefaults.itemShape(index, SettingsTab.entries.size)
            ) {
                Text(stringResource(tab.label))
            }
        }
    }
}

@Composable
private fun SearchSettings(prefs: UserPreferences, repository: UserPreferencesRepository) {
    val scope = rememberCoroutineScope()

    GroupTitle(R.string.settings_defaults)
    ChoiceSetting(R.string.fuel_primary, FuelCategory.selectable, prefs.primaryFuel, { stringResource(it.labelRes) }) {
        scope.launch { repository.setFuelProfile(it, prefs.secondaryFuel.takeIf { second -> second != it }) }
    }
    ChoiceSetting(
        title = R.string.fuel_secondary,
        choices = listOf(null) + FuelCategory.selectable.filter { it != prefs.primaryFuel },
        selected = prefs.secondaryFuel,
        label = { stringResource(it?.labelRes ?: R.string.option_none) }
    ) {
        scope.launch { repository.setFuelProfile(prefs.primaryFuel, it) }
    }
    ChoiceSetting(R.string.service, ServiceFilter.entries, prefs.serviceFilter, { stringResource(it.labelRes) }) {
        scope.launch { repository.setServiceFilter(it) }
    }
    ChoiceSetting(R.string.radius, RADIUS_CHOICES_KM, prefs.radiusKm, { stringResource(R.string.distance_km, it) }) {
        scope.launch { repository.setRadiusKm(it) }
    }
    ChoiceSetting(R.string.sort, SortMode.entries, prefs.sortMode, { stringResource(it.labelRes) }) {
        scope.launch { repository.setSortMode(it) }
    }

    GroupTitle(R.string.settings_vehicle, R.string.settings_vehicle_note)
    val locale = appLocale()
    NumberSetting(
        title = R.string.vehicle_liters,
        value = prefs.tankLiters.toDouble(),
        shown = stringResource(R.string.value_liters, prefs.tankLiters),
        range = 5.0..150.0,
        wholeNumber = true
    ) {
        scope.launch { repository.setVehicleParams(it.toInt(), prefs.consumptionKmPerL) }
    }
    NumberSetting(
        title = R.string.vehicle_consumption,
        value = prefs.consumptionKmPerL,
        shown = stringResource(R.string.value_km_per_liter, String.format(locale, "%.1f", prefs.consumptionKmPerL)),
        range = 3.0..50.0
    ) {
        scope.launch { repository.setVehicleParams(prefs.tankLiters, it) }
    }

    GroupTitle(R.string.route)
    SwitchSetting(R.string.suggestions, R.string.suggestions_note, prefs.addressSuggestions == true) {
        scope.launch { repository.setAddressSuggestions(it) }
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    SettingRow(stringResource(R.string.filters_reset), stringResource(R.string.filters_reset_note)) {
        scope.launch { repository.resetFilters() }
    }
}

// Language names are always written in their own language, so everyone can find theirs.
private val LANGUAGES = listOf(null to null, "it" to "Italiano", "en" to "English", "fr" to "Français")

private val NAVIGATION_APPS = listOf(
    null to null,
    "com.waze" to "Waze",
    "app.organicmaps" to "Organic Maps",
    "net.osmand" to "OsmAnd",
    "com.generalmagic.magicearth" to "Magic Earth"
)

@Composable
private fun AppSettings(
    prefs: UserPreferences,
    container: AppContainer,
    onManualSync: () -> Unit,
    isSyncing: Boolean,
    onOpenAboutLegal: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val uriHandler = LocalUriHandler.current
    val repository = container.preferencesRepository
    val syncInfo by container.syncRepository.observeSyncInfo().collectAsState(initial = null)

    GroupTitle(R.string.settings_appearance)
    ChoiceSetting(R.string.theme, ThemeMode.entries, prefs.themeMode, { stringResource(it.labelRes) }) {
        scope.launch {
            repository.setThemeMode(it)
            applyThemeMode(it)
        }
    }
    ChoiceSetting(
        title = R.string.language,
        choices = LANGUAGES,
        selected = LANGUAGES.firstOrNull { it.first == chosenLanguage() } ?: LANGUAGES.first(),
        label = { it.second ?: stringResource(R.string.option_system) }
    ) {
        chooseLanguage(it.first)
    }

    GroupTitle(R.string.directions)
    ChoiceSetting(
        title = R.string.navigation_app,
        choices = NAVIGATION_APPS,
        selected = NAVIGATION_APPS.firstOrNull { it.first == prefs.preferredNavPackage } ?: NAVIGATION_APPS.first(),
        label = { it.second ?: stringResource(R.string.navigation_app_default) }
    ) {
        scope.launch { repository.setPreferredNavPackage(it.first) }
    }

    GroupTitle(R.string.settings_data)
    val info = syncInfo
    SettingRow(
        title = stringResource(if (isSyncing) R.string.data_downloading else R.string.data_update_now),
        value = if (info == null) {
            stringResource(R.string.data_missing)
        } else {
            val stations = pluralStringResource(R.plurals.stations_count, info.stationCount, info.stationCount)
            info.extractionDate
                ?.let { stringResource(R.string.data_date, Formatters.date(it, appLocale())) + " · " + stations }
                ?: stations
        },
        onClick = onManualSync.takeUnless { isSyncing }
    )
    SwitchSetting(R.string.daily_sync, R.string.daily_sync_note, prefs.dailyWifiSyncEnabled) { enabled ->
        scope.launch { repository.setDailyWifiSyncEnabled(enabled) }
        DailySyncWorker.schedule(context, enabled)
    }

    GroupTitle(R.string.settings_info)
    SettingRow(stringResource(R.string.about_title), stringResource(R.string.about_note), onOpenAboutLegal)
    SettingRow(stringResource(R.string.source_code), "GPL-3.0") {
        runCatching { uriHandler.openUri(SOURCE_CODE_URL) }
    }
    SettingRow(stringResource(R.string.version), BuildConfig.VERSION_NAME, onClick = null)
    Text(
        text = stringResource(R.string.safety_note),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(16.dp)
    )
}
