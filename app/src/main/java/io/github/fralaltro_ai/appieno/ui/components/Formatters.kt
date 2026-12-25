package io.github.fralaltro_ai.appieno.ui.components

import io.github.fralaltro_ai.appieno.domain.model.PriceTier
import java.util.Locale
import kotlin.math.abs

object Formatters {
    private val ITALY_LOCALE = Locale.ITALY

    fun formatPricePlain(price: Double): String =
        String.format(ITALY_LOCALE, "%.3f", price)

    fun formatEuro(amount: Double): String =
        String.format(ITALY_LOCALE, "%.2f €", amount)

    fun formatDistanceKm(distanceKm: Double): String =
        if (distanceKm < 1.0) {
            String.format(ITALY_LOCALE, "%d m", (distanceKm * 1000.0).toInt())
        } else {
            String.format(ITALY_LOCALE, "%.1f km", distanceKm)
        }

    fun formatDelta(delta: Double): String {
        val sign = if (delta > 0.0005) "+" else if (delta < -0.0005) "-" else ""
        return "$sign${String.format(ITALY_LOCALE, "%.3f €", abs(delta))}"
    }

    fun formatFreshness(updatedAtMillis: Long, nowMillis: Long = System.currentTimeMillis()): String {
        if (updatedAtMillis <= 0L) return "Data N/D"
        val diffDays = ((nowMillis - updatedAtMillis) / (24L * 60L * 60L * 1000L)).coerceAtLeast(0L)
        return when {
            diffDays == 0L -> "Oggi"
            diffDays == 1L -> "Ieri"
            diffDays <= 5L -> "${diffDays}g fa"
            else -> ">5g fa"
        }
    }

    fun tierLabel(tier: PriceTier): String = when (tier) {
        PriceTier.CHEAP -> "Basso"
        PriceTier.MEDIUM -> "Medio"
        PriceTier.EXPENSIVE -> "Alto"
    }
}
