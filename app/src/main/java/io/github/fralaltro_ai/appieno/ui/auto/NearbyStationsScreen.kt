package io.github.fralaltro_ai.appieno.ui.auto

import android.text.SpannableString
import android.text.Spanned
import androidx.car.app.CarContext
import androidx.car.app.Screen
import androidx.car.app.constraints.ConstraintManager
import androidx.car.app.model.Action
import androidx.car.app.model.ActionStrip
import androidx.car.app.model.CarColor
import androidx.car.app.model.CarIcon
import androidx.car.app.model.ForegroundCarColorSpan
import androidx.car.app.model.ItemList
import androidx.car.app.model.ListTemplate
import androidx.car.app.model.MessageTemplate
import androidx.car.app.model.Row
import androidx.car.app.model.Template
import androidx.core.graphics.drawable.IconCompat
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.lifecycleScope
import io.github.fralaltro_ai.appieno.AppContainer
import io.github.fralaltro_ai.appieno.R
import io.github.fralaltro_ai.appieno.data.location.LocationOutcome
import io.github.fralaltro_ai.appieno.domain.model.FuelCategory
import io.github.fralaltro_ai.appieno.domain.model.SortMode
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

/** Main Android Auto screen listing nearby or favorite fuel stations in a pure ListTemplate. */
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
        // A message stays on screen while retrying: going through the loading template would use up
        // the five templates the host allows, while the same message again is a free refresh.
        if (state is AutoStationsState.Loaded) {
            state = AutoStationsState.Loading
            invalidate()
        }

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
            .getContentLimit(ConstraintManager.CONTENT_LIMIT_TYPE_LIST)
    }.getOrDefault(DEFAULT_MAX_ITEMS).coerceAtLeast(1)

    // ListTemplate allows a single action with a title in the strip, so the options are an icon.
    private fun buildActionStrip(): ActionStrip =
        ActionStrip.Builder()
            .addAction(
                Action.Builder()
                    .setTitle(carContext.getString(activeFuel.labelRes))
                    .setOnClickListener {
                        screenManager.push(FuelPickerScreen(carContext, container))
                    }
                    .build()
            )
            .addAction(
                Action.Builder()
                    .setIcon(
                        CarIcon.Builder(IconCompat.createWithResource(carContext, R.drawable.ic_filters))
                            .setTint(CarColor.DEFAULT)
                            .build()
                    )
                    .setOnClickListener {
                        screenManager.push(
                            AutoOptionsScreen(carContext, container, favoritesMode) { selectedFavorites ->
                                favoritesMode = selectedFavorites
                            }
                        )
                    }
                    .build()
            )
            .build()

    // Header replaces setTitle/setHeaderAction only on newer car API levels than minCarApiLevel = 5.
    @Suppress("DEPRECATION")
    override fun onGetTemplate(): Template {
        val appName = carContext.getString(R.string.app_name)
        return when (val current = state) {
            AutoStationsState.Loading -> {
                ListTemplate.Builder()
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
            else -> "$fuelLabel • ${carContext.getString(loaded.prefs.sortMode.labelRes)}"
        }

        // The empty case is a list too: after a pop the host refuses a different template type.
        val itemListBuilder = ItemList.Builder().setNoItemsMessage(
            carContext.getString(
                if (loaded.favoritesOnly) R.string.auto_no_favorites else R.string.auto_no_stations
            )
        )
        loaded.items.forEach { item ->
            itemListBuilder.addItem(
                buildStationRow(
                    item = item,
                    extractionDate = loaded.extractionDate,
                    sortMode = loaded.prefs.sortMode,
                    badge = loaded.badges[item.station.idImpianto]
                )
            )
        }

        return ListTemplate.Builder()
            .setTitle(title)
            .setHeaderAction(Action.APP_ICON)
            .setActionStrip(buildActionStrip())
            .setSingleList(itemListBuilder.build())
            .build()
    }

    private fun buildStationRow(
        item: StationWithPrice,
        extractionDate: String?,
        sortMode: SortMode,
        badge: AutoStationBadge?
    ): Row {
        val locale = carContext.appLocale
        val priceText = "${Formatters.price(item.selectedPrice.price, locale)} €"
        val stationName = formatAutoLabel(item.station.displayName(carContext), locale)
        val comune = formatAutoLabel(item.station.comune, locale)
        val serviceLabel = carContext.getString(serviceLabelRes(item.selectedPrice.isSelf))

        // The badge comes first, so that it survives when the host cuts a long line.
        val badgeText = badge?.let { carContext.getString(it.labelRes) }
        val fullText = listOfNotNull(
            badgeText,
            item.distanceKm?.let { Formatters.distanceKm(it, locale) },
            serviceLabel,
            comune.ifBlank { null }
        ).joinToString(" • ")

        val color = badge?.let(::badgeColor)
        val detailLine: CharSequence = if (badgeText != null && color != null) {
            SpannableString(fullText).apply {
                setSpan(
                    ForegroundCarColorSpan.create(color),
                    0,
                    badgeText.length,
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                )
            }
        } else {
            fullText
        }

        val rowBuilder = Row.Builder()
            // Android Auto forbids ForegroundCarColorSpan inside row titles.
            .setTitle("$priceText • $stationName")
            .addText(detailLine)
            .setBrowsable(true)
            .setOnClickListener {
                screenManager.push(StationDetailCarScreen(carContext, container, item, extractionDate, badge))
            }

        if (sortMode == SortMode.CONVENIENCE_ASC && item.estimatedTotalCost != null) {
            rowBuilder.addText(
                carContext.getString(
                    R.string.station_total_cost,
                    Formatters.euro(item.estimatedTotalCost, locale)
                )
            )
        }
        return rowBuilder.build()
    }

    private fun badgeColor(badge: AutoStationBadge): CarColor? = when (badge) {
        AutoStationBadge.BEST,
        AutoStationBadge.CHEAPEST,
        AutoStationBadge.BEST_VALUE,
        AutoStationBadge.TIER_LOW -> CarColor.GREEN
        AutoStationBadge.CLOSEST -> CarColor.BLUE
        AutoStationBadge.TIER_HIGH -> CarColor.RED
        AutoStationBadge.TIER_MEDIUM -> null
    }
}
