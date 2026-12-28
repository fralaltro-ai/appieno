package io.github.fralaltro_ai.appieno.ui.explore

import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.fralaltro_ai.appieno.R
import io.github.fralaltro_ai.appieno.domain.model.NetworkError
import io.github.fralaltro_ai.appieno.domain.model.RoutePoint
import io.github.fralaltro_ai.appieno.ui.components.ChoiceChip
import io.github.fralaltro_ai.appieno.ui.components.PrimaryActionButton
import io.github.fralaltro_ai.appieno.ui.components.SegmentedSelector
import io.github.fralaltro_ai.appieno.ui.components.SheetHeader
import io.github.fralaltro_ai.appieno.ui.components.displayName
import io.github.fralaltro_ai.appieno.ui.components.messageRes

internal val CORRIDORS_KM = listOf(1.0, 2.0, 5.0)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoutePlannerSheet(
    planner: RoutePlannerState,
    query: String,
    noticeAccepted: Boolean,
    locationIssue: LocationIssue?,
    /** False until an area is chosen: the middle of the whole country is nobody's starting point. */
    canStartFromMap: Boolean,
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
            SheetHeader(stringResource(R.string.route_title), onClose = onDismiss)
            if (!noticeAccepted) {
                ServicesNotice(
                    paragraphs = listOf(
                        R.string.route_notice_intro,
                        R.string.route_notice_photon,
                        R.string.route_notice_osrm
                    ),
                    footnote = R.string.route_notice_change,
                    onAccept = onAcceptNotice
                )
            } else {
                Planner(
                    planner,
                    query,
                    locationIssue,
                    canStartFromMap,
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
internal fun ServicesNotice(paragraphs: List<Int>, @StringRes footnote: Int, onAccept: () -> Unit) {
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        paragraphs.forEach { Text(stringResource(it), style = MaterialTheme.typography.bodyMedium) }
        Text(
            text = stringResource(footnote),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        PrimaryActionButton(
            text = stringResource(R.string.route_notice_accept),
            onClick = onAccept,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Planner(
    planner: RoutePlannerState,
    query: String,
    locationIssue: LocationIssue?,
    canStartFromMap: Boolean,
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
            SegmentedSelector(
                choices = DestinationKind.entries,
                selected = planner.kind,
                onSelect = onKindChange,
                modifier = Modifier.padding(top = 12.dp)
            ) { kind ->
                stringResource(
                    when (kind) {
                        DestinationKind.PLACES -> R.string.route_places
                        DestinationKind.STATIONS -> R.string.search_stations
                    }
                )
            }
            SearchField(
                query = query,
                hint = when (planner.kind) {
                    DestinationKind.PLACES -> R.string.route_place_hint
                    DestinationKind.STATIONS -> R.string.route_station_hint
                },
                minChars = planner.kind.minChars,
                onQueryChange = onQueryChange,
                onSearch = search,
                modifier = Modifier.padding(top = 8.dp),
                fieldModifier = Modifier.focusRequester(focusRequester)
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
                    ChoiceChip(
                        selected = planner.corridorKm == km,
                        onClick = { onCorridorChange(km) },
                        label = stringResource(R.string.distance_km, km.toInt())
                    )
                }
            }
        }
        HorizontalDivider(modifier = Modifier.padding(top = 8.dp), color = MaterialTheme.colorScheme.outlineVariant)

        if (planner.isCalculating || planner.originUnavailable || planner.routeError != null) {
            CalculationStatus(planner, locationIssue, canStartFromMap, onRetryFromGps, onStartFromMapCenter)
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

/** A text field with its Search button. [fieldModifier] goes to the field alone. */
@Composable
internal fun SearchField(
    query: String,
    @StringRes hint: Int,
    minChars: Int,
    onQueryChange: (String) -> Unit,
    onSearch: () -> Unit,
    modifier: Modifier = Modifier,
    fieldModifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier
    ) {
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            placeholder = { Text(stringResource(hint), maxLines = 1, overflow = TextOverflow.Ellipsis) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(Icons.Outlined.Close, stringResource(R.string.action_clear))
                    }
                }
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { onSearch() }),
            modifier = fieldModifier.weight(1f)
        )
        FilledIconButton(
            onClick = onSearch,
            enabled = query.trim().length >= minChars,
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier.size(56.dp)
        ) {
            Icon(Icons.Outlined.Search, stringResource(R.string.action_search))
        }
    }
}

@Composable
internal fun SearchStatus(
    isSearching: Boolean,
    nothingFound: Boolean,
    error: NetworkError?,
    @StringRes nothingFoundText: Int
) {
    when {
        isSearching -> Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
            Text(stringResource(R.string.search_in_progress), style = MaterialTheme.typography.bodyMedium)
        }
        error != null -> Text(
            text = stringResource(error.messageRes),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.error
        )
        nothingFound -> Text(
            text = stringResource(nothingFoundText),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
internal fun PlaceRow(title: String, subtitle: String, onClick: () -> Unit, enabled: Boolean) {
    Column(
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, onClick = onClick)
            .heightIn(min = 56.dp)
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Text(title, style = MaterialTheme.typography.titleSmall)
        if (subtitle.isNotBlank()) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun CalculationStatus(
    planner: RoutePlannerState,
    locationIssue: LocationIssue?,
    canStartFromMap: Boolean,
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
                if (canStartFromMap) {
                    Button(onClick = onStartFromMapCenter) {
                        Text(stringResource(R.string.route_from_map_center))
                    }
                }
                if (locationIssue == LocationIssue.BLOCKED || locationIssue == LocationIssue.DISABLED) {
                    val context = LocalContext.current
                    OutlinedButton(onClick = { openLocationSettings(context, locationIssue) }) {
                        Text(stringResource(R.string.action_open_settings))
                    }
                } else {
                    OutlinedButton(onClick = onRetryFromGps) { Text(stringResource(R.string.route_use_my_location)) }
                }
            }
            planner.routeError != null -> Text(
                text = stringResource(planner.routeError.messageRes),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error
            )
        }
    }
}
