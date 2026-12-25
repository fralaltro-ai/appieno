package io.github.fralaltro_ai.appieno.ui.explore

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.style.TextAlign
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
    /** Null until the notice about the online services is answered. */
    suggestionsChoice: Boolean?,
    onAcceptServices: (suggestWhileTyping: Boolean) -> Unit,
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
            if (suggestionsChoice == null) {
                ServicesNotice(onAcceptServices)
            } else {
                Planner(
                    planner,
                    query,
                    suggestionsChoice,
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
private fun ServicesNotice(onAccept: (suggestWhileTyping: Boolean) -> Unit) {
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
        Button(onClick = { onAccept(true) }, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.route_notice_suggest), textAlign = TextAlign.Center)
        }
        OutlinedButton(onClick = { onAccept(false) }, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.route_notice_on_request), textAlign = TextAlign.Center)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Planner(
    planner: RoutePlannerState,
    query: String,
    suggestWhileTyping: Boolean,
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
    LaunchedEffect(Unit) {
        // With a destination already picked on the map there is nothing to type.
        if (planner.destination == null) focusRequester.requestFocus()
    }

    Column(modifier = Modifier.padding(horizontal = 16.dp)) {
        Text(
            text = stringResource(R.string.route_origin_gps),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            placeholder = { Text(stringResource(R.string.route_destination_hint)) },
            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(Icons.Outlined.Close, stringResource(R.string.action_clear))
                    }
                }
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(
                onSearch = {
                    focusManager.clearFocus()
                    onSearch()
                }
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp)
                .focusRequester(focusRequester)
        )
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

    LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
        if (planner.isCalculating || planner.originUnavailable || planner.routeError != null) {
            item { CalculationStatus(planner, onRetryFromGps, onStartFromMapCenter) }
        }

        if (query.trim().length >= 3) {
            item { SectionTitle(stringResource(R.string.search_addresses)) }
            items(planner.addresses) { address ->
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
            item {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                    SearchStatus(
                        isSearching = planner.isSearching,
                        nothingFound = planner.hasSearched && planner.addresses.isEmpty(),
                        error = planner.searchError
                    )
                    val canSearch = !planner.isSearching && !planner.hasSearched
                    if (canSearch && (!suggestWhileTyping || planner.searchError != null)) {
                        OutlinedButton(onClick = onSearch) { Text(stringResource(R.string.search_address_online)) }
                    }
                }
            }
        }

        if (planner.stations.isNotEmpty()) {
            item { SectionTitle(stringResource(R.string.search_stations)) }
            items(planner.stations, key = { it.idImpianto }) { station ->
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
        }

        item {
            Text(
                text = stringResource(R.string.route_disclaimer),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(16.dp)
            )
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
