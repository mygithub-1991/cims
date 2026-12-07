package com.p4mindset.tutorials.sync

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters

class SyncWorker(
    context: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(context, workerParams) {

    companion object {
        const val TAG = "SyncWorker"
        const val WORK_NAME = "auto_sync_work"
    }

    override suspend fun doWork(): Result {
        Log.d(TAG, "Starting automatic sync...")
        if (com.p4mindset.tutorials.auth.Access.isParent(applicationContext)) return Result.success()

        return try {
            val syncManager = SyncManager(applicationContext)

            // Test connection first
            val connectionOk = syncManager.testConnection()
            if (!connectionOk) {
                Log.w(TAG, "Cannot connect to server, will retry later")
                return Result.retry()
            }

            // Perform sync
            when (val result = syncManager.syncAll()) {
                is SyncResult.Success -> {
                    Log.d(TAG, "Sync completed successfully: ${result.message}")
                    SyncEvents.completed.postValue(System.currentTimeMillis())
                    Result.success()
                }
                is SyncResult.Error -> {
                    Log.e(TAG, "Sync failed: ${result.message}")
                    Result.retry()
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Sync error: ${e.message}", e)
            Result.retry()
        }
    }
}
