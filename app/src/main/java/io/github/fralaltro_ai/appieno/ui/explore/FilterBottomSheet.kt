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
import androidx.compose.material.icons.automirrored.outlined.List
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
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
import io.github.fralaltro_ai.appieno.domain.model.SortMode
import io.github.fralaltro_ai.appieno.domain.model.UserPreferences
import io.github.fralaltro_ai.appieno.ui.components.Formatters
import io.github.fralaltro_ai.appieno.ui.components.appLocale
import io.github.fralaltro_ai.appieno.ui.components.labelRes

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FilterBottomSheet(
    prefs: UserPreferences,
    availableBrands: List<String>,
    onRadiusChange: (Int) -> Unit,
    onServiceFilterChange: (ServiceFilter) -> Unit,
    onRoadTypeChange: (RoadTypeFilter) -> Unit,
    onWhitePumpsChange: (Boolean) -> Unit,
    onSelectedBrandsChange: (Set<String>) -> Unit,
    onFreshnessChange: (FreshnessFilter) -> Unit,
    onMaxPriceChange: (Double?) -> Unit,
    onSortModeChange: (SortMode) -> Unit,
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
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, bottom = 24.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.filters_title),
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier
                        .weight(1f)
                        .semantics { heading() }
                )
                TextButton(onClick = {
                    maxPriceText = ""
                    onReset()
                }) {
                    Text(stringResource(R.string.filters_reset))
                }
            }

            ChoiceChips(R.string.sort, SortMode.entries, prefs.sortMode, onSortModeChange) {
                stringResource(it.labelRes)
            }
            ChoiceChips(R.string.radius, RADIUS_CHOICES_KM, prefs.radiusKm, onRadiusChange) {
                stringResource(R.string.distance_km, it)
            }
            ChoiceChips(R.string.service, ServiceFilter.entries, prefs.serviceFilter, onServiceFilterChange) {
                stringResource(it.labelRes)
            }
            ChoiceChips(R.string.road_type, RoadTypeFilter.entries, prefs.roadTypeFilter, onRoadTypeChange) {
                stringResource(it.labelRes)
            }
            ChoiceChips(R.string.freshness, FreshnessFilter.entries, prefs.freshnessFilter, onFreshnessChange) {
                stringResource(it.labelRes)
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .toggleable(prefs.whitePumpsOnly, role = Role.Switch, onValueChange = onWhitePumpsChange)
                    .padding(vertical = 12.dp)
            ) {
                Text(
                    text = stringResource(R.string.independent_only),
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.weight(1f)
                )
                Switch(checked = prefs.whitePumpsOnly, onCheckedChange = null)
            }

            // Brands already selected stay visible even where they have no station.
            val brands = (prefs.selectedBrands + availableBrands.take(20)).toList()
            if (brands.isNotEmpty() && !prefs.whitePumpsOnly) {
                Text(stringResource(R.string.brands_nearby), style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    brands.forEach { brand ->
                        val selected = brand in prefs.selectedBrands
                        FilterChip(
                            selected = selected,
                            onClick = {
                                onSelectedBrandsChange(
                                    if (selected) prefs.selectedBrands - brand else prefs.selectedBrands + brand
                                )
                            },
                            label = { Text(brand) }
                        )
                    }
                }
            }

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
                    .padding(top = 12.dp)
            )
            Button(
                onClick = onDismiss,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp)
            ) {
                Text(stringResource(R.string.action_done))
            }
        }
    }
}

val RADIUS_CHOICES_KM = listOf(2, 5, 10, 20, 50)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun <T> ChoiceChips(
    @StringRes title: Int,
    choices: List<T>,
    selected: T,
    onSelect: (T) -> Unit,
    label: @Composable (T) -> String
) {
    Text(
        text = stringResource(title),
        style = MaterialTheme.typography.titleSmall,
        modifier = Modifier.padding(top = 12.dp)
    )
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        choices.forEach { choice ->
            FilterChip(
                selected = choice == selected,
                onClick = { onSelect(choice) },
                label = { Text(label(choice)) }
            )
        }
    }
}
