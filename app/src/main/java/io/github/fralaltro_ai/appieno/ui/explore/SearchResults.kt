package io.github.fralaltro_ai.appieno.ui.explore

import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.fralaltro_ai.appieno.R
import io.github.fralaltro_ai.appieno.domain.model.NetworkError
import io.github.fralaltro_ai.appieno.ui.components.displayName
import io.github.fralaltro_ai.appieno.ui.components.messageRes

/** Results of the main search: stations already on the phone, then addresses only on request. */
@Composable
fun SearchResults(state: ExploreUiState, viewModel: ExploreViewModel) {
    val context = LocalContext.current
    Surface(modifier = Modifier.fillMaxSize()) {
        LazyColumn(contentPadding = PaddingValues(vertical = 8.dp)) {
            if (state.localSearchResults.isNotEmpty()) {
                item { SectionTitle(stringResource(R.string.search_stations)) }
                items(state.localSearchResults, key = { it.idImpianto }) { station ->
                    PlaceRow(
                        title = station.displayName(context),
                        subtitle = station.fullAddress,
                        onClick = { viewModel.selectLocalStation(station) }
                    )
                }
            }

            item { SectionTitle(stringResource(R.string.search_addresses)) }
            items(state.photonResults) { result ->
                PlaceRow(
                    title = result.displayName,
                    subtitle = result.subtitle,
                    onClick = { viewModel.selectPhotonResult(result) }
                )
            }
            item {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                    SearchStatus(
                        isSearching = state.isPhotonSearching,
                        nothingFound = state.hasPhotonSearched && state.photonResults.isEmpty(),
                        error = state.photonError
                    )
                    if (!state.isPhotonSearching && !state.hasPhotonSearched) {
                        OutlinedButton(onClick = viewModel::searchPhotonOnDemand) {
                            Text(stringResource(R.string.search_address_online))
                        }
                        Text(
                            text = stringResource(R.string.search_address_note),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun SearchStatus(
    isSearching: Boolean,
    nothingFound: Boolean,
    error: NetworkError?,
    @StringRes nothingFoundText: Int = R.string.search_nothing_found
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
internal fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier
            .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 4.dp)
            .semantics { heading() }
    )
}

@Composable
internal fun PlaceRow(title: String, subtitle: String, onClick: () -> Unit, enabled: Boolean = true) {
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
