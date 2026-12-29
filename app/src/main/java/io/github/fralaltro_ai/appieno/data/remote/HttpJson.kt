package io.github.fralaltro_ai.appieno.data.remote

import io.github.fralaltro_ai.appieno.BuildConfig
import io.github.fralaltro_ai.appieno.domain.model.NetworkError
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.Callback
import okhttp3.HttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import org.json.JSONObject
import java.io.IOException
import java.net.SocketTimeoutException
import kotlin.coroutines.cancellation.CancellationException
import kotlin.coroutines.resumeWithException

internal const val USER_AGENT = "APPieno-Android-FOSS/${BuildConfig.VERSION_NAME}"

/** A request that failed for a reason the UI can explain. */
class ServiceException(val error: NetworkError, message: String? = null) : IOException(message ?: error.name)

fun Throwable.toNetworkError(): NetworkError = when (this) {
    is ServiceException -> error
    is SocketTimeoutException -> NetworkError.UNAVAILABLE
    is IOException -> NetworkError.OFFLINE
    else -> NetworkError.INVALID_RESPONSE
}

internal fun httpError(code: Int) = ServiceException(
    if (code == 429 || code == 503) NetworkError.BUSY else NetworkError.UNAVAILABLE,
    "HTTP $code"
)

/** Runs a GET that is really aborted when the calling coroutine is cancelled. */
internal suspend fun <T> OkHttpClient.getJson(url: HttpUrl, parse: (code: Int, body: String) -> T): Result<T> =
    withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url(url)
            .header("Accept", "application/json")
            .header("User-Agent", USER_AGENT)
            .build()
        try {
            val (code, body) = newCall(request).await()
            Result.success(parse(code, body))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

private suspend fun Call.await(): Pair<Int, String> = suspendCancellableCoroutine { cont ->
    cont.invokeOnCancellation { cancel() }
    enqueue(object : Callback {
        override fun onFailure(call: Call, e: IOException) = cont.resumeWithException(e)

        override fun onResponse(call: Call, response: Response) =
            cont.resumeWith(runCatching { response.use { it.code to it.body?.string().orEmpty() } })
    })
}

/** optString() turns a JSON null into the text "null" on Android. */
internal fun JSONObject.text(key: String): String? =
    if (isNull(key)) null else optString(key).trim().ifBlank { null }
