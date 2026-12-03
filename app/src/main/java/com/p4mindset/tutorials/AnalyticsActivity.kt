package com.p4mindset.tutorials

import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.lifecycle.lifecycleScope
import com.p4mindset.tutorials.utils.AcademicYear
import com.p4mindset.tutorials.utils.FeeMath
import com.p4mindset.tutorials.utils.ReportExporter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

/** Month-wise collection vs expenses for the selected year, and a comparison of all years. */
class AnalyticsActivity : AppCompatActivity() {

    private var csvRows: List<List<String>> = emptyList()
    private val header = listOf("Section", "Label", "Collected", "Expenses", "Net")
    private fun n(v: Double) = String.format(Locale("en", "IN"), "%,.0f", v)

    override fun onCreateOptionsMenu(menu: android.view.Menu): Boolean {
        menuInflater.inflate(R.menu.favorite_only, menu)
        return true
    }

    override fun onPrepareOptionsMenu(menu: android.view.Menu): Boolean {
        com.p4mindset.tutorials.utils.Favorites.styleMenu(this, menu, "analytics")
        return super.onPrepareOptionsMenu(menu)
    }

    override fun onOptionsItemSelected(item: android.view.MenuItem): Boolean =
        com.p4mindset.tutorials.utils.Favorites.onMenuClick(this, item, "analytics") || super.onOptionsItemSelected(item)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_analytics)
        val toolbar = findViewById<Toolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)
        toolbar.setNavigationOnClickListener { finish() }
        supportActionBar?.title = "Analytics"
        val year = AcademicYear.selected
        supportActionBar?.subtitle = "Academic year $year"
        val name = "analytics_$year"

        findViewById<Button>(R.id.btnExportCsv).setOnClickListener {
            if (csvRows.isNotEmpty()) ReportExporter.share(this, ReportExporter.csv(this, name, header, csvRows), "text/csv", "Analytics $year")
        }
        findViewById<Button>(R.id.btnExportPdf).setOnClickListener {
            if (csvRows.isNotEmpty()) ReportExporter.share(this, ReportExporter.pdf(this, name, "Analytics $year", header, csvRows), "application/pdf", "Analytics $year")
        }

        lifecycleScope.launch {
            val dao = AppDatabase.getDatabase(this@AnalyticsActivity).appDao()
            val start = FeeMath.startYear(year)
            val data = withContext(Dispatchers.IO) {
                val coll = FeeMath.bucketByMonth(dao.getAllFeeRecords().map { it.date to it.amountPaid }, start)
                val exp = FeeMath.bucketByMonth(dao.getAllExpenses().map { it.expenseDate to it.amount }, start)
                val years = AcademicYear.allYears(this@AnalyticsActivity).map { y ->
                    val c = dao.getCollectedForYear(y); val e = dao.getExpensesForYear(y)
                    Triple(y, c to e, dao.getActiveStudentCountForYear(y))
                }
                Triple(coll, exp, years)
            }
            val (coll, exp, years) = data
            val months = listOf("Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec", "Jan", "Feb", "Mar")
            val chart = findViewById<BarChartView>(R.id.chart)
            chart.setData(months, coll, exp)
            chart.contentDescription = "Collected ${n(coll.sum())} and expenses ${n(exp.sum())} in $year"
            findViewById<TextView>(R.id.tvMonths).text = buildString {
                append(String.format("%-9s%12s%12s%12s\n", "Month", "Collected", "Expenses", "Net"))
                months.forEachIndexed { i, m ->
                    val label = m + " " + (start + if (i >= 9) 1 else 0)
                    append(String.format("%-9s%12s%12s%12s\n", label, n(coll[i]), n(exp[i]), n(coll[i] - exp[i])))
                }
                append(String.format("%-9s%12s%12s%12s", "Total", n(coll.sum()), n(exp.sum()), n(coll.sum() - exp.sum())))
            }
            findViewById<TextView>(R.id.tvYears).text = buildString {
                append(String.format("%-10s%11s%11s%11s%5s\n", "Year", "Collected", "Expenses", "Net", "Stu"))
                years.forEach { (y, ce, s) -> append(String.format("%-10s%11s%11s%11s%5d\n", y, n(ce.first), n(ce.second), n(ce.first - ce.second), s)) }
            }.trimEnd()
            csvRows = months.mapIndexed { i, m ->
                listOf("Month", m + " " + (start + if (i >= 9) 1 else 0), coll[i].toLong().toString(), exp[i].toLong().toString(), (coll[i] - exp[i]).toLong().toString())
            } + years.map { (y, ce, _) ->
                listOf("Year", y, ce.first.toLong().toString(), ce.second.toLong().toString(), (ce.first - ce.second).toLong().toString())
            }
        }
    }
}
