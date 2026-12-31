package io.github.fralaltro_ai.appieno.ui.auto

import androidx.car.app.CarContext
import androidx.car.app.Screen
import androidx.car.app.constraints.ConstraintManager
import androidx.car.app.model.Action
import androidx.car.app.model.ItemList
import androidx.car.app.model.ListTemplate
import androidx.car.app.model.Row
import androidx.car.app.model.Template
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.lifecycleScope
import io.github.fralaltro_ai.appieno.AppContainer
import io.github.fralaltro_ai.appieno.R
import io.github.fralaltro_ai.appieno.domain.model.FuelCategory
import io.github.fralaltro_ai.appieno.domain.model.ServiceFilter
import io.github.fralaltro_ai.appieno.domain.model.SortMode
import io.github.fralaltro_ai.appieno.domain.model.UserPreferences
import io.github.fralaltro_ai.appieno.ui.components.labelRes
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

private const val DEFAULT_OPTIONS_MAX_ITEMS = 6

/** Quick sort, favorites, service, and radius controls for Android Auto. */
class AutoOptionsScreen(
    carContext: CarContext,
    private val container: AppContainer,
    private val favoritesMode: Boolean,
    private val onSelectFavoritesMode: (Boolean) -> Unit
) : Screen(carContext), DefaultLifecycleObserver {

    private var prefs: UserPreferences? = null
    private var saving = false

    init {
        lifecycle.addObserver(this)
    }

    override fun onStart(owner: LifecycleOwner) {
        lifecycleScope.launch {
            prefs = container.preferencesRepository.preferences.first()
            invalidate()
        }
    }

    private fun resolveMaxItems(): Int = runCatching {
        carContext.getCarService(ConstraintManager::class.java)
            .getContentLimit(ConstraintManager.CONTENT_LIMIT_TYPE_LIST)
    }.getOrDefault(DEFAULT_OPTIONS_MAX_ITEMS).coerceAtLeast(1)

    @Suppress("DEPRECATION")
    override fun onGetTemplate(): Template {
        val current = prefs
        val title = carContext.getString(R.string.auto_options)
        if (current == null) {
            return ListTemplate.Builder()
                .setTitle(title)
                .setHeaderAction(Action.BACK)
                .setLoading(true)
                .build()
        }

        val maxItems = resolveMaxItems()
        val activeLabel = carContext.getString(R.string.auto_active)
        val rows = buildList {
            add(sortRow(R.string.sort_price, SortMode.PRICE_ASC, !favoritesMode && current.sortMode == SortMode.PRICE_ASC, activeLabel))
            add(sortRow(R.string.sort_distance, SortMode.DISTANCE_ASC, !favoritesMode && current.sortMode == SortMode.DISTANCE_ASC, activeLabel))
            add(sortRow(R.string.sort_convenience, SortMode.CONVENIENCE_ASC, !favoritesMode && current.sortMode == SortMode.CONVENIENCE_ASC, activeLabel))
            add(
                Row.Builder()
                    .setTitle(carContext.getString(R.string.favorites))
                    .apply { if (favoritesMode) addText(activeLabel) }
                    .setOnClickListener {
                        if (saving) return@setOnClickListener
                        saving = true
                        onSelectFavoritesMode(true)
                        screenManager.pop()
                    }
                    .build()
            )
            // Values go in the text: a changed row title counts as a new template, a changed text does not.
            val lpgAttendedOnly =
                current.activeFuel == FuelCategory.GPL && current.serviceFilter != ServiceFilter.ALL
            add(
                Row.Builder()
                    .setTitle(carContext.getString(R.string.service))
                    .addText(
                        carContext.getString(
                            if (lpgAttendedOnly) R.string.auto_gpl_served_only else current.serviceFilter.labelRes
                        )
                    )
                    .setOnClickListener { cycleService(current) }
                    .build()
            )
            add(
                Row.Builder()
                    .setTitle(carContext.getString(R.string.radius))
                    .addText(carContext.getString(R.string.distance_km, current.radiusKm))
                    .setOnClickListener { cycleRadius(current) }
                    .build()
            )
        }

        val itemListBuilder = ItemList.Builder()
        rows.take(maxItems).forEach(itemListBuilder::addItem)

        return ListTemplate.Builder()
            .setTitle(title)
            .setHeaderAction(Action.BACK)
            .setSingleList(itemListBuilder.build())
            .build()
    }

    private fun sortRow(titleRes: Int, mode: SortMode, active: Boolean, activeLabel: String): Row =
        Row.Builder()
            .setTitle(carContext.getString(titleRes))
            .apply { if (active) addText(activeLabel) }
            .setOnClickListener { selectSort(mode) }
            .build()

    private fun selectSort(mode: SortMode) {
        if (saving) return
        saving = true
        lifecycleScope.launch {
            container.preferencesRepository.setSortMode(mode)
            onSelectFavoritesMode(false)
            screenManager.pop()
        }
    }

    private fun cycleService(current: UserPreferences) {
        if (saving) return
        saving = true
        val next = nextServiceFilter(current.serviceFilter, current.activeFuel)
        lifecycleScope.launch {
            container.preferencesRepository.setServiceFilter(next)
            prefs = current.copy(serviceFilter = next)
            saving = false
            invalidate()
        }
    }

    private fun cycleRadius(current: UserPreferences) {
        if (saving) return
        saving = true
        val next = nextRadiusKm(current.radiusKm)
        lifecycleScope.launch {
            container.preferencesRepository.setRadiusKm(next)
            prefs = current.copy(radiusKm = next)
            saving = false
            invalidate()
        }
    }
}
