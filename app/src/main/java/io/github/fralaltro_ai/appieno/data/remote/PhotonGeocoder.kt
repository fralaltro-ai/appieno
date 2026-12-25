package io.github.fralaltro_ai.appieno.data.remote

import io.github.fralaltro_ai.appieno.domain.model.GeocodingResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.IOException

/**
 * Optional on-demand geocoder powered by Photon (Komoot / OpenStreetMap).
 * Invoked ONLY when the user explicitly confirms after empty local search.
 */
class PhotonGeocoder(
    private val httpClient: OkHttpClient
) {
    suspend fun searchAddress(query: String): Result<List<GeocodingResult>> = withContext(Dispatchers.IO) {
        runCatching {
            val trimmed = query.trim()
            if (trimmed.length < 2) return@runCatching emptyList()

            val url = "https://photon.komoot.io/api/".toHttpUrl().newBuilder()
                .addQueryParameter("q", trimmed)
                .addQueryParameter("limit", "5")
                .addQueryParameter("bbox", "6.6,35.4,18.6,47.1")
                .build()

            val request = Request.Builder()
                .url(url)
                .header("Accept", "application/json")
                .header("User-Agent", "ApPieno-Android-FOSS/0.1")
                .build()

            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    throw IOException("Geocoding Photon non disponibile (HTTP ${response.code})")
                }
                val body = response.body?.string().orEmpty()
                parsePhotonResponse(body)
            }
        }
    }

    internal fun parsePhotonResponse(rawJson: String): List<GeocodingResult> {
        val root = JSONObject(rawJson)
        val features = root.optJSONArray("features") ?: return emptyList()
        val results = mutableListOf<GeocodingResult>()

        for (i in 0 until features.length()) {
            val feature = features.optJSONObject(i) ?: continue
            val geometry = feature.optJSONObject("geometry") ?: continue
            val coords = geometry.optJSONArray("coordinates") ?: continue
            if (coords.length() < 2) continue

            val lon = coords.optDouble(0, Double.NaN)
            val lat = coords.optDouble(1, Double.NaN)
            if (lat.isNaN() || lon.isNaN()) continue

            val props = feature.optJSONObject("properties") ?: JSONObject()
            val name = props.optString("name")
            val street = props.optString("street")
            val city = props.optString("city").ifBlank { props.optString("town") }
            val state = props.optString("state")
            val country = props.optString("country")

            val display = name.ifBlank { street }.ifBlank { city }.ifBlank { "Località" }
            val subtitle = listOf(street.takeIf { it != display }, city.takeIf { it != display }, state, country)
                .filterNotNull()
                .filter { it.isNotBlank() }
                .joinToString(", ")

            results.add(
                GeocodingResult(
                    displayName = display,
                    subtitle = subtitle,
                    lat = lat,
                    lon = lon
                )
            )
        }

        return results
    }
}
