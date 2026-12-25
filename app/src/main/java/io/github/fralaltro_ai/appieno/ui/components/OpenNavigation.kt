package io.github.fralaltro_ai.appieno.ui.components

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import io.github.fralaltro_ai.appieno.domain.util.NavigationUriBuilder

private const val GOOGLE_MAPS_PACKAGE = "com.google.android.apps.maps"

/**
 * Opens directions in the preferred app, or in Google Maps when none is set; then in any app that
 * handles `geo:`, then in the browser.
 * Google Maps looks up [address] when there is one; the other apps, often offline, get the coordinates.
 * Returns false when nothing on the device can open them.
 */
fun Context.openNavigation(
    lat: Double,
    lon: Double,
    label: String,
    preferredPackage: String?,
    address: String?
): Boolean {
    val directions = Uri.parse(NavigationUriBuilder.buildGoogleDirectionsUrl(lat, lon, address))
    val geo = Uri.parse(NavigationUriBuilder.buildGeoUriString(lat, lon, label))
    val attempts = buildList {
        if (preferredPackage.isNullOrBlank()) {
            // With geo: Google Maps would only show a pin, not the route.
            add(directions to GOOGLE_MAPS_PACKAGE)
        } else {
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
