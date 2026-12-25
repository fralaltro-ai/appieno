package io.github.fralaltro_ai.appieno.data.remote

import io.github.fralaltro_ai.appieno.domain.model.NetworkError
import kotlinx.coroutines.runBlocking
import okhttp3.HttpUrl
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.io.IOException
import java.net.SocketTimeoutException

class PhotonGeocoderTest {
    private fun feature(lon: Double, lat: Double, properties: String) =
        """{"geometry":{"coordinates":[$lon,$lat]},"properties":{$properties}}"""

    private fun parse(vararg features: String) =
        PhotonGeocoder(OkHttpClient()).parsePhotonResponse("""{"features":[${features.joinToString(",")}]}""")

    @Test
    fun `house number, postcode and city tell similar addresses apart`() {
        val street = """"street":"Via Garibaldi","postcode":"10122","city":"Torino","countrycode":"IT","country":"Italia""""
        val results = parse(
            feature(7.68, 45.07, """$street,"housenumber":"10""""),
            feature(7.69, 45.08, """$street,"housenumber":"12"""")
        )
        assertEquals(listOf("Via Garibaldi 10", "Via Garibaldi 12"), results.map { it.displayName })
        assertEquals("10122 Torino", results[0].subtitle)
        assertEquals(45.07, results[0].lat, 0.0)
        assertEquals(7.68, results[0].lon, 0.0)
    }

    @Test
    fun `identical entries appear once and JSON nulls are never shown`() {
        val town = """"name":"Vigevano","city":null,"state":"Lombardia","countrycode":"IT""""
        val results = parse(feature(8.85, 45.31, town), feature(8.86, 45.32, town))
        assertEquals(1, results.size)
        assertEquals("Lombardia", results[0].subtitle)
    }

    @Test
    fun `language is sent only when Photon supports it`() {
        assertNull(requestedUrl("it").queryParameter("lang"))
        assertEquals("en", requestedUrl("en").queryParameter("lang"))
        assertEquals("fr", requestedUrl("fr").queryParameter("lang"))
    }

    @Test
    fun `network failures map to messages the user can act on`() {
        assertEquals(NetworkError.OFFLINE, IOException().toNetworkError())
        assertEquals(NetworkError.UNAVAILABLE, SocketTimeoutException().toNetworkError())
        assertEquals(NetworkError.BUSY, httpError(429).toNetworkError())
        assertEquals(NetworkError.INVALID_RESPONSE, IllegalStateException().toNetworkError())
    }

    private fun requestedUrl(language: String): HttpUrl {
        var requested: HttpUrl? = null
        val http = OkHttpClient.Builder().addInterceptor { chain ->
            requested = chain.request().url
            Response.Builder()
                .request(chain.request())
                .protocol(Protocol.HTTP_1_1)
                .code(200)
                .message("OK")
                .body("""{"features":[]}""".toResponseBody())
                .build()
        }.build()
        runBlocking { PhotonGeocoder(http).searchAddress("Roma", language) }.getOrThrow()
        return requested!!
    }
}
