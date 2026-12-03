package com.p4mindset.tutorials

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageButton
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.p4mindset.tutorials.utils.AcademicYear
import com.p4mindset.tutorials.utils.ReportExporter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Two read-only lists with export: students who still owe fees, and cancelled admissions / refunds. */
class ReportListActivity : AppCompatActivity() {

    companion object {
        const val MODE = "mode"
        const val FEES_DUE = "fees_due"
        const val CANCELLATIONS = "cancellations"
    }

    private data class Row(val title: String, val sub: String, val phone: String? = null, val message: String? = null)

    private var header: List<String> = emptyList()
    private var table: List<List<String>> = emptyList()
    private var title = ""
    private var fileName = "report"

    private fun money(v: Double) = "₹" + String.format(Locale("en", "IN"), "%,.0f", v)

    override fun onCreateOptionsMenu(menu: android.view.Menu): Boolean {
        menuInflater.inflate(R.menu.favorite_only, menu)
        return true
    }

    override fun onPrepareOptionsMenu(menu: android.view.Menu): Boolean {
        com.p4mindset.tutorials.utils.Favorites.styleMenu(this, menu, if (intent.getStringExtra(MODE) == CANCELLATIONS) "cancellations" else "fees_due")
        return super.onPrepareOptionsMenu(menu)
    }

    override fun onOptionsItemSelected(item: android.view.MenuItem): Boolean =
        com.p4mindset.tutorials.utils.Favorites.onMenuClick(this, item, if (intent.getStringExtra(MODE) == CANCELLATIONS) "cancellations" else "fees_due") || super.onOptionsItemSelected(item)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_report_list)
        val mode = intent.getStringExtra(MODE) ?: FEES_DUE
        val toolbar = findViewById<Toolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)
        toolbar.setNavigationOnClickListener { finish() }
        title = if (mode == FEES_DUE) "Fees due" else "Cancellations & refunds"
        supportActionBar?.title = title
        supportActionBar?.subtitle = "Academic year ${AcademicYear.selected}"
        fileName = (if (mode == FEES_DUE) "fees_due_" else "cancellations_") + AcademicYear.selected

        val recycler = findViewById<RecyclerView>(R.id.recyclerView)
        recycler.layoutManager = LinearLayoutManager(this)
        val summary = findViewById<TextView>(R.id.tvSummary)

        findViewById<Button>(R.id.btnExportCsv).setOnClickListener {
            if (table.isEmpty()) return@setOnClickListener
            ReportExporter.share(this, ReportExporter.csv(this, fileName, header, table), "text/csv", title)
        }
        findViewById<Button>(R.id.btnExportPdf).setOnClickListener {
            if (table.isEmpty()) return@setOnClickListener
            ReportExporter.share(this, ReportExporter.pdf(this, fileName, "$title - ${AcademicYear.selected}", header, table), "application/pdf", title)
        }

        lifecycleScope.launch {
            val dao = AppDatabase.getDatabase(this@ReportListActivity).appDao()
            val result = withContext(Dispatchers.IO) { if (mode == FEES_DUE) feesDue(dao) else cancellations(dao) }
            summary.text = result.first
            val rows = result.second
            recycler.adapter = RowAdapter(rows)
            findViewById<View>(R.id.tvEmpty).visibility = if (rows.isEmpty()) View.VISIBLE else View.GONE
        }
    }

    private suspend fun feesDue(dao: AppDao): Pair<String, List<Row>> {
        val batches = dao.getAllBatches().associateBy { it.id }
        val due = dao.getAllStudents().map { it to (it.totalFees - dao.getStudentPaidFees(it.id)) }
            .filter { it.second > 0.5 }.sortedByDescending { it.second }
        header = listOf("Name", "Roll", "Batch", "Phone", "Total", "Paid", "Pending")
        table = due.map { (s, pending) ->
            listOf(s.name, s.rollNumber, batches[s.batchId]?.name ?: "-", s.contactNumber,
                s.totalFees.toLong().toString(), (s.totalFees - pending).toLong().toString(), pending.toLong().toString())
        }
        val rows = due.map { (s, pending) ->
            Row(
                "${s.name} (${s.rollNumber})",
                "${batches[s.batchId]?.name ?: "-"} · pending ${money(pending)} of ${money(s.totalFees)}",
                s.contactNumber,
                "Dear Parent, the fee of ${money(pending)} is pending for ${s.name} (Roll ${s.rollNumber}) at P4 Mindset Tutorials. Kindly pay at the earliest. Thank you."
            )
        }
        return "${due.size} students owe ${money(due.sumOf { it.second })}" to rows
    }

    private suspend fun cancellations(dao: AppDao): Pair<String, List<Row>> {
        val fmt = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
        val list = dao.getCancelledStudents().map { s ->
            Triple(s, dao.getGrossPaid(s.id), dao.getRefundTotal(s.id))
        }
        header = listOf("Name", "Roll", "Cancelled on", "Reason", "Paid", "Refunded", "Retained")
        table = list.map { (s, paid, refund) ->
            listOf(s.name, s.rollNumber, fmt.format(Date(s.cancelledAt ?: 0)), s.cancelReason ?: "",
                paid.toLong().toString(), refund.toLong().toString(), (paid - refund).toLong().toString())
        }
        val rows = list.map { (s, paid, refund) ->
            Row("${s.name} (${s.rollNumber})",
                "Cancelled ${fmt.format(Date(s.cancelledAt ?: 0))} · paid ${money(paid)} · refunded ${money(refund)}\n${s.cancelReason ?: ""}")
        }
        val paid = list.sumOf { it.second }; val refunded = list.sumOf { it.third }
        return "${list.size} cancelled · kept ${money(paid - refunded)} · refunded ${money(refunded)}" to rows
    }

    private inner class RowAdapter(private val rows: List<Row>) : RecyclerView.Adapter<RowAdapter.VH>() {
        inner class VH(v: View) : RecyclerView.ViewHolder(v) {
            val t: TextView = v.findViewById(R.id.tvTitle)
            val s: TextView = v.findViewById(R.id.tvSub)
            val call: ImageButton = v.findViewById(R.id.btnCall)
            val wa: ImageButton = v.findViewById(R.id.btnWhatsApp)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
            VH(LayoutInflater.from(parent.context).inflate(R.layout.item_report_row, parent, false))

        override fun getItemCount() = rows.size

        override fun onBindViewHolder(h: VH, position: Int) {
            val r = rows[position]
            h.t.text = r.title
            h.s.text = r.sub
            val digits = r.phone?.filter { it.isDigit() }.orEmpty()
            val has = digits.length >= 10
            h.call.visibility = if (has) View.VISIBLE else View.GONE
            h.wa.visibility = if (has && r.message != null) View.VISIBLE else View.GONE
            h.call.setOnClickListener { startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$digits"))) }
            h.wa.setOnClickListener {
                val number = if (digits.length == 10) "91$digits" else digits
                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$number?text=" + Uri.encode(r.message))))
            }
        }
    }
}
