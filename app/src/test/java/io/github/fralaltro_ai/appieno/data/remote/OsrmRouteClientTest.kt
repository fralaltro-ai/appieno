package io.github.fralaltro_ai.appieno.data.remote

import io.github.fralaltro_ai.appieno.domain.model.NetworkError
import okhttp3.OkHttpClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class OsrmRouteClientTest {
    private val client = OsrmRouteClient(OkHttpClient())

    @Test
    fun `parseOsrmResponse reads GeoJSON lon-lat coordinates and distance in km`() {
        val json = """
            {
              "code": "Ok",
              "routes": [
                {
                  "distance": 12540.5,
                  "geometry": {
                    "type": "LineString",
                    "coordinates": [
                      [9.1900, 45.4642],
                      [9.2500, 45.5000],
                      [9.3000, 45.5200]
                    ]
                  }
                }
              ]
            }
        """.trimIndent()

        val result = client.parseOsrmResponse(200, json)
        assertEquals(12.5405, result.distanceKm, 0.0001)
        assertEquals(3, result.points.size)
        assertEquals(45.4642, result.points[0].lat, 0.0001)
        assertEquals(9.1900, result.points[0].lon, 0.0001)
        assertEquals(45.5200, result.points[2].lat, 0.0001)
        assertEquals(9.3000, result.points[2].lon, 0.0001)
    }

    @Test
    fun `no route comes with HTTP 400 and is not mistaken for a broken service`() {
        val json = """{"code":"NoRoute","message":"Impossible route between points"}"""
        assertEquals(NetworkError.NO_ROUTE, errorOf(400, json))
    }

    @Test
    fun `HTTP failures are told apart`() {
        assertEquals(NetworkError.BUSY, errorOf(429, ""))
        assertEquals(NetworkError.BUSY, errorOf(503, "<html></html>"))
        assertEquals(NetworkError.UNAVAILABLE, errorOf(500, ""))
        assertEquals(NetworkError.INVALID_RESPONSE, errorOf(200, "<html></html>"))
    }

    @Test
    fun `a point moved kilometres away to reach a road is not a route`() {
        val json = """
            {"code":"Ok","waypoints":[{"distance":12.0},{"distance":18000.0}],
             "routes":[{"distance":1000,"geometry":{"coordinates":[[9.1,45.4],[9.2,45.5]]}}]}
        """.trimIndent()
        assertEquals(NetworkError.NO_ROUTE, errorOf(200, json))
    }

    private fun errorOf(httpCode: Int, body: String): NetworkError =
        assertThrows(ServiceException::class.java) { client.parseOsrmResponse(httpCode, body) }.error
}
