package io.github.prezzopieno

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import io.github.prezzopieno.ui.navigation.PrezzoPienoNavHost
import io.github.prezzopieno.ui.theme.PrezzoPienoTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val appContainer = (application as PrezzoPienoApp).container
        setContent {
            PrezzoPienoTheme {
                PrezzoPienoNavHost(container = appContainer)
            }
        }
    }
}
