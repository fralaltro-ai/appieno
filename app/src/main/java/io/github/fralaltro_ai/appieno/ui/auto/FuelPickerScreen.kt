package io.github.fralaltro_ai.appieno.ui.auto

import androidx.car.app.CarContext
import androidx.car.app.Screen
import androidx.car.app.model.Action
import androidx.car.app.model.ItemList
import androidx.car.app.model.ListTemplate
import androidx.car.app.model.Row
import androidx.car.app.model.Template
import androidx.lifecycle.lifecycleScope
import io.github.fralaltro_ai.appieno.AppContainer
import io.github.fralaltro_ai.appieno.R
import io.github.fralaltro_ai.appieno.domain.model.FuelCategory
import io.github.fralaltro_ai.appieno.ui.components.labelRes
import kotlinx.coroutines.launch

private val AUTO_FUEL_OPTIONS = listOf(
    FuelCategory.BENZINA,
    FuelCategory.GASOLIO,
    FuelCategory.GPL,
    FuelCategory.METANO
)

/** Lets the driver pick the active fuel category on Android Auto. */
class FuelPickerScreen(
    carContext: CarContext,
    private val container: AppContainer
) : Screen(carContext) {

    private var saving = false

    @Suppress("DEPRECATION")
    override fun onGetTemplate(): Template {
        val listBuilder = ItemList.Builder()
        for (fuel in AUTO_FUEL_OPTIONS) {
            listBuilder.addItem(
                Row.Builder()
                    .setTitle(carContext.getString(fuel.labelRes))
                    .setOnClickListener { selectFuel(fuel) }
                    .build()
            )
        }
        return ListTemplate.Builder()
            .setTitle(carContext.getString(R.string.auto_fuel_picker_title))
            .setHeaderAction(Action.BACK)
            .setSingleList(listBuilder.build())
            .build()
    }

    private fun selectFuel(fuel: FuelCategory) {
        if (saving) return
        saving = true
        lifecycleScope.launch {
            container.preferencesRepository.setActiveFuel(fuel)
            screenManager.pop()
        }
    }
}
