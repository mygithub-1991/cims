package com.p4mindset.tutorials

import android.content.Intent
import android.os.Bundle
import androidx.lifecycle.lifecycleScope
import com.google.android.material.card.MaterialCardView
import kotlinx.coroutines.launch

class DashboardActivity : BaseNavigationActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_dashboard_with_drawer)

        // Setup navigation drawer with page title
        setupNavigationDrawer(R.id.toolbar, "Dashboard")

        // TODO: TESTING ONLY - Remove before production
        // Seed test data on first launch
        lifecycleScope.launch {
            TestDataSeeder.seedDatabase(this@DashboardActivity)
        }

        // Module Navigation
        findViewById<MaterialCardView>(R.id.cardStudents).setOnClickListener {
            startActivity(Intent(this, StudentListActivity::class.java))
        }

        findViewById<MaterialCardView>(R.id.cardTeachers).setOnClickListener {
            startActivity(Intent(this, TeacherListActivity::class.java))
        }

        findViewById<MaterialCardView>(R.id.cardBatches).setOnClickListener {
            startActivity(Intent(this, BatchListActivity::class.java))
        }

        findViewById<MaterialCardView>(R.id.cardAttendance).setOnClickListener {
            startActivity(Intent(this, AttendanceActivity::class.java))
        }

        findViewById<MaterialCardView>(R.id.cardFees).setOnClickListener {
            startActivity(Intent(this, FeeActivity::class.java))
        }

        findViewById<MaterialCardView>(R.id.cardReports).setOnClickListener {
            startActivity(Intent(this, ReportsActivity::class.java))
        }
    }
}
