package com.p4mindset.tutorials

import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.CheckBox
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.Spinner
import android.widget.TextView
import androidx.activity.viewModels
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.p4mindset.tutorials.presentation.attendance.AttendanceUiState
import com.p4mindset.tutorials.presentation.attendance.AttendanceViewModel
import com.p4mindset.tutorials.sync.AutoSyncManager
import dagger.hilt.android.AndroidEntryPoint

/**
 * AttendanceActivity - MVVM Pattern
 */
@AndroidEntryPoint
class AttendanceActivity : BaseNavigationActivity() {
    override val favoriteKey: String? = "attendance"

    private val viewModel: AttendanceViewModel by viewModels()

    private lateinit var spinner: Spinner
    private lateinit var recyclerView: RecyclerView
    private lateinit var btnSave: Button
    private lateinit var progressBar: ProgressBar
    private var selectedBatchId: Int = -1
    private lateinit var batchesList: List<Batch>
    private var studentsList: List<Student> = emptyList()
    private var percentMap: Map<Int, Int> = emptyMap()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_attendance_with_drawer)

        // Setup navigation drawer with page title
        setupNavigationDrawer(R.id.toolbar, "Attendance")

        spinner = findViewById(R.id.spinnerAttendanceBatches)
        recyclerView = findViewById(R.id.recyclerViewAttendance)
        btnSave = findViewById(R.id.btnSaveAttendance)
        progressBar = findViewById<ProgressBar>(R.id.progressBar) ?: ProgressBar(this)
        val btnLoad = findViewById<Button>(R.id.btnLoadStudents)
        val btnViewReports = findViewById<Button>(R.id.btnViewReports)

        recyclerView.layoutManager = LinearLayoutManager(this)

        setupObservers()

        spinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                selectedBatchId = batchesList[position].id
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        btnLoad.setOnClickListener {
            if (selectedBatchId != -1) {
                viewModel.loadStudentsForBatch(selectedBatchId)
            }
        }

        btnViewReports.setOnClickListener {
            startActivity(android.content.Intent(this, AttendanceReportsActivity::class.java))
        }

        btnSave.setOnClickListener {
            viewModel.saveAttendance(studentsList)
        }

        fun markAll(present: Boolean) {
            studentsList.forEach { viewModel.attendanceMap[it.id] = present }
            recyclerView.adapter?.notifyDataSetChanged()
        }
        findViewById<Button>(R.id.btnAllPresent).setOnClickListener { markAll(true) }
        findViewById<Button>(R.id.btnAllAbsent).setOnClickListener { markAll(false) }
    }

    private fun setupObservers() {
        viewModel.uiState.observe(this) { state ->
            when (state) {
                is AttendanceUiState.Loading -> {
                    progressBar.visibility = View.VISIBLE
                    btnSave.visibility = View.GONE
                }
                is AttendanceUiState.Ready -> {
                    progressBar.visibility = View.GONE
                }
                is AttendanceUiState.Saving -> {
                    progressBar.visibility = View.VISIBLE
                    btnSave.isEnabled = false
                }
                is AttendanceUiState.StudentsLoaded -> {
                    progressBar.visibility = View.GONE
                    studentsList = state.students
                    percentMap = state.percent
                    recyclerView.visibility = View.VISIBLE
                    recyclerView.adapter = AttendanceAdapter(studentsList, viewModel.attendanceMap, percentMap)
                    findViewById<View>(R.id.layoutMarkAll).visibility = View.VISIBLE
                    btnSave.visibility = View.VISIBLE
                }
                is AttendanceUiState.Saved -> {
                    progressBar.visibility = View.GONE
                    btnSave.isEnabled = true
                    btnSave.visibility = View.GONE
                    recyclerView.visibility = View.GONE
                    findViewById<View>(R.id.layoutMarkAll).visibility = View.GONE
                    ToastHelper.success(this, state.message)
                    AutoSyncManager.triggerSyncInBackground(this)

                    // Clear attendance map and allow marking for another batch
                    viewModel.attendanceMap.clear()
                    studentsList = emptyList()
                }
                is AttendanceUiState.Error -> {
                    progressBar.visibility = View.GONE
                    btnSave.isEnabled = true
                    ToastHelper.error(this, state.message)
                }
            }
        }

        viewModel.batches.observe(this) { batches ->
            batchesList = batches
            val batchNames = batches.map { it.name }
            val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, batchNames)
            adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
            spinner.adapter = adapter
        }
    }

    class AttendanceAdapter(
        private val students: List<Student>,
        private val attendanceMap: MutableMap<Int, Boolean>,
        private val percent: Map<Int, Int> = emptyMap()
    ) : RecyclerView.Adapter<AttendanceAdapter.ViewHolder>() {

        class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
            val name: TextView = view.findViewById(android.R.id.text1)
            val checkBox: CheckBox = CheckBox(view.context).apply {
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )
            }
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            val layout = LinearLayout(parent.context).apply {
                orientation = LinearLayout.HORIZONTAL
                setPadding(16, 16, 16, 16)
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                )
            }
            val textView = TextView(parent.context).apply {
                id = android.R.id.text1
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                textSize = 18f
            }
            layout.addView(textView)
            val holder = ViewHolder(layout)
            layout.addView(holder.checkBox)
            return holder
        }

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            val student = students[position]
            holder.name.text = student.name + (percent[student.id]?.let { "  ·  $it%" } ?: "")
            holder.checkBox.contentDescription = "Present: ${student.name}"
            holder.checkBox.setOnCheckedChangeListener(null)
            holder.checkBox.isChecked = attendanceMap[student.id] ?: false
            holder.checkBox.setOnCheckedChangeListener { _, isChecked ->
                attendanceMap[student.id] = isChecked
            }
        }

        override fun getItemCount() = students.size
    }
}
