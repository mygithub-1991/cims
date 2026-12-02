package com.p4mindset.tutorials.sync

import android.content.Context
import android.util.Log
import androidx.work.*
import com.p4mindset.tutorials.utils.NetworkUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

object AutoSyncManager {

    private const val TAG = "AutoSyncManager"
    private const val PERIODIC_SYNC_INTERVAL_MINUTES = 15L
    private const val UNIQUE_WORK_NAME = "periodic_auto_sync"

    /**
     * Initialize automatic sync
     * Call this from Application class or main activity
     */
    fun initialize(context: Context) {
        setupPeriodicSync(context)
        Log.d(TAG, "Auto sync initialized")
    }

    /**
     * Setup periodic background sync using WorkManager
     * Syncs every 15 minutes when connected to internet
     */
    private fun setupPeriodicSync(context: Context) {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val syncWorkRequest = PeriodicWorkRequestBuilder<SyncWorker>(
            PERIODIC_SYNC_INTERVAL_MINUTES,
            TimeUnit.MINUTES
        )
            .setConstraints(constraints)
            .setBackoffCriteria(
                BackoffPolicy.EXPONENTIAL,
                WorkRequest.MIN_BACKOFF_MILLIS,
                TimeUnit.MILLISECONDS
            )
            .build()

        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            UNIQUE_WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            syncWorkRequest
        )

        Log.d(TAG, "Periodic sync scheduled every $PERIODIC_SYNC_INTERVAL_MINUTES minutes")
    }

    /**
     * Trigger immediate sync if internet is available
     * Call this after adding/updating data
     */
    fun triggerImmediateSync(context: Context, onComplete: ((Boolean) -> Unit)? = null) {
        if (!NetworkUtils.isNetworkAvailable(context)) {
            Log.d(TAG, "No internet, sync will happen automatically when connected")
            onComplete?.invoke(false)
            return
        }

        Log.d(TAG, "Triggering immediate sync...")

        val syncWorkRequest = OneTimeWorkRequestBuilder<SyncWorker>()
            .setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .build()
            )
            .build()

        val workManager = WorkManager.getInstance(context)
        workManager.enqueue(syncWorkRequest)

        // Observe work status
        workManager.getWorkInfoByIdLiveData(syncWorkRequest.id)
            .observeForever { workInfo ->
                if (workInfo != null && workInfo.state.isFinished) {
                    val success = workInfo.state == WorkInfo.State.SUCCEEDED
                    Log.d(TAG, "Immediate sync completed: $success")
                    onComplete?.invoke(success)
                }
            }
    }

    /**
     * Queue a sync. WorkManager runs it as soon as a network is available: right away when
     * online, or later (even if the app is closed) when connectivity returns. Safe to call often.
     */
    fun triggerSyncInBackground(context: Context) {
        val request = OneTimeWorkRequestBuilder<SyncWorker>()
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
            .build()
        WorkManager.getInstance(context.applicationContext)
            .enqueueUniqueWork("sync_when_online", ExistingWorkPolicy.KEEP, request)
    }

    /**
     * Cancel all sync work
     */
    fun cancelAllSync(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(UNIQUE_WORK_NAME)
        Log.d(TAG, "All sync work cancelled")
    }

    /**
     * Get sync work status
     */
    fun getSyncStatus(context: Context): Boolean {
        val workInfos = WorkManager.getInstance(context)
            .getWorkInfosForUniqueWork(UNIQUE_WORK_NAME)
            .get()

        return workInfos.any { it.state == WorkInfo.State.RUNNING }
    }
}
