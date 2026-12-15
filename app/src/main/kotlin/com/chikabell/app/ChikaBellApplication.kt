package com.chikabell.app

import android.app.Application
import com.chikabell.app.geofence.GeofenceRestoreScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.distinctUntilChanged
import com.chikabell.app.geofence.periodBoundaries
import com.chikabell.app.geofence.enqueuePeriodBoundary

class ChikaBellApplication : Application() {
    val applicationScope = CoroutineScope(SupervisorJob())

    val container: AppContainer by lazy {
        AppContainer(this)
    }

    override fun onCreate() {
        super.onCreate()
        GeofenceRestoreScheduler.ensurePeriodicHealthCheck(this)
        applicationScope.launch(Dispatchers.IO) {
            container.locationRepository.observeLocations().map(::periodBoundaries).distinctUntilChanged().collect { times ->
                val now = System.currentTimeMillis()
                times.forEach { enqueuePeriodBoundary(this@ChikaBellApplication, it, now) }
            }
        }
        applicationScope.launch(Dispatchers.IO) {
            container.activityRecognitionRegistrar.registerIfAllowed()
        }
    }
}
