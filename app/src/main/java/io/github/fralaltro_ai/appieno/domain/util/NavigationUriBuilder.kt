package io.github.fralaltro_ai.appieno.domain.util

import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.Locale

object NavigationUriBuilder {
    private val INVALID_LABEL_CHARS = Regex("""[^\p{L}\p{N} -]""")
    private val MULTI_SPACE = Regex("""\s+""")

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

    fun buildGoogleNavigationUriString(lat: Double, lon: Double): String {
        val latStr = formatCoord(lat)
        val lonStr = formatCoord(lon)
        return "google.navigation:q=$latStr,$lonStr"
    }

    private fun formatCoord(value: Double): String =
        String.format(Locale.US, "%.6f", value)
}
