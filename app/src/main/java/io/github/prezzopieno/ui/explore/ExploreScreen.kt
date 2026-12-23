package io.github.prezzopieno.ui.explore

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.List
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.prezzopieno.domain.model.FuelCategory
import io.github.prezzopieno.domain.model.RoadTypeFilter
import io.github.prezzopieno.domain.model.ServiceFilter
import io.github.prezzopieno.domain.model.UserPreferences
import io.github.prezzopieno.ui.components.Formatters
import io.github.prezzopieno.ui.components.PriceText
import io.github.prezzopieno.ui.components.SmallBadge
import io.github.prezzopieno.ui.components.StationCard
import io.github.prezzopieno.ui.detail.StationDetailSheet
import io.github.prezzopieno.ui.theme.PriceCheap
import io.github.prezzopieno.ui.theme.PriceExpensive
import io.github.prezzopieno.ui.theme.PriceMedium

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExploreScreen(
    state: ExploreUiState,
    viewModel: ExploreViewModel,
    hasLocationPermission: () -> Boolean,
    modifier: Modifier = Modifier
) {
    var showList by remember { mutableStateOf(false) }
    var showFilters by remember { mutableStateOf(false) }
    var lastCameraCenter by remember { mutableStateOf(state.mapCenter) }
    var showSearchAreaButton by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val granted = result[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            result[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            viewModel.requestCurrentLocation()
        } else {
            viewModel.onPermissionDenied()
        }
    }

    LaunchedEffect(Unit) {
        if (hasLocationPermission() && !state.hasUserLocation) {
            viewModel.requestCurrentLocation()
        }
    }

    val activeFilterCount = remember(state.prefs) { countActiveFilters(state.prefs) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // --- Top Control Bar: Search + Fuel Switch + Filters ---
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 1.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = state.searchQuery,
                        onValueChange = viewModel::onSearchQueryChange,
                        placeholder = { Text("Comune, via, impianto o bandiera", maxLines = 1) },
                        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                        trailingIcon = {
                            if (state.searchQuery.isNotEmpty()) {
                                IconButton(onClick = viewModel::clearSearch) {
                                    Icon(Icons.Outlined.Close, contentDescription = "Pulisci ricerca")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    )

                    OutlinedButton(
                        onClick = { showFilters = true },
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp)
                    ) {
                        Icon(Icons.Outlined.Settings, contentDescription = "Filtri", modifier = Modifier.size(18.dp))
                        if (activeFilterCount > 0) {
                            Spacer(Modifier.width(4.dp))
                            Text("$activeFilterCount", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // Quick fuel switcher (primary + optional bi-fuel secondary) + Specials toggle
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(top = 8.dp)
                ) {
                    val fuelChoices = buildList {
                        add(state.prefs.primaryFuel)
                        state.prefs.secondaryFuel?.let { if (it != state.prefs.primaryFuel) add(it) }
                        if (state.prefs.activeFuel !in this) add(state.prefs.activeFuel)
                    }
                    fuelChoices.forEach { fuel ->
                        FilterChip(
                            selected = state.prefs.activeFuel == fuel,
                            onClick = { viewModel.setActiveFuel(fuel) },
                            label = { Text(fuel.label) }
                        )
                    }
                    FilterChip(
                        selected = state.prefs.includeSpecialFuels,
                        onClick = { viewModel.setIncludeSpecialFuels(!state.prefs.includeSpecialFuels) },
                        label = { Text(if (state.prefs.includeSpecialFuels) "Con Speciali" else "Solo Standard") }
                    )
                    FilterChip(
                        selected = showList,
                        onClick = { showList = !showList },
                        leadingIcon = {
                            Icon(
                                imageVector = if (showList) Icons.Outlined.Place else Icons.Outlined.List,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = { Text(if (showList) "Mappa" else "Lista (${state.filterResult.items.size})") }
                    )
                }
            }
        }

        if (state.isSyncing) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }

        // --- Offline / Error / GPS banners ---
        if (state.syncError != null) {
            BannerBar(
                text = state.syncError,
                color = PriceMedium,
                actionLabel = "Riprova",
                onAction = { viewModel.triggerSync(force = true) }
            )
        }

        if (state.gpsDenied && !state.hasUserLocation) {
            BannerBar(
                text = "Permesso GPS negato: usa ricerca Comune/via o esplora la mappa.",
                color = MaterialTheme.colorScheme.primary,
                actionLabel = "Consenti",
                onAction = {
                    permissionLauncher.launch(
                        arrayOf(
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_COARSE_LOCATION
                        )
                    )
                }
            )
        }

        // --- Compact Stats & GPL Rule Chip ---
        val stats = state.filterResult.stats
        if (stats.count > 0 || state.filterResult.gplSelfFallbackActive || state.syncInfo != null) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (stats.averagePrice != null) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("Media: ", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                PriceText(price = stats.averagePrice, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                        if (stats.minPrice != null) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("Min: ", style = MaterialTheme.typography.labelSmall, color = PriceCheap)
                                PriceText(price = stats.minPrice, color = PriceCheap, fontSize = 13.sp)
                            }
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (state.filterResult.gplSelfFallbackActive) {
                            SmallBadge(
                                text = "GPL: solo servito",
                                containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                                contentColor = MaterialTheme.colorScheme.primary
                            )
                        } else if (state.syncInfo?.extractionDate != null) {
                            Text(
                                text = "Dati ${state.syncInfo.extractionDate}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // --- Search Results Overlay (Offline-First + On-Demand Photon) ---
        if (state.searchQuery.trim().length >= 2) {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 320.dp)
            ) {
                LazyColumn(contentPadding = PaddingValues(12.dp)) {
                    if (state.localSearchResults.isNotEmpty()) {
                        item {
                            Text(
                                text = "Risultati locali (${state.localSearchResults.size})",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(bottom = 6.dp)
                            )
                        }
                        items(state.localSearchResults, key = { it.idImpianto }) { station ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { viewModel.selectLocalStation(station) }
                                    .padding(vertical = 8.dp)
                            ) {
                                Text(station.displayName, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "${station.bandiera} · ${station.fullAddress}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            HorizontalDivider()
                        }
                    } else {
                        item {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = "Nessun impianto trovato in locale per \"${state.searchQuery.trim()}\".",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.height(8.dp))
                                OutlinedButton(
                                    onClick = viewModel::searchPhotonOnDemand,
                                    enabled = !state.isPhotonSearching,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    if (state.isPhotonSearching) {
                                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                        Spacer(Modifier.width(8.dp))
                                        Text("Ricerca su OpenStreetMap...")
                                    } else {
                                        Text("Cerca indirizzo su OpenStreetMap (Photon)")
                                    }
                                }
                                if (state.photonError != null) {
                                    Text(
                                        text = state.photonError,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = PriceExpensive,
                                        modifier = Modifier.padding(top = 6.dp)
                                    )
                                }
                            }
                        }

                        if (state.photonResults.isNotEmpty()) {
                            item {
                                Text(
                                    text = "Risultati OpenStreetMap (Photon)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(top = 10.dp, bottom = 4.dp)
                                )
                            }
                            items(state.photonResults) { res ->
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { viewModel.selectPhotonResult(res) }
                                        .padding(vertical = 8.dp)
                                ) {
                                    Text(res.displayName, style = MaterialTheme.typography.titleSmall)
                                    if (res.subtitle.isNotBlank()) {
                                        Text(
                                            res.subtitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                HorizontalDivider()
                            }
                        }
                    }
                }
            }
        }

        // --- Main Content: Map or List ---
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            if (showList) {
                when {
                    state.isSyncing && state.filterResult.items.isEmpty() -> {
                        CenteredMessage("Download prezzi ufficiali MIMIT in corso...", showSpinner = true)
                    }
                    state.syncInfo == null && state.filterResult.items.isEmpty() -> {
                        CenteredMessage(
                            text = "Nessun dataset locale disponibile.",
                            actionLabel = "Scarica prezzi MIMIT",
                            onAction = { viewModel.triggerSync(force = true) }
                        )
                    }
                    state.filterResult.items.isEmpty() -> {
                        CenteredMessage(
                            text = "Nessun distributore trovato con i filtri attivi in questa zona.",
                            actionLabel = "Azzera filtri",
                            onAction = viewModel::resetFilters
                        )
                    }
                    else -> {
                        LazyColumn(
                            contentPadding = PaddingValues(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(
                                items = state.filterResult.items,
                                key = { it.station.idImpianto }
                            ) { item ->
                                StationCard(
                                    item = item,
                                    onClick = { viewModel.openStationDetail(item.station.idImpianto) },
                                    onToggleFavorite = {
                                        viewModel.toggleFavorite(item.station.idImpianto, item.isFavorite)
                                    }
                                )
                            }
                        }
                    }
                }
            } else {
                PrezzoPienoMap(
                    stations = state.filterResult.items,
                    targetCenter = state.mapCenter,
                    moveCameraToken = state.moveCameraToken,
                    onStationClick = viewModel::openStationDetail,
                    onCameraIdle = { lat, lon, zoom ->
                        lastCameraCenter = MapCenter(lat, lon, zoom)
                        showSearchAreaButton = true
                    },
                    modifier = Modifier.fillMaxSize()
                )

                if (showSearchAreaButton) {
                    Button(
                        onClick = {
                            showSearchAreaButton = false
                            viewModel.searchInArea(
                                lastCameraCenter.lat,
                                lastCameraCenter.lon,
                                lastCameraCenter.zoom
                            )
                        },
                        shape = RoundedCornerShape(20.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 12.dp)
                    ) {
                        Text("Cerca in questa zona")
                    }
                }

                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 12.dp, bottom = 36.dp)
                ) {
                    SmallFloatingActionButton(
                        onClick = { viewModel.triggerSync(force = true) },
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        Icon(Icons.Outlined.Refresh, contentDescription = "Aggiorna prezzi")
                    }
                    SmallFloatingActionButton(
                        onClick = {
                            if (hasLocationPermission()) {
                                viewModel.requestCurrentLocation()
                            } else {
                                permissionLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                        Manifest.permission.ACCESS_COARSE_LOCATION
                                    )
                                )
                            }
                        },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ) {
                        Icon(Icons.Outlined.LocationOn, contentDescription = "Centra su di me")
                    }
                }

                // First-time empty dataset prompt over map
                if (state.syncInfo == null && !state.isSyncing) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(12.dp)
                            .fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Dataset MIMIT non ancora scaricato.",
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.weight(1f)
                            )
                            Button(onClick = { viewModel.triggerSync(force = true) }) {
                                Text("Scarica")
                            }
                        }
                    }
                }
            }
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

    val detail = state.selectedStationDetail
    if (detail != null) {
        StationDetailSheet(
            detail = detail,
            preferredNavPackage = state.prefs.preferredNavPackage,
            liveInfo = state.liveInfo,
            isLoadingLive = state.isLoadingLive,
            liveError = state.liveError,
            onToggleFavorite = {
                viewModel.toggleFavorite(detail.station.idImpianto, detail.isFavorite)
            },
            onCheckLive = { viewModel.fetchLiveStation(detail.station.idImpianto) },
            onDismiss = viewModel::dismissStationDetail
        )
    }
}

@Composable
private fun BannerBar(
    text: String,
    color: androidx.compose.ui.graphics.Color,
    actionLabel: String,
    onAction: () -> Unit
) {
    Surface(
        color = color.copy(alpha = 0.12f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = onAction) {
                Text(actionLabel, color = color, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun CenteredMessage(
    text: String,
    showSpinner: Boolean = false,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            if (showSpinner) {
                CircularProgressIndicator()
                Spacer(Modifier.height(12.dp))
            }
            Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (actionLabel != null && onAction != null) {
                Spacer(Modifier.height(12.dp))
                Button(onClick = onAction) {
                    Text(actionLabel)
                }
            }
        }
    }
}

private fun countActiveFilters(prefs: UserPreferences): Int {
    var count = 0
    if (prefs.serviceFilter != ServiceFilter.ALL) count++
    if (prefs.roadTypeFilter != RoadTypeFilter.ALL) count++
    if (prefs.radiusKm != 10) count++
    if (prefs.whitePumpsOnly) count++
    if (prefs.selectedBrands.isNotEmpty()) count++
    if (prefs.freshnessFilter.maxAgeDays != null) count++
    if (prefs.maxPrice != null) count++
    return count
}
