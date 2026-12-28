package io.github.fralaltro_ai.appieno.ui.explore

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.fralaltro_ai.appieno.R
import io.github.fralaltro_ai.appieno.domain.model.GeocodingResult
import io.github.fralaltro_ai.appieno.ui.components.SheetHeader

/** Looks for a town or a street, to see the prices around it. No route is involved. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlaceSearchSheet(
    state: PlaceSearchState,
    query: String,
    noticeAccepted: Boolean,
    onAcceptNotice: () -> Unit,
    onQueryChange: (String) -> Unit,
    onSearch: () -> Unit,
    onSelect: (GeocodingResult) -> Unit,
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
            val header = @Composable { SheetHeader(stringResource(R.string.place_search), onClose = onDismiss) }
            if (!noticeAccepted) {
                header()
                ServicesNotice(
                    paragraphs = listOf(R.string.place_notice_intro, R.string.place_notice_photon),
                    footnote = R.string.place_notice_change,
                    onAccept = onAcceptNotice
                )
            } else {
                Search(header, state, query, onQueryChange, onSearch, onSelect)
            }
        }
    }
}

@Composable
private fun Search(
    header: @Composable () -> Unit,
    state: PlaceSearchState,
    query: String,
    onQueryChange: (String) -> Unit,
    onSearch: () -> Unit,
    onSelect: (GeocodingResult) -> Unit
) {
    val focusManager = LocalFocusManager.current
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { focusRequester.requestFocus() }

    // The header scrolls too: with the phone on its side the keyboard leaves room for the field only.
    Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
        header()
        SearchField(
            query = query,
            hint = R.string.place_hint,
            minChars = PlaceSearch.MIN_CHARS,
            onQueryChange = onQueryChange,
            onSearch = {
                focusManager.clearFocus()
                onSearch()
            },
            modifier = Modifier.padding(horizontal = 16.dp),
            fieldModifier = Modifier.focusRequester(focusRequester)
        )
        state.results.forEach { place ->
            PlaceRow(
                title = place.displayName,
                subtitle = place.subtitle,
                enabled = true,
                onClick = {
                    focusManager.clearFocus()
                    onSelect(place)
                }
            )
        }
        val nothingFound = state.hasSearched && state.results.isEmpty()
        if (state.isSearching || nothingFound || state.error != null) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                SearchStatus(
                    isSearching = state.isSearching,
                    nothingFound = nothingFound,
                    error = state.error,
                    nothingFoundText = R.string.place_nothing_found
                )
            }
        }

        val uriHandler = LocalUriHandler.current
        Text(
            text = stringResource(R.string.place_attribution),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .clickable { runCatching { uriHandler.openUri("https://www.openstreetmap.org/copyright") } }
                .padding(16.dp)
        )
    }
}
