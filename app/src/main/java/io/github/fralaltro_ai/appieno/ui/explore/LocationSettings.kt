package io.github.fralaltro_ai.appieno.ui.explore

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings

/** The page of the phone settings that solves [issue]: the switch for location, or the permissions of the app. */
internal fun openLocationSettings(context: Context, issue: LocationIssue) {
    val intent = if (issue == LocationIssue.DISABLED) {
        Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)
    } else {
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
    }
    // Some devices do not have these pages.
    runCatching { context.startActivity(intent) }
}
