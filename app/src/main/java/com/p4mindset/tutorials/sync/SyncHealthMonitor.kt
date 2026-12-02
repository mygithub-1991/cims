package com.p4mindset.tutorials.sync

import android.content.Context
import android.util.Log
import com.p4mindset.tutorials.AppDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.*

/**
 * Monitors sync health and tracks metrics for debugging and analytics
 */
class SyncHealthMonitor(private val context: Context) {

    companion object {
        private const val TAG = "SyncHealthMonitor"
        private const val PREFS_NAME = "sync_health_prefs"
    }

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val db = AppDatabase.getDatabase(context)

    /**
     * Record a successful sync operation
     */
    fun recordSyncSuccess(recordsPushed: Int, recordsPulled: Int, durationMs: Long) {
        val currentCount = prefs.getInt("successful_syncs", 0)
        val totalDuration = prefs.getLong("total_sync_duration", 0)
        val totalPushed = prefs.getInt("total_records_pushed", 0)
        val totalPulled = prefs.getInt("total_records_pulled", 0)

        prefs.edit().apply {
            putInt("successful_syncs", currentCount + 1)
            putLong("last_successful_sync", System.currentTimeMillis())
            putLong("total_sync_duration", totalDuration + durationMs)
            putInt("total_records_pushed", totalPushed + recordsPushed)
            putInt("total_records_pulled", totalPulled + recordsPulled)
            putInt("consecutive_failures", 0) // Reset failure count
            apply()
        }

        Log.d(TAG, "✅ Sync Success: Pushed=$recordsPushed, Pulled=$recordsPulled, Duration=${durationMs}ms")
    }

    /**
     * Record a failed sync operation
     */
    fun recordSyncFailure(errorMessage: String) {
        val currentCount = prefs.getInt("failed_syncs", 0)
        val consecutiveFailures = prefs.getInt("consecutive_failures", 0)

        prefs.edit().apply {
            putInt("failed_syncs", currentCount + 1)
            putLong("last_failed_sync", System.currentTimeMillis())
            putString("last_error_message", errorMessage)
            putInt("consecutive_failures", consecutiveFailures + 1)
            apply()
        }

        Log.e(TAG, "❌ Sync Failed: $errorMessage (Consecutive failures: ${consecutiveFailures + 1})")

        // Alert if too many consecutive failures
        if (consecutiveFailures + 1 >= 5) {
            Log.e(TAG, "⚠️ CRITICAL: 5+ consecutive sync failures! Last error: $errorMessage")
        }
    }

    /**
     * Get sync health report
     */
    suspend fun getHealthReport(): SyncHealthReport = withContext(Dispatchers.IO) {
        val dao = db.appDao()

        // Pending records count
        val pendingStudents = dao.getPendingStudents().size
        val pendingTeachers = dao.getPendingTeachers().size
        val pendingBatches = dao.getPendingBatches().size
        val pendingExpenses = dao.getPendingExpenses().size
        val pendingFeeRecords = dao.getPendingFeeRecords().size
        val totalPending = pendingStudents + pendingTeachers + pendingBatches + pendingExpenses + pendingFeeRecords

        // Sync metrics
        val successfulSyncs = prefs.getInt("successful_syncs", 0)
        val failedSyncs = prefs.getInt("failed_syncs", 0)
        val consecutiveFailures = prefs.getInt("consecutive_failures", 0)
        val lastSuccessfulSync = prefs.getLong("last_successful_sync", 0)
        val lastFailedSync = prefs.getLong("last_failed_sync", 0)
        val totalSyncDuration = prefs.getLong("total_sync_duration", 0)
        val totalRecordsPushed = prefs.getInt("total_records_pushed", 0)
        val totalRecordsPulled = prefs.getInt("total_records_pulled", 0)
        val lastErrorMessage = prefs.getString("last_error_message", "None") ?: "None"

        // Calculate average sync duration
        val avgSyncDuration = if (successfulSyncs > 0) {
            totalSyncDuration / successfulSyncs
        } else 0L

        // Determine health status
        val healthStatus = when {
            consecutiveFailures >= 5 -> HealthStatus.CRITICAL
            consecutiveFailures >= 3 -> HealthStatus.WARNING
            totalPending > 100 -> HealthStatus.WARNING
            totalPending > 0 -> HealthStatus.PENDING
            else -> HealthStatus.HEALTHY
        }

        SyncHealthReport(
            healthStatus = healthStatus,
            totalPendingRecords = totalPending,
            pendingBreakdown = PendingBreakdown(
                students = pendingStudents,
                teachers = pendingTeachers,
                batches = pendingBatches,
                expenses = pendingExpenses,
                feeRecords = pendingFeeRecords
            ),
            successfulSyncs = successfulSyncs,
            failedSyncs = failedSyncs,
            consecutiveFailures = consecutiveFailures,
            lastSuccessfulSync = lastSuccessfulSync,
            lastFailedSync = lastFailedSync,
            avgSyncDurationMs = avgSyncDuration,
            totalRecordsPushed = totalRecordsPushed,
            totalRecordsPulled = totalRecordsPulled,
            lastErrorMessage = lastErrorMessage
        )
    }

