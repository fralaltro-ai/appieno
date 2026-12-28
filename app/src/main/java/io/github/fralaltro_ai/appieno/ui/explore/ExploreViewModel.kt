package io.github.fralaltro_ai.appieno.ui.explore

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import io.github.fralaltro_ai.appieno.AppContainer
import io.github.fralaltro_ai.appieno.data.local.FavoriteEntity
import io.github.fralaltro_ai.appieno.data.local.toDomain
import io.github.fralaltro_ai.appieno.data.location.LocationOutcome
import io.github.fralaltro_ai.appieno.data.remote.SyncOutcome
import io.github.fralaltro_ai.appieno.data.remote.toNetworkError
import io.github.fralaltro_ai.appieno.domain.model.ActiveRoute
import io.github.fralaltro_ai.appieno.domain.model.FilterResult
import io.github.fralaltro_ai.appieno.domain.model.FreshnessFilter
import io.github.fralaltro_ai.appieno.domain.model.FuelCategory
import io.github.fralaltro_ai.appieno.domain.model.FuelPrice
import io.github.fralaltro_ai.appieno.domain.model.GeocodingResult
import io.github.fralaltro_ai.appieno.domain.model.LiveStationInfo
import io.github.fralaltro_ai.appieno.domain.model.NetworkError
import io.github.fralaltro_ai.appieno.domain.model.RoadTypeFilter
import io.github.fralaltro_ai.appieno.domain.model.RoutePoint
import io.github.fralaltro_ai.appieno.domain.model.ServiceFilter
import io.github.fralaltro_ai.appieno.domain.model.SortMode
import io.github.fralaltro_ai.appieno.domain.model.Station
import io.github.fralaltro_ai.appieno.domain.model.StationDetail
import io.github.fralaltro_ai.appieno.domain.model.SyncInfo
import io.github.fralaltro_ai.appieno.domain.model.UserPreferences
import io.github.fralaltro_ai.appieno.domain.model.ZoneStats
import io.github.fralaltro_ai.appieno.domain.usecase.StationPriceCandidate
import io.github.fralaltro_ai.appieno.domain.util.BoundingBox
import io.github.fralaltro_ai.appieno.domain.util.Coverage
import io.github.fralaltro_ai.appieno.domain.util.GeoMath
import io.github.fralaltro_ai.appieno.domain.util.SearchArea
import io.github.fralaltro_ai.appieno.domain.util.resultsKey
import io.github.fralaltro_ai.appieno.ui.currentLanguage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class MapCenter(
    val lat: Double,
    val lon: Double,
    val zoom: Double = 12.5
)

enum class LocationIssue {
    DENIED,

    /** Android no longer shows the request: only the settings of the phone can change it. */
    BLOCKED,

    /** Location is off for the whole phone. */
    DISABLED,
    UNAVAILABLE,
    OUTSIDE_ITALY
}

/** What the map must show next. */
sealed interface MapTarget {
    data class Place(val center: MapCenter) : MapTarget
    data class Area(val box: BoundingBox) : MapTarget
}

/** What the map shows now: [box] leaves out what is under the sheet. */
data class MapViewport(val center: MapCenter, val box: BoundingBox)

data class SyncFailure(val error: NetworkError, val hasCachedData: Boolean)

/** Where the camera was. Outlives the map view, which theme changes and tab switches recreate. */
class MapCameraMemory {
    var viewport: MapViewport? = null
    var handledMoveToken = -1
    var handledFitToken = 0
}

data class RouteDestination(
    /** Null for a point picked on the map. */
    val label: String?,
    val point: RoutePoint
)

enum class DestinationKind(val minChars: Int) {
    PLACES(minChars = 3),
    /** Brands can be as short as "IP" or "Q8". */
    STATIONS(minChars = 2)
}

data class RoutePlannerState(
    val isOpen: Boolean = false,
    val kind: DestinationKind = DestinationKind.PLACES,
    val addresses: List<GeocodingResult> = emptyList(),
    val stations: List<Station> = emptyList(),
    val isSearching: Boolean = false,
    /** True once the search has answered for the text and the kind as they are now. */
    val hasSearched: Boolean = false,
    val searchError: NetworkError? = null,
    val corridorKm: Double = 2.0,
    /** Chosen, but still waiting for the notice, a starting point or the calculation. */
    val destination: RouteDestination? = null,
    val isCalculating: Boolean = false,
    val originUnavailable: Boolean = false,
    val routeError: NetworkError? = null
)

