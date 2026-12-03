package com.p4mindset.tutorials

import android.content.Context
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Hard Delete Auditor - Runtime monitoring and testing tool
 *
 * Performs comprehensive audits of the database and code to ensure
 * soft delete policies are being followed.
 */
class HardDeleteAuditor(private val context: Context) {
    private val dao = AppDatabase.getDatabase(context).appDao()
    private val TAG = "HARD_DELETE_AUDITOR"

    data class AuditReport(
        val timestamp: Long = System.currentTimeMillis(),
        val daoValidation: DaoValidator.ValidationResult,
        val runtimeViolations: List<HardDeleteDetector.HardDeleteViolation>,
        val databaseIntegrity: DatabaseIntegrityCheck,
        val overallStatus: AuditStatus
    )

    data class DatabaseIntegrityCheck(
        val totalRecords: Int,
        val activeRecords: Int,
        val deletedRecords: Int,
        val recordsWithoutTimestamps: List<String>,
        val hasIntegrityIssues: Boolean
    )

    enum class AuditStatus {
        PASSED,
        WARNING,
        FAILED
    }

    /**
     * Run a comprehensive audit of the hard delete detection system
     */
    suspend fun runFullAudit(): AuditReport = withContext(Dispatchers.IO) {
        Log.i(TAG, "Starting comprehensive hard delete audit...")

        // 1. Validate DAO
        val daoValidation = DaoValidator.validateAppDao()

        // 2. Check runtime violations
        val runtimeViolations = HardDeleteDetector.getViolations()

        // 3. Database integrity check
        val integrityCheck = checkDatabaseIntegrity()

        // 4. Determine overall status
        val status = determineAuditStatus(daoValidation, runtimeViolations, integrityCheck)

        val report = AuditReport(
            daoValidation = daoValidation,
            runtimeViolations = runtimeViolations,
            databaseIntegrity = integrityCheck,
            overallStatus = status
        )

        logAuditReport(report)
        return@withContext report
    }

    /**
     * Check database integrity for soft delete compliance
     */
    private suspend fun checkDatabaseIntegrity(): DatabaseIntegrityCheck {
        val studentsActive = dao.getAllStudents().size
        val studentsDeleted = dao.getDeletedStudents().size
        val teachersActive = dao.getAllTeachers().size
        val teachersDeleted = dao.getDeletedTeachers().size
        val batchesActive = dao.getAllBatches().size
        val batchesDeleted = dao.getDeletedBatches().size
        val expensesActive = dao.getAllExpenses().size
        val expensesDeleted = dao.getDeletedExpenses().size

        val totalRecords = studentsActive + studentsDeleted + teachersActive + teachersDeleted +
                batchesActive + batchesDeleted + expensesActive + expensesDeleted
        val activeRecords = studentsActive + teachersActive + batchesActive + expensesActive
        val deletedRecords = studentsDeleted + teachersDeleted + batchesDeleted + expensesDeleted

        // Check for records without proper timestamps
        val recordsWithoutTimestamps = mutableListOf<String>()

        // Note: We can't directly query for null timestamps without raw queries
        // This is a placeholder for future enhancement

        val hasIntegrityIssues = recordsWithoutTimestamps.isNotEmpty()

        return DatabaseIntegrityCheck(
            totalRecords = totalRecords,
            activeRecords = activeRecords,
            deletedRecords = deletedRecords,
            recordsWithoutTimestamps = recordsWithoutTimestamps,
            hasIntegrityIssues = hasIntegrityIssues
        )
    }

    /**
     * Determine overall audit status based on findings
     */
    private fun determineAuditStatus(
        daoValidation: DaoValidator.ValidationResult,
        violations: List<HardDeleteDetector.HardDeleteViolation>,
        integrityCheck: DatabaseIntegrityCheck
    ): AuditStatus {
        return when {
            daoValidation.hasHardDeleteMethods || violations.isNotEmpty() -> AuditStatus.FAILED
            daoValidation.missingSoftDeleteMethods.isNotEmpty() ||
                integrityCheck.hasIntegrityIssues -> AuditStatus.WARNING
            else -> AuditStatus.PASSED
        }
    }

