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
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale
import javax.inject.Inject

/** Students with fees still due (selected year), highest first. Tap a card to send a WhatsApp reminder. */
@AndroidEntryPoint
class PendingFeesActivity : BaseNavigationActivity() {
    override val favoriteKey: String? = "pending_fees"

    @Inject lateinit var students: StudentRepository
    private lateinit var content: LinearLayout
    private lateinit var searchView: SearchView
    private var all: List<StudentWithFees> = emptyList()
    private val money = NumberFormat.getCurrencyInstance(Locale("en", "IN"))

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_simple_page)
        setupNavigationDrawer(R.id.toolbar, "Pending Fees")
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
            all = (students.getAllStudentsWithFees() as? ResultWrapper.Success)?.data.orEmpty()
                .filter { it.remainingFees > 0 }.sortedByDescending { it.remainingFees }
            render()
        }
    }

    private fun render() {
        content.removeAllViews()
        val gray = ContextCompat.getColor(this, R.color.textColorLight)
        val q = searchView.query.toString().trim().lowercase()
        val list = all.filter { q.isEmpty() || it.student.name.lowercase().contains(q) || it.student.rollNumber.lowercase().contains(q) || it.student.contactNumber.contains(q) }
        content.addView(TextView(this).apply {
            text = "${list.size} students  ·  Total pending ${money.format(list.sumOf { it.remainingFees })}"
            textSize = 13f; setTextColor(gray); setPadding(dp(4), dp(8), dp(4), dp(12))
        })
        if (list.isEmpty()) content.addView(TextView(this).apply { text = "No pending fees"; setTextColor(gray); setPadding(dp(8), dp(24), dp(8), 0) })
        list.forEach { s ->
            content.addView(MaterialCardView(this).apply {
                radius = resources.getDimension(R.dimen.card_corner_radius); cardElevation = resources.getDimension(R.dimen.card_elevation)
                setCardBackgroundColor(ContextCompat.getColor(context, R.color.card_background))
                isClickable = true; isFocusable = true
                setOnClickListener { remind(s) }
                addView(LinearLayout(context).apply {
                    orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(12), dp(16), dp(12))
                    addView(TextView(context).apply { text = s.student.name; textSize = 17f; setTextColor(ContextCompat.getColor(context, R.color.secondaryTextColor)); setTypeface(typeface, android.graphics.Typeface.BOLD) })
                    addView(TextView(context).apply { text = "Roll: ${s.student.rollNumber}  ·  Phone: ${s.student.contactNumber}"; textSize = 13f; setTextColor(gray) })
                    addView(TextView(context).apply {
                        text = "Pending ${money.format(s.remainingFees)}  (paid ${money.format(s.paidFees)} of ${money.format(s.student.totalFees)})  ·  tap to remind"
                        textSize = 13f; setTextColor(0xFFC62828.toInt())
                    })
                })
            }, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(12) })
        }
    }

    private fun remind(s: StudentWithFees) {
        val digits = s.student.contactNumber.filter { it.isDigit() }
        if (digits.isEmpty()) { Toast.makeText(this, "No phone number", Toast.LENGTH_SHORT).show(); return }
        val msg = "Dear Parent, this is a reminder from P4 Mindset Tutorials. Fees pending for ${s.student.name} (${s.student.rollNumber}) for ${AcademicYear.selected}: ${money.format(s.remainingFees)}. Kindly pay at the earliest. Thank you."
        val to = if (digits.length == 10) "91$digits" else digits
        try { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$to?text=" + Uri.encode(msg)))) }
        catch (e: Exception) { Toast.makeText(this, "Could not open WhatsApp", Toast.LENGTH_SHORT).show() }
    }
}