data class ExploreUiState(
    val prefs: UserPreferences = UserPreferences(),
    val mapTarget: MapTarget = MapTarget.Area(Coverage.ITALY),
    val moveCameraToken: Int = 0,
    /** Null until the user is located or picks an area on the map. */
    val searchArea: SearchArea? = null,
    val filterResult: FilterResult = NO_RESULTS,
    /** Identifies the query behind [filterResult]; always published in the same update. */
    val resultsKey: String = "",
    val syncInfo: SyncInfo? = null,
    val isSyncing: Boolean = false,
    val syncFailure: SyncFailure? = null,
    /** Last GPS position, unlike [searchArea] which is wherever the user is searching. */
    val userLocation: RoutePoint? = null,
    val isLocating: Boolean = false,
    /** The app was never allowed nor denied the location: ask for it now. */
    val askLocation: Boolean = false,
    val locationIssue: LocationIssue? = null,
    val selectedStationDetail: StationDetail? = null,
    val liveInfo: LiveStationInfo? = null,
    val isLoadingLive: Boolean = false,
    val liveError: NetworkError? = null,
    val activeRoute: ActiveRoute? = null,
    val fitRouteBoundsToken: Int = 0,
    val planner: RoutePlannerState = RoutePlannerState()
)

private val NO_RESULTS = FilterResult(
    items = emptyList(),
    stats = ZoneStats(0, null, null, null, null, null),
    gplSelfFallbackActive = false,
    availableBrands = emptyList(),
    hasStationsInArea = false
)

/** Close enough to see the streets around a point. */
private const val POINT_ZOOM = 12.0

/** From here a phone shows an area small enough to be searched. */
private const val SEARCH_ZOOM = 9.0
internal const val SUGGESTION_DELAY_MS = 400L

