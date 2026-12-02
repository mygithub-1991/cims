package com.p4mindset.tutorials

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.widget.SearchView
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import com.p4mindset.tutorials.presentation.fee.FeeListItem
import com.p4mindset.tutorials.presentation.fee.FeeListUiState
import com.p4mindset.tutorials.presentation.fee.FeeListViewModel
import dagger.hilt.android.AndroidEntryPoint

/**
 * Fee List Activity - Shows all fee collection records with student details
 *
 * Features:
 * - View all fee collections
 * - Search by student name/roll number/receipt ID
 * - Filter by payment method
 * - View total collected
 * - Delete (void) fee records
 */
@AndroidEntryPoint
class FeeListActivity : BaseNavigationActivity() {

    private val viewModel: FeeListViewModel by viewModels()

    private lateinit var recyclerView: RecyclerView
    private lateinit var emptyState: LinearLayout
    private lateinit var progressBar: ProgressBar
    private lateinit var searchView: SearchView
    private lateinit var swipeRefreshLayout: SwipeRefreshLayout
    private lateinit var tvTotalCollected: TextView
    private lateinit var spinnerFilter: Spinner

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_fee_list_with_drawer)

        setupNavigationDrawer(R.id.toolbar, "Fee Collection History")

        // Initialize views
        recyclerView = findViewById(R.id.recyclerViewFeeList)
        emptyState = findViewById(R.id.emptyState)
        progressBar = findViewById(R.id.progressBar)
        searchView = findViewById(R.id.searchView)
        swipeRefreshLayout = findViewById(R.id.swipeRefreshLayout)
        tvTotalCollected = findViewById(R.id.tvTotalCollected)
        spinnerFilter = findViewById(R.id.spinnerPaymentMethodFilter)

        recyclerView.layoutManager = LinearLayoutManager(this)

        setupSearchView()
        setupPullToRefresh()
        setupPaymentMethodFilter()
        setupObservers()

        // Load data AFTER observers are set up
        viewModel.ensureDataLoaded()
    }

    private fun setupObservers() {
        // Observe UI state
        viewModel.uiState.observe(this) { state ->
            when (state) {
                is FeeListUiState.Loading -> showLoading()
                is FeeListUiState.Success -> showSuccess()
                is FeeListUiState.Empty -> showEmpty()
                is FeeListUiState.Error -> showError(state.message)
            }
        }

        // Observe fee list
        viewModel.feeList.observe(this) { feeList ->
            updateRecyclerView(feeList)
        }

        // Observe total collected
        viewModel.totalCollected.observe(this) { total ->
            lastCollected = total
            renderFeeTotals()
        }
    }

    private fun showLoading() {
        recyclerView.visibility = View.GONE
        emptyState.visibility = View.GONE
        progressBar.visibility = View.VISIBLE
    }

    private fun showSuccess() {
        progressBar.visibility = View.GONE
        recyclerView.visibility = View.VISIBLE
        emptyState.visibility = View.GONE
    }

    private fun showEmpty() {
        progressBar.visibility = View.GONE
        recyclerView.visibility = View.GONE
        emptyState.visibility = View.VISIBLE
    }

    private fun showError(message: String) {
        progressBar.visibility = View.GONE
        ToastHelper.error(this, message)
    }

    private fun setupSearchView() {
        searchView.setOnQueryTextListener(object : SearchView.OnQueryTextListener {
            override fun onQueryTextSubmit(query: String?): Boolean = false

            override fun onQueryTextChange(newText: String?): Boolean {
                viewModel.searchFeeRecords(newText ?: "")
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
            viewModel.refresh()
            swipeRefreshLayout.isRefreshing = false
            ToastHelper.success(this, "Data refreshed")
        }
    }

    private fun setupPaymentMethodFilter() {
        val paymentMethods = listOf("ALL", "CASH", "CHEQUE", "UPI", "CARD", "ONLINE")
        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, paymentMethods)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinnerFilter.adapter = adapter

        spinnerFilter.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                viewModel.filterByPaymentMethod(paymentMethods[position])
            }

            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }
    }

    override fun onDataSynced() {
        viewModel.loadFeeRecords()
    }

    override fun onResume() {
        super.onResume()
        // Reload data when returning from other screens
        viewModel.loadFeeRecords()
    }

    private var lastCollected = 0.0
    private var lastFeeCount = 0

    private fun renderFeeTotals() {
        tvTotalCollected.text = "Total Collected: ₹${String.format("%.2f", lastCollected)}  ·  $lastFeeCount records"
    }

    private fun updateRecyclerView(feeList: List<FeeListItem>) {
        lastFeeCount = feeList.size
        renderFeeTotals()
        recyclerView.adapter = FeeListAdapter(feeList) { feeItem, action ->
            when (action) {
                "view" -> viewFeeDetails(feeItem)
                "delete" -> confirmDelete(feeItem)
            }
        }
    }

    private fun viewFeeDetails(feeItem: FeeListItem) {
        val details = """
            Student: ${feeItem.studentName}
            Roll Number: ${feeItem.studentRollNumber}

            Receipt ID: ${feeItem.feeRecord.receiptId}
            Amount Paid: ${feeItem.formattedAmount}
            Payment Method: ${feeItem.feeRecord.paymentMethod}
            Date: ${feeItem.formattedDate}

            ${if (feeItem.feeRecord.remarks.isNullOrEmpty()) "" else "Remarks: ${feeItem.feeRecord.remarks}"}
        """.trimIndent()

        AlertDialog.Builder(this)
            .setTitle("Fee Collection Details")
            .setMessage(details)
            .setPositiveButton("OK", null)
            .setNeutralButton("View Receipt") { _, _ ->
                // TODO: Open PDF receipt if needed
                ToastHelper.info(this, "Receipt: ${feeItem.feeRecord.receiptId}")
            }
            .show()
    }

    private fun confirmDelete(feeItem: FeeListItem) {
        AlertDialog.Builder(this)
            .setTitle("Void Transaction")
            .setMessage("Are you sure you want to void this fee collection of ${feeItem.formattedAmount} for ${feeItem.studentName}? This will reduce the student's paid fees.")
            .setPositiveButton("Void") { _, _ ->
                viewModel.deleteFeeRecord(feeItem.feeRecord.id)
                ToastHelper.success(this, "Transaction voided")
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    /**
     * RecyclerView Adapter for Fee List
     */
    class FeeListAdapter(
        private val feeList: List<FeeListItem>,
        private val onAction: (FeeListItem, String) -> Unit
    ) : RecyclerView.Adapter<FeeListAdapter.ViewHolder>() {

        class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
            val tvStudentName: TextView = view.findViewById(R.id.tvStudentName)
            val tvStudentRoll: TextView = view.findViewById(R.id.tvStudentRoll)
            val tvAmount: TextView = view.findViewById(R.id.tvAmount)
            val tvDate: TextView = view.findViewById(R.id.tvDate)
            val tvPaymentMethod: TextView = view.findViewById(R.id.tvPaymentMethod)
            val tvReceiptId: TextView = view.findViewById(R.id.tvReceiptId)
            val btnView: ImageButton = view.findViewById(R.id.btnView)
            val btnDelete: ImageButton = view.findViewById(R.id.btnDelete)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            val view = LayoutInflater.from(parent.context)
                .inflate(R.layout.item_fee_record, parent, false)
            return ViewHolder(view)
        }

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            val feeItem = feeList[position]

            holder.tvStudentName.text = feeItem.studentName
            holder.tvStudentRoll.text = "Roll: ${feeItem.studentRollNumber}"
            holder.tvAmount.text = feeItem.formattedAmount
            holder.tvDate.text = feeItem.formattedDate
            holder.tvPaymentMethod.text = feeItem.feeRecord.paymentMethod
            holder.tvReceiptId.text = "Receipt: ${feeItem.feeRecord.receiptId}"

            holder.btnView.setOnClickListener {
                onAction(feeItem, "view")
            }

            holder.btnDelete.setOnClickListener {
                onAction(feeItem, "delete")
            }

            // Highlight different payment methods with consistent app colors
            when (feeItem.feeRecord.paymentMethod) {
                "CASH" -> holder.tvPaymentMethod.setTextColor(holder.itemView.context.getColor(R.color.success_green))
                "UPI" -> holder.tvPaymentMethod.setTextColor(holder.itemView.context.getColor(R.color.info_blue))
                "CHEQUE" -> holder.tvPaymentMethod.setTextColor(holder.itemView.context.getColor(R.color.warning_yellow))
                "CARD" -> holder.tvPaymentMethod.setTextColor(holder.itemView.context.getColor(R.color.secondaryColor))
                "ONLINE" -> holder.tvPaymentMethod.setTextColor(holder.itemView.context.getColor(R.color.primaryColor))
                else -> holder.tvPaymentMethod.setTextColor(holder.itemView.context.getColor(R.color.secondaryTextColor))
            }
        }

        override fun getItemCount() = feeList.size
    }
}
