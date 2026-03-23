package com.p4mindset.tutorials

import android.os.Bundle
import android.widget.TextView
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch

class ReportsActivity : BaseNavigationActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_reports_with_drawer)

        // Setup navigation drawer with page title
        setupNavigationDrawer(R.id.toolbar, "Reports")

        loadReportData()
    }

    private fun loadReportData() {
        lifecycleScope.launch {
            val db = AppDatabase.getDatabase(this@ReportsActivity)
            val students = db.appDao().getAllStudents()
            val batches = db.appDao().getAllBatches()

            var totalExpected = 0.0
            var totalCollected = 0.0

            students.forEach {
                totalExpected += it.totalFees
                totalCollected += it.paidFees
            }

            val totalOutstanding = totalExpected - totalCollected

            // Update UI
            findViewById<TextView>(R.id.tvTotalExpected).text = "₹$totalExpected"
            findViewById<TextView>(R.id.tvTotalCollected).text = "₹$totalCollected"
            findViewById<TextView>(R.id.tvTotalOutstanding).text = "₹$totalOutstanding"
            
            findViewById<TextView>(R.id.tvTotalStudentsCount).text = students.size.toString()
            findViewById<TextView>(R.id.tvTotalBatchesCount).text = batches.size.toString()
        }
    }
}
