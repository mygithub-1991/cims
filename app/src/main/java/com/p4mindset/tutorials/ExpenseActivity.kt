package com.p4mindset.tutorials

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.widget.SearchView
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.floatingactionbutton.FloatingActionButton
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

class ExpenseActivity : BaseNavigationActivity() {

    private lateinit var recyclerView: RecyclerView
    private lateinit var emptyState: LinearLayout
    private lateinit var searchView: SearchView
    private lateinit var adapter: ExpenseAdapter
    private lateinit var tvTotalExpenses: TextView
    private var allExpenses: List<Expense> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_expense_with_drawer)

        // Setup navigation drawer
        setupNavigationDrawer(R.id.toolbar, "Expenses")

        recyclerView = findViewById(R.id.recyclerViewExpenses)
        emptyState = findViewById(R.id.emptyState)
        searchView = findViewById(R.id.searchView)
        tvTotalExpenses = findViewById(R.id.tvTotalExpenses)
        recyclerView.layoutManager = LinearLayoutManager(this)

        setupSearchView()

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

    private fun setupSearchView() {
        searchView.setOnQueryTextListener(object : SearchView.OnQueryTextListener {
            override fun onQueryTextSubmit(query: String?): Boolean {
                return false
            }

            override fun onQueryTextChange(newText: String?): Boolean {
                filterExpenses(newText ?: "")
                return true
            }
        })
    }

    private fun filterExpenses(query: String) {
        val filteredList = if (query.isEmpty()) {
            allExpenses
        } else {
            allExpenses.filter { expense ->
                expense.category.contains(query, ignoreCase = true) ||
                expense.description.contains(query, ignoreCase = true) ||
                expense.vendorName?.contains(query, ignoreCase = true) == true ||
                expense.receiptNumber?.contains(query, ignoreCase = true) == true
            }
        }
        updateRecyclerView(filteredList)
    }

    override fun onResume() {
        super.onResume()
        loadExpenses()
    }

    private fun loadExpenses() {
        lifecycleScope.launch {
            val db = AppDatabase.getDatabase(this@ExpenseActivity)
            allExpenses = db.appDao().getAllExpenses()
            val totalExpenses = db.appDao().getTotalExpenses() ?: 0.0

            tvTotalExpenses.text = "Total: ₹${String.format("%.2f", totalExpenses)}"
            filterExpenses(searchView.query.toString())
        }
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
                deleteExpense(expense)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun deleteExpense(expense: Expense) {
        lifecycleScope.launch {
            val db = AppDatabase.getDatabase(this@ExpenseActivity)
            db.appDao().softDeleteExpense(expense.id, System.currentTimeMillis())
            ToastHelper.success(this@ExpenseActivity, "Expense deleted successfully")
            loadExpenses()
        }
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
        holder.tvAmount.text = "₹${String.format("%.2f", expense.amount)}"
        holder.tvDate.text = dateFormat.format(expense.expenseDate)
        holder.tvPaymentMethod.text = expense.paymentMethod

        holder.btnEdit.setOnClickListener { onAction(expense, "edit") }
        holder.btnDelete.setOnClickListener { onAction(expense, "delete") }
    }

    override fun getItemCount() = expenses.size
}
