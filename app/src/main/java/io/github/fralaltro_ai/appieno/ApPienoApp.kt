package io.github.fralaltro_ai.appieno

import android.app.Application
import android.os.Build
import io.github.fralaltro_ai.appieno.ui.applyThemeMode
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.conscrypt.Conscrypt
import java.security.Security

class ApPienoApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        // The route server only accepts TLS 1.3, which Android supports by itself from version 10.
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            Security.insertProviderAt(Conscrypt.newProvider(), 1)
        }
        container = AppContainer(this)
        // shortcut: one small blocking read, because the first window needs the theme before it is drawn.
        val prefs = runBlocking { container.preferencesRepository.preferences.first() }
        applyThemeMode(prefs.themeMode)
    }
}