    /**
     * Get formatted health report for logging
     */
    suspend fun logHealthReport() {
        val report = getHealthReport()
        val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())

        Log.i(TAG, """

            ═══════════════════════════════════════════════════════════
                           SYNC HEALTH REPORT
            ═══════════════════════════════════════════════════════════
            Status: ${report.healthStatus}

            PENDING RECORDS:
            ├─ Total Pending: ${report.totalPendingRecords}
            ├─ Students: ${report.pendingBreakdown.students}
            ├─ Teachers: ${report.pendingBreakdown.teachers}
            ├─ Batches: ${report.pendingBreakdown.batches}
            ├─ Expenses: ${report.pendingBreakdown.expenses}
            └─ Fee Records: ${report.pendingBreakdown.feeRecords}

            SYNC METRICS:
            ├─ Successful Syncs: ${report.successfulSyncs}
            ├─ Failed Syncs: ${report.failedSyncs}
            ├─ Consecutive Failures: ${report.consecutiveFailures}
            ├─ Avg Sync Duration: ${report.avgSyncDurationMs}ms
            ├─ Total Pushed: ${report.totalRecordsPushed} records
            └─ Total Pulled: ${report.totalRecordsPulled} records

            LAST SYNC:
            ├─ Last Success: ${if (report.lastSuccessfulSync > 0) dateFormat.format(Date(report.lastSuccessfulSync)) else "Never"}
            ├─ Last Failure: ${if (report.lastFailedSync > 0) dateFormat.format(Date(report.lastFailedSync)) else "Never"}
            └─ Last Error: ${report.lastErrorMessage}
            ═══════════════════════════════════════════════════════════
        """.trimIndent())
    }

    /**
     * Reset all sync metrics (use for testing or after major fixes)
     */
    fun resetMetrics() {
        prefs.edit().clear().apply()
        Log.d(TAG, "All sync metrics reset")
    }

    /**
     * Check if sync health is critical and needs attention
     */
    fun isCriticalHealth(): Boolean {
        val consecutiveFailures = prefs.getInt("consecutive_failures", 0)
        return consecutiveFailures >= 5
    }
}

/**
 * Sync health status
 */
enum class HealthStatus {
    HEALTHY,    // All good, no pending records, recent successful sync
    PENDING,    // Some pending records waiting to sync
    WARNING,    // Multiple failures or many pending records
    CRITICAL    // 5+ consecutive failures - needs immediate attention
}

/**
 * Breakdown of pending records by entity
 */
data class PendingBreakdown(
    val students: Int,
    val teachers: Int,
    val batches: Int,
    val expenses: Int,
    val feeRecords: Int
)

/**
 * Complete sync health report
 */
data class SyncHealthReport(
    val healthStatus: HealthStatus,
    val totalPendingRecords: Int,
    val pendingBreakdown: PendingBreakdown,
    val successfulSyncs: Int,
    val failedSyncs: Int,
    val consecutiveFailures: Int,
    val lastSuccessfulSync: Long,
    val lastFailedSync: Long,
    val avgSyncDurationMs: Long,
    val totalRecordsPushed: Int,
    val totalRecordsPulled: Int,
    val lastErrorMessage: String
)
