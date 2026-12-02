package com.p4mindset.tutorials.presentation.dashboard

import android.content.Context
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.p4mindset.tutorials.sync.AutoSyncManager
import com.p4mindset.tutorials.sync.SyncManager
import com.p4mindset.tutorials.sync.SyncResult
import com.p4mindset.tutorials.utils.NetworkUtils
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*
import javax.inject.Inject

/**
 * UI States for Dashboard
 */
sealed class DashboardUiState {
    object Ready : DashboardUiState()
    object Syncing : DashboardUiState()
    data class SyncSuccess(val message: String) : DashboardUiState()
    data class SyncError(val message: String) : DashboardUiState()
}

/**
 * Sync Status Info
 */
data class SyncStatusInfo(
    val statusText: String,
    val lastSyncText: String,
    val buttonText: String,
    val buttonEnabled: Boolean,
    val statusColor: Int
)

/**
 * ViewModel for DashboardActivity
 */
@HiltViewModel
class DashboardViewModel @Inject constructor(
    @ApplicationContext private val context: Context
) : ViewModel() {

    private val _uiState = MutableLiveData<DashboardUiState>(DashboardUiState.Ready)
    val uiState: LiveData<DashboardUiState> = _uiState

    private val _syncStatusInfo = MutableLiveData<SyncStatusInfo>()
    val syncStatusInfo: LiveData<SyncStatusInfo> = _syncStatusInfo

    init {
        updateSyncStatus()
        // Trigger initial sync if never synced before
        performInitialSyncIfNeeded()
    }

    /**
     * Perform initial sync if database is empty (first launch)
     */
    private fun performInitialSyncIfNeeded() {
        viewModelScope.launch {
            val prefs = context.getSharedPreferences("sync_prefs", Context.MODE_PRIVATE)
            val lastSync = prefs.getLong("last_sync", 0)

            // If never synced and has internet, sync automatically
            if (lastSync == 0L && NetworkUtils.isNetworkAvailable(context)) {
                android.util.Log.d("DashboardViewModel", "First launch detected, triggering initial sync...")
                performSync()
            }
        }
    }

    /**
     * Update sync status display
     */
    fun updateSyncStatus() {
        val prefs = context.getSharedPreferences("sync_prefs", Context.MODE_PRIVATE)
        val lastSync = prefs.getLong("last_sync", 0)
        val isSyncing = AutoSyncManager.getSyncStatus(context)
        val hasInternet = NetworkUtils.isNetworkAvailable(context)

        val statusText = when {
            isSyncing -> "🔄 Syncing now..."
            lastSync == 0L -> "⏳ Auto-sync enabled - Waiting for data"
            else -> {
                val timeDiff = System.currentTimeMillis() - lastSync
                val minutesAgo = timeDiff / (1000 * 60)

                when {
                    minutesAgo < 1 -> "✓ Just synced"
                    minutesAgo < 20 -> "✓ Synced $minutesAgo min ago"
                    else -> {
                        val date = Date(lastSync)
                        val formatter = SimpleDateFormat("MMM dd, yyyy 'at' hh:mm a", Locale.getDefault())
                        "Last synced: ${formatter.format(date)}"
                    }
                }
            }
        }

        val lastSyncText = if (!isSyncing && hasInternet) {
            "\n💡 Auto-sync: Every 15 min & after changes"
        } else {
            ""
        }

        val buttonText = if (hasInternet) "Sync with Server" else "Sync (Waiting for internet)"

        _syncStatusInfo.value = SyncStatusInfo(
            statusText = statusText + lastSyncText,
            lastSyncText = getSyncCardText(),
            buttonText = buttonText,
            buttonEnabled = hasInternet && !isSyncing,
            statusColor = getStatusColor(isSyncing, lastSync)
        )
    }

    private fun getSyncCardText(): String {
        val syncManager = SyncManager(context)
        val syncInfo = syncManager.getSyncInfo()

        if (syncInfo.neverSynced) {
            return "Never synced\nTap to sync now"
        }

        val minutesAgo = syncInfo.timeSinceLastSync / (1000 * 60)
        val hoursAgo = minutesAgo / 60
        val daysAgo = hoursAgo / 24

        val timeText = when {
            minutesAgo < 1 -> "Just now"
            minutesAgo < 60 -> "$minutesAgo min ago"
            hoursAgo < 24 -> "$hoursAgo hours ago"
            else -> "$daysAgo days ago"
        }

        return "Last synced: $timeText\nTap to force full sync"
    }

    private fun getStatusColor(isSyncing: Boolean, lastSync: Long): Int {
        return when {
            isSyncing -> android.R.color.holo_blue_dark
            lastSync == 0L -> android.R.color.holo_orange_dark
            else -> {
                val minutesAgo = (System.currentTimeMillis() - lastSync) / (1000 * 60)
                if (minutesAgo < 20) android.R.color.holo_green_dark
                else android.R.color.darker_gray
            }
        }
    }

    /**
     * Perform sync with server
     */
    fun performSync() {
        if (!NetworkUtils.isNetworkAvailable(context)) {
            _uiState.value = DashboardUiState.SyncError("No internet connection. Working offline.")
            return
        }

        viewModelScope.launch {
            _uiState.value = DashboardUiState.Syncing

            val syncManager = SyncManager(context)

            // Test connection first
            val connectionOk = syncManager.testConnection()
            if (!connectionOk) {
                _uiState.value = DashboardUiState.SyncError("Cannot connect to server")
                return@launch
            }

            // Perform sync
            when (val result = syncManager.syncAll()) {
                is SyncResult.Success -> {
                    _uiState.value = DashboardUiState.SyncSuccess(result.message)
                    updateSyncStatus()
                }
                is SyncResult.Error -> {
                    _uiState.value = DashboardUiState.SyncError(result.message)
                }
            }
        }
    }

    /**
     * Perform full sync (re-download all data)
     */
    fun performFullSync() {
        if (!NetworkUtils.isNetworkAvailable(context)) {
            _uiState.value = DashboardUiState.SyncError("No internet connection")
            return
        }

        viewModelScope.launch {
            _uiState.value = DashboardUiState.Syncing

            val syncManager = SyncManager(context)
            when (val result = syncManager.forceFullSync()) {
                is SyncResult.Success -> {
                    _uiState.value = DashboardUiState.SyncSuccess("Full sync completed!")
                    updateSyncStatus()
                }
                is SyncResult.Error -> {
                    _uiState.value = DashboardUiState.SyncError("Full sync failed: ${result.message}")
                }
            }
        }
    }
}
