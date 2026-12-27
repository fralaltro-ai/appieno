package io.github.fralaltro_ai.appieno.ui.explore

import android.Manifest
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.BottomSheetScaffold
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberBottomSheetScaffoldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceAtMost
import androidx.compose.ui.unit.dp
import io.github.fralaltro_ai.appieno.R
import io.github.fralaltro_ai.appieno.domain.model.RoutePoint
import io.github.fralaltro_ai.appieno.domain.model.SortMode
import io.github.fralaltro_ai.appieno.domain.util.GeoMath
import io.github.fralaltro_ai.appieno.ui.components.ScrollToTopOnChange
import io.github.fralaltro_ai.appieno.ui.components.StationRow
import io.github.fralaltro_ai.appieno.ui.detail.StationDetailSheet
import kotlinx.coroutines.launch

private val HANDLE_HEIGHT = 24.dp

/** The closed sheet never covers more than this part of the screen, whatever the text size. */
private const val MAX_PEEK_FRACTION = 0.6f

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExploreScreen(
    state: ExploreUiState,
    viewModel: ExploreViewModel,
    hasLocationPermission: () -> Boolean,
    modifier: Modifier = Modifier
) {
    // Saved across activity recreation (theme and language changes) and tab switches.
    var showFilters by rememberSaveable { mutableStateOf(false) }
    var summaryHeightPx by rememberSaveable { mutableIntStateOf(0) }
    var pickedPoint by remember { mutableStateOf<RoutePoint?>(null) }
    val scope = rememberCoroutineScope()
    val scaffoldState = rememberBottomSheetScaffoldState()
    val sheetState = scaffoldState.bottomSheetState
    val listState = rememberLazyListState()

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

    ScrollToTopOnChange(state.resultsKey, listState, firstItem = SORT_BAR_INDEX)
    val isExpanded = sheetState.targetValue == SheetValue.Expanded
    // The closed sheet shows the top of the list, wherever it was left.
    LaunchedEffect(isExpanded) { if (!isExpanded) listState.scrollToItem(0) }
    val showMap: () -> Unit = { scope.launch { sheetState.partialExpand() } }
    BackHandler(enabled = sheetState.currentValue == SheetValue.Expanded, onBack = showMap)

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val topInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
        val summaryHeight = with(LocalDensity.current) { summaryHeightPx.toDp() }
        val peekHeight = (HANDLE_HEIGHT + summaryHeight).coerceAtMost(maxHeight * MAX_PEEK_FRACTION)
        val sideBySide = maxHeight < 480.dp && maxWidth >= 600.dp
        val listHeight = maxHeight - topInset - HANDLE_HEIGHT - 8.dp
        // Material misses a height, of the sheet or of the screen, that changes while the sheet is
        // closing: settle it again.
        LaunchedEffect(peekHeight, maxHeight) {
            withFrameNanos { }
            if (sheetState.targetValue == SheetValue.PartiallyExpanded) sheetState.partialExpand()
        }

        BottomSheetScaffold(
            scaffoldState = scaffoldState,
            sheetPeekHeight = peekHeight,
            sheetContainerColor = MaterialTheme.colorScheme.surface,
            sheetContentColor = MaterialTheme.colorScheme.onSurface,
            sheetShadowElevation = 8.dp,
            sheetDragHandle = { SheetHandle(isExpanded) },
            sheetContent = {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(listHeight)
                ) {
                    item(key = "summary") {
                        SheetSummary(
                            state = state,
                            viewModel = viewModel,
                            sideBySide = sideBySide,
                            hasPickedPoint = pickedPoint != null,
                            onRouteToPickedPoint = {
                                pickedPoint?.let { viewModel.planRouteTo(RouteDestination(label = null, point = it)) }
                                pickedPoint = null
                            },
                            onDismissPickedPoint = { pickedPoint = null },
                            showsList = isExpanded,
                            onShowList = { scope.launch { sheetState.expand() } },
                            onOpenFilters = { showFilters = true },
                            modifier = Modifier.onSizeChanged { summaryHeightPx = it.height }
                        )
                    }
                    if (state.filterResult.items.isNotEmpty()) {
                        stickyHeader(key = "sort") {
                            SortBar(state.prefs.sortMode, viewModel::setSortMode, onShowMap = showMap)
                        }
                    }
                    items(state.filterResult.items, key = { it.station.idImpianto }) { item ->
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        StationRow(
                            item = item,
                            showTotalCost = state.prefs.sortMode == SortMode.CONVENIENCE_ASC,
                            onClick = { viewModel.openStationDetail(item.station.idImpianto) },
                            onToggleFavorite = {
                                viewModel.toggleFavorite(item.station.idImpianto, item.isFavorite)
                            }
                        )
                    }
                }
            }
        ) {
            MapArea(
                state = state,
                viewModel = viewModel,
                pickedPoint = pickedPoint,
                onPickPoint = { pickedPoint = it },
                topInset = topInset,
                sheetHeight = peekHeight,
                onLocate = {
                    if (hasLocationPermission()) viewModel.requestCurrentLocation() else askLocationPermission()
                },
                onAllowLocation = askLocationPermission
            )
        }
    }

    if (showFilters) {
        FilterBottomSheet(
            prefs = state.prefs,
            resultCount = state.filterResult.items.size,
            availableBrands = state.filterResult.availableBrands,
            onRadiusChange = viewModel::setRadiusKm,
            onServiceFilterChange = viewModel::setServiceFilter,
            onIncludeSpecialChange = viewModel::setIncludeSpecialFuels,
            onRoadTypeChange = viewModel::setRoadTypeFilter,
            onWhitePumpsChange = viewModel::setWhitePumpsOnly,
            onSelectedBrandsChange = viewModel::setSelectedBrands,
            onFreshnessChange = viewModel::setFreshnessFilter,
            onMaxPriceChange = viewModel::setMaxPrice,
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
            activeFuel = state.prefs.activeFuel,
            preferredNavPackage = state.prefs.preferredNavPackage,
            liveInfo = state.liveInfo,
            isLoadingLive = state.isLoadingLive,
            liveError = state.liveError,
            onToggleFavorite = { viewModel.toggleFavorite(detail.station.idImpianto, detail.isFavorite) },
            onCheckLive = { viewModel.fetchLiveStation(detail.station.idImpianto) },
            onDismiss = viewModel::dismissStationDetail
        )
    }

    // The new route replaces what was on screen: show it on the map.
    LaunchedEffect(state.fitRouteBoundsToken) {
        if (state.fitRouteBoundsToken != viewModel.mapCamera.handledFitToken) sheetState.partialExpand()
    }
}

