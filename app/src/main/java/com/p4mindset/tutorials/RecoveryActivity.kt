package com.p4mindset.tutorials

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

/**
 * Activity to view and restore soft-deleted records
 * This provides an admin interface to recover accidentally deleted data
 */
class RecoveryActivity : AppCompatActivity() {

    private lateinit var recyclerView: RecyclerView
    private lateinit var tvEmptyMessage: TextView
    private lateinit var btnDeletedStudents: Button
    private lateinit var btnDeletedTeachers: Button
    private lateinit var btnDeletedBatches: Button

    private var currentView: RecoveryView = RecoveryView.STUDENTS

    enum class RecoveryView {
        STUDENTS, TEACHERS, BATCHES
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Note: You'll need to create activity_recovery.xml layout
        // setContentView(R.layout.activity_recovery)

        // Initialize views
        // recyclerView = findViewById(R.id.recyclerViewRecovery)
        // tvEmptyMessage = findViewById(R.id.tvEmptyMessage)
        // btnDeletedStudents = findViewById(R.id.btnDeletedStudents)
        // btnDeletedTeachers = findViewById(R.id.btnDeletedTeachers)
        // btnDeletedBatches = findViewById(R.id.btnDeletedBatches)

        recyclerView = RecyclerView(this).apply {
            layoutManager = LinearLayoutManager(this@RecoveryActivity)
        }

        // Setup buttons
        setupNavigation()

        // Load initial view
        loadDeletedStudents()
    }

    private fun setupNavigation() {
        btnDeletedStudents?.setOnClickListener {
            currentView = RecoveryView.STUDENTS
            loadDeletedStudents()
        }

        btnDeletedTeachers?.setOnClickListener {
            currentView = RecoveryView.TEACHERS
            loadDeletedTeachers()
        }

        btnDeletedBatches?.setOnClickListener {
            currentView = RecoveryView.BATCHES
            loadDeletedBatches()
        }
    }

    private fun loadDeletedStudents() {
        lifecycleScope.launch {
            val deletedStudents = AppDatabase.getDatabase(this@RecoveryActivity)
                .appDao()
                .getDeletedStudents()

            if (deletedStudents.isEmpty()) {
                showEmptyMessage("No deleted students")
            } else {
                hideEmptyMessage()
                recyclerView.adapter = DeletedStudentAdapter(deletedStudents) { student ->
                    showRestoreDialog(
                        title = "Restore Student?",
                        message = "Do you want to restore ${student.name}?",
                        onConfirm = {
                            restoreStudent(student.id)
                        }
                    )
                }
            }
        }
    }

    private fun loadDeletedTeachers() {
        lifecycleScope.launch {
            val deletedTeachers = AppDatabase.getDatabase(this@RecoveryActivity)
                .appDao()
                .getDeletedTeachers()

            if (deletedTeachers.isEmpty()) {
                showEmptyMessage("No deleted teachers")
            } else {
                hideEmptyMessage()
                recyclerView.adapter = DeletedTeacherAdapter(deletedTeachers) { teacher ->
                    showRestoreDialog(
                        title = "Restore Teacher?",
                        message = "Do you want to restore ${teacher.name}?",
                        onConfirm = {
                            restoreTeacher(teacher.id)
                        }
                    )
                }
            }
        }
    }

    private fun loadDeletedBatches() {
        lifecycleScope.launch {
            val deletedBatches = AppDatabase.getDatabase(this@RecoveryActivity)
                .appDao()
                .getDeletedBatches()

            if (deletedBatches.isEmpty()) {
                showEmptyMessage("No deleted batches")
            } else {
                hideEmptyMessage()
                recyclerView.adapter = DeletedBatchAdapter(deletedBatches) { batch ->
                    showRestoreDialog(
                        title = "Restore Batch?",
                        message = "Do you want to restore ${batch.name}?",
                        onConfirm = {
                            restoreBatch(batch.id)
                        }
                    )
                }
            }
        }
    }

    private fun restoreStudent(studentId: Int) {
        lifecycleScope.launch {
            AppDatabase.getDatabase(this@RecoveryActivity)
                .appDao()
                .restoreStudent(studentId)

            Toast.makeText(this@RecoveryActivity, "Student restored", Toast.LENGTH_SHORT).show()
            loadDeletedStudents() // Refresh list
        }
    }

