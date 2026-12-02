package com.p4mindset.tutorials

import android.util.Log

/**
 * Hard Delete Detection System
 *
 * Monitors and prevents accidental permanent deletion of data.
 * All deletions should use soft delete (isDeleted = 1) instead of hard delete.
 *
 * Usage:
 * - Call detectHardDelete() before any delete operation
 * - Use enforceMode = true to throw exceptions on violations
 * - Check logs for "HARD_DELETE_VIOLATION" tags
 */
object HardDeleteDetector {
    private const val TAG = "HARD_DELETE_DETECTOR"

    data class HardDeleteViolation(
        val entityType: String,
        val entityId: Any?,
        val stackTrace: String,
        val timestamp: Long = System.currentTimeMillis(),
        val caller: String
    )

    private val violations = mutableListOf<HardDeleteViolation>()
    private var enforceMode = false // Set to true to throw exceptions
    private var enabled = true

    /**
     * Enable or disable hard delete detection globally
     */
    fun setEnabled(enabled: Boolean) {
        this.enabled = enabled
        Log.i(TAG, "Hard delete detection ${if (enabled) "enabled" else "disabled"}")
    }

    /**
     * Set enforcement mode
     * @param enforce If true, throws exception on hard delete attempts
     */
    fun setEnforceMode(enforce: Boolean) {
        this.enforceMode = enforce
        Log.w(TAG, "Enforcement mode ${if (enforce) "enabled" else "disabled"}")
    }

    /**
     * Detect and log hard delete attempts
     * Call this before using Room's @Delete annotation or raw SQL DELETE
     *
     * @param entityType The type of entity being deleted (e.g., "Student", "Teacher")
     * @param entityId The ID of the entity (optional)
     * @throws HardDeleteException if enforceMode is true
     */
    fun detectHardDelete(entityType: String, entityId: Any? = null) {
        if (!enabled) return

        val stackTrace = Thread.currentThread().stackTrace
        val caller = findCaller(stackTrace)

        val violation = HardDeleteViolation(
            entityType = entityType,
            entityId = entityId,
            stackTrace = formatStackTrace(stackTrace),
            caller = caller
        )

        violations.add(violation)

        // Log the violation
        Log.e(TAG, buildViolationMessage(violation))

        // Throw exception if enforcement is enabled
        if (enforceMode) {
            throw HardDeleteException(buildViolationMessage(violation))
        }
    }

    /**
     * Check if a DAO method uses hard delete
     * Use this for static analysis of DAO interfaces
     */
    fun checkDaoMethod(methodName: String, hasDeleteAnnotation: Boolean): Boolean {
        if (!hasDeleteAnnotation) return false

        Log.w(TAG, "DAO method '$methodName' uses @Delete annotation - hard delete detected!")
        return true
    }

    /**
     * Get all recorded violations
     */
    fun getViolations(): List<HardDeleteViolation> {
        return violations.toList()
    }

    /**
     * Get violations for a specific entity type
     */
    fun getViolationsForEntity(entityType: String): List<HardDeleteViolation> {
        return violations.filter { it.entityType == entityType }
    }

    /**
     * Clear all recorded violations
     */
    fun clearViolations() {
        violations.clear()
        Log.i(TAG, "Violations cleared")
    }

    /**
     * Generate a summary report of all violations
     */
    fun generateReport(): String {
        if (violations.isEmpty()) {
            return "No hard delete violations detected."
        }

        val report = StringBuilder()
        report.appendLine("=== Hard Delete Violations Report ===")
        report.appendLine("Total violations: ${violations.size}")
        report.appendLine("Enforcement mode: ${if (enforceMode) "ON" else "OFF"}")
        report.appendLine()

        // Group by entity type
        val byEntity = violations.groupBy { it.entityType }
        byEntity.forEach { (entityType, entityViolations) ->
            report.appendLine("$entityType: ${entityViolations.size} violations")
            entityViolations.forEach { violation ->
                report.appendLine("  - ID: ${violation.entityId ?: "unknown"}")
                report.appendLine("    Caller: ${violation.caller}")
                report.appendLine("    Time: ${violation.timestamp}")
            }
            report.appendLine()
        }

        return report.toString()
    }

    /**
     * Validate that soft delete is being used correctly
     * Returns true if the entity has proper soft delete fields
     */
    fun validateSoftDeleteEntity(
        hasIsDeletedField: Boolean,
        hasDeletedAtField: Boolean,
        hasUpdatedAtField: Boolean
    ): Boolean {
        if (!hasIsDeletedField) {
            Log.e(TAG, "Entity missing 'isDeleted' field for soft delete")
            return false
        }
        if (!hasDeletedAtField) {
            Log.w(TAG, "Entity missing 'deletedAt' field - recommended for audit trail")
        }
        if (!hasUpdatedAtField) {
            Log.w(TAG, "Entity missing 'updatedAt' field - recommended for tracking changes")
        }
        return hasIsDeletedField
    }

    private fun findCaller(stackTrace: Array<StackTraceElement>): String {
        // Find the first stack frame outside this class
        for (element in stackTrace) {
            if (!element.className.contains("HardDeleteDetector") &&
                !element.className.startsWith("java.") &&
                !element.className.startsWith("android.")) {
                return "${element.className}.${element.methodName}:${element.lineNumber}"
            }
        }
        return "Unknown caller"
    }

    private fun formatStackTrace(stackTrace: Array<StackTraceElement>): String {
        return stackTrace
            .filter {
                !it.className.startsWith("java.") &&
                !it.className.startsWith("android.") &&
                !it.className.contains("HardDeleteDetector")
            }
            .take(5)
            .joinToString("\n") { "  at ${it.className}.${it.methodName}:${it.lineNumber}" }
    }

    private fun buildViolationMessage(violation: HardDeleteViolation): String {
        return """
            |
            |╔════════════════════════════════════════════════════════════════════════
            |║ HARD DELETE VIOLATION DETECTED
            |╠════════════════════════════════════════════════════════════════════════
            |║ Entity Type: ${violation.entityType}
            |║ Entity ID:   ${violation.entityId ?: "unknown"}
            |║ Caller:      ${violation.caller}
            |║ Timestamp:   ${violation.timestamp}
            |╠════════════════════════════════════════════════════════════════════════
            |║ WARNING: Hard deletes permanently remove data from the database!
            |║
            |║ Use soft delete instead:
            |║   dao.softDelete${violation.entityType}(id, System.currentTimeMillis())
            |║
            |║ Stack trace:
            |${violation.stackTrace}
            |╚════════════════════════════════════════════════════════════════════════
        """.trimMargin()
    }

    /**
     * Exception thrown when hard delete is attempted in enforcement mode
     */
    class HardDeleteException(message: String) : IllegalStateException(message)
}
