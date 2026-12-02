package com.p4mindset.tutorials.presentation.audit

import android.content.Context
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.p4mindset.tutorials.DaoValidator
import com.p4mindset.tutorials.HardDeleteAuditor
import com.p4mindset.tutorials.HardDeleteDetector
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed class AuditUiState {
    object Idle : AuditUiState()
    object Loading : AuditUiState()
    data class Success(val report: String) : AuditUiState()
    data class Error(val message: String) : AuditUiState()
}

@HiltViewModel
class HardDeleteAuditViewModel @Inject constructor(
    @ApplicationContext private val context: Context
) : ViewModel() {

    private val _uiState = MutableLiveData<AuditUiState>(AuditUiState.Idle)
    val uiState: LiveData<AuditUiState> = _uiState

    private val auditor = HardDeleteAuditor(context)

    fun showInstructions() {
        val instructions = """
            Hard Delete Detection System
            ============================

            This tool helps ensure data integrity by detecting
            and preventing hard deletes in the database.

            Features:
            • Run comprehensive audits of DAO and database
            • Monitor runtime hard delete attempts
            • Test soft delete functionality
            • Enable enforcement mode to block hard deletes

            Click "Run Full Audit" to begin.
        """.trimIndent()

        _uiState.value = AuditUiState.Success(instructions)
    }

    fun runFullAudit() {
        viewModelScope.launch {
            _uiState.value = AuditUiState.Loading

            try {
                val report = auditor.runFullAudit()
                val reportText = auditor.generateReportText(report)
                _uiState.value = AuditUiState.Success(reportText)
            } catch (e: Exception) {
                _uiState.value = AuditUiState.Error("Audit failed: ${e.message}")
            }
        }
    }

    fun testSoftDelete() {
        viewModelScope.launch {
            _uiState.value = AuditUiState.Loading

            try {
                val testResult = auditor.testSoftDeleteFunctionality()

                val sb = StringBuilder()
                sb.appendLine("Soft Delete Functionality Test Results")
                sb.appendLine("=".repeat(50))
                sb.appendLine("Total tests: ${testResult.totalTests}")
                sb.appendLine("Passed: ${testResult.passed}")
                sb.appendLine("Failed: ${testResult.failed}")
                sb.appendLine()
                testResult.results.forEach {
                    sb.appendLine(it)
                }

                _uiState.value = AuditUiState.Success(sb.toString())
            } catch (e: Exception) {
                _uiState.value = AuditUiState.Error("Test failed: ${e.message}")
            }
        }
    }

    fun showDaoValidation() {
        val report = DaoValidator.generateReport()
        _uiState.value = AuditUiState.Success(report)
    }

    fun showRuntimeViolations() {
        val report = HardDeleteDetector.generateReport()
        _uiState.value = AuditUiState.Success(report)
    }

    fun clearViolations() {
        HardDeleteDetector.clearViolations()
        _uiState.value = AuditUiState.Success("All recorded violations have been cleared.\n\nClick 'View Runtime Violations' to verify.")
    }

    fun toggleEnforcement() {
        val currentViolations = HardDeleteDetector.getViolations()
        val wasEnabled = currentViolations.isNotEmpty()

        HardDeleteDetector.setEnforceMode(!wasEnabled)

        val status = if (!wasEnabled) "ENABLED" else "DISABLED"

        val message = """
            Enforcement Mode: $status

            When enabled, hard delete attempts will throw exceptions
            and prevent the operation from completing.

            When disabled (default), hard delete attempts are logged
            but allowed to proceed.

            Current status: $status
        """.trimIndent()

        _uiState.value = AuditUiState.Success(message)
    }

    fun enableDetection() {
        HardDeleteDetector.setEnabled(true)
    }

    fun disableDetection() {
        HardDeleteDetector.setEnabled(false)
    }
}
