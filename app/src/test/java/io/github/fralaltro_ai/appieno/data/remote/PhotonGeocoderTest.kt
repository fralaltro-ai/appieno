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

    @Test
    fun `place search asks for places of Italy only`() {
        val url = requestedUrl("it") { searchPlace("Vigevano", it) }
        assertEquals(listOf("street", "locality", "district", "city", "other"), url.queryParameterValues("layer"))
        assertEquals(listOf("IT", "SM", "VA"), url.queryParameterValues("countrycode"))
    }

    @Test
    fun `route search is not narrowed to places`() {
        val url = requestedUrl("it")
        assertEquals(emptyList<String>(), url.queryParameterValues("layer"))
        assertEquals(emptyList<String>(), url.queryParameterValues("countrycode"))
    }

    @Test
    fun `places leave out company areas, points of interest and what is abroad`() {
        fun place(name: String, lon: Double, lat: Double, type: String, key: String) =
            feature(lon, lat, """"name":"$name","type":"$type","osm_key":"$key","countrycode":"IT"""")
        val json = listOf(
            place("Vigevano", 8.85, 45.31, "city", "place"),
            place("Isola d'Elba", 10.27, 42.78, "other", "place"),
            place("Area Eni", 8.90, 45.30, "locality", "landuse"),
            place("Eni", 8.91, 45.30, "other", "amenity"),
            place("Nice", 7.26, 43.70, "city", "place")
        ).joinToString(",", """{"features":[""", "]}")
        val results = PhotonGeocoder(OkHttpClient()).parsePlaces(json)
        assertEquals(listOf("Vigevano", "Isola d'Elba"), results.map { it.displayName })
    }

    private fun requestedUrl(
        language: String,
        search: suspend PhotonGeocoder.(String) -> Result<*> = { searchAddress("Roma", it) }
    ): HttpUrl {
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
        runBlocking { PhotonGeocoder(http).search(language) }.getOrThrow()
        return requested!!
    }
}
