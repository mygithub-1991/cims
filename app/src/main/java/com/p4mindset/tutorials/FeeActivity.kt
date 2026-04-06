package com.p4mindset.tutorials

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.Spinner
import android.widget.TextView
import androidx.core.content.FileProvider
import androidx.lifecycle.lifecycleScope
import com.google.android.material.card.MaterialCardView
import com.p4mindset.tutorials.sync.AutoSyncManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Date

class FeeActivity : BaseNavigationActivity() {

    private lateinit var spinnerStudent: Spinner
    private lateinit var spinnerPaymentMethod: Spinner
    private lateinit var tvTotal: TextView
    private lateinit var tvPaid: TextView
    private lateinit var tvPending: TextView
    private lateinit var cardInfo: MaterialCardView
    private lateinit var etAmount: EditText
    private lateinit var cardReceipt: MaterialCardView
    private lateinit var tvReceiptId: TextView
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
        tvTotal = findViewById(R.id.tvTotalFees)
        tvPaid = findViewById(R.id.tvPaidFees)
        tvPending = findViewById(R.id.tvPendingFees)
        cardInfo = findViewById(R.id.cardFeeInfo)
        etAmount = findViewById(R.id.etPayAmount)
        cardReceipt = findViewById(R.id.cardReceiptSuccess)
        tvReceiptId = findViewById(R.id.tvReceiptId)
        val btnPay = findViewById<Button>(R.id.btnPayFee)
        val btnShare = findViewById<Button>(R.id.btnShareReceipt)

        // 1. Setup Payment Methods
        val methods = listOf("Cash", "Cheque", "UPI")
        val methodAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, methods)
        methodAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinnerPaymentMethod.adapter = methodAdapter

        // 2. Load students
        loadStudents()

        spinnerStudent.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                selectedStudent = studentsList[position]
                updateFeeDisplay()
                cardReceipt.visibility = View.GONE
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {
                selectedStudent = null
                cardInfo.visibility = View.GONE
            }
        }

        btnPay.setOnClickListener {
            processPayment()
        }

        btnShare.setOnClickListener {
            shareReceipt()
        }
    }

    private fun loadStudents() {
        lifecycleScope.launch {
            studentsList = AppDatabase.getDatabase(this@FeeActivity).appDao().getAllStudents()
            val studentNames = studentsList.map { "${it.name} (${it.rollNumber})" }
            val adapter = ArrayAdapter(this@FeeActivity, android.R.layout.simple_spinner_item, studentNames)
            adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
            spinnerStudent.adapter = adapter
        }
    }

    private fun updateFeeDisplay() {
        selectedStudent?.let {
            tvTotal.text = "Total Fees: ₹${it.totalFees}"
            tvPaid.text = "Paid Fees: ₹${it.paidFees}"
            tvPending.text = "Pending Fees: ₹${it.totalFees - it.paidFees}"
            cardInfo.visibility = View.VISIBLE
        }
    }

    private fun processPayment() {
        val amountStr = etAmount.text.toString()
        val student = selectedStudent
        val method = spinnerPaymentMethod.selectedItem.toString()

        if (amountStr.isNotEmpty() && student != null) {
            val payAmount = amountStr.toDouble()
            val remaining = student.totalFees - student.paidFees

            if (payAmount <= 0) {
                ToastHelper.error(this, "Enter a valid amount")
                return
            }

            if (payAmount > remaining) {
                ToastHelper.error(this, "Amount exceeds pending balance (₹$remaining)")
                return
            }

            lifecycleScope.launch {
                val db = AppDatabase.getDatabase(this@FeeActivity)
                val dao = db.appDao()

                // Generate Receipt ID: RCP + Count
                val receiptCount = dao.getFeeRecordCount() + 1
                val receiptId = "RCP-${1000 + receiptCount}"

                val feeRecord = FeeRecord(
                    studentId = student.id,
                    amountPaid = payAmount,
                    paymentMethod = method,
                    date = System.currentTimeMillis(),
                    receiptId = receiptId,
                    remarks = "Fee Payment via $method"
                )
                dao.insertFeeRecord(feeRecord)

                // Update student paid fees
                val updatedStudent = student.copy(paidFees = student.paidFees + payAmount)
                dao.updateStudent(updatedStudent)

                // Trigger automatic sync
                AutoSyncManager.triggerSyncInBackground(this@FeeActivity)

                // Get batch name
                val batch = dao.getBatchById(student.batchId)
                val batchName = batch?.name ?: "Unknown Batch"

                // Update local UI
                selectedStudent = updatedStudent
                updateFeeDisplay()
                etAmount.text.clear()

                // Generate PDF Receipt
                val receiptData = PdfReceiptGenerator.ReceiptData(
                    receiptId = receiptId,
                    studentName = student.name,
                    rollNumber = student.rollNumber,
                    batchName = batchName,
                    amountPaid = payAmount,
                    paymentMethod = method,
                    date = System.currentTimeMillis(),
                    totalFees = updatedStudent.totalFees,
                    paidFees = updatedStudent.paidFees,
                    remainingBalance = updatedStudent.totalFees - updatedStudent.paidFees
                )

                lastReceiptData = receiptData

                // Generate PDF in background thread
                withContext(Dispatchers.IO) {
                    lastReceiptPdf = PdfReceiptGenerator.generateReceipt(this@FeeActivity, receiptData)
                }

                // Show Receipt Confirmation
                tvReceiptId.text = "Receipt ID: $receiptId"
                cardReceipt.visibility = View.VISIBLE

                lastReceiptText = """
                    --- P4 Mindset Tutorials ---
                    FEE RECEIPT
                    ---------------------------
                    Receipt ID: $receiptId
                    Student: ${student.name}
                    Roll No: ${student.rollNumber}
                    Batch: $batchName
                    Amount Paid: ₹$payAmount
                    Method: $method
                    Date: ${java.text.DateFormat.getDateTimeInstance().format(Date())}
                    Total Paid: ₹${updatedStudent.paidFees}
                    Remaining Balance: ₹${updatedStudent.totalFees - updatedStudent.paidFees}
                    ---------------------------
                    Thank you!
                """.trimIndent()

                if (lastReceiptPdf != null) {
                    ToastHelper.success(this@FeeActivity, "Payment Recorded & Receipt Generated")
                } else {
                    ToastHelper.warning(this@FeeActivity, "Payment Recorded but PDF generation failed")
                }
            }
        } else {
            ToastHelper.error(this, "Please select student and enter amount")
        }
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