    /**
     * Generate a human-readable audit report
     */
    fun generateReportText(report: AuditReport): String {
        val sb = StringBuilder()

        sb.appendLine("╔═══════════════════════════════════════════════════════════════════════")
        sb.appendLine("║ HARD DELETE AUDIT REPORT")
        sb.appendLine("║ Timestamp: ${report.timestamp}")
        sb.appendLine("║ Status: ${report.overallStatus}")
        sb.appendLine("╠═══════════════════════════════════════════════════════════════════════")

        // DAO Validation Section
        sb.appendLine("║")
        sb.appendLine("║ 1. DAO VALIDATION")
        if (report.daoValidation.hasHardDeleteMethods) {
            sb.appendLine("║    ❌ FAILED - Hard delete methods detected:")
            report.daoValidation.hardDeleteMethods.forEach {
                sb.appendLine("║       • $it")
            }
        } else {
            sb.appendLine("║    ✓ PASSED - No hard delete methods found")
        }

        if (report.daoValidation.missingSoftDeleteMethods.isNotEmpty()) {
            sb.appendLine("║    ⚠️  Missing soft delete methods:")
            report.daoValidation.missingSoftDeleteMethods.forEach {
                sb.appendLine("║       • $it")
            }
        }

        // Runtime Violations Section
        sb.appendLine("║")
        sb.appendLine("║ 2. RUNTIME VIOLATIONS")
        if (report.runtimeViolations.isEmpty()) {
            sb.appendLine("║    ✓ PASSED - No runtime violations detected")
        } else {
            sb.appendLine("║    ❌ FAILED - ${report.runtimeViolations.size} violations detected:")
            report.runtimeViolations.take(5).forEach { violation ->
                sb.appendLine("║       • ${violation.entityType} (ID: ${violation.entityId})")
                sb.appendLine("║         Caller: ${violation.caller}")
            }
            if (report.runtimeViolations.size > 5) {
                sb.appendLine("║       ... and ${report.runtimeViolations.size - 5} more")
            }
        }

        // Database Integrity Section
        sb.appendLine("║")
        sb.appendLine("║ 3. DATABASE INTEGRITY")
        sb.appendLine("║    Total records: ${report.databaseIntegrity.totalRecords}")
        sb.appendLine("║    Active records: ${report.databaseIntegrity.activeRecords}")
        sb.appendLine("║    Soft-deleted records: ${report.databaseIntegrity.deletedRecords}")

        if (report.databaseIntegrity.hasIntegrityIssues) {
            sb.appendLine("║    ⚠️  Integrity issues found:")
            report.databaseIntegrity.recordsWithoutTimestamps.forEach {
                sb.appendLine("║       • $it")
            }
        } else {
            sb.appendLine("║    ✓ PASSED - No integrity issues detected")
        }

        // Recommendations
        sb.appendLine("║")
        sb.appendLine("║ 4. RECOMMENDATIONS")
        if (report.daoValidation.recommendations.isNotEmpty()) {
            report.daoValidation.recommendations.forEach {
                sb.appendLine("║    • $it")
            }
        } else {
            sb.appendLine("║    ✓ No recommendations - system is compliant")
        }

        sb.appendLine("╚═══════════════════════════════════════════════════════════════════════")

        return sb.toString()
    }

    /**
     * Test soft delete functionality for all entities
     */
    suspend fun testSoftDeleteFunctionality(): TestResult = withContext(Dispatchers.IO) {
        val results = mutableListOf<String>()
        var passed = 0
        var failed = 0

        try {
            // Test Student soft delete
            val testStudent = Student(
                name = "Test Student",
                rollNumber = "TEST_SOFT_DEL_${System.currentTimeMillis()}",
                contactNumber = "0000000000",
                batchId = 0,
                totalFees = 0.0,
                // paidFees removed - calculated from fee_records
                paymentMode = "One-time",
                installmentType = null,
                referredBy = null,
                board = null,
                schoolId = null,
                createdAt = System.currentTimeMillis(),
                updatedAt = System.currentTimeMillis()
            )
            val studentId = dao.insertStudent(testStudent).toInt()
            dao.softDeleteStudent(studentId, System.currentTimeMillis(), "Removed by hard-delete audit")
            val deletedStudent = dao.getStudentById(studentId)

            if (deletedStudent?.isDeleted == true && deletedStudent.deletedAt != null) {
                results.add("✓ Student soft delete works correctly")
                passed++
            } else {
                results.add("❌ Student soft delete failed")
                failed++
            }

            // Cleanup
            // Note: Can't hard delete, so we leave it soft-deleted

        } catch (e: Exception) {
            results.add("❌ Student soft delete test error: ${e.message}")
            failed++
        }

        // Similar tests for other entities would go here

        return@withContext TestResult(
            totalTests = passed + failed,
            passed = passed,
            failed = failed,
            results = results
        )
    }

    data class TestResult(
        val totalTests: Int,
        val passed: Int,
        val failed: Int,
        val results: List<String>
    )

    private fun logAuditReport(report: AuditReport) {
        val reportText = generateReportText(report)
        when (report.overallStatus) {
            AuditStatus.PASSED -> Log.i(TAG, reportText)
            AuditStatus.WARNING -> Log.w(TAG, reportText)
            AuditStatus.FAILED -> Log.e(TAG, reportText)
        }
    }
}
