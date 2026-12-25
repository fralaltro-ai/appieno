package io.github.fralaltro_ai.appieno.data.remote

import okhttp3.OkHttpClient
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.IOException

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

        val result = client.parseOsrmResponse(json)
        assertEquals(12.5405, result.distanceKm, 0.0001)
        assertEquals(3, result.points.size)
        assertEquals(45.4642, result.points[0].lat, 0.0001)
        assertEquals(9.1900, result.points[0].lon, 0.0001)
        assertEquals(45.5200, result.points[2].lat, 0.0001)
        assertEquals(9.3000, result.points[2].lon, 0.0001)
    }

    @Test(expected = IOException::class)
    fun `parseOsrmResponse throws when code is not Ok`() {
        val json = """{"code": "NoRoute", "routes": []}"""
        client.parseOsrmResponse(json)
    }
}
