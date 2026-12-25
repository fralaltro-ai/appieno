package io.github.fralaltro_ai.appieno.data.remote

import io.github.fralaltro_ai.appieno.domain.model.NetworkError
import okhttp3.OkHttpClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class LiveStationClientTest {
    private val client = LiveStationClient(OkHttpClient())

    @Test
    fun `reads prices and the most recent update`() {
        val json = """
            {"id":50463,"fuels":[
              {"price":1.869,"name":"Benzina","isSelf":true,"insertDate":"2026-12-18T15:04:59Z"},
              {"price":1.799,"name":"Gasolio","isSelf":false,"insertDate":"2026-12-20T07:00:00Z"},
              {"price":0,"name":"Metano","isSelf":false,"insertDate":"2026-12-24T07:00:00Z"}
            ]}
        """.trimIndent()
        val info = client.parseLiveStationJson(50463, json)
        assertEquals(listOf("Benzina", "Gasolio"), info.prices.map { it.descCarburante })
        assertTrue(info.prices[0].isSelf)
        assertEquals(Instant.parse("2026-12-20T07:00:00Z").toEpochMilli(), info.lastUpdatedMillis)
    }

    @Test
    fun `an unknown station answers with nulls and is an error, not an empty list`() {
        val error = assertThrows(ServiceException::class.java) {
            client.parseLiveStationJson(1, """{"id":null,"name":null,"fuels":null}""")
        }
        assertEquals(NetworkError.INVALID_RESPONSE, error.error)
    }
}
