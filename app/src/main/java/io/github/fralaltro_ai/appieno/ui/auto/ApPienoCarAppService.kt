package io.github.fralaltro_ai.appieno.ui.auto

import android.annotation.SuppressLint
import android.content.Intent
import android.content.pm.ApplicationInfo
import androidx.car.app.CarAppService
import androidx.car.app.Screen
import androidx.car.app.Session
import androidx.car.app.validation.HostValidator
import io.github.fralaltro_ai.appieno.ApPienoApp

/** Entry point for Android Auto. Only this service and the launcher activity are exported. */
class ApPienoCarAppService : CarAppService() {

    /** Accepts any host on debug builds (e.g. Desktop Head Unit) and only official hosts on release. */
    @SuppressLint("PrivateResource") // Recommended by the Car App Library documentation.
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
            NearbyStationsScreen(carContext, (application as ApPienoApp).container)
    }
}
