package com.p4mindset.tutorials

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

    private val viewModel: ReportsViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_reports_with_drawer)

        setupNavigationDrawer(R.id.toolbar, "Reports")
        setupObservers()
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
        findViewById<TextView>(R.id.tvTotalExpected).text = "₹${data.totalExpected}"
        findViewById<TextView>(R.id.tvTotalCollected).text = "₹${data.totalCollected}"
        findViewById<TextView>(R.id.tvTotalOutstanding).text = "₹${data.totalOutstanding}"
        findViewById<TextView>(R.id.tvTotalStudentsCount).text = data.totalStudents.toString()
        findViewById<TextView>(R.id.tvTotalBatchesCount).text = data.totalBatches.toString()
    }
}
