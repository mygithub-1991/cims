package com.p4mindset.tutorials

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.widget.SearchView
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.google.android.material.card.MaterialCardView
import com.p4mindset.tutorials.data.ResultWrapper
import com.p4mindset.tutorials.data.repository.StudentRepository
import com.p4mindset.tutorials.utils.AcademicYear
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.NumberFormat
import java.util.Locale
import javax.inject.Inject

/** Monthly attendance + fee summary per student; tap a card to send it to the parent on WhatsApp. */
@AndroidEntryPoint
class ParentUpdatesActivity : BaseNavigationActivity() {
    override val favoriteKey: String? = "parent_updates"

    private class Row(val sf: StudentWithFees, val present: Int, val total: Int) {
        val pct get() = if (total > 0) present * 100 / total else null
    }

    @Inject lateinit var students: StudentRepository
    private lateinit var content: LinearLayout
    private lateinit var searchView: SearchView
    private var all: List<Row> = emptyList()
    private val money = NumberFormat.getCurrencyInstance(Locale("en", "IN"))
    private val days = 30L

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_simple_page)
        setupNavigationDrawer(R.id.toolbar, "Parent Updates")
        content = findViewById(R.id.content)
        val top = findViewById<LinearLayout>(R.id.top)
        top.setPadding(0, 0, 0, 0)
        searchView = SearchView(this).apply {
            setIconifiedByDefault(false); queryHint = "Search by name, roll number or phone..."
            setBackgroundColor(ContextCompat.getColor(context, R.color.card_background)); elevation = dp(2).toFloat()
            setOnQueryTextListener(object : SearchView.OnQueryTextListener {
                override fun onQueryTextSubmit(q: String?) = false.also { render() }
                override fun onQueryTextChange(q: String?) = false.also { render() }
            })
        }
        top.addView(searchView)
    }

    override fun onDataSynced() = load()
    override fun onResume() { super.onResume(); load() }

    private fun load() {
        if (!::content.isInitialized) return
        lifecycleScope.launch {
            val list = (students.getAllStudentsWithFees() as? ResultWrapper.Success)?.data.orEmpty()
            val now = System.currentTimeMillis()
            val att = withContext(Dispatchers.IO) {
                AppDatabase.getDatabase(this@ParentUpdatesActivity).appDao().getAttendanceBetweenDates(now - days * 86400000, now).groupBy { it.studentId }
            }
            all = list.map { sf -> val a = att[sf.student.id].orEmpty(); Row(sf, a.count { it.isPresent }, a.size) }
            render()
        }
    }

    private fun render() {
        content.removeAllViews()
        val gray = ContextCompat.getColor(this, R.color.textColorLight)
        val q = searchView.query.toString().trim().lowercase()
        val list = all.filter { q.isEmpty() || it.sf.student.name.lowercase().contains(q) || it.sf.student.rollNumber.lowercase().contains(q) || it.sf.student.contactNumber.contains(q) }
        content.addView(TextView(this).apply { text = "${list.size} students  ·  tap a card to send the monthly update"; textSize = 13f; setTextColor(gray); setPadding(dp(4), dp(8), dp(4), dp(12)) })
        if (list.isEmpty()) content.addView(TextView(this).apply { text = "No students"; setTextColor(gray); setPadding(dp(8), dp(24), dp(8), 0) })
        list.forEach { r ->
            val s = r.sf.student
            val due = maxOf(0.0, r.sf.remainingFees)
            content.addView(MaterialCardView(this).apply {
                radius = resources.getDimension(R.dimen.card_corner_radius); cardElevation = resources.getDimension(R.dimen.card_elevation)
                setCardBackgroundColor(ContextCompat.getColor(context, R.color.card_background))
                isClickable = true; isFocusable = true
                setOnClickListener { send(r) }
                addView(LinearLayout(context).apply {
                    orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(12), dp(16), dp(12))
                    addView(TextView(context).apply { text = s.name; textSize = 17f; setTextColor(ContextCompat.getColor(context, R.color.secondaryTextColor)); setTypeface(typeface, android.graphics.Typeface.BOLD) })
                    addView(TextView(context).apply { text = "Roll: ${s.rollNumber}  ·  Phone: ${s.contactNumber}"; textSize = 13f; setTextColor(gray) })
                    addView(TextView(context).apply {
                        text = "Attendance: " + (r.pct?.let { "${r.present}/${r.total} ($it%)" } ?: "not recorded") + "  ·  Fees pending: ${money.format(due)}"
                        textSize = 13f; setTextColor(if (due > 0) 0xFFC62828.toInt() else gray)
                    })
                })
            }, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(12) })
        }
    }

    private fun send(r: Row) {
        val s = r.sf.student
        val digits = s.contactNumber.filter { it.isDigit() }
        if (digits.isEmpty()) { Toast.makeText(this, "No phone number", Toast.LENGTH_SHORT).show(); return }
        val att = r.pct?.let { "${r.present} of ${r.total} classes ($it%)" } ?: "not recorded"
        val due = maxOf(0.0, r.sf.remainingFees)
        val fees = if (due > 0) "${money.format(due)} pending of ${money.format(s.totalFees)}" else "fully paid"
        val msg = "Dear Parent, monthly update for ${s.name} (${s.rollNumber}) from P4 Mindset Tutorials.\nAttendance, last $days days: $att.\nFees ${AcademicYear.selected}: $fees.\nThank you."
        val to = if (digits.length == 10) "91$digits" else digits
        try { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$to?text=" + Uri.encode(msg)))) }
        catch (e: Exception) { Toast.makeText(this, "Could not open WhatsApp", Toast.LENGTH_SHORT).show() }
    }
}
