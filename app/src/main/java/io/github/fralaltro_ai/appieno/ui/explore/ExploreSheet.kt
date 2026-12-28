package io.github.fralaltro_ai.appieno.ui.explore

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.List
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.fralaltro_ai.appieno.R
import io.github.fralaltro_ai.appieno.domain.model.ActiveRoute
import io.github.fralaltro_ai.appieno.domain.model.FuelCategory
import io.github.fralaltro_ai.appieno.domain.model.SortMode
import io.github.fralaltro_ai.appieno.ui.components.ChoiceChip
import io.github.fralaltro_ai.appieno.ui.components.Formatters
import io.github.fralaltro_ai.appieno.ui.components.PrimaryActionButton
import io.github.fralaltro_ai.appieno.ui.components.SecondaryActionButton
import io.github.fralaltro_ai.appieno.ui.components.SegmentedSelector
import io.github.fralaltro_ai.appieno.ui.components.Totem
import io.github.fralaltro_ai.appieno.ui.components.TotemPrice
import io.github.fralaltro_ai.appieno.ui.components.appLocale
import io.github.fralaltro_ai.appieno.ui.components.dataNotice
import io.github.fralaltro_ai.appieno.ui.components.displayName
import io.github.fralaltro_ai.appieno.ui.components.labelRes
import io.github.fralaltro_ai.appieno.ui.components.messageRes
import io.github.fralaltro_ai.appieno.ui.theme.totemColors

/**
 * Everything the closed sheet shows: the best price, the fuel, the actions and where the data comes from.
 * With [sideBySide] it takes half the height, for a phone held sideways. [noticeFirst] is for when the
 * closed sheet cannot show all of it: the date of the prices must not be what gets cut.
 */
