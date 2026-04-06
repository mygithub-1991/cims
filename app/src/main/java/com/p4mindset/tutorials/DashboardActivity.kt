package com.p4mindset.tutorials

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.Button
import android.widget.ImageButton
import android.widget.TextView
import androidx.lifecycle.lifecycleScope
import com.google.android.material.card.MaterialCardView
import com.p4mindset.tutorials.api.RetrofitClient
import com.p4mindset.tutorials.auth.SessionManager
import com.p4mindset.tutorials.sync.AutoSyncManager
import com.p4mindset.tutorials.sync.SyncManager
import com.p4mindset.tutorials.sync.SyncResult
import com.p4mindset.tutorials.utils.NetworkUtils
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

class DashboardActivity : BaseNavigationActivity() {

    private lateinit var tvSyncStatus: TextView
    private lateinit var btnSync: Button
    private lateinit var sessionManager: SessionManager
    private val statusUpdateHandler = Handler(Looper.getMainLooper())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Initialize session manager
        sessionManager = SessionManager(this)

        // Check if logged in
        if (!sessionManager.isLoggedIn()) {
            navigateToLogin()
            return
        }

        // Load auth token into Retrofit
        RetrofitClient.setAuthToken(sessionManager.getAuthToken())

        setContentView(R.layout.activity_dashboard_with_drawer)

        // Setup navigation drawer with page title
        setupNavigationDrawer(R.id.toolbar, "Dashboard")

        // Setup logout button
        findViewById<ImageButton>(R.id.btnLogout).setOnClickListener {
            logout()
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

        findViewById<MaterialCardView>(R.id.cardExpenses).setOnClickListener {
            startActivity(Intent(this, ExpenseActivity::class.java))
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

        // Check if currently syncing
        val isSyncing = AutoSyncManager.getSyncStatus(this)

        tvSyncStatus.text = when {
            isSyncing -> {
                tvSyncStatus.setTextColor(getColor(R.color.info_blue))
                "🔄 Syncing now..."
            }
            lastSync == 0L -> {
                tvSyncStatus.setTextColor(getColor(R.color.warning_yellow))
                "⏳ Auto-sync enabled - Waiting for data"
            }
            else -> {
                val date = Date(lastSync)
                val formatter = SimpleDateFormat("MMM dd, yyyy 'at' hh:mm a", Locale.getDefault())
                val timeDiff = System.currentTimeMillis() - lastSync
                val minutesAgo = timeDiff / (1000 * 60)

                when {
                    minutesAgo < 1 -> {
                        tvSyncStatus.setTextColor(getColor(R.color.success_green))
                        "✓ Just synced"
                    }
                    minutesAgo < 20 -> {
                        tvSyncStatus.setTextColor(getColor(R.color.success_green))
                        "✓ Synced $minutesAgo min ago"
                    }
                    else -> {
                        tvSyncStatus.setTextColor(getColor(R.color.secondaryTextColor))
                        "Last synced: ${formatter.format(date)}"
                    }
                }
            }
        }

        // Update button based on internet status
        val hasInternet = NetworkUtils.isNetworkAvailable(this)
        btnSync.text = if (hasInternet) "Sync with Server" else "Sync (Waiting for internet)"
        btnSync.isEnabled = hasInternet

        // Show auto-sync info
        if (!isSyncing && hasInternet) {
            tvSyncStatus.append("\n💡 Auto-sync: Every 15 min & after changes")
        }
    }

    override fun onResume() {
        super.onResume()
        updateSyncStatus()
        startStatusUpdates()
    }

    override fun onPause() {
        super.onPause()
        stopStatusUpdates()
    }

    private fun startStatusUpdates() {
        statusUpdateHandler.postDelayed(object : Runnable {
            override fun run() {
                updateSyncStatus()
                statusUpdateHandler.postDelayed(this, 30000) // Update every 30 seconds (reduced from 5 for battery efficiency)
            }
        }, 30000)
    }

    private fun stopStatusUpdates() {
        statusUpdateHandler.removeCallbacksAndMessages(null)
    }
}
