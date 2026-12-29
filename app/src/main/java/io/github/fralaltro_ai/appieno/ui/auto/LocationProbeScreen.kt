package io.github.fralaltro_ai.appieno.ui.auto

import androidx.car.app.CarContext
import androidx.car.app.Screen
import androidx.car.app.model.Action
import androidx.car.app.model.MessageTemplate
import androidx.car.app.model.Template
import androidx.lifecycle.lifecycleScope
import io.github.fralaltro_ai.appieno.AppContainer
import io.github.fralaltro_ai.appieno.R
import io.github.fralaltro_ai.appieno.data.location.LocationOutcome
import io.github.fralaltro_ai.appieno.data.location.UserLocation
import io.github.fralaltro_ai.appieno.domain.util.Coverage
import io.github.fralaltro_ai.appieno.domain.util.GeoMath
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** Cars must show the content within 10 seconds. */
private const val LOCATION_TIMEOUT_MS = 8_000L

/**
 * shortcut: only counts the stations around the car, to find out in a real one whether the location
 * arrives with the phone locked. The list of stations takes its place once that is known.
 */
class LocationProbeScreen(
    carContext: CarContext,
    private val container: AppContainer
) : Screen(carContext) {

    /** Null while the location is being searched. */
    private var result: String? = null

    init {
        locate()
    }

    private fun locate() {
        result = null
        lifecycleScope.launch {
            result = when (val outcome = container.locationProvider.getCurrentLocation(LOCATION_TIMEOUT_MS)) {
                is LocationOutcome.Success -> describe(outcome.location)
                LocationOutcome.PermissionDenied -> carContext.getString(R.string.location_denied)
                LocationOutcome.ProviderDisabled -> carContext.getString(R.string.location_disabled)
                LocationOutcome.Unavailable -> carContext.getString(R.string.location_unavailable)
            }
            invalidate()
        }
    }

    private suspend fun describe(location: UserLocation): String {
        if (!Coverage.isInside(location.lat, location.lon)) {
            return carContext.getString(R.string.location_outside_italy)
        }
        val prefs = container.preferencesRepository.preferences.first()
        val box = GeoMath.boundingBox(location.lat, location.lon, prefs.radiusKm.toDouble())
        val count = container.fuelDao.getStationsWithPricesInBounds(
            minLat = box.minLat,
            maxLat = box.maxLat,
            minLon = box.minLon,
            maxLon = box.maxLon,
            fuelCategory = prefs.activeFuel.name
        ).distinctBy { it.idImpianto }.size
        return carContext.resources.getQuantityString(R.plurals.stations_count, count, count)
    }

    // The header that replaces these two calls needs a newer host than the app asks for.
    @Suppress("DEPRECATION")
    override fun onGetTemplate(): Template {
        val message = result
        val builder = MessageTemplate.Builder(message ?: carContext.getString(R.string.location_searching))
            .setTitle(carContext.getString(R.string.app_name))
            .setHeaderAction(Action.APP_ICON)
        if (message == null) return builder.setLoading(true).build()
        return builder.addAction(
            Action.Builder()
                .setTitle(carContext.getString(R.string.action_retry))
                .setOnClickListener {
                    locate()
                    invalidate()
                }
                .build()
        ).build()
    }
}