class ExploreViewModel(
    private val container: AppContainer
) : ViewModel() {

    private val _uiState = MutableStateFlow(ExploreUiState())
    val uiState: StateFlow<ExploreUiState> = _uiState.asStateFlow()

    val mapCamera = MapCameraMemory()

    private val queryArea = MutableStateFlow<SearchArea?>(null)
    private val activeRouteFlow = MutableStateFlow<ActiveRoute?>(null)
    private var plannerSearchJob: Job? = null
    private var routeJob: Job? = null
    private var locationJob: Job? = null
    private var hadPermission = false
    private var lastRouteOrigin: RoutePoint? = null
    private var lastRouteDestination: RouteDestination? = null
    private var initialSyncAttempted = false

    init {
        viewModelScope.launch {
            // Before the first results, so that they are already the ones of the last area.
            if (!container.locationProvider.hasLocationPermission()) startWithoutLocation()
            observeState()
        }
    }

    private suspend fun startWithoutLocation() {
        val prefs = container.preferencesRepository.preferences.first()
        prefs.lastArea?.let { box ->
            queryArea.value = SearchArea(box.centerLat, box.centerLon, box)
            showOnMap(MapTarget.Area(box))
        }
        if (!prefs.locationAsked) _uiState.update { it.copy(askLocation = true) }
    }

    private fun showOnMap(target: MapTarget) {
        _uiState.update { it.copy(mapTarget = target, moveCameraToken = it.moveCameraToken + 1) }
    }

    private fun observeState() {
        viewModelScope.launch {
            combine(
                container.preferencesRepository.preferences,
                container.fuelDao.observeFavoriteIds(),
                container.syncRepository.observeSyncInfo(),
                queryArea,
                activeRouteFlow
            ) { prefs, favIds, syncInfo, area, route ->
                Quint(prefs, favIds.toSet(), syncInfo, area, route)
            }.collectLatest { (prefs, favIds, syncInfo, area, route) ->
                _uiState.update {
                    it.copy(
                        prefs = prefs,
                        syncInfo = syncInfo,
                        searchArea = area,
                        activeRoute = route
                    )
                }

                if (!initialSyncAttempted && (syncInfo == null || syncInfo.stationCount == 0)) {
                    initialSyncAttempted = true
                    triggerSync(force = false)
                }

                refreshStations(prefs, favIds, area, route)
            }
        }
    }

    private suspend fun refreshStations(
        prefs: UserPreferences,
        favoriteIds: Set<Long>,
        area: SearchArea?,
        activeRoute: ActiveRoute?
    ) {
        val box = when {
            activeRoute != null -> GeoMath.polylineBoundingBox(activeRoute.points, activeRoute.corridorKm)
            area != null -> area.box ?: GeoMath.boundingBox(area.lat, area.lon, prefs.radiusKm.toDouble())
            else -> null
        }
        val result = if (box == null) NO_RESULTS else withContext(Dispatchers.IO) {
            val rows = container.fuelDao.getStationsWithPricesInBounds(
                minLat = box.minLat,
                maxLat = box.maxLat,
                minLon = box.minLon,
                maxLon = box.maxLon,
                fuelCategory = prefs.activeFuel.name
            )
            val candidates = rows.map { row ->
                StationPriceCandidate(
                    station = Station(
                        idImpianto = row.idImpianto,
                        gestore = row.gestore,
                        bandiera = row.bandiera,
                        tipoImpianto = row.tipoImpianto,
                        nomeImpianto = row.nomeImpianto,
                        indirizzo = row.indirizzo,
                        comune = row.comune,
                        provincia = row.provincia,
                        lat = row.lat,
                        lon = row.lon,
                        isWhitePump = row.isWhitePump
                    ),
                    price = FuelPrice(
                        idImpianto = row.idImpianto,
                        descCarburante = row.descCarburante,
                        fuelCategory = FuelCategory.entries.firstOrNull { it.name == row.fuelCategory } ?: FuelCategory.ALTRO,
                        isSpecial = row.isSpecial,
                        price = row.price,
                        isSelf = row.isSelf,
                        updatedAtMillis = row.updatedAtMillis
                    )
                )
            }
            container.filterStationsUseCase.execute(
                candidates = candidates,
                prefs = prefs,
                // Only the distance from the route counts when there is one.
                centerLat = area?.lat ?: box.centerLat,
                centerLon = area?.lon ?: box.centerLon,
                favoriteIds = favoriteIds,
                routeLine = activeRoute?.line,
                routeCorridorKm = activeRoute?.corridorKm ?: 0.0,
                searchBox = area?.box
            )
        }
        _uiState.update {
            it.copy(
                filterResult = result,
                resultsKey = resultsKey(prefs, area, activeRoute)
            )
        }
    }

    fun triggerSync(force: Boolean = true) {
        if (_uiState.value.isSyncing) return
        viewModelScope.launch {
            _uiState.update { it.copy(isSyncing = true, syncFailure = null) }
            when (val outcome = container.syncRepository.sync(force = force)) {
                is SyncOutcome.Updated -> {
                    _uiState.update { it.copy(isSyncing = false, syncFailure = null, syncInfo = outcome.info) }
                }
                is SyncOutcome.NotModified -> {
                    _uiState.update { it.copy(isSyncing = false, syncFailure = null) }
                }
                is SyncOutcome.Error -> {
                    _uiState.update {
                        it.copy(isSyncing = false, syncFailure = SyncFailure(outcome.error, outcome.hasCachedData))
                    }
                }
            }
        }
    }

    /** The screen is in front again, maybe after a visit to the settings of the phone. */
    fun onResume() {
        val hasPermission = container.locationProvider.hasLocationPermission()
        val isNew = hasPermission && !hadPermission
        hadPermission = hasPermission
        if (isNew) viewModelScope.launch { container.preferencesRepository.setLastArea(null) }
        if (_uiState.value.isLocating) return
        if (isNew || (hasPermission && _uiState.value.locationIssue == LocationIssue.DISABLED)) {
            requestCurrentLocation(onOpen = true)
        }
    }

    fun onLocationAsked() {
        _uiState.update { it.copy(askLocation = false) }
        viewModelScope.launch { container.preferencesRepository.setLocationAsked() }
    }

    /** With [onOpen] nobody asked to move: a route or an area chosen in the meantime wins. */
    fun requestCurrentLocation(onOpen: Boolean = false) {
        val previous = locationJob
        locationJob = viewModelScope.launch {
            previous?.cancelAndJoin()
            val areaBefore = queryArea.value
            val location = locateUser() ?: return@launch
            if (onOpen && (activeRouteFlow.value != null || queryArea.value != areaBefore)) return@launch
            if (!Coverage.isInside(location.lat, location.lon)) {
                _uiState.update { it.copy(locationIssue = LocationIssue.OUTSIDE_ITALY) }
                return@launch
            }
            showOnMap(MapTarget.Place(MapCenter(location.lat, location.lon, POINT_ZOOM)))
            queryArea.value = SearchArea(location.lat, location.lon)
        }
    }

    private suspend fun locateUser(): RoutePoint? {
        _uiState.update { it.copy(isLocating = true, locationIssue = null) }
        try {
            val (location, issue) = when (val outcome = container.locationProvider.getCurrentLocation()) {
                is LocationOutcome.Success -> RoutePoint(outcome.location.lat, outcome.location.lon) to null
                LocationOutcome.PermissionDenied -> null to LocationIssue.DENIED
                LocationOutcome.ProviderDisabled -> null to LocationIssue.DISABLED
                LocationOutcome.Unavailable -> null to LocationIssue.UNAVAILABLE
            }
            // A failed search also removes the old dot: it would pass for the current position.
            _uiState.update { it.copy(userLocation = location, locationIssue = issue) }
            return location
        } finally {
            _uiState.update { it.copy(isLocating = false) }
        }
    }

    fun onPermissionDenied(isBlocked: Boolean) {
        val issue = if (isBlocked) LocationIssue.BLOCKED else LocationIssue.DENIED
        _uiState.update { it.copy(locationIssue = issue) }
    }

    fun dismissLocationIssue() {
        _uiState.update { it.copy(locationIssue = null) }
    }

    fun searchInArea(viewport: MapViewport) {
        // A position that arrives later must not take the map away from the area just chosen.
        locationJob?.cancel()
        queryArea.value = SearchArea(viewport.center.lat, viewport.center.lon, viewport.box)
        // With the permission every opening starts from the position: there is nothing to remember.
        if (!container.locationProvider.hasLocationPermission()) {
            viewModelScope.launch { container.preferencesRepository.setLastArea(viewport.box) }
        }
    }

    fun zoomInToSearch(viewport: MapViewport) =
        showOnMap(MapTarget.Place(viewport.center.copy(zoom = SEARCH_ZOOM)))

    fun setActiveFuel(fuel: FuelCategory) {
        viewModelScope.launch { container.preferencesRepository.setActiveFuel(fuel) }
    }

    fun setIncludeSpecialFuels(include: Boolean) {
        viewModelScope.launch { container.preferencesRepository.setIncludeSpecialFuels(include) }
    }

    fun setServiceFilter(filter: ServiceFilter) {
        viewModelScope.launch { container.preferencesRepository.setServiceFilter(filter) }
    }

    /** Also goes back to searching around the centre: the last choice between radius and framed area wins. */
    fun setRadiusKm(radius: Int) {
        queryArea.update { it?.copy(box = null) }
        viewModelScope.launch { container.preferencesRepository.setRadiusKm(radius) }
    }

    fun setRoadTypeFilter(filter: RoadTypeFilter) {
        viewModelScope.launch { container.preferencesRepository.setRoadTypeFilter(filter) }
    }

    fun setSelectedBrands(brands: Set<String>) {
        viewModelScope.launch { container.preferencesRepository.setSelectedBrands(brands) }
    }

    fun setWhitePumpsOnly(only: Boolean) {
        viewModelScope.launch { container.preferencesRepository.setWhitePumpsOnly(only) }
    }

    fun setFreshnessFilter(filter: FreshnessFilter) {
        viewModelScope.launch { container.preferencesRepository.setFreshnessFilter(filter) }
    }

    fun setMaxPrice(maxPrice: Double?) {
        viewModelScope.launch { container.preferencesRepository.setMaxPrice(maxPrice) }
    }

    fun setSortMode(mode: SortMode) {
        viewModelScope.launch { container.preferencesRepository.setSortMode(mode) }
    }

    fun resetFilters() {
        viewModelScope.launch { container.preferencesRepository.resetFilters() }
    }

    fun toggleFavorite(idImpianto: Long, currentlyFavorite: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            if (currentlyFavorite) {
                container.fuelDao.removeFavorite(idImpianto)
            } else {
                container.fuelDao.addFavorite(
                    FavoriteEntity(
                        idImpianto = idImpianto,
                        addedAtMillis = System.currentTimeMillis()
                    )
                )
            }
            val current = _uiState.value.selectedStationDetail
            if (current?.station?.idImpianto == idImpianto) {
                _uiState.update {
                    it.copy(selectedStationDetail = current.copy(isFavorite = !currentlyFavorite))
                }
            }
        }
    }

    // The text field reads plain Compose state: a flow answers one frame late and fast typing loses letters.
    var destinationQuery by mutableStateOf("")
        private set

    fun openStationDetail(idImpianto: Long) {
        viewModelScope.launch {
            val detail = withContext(Dispatchers.IO) {
                val station = container.fuelDao.getStationById(idImpianto)?.toDomain() ?: return@withContext null
                val prices = container.fuelDao.getPricesForStation(idImpianto).map { it.toDomain() }
                val favIds = container.fuelDao.getFavoriteIds()
                StationDetail(station, prices, idImpianto in favIds)
            }
            _uiState.update {
                it.copy(
                    selectedStationDetail = detail,
                    liveInfo = null,
                    liveError = null,
                    isLoadingLive = false
                )
            }
        }
    }

    fun dismissStationDetail() {
        _uiState.update {
            it.copy(
                selectedStationDetail = null,
                liveInfo = null,
                liveError = null,
                isLoadingLive = false
            )
        }
    }

    fun fetchLiveStation(idImpianto: Long) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingLive = true, liveError = null, liveInfo = null) }
            container.liveStationClient.fetchLiveStation(idImpianto)
                .onSuccess { info ->
                    _uiState.update { it.copy(isLoadingLive = false, liveInfo = info) }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isLoadingLive = false, liveError = err.toNetworkError()) }
                }
        }
    }

    // --- Search of a place ---

    val placeSearch = PlaceSearch(
        scope = viewModelScope,
        isNoticeAccepted = { _uiState.value.prefs.placeNoticeAccepted },
        suggestsWhileTyping = { _uiState.value.prefs.routeSuggestions },
        search = { container.photonGeocoder.searchPlace(it, currentLanguage()) }
    )

    fun acceptPlaceNotice() {
        viewModelScope.launch {
            container.preferencesRepository.acceptPlaceNotice()
            _uiState.update { it.copy(prefs = it.prefs.copy(placeNoticeAccepted = true)) }
        }
    }

    /** Looks at the prices around a searched place: no route, and an open one is closed. */
    fun showPlace(place: GeocodingResult) {
        // A position that arrives later must not take the map away from the place just chosen.
        locationJob?.cancel()
        placeSearch.close()
        clearActiveRoute()
        dismissLocationIssue()
        showOnMap(MapTarget.Place(MapCenter(place.lat, place.lon, POINT_ZOOM)))
        queryArea.value = SearchArea(place.lat, place.lon, label = place.displayName)
        if (!container.locationProvider.hasLocationPermission()) {
            val radiusKm = _uiState.value.prefs.radiusKm.toDouble()
            viewModelScope.launch {
                container.preferencesRepository.setLastArea(GeoMath.boundingBox(place.lat, place.lon, radiusKm))
            }
        }
    }

    // --- Route planner ---

    private fun updatePlanner(change: (RoutePlannerState) -> RoutePlannerState) {
        _uiState.update { it.copy(planner = change(it.planner)) }
    }

    fun openRoutePlanner() = updatePlanner { it.copy(isOpen = true) }

    fun closeRoutePlanner() {
        plannerSearchJob?.cancel()
        routeJob?.cancel()
        destinationQuery = ""
        updatePlanner { RoutePlannerState(corridorKm = it.corridorKm) }
    }

    fun onDestinationQueryChange(query: String) {
        destinationQuery = query
        plannerSearchJob?.cancel()
        val planner = _uiState.value.planner
        // While suggesting, old results stay until the next ones arrive, so the list does not flash.
        val suggesting = _uiState.value.prefs.routeSuggestions && query.trim().length >= planner.kind.minChars
        updatePlanner {
            it.copy(
                isSearching = false,
                hasSearched = false,
                searchError = null,
                routeError = null,
                originUnavailable = false,
                addresses = if (suggesting) it.addresses else emptyList(),
                stations = if (suggesting) it.stations else emptyList()
            )
        }
        if (suggesting) searchDestination(SUGGESTION_DELAY_MS)
    }

    fun setDestinationKind(kind: DestinationKind) {
        val planner = _uiState.value.planner
        if (planner.kind == kind) return
        plannerSearchJob?.cancel()
        updatePlanner {
            it.copy(
                kind = kind,
                isSearching = false,
                hasSearched = false,
                searchError = null,
                addresses = emptyList(),
                stations = emptyList()
            )
        }
        // The text was already searched: show the same search in the other kind.
        if (planner.hasSearched || _uiState.value.prefs.routeSuggestions) searchDestinationNow()
    }

    fun searchDestinationNow() = searchDestination(delayMs = 0L)

    private fun searchDestination(delayMs: Long) {
        // Nothing leaves the phone before the notice about the online services is accepted.
        if (!_uiState.value.prefs.routeNoticeAccepted) return
        val query = destinationQuery.trim()
        val kind = _uiState.value.planner.kind
        if (query.length < kind.minChars) return
        plannerSearchJob?.cancel()
        plannerSearchJob = viewModelScope.launch {
            delay(delayMs)
            updatePlanner { it.copy(isSearching = true, searchError = null) }
            when (kind) {
                DestinationKind.PLACES -> {
                    val result = container.photonGeocoder.searchAddress(query, currentLanguage())
                    updatePlanner {
                        it.copy(
                            isSearching = false,
                            hasSearched = result.isSuccess,
                            addresses = result.getOrDefault(emptyList()),
                            searchError = result.exceptionOrNull()?.toNetworkError()
                        )
                    }
                }
                DestinationKind.STATIONS -> {
                    val stations = withContext(Dispatchers.IO) {
                        container.fuelDao.searchStations(query).map { it.toDomain() }
                    }
                    updatePlanner { it.copy(isSearching = false, hasSearched = true, stations = stations) }
                }
            }
        }
    }

    /** Answer to the notice shown before the first route. */
    fun acceptRouteNotice() {
        viewModelScope.launch {
            container.preferencesRepository.acceptRouteNotice()
            _uiState.update { it.copy(prefs = it.prefs.copy(routeNoticeAccepted = true)) }
            if (_uiState.value.planner.destination != null) calculateRoute()
        }
    }

    fun setRouteCorridorKm(km: Double) {
        updatePlanner { it.copy(corridorKm = km) }
        activeRouteFlow.update { it?.copy(corridorKm = km) }
    }

    fun planRouteTo(destination: RouteDestination) {
        updatePlanner { it.copy(isOpen = true, destination = destination) }
        if (_uiState.value.prefs.routeNoticeAccepted) calculateRoute()
    }

    /** Starts from the GPS position. The map centre is used only when the user asks for it. */
    fun calculateRoute(fromMapCenter: Boolean = false) {
        val destination = _uiState.value.planner.destination ?: return
        startRoute(destination) {
            if (fromMapCenter) {
                mapCamera.viewport?.center?.let { RoutePoint(it.lat, it.lon) }
            } else {
                locateUser()
            }
        }
    }

    fun retryRoute() {
        val origin = lastRouteOrigin ?: return
        startRoute(lastRouteDestination ?: return) { origin }
    }

    private fun startRoute(destination: RouteDestination, findOrigin: suspend () -> RoutePoint?) {
        routeJob?.cancel()
        routeJob = viewModelScope.launch {
            updatePlanner { it.copy(isCalculating = true, routeError = null, originUnavailable = false) }
            val origin = findOrigin()
            if (origin == null) {
                updatePlanner { it.copy(isCalculating = false, originUnavailable = true) }
                return@launch
            }
            lastRouteOrigin = origin
            lastRouteDestination = destination

            val result = container.osrmRouteClient.fetchRoute(origin, destination.point)
            val failure = result.exceptionOrNull()?.toNetworkError()
            if (failure == NetworkError.NO_ROUTE) {
                updatePlanner { it.copy(isOpen = true, isCalculating = false, routeError = failure) }
                return@launch
            }

            val points = result.getOrNull()?.points
                ?: GeoMath.interpolateLine(origin, destination.point, steps = 24)
            val route = ActiveRoute(
                destinationLabel = destination.label,
                points = points,
                line = withContext(Dispatchers.Default) { GeoMath.routeLine(points) },
                corridorKm = _uiState.value.planner.corridorKm,
                routeDistanceKm = result.getOrNull()?.distanceKm
                    ?: GeoMath.haversineKm(origin.lat, origin.lon, destination.point.lat, destination.point.lon),
                fallbackReason = failure
            )
            // A searched place gives way to the route.
            queryArea.update { it?.copy(label = null) }
            activeRouteFlow.value = route
            destinationQuery = ""
            _uiState.update {
                it.copy(
                    activeRoute = route,
                    fitRouteBoundsToken = it.fitRouteBoundsToken + 1,
                    locationIssue = null,
                    planner = RoutePlannerState(corridorKm = route.corridorKm)
                )
            }
        }
    }

    fun clearActiveRoute() {
        routeJob?.cancel()
        activeRouteFlow.value = null
        _uiState.update { it.copy(activeRoute = null, planner = it.planner.copy(isCalculating = false)) }
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            ExploreViewModel(container) as T
    }

    private data class Quint<A, B, C, D, E>(val a: A, val b: B, val c: C, val d: D, val e: E)
}
