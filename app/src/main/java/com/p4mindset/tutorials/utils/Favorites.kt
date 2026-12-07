package com.p4mindset.tutorials.utils

import android.content.Context
import android.content.Intent
import android.view.Menu
import android.view.MenuItem
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.p4mindset.tutorials.*

/** Screens the user can star; starred ones show up as quick buttons on the dashboard. */
object Favorites {

    data class Item(val key: String, val title: String, val build: (Context) -> Intent)

    private fun open(cls: Class<*>) = { c: Context -> Intent(c, cls) }
    private fun report(mode: String) = { c: Context -> Intent(c, ReportListActivity::class.java).putExtra(ReportListActivity.MODE, mode) }

    val ALL = listOf(
        Item("students", "Students", open(StudentListActivity::class.java)),
        Item("teachers", "Teachers", open(TeacherListActivity::class.java)),
        Item("batches", "Batches", open(BatchListActivity::class.java)),
        Item("attendance", "Attendance", open(AttendanceActivity::class.java)),
        Item("fees", "Fee collection", open(FeeActivity::class.java)),
        Item("expenses", "Expenses", open(ExpenseActivity::class.java)),
        Item("reports", "Reports", open(ReportsActivity::class.java)),
        Item("fee_history", "Fee collection history", open(FeeListActivity::class.java)),
        Item("fees_due", "Fees due list", report(ReportListActivity.FEES_DUE)),
        Item("cancellations", "Cancellations & refunds", report(ReportListActivity.CANCELLATIONS)),
        Item("analytics", "Monthly analytics", open(AnalyticsActivity::class.java)),
        Item("attendance_reports", "Attendance reports", open(AttendanceReportsActivity::class.java)),
        Item("expense_reports", "Expense reports", open(ExpenseReportsActivity::class.java)),
        Item("enquiries", "Enquiries", open(EnquiryActivity::class.java)),
        Item("pending_fees", "Pending fees", open(PendingFeesActivity::class.java)),
        Item("absentees", "Absentees", open(AbsenteesActivity::class.java)),
        Item("parent_updates", "Parent updates", open(ParentUpdatesActivity::class.java)),
        Item("users", "Users", open(UserManagementActivity::class.java)),
        Item("howto", "How to use", open(HowToActivity::class.java)),
        Item("recovery", "Recovery", open(RecoveryActivity::class.java)),
    )

    private fun prefs(c: Context) = c.applicationContext.getSharedPreferences("favorites", Context.MODE_PRIVATE)

    private fun keys(c: Context): List<String> =
        prefs(c).getString("keys", "")!!.split(",").filter { it.isNotBlank() }

    fun isFav(c: Context, key: String) = key in keys(c)

    /** Starred screens, in the order they were starred. */
    fun items(c: Context): List<Item> = keys(c).mapNotNull { k -> ALL.firstOrNull { it.key == k } }

    /** @return true when the screen is now a favourite */
    fun toggle(c: Context, key: String): Boolean {
        val now = keys(c).toMutableList()
        val added = if (key in now) { now.remove(key); false } else { now.add(key); true }
        prefs(c).edit().putString("keys", now.joinToString(",")).apply()
        return added
    }

    fun title(key: String) = ALL.firstOrNull { it.key == key }?.title ?: key

    // ---- toolbar star (used by every screen) ----
    fun styleMenu(c: Context, menu: Menu, key: String?) {
        val item = menu.findItem(com.p4mindset.tutorials.R.id.action_favorite) ?: return
        item.isVisible = key != null
        if (key == null) return
        val fav = isFav(c, key)
        item.setIcon(if (fav) com.p4mindset.tutorials.R.drawable.ic_star_filled else com.p4mindset.tutorials.R.drawable.ic_star_outline)
        item.title = if (fav) "Remove from favourites" else "Add to favourites"
    }

    /** @return true when the click was the star (and has been handled) */
    fun onMenuClick(activity: AppCompatActivity, item: MenuItem, key: String?): Boolean {
        if (item.itemId != com.p4mindset.tutorials.R.id.action_favorite) return false
        if (key != null) {
            val added = toggle(activity, key)
            Toast.makeText(activity, if (added) "Added to favourites" else "Removed from favourites", Toast.LENGTH_SHORT).show()
            activity.invalidateOptionsMenu()
        }
        return true
    }
}
