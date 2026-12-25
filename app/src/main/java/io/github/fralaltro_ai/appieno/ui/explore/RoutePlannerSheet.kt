package io.github.fralaltro_ai.appieno.ui.explore

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.fralaltro_ai.appieno.R
import io.github.fralaltro_ai.appieno.domain.model.RoutePoint
import io.github.fralaltro_ai.appieno.ui.components.displayName
import io.github.fralaltro_ai.appieno.ui.components.messageRes

internal val CORRIDORS_KM = listOf(1.0, 2.0, 5.0)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoutePlannerSheet(
    planner: RoutePlannerState,
    query: String,
    noticeAccepted: Boolean,
    onAcceptNotice: () -> Unit,
    onKindChange: (DestinationKind) -> Unit,
    onQueryChange: (String) -> Unit,
    onSearch: () -> Unit,
    onCorridorChange: (Double) -> Unit,
    onSelect: (RouteDestination) -> Unit,
    onRetryFromGps: () -> Unit,
    onStartFromMapCenter: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight()
                .imePadding()
        ) {
            Text(
                text = stringResource(R.string.route_title),
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier
                    .padding(horizontal = 16.dp)
                    .semantics { heading() }
            )
            if (!noticeAccepted) {
                ServicesNotice(onAcceptNotice)
            } else {
                Planner(
                    planner,
                    query,
                    onKindChange,
                    onQueryChange,
                    onSearch,
                    onCorridorChange,
                    onSelect,
                    onRetryFromGps,
                    onStartFromMapCenter
                )
            }
        }
    }
}

/** Shown once, before anything is sent: which services are used and what each one receives. */
@Composable
private fun ServicesNotice(onAccept: () -> Unit) {
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Text(stringResource(R.string.route_notice_intro), style = MaterialTheme.typography.bodyMedium)
        Text(stringResource(R.string.route_notice_photon), style = MaterialTheme.typography.bodyMedium)
        Text(stringResource(R.string.route_notice_osrm), style = MaterialTheme.typography.bodyMedium)
        Text(
            text = stringResource(R.string.route_notice_change),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Button(onClick = onAccept, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.route_notice_accept))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Planner(
    planner: RoutePlannerState,
    query: String,
    onKindChange: (DestinationKind) -> Unit,
    onQueryChange: (String) -> Unit,
    onSearch: () -> Unit,
    onCorridorChange: (Double) -> Unit,
    onSelect: (RouteDestination) -> Unit,
    onRetryFromGps: () -> Unit,
    onStartFromMapCenter: () -> Unit
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val focusRequester = remember { FocusRequester() }
    val search = {
        focusManager.clearFocus()
        onSearch()
    }
    LaunchedEffect(Unit) {
        // With a destination already picked on the map there is nothing to type.
        if (planner.destination == null) focusRequester.requestFocus()
    }

    // One scrolling page: with the phone on its side the keyboard leaves room for the field only.
    Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
            Text(
                text = stringResource(R.string.route_origin_gps),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            DestinationKindSelector(planner.kind, onKindChange, modifier = Modifier.padding(top = 12.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(top = 8.dp)
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    placeholder = {
                        Text(
                            text = stringResource(
                                when (planner.kind) {
                                    DestinationKind.PLACES -> R.string.route_place_hint
                                    DestinationKind.STATIONS -> R.string.route_station_hint
                                }
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { onQueryChange("") }) {
                                Icon(Icons.Outlined.Close, stringResource(R.string.action_clear))
                            }
                        }
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { search() }),
                    modifier = Modifier
                        .weight(1f)
                        .focusRequester(focusRequester)
                )
                FilledIconButton(
                    onClick = search,
                    enabled = query.trim().length >= planner.kind.minChars,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.size(56.dp)
                ) {
                    Icon(Icons.Outlined.Search, stringResource(R.string.action_search))
                }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
                Text(
                    text = stringResource(R.string.route_corridor),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier
                        .align(Alignment.CenterVertically)
                        .weight(1f)
                )
                CORRIDORS_KM.forEach { km ->
                    FilterChip(
                        selected = planner.corridorKm == km,
                        onClick = { onCorridorChange(km) },
                        label = { Text(stringResource(R.string.distance_km, km.toInt())) }
                    )
                }
            }
        }
        HorizontalDivider(modifier = Modifier.padding(top = 8.dp), color = MaterialTheme.colorScheme.outlineVariant)

        if (planner.isCalculating || planner.originUnavailable || planner.routeError != null) {
            CalculationStatus(planner, onRetryFromGps, onStartFromMapCenter)
        }

        planner.addresses.forEach { address ->
            PlaceRow(
                title = address.displayName,
                subtitle = address.subtitle,
                enabled = !planner.isCalculating,
                onClick = {
                    focusManager.clearFocus()
                    onSelect(RouteDestination(address.displayName, RoutePoint(address.lat, address.lon)))
                }
            )
        }
        planner.stations.forEach { station ->
            PlaceRow(
                title = station.displayName(context),
                subtitle = station.fullAddress,
                enabled = !planner.isCalculating,
                onClick = {
                    focusManager.clearFocus()
                    onSelect(RouteDestination(station.displayName(context), RoutePoint(station.lat, station.lon)))
                }
            )
        }
        val nothingFound = planner.hasSearched && planner.addresses.isEmpty() && planner.stations.isEmpty()
        if (planner.isSearching || nothingFound || planner.searchError != null) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                SearchStatus(
                    isSearching = planner.isSearching,
                    nothingFound = nothingFound,
                    error = planner.searchError,
                    nothingFoundText = when (planner.kind) {
                        DestinationKind.PLACES -> R.string.search_nothing_found
                        DestinationKind.STATIONS -> R.string.route_station_not_found
                    }
                )
            }
        }

        Text(
            text = stringResource(R.string.route_disclaimer),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(16.dp)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DestinationKindSelector(
    selected: DestinationKind,
    onSelect: (DestinationKind) -> Unit,
    modifier: Modifier = Modifier
) {
    SingleChoiceSegmentedButtonRow(modifier = modifier.fillMaxWidth()) {
        DestinationKind.entries.forEachIndexed { index, kind ->
            SegmentedButton(
                selected = kind == selected,
                onClick = { onSelect(kind) },
                shape = SegmentedButtonDefaults.itemShape(index, DestinationKind.entries.size)
            ) {
                Text(
                    stringResource(
                        when (kind) {
                            DestinationKind.PLACES -> R.string.route_places
                            DestinationKind.STATIONS -> R.string.search_stations
                        }
                    )
                )
            }
        }
    }
}

@Composable
private fun CalculationStatus(
    planner: RoutePlannerState,
    onRetryFromGps: () -> Unit,
    onStartFromMapCenter: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(16.dp)) {
        when {
            planner.isCalculating -> Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                Text(stringResource(R.string.route_calculating), style = MaterialTheme.typography.bodyMedium)
            }
            planner.originUnavailable -> {
                Text(stringResource(R.string.route_no_origin), style = MaterialTheme.typography.bodyMedium)
                Button(onClick = onStartFromMapCenter) {
                    Text(stringResource(R.string.route_from_map_center))
                }
                OutlinedButton(onClick = onRetryFromGps) { Text(stringResource(R.string.route_use_my_location)) }
            }
            planner.routeError != null -> Text(
                text = stringResource(planner.routeError.messageRes),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error
            )
        }
    }
}
