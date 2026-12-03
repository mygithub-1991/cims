package com.p4mindset.tutorials

import com.p4mindset.tutorials.utils.toRupees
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
    override val favoriteKey: String? = "fee_history"

    private val viewModel: FeeListViewModel by viewModels()

    private lateinit var recyclerView: RecyclerView
    private lateinit var emptyState: LinearLayout
    private lateinit var progressBar: ProgressBar
    private lateinit var searchView: SearchView
    private lateinit var swipeRefreshLayout: SwipeRefreshLayout
    private lateinit var tvTotalCollected: TextView
    private lateinit var spinnerFilter: Spinner

    companion object {
        const val EXTRA_SEARCH = "search"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_fee_list_with_drawer)

        setupNavigationDrawer(R.id.toolbar, "Fee History")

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
        intent.getStringExtra(EXTRA_SEARCH)?.let { searchView.setQuery(it, true) }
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
        val paymentMethods = listOf("ALL", "Cash", "UPI", "Cheque", "Bank Transfer", "Card", "Online")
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
        tvTotalCollected.text = "Total Collected: ${lastCollected.toRupees()}  ·  $lastFeeCount records"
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
            .setNeutralButton("Share receipt") { _, _ ->
                viewModel.buildReceipt(feeItem) { file ->
                    if (file == null) ToastHelper.error(this, "Could not create the receipt")
                    else com.p4mindset.tutorials.utils.ReportExporter.share(
                        this, file, "application/pdf", "Fee Receipt - ${feeItem.feeRecord.receiptId}",
                        "Fee receipt from P4 Mindset Tutorials."
                    )
                }
            }
            .show()
    }

    private fun confirmDelete(feeItem: FeeListItem) {
        val reason = EditText(this).apply {
            hint = "Reason for voiding (required)"
            inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE
            filters = arrayOf(android.text.InputFilter.LengthFilter(500))
        }
        val pad = (20 * resources.displayMetrics.density).toInt()
        val box = FrameLayout(this).apply { setPadding(pad, 0, pad, 0); addView(reason) }
        val dialog = AlertDialog.Builder(this)
            .setTitle("Void Transaction")
            .setMessage("Void this fee collection of ${feeItem.formattedAmount} for ${feeItem.studentName}? This will reduce the student's paid fees.")
            .setView(box)
            .setPositiveButton("Void", null)
            .setNegativeButton("Cancel", null)
            .create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val text = reason.text.toString().trim()
                if (text.isEmpty()) { reason.error = "Enter a reason"; return@setOnClickListener }
                viewModel.deleteFeeRecord(feeItem.feeRecord.id, text)
                ToastHelper.success(this, "Transaction voided")
                com.p4mindset.tutorials.sync.AutoSyncManager.triggerSyncInBackground(this)
                dialog.dismiss()
            }
        }
        dialog.show()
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
            when (feeItem.feeRecord.paymentMethod.uppercase()) {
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
