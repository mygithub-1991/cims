package com.p4mindset.tutorials

import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.CheckBox
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.TextView
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.p4mindset.tutorials.sync.AutoSyncManager
import kotlinx.coroutines.launch
import java.util.Calendar

class AttendanceActivity : BaseNavigationActivity() {

    private lateinit var spinner: Spinner
    private lateinit var recyclerView: RecyclerView
    private lateinit var btnSave: Button
    private var selectedBatchId: Int = -1
    private lateinit var batchesList: List<Batch>
    private var studentsList: List<Student> = emptyList()
    private val attendanceMap = mutableMapOf<Int, Boolean>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_attendance_with_drawer)

        // Setup navigation drawer with page title
        setupNavigationDrawer(R.id.toolbar, "Attendance")

        spinner = findViewById(R.id.spinnerAttendanceBatches)
        recyclerView = findViewById(R.id.recyclerViewAttendance)
        btnSave = findViewById(R.id.btnSaveAttendance)
        val btnLoad = findViewById<Button>(R.id.btnLoadStudents)
        val btnViewReports = findViewById<Button>(R.id.btnViewReports)

        recyclerView.layoutManager = LinearLayoutManager(this)

        lifecycleScope.launch {
            batchesList = AppDatabase.getDatabase(this@AttendanceActivity).appDao().getAllBatches()
            val batchNames = batchesList.map { it.name }
            val adapter = ArrayAdapter(this@AttendanceActivity, android.R.layout.simple_spinner_item, batchNames)
            adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
            spinner.adapter = adapter
        }

        spinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                selectedBatchId = batchesList[position].id
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        btnLoad.setOnClickListener {
            if (selectedBatchId != -1) {
                loadStudentsForBatch(selectedBatchId)
            }
        }

        btnViewReports.setOnClickListener {
            startActivity(android.content.Intent(this, AttendanceReportsActivity::class.java))
        }

        btnSave.setOnClickListener {
            saveAttendance()
        }
    }

    private fun loadStudentsForBatch(batchId: Int) {
        lifecycleScope.launch {
            // Use dedicated query method - filters by batch and excludes soft-deleted students
            studentsList = AppDatabase.getDatabase(this@AttendanceActivity).appDao().getStudentsByBatch(batchId)

            if (studentsList.isEmpty()) {
                ToastHelper.warning(this@AttendanceActivity, "No students in this batch")
                btnSave.visibility = View.GONE
            } else {
                studentsList.forEach { attendanceMap[it.id] = true } // Default to present
                recyclerView.adapter = AttendanceAdapter(studentsList, attendanceMap)
                btnSave.visibility = View.VISIBLE
            }
        }
    }

    private fun saveAttendance() {
        lifecycleScope.launch {
            val db = AppDatabase.getDatabase(this@AttendanceActivity)
            val today = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis

            // Check if attendance already exists for today
            val existingAttendance = db.appDao().getAttendanceForDate(today)
            if (existingAttendance.isNotEmpty()) {
                ToastHelper.warning(this@AttendanceActivity, "Attendance for today already exists!")
                return@launch
            }

            studentsList.forEach { student ->
                val attendance = Attendance(
                    studentId = student.id,
                    date = today,
                    isPresent = attendanceMap[student.id] ?: false
                )
                db.appDao().insertAttendance(attendance)
            }

            // Trigger automatic sync
            AutoSyncManager.triggerSyncInBackground(this@AttendanceActivity)

            ToastHelper.success(this@AttendanceActivity, "Attendance Saved")
            finish()
        }
    }

    class AttendanceAdapter(
        private val students: List<Student>,
        private val attendanceMap: MutableMap<Int, Boolean>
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
            holder.name.text = student.name
            holder.checkBox.isChecked = attendanceMap[student.id] ?: false
            holder.checkBox.setOnCheckedChangeListener { _, isChecked ->
                attendanceMap[student.id] = isChecked
            }
        }

        override fun getItemCount() = students.size
    }
}
