package io.github.fralaltro_ai.appieno.data.remote

import io.github.fralaltro_ai.appieno.domain.model.LiveStationInfo
import io.github.fralaltro_ai.appieno.domain.model.LiveStationPrice
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.IOException

/**
 * Optional on-demand client for MIMIT live single-station lookup by idImpianto.
 * Never transmits user GPS coordinates.
 */
class LiveStationClient(
    private val httpClient: OkHttpClient
) {
    suspend fun fetchLiveStation(idImpianto: Long): Result<LiveStationInfo> = withContext(Dispatchers.IO) {
        runCatching {
            val url = "https://carburanti.mise.gov.it/ospzApi/registry/servicearea/$idImpianto"
            val request = Request.Builder()
                .url(url)
                .header("Accept", "application/json")
                .header("User-Agent", "ApPieno-Android-FOSS/0.1")
                .build()

            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    throw IOException("Servizio MIMIT live non disponibile (HTTP ${response.code})")
                }
                val body = response.body?.string().orEmpty()
                if (body.isBlank()) throw IOException("Risposta vuota dal servizio live")
                parseLiveStationJson(idImpianto, body)
            }
        }
    }

    internal fun parseLiveStationJson(idImpianto: Long, rawJson: String): LiveStationInfo {
        val json = JSONObject(rawJson)
        val name = json.optString("nomeImpianto").ifBlank { json.optString("name") }
        val address = json.optString("indirizzo").ifBlank { json.optString("address") }
        val brand = json.optString("bandiera").ifBlank { json.optString("brand") }
        val lastUpdated = json.optString("lastUpdate").takeIf { it.isNotBlank() }

        val fuelsArray = json.optJSONArray("fuels")
        val prices = buildList {
            if (fuelsArray != null) {
                for (i in 0 until fuelsArray.length()) {
                    val item = fuelsArray.optJSONObject(i) ?: continue
                    val desc = item.optString("name").ifBlank { item.optString("descCarburante") }
                    val price = item.optDouble("price", Double.NaN)
                    if (desc.isBlank() || price.isNaN() || price <= 0.1 || price > 5.0) continue
                    val isSelf = item.optBoolean("isSelf", false)
                    val updated = item.optString("insertDate").ifBlank { item.optString("dtComu") }
                    add(
                        LiveStationPrice(
                            descCarburante = desc,
                            price = price,
                            isSelf = isSelf,
                            updatedAtText = updated
                        )
                    )
                }
            }
        }

        return LiveStationInfo(
            idImpianto = idImpianto,
            name = name,
            address = address,
            brand = brand,
            lastUpdatedText = lastUpdated,
            prices = prices
        )
    }
}
