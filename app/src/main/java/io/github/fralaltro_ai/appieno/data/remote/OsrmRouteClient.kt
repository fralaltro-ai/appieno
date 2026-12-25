package io.github.fralaltro_ai.appieno.data.remote

import io.github.fralaltro_ai.appieno.domain.model.NetworkError
import io.github.fralaltro_ai.appieno.domain.model.RoutePoint
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import org.json.JSONObject
import java.util.Locale

data class OsrmRouteResult(
    val points: List<RoutePoint>,
    val distanceKm: Double
)

/**
 * Driving routes from the public OSRM server (OpenStreetMap data, no API key), only when the user
 * asks for one. Its usage policy allows reasonable, non-commercial use and one request per second.
 */
class OsrmRouteClient(
    private val httpClient: OkHttpClient
) {
    private val throttle = Mutex()
    private var lastRequestNanos: Long? = null

    suspend fun fetchRoute(origin: RoutePoint, destination: RoutePoint): Result<OsrmRouteResult> {
        throttle.withLock {
            lastRequestNanos?.let { last ->
                delay(MIN_INTERVAL_MS - (System.nanoTime() - last) / 1_000_000)
            }
            lastRequestNanos = System.nanoTime()
        }
        val coords = String.format(
            Locale.US,
            "%.6f,%.6f;%.6f,%.6f",
            origin.lon,
            origin.lat,
            destination.lon,
            destination.lat
        )
        // The full geometry matters: the simplified one strays kilometres away from the real road.
        val url = "https://router.project-osrm.org/route/v1/driving/$coords?overview=full&geometries=geojson"
        return httpClient.getJson(url.toHttpUrl(), ::parseOsrmResponse)
    }

    /** OSRM answers "no route" with HTTP 400 and a JSON body, so the body is read before the status. */
    internal fun parseOsrmResponse(httpCode: Int, rawJson: String): OsrmRouteResult {
        val root = runCatching { JSONObject(rawJson) }.getOrNull()
        val code = root?.optString("code").orEmpty()
        if (code == "NoRoute" || code == "NoSegment") throw ServiceException(NetworkError.NO_ROUTE)
        if (httpCode !in 200..299) throw httpError(httpCode)
        if (root == null || code != "Ok") throw ServiceException(NetworkError.INVALID_RESPONSE, "OSRM: $code")

        // Off-road points (sea, islands without a ferry) are silently moved to the nearest road.
        val waypoints = root.optJSONArray("waypoints")
        for (i in 0 until (waypoints?.length() ?: 0)) {
            if (waypoints!!.getJSONObject(i).optDouble("distance", 0.0) > MAX_SNAP_METERS) {
                throw ServiceException(NetworkError.NO_ROUTE)
            }
        }

        val route = root.optJSONArray("routes")?.optJSONObject(0)
        val coordinates = route?.optJSONObject("geometry")?.optJSONArray("coordinates")
            ?: throw ServiceException(NetworkError.INVALID_RESPONSE)
        val points = ArrayList<RoutePoint>(coordinates.length())
        for (i in 0 until coordinates.length()) {
            val pair = coordinates.optJSONArray(i) ?: continue
            val lon = pair.optDouble(0, Double.NaN)
            val lat = pair.optDouble(1, Double.NaN)
            if (lat.isFinite() && lon.isFinite()) points.add(RoutePoint(lat = lat, lon = lon))
        }
        if (points.size < 2) throw ServiceException(NetworkError.INVALID_RESPONSE)
        return OsrmRouteResult(points = points, distanceKm = route.optDouble("distance", 0.0) / 1000.0)
    }

    private companion object {
        const val MIN_INTERVAL_MS = 1_000L
        const val MAX_SNAP_METERS = 5_000.0
    }
}