    private fun restoreTeacher(teacherId: Int) {
        lifecycleScope.launch {
            AppDatabase.getDatabase(this@RecoveryActivity)
                .appDao()
                .restoreTeacher(teacherId)

            Toast.makeText(this@RecoveryActivity, "Teacher restored", Toast.LENGTH_SHORT).show()
            loadDeletedTeachers()
        }
    }

    private fun restoreBatch(batchId: Int) {
        lifecycleScope.launch {
            AppDatabase.getDatabase(this@RecoveryActivity)
                .appDao()
                .restoreBatch(batchId)

            Toast.makeText(this@RecoveryActivity, "Batch restored", Toast.LENGTH_SHORT).show()
            loadDeletedBatches()
        }
    }

    private fun showRestoreDialog(title: String, message: String, onConfirm: () -> Unit) {
        AlertDialog.Builder(this)
            .setTitle(title)
            .setMessage(message)
            .setPositiveButton("Restore") { _, _ ->
                onConfirm()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showEmptyMessage(message: String) {
        tvEmptyMessage?.text = message
        tvEmptyMessage?.visibility = View.VISIBLE
        recyclerView.visibility = View.GONE
    }

    private fun hideEmptyMessage() {
        tvEmptyMessage?.visibility = View.GONE
        recyclerView.visibility = View.VISIBLE
    }

    // Adapter for deleted students
    class DeletedStudentAdapter(
        private val students: List<Student>,
        private val onRestore: (Student) -> Unit
    ) : RecyclerView.Adapter<DeletedStudentAdapter.ViewHolder>() {

        class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
            val tvName: TextView = view.findViewById(android.R.id.text1)
            val tvDetails: TextView = view.findViewById(android.R.id.text2)
            val btnRestore: Button = Button(view.context).apply {
                text = "Restore"
            }
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            val view = LayoutInflater.from(parent.context)
                .inflate(android.R.layout.simple_list_item_2, parent, false)
            return ViewHolder(view)
        }

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            val student = students[position]
            val dateFormat = SimpleDateFormat("MMM dd, yyyy HH:mm", Locale.getDefault())

            holder.tvName.text = student.name
            holder.tvDetails.text = "Roll: ${student.rollNumber} | Deleted: ${dateFormat.format(Date(student.deletedAt!!))}"

            holder.btnRestore.setOnClickListener {
                onRestore(student)
            }
        }

        override fun getItemCount() = students.size
    }

    // Adapter for deleted teachers
    class DeletedTeacherAdapter(
        private val teachers: List<Teacher>,
        private val onRestore: (Teacher) -> Unit
    ) : RecyclerView.Adapter<DeletedTeacherAdapter.ViewHolder>() {

        class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
            val tvName: TextView = view.findViewById(android.R.id.text1)
            val tvDetails: TextView = view.findViewById(android.R.id.text2)
            val btnRestore: Button = Button(view.context).apply {
                text = "Restore"
            }
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            val view = LayoutInflater.from(parent.context)
                .inflate(android.R.layout.simple_list_item_2, parent, false)
            return ViewHolder(view)
        }

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            val teacher = teachers[position]
            val dateFormat = SimpleDateFormat("MMM dd, yyyy HH:mm", Locale.getDefault())

            holder.tvName.text = teacher.name
            holder.tvDetails.text = "Subject: ${teacher.subject} | Deleted: ${dateFormat.format(Date(teacher.deletedAt!!))}"

            holder.btnRestore.setOnClickListener {
                onRestore(teacher)
            }
        }

        override fun getItemCount() = teachers.size
    }

    // Adapter for deleted batches
    class DeletedBatchAdapter(
        private val batches: List<Batch>,
        private val onRestore: (Batch) -> Unit
    ) : RecyclerView.Adapter<DeletedBatchAdapter.ViewHolder>() {

        class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
            val tvName: TextView = view.findViewById(android.R.id.text1)
            val tvDetails: TextView = view.findViewById(android.R.id.text2)
            val btnRestore: Button = Button(view.context).apply {
                text = "Restore"
            }
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            val view = LayoutInflater.from(parent.context)
                .inflate(android.R.layout.simple_list_item_2, parent, false)
            return ViewHolder(view)
        }

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            val batch = batches[position]
            val dateFormat = SimpleDateFormat("MMM dd, yyyy HH:mm", Locale.getDefault())

            holder.tvName.text = batch.name
            holder.tvDetails.text = "Time: ${batch.time} | Deleted: ${dateFormat.format(Date(batch.deletedAt!!))}"

            holder.btnRestore.setOnClickListener {
                onRestore(batch)
            }
        }

        override fun getItemCount() = batches.size
    }
}
