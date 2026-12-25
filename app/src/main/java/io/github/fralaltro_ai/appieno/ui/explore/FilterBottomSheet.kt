package io.github.fralaltro_ai.appieno.ui.explore

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import io.github.fralaltro_ai.appieno.domain.model.FreshnessFilter
import io.github.fralaltro_ai.appieno.domain.model.RoadTypeFilter
import io.github.fralaltro_ai.appieno.domain.model.ServiceFilter
import io.github.fralaltro_ai.appieno.domain.model.SortMode
import io.github.fralaltro_ai.appieno.domain.model.UserPreferences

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
    var maxPriceText by remember(prefs.maxPrice) {
        mutableStateOf(prefs.maxPrice?.toString()?.replace('.', ',') ?: "")
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Filtri e Ordinamento", style = MaterialTheme.typography.titleMedium)
                TextButton(onClick = {
                    maxPriceText = ""
                    onReset()
                }) {
                    Text("Azzera")
                }
            }

            Spacer(Modifier.height(10.dp))
            Text("Ordinamento", style = MaterialTheme.typography.titleSmall)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(top = 6.dp)
            ) {
                SortMode.entries.forEach { mode ->
                    FilterChip(
                        selected = prefs.sortMode == mode,
                        onClick = { onSortModeChange(mode) },
                        label = { Text(mode.label) }
                    )
                }
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))
            Text("Raggio di ricerca", style = MaterialTheme.typography.titleSmall)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(top = 6.dp)
            ) {
                listOf(2, 5, 10, 20, 50).forEach { km ->
                    FilterChip(
                        selected = prefs.radiusKm == km,
                        onClick = { onRadiusChange(km) },
                        label = { Text("$km km") }
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
            Text("Servizio", style = MaterialTheme.typography.titleSmall)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(top = 6.dp)
            ) {
                ServiceFilter.entries.forEach { filter ->
                    FilterChip(
                        selected = prefs.serviceFilter == filter,
                        onClick = { onServiceFilterChange(filter) },
                        label = { Text(filter.label) }
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
            Text("Tipo impianto", style = MaterialTheme.typography.titleSmall)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(top = 6.dp)
            ) {
                RoadTypeFilter.entries.forEach { filter ->
                    FilterChip(
                        selected = prefs.roadTypeFilter == filter,
                        onClick = { onRoadTypeChange(filter) },
                        label = { Text(filter.label) }
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
            Text("Freschezza prezzo", style = MaterialTheme.typography.titleSmall)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(top = 6.dp)
            ) {
                FreshnessFilter.entries.forEach { filter ->
                    FilterChip(
                        selected = prefs.freshnessFilter == filter,
                        onClick = { onFreshnessChange(filter) },
                        label = { Text(filter.label) }
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Solo Pompe Bianche", style = MaterialTheme.typography.titleSmall)
                Switch(
                    checked = prefs.whitePumpsOnly,
                    onCheckedChange = onWhitePumpsChange
                )
            }

            if (availableBrands.isNotEmpty() && !prefs.whitePumpsOnly) {
                Spacer(Modifier.height(8.dp))
                Text("Bandiere nella zona", style = MaterialTheme.typography.titleSmall)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(top = 6.dp)
                ) {
                    availableBrands.take(20).forEach { brand ->
                        val selected = brand in prefs.selectedBrands
                        FilterChip(
                            selected = selected,
                            onClick = {
                                val next = prefs.selectedBrands.toMutableSet()
                                if (selected) next.remove(brand) else next.add(brand)
                                onSelectedBrandsChange(next)
                            },
                            label = { Text(brand) }
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = maxPriceText,
                onValueChange = { raw ->
                    maxPriceText = raw
                    val parsed = raw.trim().replace(',', '.').toDoubleOrNull()
                    onMaxPriceChange(if (parsed != null && parsed > 0.0) parsed else null)
                },
                label = { Text("Prezzo massimo (€/L, opzionale)") },
                placeholder = { Text("es. 1,75") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(16.dp))
            Button(
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Applica")
            }
        }
    }
}
