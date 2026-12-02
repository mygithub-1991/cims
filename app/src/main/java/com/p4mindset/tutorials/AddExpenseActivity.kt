package com.p4mindset.tutorials

import android.app.DatePickerDialog
import android.os.Bundle
import android.view.View
import android.widget.*
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import com.p4mindset.tutorials.presentation.expense.AddExpenseUiState
import com.p4mindset.tutorials.presentation.expense.AddExpenseViewModel
import com.p4mindset.tutorials.sync.AutoSyncManager
import dagger.hilt.android.AndroidEntryPoint
import java.text.SimpleDateFormat
import java.util.*

/**
 * Activity for adding or editing an expense - MVVM Pattern
 *
 * Now uses ViewModel for:
 * - Form validation
 * - Expense save/update logic
 * - Loading state management
 * - Survives configuration changes
 */
@AndroidEntryPoint
class AddExpenseActivity : AppCompatActivity() {

    // ViewModel injected by Hilt
    private val viewModel: AddExpenseViewModel by viewModels()

    private var selectedDate: Long = System.currentTimeMillis()
    private var editMode = false
    private var expenseId: Int = 0
    private var existingExpense: Expense? = null
    private var isProcessing = false
    private lateinit var spinnerCategory: Spinner
    private lateinit var spinnerPaymentMethod: Spinner
    private lateinit var etDescription: EditText
    private lateinit var etAmount: EditText
    private lateinit var etVendorName: EditText
    private lateinit var etReceiptNumber: EditText
    private lateinit var etNotes: EditText
    private lateinit var btnExpenseDate: Button
    private lateinit var btnSave: Button
    private lateinit var progressBar: ProgressBar

    private val categories = listOf(
        "Rent", "Utilities", "Salary", "Stationery",
        "Marketing", "Maintenance", "Internet/Phone",
        "Transportation", "Equipment", "Others"
    )
    private val paymentMethods = listOf("Cash", "UPI", "Card", "Bank Transfer", "Cheque")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_add_expense)

        // Setup toolbar
        val toolbar = findViewById<androidx.appcompat.widget.Toolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        toolbar.setNavigationOnClickListener { finish() }

        // Check if in edit mode
        editMode = intent.getBooleanExtra("EDIT_MODE", false)
        expenseId = intent.getIntExtra("EXPENSE_ID", 0)

        // Initialize views
        spinnerCategory = findViewById(R.id.spinnerCategory)
        spinnerPaymentMethod = findViewById(R.id.spinnerPaymentMethod)
        etDescription = findViewById(R.id.etDescription)
        etAmount = findViewById(R.id.etAmount)
        etVendorName = findViewById(R.id.etVendorName)
        etReceiptNumber = findViewById(R.id.etReceiptNumber)
        etNotes = findViewById(R.id.etNotes)
        btnExpenseDate = findViewById(R.id.btnExpenseDate)
        btnSave = findViewById(R.id.btnSaveExpense)
        progressBar = findViewById(R.id.progressBar)

        // Update button text and toolbar title based on mode
        btnSave.text = if (editMode) "Update Expense" else "Save Expense"
        supportActionBar?.title = if (editMode) "Edit Expense" else "Add Expense"

        // Setup observers BEFORE loading data
        setupObservers()

        // Setup category spinner
        val categoryAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, categories)
        categoryAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinnerCategory.adapter = categoryAdapter

        // Setup payment method spinner
        val paymentAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, paymentMethods)
        paymentAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinnerPaymentMethod.adapter = paymentAdapter

        // Set default date
        btnExpenseDate.text = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(selectedDate)

        // Load expense data via ViewModel if editing
        if (editMode && expenseId > 0) {
            viewModel.loadExpense(expenseId)
        }

        // Date picker
        btnExpenseDate.setOnClickListener {
            val calendar = Calendar.getInstance()
            calendar.timeInMillis = selectedDate
            DatePickerDialog(this, { _, year, month, dayOfMonth ->
                calendar.set(year, month, dayOfMonth)
                selectedDate = calendar.timeInMillis
                btnExpenseDate.text = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(selectedDate)
            }, calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH), calendar.get(Calendar.DAY_OF_MONTH)).show()
        }

        // Save button
        btnSave.setOnClickListener {
            saveExpense()
        }
    }

    /**
     * Setup LiveData observers for ViewModel state
     */
    private fun setupObservers() {
        // Observe UI state
        viewModel.uiState.observe(this) { state ->
            when (state) {
                is AddExpenseUiState.Loading -> {
                    isProcessing = true
                    btnSave.isEnabled = false
                    progressBar.visibility = View.VISIBLE
                }
                is AddExpenseUiState.Loaded -> {
                    isProcessing = false
                    btnSave.isEnabled = true
                    progressBar.visibility = View.GONE
                }
                is AddExpenseUiState.Saving -> {
                    isProcessing = true
                    btnSave.isEnabled = false
                    progressBar.visibility = View.VISIBLE
                }
                is AddExpenseUiState.Saved -> {
                    isProcessing = false
                    ToastHelper.success(this, state.message)

                    // Trigger background sync
                    AutoSyncManager.triggerSyncInBackground(this)
                    finish()
                }
                is AddExpenseUiState.ValidationError -> {
                    isProcessing = false
                    btnSave.isEnabled = true
                    progressBar.visibility = View.GONE
                    ToastHelper.error(this, state.message)
                }
                is AddExpenseUiState.Error -> {
                    isProcessing = false
                    btnSave.isEnabled = true
                    progressBar.visibility = View.GONE
                    ToastHelper.error(this, state.message)
                }
            }
        }

        // Observe expense data (for edit mode)
        viewModel.expenseData.observe(this) { expense ->
            expense?.let {
                existingExpense = it
                selectedDate = it.expenseDate

                etDescription.setText(it.description)
                etAmount.setText(it.amount.toString())
                etVendorName.setText(it.vendorName ?: "")
                etReceiptNumber.setText(it.receiptNumber ?: "")
                etNotes.setText(it.notes ?: "")
                btnExpenseDate.text = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(selectedDate)

                // Set category
                val categoryIndex = categories.indexOf(it.category)
                if (categoryIndex >= 0) {
                    spinnerCategory.setSelection(categoryIndex)
                }

                // Set payment method
                val paymentIndex = paymentMethods.indexOf(it.paymentMethod)
                if (paymentIndex >= 0) {
                    spinnerPaymentMethod.setSelection(paymentIndex)
                }
            }
        }
    }

    private fun saveExpense() {
        if (isProcessing) return

        // Collect form data
        val category = spinnerCategory.selectedItem.toString()
        val description = com.p4mindset.tutorials.utils.ValidationUtils.sanitizeInput(etDescription.text.toString())
        val amountStr = etAmount.text.toString().trim()
        val paymentMethod = spinnerPaymentMethod.selectedItem.toString()
        val vendorName = com.p4mindset.tutorials.utils.ValidationUtils.sanitizeInput(etVendorName.text.toString())
        val receiptNumber = com.p4mindset.tutorials.utils.ValidationUtils.sanitizeInput(etReceiptNumber.text.toString())
        val notes = com.p4mindset.tutorials.utils.ValidationUtils.sanitizeInput(etNotes.text.toString())

        // Delegate to ViewModel - validation and save logic now in ViewModel!
        viewModel.saveExpense(
            category = category,
            description = description,
            amount = amountStr,
            expenseDate = selectedDate,
            paymentMethod = paymentMethod,
            vendorName = vendorName,
            receiptNumber = receiptNumber,
            notes = notes,
            existingExpense = existingExpense
        )
    }
}
