package io.github.fralaltro_ai.appieno.data.remote

import io.github.fralaltro_ai.appieno.domain.model.NetworkError
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.fail
import org.junit.Test
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import kotlin.coroutines.cancellation.CancellationException

class FuelSyncRetryTest {

    @Test
    fun `retryTransientIo succeeds after transient IOException`() = runBlocking {
        var attempts = 0
        val result = retryTransientIo(maxRetries = 2, baseDelayMs = 0L) {
            attempts++
            if (attempts < 3) throw IOException("Connection reset by peer")
            "ok"
        }
        assertEquals("ok", result)
        assertEquals(3, attempts)
    }

    @Test
    fun `retryTransientIo does not retry ServiceException`() = runBlocking {
        var attempts = 0
        try {
            retryTransientIo(maxRetries = 2, baseDelayMs = 0L) {
                attempts++
                throw ServiceException(NetworkError.UNAVAILABLE, "HTTP 404")
            }
            fail("Expected ServiceException")
        } catch (expected: ServiceException) {
            assertEquals(NetworkError.UNAVAILABLE, expected.error)
        }
        assertEquals(1, attempts)
    }

    @Test
    fun `retryTransientIo throws after exhausting retries`() = runBlocking {
        var attempts = 0
        try {
            retryTransientIo(maxRetries = 2, baseDelayMs = 0L) {
                attempts++
                throw IOException("Connection reset by peer")
            }
            fail("Expected IOException")
        } catch (expected: IOException) {
            assertEquals("Connection reset by peer", expected.message)
        }
        assertEquals(3, attempts)
    }

    @Test
    fun `retryTransientIo does not retry timeouts, missing network or cancellation`() = runBlocking {
        val failures = listOf(
            SocketTimeoutException("timeout"),
            UnknownHostException("www.mimit.gov.it"),
            CancellationException("cancelled")
        )
        for (failure in failures) {
            var attempts = 0
            val thrown = runCatching {
                retryTransientIo(maxRetries = 2, baseDelayMs = 0L) {
                    attempts++
                    throw failure
                }
            }.exceptionOrNull()
            assertSame(failure, thrown)
            assertEquals(1, attempts)
        }
    }
}
