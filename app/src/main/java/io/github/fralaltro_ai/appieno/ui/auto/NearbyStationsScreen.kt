package io.github.fralaltro_ai.appieno.ui.auto

import android.text.SpannableString
import android.text.Spanned
import androidx.car.app.CarContext
import androidx.car.app.Screen
import androidx.car.app.constraints.ConstraintManager
import androidx.car.app.model.Action
import androidx.car.app.model.ActionStrip
import androidx.car.app.model.CarLocation
import androidx.car.app.model.Distance
import androidx.car.app.model.DistanceSpan
import androidx.car.app.model.ItemList
import androidx.car.app.model.ListTemplate
import androidx.car.app.model.MessageTemplate
import androidx.car.app.model.Metadata
import androidx.car.app.model.Place
import androidx.car.app.model.PlaceListMapTemplate
import androidx.car.app.model.PlaceMarker
import androidx.car.app.model.Row
import androidx.car.app.model.Template
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.lifecycleScope
import io.github.fralaltro_ai.appieno.AppContainer
import io.github.fralaltro_ai.appieno.R
import io.github.fralaltro_ai.appieno.data.location.LocationOutcome
import io.github.fralaltro_ai.appieno.data.location.UserLocation
import io.github.fralaltro_ai.appieno.domain.model.FuelCategory
import io.github.fralaltro_ai.appieno.domain.model.StationWithPrice
import io.github.fralaltro_ai.appieno.ui.components.Formatters
import io.github.fralaltro_ai.appieno.ui.components.appLocale
import io.github.fralaltro_ai.appieno.ui.components.displayName
import io.github.fralaltro_ai.appieno.ui.components.labelRes
import io.github.fralaltro_ai.appieno.ui.components.serviceLabelRes
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** Cars expect content within 10 seconds. */
private const val LOCATION_TIMEOUT_MS = 8_000L
private const val DEFAULT_MAX_ITEMS = 6

