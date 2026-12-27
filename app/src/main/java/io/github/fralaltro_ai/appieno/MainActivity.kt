package io.github.fralaltro_ai.appieno

import android.os.Build
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import io.github.fralaltro_ai.appieno.ui.navigation.ApPienoNavHost
import io.github.fralaltro_ai.appieno.ui.theme.ApPienoTheme

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // The app bar is behind the system buttons and already gives them contrast.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) window.isNavigationBarContrastEnforced = false
        val appContainer = (application as ApPienoApp).container
        setContent {
            ApPienoTheme {
                ApPienoNavHost(container = appContainer)
            }
        }
    }
}
