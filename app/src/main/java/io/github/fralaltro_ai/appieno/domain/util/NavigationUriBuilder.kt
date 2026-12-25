package io.github.fralaltro_ai.appieno.domain.util

import io.github.fralaltro_ai.appieno.domain.model.Station
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.Locale

object NavigationUriBuilder {
    private val INVALID_LABEL_CHARS = Regex("""[^\p{L}\p{N} -]""")
    private val MULTI_SPACE = Regex("""\s+""")
    /** What follows the first postcode only repeats it: "VIA ROMA 11 37050, BELFIORE (VR) 11 37050". */
    private val POSTCODE_AND_REST = Regex("""[\s,-]*\b(\d{5})\b.*$""")
    private val STREET_WITH_NUMBER = Regex(
        """^(via|viale|v\.?le|corso|c\.?so|piazz\p{L}*|p\.?z{1,2}a|largo|vicolo|strada|lungo\p{L}*)\b.*""" +
            """[\s,]\d{1,4}\s*([/-]?\s*\p{L}{1,3}|/\d{1,3})?$""",
        RegexOption.IGNORE_CASE
    )
    /** Road numbers and kilometre marks look like house numbers, but map services rarely find them. */
    private val ROAD_NUMBER = Regex(
        """\bk\.?\s?m\b|\d\+\d|\bs\.?\s?[spr]\.?\s?\d|\b(statale|provinciale|regionale)\s+(n\.?\s*)?\d""",
        RegexOption.IGNORE_CASE
    )
    private val NO_NUMBER = Regex("""(?<![\p{L}.])s\.?\s?n\.?\s?c?\.?$""", RegexOption.IGNORE_CASE)

    fun sanitizeLabel(label: String): String =
        label
            .replace(INVALID_LABEL_CHARS, " ")
            .replace(MULTI_SPACE, " ")
            .trim()
            .take(40)
            .trim()

    fun buildGeoUriString(lat: Double, lon: Double, label: String): String {
        val latStr = formatCoord(lat)
        val lonStr = formatCoord(lon)
        val cleaned = sanitizeLabel(label)
        return if (cleaned.isNotEmpty()) {
            val encoded = URLEncoder.encode(cleaned, StandardCharsets.UTF_8.name())
                .replace("+", "%20")
            "geo:$latStr,$lonStr?q=$latStr,$lonStr($encoded)"
        } else {
            "geo:$latStr,$lonStr?q=$latStr,$lonStr"
        }
    }

    /**
     * The address in a form that Google Maps can look up, or null when it has no street and house
     * number: kilometre marks, motorways and bare place names are often not found.
     */
    fun postalAddress(station: Station): String? {
        val postcode = POSTCODE_AND_REST.find(station.indirizzo)
        val street = station.indirizzo
            .removeRange(postcode?.range ?: IntRange.EMPTY)
            .replace(MULTI_SPACE, " ")
            .trim(' ', ',', '-')
        val isReliable = !station.isHighway && station.comune.isNotBlank() &&
            STREET_WITH_NUMBER.matches(street) &&
            !ROAD_NUMBER.containsMatchIn(street) && !NO_NUMBER.containsMatchIn(street)
        if (!isReliable) return null
        val town = listOfNotNull(postcode?.groupValues?.get(1), station.comune, station.provincia)
            .filter { it.isNotBlank() }
            .joinToString(" ")
        return "$street, $town"
    }

    /**
     * Cross-platform Maps URL (no API key). Omitting `dir_action=navigate` is what makes
     * Google Maps show the route preview instead of starting turn-by-turn navigation.
     */
    fun buildGoogleDirectionsUrl(lat: Double, lon: Double, address: String? = null): String {
        val destination = address ?: "${formatCoord(lat)},${formatCoord(lon)}"
        return "https://www.google.com/maps/dir/?api=1" +
            "&destination=${URLEncoder.encode(destination, StandardCharsets.UTF_8.name())}&travelmode=driving"
    }

    private fun formatCoord(value: Double): String =
        String.format(Locale.US, "%.6f", value)
}