/** Main Android Auto screen listing nearby or favorite fuel stations. */
class NearbyStationsScreen(
    carContext: CarContext,
    private val container: AppContainer
) : Screen(carContext), DefaultLifecycleObserver {

    private var state: AutoStationsState = AutoStationsState.Loading
    private var favoritesMode: Boolean = false
    private var activeFuel: FuelCategory = FuelCategory.GPL
    private var loadJob: Job? = null

    init {
        lifecycle.addObserver(this)
    }

    override fun onStart(owner: LifecycleOwner) {
        reload()
    }

    override fun onStop(owner: LifecycleOwner) {
        loadJob?.cancel()
        loadJob = null
    }

    private fun reload() {
        loadJob?.cancel()
        state = AutoStationsState.Loading
        invalidate()

        val maxItems = resolveMaxItems()
        loadJob = lifecycleScope.launch {
            activeFuel = container.preferencesRepository.preferences.first().activeFuel
            val nextState = if (favoritesMode) {
                val loc = (container.locationProvider.getCurrentLocation(LOCATION_TIMEOUT_MS) as? LocationOutcome.Success)?.location
                AutoStationLoader.loadFavorites(container, loc, maxItems)
            } else {
                when (val outcome = container.locationProvider.getCurrentLocation(LOCATION_TIMEOUT_MS)) {
                    is LocationOutcome.Success -> AutoStationLoader.loadNearby(container, outcome.location, maxItems)
                    LocationOutcome.PermissionDenied -> AutoStationsState.PermissionDenied
                    LocationOutcome.ProviderDisabled -> AutoStationsState.ProviderDisabled
                    LocationOutcome.Unavailable -> AutoStationsState.Unavailable
                }
            }
            state = nextState
            invalidate()
        }
    }

    private fun resolveMaxItems(): Int = runCatching {
        carContext.getCarService(ConstraintManager::class.java)
            .getContentLimit(ConstraintManager.CONTENT_LIMIT_TYPE_PLACE_LIST)
    }.getOrDefault(DEFAULT_MAX_ITEMS).coerceAtLeast(1)

    private fun buildActionStrip(): ActionStrip {
        val fuelLabel = carContext.getString(activeFuel.labelRes)
        val toggleLabel = carContext.getString(
            if (favoritesMode) R.string.auto_nearby else R.string.favorites
        )
        return ActionStrip.Builder()
            .addAction(
                Action.Builder()
                    .setTitle(fuelLabel)
                    .setOnClickListener {
                        screenManager.push(FuelPickerScreen(carContext, container))
                    }
                    .build()
            )
            .addAction(
                Action.Builder()
                    .setTitle(toggleLabel)
                    .setOnClickListener {
                        favoritesMode = !favoritesMode
                        reload()
                    }
                    .build()
            )
            .build()
    }

    // Header replaces setTitle/setHeaderAction only on newer car API levels than minCarApiLevel = 5.
    @Suppress("DEPRECATION")
    override fun onGetTemplate(): Template {
        val appName = carContext.getString(R.string.app_name)
        return when (val current = state) {
            AutoStationsState.Loading -> {
                PlaceListMapTemplate.Builder()
                    .setTitle(appName)
                    .setHeaderAction(Action.APP_ICON)
                    .setLoading(true)
                    .build()
            }

            AutoStationsState.NoData -> messageTemplate(
                title = appName,
                message = carContext.getString(R.string.auto_no_data),
                includeFavoritesAction = false
            )

            AutoStationsState.PermissionDenied -> messageTemplate(
                title = appName,
                message = carContext.getString(R.string.location_denied),
                includeFavoritesAction = true
            )

            AutoStationsState.ProviderDisabled -> messageTemplate(
                title = appName,
                message = carContext.getString(R.string.location_disabled),
                includeFavoritesAction = true
            )

            AutoStationsState.Unavailable -> messageTemplate(
                title = appName,
                message = carContext.getString(R.string.location_unavailable),
                includeFavoritesAction = true
            )

            AutoStationsState.OutsideItaly -> messageTemplate(
                title = appName,
                message = carContext.getString(R.string.location_outside_italy),
                includeFavoritesAction = true
            )

            is AutoStationsState.Loaded -> loadedTemplate(current)
        }
    }

    @Suppress("DEPRECATION")
    private fun messageTemplate(
        title: String,
        message: String,
        includeFavoritesAction: Boolean
    ): MessageTemplate {
        val builder = MessageTemplate.Builder(message)
            .setTitle(title)
            .setHeaderAction(Action.APP_ICON)
            .addAction(
                Action.Builder()
                    .setTitle(carContext.getString(R.string.action_retry))
                    .setOnClickListener { reload() }
                    .build()
            )
        if (includeFavoritesAction && !favoritesMode) {
            builder.addAction(
                Action.Builder()
                    .setTitle(carContext.getString(R.string.favorites))
                    .setOnClickListener {
                        favoritesMode = true
                        reload()
                    }
                    .build()
            )
        }
        return builder.build()
    }

    @Suppress("DEPRECATION")
    private fun loadedTemplate(loaded: AutoStationsState.Loaded): Template {
        val fuelLabel = carContext.getString(loaded.prefs.activeFuel.labelRes)
        val title = when {
            loaded.favoritesOnly -> "${carContext.getString(R.string.favorites)} • $fuelLabel"
            loaded.gplSelfFallbackActive -> "$fuelLabel • ${carContext.getString(R.string.service_attended)}"
            else -> fuelLabel
        }
        val actionStrip = buildActionStrip()

        if (loaded.items.isEmpty()) {
            val emptyMessage = carContext.getString(
                if (loaded.favoritesOnly) R.string.auto_no_favorites else R.string.auto_no_stations
            )
            return MessageTemplate.Builder(emptyMessage)
                .setTitle(title)
                .setHeaderAction(Action.APP_ICON)
                .setActionStrip(actionStrip)
                .addAction(
                    Action.Builder()
                        .setTitle(carContext.getString(R.string.action_retry))
                        .setOnClickListener { reload() }
                        .build()
                )
                .build()
        }

        val anchor = loaded.centerLocation
        val useMapTemplate = anchor != null && loaded.items.all { it.distanceKm != null }
        val itemListBuilder = ItemList.Builder()
        for (item in loaded.items) {
            itemListBuilder.addItem(buildStationRow(item, loaded.extractionDate, includeDistanceSpan = useMapTemplate))
        }
        val itemList = itemListBuilder.build()

        return if (useMapTemplate) {
            PlaceListMapTemplate.Builder()
                .setTitle(title)
                .setHeaderAction(Action.APP_ICON)
                .setActionStrip(actionStrip)
                .setAnchor(Place.Builder(CarLocation.create(anchor.lat, anchor.lon)).build())
                .setCurrentLocationEnabled(container.locationProvider.hasLocationPermission())
                .setItemList(itemList)
                .build()
        } else {
            ListTemplate.Builder()
                .setTitle(title)
                .setHeaderAction(Action.APP_ICON)
                .setActionStrip(actionStrip)
                .setSingleList(itemList)
                .build()
        }
    }

    private fun buildStationRow(
        item: StationWithPrice,
        extractionDate: String?,
        includeDistanceSpan: Boolean
    ): Row {
        val locale = carContext.appLocale
        val priceText = "${Formatters.price(item.selectedPrice.price, locale)} €"
        val stationName = item.station.displayName(carContext)
        val serviceLabel = carContext.getString(serviceLabelRes(item.selectedPrice.isSelf))

        val detailLine: CharSequence = if (includeDistanceSpan && item.distanceKm != null) {
            val (value, unit) = distanceSpec(item.distanceKm)
            val distance = Distance.create(value, unit)
            val suffix = " • $serviceLabel • ${item.station.comune}"
            // Car App requires a placeholder token covered by DistanceSpan.
            val placeholder = "0"
            SpannableString("$placeholder$suffix").apply {
                setSpan(DistanceSpan.create(distance), 0, placeholder.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
        } else {
            "$serviceLabel • ${item.station.comune}"
        }

        val rowBuilder = Row.Builder()
            .setTitle("$priceText • $stationName")
            .addText(detailLine)
            .setBrowsable(true)
            .setOnClickListener {
                screenManager.push(StationDetailCarScreen(carContext, container, item, extractionDate))
            }

        if (includeDistanceSpan) {
            rowBuilder.setMetadata(
                Metadata.Builder()
                    .setPlace(
                        Place.Builder(CarLocation.create(item.station.lat, item.station.lon))
                            .setMarker(PlaceMarker.Builder().build())
                            .build()
                    )
                    .build()
            )
        }
        return rowBuilder.build()
    }
}
