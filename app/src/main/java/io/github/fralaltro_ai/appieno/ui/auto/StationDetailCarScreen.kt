package io.github.fralaltro_ai.appieno.ui.auto

import android.content.Intent
import android.net.Uri
import androidx.car.app.CarContext
import androidx.car.app.CarToast
import androidx.car.app.HostException
import androidx.car.app.Screen
import androidx.car.app.model.Action
import androidx.car.app.model.Pane
import androidx.car.app.model.PaneTemplate
import androidx.car.app.model.Row
import androidx.car.app.model.Template
import androidx.lifecycle.lifecycleScope
import io.github.fralaltro_ai.appieno.AppContainer
import io.github.fralaltro_ai.appieno.R
import io.github.fralaltro_ai.appieno.data.local.FavoriteEntity
import io.github.fralaltro_ai.appieno.domain.model.StationWithPrice
import io.github.fralaltro_ai.appieno.ui.components.Formatters
import io.github.fralaltro_ai.appieno.ui.components.appLocale
import io.github.fralaltro_ai.appieno.ui.components.displayName
import io.github.fralaltro_ai.appieno.ui.components.labelRes
import io.github.fralaltro_ai.appieno.ui.components.priceAge
import io.github.fralaltro_ai.appieno.ui.components.serviceLabelRes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Detail screen for a single station on Android Auto with navigation and favorite toggle. */
class StationDetailCarScreen(
    carContext: CarContext,
    private val container: AppContainer,
    private val item: StationWithPrice,
    private val extractionDate: String?,
    private val badge: AutoStationBadge? = null
) : Screen(carContext) {

    private var isFavorite: Boolean = item.isFavorite
    private var updatingFavorite: Boolean = false

    @Suppress("DEPRECATION")
    override fun onGetTemplate(): Template {
        val locale = carContext.appLocale
        val stationName = formatAutoLabel(item.station.displayName(carContext), locale)
        val fuelLabel = carContext.getString(item.selectedPrice.fuelCategory.labelRes)
        val serviceLabel = carContext.getString(serviceLabelRes(item.selectedPrice.isSelf))
        val priceSummary = "${Formatters.price(item.selectedPrice.price, locale)} €/L • $fuelLabel • $serviceLabel"
        val priceAge = carContext.resources.priceAge(item.selectedPrice.updatedAtMillis)
        val priceSubtitle = if (badge != null) {
            "$priceAge • ${carContext.getString(badge.labelRes)}"
        } else {
            priceAge
        }

        val comune = formatAutoLabel(item.station.comune, locale)
        val addressLine = formatAutoLabel(item.station.indirizzo.ifBlank { item.station.comune }, locale)
        val locationDetails = buildString {
            append(comune)
            if (item.station.provincia.isNotBlank()) {
                append(" (").append(item.station.provincia).append(")")
            }
            item.distanceKm?.let {
                append(" • ").append(Formatters.distanceKm(it, locale))
            }
        }

        val noticeText = if (extractionDate == null) {
            carContext.getString(R.string.data_notice_undated)
        } else {
            carContext.getString(R.string.data_notice, Formatters.date(extractionDate, locale))
        }

        val pane = Pane.Builder()
            .addRow(
                Row.Builder()
                    .setTitle(priceSummary)
                    .addText(priceSubtitle)
                    .build()
            )
            .addRow(
                Row.Builder()
                    .setTitle(addressLine)
                    .addText(locationDetails)
                    .build()
            )
            .addRow(
                Row.Builder()
                    .setTitle(noticeText)
                    .build()
            )
            .addAction(
                Action.Builder()
                    .setTitle(carContext.getString(R.string.directions))
                    .setFlags(Action.FLAG_PRIMARY)
                    .setOnClickListener { startNavigation(stationName) }
                    .build()
            )
            .addAction(
                Action.Builder()
                    .setTitle(
                        carContext.getString(
                            if (isFavorite) R.string.favorite_remove else R.string.favorite_add
                        )
                    )
                    .setOnClickListener { toggleFavorite() }
                    .build()
            )
            .build()

        return PaneTemplate.Builder(pane)
            .setTitle(stationName)
            .setHeaderAction(Action.BACK)
            .build()
    }

    private fun startNavigation(label: String) {
        val uri = Uri.parse(buildNavigationGeoUri(item.station, label))
        val intent = Intent(CarContext.ACTION_NAVIGATE, uri)
        try {
            carContext.startCarApp(intent)
        } catch (_: HostException) {
            CarToast.makeText(
                carContext,
                carContext.getString(R.string.auto_navigation_unavailable),
                CarToast.LENGTH_SHORT
            ).show()
        }
    }

    private fun toggleFavorite() {
        if (updatingFavorite) return
        updatingFavorite = true
        val targetFavorite = !isFavorite
        lifecycleScope.launch {
            withContext(Dispatchers.IO) {
                if (targetFavorite) {
                    container.fuelDao.addFavorite(FavoriteEntity(item.station.idImpianto, System.currentTimeMillis()))
                } else {
                    container.fuelDao.removeFavorite(item.station.idImpianto)
                }
            }
            isFavorite = targetFavorite
            updatingFavorite = false
            invalidate()
        }
    }
}
