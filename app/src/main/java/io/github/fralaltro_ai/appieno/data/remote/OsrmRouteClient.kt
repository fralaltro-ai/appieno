package io.github.fralaltro_ai.appieno.data.remote

import io.github.fralaltro_ai.appieno.domain.model.RoutePoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.IOException
import java.util.Locale

data class OsrmRouteResult(
    val points: List<RoutePoint>,
    val distanceKm: Double
)

/**
 * Free, zero-API-key driving route client powered by the public OSRM demo server
 * (OpenStreetMap data). Invoked ONLY on explicit user route search.
 */
class OsrmRouteClient(
    private val httpClient: OkHttpClient
) {
    suspend fun fetchRoute(
        originLat: Double,
        originLon: Double,
        destLat: Double,
        destLon: Double
    ): Result<OsrmRouteResult> = withContext(Dispatchers.IO) {
        runCatching {
            val coords = String.format(
                Locale.US,
                "%.6f,%.6f;%.6f,%.6f",
                originLon,
                originLat,
                destLon,
                destLat
            )
            val url = "https://router.project-osrm.org/route/v1/driving/$coords?overview=simplified&geometries=geojson"

            val request = Request.Builder()
                .url(url)
                .header("Accept", "application/json")
                .header("User-Agent", "ApPieno-Android-FOSS/0.1")
                .build()

            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    throw IOException("Servizio percorso OSRM non disponibile (HTTP ${response.code})")
                }
                val body = response.body?.string().orEmpty()
                parseOsrmResponse(body)
            }
        }
    }

    internal fun parseOsrmResponse(rawJson: String): OsrmRouteResult {
        val root = JSONObject(rawJson)
        val code = root.optString("code")
        if (code != "Ok") {
            throw IOException("Percorso non calcolabile (OSRM: ${code.ifBlank { "errore" }})")
        }
        val routes = root.optJSONArray("routes")
            ?: throw IOException("Risposta OSRM priva di percorsi")
        if (routes.length() == 0) {
            throw IOException("Nessun percorso trovato")
        }
        val route = routes.getJSONObject(0)
        val distanceKm = route.optDouble("distance", 0.0) / 1000.0
        val geometry = route.optJSONObject("geometry")
            ?: throw IOException("Geometria percorso mancante")
        val coordinates = geometry.optJSONArray("coordinates")
            ?: throw IOException("Coordinate percorso mancanti")

        val points = ArrayList<RoutePoint>(coordinates.length())
        for (i in 0 until coordinates.length()) {
            val pair = coordinates.optJSONArray(i) ?: continue
            if (pair.length() < 2) continue
            val lon = pair.optDouble(0, Double.NaN)
            val lat = pair.optDouble(1, Double.NaN)
            if (lat.isFinite() && lon.isFinite()) {
                points.add(RoutePoint(lat = lat, lon = lon))
            }
        }
        if (points.size < 2) {
            throw IOException("Geometria percorso insufficiente")
        }
        return OsrmRouteResult(points = points, distanceKm = distanceKm)
    }
}
