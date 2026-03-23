package com.p4mindset.tutorials

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * Helper utilities for soft delete operations
 * Provides common functionality for working with soft-deleted records
 */
object SoftDeleteHelper {

    /**
     * Format a timestamp for display
     */
    fun formatDeletedDate(timestamp: Long?): String {
        if (timestamp == null) return "Never"
        val dateFormat = SimpleDateFormat("MMM dd, yyyy HH:mm", Locale.getDefault())
        return dateFormat.format(Date(timestamp))
    }

    /**
     * Calculate how long ago a record was deleted
     */
    fun getDeletedAgo(timestamp: Long?): String {
        if (timestamp == null) return "Unknown"

        val now = System.currentTimeMillis()
        val diff = now - timestamp

        val seconds = diff / 1000
        val minutes = seconds / 60
        val hours = minutes / 60
        val days = hours / 24

        return when {
            days > 0 -> "$days day${if (days > 1) "s" else ""} ago"
            hours > 0 -> "$hours hour${if (hours > 1) "s" else ""} ago"
            minutes > 0 -> "$minutes minute${if (minutes > 1) "s" else ""} ago"
            else -> "$seconds second${if (seconds > 1) "s" else ""} ago"
        }
    }

    /**
     * Calculate record lifetime (from creation to deletion or now)
     */
    fun getRecordLifetime(createdAt: Long, deletedAt: Long? = null): String {
        val endTime = deletedAt ?: System.currentTimeMillis()
        val diff = endTime - createdAt

        val days = diff / (24 * 60 * 60 * 1000)
        val months = days / 30
        val years = days / 365

        return when {
            years > 0 -> "$years year${if (years > 1) "s" else ""}"
            months > 0 -> "$months month${if (months > 1) "s" else ""}"
            days > 0 -> "$days day${if (days > 1) "s" else ""}"
            else -> "Less than a day"
        }
    }

    /**
     * Check if a record was recently deleted (within last 24 hours)
     */
    fun isRecentlyDeleted(timestamp: Long?): Boolean {
        if (timestamp == null) return false
        val twentyFourHoursAgo = System.currentTimeMillis() - (24 * 60 * 60 * 1000)
        return timestamp > twentyFourHoursAgo
    }

    /**
     * Check if a record is old enough to be permanently purged
     * Default: Records deleted more than 1 year ago
     */
    fun canBePurged(timestamp: Long?, retentionDays: Int = 365): Boolean {
        if (timestamp == null) return false
        val retentionMillis = retentionDays * 24L * 60 * 60 * 1000
        val cutoffTime = System.currentTimeMillis() - retentionMillis
        return timestamp < cutoffTime
    }

    /**
     * Get statistics about soft-deleted records
     */
    data class DeletedStats(
        val totalDeleted: Int,
        val recentlyDeleted: Int, // Last 24 hours
        val oldestDeletion: Long?,
        val newestDeletion: Long?
    )

    fun <T : Any> getDeletedStats(records: List<T>, getDeletedAt: (T) -> Long?): DeletedStats {
        val deletedTimestamps = records.mapNotNull { getDeletedAt(it) }

        return DeletedStats(
            totalDeleted = records.size,
            recentlyDeleted = deletedTimestamps.count { isRecentlyDeleted(it) },
            oldestDeletion = deletedTimestamps.minOrNull(),
            newestDeletion = deletedTimestamps.maxOrNull()
        )
    }

    /**
     * Filter records that are eligible for restoration (not too old)
     * Default: Can restore records deleted within last 90 days
     */
    fun <T : Any> getRestorableRecords(
        records: List<T>,
        getDeletedAt: (T) -> Long?,
        maxAgeDays: Int = 90
    ): List<T> {
        val cutoffTime = System.currentTimeMillis() - (maxAgeDays * 24L * 60 * 60 * 1000)
        return records.filter { record ->
            val deletedAt = getDeletedAt(record)
            deletedAt != null && deletedAt > cutoffTime
        }
    }

    /**
     * Group deleted records by time period
     */
    enum class TimePeriod {
        TODAY, THIS_WEEK, THIS_MONTH, OLDER
    }

    fun <T : Any> groupByTimePeriod(
        records: List<T>,
        getDeletedAt: (T) -> Long?
    ): Map<TimePeriod, List<T>> {
        val now = System.currentTimeMillis()
        val todayStart = getStartOfDay(now)
        val weekStart = todayStart - (7 * 24 * 60 * 60 * 1000)
        val monthStart = todayStart - (30 * 24 * 60 * 60 * 1000)

        return records.groupBy { record ->
            val deletedAt = getDeletedAt(record) ?: return@groupBy TimePeriod.OLDER
            when {
                deletedAt >= todayStart -> TimePeriod.TODAY
                deletedAt >= weekStart -> TimePeriod.THIS_WEEK
                deletedAt >= monthStart -> TimePeriod.THIS_MONTH
                else -> TimePeriod.OLDER
            }
        }
    }

