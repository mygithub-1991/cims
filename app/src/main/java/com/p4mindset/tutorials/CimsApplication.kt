package com.p4mindset.tutorials

import android.app.Application
import android.net.ConnectivityManager
import android.net.Network
import com.p4mindset.tutorials.api.RetrofitClient
import com.p4mindset.tutorials.sync.AutoSyncManager
import dagger.hilt.android.HiltAndroidApp

/**
 * Application class for CIMS (Coaching Institute Management System)
 *
 * Annotated with @HiltAndroidApp to enable Hilt dependency injection
 * This triggers Hilt's code generation and creates the application-level dependency container
 */
@HiltAndroidApp
class CimsApplication : Application() {

    override fun onCreate() {
        super.onCreate()

        // Offline-first: token readable by background workers, periodic sync scheduled,
        // and a sync is queued the moment a network becomes available.
        com.p4mindset.tutorials.utils.ThemeMode.apply(this)
        com.p4mindset.tutorials.utils.AcademicYear.init(this)
        RetrofitClient.init(this)
        AutoSyncManager.initialize(this)
        (getSystemService(CONNECTIVITY_SERVICE) as ConnectivityManager).registerDefaultNetworkCallback(
            object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) {
                    AutoSyncManager.triggerSyncInBackground(applicationContext)
                }
            }
        )
    }
}
