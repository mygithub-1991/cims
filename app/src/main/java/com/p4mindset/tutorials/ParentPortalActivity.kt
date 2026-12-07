package com.p4mindset.tutorials

import android.os.Bundle
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.google.android.material.card.MaterialCardView
import com.p4mindset.tutorials.api.RetrofitClient
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// shortcut: online-only (a parent has no local copy of the institute's data), upgrade if parents need offline receipts.
/** What a parent sees: only their own children's attendance, fees and receipts. */
class ParentPortalActivity : BaseNavigationActivity() {
    private lateinit var content: LinearLayout
    private val money = NumberFormat.getCurrencyInstance(Locale("en", "IN"))
    private val fmt = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_simple_page)
        setupNavigationDrawer(R.id.toolbar, "My Children")
        content = findViewById(R.id.content)
        findViewById<LinearLayout>(R.id.top).setPadding(0, 0, 0, 0)
    }

    override fun onResume() { super.onResume(); load() }

    private fun note(text: String) {
        content.addView(TextView(this).apply { this.text = text; setTextColor(ContextCompat.getColor(context, R.color.textColorLight)); setPadding(dp(8), dp(24), dp(8), 0) })
    }

    /** In-app notification: notices from the institute, unseen ones marked NEW (swap for push once Firebase is set up). */
    private suspend fun showAnnouncements(gray: Int) {
        val list = try { RetrofitClient.apiService.getAnnouncements().body().orEmpty().take(5) } catch (e: Exception) { return }
        val prefs = getSharedPreferences("announcements", MODE_PRIVATE)
        val seen = prefs.getInt("seen_id", 0)
        content.addView(MaterialCardView(this).apply {
            radius = resources.getDimension(R.dimen.card_corner_radius); cardElevation = resources.getDimension(R.dimen.card_elevation)
            setCardBackgroundColor(ContextCompat.getColor(context, R.color.card_background))
            addView(LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(12), dp(16), dp(12))
                addView(TextView(context).apply { text = "Announcements"; textSize = 17f; setTypeface(typeface, android.graphics.Typeface.BOLD); setTextColor(ContextCompat.getColor(context, R.color.secondaryTextColor)) })
                if (list.isEmpty()) addView(TextView(context).apply { text = "No announcements yet."; textSize = 13f; setTextColor(gray); setPadding(0, dp(6), 0, 0) })
                list.forEach { a ->
                    addView(TextView(context).apply {
                        text = (if (a.id > seen) "NEW  " else "") + a.title; textSize = 15f; setTypeface(typeface, android.graphics.Typeface.BOLD)
                        setTextColor(if (a.id > seen) ContextCompat.getColor(context, R.color.primaryColor) else ContextCompat.getColor(context, R.color.secondaryTextColor)); setPadding(0, dp(10), 0, 0)
                    })
                    addView(TextView(context).apply { text = a.message; textSize = 13f; setTextColor(gray) })
                    addView(TextView(context).apply { text = fmt.format(Date(a.createdAt)); textSize = 11f; setTextColor(gray) })
                }
            })
        }, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(12) })
        if (list.isNotEmpty()) prefs.edit().putInt("seen_id", list.maxOf { it.id }).apply()
    }

    private fun load() {
        lifecycleScope.launch {
            content.removeAllViews()
            val r = try { RetrofitClient.apiService.getMyChildren() } catch (e: Exception) { note("No connection - this page needs internet"); return@launch }
            val list = r.body()
            if (!r.isSuccessful || list == null) { note("Could not load (${r.code()})"); return@launch }
            val gray = ContextCompat.getColor(this@ParentPortalActivity, R.color.textColorLight)
            showAnnouncements(gray)
            if (list.isEmpty()) { note("No children are linked to your login yet. Please ask the institute office."); return@launch }
            list.forEach { c ->
                content.addView(MaterialCardView(this@ParentPortalActivity).apply {
                    radius = resources.getDimension(R.dimen.card_corner_radius); cardElevation = resources.getDimension(R.dimen.card_elevation)
                    setCardBackgroundColor(ContextCompat.getColor(context, R.color.card_background))
                    addView(LinearLayout(context).apply {
                        orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(12), dp(16), dp(12))
                        fun line(t: String, size: Float = 13f, color: Int = gray, bold: Boolean = false) = addView(TextView(context).apply {
                            text = t; textSize = size; setTextColor(color); if (bold) setTypeface(typeface, android.graphics.Typeface.BOLD)
                        })
                        line(c.name, 17f, ContextCompat.getColor(context, R.color.secondaryTextColor), true)
                        line("Roll ${c.rollNumber}" + (c.batch?.let { "  ·  $it" } ?: ""))
                        val a = c.attendance30d
                        line("Attendance, last 30 days: " + if (a.total > 0) "${a.present} of ${a.total} classes (${a.present * 100 / a.total}%)" else "not recorded")
                        c.years.forEach { y ->
                            line("")
                            line(y.academicYear + "  ·  " + if (y.pending > 0) "Pending ${money.format(y.pending)}" else "Fully paid",
                                14f, if (y.pending > 0) 0xFFC62828.toInt() else ContextCompat.getColor(context, R.color.success_green), true)
                            line("${money.format(y.paidFees)} paid of ${money.format(y.totalFees)}")
                            y.payments.forEach { p -> line("${fmt.format(Date(p.date))}  ·  ${p.receiptId}  ·  ${p.method}  ·  ${money.format(p.amount)}") }
                        }
                    })
                }, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(12) })
            }
        }
    }
}
