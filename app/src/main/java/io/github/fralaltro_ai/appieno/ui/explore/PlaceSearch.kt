package io.github.fralaltro_ai.appieno.ui.explore

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.github.fralaltro_ai.appieno.data.remote.toNetworkError
import io.github.fralaltro_ai.appieno.domain.model.GeocodingResult
import io.github.fralaltro_ai.appieno.domain.model.NetworkError
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

data class PlaceSearchState(
    val isOpen: Boolean = false,
    val results: List<GeocodingResult> = emptyList(),
    val isSearching: Boolean = false,
    /** True once the search has answered for the text as it is now. */
    val hasSearched: Boolean = false,
    val error: NetworkError? = null
)

/**
 * The search of a place to look at on the map. The text is kept only while the sheet is open.
 * [isNoticeAccepted] and [suggestsWhileTyping] are read at each call, so they follow the preferences.
 */
class PlaceSearch(
    private val scope: CoroutineScope,
    private val isNoticeAccepted: () -> Boolean,
    private val suggestsWhileTyping: () -> Boolean,
    private val search: suspend (query: String) -> Result<List<GeocodingResult>>
) {
    // Plain Compose state: a text field fed by a flow loses letters when typing fast.
    var query by mutableStateOf("")
        private set

    var state by mutableStateOf(PlaceSearchState())
        private set

    private var job: Job? = null

    fun open() {
        state = state.copy(isOpen = true)
    }

    fun close() {
        job?.cancel()
        query = ""
        state = PlaceSearchState()
    }

    fun onQueryChange(text: String) {
        query = text
        job?.cancel()
        // While suggesting, old results stay until the next ones arrive, so the list does not flash.
        val suggesting = suggestsWhileTyping() && text.trim().length >= MIN_CHARS
        state = state.copy(
            results = if (suggesting) state.results else emptyList(),
            isSearching = false,
            hasSearched = false,
            error = null
        )
        if (suggesting) searchAfter(SUGGESTION_DELAY_MS)
    }

    fun searchNow() = searchAfter(delayMs = 0L)

    private fun searchAfter(delayMs: Long) {
        // Nothing leaves the phone before the notice about the online service is accepted.
        if (!isNoticeAccepted()) return
        val text = query.trim()
        if (text.length < MIN_CHARS) return
        job?.cancel()
        job = scope.launch {
            delay(delayMs)
            state = state.copy(isSearching = true, error = null)
            val result = search(text)
            state = state.copy(
                results = result.getOrDefault(emptyList()),
                isSearching = false,
                hasSearched = result.isSuccess,
                error = result.exceptionOrNull()?.toNetworkError()
            )
        }
    }

    companion object {
        val MIN_CHARS = DestinationKind.PLACES.minChars
    }
}
