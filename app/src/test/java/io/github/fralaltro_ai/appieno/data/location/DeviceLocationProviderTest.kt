package io.github.fralaltro_ai.appieno.data.location

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DeviceLocationProviderTest {
    private val now = 3_600_000_000_000L
    private val second = 1_000_000_000L

    @Test
    fun `a remembered fix is used only when it is less than a minute old`() {
        assertTrue(isRecentFix(now, now))
        assertTrue(isRecentFix(now - 60 * second, now))
        assertFalse(isRecentFix(now - 61 * second, now))
        assertFalse(isRecentFix(now - 10 * 60 * second, now))
    }
}
