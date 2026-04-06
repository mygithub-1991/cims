package com.p4mindset.tutorials

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Activity to view and restore soft-deleted records
 * This provides an admin interface to recover accidentally deleted data
 */
class RecoveryActivity : BaseNavigationActivity() {

    private lateinit var recyclerView: RecyclerView
    private lateinit var tvEmptyMessage: TextView
    private lateinit var btnDeletedStudents: Button
    private lateinit var btnDeletedTeachers: Button
    private lateinit var btnDeletedBatches: Button
    private lateinit var btnDeletedExpenses: Button

    private var currentView: RecoveryView = RecoveryView.STUDENTS

    enum class RecoveryView {
        STUDENTS, TEACHERS, BATCHES, EXPENSES
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_recovery_with_drawer)

        // Setup navigation drawer with page title
        setupNavigationDrawer(R.id.toolbar, "Recovery")

        // Initialize views
        recyclerView = findViewById(R.id.recyclerViewRecovery)
        tvEmptyMessage = findViewById(R.id.tvEmptyMessage)
        btnDeletedStudents = findViewById(R.id.btnDeletedStudents)
        btnDeletedTeachers = findViewById(R.id.btnDeletedTeachers)
        btnDeletedBatches = findViewById(R.id.btnDeletedBatches)
        btnDeletedExpenses = findViewById(R.id.btnDeletedExpenses)

        recyclerView.layoutManager = LinearLayoutManager(this)

        // Setup buttons
        setupNavigation()

        // Load initial view
        loadDeletedStudents()
    }

    private fun setupNavigation() {
        btnDeletedStudents.setOnClickListener {
            currentView = RecoveryView.STUDENTS
            loadDeletedStudents()
        }

        btnDeletedTeachers.setOnClickListener {
            currentView = RecoveryView.TEACHERS
            loadDeletedTeachers()
        }

        btnDeletedBatches.setOnClickListener {
            currentView = RecoveryView.BATCHES
            loadDeletedBatches()
        }

        btnDeletedExpenses.setOnClickListener {
            currentView = RecoveryView.EXPENSES
            loadDeletedExpenses()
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

            ToastHelper.success(this@RecoveryActivity, "Student restored")
            loadDeletedStudents() // Refresh list
        }
    }

    private fun restoreTeacher(teacherId: Int) {
        lifecycleScope.launch {
            AppDatabase.getDatabase(this@RecoveryActivity)
                .appDao()
                .restoreTeacher(teacherId)

            ToastHelper.success(this@RecoveryActivity, "Teacher restored")
            loadDeletedTeachers()
        }
    }

    private fun restoreBatch(batchId: Int) {
        lifecycleScope.launch {
            AppDatabase.getDatabase(this@RecoveryActivity)
                .appDao()
                .restoreBatch(batchId)

            ToastHelper.success(this@RecoveryActivity, "Batch restored")
            loadDeletedBatches()
        }
    }

    private fun loadDeletedExpenses() {
        lifecycleScope.launch {
            val deletedExpenses = AppDatabase.getDatabase(this@RecoveryActivity)
                .appDao()
                .getDeletedExpenses()

            if (deletedExpenses.isEmpty()) {
                showEmptyMessage("No deleted expenses")
            } else {
                hideEmptyMessage()
                recyclerView.adapter = DeletedExpenseAdapter(deletedExpenses) { expense ->
                    showRestoreDialog(
                        title = "Restore Expense?",
                        message = "Do you want to restore expense: ${expense.description}?",
                        onConfirm = {
                            restoreExpense(expense.id)
                        }
                    )
                }
            }
        }
    }

    private fun restoreExpense(expenseId: Int) {
        lifecycleScope.launch {
            AppDatabase.getDatabase(this@RecoveryActivity)
                .appDao()
                .restoreExpense(expenseId)

            ToastHelper.success(this@RecoveryActivity, "Expense restored")
            loadDeletedExpenses()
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
        tvEmptyMessage.text = message
        tvEmptyMessage.visibility = View.VISIBLE
        recyclerView.visibility = View.GONE
    }

    private fun hideEmptyMessage() {
        tvEmptyMessage.visibility = View.GONE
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
            val btnRestore: Button = view.findViewById(R.id.btnRestore)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            val view = LayoutInflater.from(parent.context)
                .inflate(R.layout.item_deleted, parent, false)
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
            val btnRestore: Button = view.findViewById(R.id.btnRestore)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            val view = LayoutInflater.from(parent.context)
                .inflate(R.layout.item_deleted, parent, false)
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
            val btnRestore: Button = view.findViewById(R.id.btnRestore)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            val view = LayoutInflater.from(parent.context)
                .inflate(R.layout.item_deleted, parent, false)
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

    // Adapter for deleted expenses
    class DeletedExpenseAdapter(
        private val expenses: List<Expense>,
        private val onRestore: (Expense) -> Unit
    ) : RecyclerView.Adapter<DeletedExpenseAdapter.ViewHolder>() {

        class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
            val tvName: TextView = view.findViewById(android.R.id.text1)
            val tvDetails: TextView = view.findViewById(android.R.id.text2)
            val btnRestore: Button = view.findViewById(R.id.btnRestore)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            val view = LayoutInflater.from(parent.context)
                .inflate(R.layout.item_deleted, parent, false)
            return ViewHolder(view)
        }

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            val expense = expenses[position]
            val dateFormat = SimpleDateFormat("MMM dd, yyyy HH:mm", Locale.getDefault())

            holder.tvName.text = expense.description
            holder.tvDetails.text = "₹${String.format("%.2f", expense.amount)} | ${expense.category} | Deleted: ${dateFormat.format(Date(expense.deletedAt!!))}"

            holder.btnRestore.setOnClickListener {
                onRestore(expense)
            }
        }

        override fun getItemCount() = expenses.size
    }
}
