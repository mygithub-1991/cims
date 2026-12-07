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
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.p4mindset.tutorials.presentation.batch.BatchListUiState
import com.p4mindset.tutorials.presentation.batch.BatchListViewModel
import com.p4mindset.tutorials.utils.NetworkStatusBanner
import com.p4mindset.tutorials.utils.NetworkStatusHelper
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

/**
 * BatchListActivity - MVVM Pattern
 *
 * Now uses ViewModel for:
 * - State management (survives rotation)
 * - Business logic separation
 * - Testable code
 * - Cleaner architecture
 */
@AndroidEntryPoint
class BatchListActivity : BaseNavigationActivity() {
    override val favoriteKey: String? = "batches"

    // ViewModel injected by Hilt
    private val viewModel: BatchListViewModel by viewModels()

    private lateinit var recyclerView: RecyclerView
    private lateinit var emptyState: LinearLayout
    private lateinit var loadingIndicator: ProgressBar
    private lateinit var searchView: SearchView
    private lateinit var swipeRefreshLayout: SwipeRefreshLayout
    private lateinit var networkStatusBanner: NetworkStatusBanner
    private lateinit var networkStatusHelper: NetworkStatusHelper
    private lateinit var adapter: BatchAdapter
    private var teachers: Map<Int, Teacher> = emptyMap()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_batch_list_with_drawer)

        // Setup navigation drawer with page title
        setupNavigationDrawer(R.id.toolbar, "Batches")

        // Initialize views
        recyclerView = findViewById(R.id.recyclerViewBatches)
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
        loadTeachers()

        // Load data AFTER observers are set up
        viewModel.ensureDataLoaded()

        if (!com.p4mindset.tutorials.auth.Access.can(this, "batches", true)) findViewById<FloatingActionButton>(R.id.fabAddBatch).visibility = android.view.View.GONE
        findViewById<FloatingActionButton>(R.id.fabAddBatch).setOnClickListener {
            startActivity(Intent(this, AddBatchActivity::class.java))
        }

        findViewById<Button>(R.id.btnAddFirstBatch).setOnClickListener {
            startActivity(Intent(this, AddBatchActivity::class.java))
        }
    }

    /**
     * Setup LiveData observers - Heart of MVVM pattern
     */
    private fun setupObservers() {
        // Observe UI state changes
        viewModel.uiState.observe(this) { state ->
            when (state) {
                is BatchListUiState.Loading -> showLoading()
                is BatchListUiState.Success -> showSuccess()
                is BatchListUiState.Empty -> showEmpty()
                is BatchListUiState.Error -> showError(state.message)
            }
        }

        // Observe batches data changes
        viewModel.batches.observe(this) { batches ->
            updateRecyclerView(batches)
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

    private fun loadTeachers() {
        lifecycleScope.launch {
            val db = AppDatabase.getDatabase(this@BatchListActivity)
            teachers = db.appDao().getAllTeachers().associateBy { it.id }
        }
    }

    private fun setupSearchView() {
        searchView.setOnQueryTextListener(object : SearchView.OnQueryTextListener {
            override fun onQueryTextSubmit(query: String?): Boolean {
                return false
            }

            override fun onQueryTextChange(newText: String?): Boolean {
                // Delegate to ViewModel - no business logic in Activity!
                viewModel.searchBatches(newText ?: "")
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
        viewModel.loadBatches()
    }

    override fun onPause() {
        super.onPause()
        networkStatusHelper.stopMonitoring()
    }

    private fun updateRecyclerView(batches: List<Batch>) {
        findViewById<android.widget.TextView>(R.id.tvBatchCount).text = "Total batches: ${batches.size}"
        if (batches.isEmpty()) {
            recyclerView.visibility = View.GONE
            emptyState.visibility = View.VISIBLE
        } else {
            recyclerView.visibility = View.VISIBLE
            emptyState.visibility = View.GONE
            adapter = BatchAdapter(batches, teachers) { batch, action ->
                when (action) {
                    "edit" -> editBatch(batch)
                    "view" -> DetailActivity.open(this, "batch", batch.id)
                    "delete" -> confirmDelete(batch)
                }
            }
            recyclerView.adapter = adapter
        }
    }

    private fun editBatch(batch: Batch) {
        val intent = Intent(this, AddBatchActivity::class.java)
        intent.putExtra("BATCH_ID", batch.id)
        intent.putExtra("EDIT_MODE", true)
        startActivity(intent)
    }

    private fun confirmDelete(batch: Batch) {
        lifecycleScope.launch {
            val db = AppDatabase.getDatabase(this@BatchListActivity)
            // Check if batch has students
            val studentsInBatch = db.appDao().getStudentsByBatch(batch.id)

            if (studentsInBatch.isNotEmpty()) {
                // Show warning with student count
                AlertDialog.Builder(this@BatchListActivity)
                    .setTitle("Cannot Delete Batch")
                    .setMessage("This batch has ${studentsInBatch.size} student(s) enrolled:\n\n" +
                            studentsInBatch.take(5).joinToString("\n") { "• ${it.name} (${it.rollNumber})" } +
                            if (studentsInBatch.size > 5) "\n...and ${studentsInBatch.size - 5} more" else "" +
                            "\n\nPlease move or remove students before deleting this batch.")
                    .setPositiveButton("OK", null)
                    .show()
            } else {
                // No students, safe to delete
                AlertDialog.Builder(this@BatchListActivity)
                    .setTitle("Delete Batch")
                    .setMessage("Are you sure you want to delete ${batch.name}? This can be recovered from the Recovery section.")
                    .setPositiveButton("Delete") { _, _ ->
                        deleteBatch(batch)
                    }
                    .setNegativeButton("Cancel", null)
                    .show()
            }
        }
    }

    private fun deleteBatch(batch: Batch) {
        // Delegate to ViewModel
        viewModel.deleteBatch(batch.id)
        ToastHelper.success(this, "Batch deleted successfully")
    }

    class BatchAdapter(
        private val batches: List<Batch>,
        private val teachers: Map<Int, Teacher>,
        private val onAction: (Batch, String) -> Unit
    ) : RecyclerView.Adapter<BatchAdapter.ViewHolder>() {

        class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
            val name: TextView = view.findViewById(android.R.id.text1)
            val details: TextView = view.findViewById(android.R.id.text2)
            val btnEdit: ImageButton = view.findViewById(R.id.btnEdit)
            val btnDelete: ImageButton = view.findViewById(R.id.btnDelete)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            val view = LayoutInflater.from(parent.context)
                .inflate(R.layout.item_batch, parent, false)
            return ViewHolder(view)
        }

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            val batch = batches[position]
            val teacherName = teachers[batch.teacherId]?.name ?: "Unknown Teacher"
            holder.name.text = batch.name
            holder.details.text = "Time: ${batch.time} | Teacher: $teacherName"

            holder.itemView.setOnClickListener { onAction(batch, "view") }
            holder.btnEdit.setOnClickListener {
                onAction(batch, "edit")
            }

            holder.btnDelete.setOnClickListener {
                onAction(batch, "delete")
            }
        }

        override fun getItemCount() = batches.size
    }
}
