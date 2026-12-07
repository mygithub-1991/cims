package com.p4mindset.tutorials

import com.p4mindset.tutorials.utils.toRupees
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.ProgressBar
import android.widget.Spinner
import android.widget.TextView
import androidx.activity.viewModels
import androidx.core.content.FileProvider
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import com.google.android.material.card.MaterialCardView
import com.p4mindset.tutorials.presentation.fee.FeeUiState
import com.p4mindset.tutorials.presentation.fee.FeeViewModel
import com.p4mindset.tutorials.sync.AutoSyncManager
import com.p4mindset.tutorials.utils.NetworkStatusBanner
import com.p4mindset.tutorials.utils.NetworkStatusHelper
import dagger.hilt.android.AndroidEntryPoint
import java.io.File

/**
 * FeeActivity - MVVM Pattern
 *
 * Now uses ViewModel for:
 * - Payment processing logic
 * - Receipt generation
 * - State management
 * - Testable business logic
 */
@AndroidEntryPoint
class FeeActivity : BaseNavigationActivity() {
    override val favoriteKey: String? = "fees"

    // ViewModel injected by Hilt
    private val viewModel: FeeViewModel by viewModels()

    private lateinit var spinnerStudent: android.widget.AutoCompleteTextView
    private lateinit var spinnerPaymentMethod: Spinner
    private lateinit var swipeRefreshLayout: SwipeRefreshLayout
    private lateinit var networkStatusBanner: NetworkStatusBanner
    private lateinit var networkStatusHelper: NetworkStatusHelper
    private lateinit var tvTotal: TextView
    private lateinit var tvPaid: TextView
    private lateinit var tvPending: TextView
    private lateinit var cardInfo: MaterialCardView
    private lateinit var etAmount: EditText
    private lateinit var cardReceipt: MaterialCardView
    private lateinit var tvReceiptId: TextView
    private lateinit var btnPay: Button
    private lateinit var progressBar: ProgressBar
    private var selectedStudent: Student? = null
    private lateinit var studentsList: List<Student>
    private var lastReceiptText: String = ""
    private var lastReceiptPdf: File? = null
    private var lastReceiptData: PdfReceiptGenerator.ReceiptData? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_fee_with_drawer)

        // Setup navigation drawer with page title
        setupNavigationDrawer(R.id.toolbar, "Fee Collection")

        spinnerStudent = findViewById(R.id.spinnerFeeStudents)
        spinnerPaymentMethod = findViewById(R.id.spinnerPaymentMethod)
        swipeRefreshLayout = findViewById(R.id.swipeRefreshLayout)
        networkStatusBanner = findViewById(R.id.networkStatusBanner)
        networkStatusHelper = NetworkStatusHelper(this, networkStatusBanner)
        tvTotal = findViewById(R.id.tvTotalFees)
        tvPaid = findViewById(R.id.tvPaidFees)
        tvPending = findViewById(R.id.tvPendingFees)
        cardInfo = findViewById(R.id.cardFeeInfo)
        etAmount = findViewById(R.id.etPayAmount)
        cardReceipt = findViewById(R.id.cardReceiptSuccess)
        tvReceiptId = findViewById(R.id.tvReceiptId)
        btnPay = findViewById(R.id.btnPayFee)
        progressBar = findViewById<ProgressBar>(R.id.progressBar) ?: ProgressBar(this)
        val btnShare = findViewById<Button>(R.id.btnShareReceipt)

        setupPullToRefresh()
        setupObservers()

        // Setup Payment Methods
        val methods = listOf("Cash", "Cheque", "UPI")
        val methodAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, methods)
        methodAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinnerPaymentMethod.adapter = methodAdapter

        // type any part of name / roll / phone, pick from the filtered list
        spinnerStudent.threshold = 1
        spinnerStudent.setOnItemClickListener { parent, _, position, _ ->
            val s = parent.getItemAtPosition(position) as Student
            selectedStudent = s
            viewModel.selectStudent(s)
            cardReceipt.visibility = View.GONE
            (getSystemService(INPUT_METHOD_SERVICE) as android.view.inputmethod.InputMethodManager).hideSoftInputFromWindow(spinnerStudent.windowToken, 0)
        }
        spinnerStudent.addTextChangedListener(object : android.text.TextWatcher {
            override fun afterTextChanged(e: android.text.Editable?) {
                // editing the text after a pick means the pick no longer applies
                if (selectedStudent != null && e.toString() != studentLabel(selectedStudent!!)) {
                    selectedStudent = null
                    cardInfo.visibility = View.GONE
                }
            }
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
        })
        spinnerStudent.setOnClickListener { spinnerStudent.showDropDown() }
        spinnerStudent.setOnFocusChangeListener { _, f -> if (f) spinnerStudent.showDropDown() }

        // history of this student's payments (all payments when no student is chosen)
        findViewById<Button>(R.id.btnFeeHistory).setOnClickListener {
            startActivity(Intent(this, FeeListActivity::class.java).apply {
                selectedStudent?.let { putExtra(FeeListActivity.EXTRA_SEARCH, it.rollNumber) }
            })
        }

        btnPay.setOnClickListener {
            processPayment()
        }

        btnShare.setOnClickListener {
            shareReceipt()
        }
    }

    /**
     * Setup LiveData observers - Heart of MVVM pattern
     */
    private fun setupObservers() {
        // Observe UI state
        viewModel.uiState.observe(this) { state ->
            when (state) {
                is FeeUiState.Loading -> {
                    progressBar.visibility = View.VISIBLE
                    btnPay.isEnabled = false
                }
                is FeeUiState.Ready -> {
                    progressBar.visibility = View.GONE
                    btnPay.isEnabled = true
                }
                is FeeUiState.Processing -> {
                    progressBar.visibility = View.VISIBLE
                    btnPay.isEnabled = false
                }
                is FeeUiState.PaymentSuccess -> {
                    progressBar.visibility = View.GONE
                    btnPay.isEnabled = true
                    handlePaymentSuccess(state)
                }
                is FeeUiState.ValidationError -> {
                    progressBar.visibility = View.GONE
                    btnPay.isEnabled = true
                    ToastHelper.error(this, state.message)
                }
                is FeeUiState.Error -> {
                    progressBar.visibility = View.GONE
                    btnPay.isEnabled = true
                    ToastHelper.error(this, state.message)
                }
            }
        }

        // Observe students list
        viewModel.students.observe(this) { students ->
            studentsList = students
            spinnerStudent.hint = "Type name or roll number  (${com.p4mindset.tutorials.utils.AcademicYear.short(com.p4mindset.tutorials.utils.AcademicYear.selected)})"
            spinnerStudent.setAdapter(object : ArrayAdapter<Student>(this, android.R.layout.simple_dropdown_item_1line, students.toMutableList()) {
                override fun getView(position: Int, convertView: View?, parent: android.view.ViewGroup): View =
                    (super.getView(position, convertView, parent) as TextView).also { it.text = studentLabel(getItem(position)!!) }

                override fun getFilter(): android.widget.Filter = object : android.widget.Filter() {
                    override fun performFiltering(c: CharSequence?): FilterResults {
                        val q = c.toString().trim().lowercase()
                        val hit = if (q.isEmpty()) students else students.filter {
                            it.name.lowercase().contains(q) || it.rollNumber.lowercase().contains(q) || it.contactNumber.contains(q)
                        }
                        return FilterResults().also { it.values = hit; it.count = hit.size }
                    }
                    @Suppress("UNCHECKED_CAST")
                    override fun publishResults(c: CharSequence?, r: FilterResults) {
                        clear(); addAll(r.values as List<Student>); notifyDataSetChanged()
                    }
                    override fun convertResultToString(v: Any?): CharSequence = studentLabel(v as Student)
                }
            })
        }

        // Observe selected student fee display
        viewModel.selectedStudent.observe(this) { student ->
            student?.let {
                tvTotal.text = "Total Fees: ${it.totalFees.toRupees()}"
                cardInfo.visibility = View.VISIBLE
            }
        }

        // Observe paid fees separately (calculated from fee_records)
        viewModel.selectedStudentPaidFees.observe(this) { paidFees ->
            viewModel.selectedStudent.value?.let { student ->
                tvPaid.text = "Paid Fees: ${paidFees.toRupees()}"
                tvPending.text = "Pending Fees: ${(student.totalFees - paidFees).toRupees()}"
            }
        }
    }

    private fun handlePaymentSuccess(state: FeeUiState.PaymentSuccess) {
        lastReceiptText = state.receiptText
        lastReceiptPdf = state.receiptPdf
        lastReceiptData = state.receiptData

        etAmount.text.clear()
        tvReceiptId.text = "Receipt ID: ${state.receiptId}"
        cardReceipt.visibility = View.VISIBLE

        // Trigger background sync
        AutoSyncManager.triggerSyncInBackground(this)

        if (state.receiptPdf != null) {
            ToastHelper.success(this, "Payment Recorded & Receipt Generated")
        } else {
            ToastHelper.warning(this, "Payment Recorded but PDF generation failed")
        }
    }

    override fun onResume() {
        super.onResume()
        networkStatusHelper.startMonitoring()
    }

    override fun onPause() {
        super.onPause()
        networkStatusHelper.stopMonitoring()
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

    private fun studentLabel(s: Student) = "${s.name} (${s.rollNumber})"

    private fun processPayment() {
        val amountStr = etAmount.text.toString()
        val method = spinnerPaymentMethod.selectedItem.toString()

        // Delegate to ViewModel - validation and payment logic now in ViewModel!
        viewModel.processPayment(amountStr, method)
    }

    private fun shareReceipt() {
        if (lastReceiptPdf != null && lastReceiptPdf!!.exists()) {
            // Share PDF receipt
            try {
                val uri = FileProvider.getUriForFile(
                    this,
                    "${applicationContext.packageName}.provider",
                    lastReceiptPdf!!
                )

                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "application/pdf"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    putExtra(Intent.EXTRA_SUBJECT, "Fee Receipt - ${lastReceiptData?.receiptId}")
                    putExtra(Intent.EXTRA_TEXT, "Please find attached the fee receipt from P4 Mindset Tutorials.")
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                startActivity(Intent.createChooser(intent, "Share Receipt via"))
            } catch (e: Exception) {
                e.printStackTrace()
                ToastHelper.error(this, "Failed to share PDF receipt")
                // Fallback to text sharing
                shareTextReceipt()
            }
        } else if (lastReceiptText.isNotEmpty()) {
            // Fallback to text receipt if PDF not available
            shareTextReceipt()
        } else {
            ToastHelper.error(this, "No receipt available to share")
        }
    }

    private fun shareTextReceipt() {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Fee Receipt - P4 Mindset Tutorials")
            putExtra(Intent.EXTRA_TEXT, lastReceiptText)
        }
        startActivity(Intent.createChooser(intent, "Share Receipt via"))
    }
}
