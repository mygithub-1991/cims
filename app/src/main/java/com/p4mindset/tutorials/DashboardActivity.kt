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
        mapOf(R.id.cardFeeHistory to FeeListActivity::class.java, R.id.cardPendingFees to PendingFeesActivity::class.java,
            R.id.cardEnquiries to EnquiryActivity::class.java, R.id.cardAbsentees to AbsenteesActivity::class.java,
            R.id.cardParentUpdates to ParentUpdatesActivity::class.java, R.id.cardUsers to UserManagementActivity::class.java).forEach { (id, cls) ->
            findViewById<MaterialCardView>(id).setOnClickListener { startActivity(Intent(this, cls)) }
        }
        if (com.p4mindset.tutorials.auth.Access.isParent(this)) {
            startActivity(Intent(this, ParentPortalActivity::class.java)); finish(); return
        }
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
        lifecycleScope.launch {
            com.p4mindset.tutorials.auth.Access.refresh(this@DashboardActivity)
            applyRoleToMenu(); applyRoleToTiles()
        }
        applyRoleToTiles()
        setupHeaderAndColumns()
        showTodayCollection()
        showFollowUpsDue()
        refreshFavorites()
    }

    private val starTiles = mapOf(
        R.id.starStudents to "students", R.id.starTeachers to "teachers", R.id.starBatches to "batches",
        R.id.starAttendance to "attendance", R.id.starFees to "fees", R.id.starExpenses to "expenses", R.id.starReports to "reports",
        R.id.starFeeHistory to "fee_history", R.id.starPendingFees to "pending_fees", R.id.starEnquiries to "enquiries",
        R.id.starAbsentees to "absentees", R.id.starParentUpdates to "parent_updates", R.id.starUsers to "users"
    )

    /** Stars on the tiles + the Favourites row at the top. */
    private fun refreshFavorites() {
        starTiles.forEach { (id, key) ->
            (allTiles.firstNotNullOfOrNull { it.findViewById<android.widget.ImageButton>(id) } ?: return@forEach).apply { // tiles hidden by role are detached from the grid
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

    /** "Logged in as ROLE" and the user's chosen number of tiles per row (1-4, remembered on this device). */
    private fun setupHeaderAndColumns() {
        val role = sessionManager.getUserData()?.role ?: ""
        findViewById<TextView>(R.id.tvRole).text = "Logged in as " + role.uppercase()
        val prefs = getSharedPreferences("dashboard", MODE_PRIVATE)
        val grid = findViewById<android.widget.GridLayout>(R.id.tileGrid)
        val label = findViewById<TextView>(R.id.tvTileColumns)
        fun apply(n: Int) { tileColumns = n; layoutTiles(); label.text = "Tiles per row: $n ▾" }
        apply(prefs.getInt("columns", 3))
        label.setOnClickListener {
            val opts = arrayOf("1", "2", "3", "4")
            androidx.appcompat.app.AlertDialog.Builder(this).setTitle("Tiles per row")
                .setSingleChoiceItems(opts, grid.columnCount - 1) { d, i -> prefs.edit().putInt("columns", i + 1).apply(); apply(i + 1); d.dismiss() }
                .setNegativeButton("Cancel", null).show()
        }
    }

    private var allTiles: List<android.view.View> = emptyList()
    private var tileColumns = 3
    private var allowedTiles: Set<Int>? = null

    /** Re-place only the tiles this role may open, so removed ones leave no gap in the grid. */
    private fun layoutTiles() {
        val grid = findViewById<android.widget.GridLayout>(R.id.tileGrid)
        if (allTiles.isEmpty()) allTiles = (0 until grid.childCount).map { grid.getChildAt(it) }
        grid.removeAllViews(); grid.columnCount = tileColumns
        allTiles.filter { allowedTiles?.contains(it.id) ?: true }.forEach { grid.addView(it) }
    }

    private fun applyRoleToTiles() {
        // (tile, module, needs write): Collect Fees records payments, so read-only roles do not get it
        val rules = listOf(Triple(R.id.cardStudents, "students", false), Triple(R.id.cardTeachers, "teachers", false), Triple(R.id.cardBatches, "batches", false),
            Triple(R.id.cardAttendance, "attendance", false), Triple(R.id.cardFees, "fee_records", true), Triple(R.id.cardExpenses, "expenses", false),
            Triple(R.id.cardReports, "reports", false), Triple(R.id.cardFeeHistory, "fee_records", false), Triple(R.id.cardPendingFees, "fee_records", false),
            Triple(R.id.cardEnquiries, "enquiries", false), Triple(R.id.cardAbsentees, "attendance", false), Triple(R.id.cardParentUpdates, "fee_records", false),
            Triple(R.id.cardUsers, "users", false))
        allowedTiles = rules.filter { (_, m, w) -> com.p4mindset.tutorials.auth.Access.can(this, m, w) }.map { it.first }.toSet()
        layoutTiles()
        val ok = com.p4mindset.tutorials.auth.Access.can(this, "fee_records")
        findViewById<TextView>(R.id.tvTodayCollection).visibility = if (ok) android.view.View.VISIBLE else android.view.View.GONE
    }

    // online-only: hidden when offline or the call fails
    private fun showFollowUpsDue() {
        val tv = findViewById<TextView>(R.id.tvFollowUpsDue)
        if (!com.p4mindset.tutorials.auth.Access.can(this, "enquiries")) { tv.visibility = android.view.View.GONE; return }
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
