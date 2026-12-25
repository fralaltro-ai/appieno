package io.github.fralaltro_ai.appieno.ui.explore

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import io.github.fralaltro_ai.appieno.AppContainer
import io.github.fralaltro_ai.appieno.data.local.toDomain
import io.github.fralaltro_ai.appieno.data.location.LocationOutcome
import io.github.fralaltro_ai.appieno.data.remote.SyncOutcome
import io.github.fralaltro_ai.appieno.domain.model.ActiveRoute
import io.github.fralaltro_ai.appieno.domain.model.FilterResult
import io.github.fralaltro_ai.appieno.domain.model.FreshnessFilter
import io.github.fralaltro_ai.appieno.domain.model.FuelCategory
import io.github.fralaltro_ai.appieno.domain.model.GeocodingResult
import io.github.fralaltro_ai.appieno.domain.model.LiveStationInfo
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
import io.github.fralaltro_ai.appieno.domain.util.GeoMath
import io.github.fralaltro_ai.appieno.domain.util.NavigationUriBuilder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class MapCenter(
    val lat: Double,
    val lon: Double,
    val zoom: Double = 12.5
)

data class ExploreUiState(
    val prefs: UserPreferences = UserPreferences(),
    val mapCenter: MapCenter = MapCenter(41.9028, 12.4964, 6.0), // Italy fallback
    val moveCameraToken: Int = 0,
    val filterResult: FilterResult = FilterResult(
        items = emptyList(),
        stats = ZoneStats(0, null, null, null, null, null),
        gplSelfFallbackActive = false,
        availableBrands = emptyList()
    ),
    val syncInfo: SyncInfo? = null,
    val isSyncing: Boolean = false,
    val isLoadingList: Boolean = false,
    val syncError: String? = null,
    val gpsDenied: Boolean = false,
    val gpsUnavailable: Boolean = false,
    val hasUserLocation: Boolean = false,
    val searchQuery: String = "",
    val localSearchResults: List<Station> = emptyList(),
    val photonResults: List<GeocodingResult> = emptyList(),
    val isPhotonSearching: Boolean = false,
    val photonError: String? = null,
    val selectedStationDetail: StationDetail? = null,
    val liveInfo: LiveStationInfo? = null,
    val isLoadingLive: Boolean = false,
    val liveError: String? = null,
    val activeRoute: ActiveRoute? = null,
    val fitRouteBoundsToken: Int = 0,
    val isCalculatingRoute: Boolean = false,
    val routeError: String? = null,
    val routeDestQuery: String = "",
    val routeDestLocalResults: List<Station> = emptyList(),
    val routeDestPhotonResults: List<GeocodingResult> = emptyList(),
    val isRoutePhotonSearching: Boolean = false,
    val routePhotonError: String? = null,
    val routeCorridorKm: Double = 2.0
)

