package com.p4mindset.tutorials

import android.app.Application
import android.content.Context
import android.util.Log
import com.p4mindset.tutorials.sync.AutoSyncManager
import com.p4mindset.tutorials.utils.NetworkCallback
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class CimsApplication : Application() {

    companion object {
        private const val TAG = "CimsApplication"
        private const val PREF_DUPLICATES_CLEANED = "duplicates_cleaned_v2" // Changed version to force re-run
    }

    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    override fun onCreate() {
        super.onCreate()
        Log.d(TAG, "Application starting...")

        // One-time cleanup of duplicate data
        cleanupDuplicatesOnce()

        // Initialize automatic sync
        AutoSyncManager.initialize(this)

        // Register network callback for immediate sync when internet returns
        NetworkCallback.register(this)

        Log.d(TAG, "Application initialized with auto-sync and network monitoring enabled")
    }

    private fun cleanupDuplicatesOnce() {
        val prefs = getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
        val alreadyCleaned = prefs.getBoolean(PREF_DUPLICATES_CLEANED, false)

        if (!alreadyCleaned) {
            applicationScope.launch(Dispatchers.IO) {
                try {
                    Log.d(TAG, "Running duplicate cleanup...")
                    DuplicateCleanupHelper.cleanupDuplicates(this@CimsApplication)
                    prefs.edit().putBoolean(PREF_DUPLICATES_CLEANED, true).apply()
                    Log.d(TAG, "Duplicate cleanup completed successfully")
                } catch (e: Exception) {
                    Log.e(TAG, "Error during duplicate cleanup", e)
                }
            }
        }
    }

    override fun onTerminate() {
        super.onTerminate()
        NetworkCallback.unregister()
    }
}
