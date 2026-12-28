package io.github.fralaltro_ai.appieno.ui.explore

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.BottomSheetScaffold
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.material3.rememberStandardBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.coerceAtMost
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.ActivityCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import io.github.fralaltro_ai.appieno.R
import io.github.fralaltro_ai.appieno.domain.model.RoutePoint
import io.github.fralaltro_ai.appieno.domain.model.SortMode
import io.github.fralaltro_ai.appieno.domain.util.MAX_SEARCH_DIAGONAL_KM
import io.github.fralaltro_ai.appieno.domain.util.needsNewSearch
import io.github.fralaltro_ai.appieno.ui.components.ScrollToTopOnChange
import io.github.fralaltro_ai.appieno.ui.components.StationRow
import io.github.fralaltro_ai.appieno.ui.components.dataNotice
import io.github.fralaltro_ai.appieno.ui.detail.StationDetailSheet
import kotlin.math.roundToInt
import kotlinx.coroutines.isActive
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
    var isSettling by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    // Hidden is the map alone, with only a thin bar left at the bottom.
    val scaffoldState = rememberBottomSheetScaffoldState(
        rememberStandardBottomSheetState(skipHiddenState = false)
    )
    val sheetState = scaffoldState.bottomSheetState
    val listState = rememberLazyListState()

    // Asked by the app and not by the user: a refusal is an answer, not an error to show.
    val askOnOpen = rememberLocationRequest(onGranted = viewModel::requestCurrentLocation, onDenied = {})
    val askLocationPermission = rememberLocationRequest(
        onGranted = viewModel::requestCurrentLocation,
        onDenied = viewModel::onPermissionDenied
    )
    val askForRoute = rememberLocationRequest(
        onGranted = viewModel::calculateRoute,
        onDenied = viewModel::onPermissionDenied
    )
    val locate = {
        if (hasLocationPermission()) viewModel.requestCurrentLocation() else askLocationPermission()
    }

    LaunchedEffect(state.askLocation) {
        if (state.askLocation) {
            viewModel.onLocationAsked()
            askOnOpen()
        }
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.onResume() }

    ScrollToTopOnChange(state.resultsKey, listState, firstItem = SORT_BAR_INDEX)
    val isExpanded = sheetState.targetValue == SheetValue.Expanded
    // The closed sheet shows the top of the list, wherever it was left.
    LaunchedEffect(isExpanded) { if (!isExpanded) listState.scrollToItem(0) }
    val isMapOnly = sheetState.targetValue == SheetValue.Hidden
    val showSummary: () -> Unit = { scope.launch { sheetState.partialExpand() } }
    BackHandler(enabled = sheetState.currentValue != SheetValue.PartiallyExpanded, onBack = showSummary)
    // With the map alone, a search without results would look like a search that did nothing.
    LaunchedEffect(state.resultsKey) {
        val hasSearched = state.searchArea != null || state.activeRoute != null
        if (sheetState.targetValue == SheetValue.Hidden && hasSearched && state.filterResult.items.isEmpty()) {
            sheetState.partialExpand()
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val topInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
        val summaryHeight = with(LocalDensity.current) { summaryHeightPx.toDp() }
        val fullPeekHeight = HANDLE_HEIGHT + summaryHeight
        val sideBySide = maxHeight < 480.dp && maxWidth >= 600.dp
        // The status bar, the map credits and the buttons: on a low screen they would overlap.
        // Upright, the search button stands above the location one.
        val mapStrip = topInset + with(LocalDensity.current) { 16.sp.toDp() } + if (sideBySide) 88.dp else 144.dp
        val peekHeight = fullPeekHeight
            .coerceAtMost(minOf(maxHeight * MAX_PEEK_FRACTION, maxHeight - mapStrip))
            .coerceAtLeast(HANDLE_HEIGHT)
        val listHeight = maxHeight - topInset - HANDLE_HEIGHT - 8.dp
        // Material takes a sudden change of height, of the sheet or of the screen, for a drag: the
        // summary would slide away or open on the list. Read here, before the new height is applied,
        // the target is still the true one.
        val wasSummary = sheetState.targetValue == SheetValue.PartiallyExpanded
        LaunchedEffect(peekHeight, maxHeight) {
            if (!wasSummary && !isSettling) return@LaunchedEffect
            isSettling = true
            try {
                withFrameNanos { }
                sheetState.partialExpand()
            } finally {
                // Still settling only if another height came in the meantime, not if a finger took over.
                isSettling = !isActive
            }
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
                            noticeFirst = fullPeekHeight > peekHeight,
                            hasPickedPoint = pickedPoint != null,
                            onRouteToPickedPoint = {
                                pickedPoint?.let { viewModel.planRouteTo(RouteDestination(label = null, point = it)) }
                                pickedPoint = null
                            },
                            onDismissPickedPoint = { pickedPoint = null },
                            showsList = isExpanded,
                            onShowList = { scope.launch { sheetState.expand() } },
                            onOpenFilters = { showFilters = true },
                            onLocate = locate,
                            modifier = Modifier.onSizeChanged { summaryHeightPx = it.height }
                        )
                    }
                    if (state.filterResult.items.isNotEmpty()) {
                        stickyHeader(key = "sort") {
                            SortBar(state.prefs.sortMode, viewModel::setSortMode, onShowMap = showSummary)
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
                onPickPoint = {
                    pickedPoint = it
                    showSummary()
                },
                topInset = topInset,
                sheetHeight = peekHeight,
                // Unknown until the first layout.
                visibleSheetHeight = {
                    runCatching { constraints.maxHeight - sheetState.requireOffset() }.getOrDefault(0f)
                },
                isMapOnly = isMapOnly,
                onToggleMapOnly = { if (isMapOnly) showSummary() else scope.launch { sheetState.hide() } },
                onLocate = locate,
                onAllowLocation = askLocationPermission,
                buttonsSideBySide = sideBySide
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
            locationIssue = state.locationIssue,
            canStartFromMap = state.searchArea != null,
            onRetryFromGps = { if (hasLocationPermission()) viewModel.calculateRoute() else askForRoute() },
            onStartFromMapCenter = { viewModel.calculateRoute(fromMapCenter = true) },
            onDismiss = viewModel::closeRoutePlanner
        )
    }

    val placeSearch = viewModel.placeSearch
    if (placeSearch.state.isOpen) {
        PlaceSearchSheet(
            state = placeSearch.state,
            query = placeSearch.query,
            noticeAccepted = state.prefs.placeNoticeAccepted,
            onAcceptNotice = viewModel::acceptPlaceNotice,
            onQueryChange = placeSearch::onQueryChange,
            onSearch = placeSearch::searchNow,
            onSelect = {
                pickedPoint = null
                viewModel.showPlace(it)
                showSummary()
            },
            onDismiss = placeSearch::close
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

/** Shows the system request. [onDenied] receives true when Android will not show it again. */
@Composable
private fun rememberLocationRequest(onGranted: () -> Unit, onDenied: (isBlocked: Boolean) -> Unit): () -> Unit {
    val activity = LocalContext.current.findActivity()
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        if (result.values.any { it }) {
            onGranted()
        } else {
            onDenied(
                activity != null && LOCATION_PERMISSIONS.none {
                    ActivityCompat.shouldShowRequestPermissionRationale(activity, it)
                }
            )
        }
    }
    return { launcher.launch(LOCATION_PERMISSIONS) }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
private fun SheetHandle(isExpanded: Boolean) {
    // The scaffold makes the handle a button that opens and closes the sheet: a screen reader needs its name.
    val label = stringResource(if (isExpanded) R.string.show_map else R.string.show_list)
    HandleMark(Modifier.semantics { contentDescription = label })
}

@Composable
private fun HandleMark(modifier: Modifier = Modifier) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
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

/** What stays of the sheet when the map is alone: the prices on the map always need their date. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DataBar(notice: String, isVisible: Boolean, onOpen: () -> Unit, modifier: Modifier = Modifier) {
    var draggedPx by remember { mutableFloatStateOf(0f) }
    Surface(
        shape = BottomSheetDefaults.ExpandedShape,
        shadowElevation = 8.dp,
        modifier = modifier
            // As wide as the sheet, or it would stick out behind it on a wide screen.
            .widthIn(max = BottomSheetDefaults.SheetMaxWidth)
            .fillMaxWidth()
            // The sheet covers it most of the time: a screen reader must not find it there.
            .then(if (isVisible) Modifier else Modifier.clearAndSetSemantics { })
            .draggable(
                state = rememberDraggableState { draggedPx += it },
                orientation = Orientation.Vertical,
                onDragStarted = { draggedPx = 0f },
                onDragStopped = { if (draggedPx < 0f) onOpen() }
            )
            .clickable(onClickLabel = stringResource(R.string.show_prices), onClick = onOpen)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            HandleMark()
            Text(
                text = notice,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp)
            )
        }
    }
}

/**
 * The map and what floats on it. [sheetHeight] is the part covered by the closed sheet and
 * [visibleSheetHeight] the one covered right now, in pixels, while a finger moves it.
 */
@Composable
private fun MapArea(
    state: ExploreUiState,
    viewModel: ExploreViewModel,
    pickedPoint: RoutePoint?,
    onPickPoint: (RoutePoint) -> Unit,
    topInset: Dp,
    sheetHeight: Dp,
    visibleSheetHeight: () -> Float,
    isMapOnly: Boolean,
    onToggleMapOnly: () -> Unit,
    onLocate: () -> Unit,
    onAllowLocation: () -> Unit,
    buttonsSideBySide: Boolean
) {
    var viewport by remember { mutableStateOf(viewModel.mapCamera.viewport) }
    var barHeightPx by remember { mutableIntStateOf(0) }
    val barHeight = with(LocalDensity.current) { barHeightPx.toDp() }
    val sheetHeightPx = with(LocalDensity.current) { sheetHeight.toPx() }
    Box(modifier = Modifier.fillMaxSize()) {
        ApPienoMap(
            stations = state.filterResult.items,
            target = state.mapTarget,
            moveCameraToken = state.moveCameraToken,
            onStationClick = viewModel::openStationDetail,
            camera = viewModel.mapCamera,
            onCameraIdle = { viewport = it },
            onLongPress = onPickPoint,
            userLocation = state.userLocation,
            destination = pickedPoint ?: state.activeRoute?.points?.last()
                ?: state.searchArea?.takeIf { it.label != null }?.let { RoutePoint(it.lat, it.lon) },
            route = state.activeRoute,
            fitRouteBoundsToken = state.fitRouteBoundsToken,
            coveredArea = PaddingValues(top = topInset, bottom = if (isMapOnly) barHeight else sheetHeight),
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

        DataBar(
            notice = dataNotice(state.syncInfo?.extractionDate),
            isVisible = isMapOnly,
            onOpen = onToggleMapOnly,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .onSizeChanged { barHeightPx = it.height }
        )
        Row(
            verticalAlignment = Alignment.Bottom,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                // Follows the sheet while it is dragged, but not up to the list.
                .offset {
                    val covered = visibleSheetHeight().coerceAtMost(sheetHeightPx).coerceAtLeast(barHeightPx.toFloat())
                    IntOffset(0, -covered.roundToInt())
                }
                .fillMaxWidth()
                .padding(start = 12.dp, end = 12.dp, bottom = 12.dp)
        ) {
            MapButton(
                icon = painterResource(if (isMapOnly) R.drawable.ic_fullscreen_exit else R.drawable.ic_fullscreen),
                label = if (isMapOnly) R.string.show_prices else R.string.show_map_only,
                onClick = onToggleMapOnly
            )
            // As high as the round buttons, so that the labelled one stays in line with them.
            Box(contentAlignment = Alignment.Center, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                viewport?.let { SearchHereButton(state, it, viewModel) }
            }
            val search = @Composable {
                MapButton(
                    icon = rememberVectorPainter(Icons.Outlined.Search),
                    label = R.string.place_search,
                    onClick = viewModel.placeSearch::open
                )
            }
            val myLocation = @Composable {
                MapButton(
                    icon = painterResource(R.drawable.ic_my_location),
                    label = R.string.map_center_on_me,
                    onClick = onLocate,
                    isBusy = state.isLocating
                )
            }
            if (buttonsSideBySide) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    search()
                    myLocation()
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    search()
                    myLocation()
                }
            }
        }
    }
}

@Composable
private fun SearchHereButton(state: ExploreUiState, viewport: MapViewport, viewModel: ExploreViewModel) {
    val (center, visible) = viewport
    val isNew = needsNewSearch(state.searchArea, state.prefs.radiusKm.toDouble(), center.lat, center.lon, visible)
    if (state.activeRoute != null || !isNew) return
    val isTooWide = visible.diagonalKm > MAX_SEARCH_DIAGONAL_KM
    Button(
        onClick = { if (isTooWide) viewModel.zoomInToSearch(viewport) else viewModel.searchInArea(viewport) },
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp)
    ) {
        Text(
            text = stringResource(if (isTooWide) R.string.search_zoom_in else R.string.search_this_area),
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun MapButton(icon: Painter, @StringRes label: Int, onClick: () -> Unit, isBusy: Boolean = false) {
    FloatingActionButton(
        // A fresh position can take some seconds: a second tap would start the wait again.
        onClick = { if (!isBusy) onClick() },
        shape = CircleShape,
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.size(48.dp)
    ) {
        if (isBusy) {
            val searching = stringResource(R.string.location_searching)
            CircularProgressIndicator(
                strokeWidth = 2.dp,
                modifier = Modifier
                    .size(20.dp)
                    .semantics { contentDescription = searching }
            )
        } else {
            Icon(icon, stringResource(label))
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
                        LocationIssue.BLOCKED -> R.string.location_blocked
                        LocationIssue.DISABLED -> R.string.location_disabled
                        LocationIssue.UNAVAILABLE -> R.string.location_unavailable
                        LocationIssue.OUTSIDE_ITALY -> R.string.location_outside_italy
                    }
                ),
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 8.dp)
            )
            val context = LocalContext.current
            val (label, action) = when (issue) {
                LocationIssue.DENIED -> R.string.action_allow to onAllow
                LocationIssue.BLOCKED, LocationIssue.DISABLED ->
                    R.string.action_open_settings to { openLocationSettings(context, issue) }
                LocationIssue.UNAVAILABLE -> R.string.action_retry to onRetry
                LocationIssue.OUTSIDE_ITALY -> null to {}
            }
            if (label != null) TextButton(onClick = action) { Text(stringResource(label)) }
            IconButton(onClick = onDismiss) {
                Icon(Icons.Outlined.Close, stringResource(R.string.action_close))
            }
        }
    }
}
