package io.github.fralaltro_ai.appieno.data.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.CancellationSignal
import android.os.SystemClock
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import kotlin.coroutines.resume
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/** Older than this a remembered fix can be kilometres away: it is not where the user is. */
private const val MAX_FALLBACK_AGE_NANOS = 60_000_000_000L

/** Both times come from the clock that counts since boot, which the settings of the phone cannot change. */
internal fun isRecentFix(fixNanos: Long, nowNanos: Long): Boolean = nowNanos - fixNanos <= MAX_FALLBACK_AGE_NANOS

data class UserLocation(
    val lat: Double,
    val lon: Double,
    val accuracyMeters: Float,
    val timestampMillis: Long
)

sealed class LocationOutcome {
    data class Success(val location: UserLocation) : LocationOutcome()
    data object PermissionDenied : LocationOutcome()
    data object ProviderDisabled : LocationOutcome()
    data object Unavailable : LocationOutcome()
}

/**
 * Privacy-first location provider backed strictly by Android's native LocationManager.
 * Zero Google Play Services, zero logging of GPS coordinates.
 */
class DeviceLocationProvider(
    private val context: Context
) {
    private val locationManager =
        context.getSystemService(Context.LOCATION_SERVICE) as LocationManager

    fun hasLocationPermission(): Boolean {
        val fine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    @SuppressLint("MissingPermission")
    suspend fun getCurrentLocation(timeoutMs: Long = 20_000L): LocationOutcome =
        withContext(Dispatchers.Main.immediate) {
            if (!hasLocationPermission()) return@withContext LocationOutcome.PermissionDenied

            val providers = activeProviders()
            if (!LocationManagerCompat.isLocationEnabled(locationManager) || providers.isEmpty()) {
                return@withContext LocationOutcome.ProviderDisabled
            }

            // Asked together, the first answer wins: without a network location service the fused
            // provider never turns the GPS on by itself.
            val fresh = withTimeoutOrNull(timeoutMs) {
                channelFlow {
                    providers.forEach { provider ->
                        launch { requestSingleLocation(provider)?.let { send(it) } }
                    }
                }.firstOrNull()
            }

            // Read after the wait, so that a fix which arrived in the meantime counts too.
            val location = fresh ?: findRecentLastKnownLocation()
            if (location == null) LocationOutcome.Unavailable else LocationOutcome.Success(location.toUserLocation())
        }

    @SuppressLint("MissingPermission")
    private fun findRecentLastKnownLocation(): Location? {
        val providers = buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                add(LocationManager.FUSED_PROVIDER)
            }
            add(LocationManager.GPS_PROVIDER)
            add(LocationManager.NETWORK_PROVIDER)
            add(LocationManager.PASSIVE_PROVIDER)
        }

        val now = SystemClock.elapsedRealtimeNanos()
        return providers.mapNotNull { provider ->
            runCatching { locationManager.getLastKnownLocation(provider) }.getOrNull()
        }
            .filter { isRecentFix(it.elapsedRealtimeNanos, now) }
            .minByOrNull { it.accuracy }
    }

    private fun activeProviders(): List<String> {
        val candidates = buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                add(LocationManager.FUSED_PROVIDER)
            }
            add(LocationManager.NETWORK_PROVIDER)
            add(LocationManager.GPS_PROVIDER)
        }
        return candidates.filter { provider ->
            runCatching { locationManager.isProviderEnabled(provider) }.getOrDefault(false)
        }
    }

    @SuppressLint("MissingPermission")
    private suspend fun requestSingleLocation(provider: String): Location? =
        suspendCancellableCoroutine { cont ->
            val signal = CancellationSignal()
            cont.invokeOnCancellation { signal.cancel() }

            runCatching {
                LocationManagerCompat.getCurrentLocation(
                    locationManager,
                    provider,
                    signal,
                    ContextCompat.getMainExecutor(context)
                ) { location ->
                    if (cont.isActive) {
                        cont.resume(location)
                    }
                }
            }.onFailure {
                if (cont.isActive) {
                    cont.resume(null)
                }
            }
        }

    private fun Location.toUserLocation() = UserLocation(
        lat = latitude,
        lon = longitude,
        accuracyMeters = accuracy,
        timestampMillis = time
    )
}
