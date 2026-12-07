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
import com.p4mindset.tutorials.presentation.teacher.TeacherListUiState
import com.p4mindset.tutorials.presentation.teacher.TeacherListViewModel
import com.p4mindset.tutorials.utils.NetworkStatusBanner
import com.p4mindset.tutorials.utils.NetworkStatusHelper
import dagger.hilt.android.AndroidEntryPoint

/**
 * TeacherListActivity - MVVM Pattern
 *
 * Now uses ViewModel for:
 * - State management (survives rotation)
 * - Business logic separation
 * - Testable code
 * - Cleaner architecture
 */
@AndroidEntryPoint
class TeacherListActivity : BaseNavigationActivity() {
    override val favoriteKey: String? = "teachers"

    // ViewModel injected by Hilt
    private val viewModel: TeacherListViewModel by viewModels()

    private lateinit var recyclerView: RecyclerView
    private lateinit var emptyState: LinearLayout
    private lateinit var loadingIndicator: ProgressBar
    private lateinit var searchView: SearchView
    private lateinit var swipeRefreshLayout: SwipeRefreshLayout
    private lateinit var networkStatusBanner: NetworkStatusBanner
    private lateinit var networkStatusHelper: NetworkStatusHelper
    private lateinit var adapter: TeacherAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_teacher_list_with_drawer)

        // Setup navigation drawer with page title
        setupNavigationDrawer(R.id.toolbar, "Teachers")

        // Initialize views
        recyclerView = findViewById(R.id.recyclerViewTeachers)
        emptyState = findViewById(R.id.emptyState)
        loadingIndicator = findViewById<ProgressBar>(R.id.progressBar) ?: ProgressBar(this)
        searchView = findViewById(R.id.searchView)
        swipeRefreshLayout = findViewById(R.id.swipeRefreshLayout)
        networkStatusBanner = findViewById(R.id.networkStatusBanner)
        networkStatusHelper = NetworkStatusHelper(this, networkStatusBanner)
        recyclerView.layoutManager = LinearLayoutManager(this)

        setupSearchView()
        setupPullToRefresh()
        setupObservers()

        // Load data AFTER observers are set up
        viewModel.ensureDataLoaded()

        if (!com.p4mindset.tutorials.auth.Access.can(this, "teachers", true)) findViewById<FloatingActionButton>(R.id.fabAddTeacher).visibility = android.view.View.GONE
        findViewById<FloatingActionButton>(R.id.fabAddTeacher).setOnClickListener {
            startActivity(Intent(this, AddTeacherActivity::class.java))
        }

        findViewById<Button>(R.id.btnAddFirstTeacher).setOnClickListener {
            startActivity(Intent(this, AddTeacherActivity::class.java))
        }
    }

    /**
     * Setup LiveData observers - Heart of MVVM pattern
     */
    private fun setupObservers() {
        // Observe UI state changes
        viewModel.uiState.observe(this) { state ->
            when (state) {
                is TeacherListUiState.Loading -> showLoading()
                is TeacherListUiState.Success -> showSuccess()
                is TeacherListUiState.Empty -> showEmpty()
                is TeacherListUiState.Error -> showError(state.message)
            }
        }

        // Observe teachers data changes
        viewModel.teachers.observe(this) { teachers ->
            updateRecyclerView(teachers)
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
                viewModel.searchTeachers(newText ?: "")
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
        // No need to manually load - ViewModel does it automatically
    }

    override fun onDataSynced() {
        viewModel.loadTeachers()
    }

    override fun onPause() {
        super.onPause()
        networkStatusHelper.stopMonitoring()
    }

    private fun updateRecyclerView(teachers: List<Teacher>) {
        findViewById<android.widget.TextView>(R.id.tvTeacherCount).text = "Total teachers: ${teachers.size}"
        if (teachers.isEmpty()) {
            recyclerView.visibility = View.GONE
            emptyState.visibility = View.VISIBLE
        } else {
            recyclerView.visibility = View.VISIBLE
            emptyState.visibility = View.GONE
            adapter = TeacherAdapter(teachers) { teacher, action ->
                when (action) {
                    "edit" -> editTeacher(teacher)
                    "view" -> DetailActivity.open(this, "teacher", teacher.id)
                    "delete" -> confirmDelete(teacher)
                }
            }
            recyclerView.adapter = adapter
        }
    }

    private fun editTeacher(teacher: Teacher) {
        val intent = Intent(this, AddTeacherActivity::class.java)
        intent.putExtra("TEACHER_ID", teacher.id)
        intent.putExtra("EDIT_MODE", true)
        startActivity(intent)
    }

    private fun confirmDelete(teacher: Teacher) {
        AlertDialog.Builder(this)
            .setTitle("Delete Teacher")
            .setMessage("Are you sure you want to delete ${teacher.name}? This can be recovered from the Recovery section.")
            .setPositiveButton("Delete") { _, _ ->
                // Delegate to ViewModel
                viewModel.deleteTeacher(teacher.id)
                ToastHelper.success(this, "Teacher deleted successfully")
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    class TeacherAdapter(
        private val teachers: List<Teacher>,
        private val onAction: (Teacher, String) -> Unit
    ) : RecyclerView.Adapter<TeacherAdapter.ViewHolder>() {

        class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
            val name: TextView = view.findViewById(android.R.id.text1)
            val subject: TextView = view.findViewById(android.R.id.text2)
            val btnEdit: ImageButton = view.findViewById(R.id.btnEdit)
            val btnDelete: ImageButton = view.findViewById(R.id.btnDelete)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            val view = LayoutInflater.from(parent.context)
                .inflate(R.layout.item_teacher, parent, false)
            return ViewHolder(view)
        }

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            val teacher = teachers[position]
            holder.name.text = teacher.name
            holder.subject.text = "Subject: ${teacher.subject} | Contact: ${teacher.contactNumber}"

            holder.itemView.setOnClickListener { onAction(teacher, "view") }
            holder.btnEdit.setOnClickListener {
                onAction(teacher, "edit")
            }

            holder.btnDelete.setOnClickListener {
                onAction(teacher, "delete")
            }
        }

        override fun getItemCount() = teachers.size
    }
}
