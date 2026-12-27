package io.github.fralaltro_ai.appieno.data.remote

import io.github.fralaltro_ai.appieno.domain.model.GeocodingResult
import io.github.fralaltro_ai.appieno.domain.util.Coverage
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import org.json.JSONObject

/**
 * Address search on Photon (komoot, OpenStreetMap data). It receives only the typed text: the
 * user's position is never sent, not even to rank the results.
 */
class PhotonGeocoder(
    private val httpClient: OkHttpClient
) {
    suspend fun searchAddress(query: String, language: String): Result<List<GeocodingResult>> {
        val url = "https://photon.komoot.io/api/".toHttpUrl().newBuilder()
            .addQueryParameter("q", query.trim())
            .addQueryParameter("limit", "10")
            .addQueryParameter("bbox", ITALY_BBOX)
            .apply { if (language in SUPPORTED_LANGUAGES) addQueryParameter("lang", language) }
            .build()
        return httpClient.getJson(url) { code, body ->
            if (code !in 200..299) throw httpError(code)
            parsePhotonResponse(body)
        }
    }

    internal fun parsePhotonResponse(rawJson: String): List<GeocodingResult> {
        val features = JSONObject(rawJson).optJSONArray("features") ?: return emptyList()
        return (0 until features.length())
            .mapNotNull { features.optJSONObject(it)?.toResult() }
            .distinctBy { it.displayName.lowercase() to it.subtitle.lowercase() }
    }

    private fun JSONObject.toResult(): GeocodingResult? {
        val coords = optJSONObject("geometry")?.optJSONArray("coordinates") ?: return null
        val lon = coords.optDouble(0, Double.NaN)
        val lat = coords.optDouble(1, Double.NaN)
        if (lat.isNaN() || lon.isNaN()) return null

        val props = optJSONObject("properties") ?: return null
        val address = listOfNotNull(props.text("street"), props.text("housenumber"))
            .takeIf { props.text("street") != null }
            ?.joinToString(" ")
        val city = props.text("city") ?: props.text("county")
        val title = props.text("name") ?: address ?: city ?: return null

        val subtitle = listOfNotNull(
            address,
            props.text("locality") ?: props.text("district"),
            listOfNotNull(props.text("postcode"), city).joinToString(" ").ifBlank { null },
            props.text("state"),
            props.text("country").takeIf { props.text("countrycode") != "IT" }
        ).filter { it != title }.distinct().joinToString(", ")

        return GeocodingResult(displayName = title, subtitle = subtitle, lat = lat, lon = lon)
    }

    internal companion object {
        val ITALY_BBOX = Coverage.ITALY.run { "$minLon,$minLat,$maxLon,$maxLat" }

        /** Photon rejects `lang=it` with HTTP 400; without it, names come in the local language. */
        private val SUPPORTED_LANGUAGES = setOf("en", "fr")
    }
}
