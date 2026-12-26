package io.github.fralaltro_ai.appieno.ui.explore

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.List
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.fralaltro_ai.appieno.R
import io.github.fralaltro_ai.appieno.domain.model.ActiveRoute
import io.github.fralaltro_ai.appieno.domain.model.RoutePoint
import io.github.fralaltro_ai.appieno.domain.model.SortMode
import io.github.fralaltro_ai.appieno.domain.util.GeoMath
import io.github.fralaltro_ai.appieno.ui.components.ScrollToTopOnChange
import io.github.fralaltro_ai.appieno.ui.components.StationRow
import io.github.fralaltro_ai.appieno.ui.components.labelRes
import io.github.fralaltro_ai.appieno.ui.components.messageRes
import io.github.fralaltro_ai.appieno.ui.detail.StationDetailSheet
import kotlinx.coroutines.launch

@Composable
fun ExploreScreen(
    state: ExploreUiState,
    viewModel: ExploreViewModel,
    hasLocationPermission: () -> Boolean,
    modifier: Modifier = Modifier
) {
    // Saved across activity recreation (theme and language changes) and tab switches.
    var showList by rememberSaveable { mutableStateOf(false) }
    var showFilters by rememberSaveable { mutableStateOf(false) }
    val listState = rememberLazyListState()
    ScrollToTopOnChange(state.resultsKey, listState)
    var visibleCenter by remember { mutableStateOf(viewModel.mapCamera.camera ?: state.mapCenter) }
    var pickedPoint by remember { mutableStateOf<RoutePoint?>(null) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        if (result.values.any { it }) viewModel.requestCurrentLocation() else viewModel.onPermissionDenied()
    }
    val askLocationPermission = { permissionLauncher.launch(LOCATION_PERMISSIONS) }
    val routePermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        if (result.values.any { it }) viewModel.calculateRoute()
    }

    LaunchedEffect(Unit) {
        if (hasLocationPermission() && state.userLocation == null) viewModel.requestCurrentLocation(onOpen = true)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        ExploreTopBar(
            state = state,
            viewModel = viewModel,
            onOpenFilters = { showFilters = true }
        )
        if (state.isSyncing) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())

        state.activeRoute?.let { route ->
            RouteBanner(
                route = route,
                stationCount = state.filterResult.items.size,
                isRetrying = state.planner.isCalculating,
                onRetry = viewModel::retryRoute,
                onClose = viewModel::clearActiveRoute
            )
        }
        state.syncFailure?.let { failure ->
            Banner(
                text = stringResource(
                    if (failure.hasCachedData) R.string.sync_failed_cached else R.string.sync_failed,
                    stringResource(failure.error.messageRes)
                ),
                actionLabel = stringResource(R.string.action_retry),
                onAction = { viewModel.triggerSync(force = true) }
            )
        }
        when (state.locationIssue) {
            LocationIssue.DENIED -> Banner(
                text = stringResource(R.string.location_denied),
                actionLabel = stringResource(R.string.action_allow),
                onAction = askLocationPermission,
                onDismiss = viewModel::dismissLocationIssue
            )
            LocationIssue.UNAVAILABLE -> Banner(
                text = stringResource(R.string.location_unavailable),
                actionLabel = stringResource(R.string.action_retry),
                onAction = viewModel::requestCurrentLocation,
                onDismiss = viewModel::dismissLocationIssue
            )
            null -> Unit
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            if (showList) {
                Column(modifier = Modifier.fillMaxSize()) {
                    SortBar(selected = state.prefs.sortMode, onSelect = viewModel::setSortMode)
                    HorizontalDivider()
                    if (state.filterResult.items.isEmpty()) {
                        EmptyResults(state, viewModel)
                    } else {
                        LazyColumn(
                            state = listState,
                            contentPadding = PaddingValues(bottom = 80.dp),
                            modifier = Modifier
                                .fillMaxSize()
                                .background(MaterialTheme.colorScheme.surface)
                        ) {
                            items(state.filterResult.items, key = { it.station.idImpianto }) { item ->
                                StationRow(
                                    item = item,
                                    showTotalCost = state.prefs.sortMode == SortMode.CONVENIENCE_ASC,
                                    onClick = { viewModel.openStationDetail(item.station.idImpianto) },
                                    onToggleFavorite = {
                                        viewModel.toggleFavorite(item.station.idImpianto, item.isFavorite)
                                    }
                                )
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            }
                        }
                    }
                }
            } else {
                ApPienoMap(
                    stations = state.filterResult.items,
                    targetCenter = state.mapCenter,
                    moveCameraToken = state.moveCameraToken,
                    onStationClick = viewModel::openStationDetail,
                    camera = viewModel.mapCamera,
                    onCameraIdle = { visibleCenter = it },
                    onLongPress = { pickedPoint = it },
                    userLocation = state.userLocation,
                    destination = pickedPoint ?: state.activeRoute?.points?.last(),
                    route = state.activeRoute,
                    fitRouteBoundsToken = state.fitRouteBoundsToken,
                    modifier = Modifier.fillMaxSize()
                )

                // Credit readable without a tap, as the OSMF guidelines ask. The (i) of the map stays beside it.
                val uriHandler = LocalUriHandler.current
                Text(
                    text = "OpenFreeMap © OpenMapTiles © OpenStreetMap contributors",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(start = 40.dp, top = 8.dp, end = 8.dp)
                        .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.8f), MaterialTheme.shapes.extraSmall)
                        .clickable { runCatching { uriHandler.openUri("https://www.openstreetmap.org/copyright") } }
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                )

                val movedKm = GeoMath.haversineKm(
                    state.mapCenter.lat,
                    state.mapCenter.lon,
                    visibleCenter.lat,
                    visibleCenter.lon
                )
                if (state.activeRoute == null && movedKm > 0.4) {
                    Button(
                        onClick = {
                            viewModel.searchInArea(visibleCenter.lat, visibleCenter.lon, visibleCenter.zoom)
                        },
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            // Below the map attribution.
                            .padding(top = 40.dp, start = 48.dp, end = 48.dp)
                    ) {
                        Text(stringResource(R.string.search_this_area))
                    }
                }

                // A phone on its side has no height above the bottom buttons, but plenty of width beside them.
                val isShort = LocalConfiguration.current.screenHeightDp < 480
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 12.dp, bottom = if (isShort) 16.dp else 80.dp)
                ) {
                    SmallFloatingActionButton(
                        onClick = { viewModel.triggerSync(force = true) },
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = MaterialTheme.colorScheme.onSurface
                    ) {
                        Icon(Icons.Outlined.Refresh, stringResource(R.string.data_update_now))
                    }
                    SmallFloatingActionButton(
                        onClick = {
                            if (hasLocationPermission()) viewModel.requestCurrentLocation() else askLocationPermission()
                        },
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = MaterialTheme.colorScheme.onSurface
                    ) {
                        Icon(painterResource(R.drawable.ic_my_location), stringResource(R.string.map_center_on_me))
                    }
                }
            }

            val point = pickedPoint
            when {
                !showList && point != null -> PickedPointCard(
                    onRoute = {
                        pickedPoint = null
                        viewModel.planRouteTo(RouteDestination(label = null, point = point))
                    },
                    onDismiss = { pickedPoint = null },
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
                !showList && state.syncInfo == null && !state.isSyncing -> Surface(
                    shape = MaterialTheme.shapes.medium,
                    shadowElevation = 4.dp,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(16.dp)
                        .fillMaxWidth()
                ) {
                    DownloadPrompt(onDownload = { viewModel.triggerSync(force = true) })
                }
                else -> MapActions(
                    showList = showList,
                    stationCount = state.filterResult.items.size,
                    onToggleList = { showList = !showList },
                    onOpenRoute = viewModel::openRoutePlanner,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 16.dp)
                )
            }

            if (viewModel.searchQuery.trim().length >= 2) SearchResults(state, viewModel)
        }
    }

    if (showFilters) {
        FilterBottomSheet(
            prefs = state.prefs,
            availableBrands = state.filterResult.availableBrands,
            onRadiusChange = viewModel::setRadiusKm,
            onServiceFilterChange = viewModel::setServiceFilter,
            onRoadTypeChange = viewModel::setRoadTypeFilter,
            onWhitePumpsChange = viewModel::setWhitePumpsOnly,
            onSelectedBrandsChange = viewModel::setSelectedBrands,
            onFreshnessChange = viewModel::setFreshnessFilter,
            onMaxPriceChange = viewModel::setMaxPrice,
            onSortModeChange = viewModel::setSortMode,
            onReset = viewModel::resetFilters,
            onDismiss = { showFilters = false }
        )
    }

    if (state.planner.isOpen) {
        RoutePlannerSheet(
            planner = state.planner,
            noticeAccepted = state.prefs.routeNoticeAccepted,
            onAcceptNotice = viewModel::acceptRouteNotice,
            onKindChange = viewModel::setDestinationKind,
            query = viewModel.destinationQuery,
            onQueryChange = viewModel::onDestinationQueryChange,
            onSearch = viewModel::searchDestinationNow,
            onCorridorChange = viewModel::setRouteCorridorKm,
            onSelect = viewModel::planRouteTo,
            onRetryFromGps = {
                if (hasLocationPermission()) viewModel.calculateRoute() else routePermissionLauncher.launch(
                    LOCATION_PERMISSIONS
                )
            },
            onStartFromMapCenter = { viewModel.calculateRoute(fromMapCenter = true) },
            onDismiss = viewModel::closeRoutePlanner
        )
    }

    val detail = state.selectedStationDetail
    if (detail != null) {
        StationDetailSheet(
            detail = detail,
            preferredNavPackage = state.prefs.preferredNavPackage,
            liveInfo = state.liveInfo,
            isLoadingLive = state.isLoadingLive,
            liveError = state.liveError,
            onToggleFavorite = { viewModel.toggleFavorite(detail.station.idImpianto, detail.isFavorite) },
            onCheckLive = { viewModel.fetchLiveStation(detail.station.idImpianto) },
            onDismiss = viewModel::dismissStationDetail
        )
    }
}