/** Position of the sort bar in the list, after the summary. */
private const val SORT_BAR_INDEX = 1

private val LOCATION_PERMISSIONS =
    arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)

@Composable
private fun SheetHandle(isExpanded: Boolean) {
    // The scaffold makes the handle a button that opens and closes the sheet: a screen reader needs its name.
    val label = stringResource(if (isExpanded) R.string.show_map else R.string.show_list)
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .semantics { contentDescription = label }
            .fillMaxWidth()
            .height(HANDLE_HEIGHT)
    ) {
        Box(
            Modifier
                .size(width = 32.dp, height = 4.dp)
                .background(MaterialTheme.colorScheme.outline, CircleShape)
        )
    }
}

/** The map and what floats on it. [sheetHeight] is the part covered by the closed sheet. */
@Composable
private fun MapArea(
    state: ExploreUiState,
    viewModel: ExploreViewModel,
    pickedPoint: RoutePoint?,
    onPickPoint: (RoutePoint) -> Unit,
    topInset: Dp,
    sheetHeight: Dp,
    onLocate: () -> Unit,
    onAllowLocation: () -> Unit
) {
    var visibleCenter by remember { mutableStateOf(viewModel.mapCamera.camera ?: state.mapCenter) }
    Box(modifier = Modifier.fillMaxSize()) {
        ApPienoMap(
            stations = state.filterResult.items,
            targetCenter = state.mapCenter,
            moveCameraToken = state.moveCameraToken,
            onStationClick = viewModel::openStationDetail,
            camera = viewModel.mapCamera,
            onCameraIdle = { visibleCenter = it },
            onLongPress = onPickPoint,
            userLocation = state.userLocation,
            destination = pickedPoint ?: state.activeRoute?.points?.last(),
            route = state.activeRoute,
            fitRouteBoundsToken = state.fitRouteBoundsToken,
            coveredArea = PaddingValues(top = topInset, bottom = sheetHeight),
            modifier = Modifier.fillMaxSize()
        )

        // Price pins pass under the status bar: keep the clock and the icons readable.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(topInset)
                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.8f))
        )
        Column(modifier = Modifier.padding(top = topInset)) {
            // Credit readable without a tap, as the OSMF guidelines ask. The (i) of the map stays beside it.
            val uriHandler = LocalUriHandler.current
            Text(
                text = "OpenFreeMap © OpenMapTiles © OpenStreetMap contributors",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier
                    .padding(start = 40.dp, top = 8.dp, end = 8.dp)
                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.8f), MaterialTheme.shapes.extraSmall)
                    .clickable { runCatching { uriHandler.openUri("https://www.openstreetmap.org/copyright") } }
                    .padding(horizontal = 6.dp, vertical = 4.dp)
            )
            LocationBanner(
                issue = state.locationIssue,
                onAllow = onAllowLocation,
                onRetry = viewModel::requestCurrentLocation,
                onDismiss = viewModel::dismissLocationIssue
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(start = 12.dp, end = 12.dp, bottom = sheetHeight + 12.dp)
        ) {
            // As wide as the button on the other side, so that the middle one is centred.
            Box(modifier = Modifier.width(48.dp))
            Box(contentAlignment = Alignment.Center, modifier = Modifier.weight(1f)) {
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
                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp)
                    ) {
                        Text(stringResource(R.string.search_this_area))
                    }
                }
            }
            FloatingActionButton(
                onClick = onLocate,
                shape = CircleShape,
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(painterResource(R.drawable.ic_my_location), stringResource(R.string.map_center_on_me))
            }
        }
    }
}

@Composable
private fun LocationBanner(issue: LocationIssue?, onAllow: () -> Unit, onRetry: () -> Unit, onDismiss: () -> Unit) {
    if (issue == null) return
    Surface(
        shape = MaterialTheme.shapes.medium,
        shadowElevation = 4.dp,
        modifier = Modifier
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .fillMaxWidth()
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 16.dp)) {
            Text(
                text = stringResource(
                    when (issue) {
                        LocationIssue.DENIED -> R.string.location_denied
                        LocationIssue.UNAVAILABLE -> R.string.location_unavailable
                    }
                ),
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 8.dp)
            )
            when (issue) {
                LocationIssue.DENIED -> TextButton(onClick = onAllow) { Text(stringResource(R.string.action_allow)) }
                LocationIssue.UNAVAILABLE -> TextButton(onClick = onRetry) {
                    Text(stringResource(R.string.action_retry))
                }
            }
            IconButton(onClick = onDismiss) {
                Icon(Icons.Outlined.Close, stringResource(R.string.action_close))
            }
        }
    }
}
