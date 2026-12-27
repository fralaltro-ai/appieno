package io.github.fralaltro_ai.appieno.ui.explore

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import io.github.fralaltro_ai.appieno.R
import io.github.fralaltro_ai.appieno.domain.model.FreshnessFilter
import io.github.fralaltro_ai.appieno.domain.model.RoadTypeFilter
import io.github.fralaltro_ai.appieno.domain.model.ServiceFilter
import io.github.fralaltro_ai.appieno.domain.model.UserPreferences
import io.github.fralaltro_ai.appieno.ui.components.ChoiceChip
import io.github.fralaltro_ai.appieno.ui.components.Formatters
import io.github.fralaltro_ai.appieno.ui.components.PrimaryActionButton
import io.github.fralaltro_ai.appieno.ui.components.SheetHeader
import io.github.fralaltro_ai.appieno.ui.components.appLocale
import io.github.fralaltro_ai.appieno.ui.components.labelRes

val RADIUS_CHOICES_KM = listOf(2, 5, 10, 20, 50)

/** Filters set in this sheet; the fuel is always visible outside it and does not count. */
internal fun countActiveFilters(prefs: UserPreferences): Int {
    val defaults = UserPreferences()
    return listOf(
        prefs.serviceFilter != defaults.serviceFilter,
        prefs.includeSpecialFuels,
        prefs.roadTypeFilter != defaults.roadTypeFilter,
        prefs.radiusKm != defaults.radiusKm,
        prefs.whitePumpsOnly,
        prefs.selectedBrands.isNotEmpty(),
        prefs.freshnessFilter != defaults.freshnessFilter,
        prefs.maxPrice != null
    ).count { it }
}

/** Every choice applies at once: the button at the bottom only says what is waiting behind the sheet. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FilterBottomSheet(
    prefs: UserPreferences,
    resultCount: Int,
    availableBrands: List<String>,
    onRadiusChange: (Int) -> Unit,
    onServiceFilterChange: (ServiceFilter) -> Unit,
    onIncludeSpecialChange: (Boolean) -> Unit,
    onRoadTypeChange: (RoadTypeFilter) -> Unit,
    onWhitePumpsChange: (Boolean) -> Unit,
    onSelectedBrandsChange: (Set<String>) -> Unit,
    onFreshnessChange: (FreshnessFilter) -> Unit,
    onMaxPriceChange: (Double?) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit
) {
    val locale = appLocale()
    // Not keyed on the saved value: reformatting it while the user types would eat characters.
    var maxPriceText by remember { mutableStateOf(prefs.maxPrice?.let { Formatters.price(it, locale) }.orEmpty()) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        SheetHeader(stringResource(R.string.filters), onClose = onDismiss) {
            TextButton(
                enabled = countActiveFilters(prefs) > 0 || maxPriceText.isNotEmpty(),
                onClick = {
                    maxPriceText = ""
                    onReset()
                }
            ) {
                Text(stringResource(R.string.filters_reset))
            }
        }
        // The button below stays in sight while the filters scroll.
        Column(modifier = Modifier.imePadding()) {
            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
            ) {
                ChoiceChips(R.string.radius, RADIUS_CHOICES_KM, prefs.radiusKm, onRadiusChange) {
                    stringResource(R.string.distance_km, it)
                }
                Text(
                    text = stringResource(R.string.radius_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = maxPriceText,
                    onValueChange = { raw ->
                        maxPriceText = raw
                        onMaxPriceChange(raw.trim().replace(',', '.').toDoubleOrNull()?.takeIf { it > 0.0 })
                    },
                    label = { Text(stringResource(R.string.max_price)) },
                    placeholder = { Text(Formatters.price(1.75, locale)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 16.dp)
                )
                ChoiceChips(R.string.service, ServiceFilter.entries, prefs.serviceFilter, onServiceFilterChange) {
                    stringResource(it.labelRes)
                }
                SwitchRow(R.string.fuel_include_special, prefs.includeSpecialFuels, onIncludeSpecialChange)
                SwitchRow(R.string.independent_only, prefs.whitePumpsOnly, onWhitePumpsChange)

                // Brands already selected stay visible even where they have no station.
                val brands = (prefs.selectedBrands + availableBrands.take(20)).toList()
                if (brands.isNotEmpty() && !prefs.whitePumpsOnly) {
                    FilterTitle(R.string.brands_nearby)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        brands.forEach { brand ->
                            val selected = brand in prefs.selectedBrands
                            ChoiceChip(
                                selected = selected,
                                onClick = {
                                    onSelectedBrandsChange(
                                        if (selected) prefs.selectedBrands - brand else prefs.selectedBrands + brand
                                    )
                                },
                                label = brand
                            )
                        }
                    }
                }

                ChoiceChips(R.string.road_type, RoadTypeFilter.entries, prefs.roadTypeFilter, onRoadTypeChange) {
                    stringResource(it.labelRes)
                }
                ChoiceChips(R.string.freshness, FreshnessFilter.entries, prefs.freshnessFilter, onFreshnessChange) {
                    stringResource(it.labelRes)
                }
            }
            PrimaryActionButton(
                text = pluralStringResource(R.plurals.filters_show, resultCount, resultCount),
                onClick = onDismiss,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            )
        }
    }
}

@Composable
private fun FilterTitle(@StringRes title: Int) {
    Text(
        text = stringResource(title),
        style = MaterialTheme.typography.titleSmall,
        modifier = Modifier
            .padding(top = 16.dp)
            .semantics { heading() }
    )
}

@Composable
private fun SwitchRow(@StringRes title: Int, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(checked, role = Role.Switch, onValueChange = onChange)
            .padding(vertical = 8.dp)
    ) {
        Text(stringResource(title), style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = null)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun <T> ChoiceChips(
    @StringRes title: Int,
    choices: List<T>,
    selected: T,
    onSelect: (T) -> Unit,
    label: @Composable (T) -> String
) {
    FilterTitle(title)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        choices.forEach { choice ->
            ChoiceChip(selected = choice == selected, onClick = { onSelect(choice) }, label = label(choice))
        }
    }
}
