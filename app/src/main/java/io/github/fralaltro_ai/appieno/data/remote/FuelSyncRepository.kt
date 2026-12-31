package io.github.fralaltro_ai.appieno.data.remote

import android.content.Context
import androidx.room.withTransaction
import io.github.fralaltro_ai.appieno.data.local.FuelDatabase
import io.github.fralaltro_ai.appieno.data.local.SyncMetadataEntity
import io.github.fralaltro_ai.appieno.data.local.toEntity
import io.github.fralaltro_ai.appieno.data.parser.MimitCsvParser
import io.github.fralaltro_ai.appieno.domain.model.NetworkError
import io.github.fralaltro_ai.appieno.domain.model.SyncInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileInputStream
import java.io.IOException
import java.io.InterruptedIOException
import java.net.UnknownHostException
import kotlin.coroutines.cancellation.CancellationException

sealed class SyncOutcome {
    data class Updated(val info: SyncInfo) : SyncOutcome()
    data class NotModified(val info: SyncInfo?) : SyncOutcome()
    data class Error(val error: NetworkError, val hasCachedData: Boolean) : SyncOutcome()
}

class FuelSyncRepository(
    private val context: Context,
    private val database: FuelDatabase,
    private val httpClient: OkHttpClient
) {
    private val dao = database.fuelDao()

    companion object {
        const val ANAGRAFICA_URL =
            "https://www.mimit.gov.it/images/exportCSV/anagrafica_impianti_attivi.csv"
        const val PREZZI_URL =
            "https://www.mimit.gov.it/images/exportCSV/prezzo_alle_8.csv"
    }

    fun observeSyncInfo(): Flow<SyncInfo?> = dao.observeSyncMetadata().map { entity ->
        entity?.let {
            SyncInfo(
                extractionDate = it.extractionDate,
                syncedAtMillis = it.syncedAtMillis,
                stationCount = it.stationCount,
                priceCount = it.priceCount
            )
        }
    }

    suspend fun sync(force: Boolean = false): SyncOutcome = withContext(Dispatchers.IO) {
        val existingMeta = dao.getSyncMetadata()
        val hasCache = (existingMeta?.stationCount ?: 0) > 0

        val cacheDir = File(context.cacheDir, "mimit_sync").apply { mkdirs() }
        val anagraficaFile = File(cacheDir, "anagrafica.csv")
        val prezziFile = File(cacheDir, "prezzi.csv")

        try {
            val anagraficaResp = downloadConditional(
                url = ANAGRAFICA_URL,
                targetFile = anagraficaFile,
                etag = if (force || !hasCache) null else existingMeta?.anagraficaEtag,
                lastModified = if (force || !hasCache) null else existingMeta?.anagraficaLastModified
            )

            val prezziResp = downloadConditional(
                url = PREZZI_URL,
                targetFile = prezziFile,
                etag = if (force || !hasCache) null else existingMeta?.prezziEtag,
                lastModified = if (force || !hasCache) null else existingMeta?.prezziLastModified
            )

            val anagraficaChanged = !anagraficaResp.notModified
            val prezziChanged = !prezziResp.notModified

            if (!anagraficaChanged && !prezziChanged && hasCache) {
                val info = existingMeta?.let {
                    SyncInfo(
                        extractionDate = it.extractionDate,
                        syncedAtMillis = it.syncedAtMillis,
                        stationCount = it.stationCount,
                        priceCount = it.priceCount
                    )
                }
                return@withContext SyncOutcome.NotModified(info)
            }

            if (anagraficaChanged && (!anagraficaFile.exists() || anagraficaFile.length() == 0L)) {
                throw ServiceException(NetworkError.INVALID_RESPONSE, "empty station file")
            }
            if (prezziChanged && (!prezziFile.exists() || prezziFile.length() == 0L)) {
                throw ServiceException(NetworkError.INVALID_RESPONSE, "empty price file")
            }

            var extractionDate: String? = existingMeta?.extractionDate
            var stationCount = existingMeta?.stationCount ?: 0
            var priceCount = existingMeta?.priceCount ?: 0

            // Atomic SQLite transaction: if parsing/insert fails, old dataset stays intact.
            database.withTransaction {
                if (anagraficaChanged) {
                    dao.clearStations()
                    val result = FileInputStream(anagraficaFile).use { stream ->
                        MimitCsvParser.parseStationsStreaming(stream, batchSize = 500) { batch ->
                            // Insert synchronously within transaction via runBlocking
                            kotlinx.coroutines.runBlocking {
                                dao.insertStations(batch.map { it.toEntity() })
                            }
                        }
                    }
                    if (result.validCount == 0) {
                        throw ServiceException(NetworkError.INVALID_RESPONSE, "no valid station")
                    }
                    stationCount = result.validCount
                    result.extractionDate?.let { extractionDate = it }
                }

                if (prezziChanged) {
                    dao.clearPrices()
                    val result = FileInputStream(prezziFile).use { stream ->
                        MimitCsvParser.parsePricesStreaming(stream, batchSize = 1000) { batch ->
                            kotlinx.coroutines.runBlocking {
                                dao.insertPrices(batch.map { it.toEntity() })
                            }
                        }
                    }
                    if (result.validCount == 0) {
                        throw ServiceException(NetworkError.INVALID_RESPONSE, "no valid price")
                    }
                    priceCount = result.validCount
                    result.extractionDate?.let { extractionDate = it }
                }

                val now = System.currentTimeMillis()
                dao.upsertSyncMetadata(
                    SyncMetadataEntity(
                        id = 1,
                        extractionDate = extractionDate,
                        syncedAtMillis = now,
                        anagraficaEtag = if (anagraficaChanged) anagraficaResp.etag else existingMeta?.anagraficaEtag,
                        anagraficaLastModified = if (anagraficaChanged) anagraficaResp.lastModified else existingMeta?.anagraficaLastModified,
                        prezziEtag = if (prezziChanged) prezziResp.etag else existingMeta?.prezziEtag,
                        prezziLastModified = if (prezziChanged) prezziResp.lastModified else existingMeta?.prezziLastModified,
                        stationCount = stationCount,
                        priceCount = priceCount
                    )
                )
            }

            SyncOutcome.Updated(
                SyncInfo(
                    extractionDate = extractionDate,
                    syncedAtMillis = System.currentTimeMillis(),
                    stationCount = stationCount,
                    priceCount = priceCount
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            SyncOutcome.Error(error = e.toNetworkError(), hasCachedData = hasCache)
        } finally {
            // Keep temp files deleted after transaction to save disk space.
            anagraficaFile.delete()
            prezziFile.delete()
        }
    }

    private data class DownloadResult(
        val notModified: Boolean,
        val etag: String?,
        val lastModified: String?
    )

    private suspend fun downloadConditional(
        url: String,
        targetFile: File,
        etag: String?,
        lastModified: String?
    ): DownloadResult {
        val builder = Request.Builder()
            .url(url)
            .header("User-Agent", USER_AGENT)
        if (!etag.isNullOrBlank()) {
            builder.header("If-None-Match", etag)
        }
        if (!lastModified.isNullOrBlank()) {
            builder.header("If-Modified-Since", lastModified)
        }
        val request = builder.build()

        return retryTransientIo {
            httpClient.newCall(request).execute().use { response ->
                if (response.code == 304) {
                    return@retryTransientIo DownloadResult(
                        notModified = true,
                        etag = etag,
                        lastModified = lastModified
                    )
                }
                if (!response.isSuccessful) {
                    throw httpError(response.code)
                }
                val body = response.body ?: throw ServiceException(NetworkError.INVALID_RESPONSE)
                val tmpFile = File(targetFile.parentFile, "${targetFile.name}.tmp")
                try {
                    body.byteStream().use { input ->
                        tmpFile.outputStream().use { output ->
                            input.copyTo(output, bufferSize = 16 * 1024)
                        }
                    }
                    if (targetFile.exists()) targetFile.delete()
                    if (!tmpFile.renameTo(targetFile)) {
                        tmpFile.copyTo(targetFile, overwrite = true)
                    }
                } finally {
                    tmpFile.delete()
                }
                DownloadResult(
                    notModified = false,
                    etag = response.header("ETag"),
                    lastModified = response.header("Last-Modified")
                )
            }
        }
    }
}

/** Retries dropped connections. Timeouts and a missing network fail at once: retrying only adds waiting. */
internal suspend fun <T> retryTransientIo(
    maxRetries: Int = 2,
    baseDelayMs: Long = 600L,
    block: suspend () -> T
): T {
    var attempt = 0
    while (true) {
        try {
            return block()
        } catch (e: CancellationException) {
            throw e
        } catch (e: IOException) {
            val isTransient =
                e !is ServiceException && e !is InterruptedIOException && e !is UnknownHostException
            if (!isTransient || attempt >= maxRetries) throw e
            delay(baseDelayMs * (attempt + 1))
            attempt++
        }
    }
}
