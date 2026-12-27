package io.github.fralaltro_ai.appieno.ui.favorites

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.fralaltro_ai.appieno.AppContainer
import io.github.fralaltro_ai.appieno.R
import io.github.fralaltro_ai.appieno.data.local.toDomain
import io.github.fralaltro_ai.appieno.data.remote.toNetworkError
import io.github.fralaltro_ai.appieno.domain.model.LiveStationInfo
import io.github.fralaltro_ai.appieno.domain.model.NetworkError
import io.github.fralaltro_ai.appieno.domain.model.PriceTier
import io.github.fralaltro_ai.appieno.domain.model.StationDetail
import io.github.fralaltro_ai.appieno.domain.model.StationWithPrice
import io.github.fralaltro_ai.appieno.domain.model.UserPreferences
import io.github.fralaltro_ai.appieno.ui.components.EmptyState
import io.github.fralaltro_ai.appieno.ui.components.PrimaryActionButton
import io.github.fralaltro_ai.appieno.ui.components.ScrollToTopOnChange
import io.github.fralaltro_ai.appieno.ui.components.StationRow
import io.github.fralaltro_ai.appieno.ui.components.dataNotice
import io.github.fralaltro_ai.appieno.ui.detail.StationDetailSheet
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun FavoritesScreen(
    container: AppContainer,
    onExplore: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val prefs by container.preferencesRepository.preferences.collectAsState(initial = UserPreferences())

    val favoritesFlow = remember {
        combine(
            container.fuelDao.observeFavoriteStations(),
            container.fuelDao.observeFavoritePrices(),
            container.preferencesRepository.preferences
        ) { stations, prices, userPrefs ->
            val pricesByStation = prices.groupBy { it.idImpianto }
            val fuelKey = "${userPrefs.activeFuel}|${userPrefs.includeSpecialFuels}"
            fuelKey to stations.mapNotNull { entity ->
                val station = entity.toDomain()
                val stationPrices = pricesByStation[station.idImpianto].orEmpty().map { it.toDomain() }
                val matching = stationPrices
                    .filter { it.fuelCategory == userPrefs.activeFuel }
                    .filter { userPrefs.includeSpecialFuels || !it.isSpecial }
                    .minByOrNull { it.price }
                    ?: stationPrices.minByOrNull { it.price }
                    ?: return@mapNotNull null

                StationWithPrice(
                    station = station,
                    selectedPrice = matching,
                    distanceKm = null,
                    deltaFromAverage = null,
                    priceTier = PriceTier.MEDIUM,
                    estimatedTotalCost = null,
                    isFavorite = true
                )
            }
        }
    }

    val loaded by favoritesFlow.collectAsState(initial = null)
    val favorites = loaded?.second.orEmpty()
    val syncInfo by container.syncRepository.observeSyncInfo().collectAsState(initial = null)
    val listState = rememberLazyListState()
    loaded?.let { (fuelKey, _) -> ScrollToTopOnChange(fuelKey, listState) }

    var detail by remember { mutableStateOf<StationDetail?>(null) }
    var liveInfo by remember { mutableStateOf<LiveStationInfo?>(null) }
    var isLoadingLive by remember { mutableStateOf(false) }
    var liveError by remember { mutableStateOf<NetworkError?>(null) }

    Column(modifier = modifier.fillMaxSize()) {
        Text(
            text = stringResource(R.string.favorites_title),
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier
                .padding(16.dp)
                .semantics { heading() }
        )
        if (favorites.isNotEmpty()) {
            Text(
                text = dataNotice(syncInfo?.extractionDate),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp)
            )
        }

        if (loaded != null && favorites.isEmpty()) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
            ) {
                EmptyState(
                    icon = rememberVectorPainter(Icons.Outlined.FavoriteBorder),
                    text = stringResource(R.string.favorites_empty)
                ) {
                    PrimaryActionButton(text = stringResource(R.string.favorites_explore), onClick = onExplore)
                }
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier.background(MaterialTheme.colorScheme.surface)
            ) {
                items(favorites, key = { it.station.idImpianto }) { item ->
                    StationRow(
                        item = item,
                        compared = false,
                        onClick = {
                            scope.launch {
                                val refreshed = withContext(Dispatchers.IO) {
                                    val st = container.fuelDao.getStationById(item.station.idImpianto)?.toDomain()
                                        ?: return@withContext null
                                    val pr = container.fuelDao.getPricesForStation(item.station.idImpianto).map { it.toDomain() }
                                    StationDetail(st, pr, true)
                                }
                                detail = refreshed
                                liveInfo = null
                                liveError = null
                            }
                        },
                        onToggleFavorite = {
                            scope.launch(Dispatchers.IO) {
                                container.fuelDao.removeFavorite(item.station.idImpianto)
                            }
                        }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
            }
        }
    }

    val currentDetail = detail
    if (currentDetail != null) {
        StationDetailSheet(
            detail = currentDetail,
            activeFuel = prefs.activeFuel,
            preferredNavPackage = prefs.preferredNavPackage,
            liveInfo = liveInfo,
            isLoadingLive = isLoadingLive,
            liveError = liveError,
            onToggleFavorite = {
                scope.launch(Dispatchers.IO) {
                    container.fuelDao.removeFavorite(currentDetail.station.idImpianto)
                }
                detail = null
            },
            onCheckLive = {
                scope.launch {
                    isLoadingLive = true
                    liveError = null
                    container.liveStationClient.fetchLiveStation(currentDetail.station.idImpianto)
                        .onSuccess { liveInfo = it }
                        .onFailure { liveError = it.toNetworkError() }
                    isLoadingLive = false
                }
            },
            onDismiss = { detail = null }
        )
    }
}