@Composable
internal fun SheetSummary(
    state: ExploreUiState,
    viewModel: ExploreViewModel,
    sideBySide: Boolean,
    noticeFirst: Boolean,
    hasPickedPoint: Boolean,
    onRouteToPickedPoint: () -> Unit,
    onDismissPickedPoint: () -> Unit,
    showsList: Boolean,
    onShowList: () -> Unit,
    onOpenFilters: () -> Unit,
    onLocate: () -> Unit,
    modifier: Modifier = Modifier
) {
    val headline = @Composable {
        if (hasPickedPoint) {
            PickedPoint(onRouteToPickedPoint, onDismissPickedPoint)
        } else {
            Headline(state, viewModel, onLocate)
        }
    }
    val dataNotice = @Composable { DataNotice(state, onRefresh = { viewModel.triggerSync(force = true) }) }
    val spacing = Arrangement.spacedBy(8.dp)
    val outer = modifier
        .fillMaxWidth()
        .padding(horizontal = 12.dp)

    if (sideBySide) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = outer) {
            Column(verticalArrangement = spacing, modifier = Modifier.weight(1f)) {
                headline()
            }
            Column(verticalArrangement = spacing, modifier = Modifier.weight(1f)) {
                if (noticeFirst) dataNotice()
                Controls(state, viewModel, showsList, onShowList, onOpenFilters)
                if (!noticeFirst) dataNotice()
            }
        }
    } else {
        Column(verticalArrangement = spacing, modifier = outer) {
            if (noticeFirst) dataNotice()
            headline()
            Controls(state, viewModel, showsList, onShowList, onOpenFilters)
            if (!noticeFirst) dataNotice()
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Controls(
    state: ExploreUiState,
    viewModel: ExploreViewModel,
    showsList: Boolean,
    onShowList: () -> Unit,
    onOpenFilters: () -> Unit
) {
    SegmentedSelector(
        choices = FuelCategory.selectable,
        selected = state.prefs.activeFuel,
        onSelect = viewModel::setActiveFuel
    ) { stringResource(it.labelRes) }

    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (!showsList) {
            SecondaryActionButton(
                text = stringResource(R.string.show_list),
                icon = rememberVectorPainter(Icons.AutoMirrored.Outlined.List),
                onClick = onShowList
            )
        }
        val filterCount = countActiveFilters(state.prefs)
        val filters = stringResource(R.string.filters)
        SecondaryActionButton(
            text = if (filterCount > 0) "$filters • $filterCount" else filters,
            icon = painterResource(R.drawable.ic_filters),
            onClick = onOpenFilters
        )
        // Only this one stretches: equal widths would cut the longer labels.
        PrimaryActionButton(
            text = stringResource(R.string.route),
            icon = painterResource(R.drawable.ic_route),
            onClick = viewModel::openRoutePlanner,
            modifier = Modifier.weight(1f)
        )
    }
}

/** The best price, or what to do when there is none. */
@Composable
private fun Headline(state: ExploreUiState, viewModel: ExploreViewModel, onLocate: () -> Unit) {
    val context = LocalContext.current
    val locale = appLocale()
    val route = state.activeRoute
    val cheapest = state.filterResult.items.minByOrNull { it.selectedPrice.price }
    val openCheapest = cheapest?.let { { viewModel.openStationDetail(it.station.idImpianto) } }
    val place = state.searchArea?.label

    if (route != null) {
        Totem {
            RouteSummary(
                route = route,
                stationCount = state.filterResult.items.size,
                isRetrying = state.planner.isCalculating,
                onRetry = viewModel::retryRoute,
                onClose = viewModel::clearActiveRoute
            )
            if (cheapest != null && openCheapest != null) {
                HorizontalDivider(
                    color = MaterialTheme.totemColors.label.copy(alpha = 0.3f),
                    modifier = Modifier.padding(vertical = 4.dp)
                )
                // No average here: along a route it mixes places far apart and would say little.
                TotemPrice(
                    title = stringResource(R.string.stats_lowest),
                    notes = listOf(cheapest.station.displayName(context)),
                    price = cheapest.selectedPrice.price,
                    priceColor = MaterialTheme.totemColors.cheap,
                    modifier = Modifier.clickable(onClick = openCheapest)
                )
            }
        }
    }
    when {
        cheapest != null -> if (route == null) Totem(onClick = openCheapest) {
            TotemPrice(
                title = place?.let { stringResource(R.string.stats_lowest_near, it) }
                    ?: stringResource(R.string.stats_lowest),
                notes = listOfNotNull(
                    cheapest.station.displayName(context),
                    state.filterResult.stats.averagePrice
                        ?.let { stringResource(R.string.stats_average, Formatters.price(it, locale)) }
                ),
                price = cheapest.selectedPrice.price,
                priceColor = MaterialTheme.totemColors.cheap
            )
        }
        // The database has not answered yet: keep the space, so that nothing jumps.
        state.resultsKey.isEmpty() -> Totem { Box(Modifier.heightIn(min = 52.dp)) }
        route == null && state.searchArea == null -> if (state.isLocating) {
            BusyNotice(R.string.location_searching)
        } else {
            Notice(stringResource(R.string.area_choose)) {
                SecondaryActionButton(
                    text = stringResource(R.string.route_use_my_location),
                    icon = painterResource(R.drawable.ic_my_location),
                    onClick = onLocate
                )
            }
        }
        else -> NoResults(state, viewModel)
    }
    if (state.filterResult.gplSelfFallbackActive) {
        Text(
            text = stringResource(R.string.lpg_attended_only),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
    }
}

@Composable
private fun NoResults(state: ExploreUiState, viewModel: ExploreViewModel) {
    val route = state.activeRoute
    when {
        state.syncInfo == null && state.isSyncing -> BusyNotice(R.string.data_downloading)
        state.syncInfo == null -> Notice(stringResource(R.string.data_missing)) {
            SecondaryActionButton(
                text = stringResource(R.string.action_download),
                onClick = { viewModel.triggerSync(force = true) }
            )
        }
        route != null -> Notice(
            stringResource(
                R.string.route_empty,
                stringResource(state.prefs.activeFuel.labelRes),
                route.corridorKm.toInt()
            )
        ) {
            CORRIDORS_KM.filter { it > route.corridorKm }.forEach { km ->
                SecondaryActionButton(
                    text = stringResource(R.string.route_widen, km.toInt()),
                    onClick = { viewModel.setRouteCorridorKm(km) }
                )
            }
            if (countActiveFilters(state.prefs) > 0) ResetFilters(viewModel::resetFilters)
        }
        state.filterResult.hasStationsInArea ->
            Notice(stringResource(R.string.results_empty)) { ResetFilters(viewModel::resetFilters) }
        else -> Notice(stringResource(R.string.area_empty, stringResource(state.prefs.activeFuel.labelRes)))
    }
}

@Composable
private fun BusyNotice(@StringRes text: Int) = Notice(stringResource(text)) {
    CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(24.dp))
}

@Composable
private fun ResetFilters(onClick: () -> Unit) =
    SecondaryActionButton(text = stringResource(R.string.filters_reset), onClick = onClick)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Notice(text: String, actions: @Composable () -> Unit = {}) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(8.dp)
    ) {
        Text(text, style = MaterialTheme.typography.titleSmall, textAlign = TextAlign.Center)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) { actions() }
    }
}

