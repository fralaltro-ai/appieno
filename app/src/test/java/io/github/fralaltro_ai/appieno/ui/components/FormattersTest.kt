package io.github.fralaltro_ai.appieno.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant
import java.util.Locale

class FormattersTest {
    private fun millis(iso: String) = Instant.parse(iso).toEpochMilli()

    @Test
    fun `numbers follow the language of the app`() {
        assertEquals("1.869", Formatters.price(1.869, Locale.UK))
        assertEquals("1,869", Formatters.price(1.869, Locale.ITALY))
        assertEquals("1,869", Formatters.price(1.869, Locale.FRANCE))
    }

    @Test
    fun `days are counted on the Italian calendar`() {
        // 23:30 and 00:30 in Rome: one hour apart, two different days.
        assertEquals(1, Formatters.daysAgo(millis("2026-12-23T22:30:00Z"), millis("2026-12-23T23:30:00Z")))
        assertEquals(0, Formatters.daysAgo(millis("2026-12-23T23:30:00Z"), millis("2026-12-24T20:00:00Z")))
    }

    @Test
    fun `unknown and future dates are never negative`() {
        assertNull(Formatters.daysAgo(0L, millis("2026-12-24T12:00:00Z")))
        assertEquals(0, Formatters.daysAgo(millis("2026-12-26T12:00:00Z"), millis("2026-12-24T12:00:00Z")))
    }

    @Test
    fun `an unreadable extraction date is shown as received`() {
        assertEquals("n/d", Formatters.date("n/d", Locale.ITALY))
    }
}
