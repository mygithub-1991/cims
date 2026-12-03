package com.p4mindset.tutorials

import android.app.DatePickerDialog
import android.os.Bundle
import android.view.View
import android.widget.*
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.tabs.TabLayout
import com.p4mindset.tutorials.presentation.reports.ExpenseReportUiState
import com.p4mindset.tutorials.presentation.reports.ExpenseReportsViewModel
import dagger.hilt.android.AndroidEntryPoint
import java.text.SimpleDateFormat
import java.util.*

@AndroidEntryPoint
class ExpenseReportsActivity : AppCompatActivity() {

    private val viewModel: ExpenseReportsViewModel by viewModels()

    private lateinit var tabLayout: TabLayout
    private lateinit var spinnerCategory: Spinner
    private lateinit var btnStartDate: Button
    private lateinit var btnEndDate: Button
    private lateinit var btnLoadReport: Button
    private lateinit var recyclerView: RecyclerView
    private lateinit var tvSummary: TextView
    private lateinit var layoutCategoryFilter: LinearLayout
    private lateinit var progressBar: ProgressBar

    private var selectedCategory: String = ""
    private var startDate: Long = 0
    private var endDate: Long = System.currentTimeMillis()

    override fun onCreateOptionsMenu(menu: android.view.Menu): Boolean {
        menuInflater.inflate(R.menu.favorite_only, menu)
        return true
    }

    override fun onPrepareOptionsMenu(menu: android.view.Menu): Boolean {
        com.p4mindset.tutorials.utils.Favorites.styleMenu(this, menu, "expense_reports")
        return super.onPrepareOptionsMenu(menu)
    }

    override fun onOptionsItemSelected(item: android.view.MenuItem): Boolean =
        com.p4mindset.tutorials.utils.Favorites.onMenuClick(this, item, "expense_reports") || super.onOptionsItemSelected(item)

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
        progressBar = findViewById(R.id.progressBar)

        recyclerView.layoutManager = LinearLayoutManager(this)

        setupObservers()

        // Set default date range (current month)
        // Default range: the whole selected academic year (April - March)
        val yearRange = com.p4mindset.tutorials.utils.AcademicYear.range(com.p4mindset.tutorials.utils.AcademicYear.selected)
        startDate = yearRange.first
        endDate = yearRange.second
        supportActionBar?.subtitle = "Academic year ${com.p4mindset.tutorials.utils.AcademicYear.selected}"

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
        tabLayout.addTab(tabLayout.newTab().setText("By Year"))

        tabLayout.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab?) {
                when (tab?.position) {
                    0 -> showDateView()
                    1 -> showCategoryView()
                    2 -> showYearView()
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

    private fun setupObservers() {
        viewModel.uiState.observe(this) { state ->
            when (state) {
                is ExpenseReportUiState.Idle -> {
                    progressBar.visibility = View.GONE
                }
                is ExpenseReportUiState.Loading -> {
                    progressBar.visibility = View.VISIBLE
                }
                is ExpenseReportUiState.Success -> {
                    progressBar.visibility = View.GONE
                    recyclerView.adapter = ExpenseReportAdapter(state.data.items)
                    tvSummary.text = state.data.summary
                }
                is ExpenseReportUiState.Error -> {
                    progressBar.visibility = View.GONE
                    ToastHelper.error(this, state.message)
                }
            }
        }
    }

    private fun showDateView() {
        layoutCategoryFilter.visibility = View.GONE
    }

    private fun showYearView() {
        layoutCategoryFilter.visibility = View.GONE
        tvSummary.text = "Tap Load Report to compare every academic year"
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
            2 -> viewModel.loadYearReport()
        }
    }

    private fun loadDateReport() {
        viewModel.loadDateReport(startDate, endDate)
    }

    private fun loadCategoryReport() {
        viewModel.loadCategoryReport(selectedCategory, startDate, endDate)
    }
}

class ExpenseReportAdapter(
    private val items: List<com.p4mindset.tutorials.presentation.reports.ExpenseReportItem>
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
