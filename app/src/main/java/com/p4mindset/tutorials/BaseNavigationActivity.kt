package com.p4mindset.tutorials

import android.content.Intent
import android.os.Bundle
import android.view.MenuItem
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.ActionBarDrawerToggle
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.core.view.GravityCompat
import androidx.drawerlayout.widget.DrawerLayout
import com.google.android.material.navigation.NavigationView
import com.p4mindset.tutorials.auth.SessionManager

/**
 * Base activity with navigation drawer functionality
 * All activities should extend this to get consistent navigation
 */
abstract class BaseNavigationActivity : AppCompatActivity(), NavigationView.OnNavigationItemSelectedListener {

    protected lateinit var drawerLayout: DrawerLayout
    private lateinit var navigationView: NavigationView
    private lateinit var toggle: ActionBarDrawerToggle

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        com.p4mindset.tutorials.sync.SyncEvents.completed.observe(this) { onDataSynced() }
        com.p4mindset.tutorials.utils.AcademicYear.changed.observe(this) {
            invalidateOptionsMenu()
            onDataSynced()
        }
    }

    /**
     * Call this after setContentView in child activities
     * Pass the toolbar ID from the child layout and page title
     */
    protected fun setupNavigationDrawer(toolbarId: Int, pageTitle: String) {
        // Setup toolbar
        val toolbar = findViewById<Toolbar>(toolbarId)
        setSupportActionBar(toolbar)
        addTitleAndYear(toolbar, pageTitle)

        // Setup drawer layout
        drawerLayout = findViewById(R.id.drawer_layout)
        navigationView = findViewById(R.id.nav_view)
        navigationView.setNavigationItemSelectedListener(this)

        // Setup toggle button
        toggle = ActionBarDrawerToggle(
            this,
            drawerLayout,
            toolbar,
            R.string.navigation_drawer_open,
            R.string.navigation_drawer_close
        )
        drawerLayout.addDrawerListener(toggle)
        toggle.syncState()

        // Setup header info (optional - can show user name, etc.)
        setupNavigationHeader()
        applyRoleToMenu()

        // Highlight current menu item
        highlightCurrentMenuItem()

        // Handle back button to close drawer if open
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (drawerLayout.isDrawerOpen(GravityCompat.START)) {
                    drawerLayout.closeDrawer(GravityCompat.START)
                } else {
                    isEnabled = false
                    onBackPressedDispatcher.onBackPressed()
                }
            }
        })
    }

    /** Screens override this to reload their list after a background sync brought in changes. */
    protected open fun onDataSynced() {}

    private var lastForegroundSync = 0L

    override fun onResume() {
        super.onResume()
        // Pick up changes made elsewhere (web / server) when the user comes back to the app
        val now = System.currentTimeMillis()
        if (now - lastForegroundSync > 60_000L) {
            lastForegroundSync = now
            com.p4mindset.tutorials.sync.AutoSyncManager.triggerSyncInBackground(this)
        }
    }

    override fun onCreateOptionsMenu(menu: android.view.Menu): Boolean {
        menuInflater.inflate(R.menu.toolbar_actions, menu)
        return true
    }

    override fun onPrepareOptionsMenu(menu: android.view.Menu): Boolean {
        updateYearView()
        com.p4mindset.tutorials.utils.Favorites.styleMenu(this, menu, favoriteKey)
        return super.onPrepareOptionsMenu(menu)
    }

    /** Key in [com.p4mindset.tutorials.utils.Favorites.ALL] when this screen can be starred; null = no star. */
    protected open val favoriteKey: String? = null

    private var yearView: TextView? = null

    /** Page title followed directly by the academic-year picker (menu items can only sit at the right end). */
    private fun addTitleAndYear(toolbar: Toolbar, pageTitle: String) {
        supportActionBar?.setDisplayShowTitleEnabled(false)
        val dp = resources.displayMetrics.density
        val title = TextView(this).apply {
            text = pageTitle
            setTextColor(android.graphics.Color.WHITE)
            textSize = 18f
            maxLines = 1
            ellipsize = android.text.TextUtils.TruncateAt.END
        }
        val year = TextView(this).apply {
            setTextColor(android.graphics.Color.WHITE)
            textSize = 14f
            maxLines = 1
            setPadding((10 * dp).toInt(), (4 * dp).toInt(), (10 * dp).toInt(), (4 * dp).toInt())
            setBackgroundResource(R.drawable.bg_year_chip)
            setOnClickListener { showYearPicker() }
        }
        yearView = year
        if (com.p4mindset.tutorials.auth.Access.isParent(this)) year.visibility = android.view.View.GONE // parents see every year of their child
        val row = android.widget.LinearLayout(this).apply {
            orientation = android.widget.LinearLayout.HORIZONTAL
            gravity = android.view.Gravity.CENTER_VERTICAL
            addView(title, android.widget.LinearLayout.LayoutParams(android.view.ViewGroup.LayoutParams.WRAP_CONTENT, android.view.ViewGroup.LayoutParams.WRAP_CONTENT).apply { marginEnd = (8 * dp).toInt() })
            addView(year)
        }
        toolbar.addView(row, Toolbar.LayoutParams(android.view.ViewGroup.LayoutParams.WRAP_CONTENT, android.view.ViewGroup.LayoutParams.WRAP_CONTENT, android.view.Gravity.START or android.view.Gravity.CENTER_VERTICAL))
        updateYearView()
    }

    private fun updateYearView() {
        yearView?.text = com.p4mindset.tutorials.utils.AcademicYear.short(com.p4mindset.tutorials.utils.AcademicYear.selected) + " \u25BE"
    }

    private fun showYearPicker() {
        val years = com.p4mindset.tutorials.utils.AcademicYear.allYears(this)
        val current = years.indexOf(com.p4mindset.tutorials.utils.AcademicYear.selected)
        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("Academic year")
            .setSingleChoiceItems(years.toTypedArray(), current) { dialog, which ->
                com.p4mindset.tutorials.utils.AcademicYear.select(this, years[which])
                dialog.dismiss()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (com.p4mindset.tutorials.utils.Favorites.onMenuClick(this, item, favoriteKey)) return true
        if (item.itemId == R.id.action_logout) {
            showLogoutConfirmation()
            return true
        }
        if (item.itemId == R.id.action_theme) {
            val mode = com.p4mindset.tutorials.utils.ThemeMode.cycle(this)
            android.widget.Toast.makeText(
                this, "Theme: ${com.p4mindset.tutorials.utils.ThemeMode.label(mode)}", android.widget.Toast.LENGTH_SHORT
            ).show()
            return true
        }
        return super.onOptionsItemSelected(item)
    }

    /**
     * Show confirmation dialog before logout
     */
    private fun showLogoutConfirmation() {
        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("Logout")
            .setMessage("Are you sure you want to logout?")
            .setPositiveButton("Yes") { _, _ ->
                logout()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    /** Show only what this role may open (module levels come from the server; admin sees everything). */
    protected fun applyRoleToMenu() {
        val menu = navigationView.menu
        val parent = com.p4mindset.tutorials.auth.Access.isParent(this)
        val rules = mapOf(
            R.id.nav_students to ("students" to false), R.id.nav_teachers to ("teachers" to false),
            R.id.nav_batches to ("batches" to false), R.id.nav_attendance to ("attendance" to false),
            R.id.nav_fees to ("fee_records" to true), R.id.nav_fee_list to ("fee_records" to false),
            R.id.nav_parent_updates to ("fee_records" to false), R.id.nav_absentees to ("attendance" to false),
            R.id.nav_pending_fees to ("fee_records" to false), R.id.nav_enquiries to ("enquiries" to false),
            R.id.nav_expenses to ("expenses" to false), R.id.nav_reports to ("reports" to false),
            R.id.nav_recovery to ("recovery" to false), R.id.nav_hard_delete_audit to ("users" to false),
            R.id.nav_users to ("users" to false),
        )
        rules.forEach { (id, r) -> menu.findItem(id)?.isVisible = !parent && com.p4mindset.tutorials.auth.Access.can(this, r.first, r.second) }
        menu.findItem(R.id.nav_dashboard)?.isVisible = !parent
        menu.findItem(R.id.nav_my_children)?.isVisible = parent
    }

    /**
     * Setup navigation header with user info
     */
    private fun setupNavigationHeader() {
        val headerView = navigationView.getHeaderView(0)
        val tvHeaderTitle = headerView.findViewById<TextView>(R.id.nav_header_title)
        val tvHeaderSubtitle = headerView.findViewById<TextView>(R.id.nav_header_subtitle)

        tvHeaderTitle?.text = "P4 Mindset Tutorials"
        tvHeaderSubtitle?.text = "Coaching Management System"
    }

    /**
     * Highlight the current menu item based on activity
     */
    private fun highlightCurrentMenuItem() {
        val currentItem = when (this::class.java.simpleName) {
            "DashboardActivity" -> R.id.nav_dashboard
            "StudentListActivity" -> R.id.nav_students
            "TeacherListActivity" -> R.id.nav_teachers
            "BatchListActivity" -> R.id.nav_batches
            "AttendanceActivity" -> R.id.nav_attendance
            "FeeActivity" -> R.id.nav_fees
            "FeeListActivity" -> R.id.nav_fee_list
            "ExpenseActivity" -> R.id.nav_expenses
            "ReportsActivity" -> R.id.nav_reports
            "EnquiryActivity" -> R.id.nav_enquiries
            "ParentPortalActivity" -> R.id.nav_my_children
            "UserManagementActivity" -> R.id.nav_users
            "PendingFeesActivity" -> R.id.nav_pending_fees
            "AbsenteesActivity" -> R.id.nav_absentees
            "ParentUpdatesActivity" -> R.id.nav_parent_updates
            "HowToActivity" -> R.id.nav_howto
            "RecoveryActivity" -> R.id.nav_recovery
            "HardDeleteAuditActivity" -> R.id.nav_hard_delete_audit
            else -> R.id.nav_dashboard
        }
        navigationView.setCheckedItem(currentItem)
    }

    override fun onNavigationItemSelected(item: MenuItem): Boolean {
        val currentActivity = this::class.java.simpleName

        when (item.itemId) {
            R.id.nav_dashboard -> {
                if (currentActivity != "DashboardActivity") {
                    startActivity(Intent(this, DashboardActivity::class.java))
                }
            }
            R.id.nav_students -> {
                if (currentActivity != "StudentListActivity") {
                    startActivity(Intent(this, StudentListActivity::class.java))
                }
            }
            R.id.nav_teachers -> {
                if (currentActivity != "TeacherListActivity") {
                    startActivity(Intent(this, TeacherListActivity::class.java))
                }
            }
            R.id.nav_batches -> {
                if (currentActivity != "BatchListActivity") {
                    startActivity(Intent(this, BatchListActivity::class.java))
                }
            }
            R.id.nav_attendance -> {
                if (currentActivity != "AttendanceActivity") {
                    startActivity(Intent(this, AttendanceActivity::class.java))
                }
            }
            R.id.nav_fees -> {
                if (currentActivity != "FeeActivity") {
                    startActivity(Intent(this, FeeActivity::class.java))
                }
            }
            R.id.nav_fee_list -> {
                if (currentActivity != "FeeListActivity") {
                    startActivity(Intent(this, FeeListActivity::class.java))
                }
            }
            R.id.nav_expenses -> {
                if (currentActivity != "ExpenseActivity") {
                    startActivity(Intent(this, ExpenseActivity::class.java))
                }
            }
            R.id.nav_reports -> {
                if (currentActivity != "ReportsActivity") {
                    startActivity(Intent(this, ReportsActivity::class.java))
                }
            }
            R.id.nav_recovery -> {
                if (currentActivity != "RecoveryActivity") {
                    startActivity(Intent(this, RecoveryActivity::class.java))
                }
            }
            R.id.nav_hard_delete_audit -> {
                if (currentActivity != "HardDeleteAuditActivity") {
                    startActivity(Intent(this, HardDeleteAuditActivity::class.java))
                }
            }
            R.id.nav_parent_updates -> {
                if (currentActivity != "ParentUpdatesActivity") startActivity(Intent(this, ParentUpdatesActivity::class.java))
            }
            R.id.nav_absentees -> {
                if (currentActivity != "AbsenteesActivity") startActivity(Intent(this, AbsenteesActivity::class.java))
            }
            R.id.nav_pending_fees -> {
                if (currentActivity != "PendingFeesActivity") startActivity(Intent(this, PendingFeesActivity::class.java))
            }
            R.id.nav_my_children -> {
                if (currentActivity != "ParentPortalActivity") startActivity(Intent(this, ParentPortalActivity::class.java))
            }
            R.id.nav_users -> {
                if (currentActivity != "UserManagementActivity") startActivity(Intent(this, UserManagementActivity::class.java))
            }
            R.id.nav_enquiries -> {
                if (currentActivity != "EnquiryActivity") startActivity(Intent(this, EnquiryActivity::class.java))
            }
            R.id.nav_howto -> {
                if (currentActivity != "HowToActivity") startActivity(Intent(this, HowToActivity::class.java))
            }
            R.id.nav_logout -> {
                logout()
            }
        }

        drawerLayout.closeDrawer(GravityCompat.START)
        return true
    }

    protected fun logout() {
        // Clear session data
        val sessionManager = SessionManager(this)
        sessionManager.clearSession()

        // Navigate to login
        val intent = Intent(this, LoginActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        finish()
    }

    protected fun navigateToLogin() {
        logout()
    }

    /**
     * Show or hide navigation drawer
     * Can be called from child activities to disable drawer on certain screens
     */
    protected fun setDrawerEnabled(enabled: Boolean) {
        if (enabled) {
            drawerLayout.setDrawerLockMode(DrawerLayout.LOCK_MODE_UNLOCKED)
            toggle.isDrawerIndicatorEnabled = true
        } else {
            drawerLayout.setDrawerLockMode(DrawerLayout.LOCK_MODE_LOCKED_CLOSED)
            toggle.isDrawerIndicatorEnabled = false
        }
    }
}
