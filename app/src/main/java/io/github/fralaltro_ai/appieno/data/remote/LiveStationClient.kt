package io.github.fralaltro_ai.appieno.data.remote

import io.github.fralaltro_ai.appieno.domain.model.LiveStationInfo
import io.github.fralaltro_ai.appieno.domain.model.LiveStationPrice
import io.github.fralaltro_ai.appieno.domain.model.NetworkError
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import org.json.JSONObject
import java.time.OffsetDateTime

/**
 * Current prices of a single station from the MIMIT website, only when the user asks for them.
 * The request carries the station id and nothing about the user.
 */
class LiveStationClient(
    private val httpClient: OkHttpClient
) {
    suspend fun fetchLiveStation(idImpianto: Long): Result<LiveStationInfo> {
        val url = "https://carburanti.mise.gov.it/ospzApi/registry/servicearea/$idImpianto".toHttpUrl()
        return httpClient.getJson(url) { code, body ->
            if (code !in 200..299) throw httpError(code)
            parseLiveStationJson(idImpianto, body)
        }
    }

    internal fun parseLiveStationJson(idImpianto: Long, rawJson: String): LiveStationInfo {
        val json = JSONObject(rawJson)
        // An unknown station answers HTTP 200 with every field set to null.
        val fuels = json.optJSONArray("fuels") ?: throw ServiceException(NetworkError.INVALID_RESPONSE)

        val prices = ArrayList<LiveStationPrice>(fuels.length())
        var lastUpdated: Long? = null
        for (i in 0 until fuels.length()) {
            val item = fuels.optJSONObject(i) ?: continue
            val description = item.text("name") ?: continue
            val price = item.optDouble("price", Double.NaN)
            if (price.isNaN() || price <= 0.1 || price > 5.0) continue
            prices += LiveStationPrice(description, price, item.optBoolean("isSelf", false))

            val updated = (item.text("insertDate") ?: item.text("validityDate"))?.let(::parseMillis)
            if (updated != null) lastUpdated = maxOf(updated, lastUpdated ?: updated)
        }

        return LiveStationInfo(
            idImpianto = idImpianto,
            lastUpdatedMillis = lastUpdated,
            prices = prices
        )
    }

    private fun parseMillis(raw: String): Long? =
        runCatching { OffsetDateTime.parse(raw).toInstant().toEpochMilli() }.getOrNull()
}
