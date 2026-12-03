package com.p4mindset.tutorials

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.p4mindset.tutorials.sync.AutoSyncManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Read-only view of one student / teacher / batch / expense, opened by tapping a row in its list. */
class DetailActivity : AppCompatActivity() {

    companion object {
        const val KIND = "kind"
        const val ID = "id"
        fun open(context: Context, kind: String, id: Int) =
            context.startActivity(Intent(context, DetailActivity::class.java).putExtra(KIND, kind).putExtra(ID, id))
    }

    private class Row(val text: String, val sub: String? = null, val onClick: (() -> Unit)? = null)
    private class Action(val label: String, val onClick: () -> Unit)
    private class Detail(
        val title: String,
        val fields: List<Pair<String, String>>,
        val sections: List<Pair<String, List<Row>>> = emptyList(),
        val actions: List<Action> = emptyList()
    )

    private val dateFmt = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
    private fun money(v: Double) = "₹" + String.format(Locale("en", "IN"), "%,.0f", v)
    private fun color(id: Int) = ContextCompat.getColor(this, id)
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private val kind get() = intent.getStringExtra(KIND) ?: ""
    private val id get() = intent.getIntExtra(ID, 0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_detail)
        val toolbar = findViewById<Toolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)
        toolbar.setNavigationOnClickListener { finish() }
    }

    override fun onResume() {
        super.onResume()
        // reload on return so an edit made from here shows straight away
        lifecycleScope.launch {
            val detail = withContext(Dispatchers.IO) { load() }
            if (detail == null) { finish(); return@launch }
            render(detail)
        }
    }

    private suspend fun load(): Detail? {
        val dao = AppDatabase.getDatabase(this).appDao()
        return when (kind) {
            "student" -> student(dao)
            "teacher" -> teacher(dao)
            "batch" -> batch(dao)
            "expense" -> expense(dao)
            else -> null
        }
    }

    private suspend fun student(dao: AppDao): Detail? {
        val s = dao.getStudentById(id) ?: return null
        val paid = dao.getStudentPaidFees(s.id)
        val cancelled = s.cancelledAt != null
        val pending = com.p4mindset.tutorials.utils.FeeMath.pending(s.totalFees, paid, cancelled)
        val fees = dao.getFeesForStudent(s.id).sortedByDescending { it.date }
        val live = fees.filter { !it.isDeleted }
        val voided = fees.size - live.size
        val att = dao.getAttendanceForStudent(s.id)
        val status = when {
            s.isDeleted -> "Deleted" + (s.deleteReason?.let { ": $it" } ?: "")
            cancelled -> "Admission cancelled on ${dateFmt.format(Date(s.cancelledAt!!))}" + (s.cancelReason?.let { ": $it" } ?: "")
            else -> "Active"
        }
        val actions = mutableListOf<Action>()
        if (!s.isDeleted) {
            if (!cancelled) actions += Action("Edit") {
                startActivity(Intent(this, AddStudentActivity::class.java).putExtra("STUDENT_ID", s.id).putExtra("EDIT_MODE", true))
            }
            actions += Action("Payment history") {
                startActivity(Intent(this, FeeListActivity::class.java).putExtra(FeeListActivity.EXTRA_SEARCH, s.rollNumber))
            }
            if (cancelled) actions += Action("Reinstate admission") {
                lifecycleScope.launch {
                    withContext(Dispatchers.IO) { dao.reinstateStudent(s.id, System.currentTimeMillis()) }
                    AutoSyncManager.triggerSyncInBackground(this@DetailActivity)
                    onResume()
                }
            }
        }
        return Detail(
            title = s.name,
            fields = listOf(
                "Roll number" to s.rollNumber,
                "Contact" to s.contactNumber,
                "Batch" to (dao.getBatchById(s.batchId)?.name ?: "-"),
                "School" to (s.schoolId?.let { dao.getSchoolById(it)?.schoolName } ?: "-"),
                "Board" to (s.board ?: "-"),
                "Referred by" to (s.referredBy?.takeIf { it.isNotBlank() } ?: "-"),
                "Payment" to (s.paymentMode + (s.installmentType?.let { " ($it)" } ?: "")),
                "Offer" to (com.p4mindset.tutorials.utils.Offers.name(this, s.offerId) ?: "-"),
                "Academic year" to s.academicYear,
                "Status" to status,
                "Total fees" to (money(s.totalFees) + if (s.discountAmount > 0) "  (list ${money(s.totalFees + s.discountAmount)}, discount ${money(s.discountAmount)})" else ""),
                "Paid" to money(paid),
                "Pending" to (if (cancelled) "written off" else money(pending)),
            ),
            sections = listOf(
                "Payments (${live.size}${if (voided > 0) ", $voided voided" else ""})" to live.map {
                    Row("${dateFmt.format(Date(it.date))}  ·  ${money(it.amountPaid)}  ·  ${it.paymentMethod}", it.receiptId)
                },
                "Attendance" to listOf(
                    Row(if (att.isEmpty()) "No attendance marked yet"
                    else "${att.count { it.isPresent } * 100 / att.size}% present  (${att.count { it.isPresent }} of ${att.size} days)")
                ),
            ),
            actions = actions
        )
    }

    private suspend fun teacher(dao: AppDao): Detail? {
        val t = dao.getTeacherById(id) ?: return null
        val batches = dao.getAllBatches().filter { it.teacherId == t.id }
        return Detail(
            title = t.name,
            fields = listOf(
                "Subject" to t.subject, "Contact" to t.contactNumber,
                "Salary" to money(t.salary), "Joined" to dateFmt.format(Date(t.dateOfJoining)),
            ),
            sections = listOf("Batches (${batches.size})" to batches.map { b ->
                Row(b.name, b.time) { open(this, "batch", b.id) }
            }),
            actions = listOf(Action("Edit") {
                startActivity(Intent(this, AddTeacherActivity::class.java).putExtra("TEACHER_ID", t.id).putExtra("EDIT_MODE", true))
            })
        )
    }

    private suspend fun batch(dao: AppDao): Detail? {
        val b = dao.getBatchById(id) ?: return null
        val teacher = dao.getTeacherById(b.teacherId)
        val students = dao.getStudentsByBatch(b.id).filter { it.academicYear == b.academicYear }
        return Detail(
            title = b.name,
            fields = listOf(
                "Time" to b.time, "Teacher" to (teacher?.name ?: "-"),
                "Academic year" to b.academicYear, "Students" to students.size.toString(),
            ),
            sections = listOf("Students (${students.size})" to students.sortedBy { it.name }.map { s ->
                Row(s.name, "Roll ${s.rollNumber}") { open(this, "student", s.id) }
            }),
            actions = listOf(Action("Edit") {
                startActivity(Intent(this, AddBatchActivity::class.java).putExtra("BATCH_ID", b.id).putExtra("EDIT_MODE", true))
            })
        )
    }

    private suspend fun expense(dao: AppDao): Detail? {
        val e = dao.getExpenseById(id) ?: return null
        return Detail(
            title = e.category,
            fields = listOf(
                "Description" to e.description, "Amount" to money(e.amount),
                "Date" to dateFmt.format(Date(e.expenseDate)), "Paid by" to e.paymentMethod,
                "Vendor" to (e.vendorName?.takeIf { it.isNotBlank() } ?: "-"),
                "Receipt no." to (e.receiptNumber?.takeIf { it.isNotBlank() } ?: "-"),
                "Notes" to (e.notes?.takeIf { it.isNotBlank() } ?: "-"),
            ),
            actions = listOf(Action("Edit") {
                startActivity(Intent(this, AddExpenseActivity::class.java).putExtra("EXPENSE_ID", e.id).putExtra("EDIT_MODE", true))
            })
        )
    }

    // ---------- drawing ----------
    private fun render(d: Detail) {
        supportActionBar?.title = d.title
        val content = findViewById<LinearLayout>(R.id.content)
        content.removeAllViews()
        d.fields.forEach { (k, v) ->
            content.addView(LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                setPadding(0, dp(6), 0, dp(6))
                addView(TextView(context).apply {
                    text = k; setTextColor(color(R.color.textColorLight)); textSize = 14f
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 0.4f)
                })
                addView(TextView(context).apply {
                    text = v; setTextColor(color(R.color.secondaryTextColor)); textSize = 15f; gravity = Gravity.START
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 0.6f)
                })
            })
        }
        d.sections.forEach { (title, rows) ->
            content.addView(TextView(this).apply {
                text = title; setTextColor(color(R.color.primaryDarkColor)); textSize = 16f
                setTypeface(typeface, android.graphics.Typeface.BOLD)
                setPadding(0, dp(20), 0, dp(6))
            })
            if (rows.isEmpty()) content.addView(TextView(this).apply { text = "None"; setTextColor(color(R.color.textColorLight)) })
            rows.forEach { r ->
                content.addView(LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    setPadding(dp(4), dp(8), dp(4), dp(8))
                    addView(TextView(context).apply { text = r.text; setTextColor(color(R.color.secondaryTextColor)); textSize = 15f })
                    r.sub?.let { addView(TextView(context).apply { text = it; setTextColor(color(R.color.textColorLight)); textSize = 12f }) }
                    if (r.onClick != null) {
                        isClickable = true; isFocusable = true
                        val tv = android.util.TypedValue()
                        theme.resolveAttribute(android.R.attr.selectableItemBackground, tv, true)
                        setBackgroundResource(tv.resourceId)
                        setOnClickListener { r.onClick.invoke() }
                    }
                })
            }
        }
        val actions = findViewById<LinearLayout>(R.id.actions)
        actions.removeAllViews()
        actions.visibility = if (d.actions.isEmpty()) View.GONE else View.VISIBLE
        d.actions.forEachIndexed { i, a ->
            actions.addView(com.google.android.material.button.MaterialButton(this, null, com.google.android.material.R.attr.materialButtonOutlinedStyle).apply {
                text = a.label; minimumHeight = dp(56); isAllCaps = false
                setTextColor(color(R.color.primaryColor)); strokeColor = android.content.res.ColorStateList.valueOf(color(R.color.primaryColor))
                setOnClickListener { a.onClick() }
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { if (i > 0) marginStart = dp(8) }
            })
        }
    }
}
