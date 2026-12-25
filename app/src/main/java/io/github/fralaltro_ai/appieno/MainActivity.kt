package io.github.fralaltro_ai.appieno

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
        val appContainer = (application as ApPienoApp).container
        setContent {
            ApPienoTheme {
                ApPienoNavHost(container = appContainer)
            }
        }
    }
}
