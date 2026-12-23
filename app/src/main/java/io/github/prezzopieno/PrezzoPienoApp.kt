package io.github.prezzopieno

import android.app.Application

class PrezzoPienoApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
