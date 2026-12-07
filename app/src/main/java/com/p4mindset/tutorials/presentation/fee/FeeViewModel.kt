package com.p4mindset.tutorials.presentation.fee

import android.content.Context
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.p4mindset.tutorials.AppDao
import com.p4mindset.tutorials.FeeRecord
import com.p4mindset.tutorials.PdfReceiptGenerator
import com.p4mindset.tutorials.Student
import com.p4mindset.tutorials.data.ResultWrapper
import com.p4mindset.tutorials.data.repository.StudentRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject

/**
 * UI States for Fee Collection
 */
sealed class FeeUiState {
    object Loading : FeeUiState()
    object Ready : FeeUiState()
    object Processing : FeeUiState()
    data class PaymentSuccess(
        val receiptId: String,
        val receiptText: String,
        val receiptPdf: File?,
        val receiptData: PdfReceiptGenerator.ReceiptData
    ) : FeeUiState()
    data class ValidationError(val message: String) : FeeUiState()
    data class Error(val message: String) : FeeUiState()
}

/**
 * ViewModel for FeeActivity
 *
 * Manages:
 * - Student list loading
 * - Fee payment processing
 * - Receipt generation (PDF + text)
 * - Fee display updates
 */
@HiltViewModel
class FeeViewModel @Inject constructor(
    private val studentRepository: StudentRepository,
    private val dao: AppDao,
    @ApplicationContext private val context: Context
) : ViewModel() {

    private val _uiState = MutableLiveData<FeeUiState>(FeeUiState.Ready)
    val uiState: LiveData<FeeUiState> = _uiState

    private val _students = MutableLiveData<List<Student>>()
    val students: LiveData<List<Student>> = _students

    private val _selectedStudent = MutableLiveData<Student?>()
    val selectedStudent: LiveData<Student?> = _selectedStudent

    private val _selectedStudentPaidFees = MutableLiveData<Double>(0.0)
    val selectedStudentPaidFees: LiveData<Double> = _selectedStudentPaidFees

    init {
        loadStudents()
    }

    /**
     * Load all students
     */
    fun loadStudents() {
        viewModelScope.launch {
            _uiState.value = FeeUiState.Loading

            when (val result = studentRepository.getAllStudents()) {
                is ResultWrapper.Success -> {
                    _students.value = result.data
                    _uiState.value = FeeUiState.Ready
                }
                is ResultWrapper.Failure -> {
                    _uiState.value = FeeUiState.Error(
                        result.exception.message ?: "Failed to load students"
                    )
                }
            }
        }
    }

    /**
     * Select a student to view fees
     */
    fun selectStudent(student: Student) {
        _selectedStudent.value = student
        // Calculate paid fees for selected student
        viewModelScope.launch {
            val paidFees = withContext(Dispatchers.IO) {
                dao.getStudentPaidFees(student.id)
            }
            _selectedStudentPaidFees.value = paidFees
        }
    }

    /**
     * Process fee payment
     */
    fun processPayment(
        amountStr: String,
        paymentMethod: String
    ) {
        val student = _selectedStudent.value

        if (student == null) {
            _uiState.value = FeeUiState.ValidationError("Please select a student")
            return
        }

        if (amountStr.isEmpty()) {
            _uiState.value = FeeUiState.ValidationError("Please enter amount")
            return
        }

        val payAmount = amountStr.toDoubleOrNull()
        if (payAmount == null || payAmount <= 0) {
            _uiState.value = FeeUiState.ValidationError("Enter a valid amount")
            return
        }

        viewModelScope.launch {
            _uiState.value = FeeUiState.Processing

            try {
                // Calculate current paid fees
                val currentPaidFees = withContext(Dispatchers.IO) {
                    dao.getStudentPaidFees(student.id)
                }

                val remaining = student.totalFees - currentPaidFees
                if (payAmount > remaining) {
                    _uiState.value = FeeUiState.ValidationError("Amount exceeds pending balance (₹$remaining)")
                    return@launch
                }
                // Generate Receipt ID
                // Time-based + random suffix: unique across devices and after deletions
                // (the old "count + 1" scheme produced duplicate receipt numbers).
                var receiptId: String
                do {
                    receiptId = "RCP-" + java.text.SimpleDateFormat("yyMMdd-HHmmss", java.util.Locale.US)
                        .format(java.util.Date()) + "-" + (100..999).random()
                } while (dao.getFeeRecordByReceiptId(receiptId) != null)

                // Create fee record
                val feeRecord = FeeRecord(
                    studentId = student.id,
                    amountPaid = payAmount,
                    paymentMethod = paymentMethod,
                    date = System.currentTimeMillis(),
                    receiptId = receiptId,
                    remarks = "Fee Payment via $paymentMethod"
                )
                dao.insertFeeRecord(feeRecord)

                // Recalculate paid fees after insertion (for immediate display)
                val updatedPaidFees = dao.getStudentPaidFees(student.id)

                // Update student with new cached paidFees value
                val updatedStudent = student.copy(
                    paidFees = updatedPaidFees,
                    updatedAt = System.currentTimeMillis(),
                    syncPending = true
                )
                dao.updateStudent(updatedStudent)

                // Update local state
                _selectedStudent.value = updatedStudent
                _selectedStudentPaidFees.value = updatedPaidFees

                // Get batch name
                val batch = dao.getBatchById(student.batchId)
                val batchName = batch?.name ?: "Unknown Batch"

                // Prepare receipt data
                val receiptData = PdfReceiptGenerator.ReceiptData(
                    receiptId = receiptId,
                    studentName = student.name,
                    rollNumber = student.rollNumber,
                    batchName = batchName,
                    amountPaid = payAmount,
                    paymentMethod = paymentMethod,
                    date = System.currentTimeMillis(),
                    totalFees = updatedStudent.totalFees,
                    paidFees = updatedPaidFees,
                    remainingBalance = updatedStudent.totalFees - updatedPaidFees,
                    academicYear = student.academicYear
                )

                // Generate PDF in background
                val receiptPdf = withContext(Dispatchers.IO) {
                    PdfReceiptGenerator.generateReceipt(context, receiptData)
                }

                // Generate text receipt
                val receiptText = """
                    --- P4 Mindset Tutorials ---
                    FEE RECEIPT
                    ---------------------------
                    Receipt ID: $receiptId
                    Student: ${student.name}
                    Roll No: ${student.rollNumber}
                    Batch: $batchName
                    Academic Year: ${student.academicYear}
                    Amount Paid: ₹$payAmount
                    Method: $paymentMethod
                    Date: ${java.text.DateFormat.getDateTimeInstance().format(java.util.Date())}
                    Total Paid: ₹${updatedPaidFees}
                    Remaining Balance: ₹${updatedStudent.totalFees - updatedPaidFees}
                    ---------------------------
                    Thank you!
                """.trimIndent()

                _uiState.value = FeeUiState.PaymentSuccess(
                    receiptId = receiptId,
                    receiptText = receiptText,
                    receiptPdf = receiptPdf,
                    receiptData = receiptData
                )

            } catch (e: Exception) {
                _uiState.value = FeeUiState.Error(
                    e.message ?: "Failed to process payment"
                )
            }
        }
    }

    /**
     * Refresh data (for pull-to-refresh)
     */
    fun refresh() {
        loadStudents()
    }
}
