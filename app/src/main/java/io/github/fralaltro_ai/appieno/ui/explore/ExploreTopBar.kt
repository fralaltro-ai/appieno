package io.github.fralaltro_ai.appieno.ui.explore

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.fralaltro_ai.appieno.R
import io.github.fralaltro_ai.appieno.domain.model.FilterResult
import io.github.fralaltro_ai.appieno.domain.model.FuelCategory
import io.github.fralaltro_ai.appieno.domain.model.SyncInfo
import io.github.fralaltro_ai.appieno.domain.model.UserPreferences
import io.github.fralaltro_ai.appieno.ui.components.Formatters
import io.github.fralaltro_ai.appieno.ui.components.appLocale
import io.github.fralaltro_ai.appieno.ui.components.labelRes

/** Search, filters, fuel and route: everything that decides which stations are shown. */
@Composable
fun ExploreTopBar(
    state: ExploreUiState,
    viewModel: ExploreViewModel,
    onOpenFilters: () -> Unit
) {
    Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(top = 8.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(start = 16.dp, end = 4.dp)
            ) {
                SearchField(
                    query = viewModel.searchQuery,
                    onQueryChange = viewModel::onSearchQueryChange,
                    onClear = viewModel::clearSearch,
                    modifier = Modifier.weight(1f)
                )
                val filterCount = countActiveFilters(state.prefs)
                IconButton(onClick = onOpenFilters) {
                    BadgedBox(
                        badge = {
                            if (filterCount > 0) {
                                Badge(
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                ) { Text("$filterCount") }
                            }
                        }
                    ) {
                        Icon(painterResource(R.drawable.ic_filters), stringResource(R.string.filters))
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(end = 16.dp)) {
                val fuels = (listOfNotNull(state.prefs.primaryFuel, state.prefs.secondaryFuel) + FuelCategory.selectable)
                    .distinct()
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(start = 16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp)
                ) {
                    items(fuels) { fuel ->
                        FilterChip(
                            selected = state.prefs.activeFuel == fuel,
                            onClick = { viewModel.setActiveFuel(fuel) },
                            label = { Text(stringResource(fuel.labelRes)) }
                        )
                    }
                    item {
                        FilterChip(
                            selected = state.prefs.includeSpecialFuels,
                            onClick = { viewModel.setIncludeSpecialFuels(!state.prefs.includeSpecialFuels) },
                            label = { Text(stringResource(R.string.fuel_include_special)) }
                        )
                    }
                }
                Button(
                    onClick = viewModel::openRoutePlanner,
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                ) {
                    Icon(painterResource(R.drawable.ic_route), contentDescription = null, Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.route))
                }
            }

            AreaSummary(state.filterResult, state.syncInfo)
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AreaSummary(result: FilterResult, syncInfo: SyncInfo?) {
    val locale = appLocale()
    val stats = result.stats
    val parts = listOfNotNull(
        stats.minPrice?.let { stringResource(R.string.stats_min, Formatters.price(it, locale)) },
        stats.averagePrice?.let { stringResource(R.string.stats_average, Formatters.price(it, locale)) },
        syncInfo?.extractionDate?.let { stringResource(R.string.data_date, Formatters.date(it, locale)) }
    )
    if (parts.isEmpty() && !result.gplSelfFallbackActive) return
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 8.dp)
    ) {
        parts.forEach { SummaryText(it) }
        if (result.gplSelfFallbackActive) SummaryText(stringResource(R.string.lpg_attended_only))
    }
}

@Composable
private fun SummaryText(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun SearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier
) {
    val focusManager = LocalFocusManager.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .padding(start = 12.dp)
    ) {
        Icon(
            Icons.Outlined.Search,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
        )
        BasicTextField(
            value = query,
            onValueChange = onQueryChange,
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
            decorationBox = { field ->
                Box(contentAlignment = Alignment.CenterStart) {
                    if (query.isEmpty()) {
                        Text(
                            text = stringResource(R.string.search_hint),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    field()
                }
            },
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 8.dp, vertical = 12.dp)
        )
        if (query.isNotEmpty()) {
            IconButton(onClick = onClear) {
                Icon(Icons.Outlined.Close, stringResource(R.string.action_clear))
            }
        }
    }
}

/** Filters set in the filter sheet; the fuel is always visible and does not count. */
internal fun countActiveFilters(prefs: UserPreferences): Int {
    val defaults = UserPreferences()
    return listOf(
        prefs.serviceFilter != defaults.serviceFilter,
        prefs.roadTypeFilter != defaults.roadTypeFilter,
        prefs.radiusKm != defaults.radiusKm,
        prefs.whitePumpsOnly,
        prefs.selectedBrands.isNotEmpty(),
        prefs.freshnessFilter != defaults.freshnessFilter,
        prefs.maxPrice != null
    ).count { it }
}
