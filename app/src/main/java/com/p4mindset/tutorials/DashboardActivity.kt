package com.p4mindset.tutorials

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.lifecycle.lifecycleScope
import com.google.android.material.card.MaterialCardView
import com.p4mindset.tutorials.sync.SyncManager
import com.p4mindset.tutorials.sync.SyncResult
import com.p4mindset.tutorials.utils.NetworkUtils
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

class DashboardActivity : BaseNavigationActivity() {

    private lateinit var tvSyncStatus: TextView
    private lateinit var btnSync: Button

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

        // Initialize sync components
        tvSyncStatus = findViewById(R.id.tvSyncStatus)
        btnSync = findViewById(R.id.btnSync)

        updateSyncStatus()
        setupSyncButton()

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

    private fun setupSyncButton() {
        btnSync.setOnClickListener {
            if (!NetworkUtils.isNetworkAvailable(this)) {
                ToastHelper.warning(this, "No internet connection. Working offline.")
                return@setOnClickListener
            }

            btnSync.isEnabled = false
            btnSync.text = "Syncing..."
            tvSyncStatus.text = "Synchronizing data..."

            lifecycleScope.launch {
                val syncManager = SyncManager(this@DashboardActivity)

                // Test connection first
                val connectionOk = syncManager.testConnection()
                if (!connectionOk) {
                    ToastHelper.error(this@DashboardActivity, "Cannot connect to server")
                    btnSync.isEnabled = true
                    btnSync.text = "Sync with Server"
                    tvSyncStatus.text = "Connection failed"
                    return@launch
                }

                // Perform sync
                when (val result = syncManager.syncAll()) {
                    is SyncResult.Success -> {
                        ToastHelper.success(this@DashboardActivity, result.message)
                        updateSyncStatus()
                    }
                    is SyncResult.Error -> {
                        ToastHelper.error(this@DashboardActivity, result.message)
                        tvSyncStatus.text = "Sync failed: ${result.message}"
                    }
                }

                btnSync.isEnabled = true
                btnSync.text = "Sync with Server"
            }
        }
    }

    private fun updateSyncStatus() {
        val prefs = getSharedPreferences("sync_prefs", MODE_PRIVATE)
        val lastSync = prefs.getLong("last_sync", 0)

        tvSyncStatus.text = if (lastSync == 0L) {
            "Not synced yet"
        } else {
            val date = Date(lastSync)
            val formatter = SimpleDateFormat("MMM dd, yyyy 'at' hh:mm a", Locale.getDefault())
            "Last synced: ${formatter.format(date)}"
        }
    }

    override fun onResume() {
        super.onResume()
        updateSyncStatus()
    }
}
