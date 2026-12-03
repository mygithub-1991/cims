package com.p4mindset.tutorials

import com.p4mindset.tutorials.utils.toRupees
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ProgressBar
import android.widget.TextView
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.p4mindset.tutorials.presentation.recovery.RecoveryUiState
import com.p4mindset.tutorials.presentation.recovery.RecoveryView
import com.p4mindset.tutorials.presentation.recovery.RecoveryViewModel
import dagger.hilt.android.AndroidEntryPoint
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Activity to view and restore soft-deleted records - MVVM Pattern
 *
 * Now uses ViewModel for:
 * - Managing deleted records across all entities
 * - Restore operations
 * - Multi-view state management
 * - Testable recovery logic
 */
@AndroidEntryPoint
class RecoveryActivity : BaseNavigationActivity() {
    override val favoriteKey: String? = "recovery"

    // ViewModel injected by Hilt
    private val viewModel: RecoveryViewModel by viewModels()

    private lateinit var recyclerView: RecyclerView
    private lateinit var tvEmptyMessage: TextView
    private lateinit var loadingIndicator: ProgressBar
    private lateinit var btnDeletedStudents: Button
    private lateinit var btnDeletedTeachers: Button
    private lateinit var btnDeletedBatches: Button
    private lateinit var btnDeletedExpenses: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_recovery_with_drawer)

        // Setup navigation drawer with page title
        setupNavigationDrawer(R.id.toolbar, "Recovery")

        // Initialize views
        recyclerView = findViewById(R.id.recyclerViewRecovery)
        tvEmptyMessage = findViewById(R.id.tvEmptyMessage)
        loadingIndicator = findViewById<ProgressBar>(R.id.progressBar) ?: ProgressBar(this)
        btnDeletedStudents = findViewById(R.id.btnDeletedStudents)
        btnDeletedTeachers = findViewById(R.id.btnDeletedTeachers)
        btnDeletedBatches = findViewById(R.id.btnDeletedBatches)
        btnDeletedExpenses = findViewById(R.id.btnDeletedExpenses)

        recyclerView.layoutManager = LinearLayoutManager(this)

        // Setup observers BEFORE navigation
        setupObservers()

        // Setup buttons
        setupNavigation()
    }

    /**
     * Setup LiveData observers - Heart of MVVM pattern
     */
    private fun setupObservers() {
        // Observe UI state
        viewModel.uiState.observe(this) { state ->
            when (state) {
                is RecoveryUiState.Loading -> showLoading()
                is RecoveryUiState.Success -> showSuccess()
                is RecoveryUiState.Empty -> showEmpty()
                is RecoveryUiState.Error -> showError(state.message)
            }
        }

        // Observe current view
        viewModel.currentView.observe(this) { view ->
            updateEmptyMessage(view)
        }

        // Observe deleted students
        viewModel.deletedStudents.observe(this) { students ->
            if (viewModel.currentView.value == RecoveryView.STUDENTS && students.isNotEmpty()) {
                recyclerView.adapter = DeletedStudentAdapter(students) { student ->
                    showRestoreDialog(
                        title = "Restore Student?",
                        message = "Do you want to restore ${student.name}?",
                        onConfirm = {
                            viewModel.restoreStudent(student.id)
                            ToastHelper.success(this, "Student restored")
                        }
                    )
                }
            }
        }

        // Observe deleted teachers
        viewModel.deletedTeachers.observe(this) { teachers ->
            if (viewModel.currentView.value == RecoveryView.TEACHERS && teachers.isNotEmpty()) {
                recyclerView.adapter = DeletedTeacherAdapter(teachers) { teacher ->
                    showRestoreDialog(
                        title = "Restore Teacher?",
                        message = "Do you want to restore ${teacher.name}?",
                        onConfirm = {
                            viewModel.restoreTeacher(teacher.id)
                            ToastHelper.success(this, "Teacher restored")
                        }
                    )
                }
            }
        }

        // Observe deleted batches
        viewModel.deletedBatches.observe(this) { batches ->
            if (viewModel.currentView.value == RecoveryView.BATCHES && batches.isNotEmpty()) {
                recyclerView.adapter = DeletedBatchAdapter(batches) { batch ->
                    showRestoreDialog(
                        title = "Restore Batch?",
                        message = "Do you want to restore ${batch.name}?",
                        onConfirm = {
                            viewModel.restoreBatch(batch.id)
                            ToastHelper.success(this, "Batch restored")
                        }
                    )
                }
            }
        }

        // Observe deleted expenses
        viewModel.deletedExpenses.observe(this) { expenses ->
            if (viewModel.currentView.value == RecoveryView.EXPENSES && expenses.isNotEmpty()) {
                recyclerView.adapter = DeletedExpenseAdapter(expenses) { expense ->
                    showRestoreDialog(
                        title = "Restore Expense?",
                        message = "Do you want to restore expense: ${expense.description}?",
                        onConfirm = {
                            viewModel.restoreExpense(expense.id)
                            ToastHelper.success(this, "Expense restored")
                        }
                    )
                }
            }
        }
    }

    private fun showLoading() {
        recyclerView.visibility = View.GONE
        tvEmptyMessage.visibility = View.GONE
        loadingIndicator.visibility = View.VISIBLE
    }

    private fun showSuccess() {
        loadingIndicator.visibility = View.GONE
        recyclerView.visibility = View.VISIBLE
        tvEmptyMessage.visibility = View.GONE
    }

    private fun showEmpty() {
        loadingIndicator.visibility = View.GONE
        recyclerView.visibility = View.GONE
        tvEmptyMessage.visibility = View.VISIBLE
    }

    private fun showError(message: String) {
        loadingIndicator.visibility = View.GONE
        ToastHelper.error(this, message)
    }

    private fun updateEmptyMessage(view: RecoveryView) {
        tvEmptyMessage.text = when (view) {
            RecoveryView.STUDENTS -> "No deleted students"
            RecoveryView.TEACHERS -> "No deleted teachers"
            RecoveryView.BATCHES -> "No deleted batches"
            RecoveryView.EXPENSES -> "No deleted expenses"
        }
    }

    private fun setupNavigation() {
        btnDeletedStudents.setOnClickListener {
            viewModel.showStudents()
        }

        btnDeletedTeachers.setOnClickListener {
            viewModel.showTeachers()
        }

        btnDeletedBatches.setOnClickListener {
            viewModel.showBatches()
        }

        btnDeletedExpenses.setOnClickListener {
            viewModel.showExpenses()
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
            holder.tvDetails.text = "${expense.amount.toRupees()} | ${expense.category} | Deleted: ${dateFormat.format(Date(expense.deletedAt!!))}"

            holder.btnRestore.setOnClickListener {
                onRestore(expense)
            }
        }

        override fun getItemCount() = expenses.size
    }
}