private val LOCATION_PERMISSIONS =
    arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)

/** On the map: list and route side by side. On the list: only the way back to the map. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MapActions(
    showList: Boolean,
    stationCount: Int,
    onToggleList: () -> Unit,
    onOpenRoute: () -> Unit,
    modifier: Modifier = Modifier
) {
    val elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp)
    // Wraps instead of squeezing the labels when the text is very large.
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), modifier = modifier) {
        Button(
            onClick = onToggleList,
            elevation = elevation,
            // Not the primary colour: in the dark theme it is the same orange as the route button.
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.inverseSurface,
                contentColor = MaterialTheme.colorScheme.inverseOnSurface
            )
        ) {
            if (showList) {
                Icon(painterResource(R.drawable.ic_map), null, Modifier.size(20.dp))
            } else {
                Icon(Icons.AutoMirrored.Outlined.List, null, Modifier.size(20.dp))
            }
            Spacer(Modifier.width(8.dp))
            Text(stringResource(if (showList) R.string.show_map else R.string.show_list, stationCount))
        }
        if (!showList) {
            Button(
                onClick = onOpenRoute,
                elevation = elevation,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            ) {
                Icon(painterResource(R.drawable.ic_route), null, Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.route))
            }
        }
    }
}

@Composable
private fun SortBar(selected: SortMode, onSelect: (SortMode) -> Unit) {
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(horizontal = 16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
    ) {
        items(SortMode.entries) { mode ->
            FilterChip(
                selected = selected == mode,
                onClick = { onSelect(mode) },
                label = { Text(stringResource(mode.labelRes)) }
            )
        }
    }
}

@Composable
private fun EmptyResults(state: ExploreUiState, viewModel: ExploreViewModel) {
    val route = state.activeRoute
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp)
    ) {
        when {
            state.isSyncing -> {
                CircularProgressIndicator()
                Message(stringResource(R.string.data_downloading))
            }
            state.syncInfo == null -> DownloadPrompt(onDownload = { viewModel.triggerSync(force = true) })
            route != null -> {
                Message(
                    stringResource(
                        R.string.route_empty,
                        stringResource(state.prefs.activeFuel.labelRes),
                        route.corridorKm.toInt()
                    )
                )
                CORRIDORS_KM.filter { it > route.corridorKm }.forEach { km ->
                    Button(onClick = { viewModel.setRouteCorridorKm(km) }) {
                        Text(stringResource(R.string.route_widen, km.toInt()))
                    }
                }
                if (countActiveFilters(state.prefs) > 0) {
                    TextButton(onClick = viewModel::resetFilters) { Text(stringResource(R.string.filters_reset)) }
                }
            }
            else -> {
                Message(stringResource(R.string.results_empty))
                Button(onClick = viewModel::resetFilters) { Text(stringResource(R.string.filters_reset)) }
            }
        }
    }
}

@Composable
private fun Message(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center
    )
}

@Composable
private fun DownloadPrompt(onDownload: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.padding(12.dp)
    ) {
        Text(
            text = stringResource(R.string.data_missing),
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f)
        )
        Button(onClick = onDownload) { Text(stringResource(R.string.action_download)) }
    }
}

@Composable
private fun PickedPointCard(onRoute: () -> Unit, onDismiss: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        shadowElevation = 4.dp,
        modifier = modifier
            .padding(16.dp)
            .fillMaxWidth()
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 16.dp)) {
            Text(
                text = stringResource(R.string.map_picked_point),
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.weight(1f)
            )
            Button(onClick = onRoute, modifier = Modifier.padding(vertical = 8.dp)) {
                Text(stringResource(R.string.route_to_here))
            }
            IconButton(onClick = onDismiss) {
                Icon(Icons.Outlined.Close, stringResource(R.string.action_close))
            }
        }
    }
}

@Composable
private fun RouteBanner(
    route: ActiveRoute,
    stationCount: Int,
    isRetrying: Boolean,
    onRetry: () -> Unit,
    onClose: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.secondaryContainer)
            .padding(start = 16.dp)
    ) {
        Column(modifier = Modifier.weight(1f).padding(vertical = 8.dp)) {
            Text(
                text = stringResource(
                    R.string.route_to,
                    route.destinationLabel ?: stringResource(R.string.map_picked_point)
                ),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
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
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )
            if (route.fallbackReason != null) {
                Text(
                    text = stringResource(R.string.route_estimate, stringResource(route.fallbackReason.messageRes)),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
        }
        if (isRetrying) {
            CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.padding(12.dp).size(20.dp))
        } else if (route.fallbackReason != null) {
            TextButton(onClick = onRetry) {
                Text(stringResource(R.string.action_retry), color = MaterialTheme.colorScheme.onSecondaryContainer)
            }
        }
        IconButton(onClick = onClose) {
            Icon(
                Icons.Outlined.Close,
                contentDescription = stringResource(R.string.route_close),
                tint = MaterialTheme.colorScheme.onSecondaryContainer
            )
        }
    }
}

@Composable
private fun Banner(
    text: String,
    actionLabel: String,
    onAction: () -> Unit,
    onDismiss: (() -> Unit)? = null
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .padding(start = 16.dp, end = 4.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.weight(1f).padding(vertical = 8.dp)
        )
        TextButton(onClick = onAction) { Text(actionLabel) }
        if (onDismiss != null) {
            IconButton(onClick = onDismiss) {
                Icon(Icons.Outlined.Close, stringResource(R.string.action_close))
            }
        }
    }
}
