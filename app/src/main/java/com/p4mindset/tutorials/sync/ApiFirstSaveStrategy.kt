package com.p4mindset.tutorials.sync

import android.content.Context
import android.util.Log
import com.p4mindset.tutorials.*
import com.p4mindset.tutorials.api.*
import com.p4mindset.tutorials.utils.NetworkUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * API-First Save Strategy
 *
 * Since the API uses bulk sync endpoints (not individual add endpoints),
 * the strategy is:
 * 1. Save to local DB with syncPending=true
 * 2. If internet available, immediately trigger sync
 * 3. Sync will push to server and update with serverId + syncPending=false
 *
 * This prevents duplicates by:
 * - Using serverId to match local/server records
 * - Only syncing records with syncPending=true
 * - Setting syncPending=false after successful sync
 */
object ApiFirstSaveStrategy {

    private const val TAG = "ApiFirstSave"

    /**
     * Save expense and trigger immediate sync if online
     */
    suspend fun saveExpense(context: Context, expense: Expense): SaveResult = withContext(Dispatchers.IO) {
        val dao = AppDatabase.getDatabase(context).appDao()

        // Save to local DB with syncPending=true
        val localId = dao.insertExpense(expense.copy(syncPending = true, serverId = null))
        Log.d(TAG, "Expense saved locally with ID: $localId")

        // Check if we have internet
        if (NetworkUtils.isNetworkAvailable(context)) {
            Log.d(TAG, "Internet available - triggering immediate sync")
            // Trigger immediate sync
            val syncSuccess = SyncManager(context).syncAll()
            if (syncSuccess is SyncResult.Success) {
                return@withContext SaveResult.SavedAndSynced(localId)
            }
        }

        AutoSyncManager.triggerSyncInBackground(context)
        return@withContext SaveResult.SavedLocally(localId)
    }

    /**
     * Save student and trigger immediate sync if online
     */
    suspend fun saveStudent(context: Context, student: Student): SaveResult = withContext(Dispatchers.IO) {
        val dao = AppDatabase.getDatabase(context).appDao()
        val localId = dao.insertStudent(student.copy(syncPending = true, serverId = null))

        if (NetworkUtils.isNetworkAvailable(context)) {
            val syncSuccess = SyncManager(context).syncAll()
            if (syncSuccess is SyncResult.Success) {
                return@withContext SaveResult.SavedAndSynced(localId)
            }
        }

        AutoSyncManager.triggerSyncInBackground(context)
        return@withContext SaveResult.SavedLocally(localId)
    }

    /**
     * Save teacher and trigger immediate sync if online
     */
    suspend fun saveTeacher(context: Context, teacher: Teacher): SaveResult = withContext(Dispatchers.IO) {
        val dao = AppDatabase.getDatabase(context).appDao()
        val localId = dao.insertTeacher(teacher.copy(syncPending = true, serverId = null))

        if (NetworkUtils.isNetworkAvailable(context)) {
            val syncSuccess = SyncManager(context).syncAll()
            if (syncSuccess is SyncResult.Success) {
                return@withContext SaveResult.SavedAndSynced(localId)
            }
        }

        AutoSyncManager.triggerSyncInBackground(context)
        return@withContext SaveResult.SavedLocally(localId)
    }

    /**
     * Save batch and trigger immediate sync if online
     */
    suspend fun saveBatch(context: Context, batch: Batch): SaveResult = withContext(Dispatchers.IO) {
        val dao = AppDatabase.getDatabase(context).appDao()
        val localId = dao.insertBatch(batch.copy(syncPending = true, serverId = null))

        if (NetworkUtils.isNetworkAvailable(context)) {
            val syncSuccess = SyncManager(context).syncAll()
            if (syncSuccess is SyncResult.Success) {
                return@withContext SaveResult.SavedAndSynced(localId)
            }
        }

        AutoSyncManager.triggerSyncInBackground(context)
        return@withContext SaveResult.SavedLocally(localId)
    }

    sealed class SaveResult {
        data class SavedAndSynced(val localId: Long) : SaveResult()
        data class SavedLocally(val localId: Long) : SaveResult()
    }
}