    /**
     * Get start of day timestamp
     */
    private fun getStartOfDay(timestamp: Long): Long {
        val calendar = Calendar.getInstance()
        calendar.timeInMillis = timestamp
        calendar.set(Calendar.HOUR_OF_DAY, 0)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)
        return calendar.timeInMillis
    }

    /**
     * Generate a deletion summary message
     */
    fun generateDeletionSummary(
        entityName: String,
        deletedCount: Int,
        recentCount: Int
    ): String {
        return buildString {
            append("$deletedCount archived $entityName")
            if (recentCount > 0) {
                append(" ($recentCount in last 24 hours)")
            }
        }
    }

    /**
     * Validate if a record can be safely soft-deleted
     * Returns null if safe, or error message if not
     */
    fun validateSoftDelete(
        hasActiveRelations: Boolean,
        relationDescription: String
    ): String? {
        return if (hasActiveRelations) {
            "Cannot archive: $relationDescription"
        } else {
            null // Safe to delete
        }
    }

    /**
     * Extension function to check if a Student can be deleted
     */
    suspend fun canDeleteStudent(studentId: Int, dao: AppDao): String? {
        // Example: Check if student has pending fees
        val feeRecords = dao.getFeesForStudent(studentId)
        val totalPaid = feeRecords.sumOf { it.amountPaid }
        val student = dao.getStudentById(studentId)

        if (student != null && student.paidFees < student.totalFees) {
            val pending = student.totalFees - student.paidFees
            return "Student has pending fees: ₹$pending"
        }

        return null // Safe to delete
    }

    /**
     * Extension function to check if a Teacher can be deleted
     */
    suspend fun canDeleteTeacher(teacherId: Int, dao: AppDao): String? {
        // Check if teacher has active batches
        val batches = dao.getAllBatches()
        val activeBatches = batches.filter { it.teacherId == teacherId }

        if (activeBatches.isNotEmpty()) {
            return "Teacher has ${activeBatches.size} active batch(es)"
        }

        return null // Safe to delete
    }

    /**
     * Extension function to check if a Batch can be deleted
     */
    suspend fun canDeleteBatch(batchId: Int, dao: AppDao): String? {
        // Check if batch has students
        val students = dao.getStudentsByBatch(batchId)

        if (students.isNotEmpty()) {
            return "Batch has ${students.size} enrolled student(s)"
        }

        return null // Safe to delete
    }
}

/**
 * Extension functions for easier soft delete operations
 */

// Student extensions
fun Student.isActive() = !isDeleted
fun Student.getLifetime() = SoftDeleteHelper.getRecordLifetime(createdAt, deletedAt)
fun Student.getDeletionInfo() = if (isDeleted) {
    "Deleted ${SoftDeleteHelper.getDeletedAgo(deletedAt)}"
} else {
    "Active"
}

// Teacher extensions
fun Teacher.isActive() = !isDeleted
fun Teacher.getLifetime() = SoftDeleteHelper.getRecordLifetime(createdAt, deletedAt)
fun Teacher.getDeletionInfo() = if (isDeleted) {
    "Deleted ${SoftDeleteHelper.getDeletedAgo(deletedAt)}"
} else {
    "Active"
}

// Batch extensions
fun Batch.isActive() = !isDeleted
fun Batch.getLifetime() = SoftDeleteHelper.getRecordLifetime(createdAt, deletedAt)
fun Batch.getDeletionInfo() = if (isDeleted) {
    "Deleted ${SoftDeleteHelper.getDeletedAgo(deletedAt)}"
} else {
    "Active"
}

// FeeRecord extensions
fun FeeRecord.isActive() = !isDeleted
fun FeeRecord.isVoided() = isDeleted
fun FeeRecord.getVoidInfo() = if (isDeleted) {
    "Voided ${SoftDeleteHelper.getDeletedAgo(deletedAt)}"
} else {
    "Valid"
}

// Attendance extensions
fun Attendance.isActive() = !isDeleted
fun Attendance.getCorrectionInfo() = if (isDeleted) {
    "Corrected ${SoftDeleteHelper.getDeletedAgo(deletedAt)}"
} else {
    "Current"
}
