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
import com.p4mindset.tutorials.presentation.reports.AttendanceReportUiState
import com.p4mindset.tutorials.presentation.reports.AttendanceReportsViewModel
import dagger.hilt.android.AndroidEntryPoint
import java.text.SimpleDateFormat
import java.util.*

@AndroidEntryPoint
class AttendanceReportsActivity : AppCompatActivity() {

    private val viewModel: AttendanceReportsViewModel by viewModels()

    private lateinit var tabLayout: TabLayout
    private lateinit var spinnerBatch: Spinner
    private lateinit var spinnerStudent: Spinner
    private lateinit var btnStartDate: Button
    private lateinit var btnEndDate: Button
    private lateinit var btnLoadReport: Button
    private lateinit var recyclerView: RecyclerView
    private lateinit var tvSummary: TextView
    private lateinit var layoutBatchFilter: LinearLayout
    private lateinit var layoutStudentFilter: LinearLayout
    private lateinit var layoutDateFilter: LinearLayout
    private lateinit var progressBar: ProgressBar

    private var batchesList: List<Batch> = emptyList()
    private var studentsList: List<Student> = emptyList()
    private var selectedBatchId: Int = -1
    private var selectedStudentId: Int = -1
    private var startDate: Long = 0
    private var endDate: Long = System.currentTimeMillis()

    override fun onCreateOptionsMenu(menu: android.view.Menu): Boolean {
        menuInflater.inflate(R.menu.favorite_only, menu)
        return true
    }

    override fun onPrepareOptionsMenu(menu: android.view.Menu): Boolean {
        com.p4mindset.tutorials.utils.Favorites.styleMenu(this, menu, "attendance_reports")
        return super.onPrepareOptionsMenu(menu)
    }

    override fun onOptionsItemSelected(item: android.view.MenuItem): Boolean =
        com.p4mindset.tutorials.utils.Favorites.onMenuClick(this, item, "attendance_reports") || super.onOptionsItemSelected(item)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_attendance_reports)

        // Setup toolbar
        val toolbar = findViewById<androidx.appcompat.widget.Toolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        toolbar.setNavigationOnClickListener { finish() }

        tabLayout = findViewById(R.id.tabLayout)
        spinnerBatch = findViewById(R.id.spinnerBatch)
        spinnerStudent = findViewById(R.id.spinnerStudent)
        btnStartDate = findViewById(R.id.btnStartDate)
        btnEndDate = findViewById(R.id.btnEndDate)
        btnLoadReport = findViewById(R.id.btnLoadReport)
        recyclerView = findViewById(R.id.recyclerViewReports)
        tvSummary = findViewById(R.id.tvSummary)
        layoutBatchFilter = findViewById(R.id.layoutBatchFilter)
        layoutStudentFilter = findViewById(R.id.layoutStudentFilter)
        layoutDateFilter = findViewById(R.id.layoutDateFilter)
        progressBar = findViewById(R.id.progressBar)

        recyclerView.layoutManager = LinearLayoutManager(this)

        setupObservers()

        // Set default date range (last 30 days)
        val calendar = Calendar.getInstance()
        endDate = calendar.timeInMillis
        calendar.add(Calendar.DAY_OF_MONTH, -30)
        startDate = calendar.timeInMillis

        val dateFormat = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
        btnStartDate.text = dateFormat.format(startDate)
        btnEndDate.text = dateFormat.format(endDate)

        // Setup tabs
        tabLayout.addTab(tabLayout.newTab().setText("By Batch"))
        tabLayout.addTab(tabLayout.newTab().setText("By Student"))
        tabLayout.addTab(tabLayout.newTab().setText("By Date"))

        tabLayout.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab?) {
                when (tab?.position) {
                    0 -> showBatchView()
                    1 -> showStudentView()
                    2 -> showDateView()
                }
            }
            override fun onTabUnselected(tab: TabLayout.Tab?) {}
            override fun onTabReselected(tab: TabLayout.Tab?) {}
        })

        // Load initial data
        viewModel.loadBatches()
        viewModel.loadStudents()

        // Date pickers
        btnStartDate.setOnClickListener { showDatePicker(true) }
        btnEndDate.setOnClickListener { showDatePicker(false) }

        // Load report
        btnLoadReport.setOnClickListener { loadReport() }

        // Show initial view
        showBatchView()
    }

    private fun setupObservers() {
        viewModel.uiState.observe(this) { state ->
            when (state) {
                is AttendanceReportUiState.Idle -> {
                    progressBar.visibility = View.GONE
                }
                is AttendanceReportUiState.Loading -> {
                    progressBar.visibility = View.VISIBLE
                }
                is AttendanceReportUiState.Success -> {
                    progressBar.visibility = View.GONE
                    recyclerView.adapter = AttendanceReportAdapter(state.data.items)
                    tvSummary.text = state.data.summary
                }
                is AttendanceReportUiState.Error -> {
                    progressBar.visibility = View.GONE
                    ToastHelper.error(this, state.message)
                }
            }
        }

        viewModel.batches.observe(this) { batches ->
            batchesList = batches
            val batchNames = batches.map { it.name }
            val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, batchNames)
            adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
            spinnerBatch.adapter = adapter

            spinnerBatch.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                    selectedBatchId = batchesList[position].id
                }
                override fun onNothingSelected(parent: AdapterView<*>?) {}
            }
        }

        viewModel.students.observe(this) { students ->
            studentsList = students
            val studentNames = students.map { "${it.name} (${it.rollNumber})" }
            val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, studentNames)
            adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
            spinnerStudent.adapter = adapter

            spinnerStudent.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                    selectedStudentId = studentsList[position].id
                }
                override fun onNothingSelected(parent: AdapterView<*>?) {}
            }
        }
    }

    private fun showBatchView() {
        layoutBatchFilter.visibility = View.VISIBLE
        layoutStudentFilter.visibility = View.GONE
        layoutDateFilter.visibility = View.VISIBLE
    }

    private fun showStudentView() {
        layoutBatchFilter.visibility = View.GONE
        layoutStudentFilter.visibility = View.VISIBLE
        layoutDateFilter.visibility = View.VISIBLE
    }

    private fun showDateView() {
        layoutBatchFilter.visibility = View.GONE
        layoutStudentFilter.visibility = View.GONE
        layoutDateFilter.visibility = View.VISIBLE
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
            0 -> loadBatchReport()
            1 -> loadStudentReport()
            2 -> loadDateReport()
        }
    }

    private fun loadBatchReport() {
        viewModel.loadBatchReport(selectedBatchId, startDate, endDate)
    }

    private fun loadStudentReport() {
        viewModel.loadStudentReport(selectedStudentId, startDate, endDate)
    }

    private fun loadDateReport() {
        viewModel.loadDateReport(startDate, endDate)
    }
}

class AttendanceReportAdapter(
    private val items: List<com.p4mindset.tutorials.presentation.reports.AttendanceReportItem>
) : RecyclerView.Adapter<AttendanceReportAdapter.ViewHolder>() {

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
        holder.tvSubtitle.text = "${item.subtitle}${if (item.details.isNotEmpty()) " | ${item.details}" else ""}"
    }

    override fun getItemCount() = items.size
}
