package io.github.fralaltro_ai.appieno.ui.components

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import io.github.fralaltro_ai.appieno.domain.util.NavigationUriBuilder

const val GOOGLE_MAPS_PACKAGE = "com.google.android.apps.maps"

/**
 * Opens directions in the preferred app, then in any app that handles `geo:`, then in the browser.
 * Returns false when nothing on the device can open them.
 */
fun Context.openNavigation(lat: Double, lon: Double, label: String, preferredPackage: String?): Boolean {
    val directions = Uri.parse(NavigationUriBuilder.buildGoogleDirectionsUrl(lat, lon))
    val geo = Uri.parse(NavigationUriBuilder.buildGeoUriString(lat, lon, label))
    val attempts = buildList {
        if (preferredPackage == GOOGLE_MAPS_PACKAGE) {
            add(directions to preferredPackage)
            add(directions to null)
        } else if (!preferredPackage.isNullOrBlank()) {
            add(geo to preferredPackage)
        }
        add(geo to null)
        add(directions to null)
    }
    return attempts.any { (uri, targetPackage) -> tryView(uri, targetPackage) }
}

// Launching and catching is reliable without declaring every map app in <queries>.
private fun Context.tryView(uri: Uri, targetPackage: String?): Boolean = try {
    startActivity(
        Intent(Intent.ACTION_VIEW, uri)
            .setPackage(targetPackage)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    )
    true
} catch (_: ActivityNotFoundException) {
    false
}
