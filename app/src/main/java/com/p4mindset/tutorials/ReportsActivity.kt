package com.p4mindset.tutorials

import com.p4mindset.tutorials.utils.toRupees
import android.os.Bundle
import android.view.View
import android.widget.ProgressBar
import android.widget.TextView
import androidx.activity.viewModels
import com.p4mindset.tutorials.presentation.reports.ReportsUiState
import com.p4mindset.tutorials.presentation.reports.ReportsViewModel
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class ReportsActivity : BaseNavigationActivity() {
    override val favoriteKey: String? = "reports"

    private val viewModel: ReportsViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_reports_with_drawer)

        setupNavigationDrawer(R.id.toolbar, "Reports")
        setupObservers()
        findViewById<android.widget.Button>(R.id.btnFeesDue).setOnClickListener {
            startActivity(android.content.Intent(this, ReportListActivity::class.java).putExtra(ReportListActivity.MODE, ReportListActivity.FEES_DUE))
        }
        findViewById<android.widget.Button>(R.id.btnAnalytics).setOnClickListener {
            startActivity(android.content.Intent(this, AnalyticsActivity::class.java))
        }
        findViewById<android.widget.Button>(R.id.btnCancellations).setOnClickListener {
            startActivity(android.content.Intent(this, ReportListActivity::class.java).putExtra(ReportListActivity.MODE, ReportListActivity.CANCELLATIONS))
        }
    }

    override fun onDataSynced() {
        viewModel.loadReportData()
    }

    private fun setupObservers() {
        viewModel.uiState.observe(this) { state ->
            when (state) {
                is ReportsUiState.Loading -> {
                    findViewById<ProgressBar>(R.id.progressBar)?.visibility = View.VISIBLE
                }
                is ReportsUiState.Success -> {
                    findViewById<ProgressBar>(R.id.progressBar)?.visibility = View.GONE
                    updateUI(state.data)
                }
                is ReportsUiState.Error -> {
                    findViewById<ProgressBar>(R.id.progressBar)?.visibility = View.GONE
                    ToastHelper.error(this, state.message)
                }
            }
        }
    }

    private fun updateUI(data: com.p4mindset.tutorials.presentation.reports.ReportData) {
        supportActionBar?.subtitle = "Academic year ${com.p4mindset.tutorials.utils.AcademicYear.selected}"
        fun money(v: Double) = v.toRupees()
        findViewById<TextView>(R.id.tvTotalExpected).text = money(data.totalExpected)
        findViewById<TextView>(R.id.tvTotalCollected).text = money(data.totalCollected)
        findViewById<TextView>(R.id.tvTotalOutstanding).text = money(data.totalOutstanding)
        findViewById<TextView>(R.id.tvTotalExpensesReport).text = money(data.totalExpenses)
        findViewById<TextView>(R.id.tvNetProfit).apply {
            text = (if (data.netProfit < 0) "-" else "") + money(Math.abs(data.netProfit))
            setTextColor(androidx.core.content.ContextCompat.getColor(
                this@ReportsActivity, if (data.netProfit >= 0) R.color.success_green else R.color.error_red))
        }
        findViewById<TextView>(R.id.tvTotalStudentsCount).text = data.totalStudents.toString()
        findViewById<TextView>(R.id.tvTotalBatchesCount).text = data.totalBatches.toString()
    }
}
