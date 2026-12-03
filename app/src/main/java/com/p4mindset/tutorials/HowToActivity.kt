package com.p4mindset.tutorials

import android.os.Bundle
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat

/** Static, offline guide: tap a heading to expand / collapse it. */
class HowToActivity : BaseNavigationActivity() {
    override val favoriteKey: String? = "howto"

    private val topics = listOf(
        "Getting started" to "1. Pick the academic year with the chip next to the page title - every list and total follows it.\n" +
            "2. Add a Batch first (with its teacher), then add Students into it.\n" +
            "3. The star in the top bar pins a screen to your Dashboard shortcuts.",
        "Admitting a student" to "Students > + . Fill name, contact, batch and fees.\n" +
            "If an Offer applies, pick it: the fee you type is the LIST fee and the app shows the discount and the net fee. " +
            "Offers are created by the admin on the web app.\nTap a student row to see details, payments and attendance.",
        "Collecting fees" to "Collect Fees > choose the student > enter the amount and mode. A receipt number is generated. " +
            "Pending is always net fee minus paid. Fee Collection History lists every payment; a wrong entry can be voided.",
        "Enquiries (new leads)" to "Enquiries > + records a walk-in or call: child, parent, phone, source, next follow-up date.\n" +
            "Open an enquiry to add a follow-up note, mark it Lost (a reason is required), edit it, or Convert to admission - " +
            "that opens the student form pre-filled. The app warns if the phone number already exists, but still lets you save.\n" +
            "Use the 'Follow-ups due' filter every morning. Enquiries need internet.",
        "Attendance" to "Attendance > pick batch and date > tick who is present > Save. Reports show percentage per student and batch.",
        "Expenses" to "Expenses > + to record rent, salary, stationery etc. with category and mode. Reports show expense totals by category.",
        "Cancelling / deleting" to "Cancel admission (student leaves): pending fees are written off, paid money stays on record, and it can be reinstated.\n" +
            "Delete moves a record to Recovery (Admin menu) where it can be restored.",
        "Working offline" to "Students, fees, attendance and expenses save on the phone and sync automatically when the internet is back. " +
            "Enquiries and the offers list need a connection (offers are remembered once loaded).",
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_simple_page)
        setupNavigationDrawer(R.id.toolbar, "How to use")
        val content = findViewById<LinearLayout>(R.id.content)
        val dp = resources.displayMetrics.density
        topics.forEachIndexed { i, (title, body) ->
            val bodyView = TextView(this).apply {
                text = body; textSize = 14f; visibility = if (i == 0) View.VISIBLE else View.GONE
                setTextColor(ContextCompat.getColor(context, R.color.secondaryTextColor))
                setPadding((16 * dp).toInt(), 0, (16 * dp).toInt(), (14 * dp).toInt())
            }
            val head = TextView(this).apply {
                text = (if (i == 0) "▾  " else "▸  ") + title; textSize = 16f
                setTypeface(typeface, android.graphics.Typeface.BOLD)
                setTextColor(ContextCompat.getColor(context, R.color.primaryDarkColor))
                setPadding((16 * dp).toInt(), (14 * dp).toInt(), (16 * dp).toInt(), (14 * dp).toInt())
                setOnClickListener {
                    val open = bodyView.visibility != View.VISIBLE
                    bodyView.visibility = if (open) View.VISIBLE else View.GONE
                    text = (if (open) "▾  " else "▸  ") + title
                }
            }
            content.addView(LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                addView(head); addView(bodyView)
            }, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = (8 * dp).toInt() })
        }
    }
}