class ExploreViewModel(
    private val container: AppContainer
) : ViewModel() {

    private val _uiState = MutableStateFlow(ExploreUiState())
    val uiState: StateFlow<ExploreUiState> = _uiState.asStateFlow()

    private val queryCenter = MutableStateFlow(MapCenter(41.9028, 12.4964, 6.0))
    private val activeRouteFlow = MutableStateFlow<ActiveRoute?>(null)
    private var searchJob: Job? = null
    private var routeSearchJob: Job? = null
    private var initialSyncAttempted = false

    init {
        observeState()
    }

    private fun observeState() {
        viewModelScope.launch {
            combine(
                container.preferencesRepository.preferences,
                container.fuelDao.observeFavoriteIds(),
                container.syncRepository.observeSyncInfo(),
                queryCenter,
                activeRouteFlow
            ) { prefs, favIds, syncInfo, center, route ->
                Quint(prefs, favIds.toSet(), syncInfo, center, route)
            }.collectLatest { (prefs, favIds, syncInfo, center, route) ->
                _uiState.update {
                    it.copy(
                        prefs = prefs,
                        syncInfo = syncInfo,
                        activeRoute = route
                    )
                }

                if (!initialSyncAttempted && (syncInfo == null || syncInfo.stationCount == 0)) {
                    initialSyncAttempted = true
                    triggerSync(force = false)
                }

                refreshStations(prefs, favIds, center, route)
            }
        }
    }

    private suspend fun refreshStations(
        prefs: UserPreferences,
        favoriteIds: Set<Long>,
        center: MapCenter,
        activeRoute: ActiveRoute?
    ) {
        _uiState.update { it.copy(isLoadingList = true) }
        val result = withContext(Dispatchers.IO) {
            val box = if (activeRoute != null && activeRoute.points.size >= 2) {
                GeoMath.polylineBoundingBox(activeRoute.points, activeRoute.corridorKm)
            } else {
                GeoMath.boundingBox(center.lat, center.lon, prefs.radiusKm.toDouble())
            }
            val rows = container.fuelDao.getStationsWithPricesInBounds(
                minLat = box.minLat,
                maxLat = box.maxLat,
                minLon = box.minLon,
                maxLon = box.maxLon,
                fuelCategory = prefs.activeFuel.name
            )
            val candidates = rows.map { row ->
                StationPriceCandidate(
                    station = io.github.fralaltro_ai.appieno.domain.model.Station(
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
                    price = io.github.fralaltro_ai.appieno.domain.model.FuelPrice(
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
                centerLat = center.lat,
                centerLon = center.lon,
                favoriteIds = favoriteIds,
                routePolyline = activeRoute?.points,
                routeCorridorKm = activeRoute?.corridorKm
            )
        }
        _uiState.update {
            it.copy(
                filterResult = result,
                isLoadingList = false
            )
        }
    }

    fun triggerSync(force: Boolean = true) {
        if (_uiState.value.isSyncing) return
        viewModelScope.launch {
            _uiState.update { it.copy(isSyncing = true, syncError = null) }
            when (val outcome = container.syncRepository.sync(force = force)) {
                is SyncOutcome.Updated -> {
                    _uiState.update { it.copy(isSyncing = false, syncError = null, syncInfo = outcome.info) }
                }
                is SyncOutcome.NotModified -> {
                    _uiState.update { it.copy(isSyncing = false, syncError = null) }
                }
                is SyncOutcome.Error -> {
                    _uiState.update {
                        it.copy(
                            isSyncing = false,
                            syncError = if (outcome.hasCachedData) {
                                "Offline: dati in cache utilizzati (${outcome.message})"
                            } else {
                                outcome.message
                            }
                        )
                    }
                }
            }
        }
    }

    fun requestCurrentLocation() {
        viewModelScope.launch {
            when (val outcome = container.locationProvider.getCurrentLocation()) {
                is LocationOutcome.Success -> {
                    val center = MapCenter(outcome.location.lat, outcome.location.lon, 13.0)
                    _uiState.update {
                        it.copy(
                            mapCenter = center,
                            moveCameraToken = it.moveCameraToken + 1,
                            hasUserLocation = true,
                            gpsDenied = false,
                            gpsUnavailable = false
                        )
                    }
                    queryCenter.value = center
                }
                LocationOutcome.PermissionDenied -> {
                    _uiState.update { it.copy(gpsDenied = true, gpsUnavailable = false) }
                }
                LocationOutcome.ProviderDisabled, LocationOutcome.Unavailable -> {
                    _uiState.update { it.copy(gpsUnavailable = true) }
                }
            }
        }
    }

    fun onPermissionDenied() {
        _uiState.update { it.copy(gpsDenied = true) }
    }

    fun searchInArea(lat: Double, lon: Double, zoom: Double) {
        val center = MapCenter(lat, lon, zoom)
        _uiState.update { it.copy(mapCenter = center) }
        queryCenter.value = center
    }

    fun setActiveFuel(fuel: FuelCategory) {
        viewModelScope.launch { container.preferencesRepository.setActiveFuel(fuel) }
    }

    fun setIncludeSpecialFuels(include: Boolean) {
        viewModelScope.launch { container.preferencesRepository.setIncludeSpecialFuels(include) }
    }

    fun setServiceFilter(filter: ServiceFilter) {
        viewModelScope.launch { container.preferencesRepository.setServiceFilter(filter) }
    }

    fun setRadiusKm(radius: Int) {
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
                    io.github.fralaltro_ai.appieno.data.local.FavoriteEntity(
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

    fun onSearchQueryChange(query: String) {
        _uiState.update {
            it.copy(
                searchQuery = query,
                photonResults = emptyList(),
                photonError = null
            )
        }
        searchJob?.cancel()
        if (query.trim().length < 2) {
            _uiState.update { it.copy(localSearchResults = emptyList()) }
            return
        }
        searchJob = viewModelScope.launch {
            val results = withContext(Dispatchers.IO) {
                container.fuelDao.searchStations(query.trim()).map { it.toDomain() }
            }
            _uiState.update { it.copy(localSearchResults = results) }
        }
    }

    fun clearSearch() {
        searchJob?.cancel()
        _uiState.update {
            it.copy(
                searchQuery = "",
                localSearchResults = emptyList(),
                photonResults = emptyList(),
                photonError = null
            )
        }
    }

    fun selectLocalStation(station: Station) {
        val center = MapCenter(station.lat, station.lon, 14.0)
        _uiState.update {
            it.copy(
                mapCenter = center,
                moveCameraToken = it.moveCameraToken + 1,
                searchQuery = "",
                localSearchResults = emptyList(),
                photonResults = emptyList()
            )
        }
        queryCenter.value = center
        openStationDetail(station.idImpianto)
    }

    fun searchPhotonOnDemand() {
        val q = _uiState.value.searchQuery.trim()
        if (q.length < 2) return
        viewModelScope.launch {
            _uiState.update { it.copy(isPhotonSearching = true, photonError = null) }
            container.photonGeocoder.searchAddress(q)
                .onSuccess { list ->
                    _uiState.update {
                        it.copy(
                            isPhotonSearching = false,
                            photonResults = list,
                            photonError = if (list.isEmpty()) "Nessun indirizzo trovato su OpenStreetMap." else null
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isPhotonSearching = false,
                            photonError = err.message ?: "Errore ricerca Photon"
                        )
                    }
                }
        }
    }

    fun selectPhotonResult(result: GeocodingResult) {
        val center = MapCenter(result.lat, result.lon, 13.5)
        _uiState.update {
            it.copy(
                mapCenter = center,
                moveCameraToken = it.moveCameraToken + 1,
                searchQuery = "",
                localSearchResults = emptyList(),
                photonResults = emptyList(),
                photonError = null
            )
        }
        queryCenter.value = center
    }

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
                    _uiState.update {
                        it.copy(
                            isLoadingLive = false,
                            liveError = err.message ?: "Impossibile verificare la scheda live"
                        )
                    }
                }
        }
    }

    fun onRouteDestQueryChange(query: String) {
        _uiState.update {
            it.copy(
                routeDestQuery = query,
                routeDestPhotonResults = emptyList(),
                routePhotonError = null,
                routeError = null
            )
        }
        routeSearchJob?.cancel()
        if (query.trim().length < 2) {
            _uiState.update { it.copy(routeDestLocalResults = emptyList()) }
            return
        }
        routeSearchJob = viewModelScope.launch {
            val results = withContext(Dispatchers.IO) {
                container.fuelDao.searchStations(query.trim(), limit = 15).map { it.toDomain() }
            }
            _uiState.update { it.copy(routeDestLocalResults = results) }
        }
    }

    fun searchRouteDestPhoton() {
        val q = _uiState.value.routeDestQuery.trim()
        if (q.length < 2) return
        viewModelScope.launch {
            _uiState.update { it.copy(isRoutePhotonSearching = true, routePhotonError = null) }
            container.photonGeocoder.searchAddress(q)
                .onSuccess { list ->
                    _uiState.update {
                        it.copy(
                            isRoutePhotonSearching = false,
                            routeDestPhotonResults = list,
                            routePhotonError = if (list.isEmpty()) "Nessuna destinazione trovata su OpenStreetMap." else null
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isRoutePhotonSearching = false,
                            routePhotonError = err.message ?: "Errore ricerca Photon"
                        )
                    }
                }
        }
    }

    fun setRouteCorridorKm(km: Double) {
        _uiState.update { it.copy(routeCorridorKm = km) }
        val current = activeRouteFlow.value
        if (current != null && current.corridorKm != km) {
            activeRouteFlow.value = current.copy(corridorKm = km)
        }
    }

    fun calculateRouteTo(destLat: Double, destLon: Double, destLabel: String, onComplete: () -> Unit = {}) {
        val originCenter = queryCenter.value
        val originLabel = if (_uiState.value.hasUserLocation) "Posizione attuale" else "Centro mappa"
        val corridorKm = _uiState.value.routeCorridorKm
        viewModelScope.launch {
            _uiState.update { it.copy(isCalculatingRoute = true, routeError = null) }
            val result = container.osrmRouteClient.fetchRoute(
                originLat = originCenter.lat,
                originLon = originCenter.lon,
                destLat = destLat,
                destLon = destLon
            )
            val route = result.fold(
                onSuccess = { osrm ->
                    ActiveRoute(
                        originLabel = originLabel,
                        destinationLabel = destLabel,
                        points = osrm.points,
                        corridorKm = corridorKm,
                        routeDistanceKm = osrm.distanceKm,
                        isOfflineFallback = false
                    )
                },
                onFailure = {
                    val start = RoutePoint(originCenter.lat, originCenter.lon)
                    val end = RoutePoint(destLat, destLon)
                    val line = GeoMath.interpolateLine(start, end, steps = 24)
                    val approxKm = GeoMath.haversineKm(originCenter.lat, originCenter.lon, destLat, destLon)
                    ActiveRoute(
                        originLabel = originLabel,
                        destinationLabel = destLabel,
                        points = line,
                        corridorKm = corridorKm,
                        routeDistanceKm = approxKm,
                        isOfflineFallback = true
                    )
                }
            )
            activeRouteFlow.value = route
            _uiState.update {
                it.copy(
                    activeRoute = route,
                    fitRouteBoundsToken = it.fitRouteBoundsToken + 1,
                    isCalculatingRoute = false,
                    routeError = null,
                    routeDestQuery = "",
                    routeDestLocalResults = emptyList(),
                    routeDestPhotonResults = emptyList(),
                    routePhotonError = null
                )
            }
            onComplete()
        }
    }

    fun clearActiveRoute() {
        activeRouteFlow.value = null
        _uiState.update {
            it.copy(
                activeRoute = null,
                routeError = null
            )
        }
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            ExploreViewModel(container) as T
    }

    private data class Quint<A, B, C, D, E>(val a: A, val b: B, val c: C, val d: D, val e: E)
}

fun Context.openNavigation(lat: Double, lon: Double, label: String, preferredPackage: String?) {
    if (preferredPackage == "com.google.android.apps.maps") {
        val navUri = android.net.Uri.parse(NavigationUriBuilder.buildGoogleNavigationUriString(lat, lon))
        val navIntent = android.content.Intent(android.content.Intent.ACTION_VIEW, navUri).apply {
            setPackage(preferredPackage)
            addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (navIntent.resolveActivity(packageManager) != null) {
            startActivity(navIntent)
            return
        }
    }
    val geoUri = android.net.Uri.parse(NavigationUriBuilder.buildGeoUriString(lat, lon, label))
    if (!preferredPackage.isNullOrBlank()) {
        val targeted = android.content.Intent(android.content.Intent.ACTION_VIEW, geoUri).apply {
            setPackage(preferredPackage)
            addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (targeted.resolveActivity(packageManager) != null) {
            startActivity(targeted)
            return
        }
    }
    val fallback = android.content.Intent(android.content.Intent.ACTION_VIEW, geoUri).apply {
        addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { startActivity(fallback) }
}
