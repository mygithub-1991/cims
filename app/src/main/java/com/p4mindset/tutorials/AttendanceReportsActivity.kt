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

class AttendanceReportsActivity : AppCompatActivity() {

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

    private var batchesList: List<Batch> = emptyList()
    private var studentsList: List<Student> = emptyList()
    private var selectedBatchId: Int = -1
    private var selectedStudentId: Int = -1
    private var startDate: Long = 0
    private var endDate: Long = System.currentTimeMillis()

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

        recyclerView.layoutManager = LinearLayoutManager(this)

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
        loadBatches()
        loadStudents()

        // Date pickers
        btnStartDate.setOnClickListener { showDatePicker(true) }
        btnEndDate.setOnClickListener { showDatePicker(false) }

        // Load report
        btnLoadReport.setOnClickListener { loadReport() }

        // Show initial view
        showBatchView()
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

    private fun loadBatches() {
        lifecycleScope.launch {
            batchesList = AppDatabase.getDatabase(this@AttendanceReportsActivity).appDao().getAllBatches()
            val batchNames = batchesList.map { it.name }
            val adapter = ArrayAdapter(this@AttendanceReportsActivity, android.R.layout.simple_spinner_item, batchNames)
            adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
            spinnerBatch.adapter = adapter

            spinnerBatch.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                    selectedBatchId = batchesList[position].id
                }
                override fun onNothingSelected(parent: AdapterView<*>?) {}
            }
        }
    }

    private fun loadStudents() {
        lifecycleScope.launch {
            studentsList = AppDatabase.getDatabase(this@AttendanceReportsActivity).appDao().getAllStudents()
            val studentNames = studentsList.map { "${it.name} (${it.rollNumber})" }
            val adapter = ArrayAdapter(this@AttendanceReportsActivity, android.R.layout.simple_spinner_item, studentNames)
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
        if (selectedBatchId == -1) {
            ToastHelper.error(this, "Please select a batch")
            return
        }

        lifecycleScope.launch {
            val db = AppDatabase.getDatabase(this@AttendanceReportsActivity)
            val attendance = db.appDao().getAttendanceByBatchBetweenDates(selectedBatchId, startDate, endDate)

            val reportData = mutableListOf<AttendanceReportItem>()
            val dateFormat = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())

            // Group by date
            val byDate = attendance.groupBy { it.date }

            byDate.forEach { (date, records) ->
                val presentCount = records.count { it.isPresent }
                val absentCount = records.size - presentCount
                val percentage = if (records.isNotEmpty()) (presentCount * 100.0 / records.size) else 0.0

                reportData.add(AttendanceReportItem(
                    title = dateFormat.format(date),
                    subtitle = "Present: $presentCount | Absent: $absentCount | ${String.format("%.1f%%", percentage)}",
                    details = ""
                ))
            }

            // Summary
            val totalPresent = attendance.count { it.isPresent }
            val totalRecords = attendance.size
            val avgPercentage = if (totalRecords > 0) (totalPresent * 100.0 / totalRecords) else 0.0
            tvSummary.text = "Total Records: $totalRecords | Present: $totalPresent | Avg: ${String.format("%.1f%%", avgPercentage)}"

            recyclerView.adapter = AttendanceReportAdapter(reportData)
        }
    }

    private fun loadStudentReport() {
        if (selectedStudentId == -1) {
            ToastHelper.error(this, "Please select a student")
            return
        }

        lifecycleScope.launch {
            val db = AppDatabase.getDatabase(this@AttendanceReportsActivity)
            val allAttendance = db.appDao().getAttendanceForStudent(selectedStudentId)
            val attendance = allAttendance.filter { it.date >= startDate && it.date <= endDate }
            val student = db.appDao().getStudentById(selectedStudentId)

            val reportData = mutableListOf<AttendanceReportItem>()
            val dateFormat = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())

            attendance.sortedByDescending { it.date }.forEach { record ->
                reportData.add(AttendanceReportItem(
                    title = dateFormat.format(record.date),
                    subtitle = if (record.isPresent) "Present ✓" else "Absent ✗",
                    details = student?.name ?: ""
                ))
            }

            // Summary
            val presentCount = attendance.count { it.isPresent }
            val absentCount = attendance.size - presentCount
            val percentage = if (attendance.isNotEmpty()) (presentCount * 100.0 / attendance.size) else 0.0
            tvSummary.text = "Total: ${attendance.size} | Present: $presentCount | Absent: $absentCount | ${String.format("%.1f%%", percentage)}"

            recyclerView.adapter = AttendanceReportAdapter(reportData)
        }
    }

    private fun loadDateReport() {
        lifecycleScope.launch {
            val db = AppDatabase.getDatabase(this@AttendanceReportsActivity)
            val attendance = db.appDao().getAttendanceBetweenDates(startDate, endDate)

            val reportData = mutableListOf<AttendanceReportItem>()
            val dateFormat = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())

            // Group by date
            val byDate = attendance.groupBy { it.date }

            byDate.toSortedMap(reverseOrder()).forEach { (date, records) ->
                val presentCount = records.count { it.isPresent }
                val absentCount = records.size - presentCount

                reportData.add(AttendanceReportItem(
                    title = dateFormat.format(date),
                    subtitle = "Total Students: ${records.size}",
                    details = "Present: $presentCount | Absent: $absentCount"
                ))
            }

            // Summary
            val totalPresent = attendance.count { it.isPresent }
            val totalRecords = attendance.size
            tvSummary.text = "Total Records: $totalRecords | Present: $totalPresent | Absent: ${totalRecords - totalPresent}"

            recyclerView.adapter = AttendanceReportAdapter(reportData)
        }
    }
}

data class AttendanceReportItem(
    val title: String,
    val subtitle: String,
    val details: String
)

class AttendanceReportAdapter(
    private val items: List<AttendanceReportItem>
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
