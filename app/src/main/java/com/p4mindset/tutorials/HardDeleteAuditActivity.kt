package com.p4mindset.tutorials

import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.TextView
import androidx.activity.viewModels
import com.p4mindset.tutorials.presentation.audit.AuditUiState
import com.p4mindset.tutorials.presentation.audit.HardDeleteAuditViewModel
import dagger.hilt.android.AndroidEntryPoint

/**
 * Hard Delete Audit Activity - MVVM Pattern
 *
 * Debug activity for administrators to:
 * - Run hard delete detection audits
 * - View violation reports
 * - Test soft delete functionality
 * - Enable/disable enforcement mode
 */
@AndroidEntryPoint
class HardDeleteAuditActivity : BaseNavigationActivity() {

    private val viewModel: HardDeleteAuditViewModel by viewModels()
    private lateinit var reportTextView: TextView
    private lateinit var scrollView: ScrollView
    private lateinit var progressBar: ProgressBar

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_hard_delete_audit)

        // Setup navigation drawer
        setupNavigationDrawer(R.id.toolbar, "Hard Delete Audit")

        // Setup content layout
        val layout = findViewById<LinearLayout>(R.id.contentLayout)
        layout.orientation = LinearLayout.VERTICAL

        setupAuditUI(layout)
        setupObservers()

        // Show initial instructions
        viewModel.showInstructions()
    }

    private fun setupObservers() {
        viewModel.uiState.observe(this) { state ->
            when (state) {
                is AuditUiState.Idle -> {
                    progressBar.visibility = View.GONE
                }
                is AuditUiState.Loading -> {
                    progressBar.visibility = View.VISIBLE
                    reportTextView.text = "Loading..."
                }
                is AuditUiState.Success -> {
                    progressBar.visibility = View.GONE
                    reportTextView.text = state.report
                    scrollView.scrollTo(0, 0)
                }
                is AuditUiState.Error -> {
                    progressBar.visibility = View.GONE
                    reportTextView.text = "Error: ${state.message}"
                    ToastHelper.error(this, state.message)
                }
            }
        }
    }

    private fun setupAuditUI(layout: LinearLayout) {
        // Title
        val title = TextView(this).apply {
            text = "Hard Delete Detection System"
            textSize = 24f
            setPadding(0, 0, 0, 32)
        }
        layout.addView(title)

        // Progress bar
        progressBar = ProgressBar(this).apply {
            visibility = View.GONE
        }
        layout.addView(progressBar)

        // Button: Run Full Audit
        val btnRunAudit = Button(this).apply {
            text = "Run Full Audit"
            setOnClickListener { viewModel.runFullAudit() }
        }
        layout.addView(btnRunAudit)

        // Button: Test Soft Delete
        val btnTestSoftDelete = Button(this).apply {
            text = "Test Soft Delete Functionality"
            setOnClickListener { viewModel.testSoftDelete() }
        }
        layout.addView(btnTestSoftDelete)

        // Button: View DAO Validation
        val btnDaoValidation = Button(this).apply {
            text = "DAO Validation Report"
            setOnClickListener { viewModel.showDaoValidation() }
        }
        layout.addView(btnDaoValidation)

        // Button: View Runtime Violations
        val btnRuntimeViolations = Button(this).apply {
            text = "View Runtime Violations"
            setOnClickListener { viewModel.showRuntimeViolations() }
        }
        layout.addView(btnRuntimeViolations)

        // Button: Clear Violations
        val btnClearViolations = Button(this).apply {
            text = "Clear Recorded Violations"
            setOnClickListener {
                viewModel.clearViolations()
                ToastHelper.success(this@HardDeleteAuditActivity, "Violations cleared")
            }
        }
        layout.addView(btnClearViolations)

        // Button: Toggle Enforcement
        val btnToggleEnforcement = Button(this).apply {
            text = "Toggle Enforcement Mode"
            setOnClickListener { viewModel.toggleEnforcement() }
        }
        layout.addView(btnToggleEnforcement)

        // Button: Enable Detection
        val btnEnableDetection = Button(this).apply {
            text = "Enable Detection"
            setOnClickListener {
                viewModel.enableDetection()
                ToastHelper.info(this@HardDeleteAuditActivity, "Hard delete detection enabled")
            }
        }
        layout.addView(btnEnableDetection)

        // Button: Disable Detection
        val btnDisableDetection = Button(this).apply {
            text = "Disable Detection"
            setOnClickListener {
                viewModel.disableDetection()
                ToastHelper.info(this@HardDeleteAuditActivity, "Hard delete detection disabled")
            }
        }
        layout.addView(btnDisableDetection)

        // ScrollView for report
        scrollView = ScrollView(this).apply {
            layoutParams = android.widget.LinearLayout.LayoutParams(
                android.widget.LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        }

        reportTextView = TextView(this).apply {
            textSize = 12f
            typeface = android.graphics.Typeface.MONOSPACE
            setTextIsSelectable(true)
            setPadding(16, 16, 16, 16)
        }

        scrollView.addView(reportTextView)
        layout.addView(scrollView)
    }
}
