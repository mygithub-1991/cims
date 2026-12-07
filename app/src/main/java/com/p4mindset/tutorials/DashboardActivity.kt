package com.p4mindset.tutorials

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.Button
import android.widget.ImageButton
import android.widget.TextView
import androidx.activity.viewModels
import androidx.lifecycle.lifecycleScope
import com.google.android.material.card.MaterialCardView
import com.p4mindset.tutorials.api.RetrofitClient
import com.p4mindset.tutorials.auth.SessionManager
import com.p4mindset.tutorials.presentation.dashboard.DashboardUiState
import com.p4mindset.tutorials.presentation.dashboard.DashboardViewModel
import com.p4mindset.tutorials.utils.NetworkStatusBanner
import com.p4mindset.tutorials.utils.NetworkStatusHelper
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

/**
 * DashboardActivity - MVVM Pattern
 */
@AndroidEntryPoint
class DashboardActivity : BaseNavigationActivity() {

    private val viewModel: DashboardViewModel by viewModels()

    private lateinit var tvSyncStatus: TextView
    private lateinit var tvLastSync: TextView
    private lateinit var btnSync: Button
    private lateinit var cardSyncStatus: MaterialCardView
    private lateinit var networkStatusBanner: NetworkStatusBanner
    private lateinit var networkStatusHelper: NetworkStatusHelper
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

        // Initialize network status banner
        networkStatusBanner = findViewById(R.id.networkStatusBanner)
        networkStatusHelper = NetworkStatusHelper(this, networkStatusBanner)

        // Initialize sync components
        tvSyncStatus = findViewById(R.id.tvSyncStatus)
        tvLastSync = findViewById(R.id.tvLastSync)
        cardSyncStatus = findViewById(R.id.cardSyncStatus)
        btnSync = findViewById(R.id.btnSync)

        setupObservers()
        setupSyncButton()
        setupSyncStatusCard()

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

    private fun setupObservers() {
        viewModel.uiState.observe(this) { state ->
            when (state) {
                is DashboardUiState.Ready -> {
                    btnSync.isEnabled = true
                }
                is DashboardUiState.Syncing -> {
                    btnSync.isEnabled = false
                    btnSync.text = "Syncing..."
                    tvSyncStatus.text = "Synchronizing data..."
                }
                is DashboardUiState.SyncSuccess -> {
                    btnSync.isEnabled = true
                    ToastHelper.success(this, state.message)
                }
                is DashboardUiState.SyncError -> {
                    btnSync.isEnabled = true
                    ToastHelper.error(this, state.message)
                }
            }
        }

        viewModel.syncStatusInfo.observe(this) { info ->
            tvSyncStatus.text = info.statusText
            tvLastSync.text = info.lastSyncText
            btnSync.text = info.buttonText
            btnSync.isEnabled = info.buttonEnabled
            tvSyncStatus.setTextColor(getColor(info.statusColor))
        }
    }

    private fun setupSyncButton() {
        btnSync.setOnClickListener {
            viewModel.performSync()
        }
    }

    private fun setupSyncStatusCard() {
        cardSyncStatus.setOnClickListener {
            // Show confirmation dialog
            android.app.AlertDialog.Builder(this)
                .setTitle("Force Full Sync")
                .setMessage("This will re-download all data from the server. Continue?")
                .setPositiveButton("Yes") { _, _ ->
                    performFullSync()
                }
                .setNegativeButton("Cancel", null)
                .show()
        }
    }

    private fun performFullSync() {
        tvSyncStatus.text = "Performing full sync..."
        tvLastSync.text = "Downloading all data..."
        cardSyncStatus.isEnabled = false

        viewModel.performFullSync()

        cardSyncStatus.isEnabled = true
    }

    override fun onResume() {
        super.onResume()
        networkStatusHelper.startMonitoring()
        viewModel.updateSyncStatus()
        startStatusUpdates()
        showTodayCollection()
        showFollowUpsDue()
        refreshFavorites()
    }

