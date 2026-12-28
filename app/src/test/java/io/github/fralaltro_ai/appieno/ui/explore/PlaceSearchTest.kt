package io.github.fralaltro_ai.appieno.ui.explore

import io.github.fralaltro_ai.appieno.domain.model.GeocodingResult
import io.github.fralaltro_ai.appieno.domain.model.NetworkError
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class PlaceSearchTest {
    private val sent = mutableListOf<String>()
    private var accepted = true
    private var suggests = false
    private var answer = Result.success(listOf(GeocodingResult("Vigevano", "Lombardia", 45.31, 8.85)))

    private fun TestScope.search() = PlaceSearch(this, { accepted }, { suggests }) {
        sent += it
        answer
    }

    @Test
    fun `nothing is sent before the notice is accepted`() = runTest {
        accepted = false
        suggests = true
        val search = search()
        search.onQueryChange("Vigevano")
        search.searchNow()
        advanceUntilIdle()
        assertTrue(sent.isEmpty())
    }

    @Test
    fun `without suggestions the text leaves only with Search`() = runTest {
        val search = search()
        search.onQueryChange("Vigevano")
        advanceUntilIdle()
        assertTrue(sent.isEmpty())

        search.searchNow()
        advanceUntilIdle()
        assertEquals(listOf("Vigevano"), sent)
        assertEquals("Vigevano", search.state.results.single().displayName)
        assertTrue(search.state.hasSearched)
    }

    @Test
    fun `suggestions wait for a pause and for three letters`() = runTest {
        suggests = true
        val search = search()
        search.onQueryChange("Vi")
        advanceUntilIdle()
        search.onQueryChange("Vig")
        advanceTimeBy(SUGGESTION_DELAY_MS - 1)
        search.onQueryChange("Vige")
        advanceUntilIdle()
        assertEquals(listOf("Vige"), sent)
    }

    @Test
    fun `closing cancels the search and forgets the text`() = runTest {
        suggests = true
        val search = search()
        search.open()
        search.onQueryChange("Vigevano")
        search.close()
        advanceUntilIdle()
        assertTrue(sent.isEmpty())
        assertEquals("", search.query)
        assertEquals(PlaceSearchState(), search.state)
    }

    @Test
    fun `a failure is reported`() = runTest {
        answer = Result.failure(IOException())
        val search = search()
        search.onQueryChange("Vigevano")
        search.searchNow()
        advanceUntilIdle()
        assertEquals(NetworkError.OFFLINE, search.state.error)
    }
}
