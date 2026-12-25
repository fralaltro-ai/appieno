package io.github.fralaltro_ai.appieno.ui.components

import android.content.Context
import android.content.res.Resources
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.res.stringResource
import io.github.fralaltro_ai.appieno.R
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/** Locale of the visible translation, so numbers and dates always match the words around them. */
@Composable
fun appLocale(): Locale {
    val tag = stringResource(R.string.format_locale)
    return remember(tag) { Locale.forLanguageTag(tag) }
}

val Context.appLocale: Locale
    get() = Locale.forLanguageTag(getString(R.string.format_locale))

object Formatters {
    private const val NBSP = '\u00A0'
    private val ITALY = ZoneId.of("Europe/Rome")

    fun price(price: Double, locale: Locale): String = String.format(locale, "%.3f", price)

    fun euro(amount: Double, locale: Locale): String = String.format(locale, "%.2f", amount) + NBSP + "€"

    fun distanceKm(km: Double, locale: Locale): String =
        if (km < 0.995) "${(km * 100).roundToInt() * 10}${NBSP}m"
        else String.format(locale, "%.1f", km) + NBSP + "km"

    fun delta(delta: Double, locale: Locale): String {
        val sign = if (delta > 0.0005) "+" else if (delta < -0.0005) "−" else ""
        return sign + String.format(locale, "%.3f", abs(delta)) + NBSP + "€"
    }

    /** Localizes the ISO date of the MIMIT extraction; anything else is shown as received. */
    fun date(isoDate: String, locale: Locale): String =
        runCatching {
            LocalDate.parse(isoDate).format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale))
        }.getOrDefault(isoDate)

    fun dateTime(millis: Long, locale: Locale): String =
        DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT)
            .withLocale(locale)
            .withZone(ITALY)
            .format(Instant.ofEpochMilli(millis))

    /** Calendar days since the price was reported, or null when the date is unknown. */
    fun daysAgo(updatedAtMillis: Long, nowMillis: Long): Int? {
        if (updatedAtMillis <= 0L) return null
        fun day(millis: Long) = Instant.ofEpochMilli(millis).atZone(ITALY).toLocalDate()
        return ChronoUnit.DAYS.between(day(updatedAtMillis), day(nowMillis)).toInt().coerceAtLeast(0)
    }
}

fun Resources.priceAge(updatedAtMillis: Long, nowMillis: Long = System.currentTimeMillis()): String =
    when (val days = Formatters.daysAgo(updatedAtMillis, nowMillis)) {
        null -> getString(R.string.age_unknown)
        0 -> getString(R.string.age_today)
        1 -> getString(R.string.age_yesterday)
        else -> getQuantityString(R.plurals.age_days, days, days)
    }
