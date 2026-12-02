package com.p4mindset.tutorials

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.widget.SearchView
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.p4mindset.tutorials.presentation.student.StudentListUiState
import com.p4mindset.tutorials.presentation.student.StudentListViewModel
import com.p4mindset.tutorials.utils.NetworkStatusBanner
import com.p4mindset.tutorials.utils.NetworkStatusHelper
import dagger.hilt.android.AndroidEntryPoint

/**
 * StudentListActivity - MVVM Pattern
 *
 * Now uses ViewModel for:
 * - State management (survives rotation)
 * - Business logic separation
 * - Testable code
 * - Cleaner architecture
 */
@AndroidEntryPoint
class StudentListActivity : BaseNavigationActivity() {

    // ViewModel injected by Hilt
    private val viewModel: StudentListViewModel by viewModels()

    private lateinit var recyclerView: RecyclerView
    private lateinit var emptyState: LinearLayout
    private lateinit var loadingIndicator: ProgressBar
    private lateinit var searchView: SearchView
    private lateinit var spinnerBatchFilter: android.widget.Spinner
    private lateinit var tvStudentCount: android.widget.TextView
    private var batchFilterIds: List<Int?> = listOf(null)
    private lateinit var swipeRefreshLayout: SwipeRefreshLayout
    private lateinit var networkStatusBanner: NetworkStatusBanner
    private lateinit var networkStatusHelper: NetworkStatusHelper
    private lateinit var adapter: StudentAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_student_list_with_drawer)

        // Setup navigation drawer with page title
        setupNavigationDrawer(R.id.toolbar, "Students")

        // Initialize views
        recyclerView = findViewById(R.id.recyclerViewStudents)
        emptyState = findViewById(R.id.emptyState)
        loadingIndicator = findViewById<ProgressBar>(R.id.progressBar) ?: ProgressBar(this)
        searchView = findViewById(R.id.searchView)
        spinnerBatchFilter = findViewById(R.id.spinnerBatchFilter)
        tvStudentCount = findViewById(R.id.tvStudentCount)
        swipeRefreshLayout = findViewById(R.id.swipeRefreshLayout)
        networkStatusBanner = findViewById(R.id.networkStatusBanner)
        networkStatusHelper = NetworkStatusHelper(this, networkStatusBanner)
        recyclerView.layoutManager = LinearLayoutManager(this)

        // Setup observers FIRST before any data loading
        setupObservers()
        setupSearchView()
        setupBatchFilter()
        setupPullToRefresh()

        // Load data AFTER observers are set up
        android.util.Log.d("StudentListActivity", "onCreate: About to call ensureDataLoaded")
        viewModel.ensureDataLoaded()
        android.util.Log.d("StudentListActivity", "onCreate: Called ensureDataLoaded")

        findViewById<FloatingActionButton>(R.id.fabAddStudent).setOnClickListener {
            startActivity(Intent(this, AddStudentActivity::class.java))
        }

        findViewById<Button>(R.id.btnAddFirstStudent).setOnClickListener {
            startActivity(Intent(this, AddStudentActivity::class.java))
        }
    }

    /**
     * Setup LiveData observers - Heart of MVVM pattern
     */
    private fun setupObservers() {
        android.util.Log.d("StudentListActivity", "setupObservers: Setting up observers")

        // Observe UI state changes
        viewModel.uiState.observe(this) { state ->
            android.util.Log.d("StudentListActivity", "uiState changed: $state")
            when (state) {
                is StudentListUiState.Loading -> showLoading()
                is StudentListUiState.Success -> showSuccess()
                is StudentListUiState.Empty -> showEmpty()
                is StudentListUiState.Error -> showError(state.message)
            }
        }

        // Observe students data changes
        viewModel.students.observe(this) { students: List<StudentWithFees> ->
            android.util.Log.d("StudentListActivity", "students changed: ${students.size} students")
            tvStudentCount.text = "Total students: ${students.size}"
            updateRecyclerView(students)
        }
    }

    /** Batch dropdown ("All batches" + each batch); works together with the search box. */
    private fun setupBatchFilter() {
        viewModel.batches.observe(this) { batches ->
            batchFilterIds = listOf<Int?>(null) + batches.map { it.id }
            val names = listOf("All batches") + batches.map { it.name }
            spinnerBatchFilter.adapter = android.widget.ArrayAdapter(
                this, android.R.layout.simple_spinner_dropdown_item, names
            )
            spinnerBatchFilter.setSelection(batchFilterIds.indexOf(viewModel.batchFilterId).coerceAtLeast(0), false)
        }
        spinnerBatchFilter.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: View?, position: Int, id: Long) {
                viewModel.setBatchFilter(batchFilterIds.getOrNull(position))
            }
            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) {}
        }
    }

    private fun showLoading() {
        recyclerView.visibility = View.GONE
        emptyState.visibility = View.GONE
        loadingIndicator.visibility = View.VISIBLE
    }

    private fun showSuccess() {
        loadingIndicator.visibility = View.GONE
        recyclerView.visibility = View.VISIBLE
        emptyState.visibility = View.GONE
    }

    private fun showEmpty() {
        loadingIndicator.visibility = View.GONE
        recyclerView.visibility = View.GONE
        emptyState.visibility = View.VISIBLE
    }

    private fun showError(message: String) {
        loadingIndicator.visibility = View.GONE
        ToastHelper.error(this, message)
    }

    private fun setupSearchView() {
        searchView.setOnQueryTextListener(object : SearchView.OnQueryTextListener {
            override fun onQueryTextSubmit(query: String?): Boolean {
                return false
            }

            override fun onQueryTextChange(newText: String?): Boolean {
                // Delegate to ViewModel - no business logic in Activity!
                viewModel.searchStudents(newText ?: "")
                return true
            }
        })
    }

    private fun setupPullToRefresh() {
        swipeRefreshLayout.setColorSchemeResources(
            R.color.primaryColor,
            R.color.secondaryColor,
            R.color.primaryDarkColor
        )

        swipeRefreshLayout.setOnRefreshListener {
            // Delegate to ViewModel
            viewModel.refresh()
            swipeRefreshLayout.isRefreshing = false
            ToastHelper.success(this, "Data refreshed")
        }
    }

    override fun onResume() {
        super.onResume()
        networkStatusHelper.startMonitoring()
        // Reload data when returning from other screens
        viewModel.loadBatches()
        viewModel.loadStudents()
    }

    override fun onDataSynced() {
        viewModel.loadStudents()
    }

    override fun onPause() {
        super.onPause()
        networkStatusHelper.stopMonitoring()
    }

    private fun updateRecyclerView(students: List<StudentWithFees>) {
        if (students.isEmpty()) {
            recyclerView.visibility = View.GONE
            emptyState.visibility = View.VISIBLE
        } else {
            recyclerView.visibility = View.VISIBLE
            emptyState.visibility = View.GONE
            adapter = StudentAdapter(students) { studentWithFees, action ->
                when (action) {
                    "edit" -> editStudent(studentWithFees.student)
                    "delete" -> confirmDelete(studentWithFees.student)
                }
            }
            recyclerView.adapter = adapter
        }
    }

    private fun editStudent(student: Student) {
        val intent = Intent(this, AddStudentActivity::class.java)
        intent.putExtra("STUDENT_ID", student.id)
        intent.putExtra("EDIT_MODE", true)
        startActivity(intent)
    }

    private fun confirmDelete(student: Student) {
        AlertDialog.Builder(this)
            .setTitle("Delete Student")
            .setMessage("Are you sure you want to delete ${student.name}? This can be recovered from the Recovery section.")
            .setPositiveButton("Delete") { _, _ ->
                // Delegate to ViewModel
                viewModel.deleteStudent(student.id)
                ToastHelper.success(this, "Student deleted successfully")
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    class StudentAdapter(
        private val students: List<StudentWithFees>,
        private val onAction: (StudentWithFees, String) -> Unit
    ) : RecyclerView.Adapter<StudentAdapter.ViewHolder>() {

        class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
            val name: TextView = view.findViewById(android.R.id.text1)
            val roll: TextView = view.findViewById(android.R.id.text2)
            val btnEdit: ImageButton = view.findViewById(R.id.btnEdit)
            val btnDelete: ImageButton = view.findViewById(R.id.btnDelete)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            val view = LayoutInflater.from(parent.context)
                .inflate(R.layout.item_student, parent, false)
            return ViewHolder(view)
        }

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            val studentWithFees = students[position]
            val student = studentWithFees.student
            holder.name.text = student.name

            // Show paid fees vs total fees with payment status
            val paidAmount = String.format("%.0f", studentWithFees.paidFees)
            val totalAmount = String.format("%.0f", student.totalFees)
            val paymentStatus = if (studentWithFees.isFullyPaid) "✓" else "⚠"
            holder.roll.text = "Roll: ${student.rollNumber} | $paymentStatus Paid: ₹$paidAmount / ₹$totalAmount"

            holder.btnEdit.setOnClickListener {
                onAction(studentWithFees, "edit")
            }

            holder.btnDelete.setOnClickListener {
                onAction(studentWithFees, "delete")
            }
        }

        override fun getItemCount() = students.size
    }
}
