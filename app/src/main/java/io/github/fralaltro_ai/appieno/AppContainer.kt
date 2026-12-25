package io.github.fralaltro_ai.appieno

import android.content.Context
import io.github.fralaltro_ai.appieno.data.local.FuelDatabase
import io.github.fralaltro_ai.appieno.data.location.DeviceLocationProvider
import io.github.fralaltro_ai.appieno.data.preferences.UserPreferencesRepository
import io.github.fralaltro_ai.appieno.data.remote.FuelSyncRepository
import io.github.fralaltro_ai.appieno.data.remote.LiveStationClient
import io.github.fralaltro_ai.appieno.data.remote.OsrmRouteClient
import io.github.fralaltro_ai.appieno.data.remote.PhotonGeocoder
import io.github.fralaltro_ai.appieno.domain.usecase.FilterStationsUseCase
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .build()

    val database: FuelDatabase = FuelDatabase.getInstance(appContext)
    val fuelDao = database.fuelDao()

    val syncRepository = FuelSyncRepository(appContext, database, okHttpClient)
    val liveStationClient = LiveStationClient(okHttpClient)
    val photonGeocoder = PhotonGeocoder(okHttpClient)
    val osrmRouteClient = OsrmRouteClient(okHttpClient)
    val locationProvider = DeviceLocationProvider(appContext)
    val preferencesRepository = UserPreferencesRepository(appContext)
    val filterStationsUseCase = FilterStationsUseCase()
}
