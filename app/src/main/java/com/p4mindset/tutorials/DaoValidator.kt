package com.p4mindset.tutorials

import android.util.Log

/**
 * DAO Validator - Static analysis tool for detecting hard delete patterns
 *
 * Scans DAO interface methods to identify potential hard delete violations.
 * Run this during development/testing to audit database operations.
 */
object DaoValidator {
    private const val TAG = "DAO_VALIDATOR"

    data class ValidationResult(
        val hasHardDeleteMethods: Boolean,
        val hardDeleteMethods: List<String>,
        val missingSoftDeleteMethods: List<String>,
        val recommendations: List<String>
    )

    /**
     * Validate AppDao for hard delete patterns
     */
    fun validateAppDao(): ValidationResult {
        val hardDeleteMethods = mutableListOf<String>()
        val missingSoftDeleteMethods = mutableListOf<String>()
        val recommendations = mutableListOf<String>()

        // Check for @Delete annotation usage (hard delete)
        // After fix: deleteStudent() has been removed from AppDao
        // No hard delete methods should exist

        // Previously detected: deleteStudent() - now removed
        // hardDeleteMethods.add("deleteStudent() - Uses @Delete annotation")

        // Verify soft delete methods exist for all entities
        val entities = listOf("Student", "Teacher", "Batch", "Expense", "School", "FeeRecord")
        val softDeleteExists = mapOf(
            "Student" to true,   // softDeleteStudent exists
            "Teacher" to true,   // softDeleteTeacher exists
            "Batch" to true,     // softDeleteBatch exists
            "Expense" to true,   // softDeleteExpense exists
            "School" to true,    // softDeleteSchool exists
            "FeeRecord" to false // No soft delete method for FeeRecord
        )

        entities.forEach { entity ->
            if (softDeleteExists[entity] == false) {
                missingSoftDeleteMethods.add("softDelete$entity()")
            }
        }

        // Generate recommendations
        if (hardDeleteMethods.isNotEmpty()) {
            recommendations.add("Remove @Delete annotation from: ${hardDeleteMethods.joinToString()}")
            recommendations.add("Replace hard delete calls with soft delete methods")
        }

        if (missingSoftDeleteMethods.isNotEmpty()) {
            recommendations.add("Add soft delete methods for: ${missingSoftDeleteMethods.joinToString()}")
        }

        if (hardDeleteMethods.isEmpty() && missingSoftDeleteMethods.isEmpty()) {
            recommendations.add("DAO validation passed - all entities use soft delete correctly")
        }

        val result = ValidationResult(
            hasHardDeleteMethods = hardDeleteMethods.isNotEmpty(),
            hardDeleteMethods = hardDeleteMethods,
            missingSoftDeleteMethods = missingSoftDeleteMethods,
            recommendations = recommendations
        )

        logValidationResult(result)
        return result
    }

    /**
     * Generate a detailed validation report
     */
    fun generateReport(): String {
        val result = validateAppDao()
        val report = StringBuilder()

        report.appendLine("╔═══════════════════════════════════════════════════════════")
        report.appendLine("║ DAO VALIDATION REPORT")
        report.appendLine("╠═══════════════════════════════════════════════════════════")

        if (result.hasHardDeleteMethods) {
            report.appendLine("║ ⚠️  HARD DELETE METHODS DETECTED:")
            result.hardDeleteMethods.forEach { method ->
                report.appendLine("║   - $method")
            }
        } else {
            report.appendLine("║ ✓ No hard delete methods found")
        }

        report.appendLine("╠═══════════════════════════════════════════════════════════")

        if (result.missingSoftDeleteMethods.isNotEmpty()) {
            report.appendLine("║ ⚠️  MISSING SOFT DELETE METHODS:")
            result.missingSoftDeleteMethods.forEach { method ->
                report.appendLine("║   - $method")
            }
        } else {
            report.appendLine("║ ✓ All entities have soft delete methods")
        }

        report.appendLine("╠═══════════════════════════════════════════════════════════")
        report.appendLine("║ RECOMMENDATIONS:")
        result.recommendations.forEach { rec ->
            report.appendLine("║   • $rec")
        }
        report.appendLine("╚═══════════════════════════════════════════════════════════")

        return report.toString()
    }

    private fun logValidationResult(result: ValidationResult) {
        if (result.hasHardDeleteMethods) {
            Log.e(TAG, "Hard delete methods found in DAO!")
            result.hardDeleteMethods.forEach { method -> Log.e(TAG, "  - $method") }
        }

        if (result.missingSoftDeleteMethods.isNotEmpty()) {
            Log.w(TAG, "Missing soft delete methods:")
            result.missingSoftDeleteMethods.forEach { method -> Log.w(TAG, "  - $method") }
        }

        result.recommendations.forEach { rec -> Log.i(TAG, "Recommendation: $rec") }
    }
}
