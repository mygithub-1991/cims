package com.p4mindset.tutorials

import android.app.DatePickerDialog
import android.os.Bundle
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.tabs.TabLayout
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

class ExpenseReportsActivity : AppCompatActivity() {

    private lateinit var tabLayout: TabLayout
    private lateinit var spinnerCategory: Spinner
    private lateinit var btnStartDate: Button
    private lateinit var btnEndDate: Button
    private lateinit var btnLoadReport: Button
    private lateinit var recyclerView: RecyclerView
    private lateinit var tvSummary: TextView
    private lateinit var layoutCategoryFilter: LinearLayout

    private var selectedCategory: String = ""
    private var startDate: Long = 0
    private var endDate: Long = System.currentTimeMillis()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_expense_reports)

        // Setup toolbar
        val toolbar = findViewById<androidx.appcompat.widget.Toolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        toolbar.setNavigationOnClickListener { finish() }

        tabLayout = findViewById(R.id.tabLayout)
        spinnerCategory = findViewById(R.id.spinnerCategory)
        btnStartDate = findViewById(R.id.btnStartDate)
        btnEndDate = findViewById(R.id.btnEndDate)
        btnLoadReport = findViewById(R.id.btnLoadReport)
        recyclerView = findViewById(R.id.recyclerViewReports)
        tvSummary = findViewById(R.id.tvSummary)
        layoutCategoryFilter = findViewById(R.id.layoutCategoryFilter)

        recyclerView.layoutManager = LinearLayoutManager(this)

        // Set default date range (current month)
        val calendar = Calendar.getInstance()
        endDate = calendar.timeInMillis
        calendar.set(Calendar.DAY_OF_MONTH, 1)
        calendar.set(Calendar.HOUR_OF_DAY, 0)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        startDate = calendar.timeInMillis

        val dateFormat = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
        btnStartDate.text = dateFormat.format(startDate)
        btnEndDate.text = dateFormat.format(endDate)

        // Setup category spinner
        val categories = listOf(
            "All", "Rent", "Utilities", "Salary", "Stationery",
            "Marketing", "Maintenance", "Internet/Phone",
            "Transportation", "Equipment", "Others"
        )
        val categoryAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, categories)
        categoryAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinnerCategory.adapter = categoryAdapter

        spinnerCategory.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                selectedCategory = categories[position]
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        // Setup tabs
        tabLayout.addTab(tabLayout.newTab().setText("By Date"))
        tabLayout.addTab(tabLayout.newTab().setText("By Category"))

        tabLayout.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab?) {
                when (tab?.position) {
                    0 -> showDateView()
                    1 -> showCategoryView()
                }
            }
            override fun onTabUnselected(tab: TabLayout.Tab?) {}
            override fun onTabReselected(tab: TabLayout.Tab?) {}
        })

        // Date pickers
        btnStartDate.setOnClickListener { showDatePicker(true) }
        btnEndDate.setOnClickListener { showDatePicker(false) }

        // Load report
        btnLoadReport.setOnClickListener { loadReport() }

        // Show initial view
        showDateView()
    }

    private fun showDateView() {
        layoutCategoryFilter.visibility = View.GONE
    }

    private fun showCategoryView() {
        layoutCategoryFilter.visibility = View.VISIBLE
    }

    private fun showDatePicker(isStartDate: Boolean) {
        val calendar = Calendar.getInstance()
        calendar.timeInMillis = if (isStartDate) startDate else endDate

        DatePickerDialog(this, { _, year, month, dayOfMonth ->
            calendar.set(year, month, dayOfMonth)
            val selectedDate = calendar.timeInMillis
            val dateFormat = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())

            if (isStartDate) {
                startDate = selectedDate
                btnStartDate.text = dateFormat.format(selectedDate)
            } else {
                endDate = selectedDate
                btnEndDate.text = dateFormat.format(selectedDate)
            }
        }, calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH), calendar.get(Calendar.DAY_OF_MONTH)).show()
    }

    private fun loadReport() {
        when (tabLayout.selectedTabPosition) {
            0 -> loadDateReport()
            1 -> loadCategoryReport()
        }
    }

    private fun loadDateReport() {
        lifecycleScope.launch {
            val db = AppDatabase.getDatabase(this@ExpenseReportsActivity)
            val expenses = db.appDao().getExpensesBetweenDates(startDate, endDate)

            val reportData = mutableListOf<ExpenseReportItem>()
            val dateFormat = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())

            // Group by date
            val byDate = expenses.groupBy { it.expenseDate }

            byDate.toSortedMap(reverseOrder()).forEach { (date, records) ->
                val totalAmount = records.sumOf { it.amount }

                reportData.add(ExpenseReportItem(
                    title = dateFormat.format(date),
                    subtitle = "Total: ₹${String.format("%.2f", totalAmount)}",
                    details = "${records.size} expense(s)"
                ))
            }

            // Summary
            val totalExpenses = expenses.sumOf { it.amount }
            tvSummary.text = "Total Expenses: ₹${String.format("%.2f", totalExpenses)} | Count: ${expenses.size}"

            recyclerView.adapter = ExpenseReportAdapter(reportData)
        }
    }

    private fun loadCategoryReport() {
        lifecycleScope.launch {
            val db = AppDatabase.getDatabase(this@ExpenseReportsActivity)
            val expenses = if (selectedCategory == "All") {
                db.appDao().getExpensesBetweenDates(startDate, endDate)
            } else {
                db.appDao().getExpensesByCategory(selectedCategory)
                    .filter { it.expenseDate >= startDate && it.expenseDate <= endDate }
            }

            val reportData = mutableListOf<ExpenseReportItem>()

            // Group by category
            val byCategory = expenses.groupBy { it.category }

            byCategory.entries.sortedByDescending { it.value.sumOf { expense -> expense.amount } }.forEach { (category, records) ->
                val totalAmount = records.sumOf { it.amount }

                reportData.add(ExpenseReportItem(
                    title = category,
                    subtitle = "Total: ₹${String.format("%.2f", totalAmount)}",
                    details = "${records.size} expense(s)"
                ))
            }

            // Summary
            val totalExpenses = expenses.sumOf { it.amount }
            tvSummary.text = "Total Expenses: ₹${String.format("%.2f", totalExpenses)} | Count: ${expenses.size}"

            recyclerView.adapter = ExpenseReportAdapter(reportData)
        }
    }
}

data class ExpenseReportItem(
    val title: String,
    val subtitle: String,
    val details: String
)

class ExpenseReportAdapter(
    private val items: List<ExpenseReportItem>
) : RecyclerView.Adapter<ExpenseReportAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvTitle: TextView = view.findViewById(android.R.id.text1)
        val tvSubtitle: TextView = view.findViewById(android.R.id.text2)
    }

    override fun onCreateViewHolder(parent: android.view.ViewGroup, viewType: Int): ViewHolder {
        val view = android.view.LayoutInflater.from(parent.context)
            .inflate(android.R.layout.simple_list_item_2, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = items[position]
        holder.tvTitle.text = item.title
        holder.tvSubtitle.text = "${item.subtitle} | ${item.details}"
    }

    override fun getItemCount() = items.size
}
