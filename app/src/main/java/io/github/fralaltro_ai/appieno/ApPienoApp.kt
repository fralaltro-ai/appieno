package io.github.fralaltro_ai.appieno

import android.app.Application

class ApPienoApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
