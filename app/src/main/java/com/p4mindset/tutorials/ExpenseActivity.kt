package com.p4mindset.tutorials

import com.p4mindset.tutorials.utils.toRupees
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
import com.p4mindset.tutorials.presentation.expense.ExpenseListUiState
import com.p4mindset.tutorials.presentation.expense.ExpenseListViewModel
import com.p4mindset.tutorials.utils.NetworkStatusBanner
import com.p4mindset.tutorials.utils.NetworkStatusHelper
import dagger.hilt.android.AndroidEntryPoint
import java.text.SimpleDateFormat
import java.util.*

/**
 * ExpenseActivity - MVVM Pattern
 *
 * Now uses ViewModel for:
 * - State management (survives rotation)
 * - Business logic separation
 * - Testable code
 * - Cleaner architecture
 */
@AndroidEntryPoint
class ExpenseActivity : BaseNavigationActivity() {
    override val favoriteKey: String? = "expenses"

    // ViewModel injected by Hilt
    private val viewModel: ExpenseListViewModel by viewModels()

    private lateinit var recyclerView: RecyclerView
    private lateinit var emptyState: LinearLayout
    private lateinit var loadingIndicator: ProgressBar
    private lateinit var searchView: SearchView
    private lateinit var swipeRefreshLayout: SwipeRefreshLayout
    private lateinit var networkStatusBanner: NetworkStatusBanner
    private lateinit var networkStatusHelper: NetworkStatusHelper
    private lateinit var adapter: ExpenseAdapter
    private lateinit var tvTotalExpenses: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_expense_with_drawer)

        // Setup navigation drawer
        setupNavigationDrawer(R.id.toolbar, "Expenses")

        // Initialize views
        recyclerView = findViewById(R.id.recyclerViewExpenses)
        emptyState = findViewById(R.id.emptyState)
        loadingIndicator = findViewById<ProgressBar>(R.id.progressBar) ?: ProgressBar(this)
        searchView = findViewById(R.id.searchView)
        swipeRefreshLayout = findViewById(R.id.swipeRefreshLayout)
        networkStatusBanner = findViewById(R.id.networkStatusBanner)
        networkStatusHelper = NetworkStatusHelper(this, networkStatusBanner)
        tvTotalExpenses = findViewById(R.id.tvTotalExpenses)
        recyclerView.layoutManager = LinearLayoutManager(this)

        setupSearchView()
        setupPullToRefresh()
        setupObservers()

        // Load data AFTER observers are set up
        viewModel.ensureDataLoaded()

        if (!com.p4mindset.tutorials.auth.Access.can(this, "expenses", true)) findViewById<FloatingActionButton>(R.id.fabAddExpense).visibility = android.view.View.GONE
        findViewById<FloatingActionButton>(R.id.fabAddExpense).setOnClickListener {
            startActivity(Intent(this, AddExpenseActivity::class.java))
        }

        findViewById<Button>(R.id.btnAddFirstExpense).setOnClickListener {
            startActivity(Intent(this, AddExpenseActivity::class.java))
        }

        findViewById<Button>(R.id.btnViewReports).setOnClickListener {
            startActivity(Intent(this, ExpenseReportsActivity::class.java))
        }
    }

    /**
     * Setup LiveData observers - Heart of MVVM pattern
     */
    private fun setupObservers() {
        // Observe UI state changes
        viewModel.uiState.observe(this) { state ->
            when (state) {
                is ExpenseListUiState.Loading -> showLoading()
                is ExpenseListUiState.Success -> showSuccess()
                is ExpenseListUiState.Empty -> showEmpty()
                is ExpenseListUiState.Error -> showError(state.message)
            }
        }

        // Observe expenses data changes
        viewModel.expenses.observe(this) { expenses ->
            lastExpenseCount = expenses.size
            renderExpenseTotals()
            updateRecyclerView(expenses)
        }

        // Observe total expenses
        viewModel.totalExpenses.observe(this) { total ->
            lastExpenseTotal = total
            renderExpenseTotals()
        }
    }

    private var lastExpenseTotal = 0.0
    private var lastExpenseCount = 0

    private fun renderExpenseTotals() {
        tvTotalExpenses.text = "Total: ${lastExpenseTotal.toRupees()}  ·  $lastExpenseCount expenses"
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
                viewModel.searchExpenses(newText ?: "")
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
        viewModel.loadExpenses()
    }

    override fun onPause() {
        super.onPause()
        networkStatusHelper.stopMonitoring()
    }

    private fun updateRecyclerView(expenses: List<Expense>) {
        if (expenses.isEmpty()) {
            recyclerView.visibility = View.GONE
            emptyState.visibility = View.VISIBLE
        } else {
            recyclerView.visibility = View.VISIBLE
            emptyState.visibility = View.GONE
            adapter = ExpenseAdapter(expenses) { expense, action ->
                when (action) {
                    "edit" -> editExpense(expense)
                    "view" -> DetailActivity.open(this, "expense", expense.id)
                    "delete" -> confirmDelete(expense)
                }
            }
            recyclerView.adapter = adapter
        }
    }

    private fun editExpense(expense: Expense) {
        val intent = Intent(this, AddExpenseActivity::class.java)
        intent.putExtra("EXPENSE_ID", expense.id)
        intent.putExtra("EDIT_MODE", true)
        startActivity(intent)
    }

    private fun confirmDelete(expense: Expense) {
        AlertDialog.Builder(this)
            .setTitle("Delete Expense")
            .setMessage("Are you sure you want to delete this expense? This can be recovered from the Recovery section.")
            .setPositiveButton("Delete") { _, _ ->
                // Delegate to ViewModel
                viewModel.deleteExpense(expense.id)
                ToastHelper.success(this, "Expense deleted successfully")
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
}

class ExpenseAdapter(
    private val expenses: List<Expense>,
    private val onAction: (Expense, String) -> Unit
) : RecyclerView.Adapter<ExpenseAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvCategory: TextView = view.findViewById(R.id.tvCategory)
        val tvDescription: TextView = view.findViewById(R.id.tvDescription)
        val tvAmount: TextView = view.findViewById(R.id.tvAmount)
        val tvDate: TextView = view.findViewById(R.id.tvDate)
        val tvPaymentMethod: TextView = view.findViewById(R.id.tvPaymentMethod)
        val btnEdit: ImageButton = view.findViewById(R.id.btnEdit)
        val btnDelete: ImageButton = view.findViewById(R.id.btnDelete)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_expense, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val expense = expenses[position]
        val dateFormat = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())

        holder.tvCategory.text = expense.category
        holder.tvDescription.text = expense.description
        holder.tvAmount.text = expense.amount.toRupees()
        holder.tvDate.text = dateFormat.format(expense.expenseDate)
        holder.tvPaymentMethod.text = expense.paymentMethod

        holder.itemView.setOnClickListener { onAction(expense, "view") }
        holder.btnEdit.setOnClickListener { onAction(expense, "edit") }
        holder.btnDelete.setOnClickListener { onAction(expense, "delete") }
    }

    override fun getItemCount() = expenses.size
}
