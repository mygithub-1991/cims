package com.p4mindset.tutorials

import android.app.DatePickerDialog
import android.os.Bundle
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.p4mindset.tutorials.sync.AutoSyncManager
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

class AddExpenseActivity : AppCompatActivity() {

    private var selectedDate: Long = System.currentTimeMillis()
    private var editMode = false
    private var expenseId: Int = 0
    private var existingExpense: Expense? = null
    private lateinit var spinnerCategory: Spinner
    private lateinit var spinnerPaymentMethod: Spinner
    private lateinit var etDescription: EditText
    private lateinit var etAmount: EditText
    private lateinit var etVendorName: EditText
    private lateinit var etReceiptNumber: EditText
    private lateinit var etNotes: EditText
    private lateinit var btnExpenseDate: Button
    private lateinit var btnSave: Button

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

        // Update button text and toolbar title based on mode
        btnSave.text = if (editMode) "Update Expense" else "Save Expense"
        supportActionBar?.title = if (editMode) "Edit Expense" else "Add Expense"

        // Setup category spinner
        val categories = listOf(
            "Rent", "Utilities", "Salary", "Stationery",
            "Marketing", "Maintenance", "Internet/Phone",
            "Transportation", "Equipment", "Others"
        )
        val categoryAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, categories)
        categoryAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinnerCategory.adapter = categoryAdapter

        // Setup payment method spinner
        val paymentMethods = listOf("Cash", "UPI", "Card", "Bank Transfer", "Cheque")
        val paymentAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, paymentMethods)
        paymentAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinnerPaymentMethod.adapter = paymentAdapter

        // Set default date
        btnExpenseDate.text = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(selectedDate)

        // Load existing expense data if in edit mode
        if (editMode && expenseId > 0) {
            lifecycleScope.launch {
                existingExpense = AppDatabase.getDatabase(this@AddExpenseActivity).appDao().getExpenseById(expenseId)
                existingExpense?.let { expense ->
                    etDescription.setText(expense.description)
                    etAmount.setText(expense.amount.toString())
                    etVendorName.setText(expense.vendorName ?: "")
                    etReceiptNumber.setText(expense.receiptNumber ?: "")
                    etNotes.setText(expense.notes ?: "")
                    selectedDate = expense.expenseDate
                    btnExpenseDate.text = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(selectedDate)

                    // Set category
                    val categoryIndex = categories.indexOf(expense.category)
                    if (categoryIndex >= 0) {
                        spinnerCategory.setSelection(categoryIndex)
                    }

                    // Set payment method
                    val paymentIndex = paymentMethods.indexOf(expense.paymentMethod)
                    if (paymentIndex >= 0) {
                        spinnerPaymentMethod.setSelection(paymentIndex)
                    }
                }
            }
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

    private fun saveExpense() {
        val category = spinnerCategory.selectedItem.toString()
        val description = etDescription.text.toString()
        val amountStr = etAmount.text.toString()
        val paymentMethod = spinnerPaymentMethod.selectedItem.toString()
        val vendorName = etVendorName.text.toString()
        val receiptNumber = etReceiptNumber.text.toString()
        val notes = etNotes.text.toString()

        if (description.isEmpty() || amountStr.isEmpty()) {
            ToastHelper.error(this, "Please fill all required fields")
            return
        }

        val amount = amountStr.toDoubleOrNull()
        if (amount == null || amount <= 0) {
            ToastHelper.error(this, "Please enter a valid amount")
            return
        }

        lifecycleScope.launch {
            if (editMode && existingExpense != null) {
                // Update existing expense (updates still go to local DB first)
                val db = AppDatabase.getDatabase(this@AddExpenseActivity)
                val updatedExpense = existingExpense!!.copy(
                    category = category,
                    description = description,
                    amount = amount,
                    expenseDate = selectedDate,
                    paymentMethod = paymentMethod,
                    vendorName = vendorName.ifEmpty { null },
                    receiptNumber = receiptNumber.ifEmpty { null },
                    notes = notes.ifEmpty { null },
                    updatedAt = System.currentTimeMillis(),
                    syncPending = true // Mark for sync
                )
                db.appDao().updateExpense(updatedExpense)
                ToastHelper.success(this@AddExpenseActivity, "Expense updated successfully")

                // Trigger sync for updates
                AutoSyncManager.triggerSyncInBackground(this@AddExpenseActivity)
            } else {
                // Add new expense - Use API-first strategy
                val expense = Expense(
                    category = category,
                    description = description,
                    amount = amount,
                    expenseDate = selectedDate,
                    paymentMethod = paymentMethod,
                    vendorName = vendorName.ifEmpty { null },
                    receiptNumber = receiptNumber.ifEmpty { null },
                    notes = notes.ifEmpty { null }
                )

                val result = com.p4mindset.tutorials.sync.ApiFirstSaveStrategy.saveExpense(
                    this@AddExpenseActivity,
                    expense
                )

                when (result) {
                    is com.p4mindset.tutorials.sync.ApiFirstSaveStrategy.SaveResult.SavedAndSynced -> {
                        ToastHelper.success(this@AddExpenseActivity, "Expense saved to server")
                    }
                    is com.p4mindset.tutorials.sync.ApiFirstSaveStrategy.SaveResult.SavedLocally -> {
                        ToastHelper.success(this@AddExpenseActivity, "Expense saved locally. Will sync when online.")
                    }
                }
            }

            finish()
        }
    }
}
