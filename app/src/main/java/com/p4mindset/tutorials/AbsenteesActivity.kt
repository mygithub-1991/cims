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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Students who missed their latest MIN_STREAK+ classes in a row (last 30 days). Tap a card to message the parent. */
class AbsenteesActivity : BaseNavigationActivity() {
    override val favoriteKey: String? = "absentees"

    private class Row(val s: Student, val streak: Int, val since: Long)

    private lateinit var content: LinearLayout
    private lateinit var searchView: SearchView
    private var all: List<Row> = emptyList()
    private val fmt = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
    private val minStreak = 2
    private val days = 30L

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_simple_page)
        setupNavigationDrawer(R.id.toolbar, "Absentees")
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
            all = withContext(Dispatchers.IO) {
                val dao = AppDatabase.getDatabase(this@AbsenteesActivity).appDao()
                val now = System.currentTimeMillis()
                val byId = dao.getAllStudents().associateBy { it.id }
                dao.getAttendanceBetweenDates(now - days * 86400000, now).groupBy { it.studentId }.mapNotNull { (id, recs) ->
                    val s = byId[id] ?: return@mapNotNull null
                    val sorted = recs.sortedByDescending { it.date }
                    val n = sorted.takeWhile { !it.isPresent }.size
                    if (n >= minStreak) Row(s, n, sorted[n - 1].date) else null
                }.sortedByDescending { it.streak }
            }
            render()
        }
    }

    private fun render() {
        content.removeAllViews()
        val gray = ContextCompat.getColor(this, R.color.textColorLight)
        val q = searchView.query.toString().trim().lowercase()
        val list = all.filter { q.isEmpty() || it.s.name.lowercase().contains(q) || it.s.rollNumber.lowercase().contains(q) || it.s.contactNumber.contains(q) }
        content.addView(TextView(this).apply { text = "${list.size} absentees  ·  missed $minStreak+ classes in a row"; textSize = 13f; setTextColor(gray); setPadding(dp(4), dp(8), dp(4), dp(12)) })
        if (list.isEmpty()) content.addView(TextView(this).apply { text = "No absentees"; setTextColor(gray); setPadding(dp(8), dp(24), dp(8), 0) })
        list.forEach { r ->
            content.addView(MaterialCardView(this).apply {
                radius = resources.getDimension(R.dimen.card_corner_radius); cardElevation = resources.getDimension(R.dimen.card_elevation)
                setCardBackgroundColor(ContextCompat.getColor(context, R.color.card_background))
                isClickable = true; isFocusable = true
                setOnClickListener { remind(r) }
                addView(LinearLayout(context).apply {
                    orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(12), dp(16), dp(12))
                    addView(TextView(context).apply { text = r.s.name; textSize = 17f; setTextColor(ContextCompat.getColor(context, R.color.secondaryTextColor)); setTypeface(typeface, android.graphics.Typeface.BOLD) })
                    addView(TextView(context).apply { text = "Roll: ${r.s.rollNumber}  ·  Phone: ${r.s.contactNumber}"; textSize = 13f; setTextColor(gray) })
                    addView(TextView(context).apply { text = "Missed ${r.streak} in a row since ${fmt.format(Date(r.since))}  ·  tap to message"; textSize = 13f; setTextColor(0xFFC62828.toInt()) })
                })
            }, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(12) })
        }
    }

    private fun remind(r: Row) {
        val digits = r.s.contactNumber.filter { it.isDigit() }
        if (digits.isEmpty()) { Toast.makeText(this, "No phone number", Toast.LENGTH_SHORT).show(); return }
        val msg = "Dear Parent, ${r.s.name} (${r.s.rollNumber}) has been absent for the last ${r.streak} classes at P4 Mindset Tutorials. Please let us know if everything is fine. Thank you."
        val to = if (digits.length == 10) "91$digits" else digits
        try { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$to?text=" + Uri.encode(msg)))) }
        catch (e: Exception) { Toast.makeText(this, "Could not open WhatsApp", Toast.LENGTH_SHORT).show() }
    }
}