@Composable
private fun PickedPoint(onRoute: () -> Unit, onDismiss: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 4.dp)) {
        Text(
            text = stringResource(R.string.map_picked_point),
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.weight(1f)
        )
        SecondaryActionButton(text = stringResource(R.string.route_to_here), onClick = onRoute)
        IconButton(onClick = onDismiss) {
            Icon(Icons.Outlined.Close, stringResource(R.string.action_close))
        }
    }
}

@Composable
private fun ColumnScope.RouteSummary(
    route: ActiveRoute,
    stationCount: Int,
    isRetrying: Boolean,
    onRetry: () -> Unit,
    onClose: () -> Unit
) {
    val colors = MaterialTheme.totemColors
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(
                    R.string.route_to,
                    route.destinationLabel ?: stringResource(R.string.map_picked_point)
                ),
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = stringResource(
                    R.string.route_summary,
                    route.routeDistanceKm.toInt(),
                    pluralStringResource(R.plurals.stations_count, stationCount, stationCount),
                    route.corridorKm.toInt()
                ),
                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                color = colors.label
            )
        }
        if (isRetrying) {
            CircularProgressIndicator(
                strokeWidth = 2.dp,
                color = colors.content,
                modifier = Modifier
                    .padding(12.dp)
                    .size(20.dp)
            )
        } else if (route.fallbackReason != null) {
            TextButton(onClick = onRetry) { Text(stringResource(R.string.action_retry), color = colors.content) }
        }
        IconButton(onClick = onClose) {
            Icon(Icons.Outlined.Close, stringResource(R.string.route_close))
        }
    }
    if (route.fallbackReason != null) {
        Text(
            text = stringResource(R.string.route_estimate, stringResource(route.fallbackReason.messageRes)),
            style = MaterialTheme.typography.bodySmall
        )
    }
}

/** Date of the ministry file and the reminder about the pump price: always in sight, as the data licence asks. */
@Composable
private fun DataNotice(state: ExploreUiState, onRefresh: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 4.dp)) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = dataNotice(state.syncInfo?.extractionDate),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            state.syncFailure?.let { failure ->
                Text(
                    text = stringResource(
                        if (failure.hasCachedData) R.string.sync_failed_cached else R.string.sync_failed,
                        stringResource(failure.error.messageRes)
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
        if (state.isSyncing) {
            CircularProgressIndicator(
                strokeWidth = 2.dp,
                modifier = Modifier
                    .padding(14.dp)
                    .size(20.dp)
            )
        } else {
            IconButton(onClick = onRefresh) {
                Icon(Icons.Outlined.Refresh, stringResource(R.string.data_update_now))
            }
        }
    }
}

/** Stays at the top of the list while it scrolls, with the way back to the map. */
@Composable
internal fun SortBar(selected: SortMode, onSelect: (SortMode) -> Unit, onShowMap: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .padding(end = 4.dp)
    ) {
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(horizontal = 16.dp),
            modifier = Modifier.weight(1f)
        ) {
            items(SortMode.entries) { mode ->
                ChoiceChip(
                    selected = selected == mode,
                    onClick = { onSelect(mode) },
                    label = stringResource(mode.labelRes)
                )
            }
        }
        IconButton(onClick = onShowMap) {
            Icon(painterResource(R.drawable.ic_map), stringResource(R.string.show_map))
        }
    }
}