    private val starTiles = mapOf(
        R.id.starStudents to "students", R.id.starTeachers to "teachers", R.id.starBatches to "batches",
        R.id.starAttendance to "attendance", R.id.starFees to "fees", R.id.starExpenses to "expenses", R.id.starReports to "reports"
    )

    /** Stars on the tiles + the Favourites row at the top. */
    private fun refreshFavorites() {
        starTiles.forEach { (id, key) ->
            findViewById<android.widget.ImageButton>(id).apply {
                val fav = com.p4mindset.tutorials.utils.Favorites.isFav(this@DashboardActivity, key)
                setImageResource(if (fav) R.drawable.ic_star_filled else R.drawable.ic_star_outline)
                contentDescription = (if (fav) "Remove " else "Add ") + com.p4mindset.tutorials.utils.Favorites.title(key) + (if (fav) " from favourites" else " to favourites")
                setOnClickListener {
                    com.p4mindset.tutorials.utils.Favorites.toggle(this@DashboardActivity, key)
                    refreshFavorites()
                }
            }
        }
        val items = com.p4mindset.tutorials.utils.Favorites.items(this)
        findViewById<android.view.View>(R.id.cardFavorites).visibility = if (items.isEmpty()) android.view.View.GONE else android.view.View.VISIBLE
        val group = findViewById<com.google.android.material.chip.ChipGroup>(R.id.chipFavorites)
        group.removeAllViews()
        items.forEach { item ->
            group.addView(com.google.android.material.chip.Chip(this).apply {
                text = item.title
                isClickable = true
                setOnClickListener { startActivity(item.build(this@DashboardActivity)) }
            })
        }
    }

    // online-only: hidden when offline or the call fails
    private fun showFollowUpsDue() {
        val tv = findViewById<TextView>(R.id.tvFollowUpsDue)
        lifecycleScope.launch {
            val n = try {
                com.p4mindset.tutorials.api.RetrofitClient.apiService
                    .getEnquiries(com.p4mindset.tutorials.utils.AcademicYear.selected, null, null, true).body()?.size
            } catch (e: Exception) { null }
            if (n == null) { tv.visibility = android.view.View.GONE; return@launch }
            tv.visibility = android.view.View.VISIBLE
            tv.text = "Enquiry follow-ups due: $n"
            tv.setTextColor(if (n > 0) 0xFFC62828.toInt() else androidx.core.content.ContextCompat.getColor(this@DashboardActivity, R.color.success_green))
            tv.setOnClickListener { startActivity(android.content.Intent(this@DashboardActivity, EnquiryActivity::class.java)) }
        }
    }

    private fun showTodayCollection() {
        val cal = java.util.Calendar.getInstance().apply {
            set(java.util.Calendar.HOUR_OF_DAY, 0); set(java.util.Calendar.MINUTE, 0)
            set(java.util.Calendar.SECOND, 0); set(java.util.Calendar.MILLISECOND, 0)
        }
        val start = cal.timeInMillis
        lifecycleScope.launch {
            val total = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                AppDatabase.getDatabase(this@DashboardActivity).appDao().getCollectedBetween(start, start + 24L * 3600 * 1000 - 1)
            }
            findViewById<TextView>(R.id.tvTodayCollection).text =
                "Today's collection: ₹" + String.format(java.util.Locale("en", "IN"), "%,.0f", total)
        }
    }

    override fun onPause() {
        super.onPause()
        networkStatusHelper.stopMonitoring()
        stopStatusUpdates()
    }

    private fun startStatusUpdates() {
        statusUpdateHandler.postDelayed(object : Runnable {
            override fun run() {
                viewModel.updateSyncStatus()
                statusUpdateHandler.postDelayed(this, 30000) // Update every 30 seconds
            }
        }, 30000)
    }

    private fun stopStatusUpdates() {
        statusUpdateHandler.removeCallbacksAndMessages(null)
    }
}
