package io.github.fralaltro_ai.appieno.ui.auto

import android.annotation.SuppressLint
import android.content.Intent
import android.content.pm.ApplicationInfo
import androidx.car.app.CarAppService
import androidx.car.app.Screen
import androidx.car.app.Session
import androidx.car.app.validation.HostValidator
import io.github.fralaltro_ai.appieno.ApPienoApp

/** Entry point of Android Auto. The only part of the app, with the launcher, that others can open. */
class ApPienoCarAppService : CarAppService() {

    /** Any host is fine for the desktop simulator, but a release only answers to the official ones. */
    @SuppressLint("PrivateResource") // The documentation of the library asks for this very list.
    override fun createHostValidator(): HostValidator =
        if (applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0) {
            HostValidator.ALLOW_ALL_HOSTS_VALIDATOR
        } else {
            HostValidator.Builder(applicationContext)
                .addAllowedHosts(androidx.car.app.R.array.hosts_allowlist_sample)
                .build()
        }

    override fun onCreateSession(): Session = object : Session() {
        override fun onCreateScreen(intent: Intent): Screen =
            LocationProbeScreen(carContext, (application as ApPienoApp).container)
    }
}
