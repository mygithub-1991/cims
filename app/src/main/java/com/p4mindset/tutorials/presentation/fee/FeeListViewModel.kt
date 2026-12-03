package com.p4mindset.tutorials.presentation.fee

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.p4mindset.tutorials.AppDao
import com.p4mindset.tutorials.FeeRecord
import com.p4mindset.tutorials.Student
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.*
import javax.inject.Inject

/**
 * Data class combining FeeRecord with Student details for display
 */
data class FeeListItem(
    val feeRecord: FeeRecord,
    val studentName: String,
    val studentRollNumber: String,
    val formattedDate: String,
    val formattedAmount: String
)

/**
 * UI States for Fee List
 */
sealed class FeeListUiState {
    object Loading : FeeListUiState()
    object Success : FeeListUiState()
    object Empty : FeeListUiState()
    data class Error(val message: String) : FeeListUiState()
}

/**
 * ViewModel for Fee List screen
 *
 * Shows all fee collection records with student details
 */
@HiltViewModel
class FeeListViewModel @Inject constructor(
    private val dao: AppDao,
    @dagger.hilt.android.qualifiers.ApplicationContext private val context: android.content.Context
) : ViewModel() {

    /** Build the PDF receipt of any fee record (also refunds) so it can be shared again. */
    fun buildReceipt(item: FeeListItem, onResult: (java.io.File?) -> Unit) {
        viewModelScope.launch {
            val file = withContext(Dispatchers.IO) {
                val fee = item.feeRecord
                val student = dao.getStudentById(fee.studentId) ?: return@withContext null
                val paid = dao.getStudentPaidFees(student.id)
                com.p4mindset.tutorials.PdfReceiptGenerator.generateReceipt(context, com.p4mindset.tutorials.PdfReceiptGenerator.ReceiptData(
                    receiptId = fee.receiptId, studentName = student.name, rollNumber = student.rollNumber,
                    batchName = dao.getBatchById(student.batchId)?.name ?: "-", amountPaid = fee.amountPaid,
                    paymentMethod = fee.paymentMethod, date = fee.date, totalFees = student.totalFees,
                    paidFees = paid, remainingBalance = student.totalFees - paid
                ))
            }
            onResult(file)
        }
    }

    private val _uiState = MutableLiveData<FeeListUiState>()
    val uiState: LiveData<FeeListUiState> = _uiState

    private val _feeList = MutableLiveData<List<FeeListItem>>()
    val feeList: LiveData<List<FeeListItem>> = _feeList

    private val _totalCollected = MutableLiveData<Double>()
    val totalCollected: LiveData<Double> = _totalCollected

    private var allFeeItems: List<FeeListItem> = emptyList()
    private var isInitialLoadDone = false

    /**
     * Load all fee records with student details
     */
    fun loadFeeRecords() {
        viewModelScope.launch {
            try {
                _uiState.value = FeeListUiState.Loading

                val feeItems = withContext(Dispatchers.IO) {
                    val feeRecords = dao.getAllFeeRecords()
                    val dateFormat = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())

                    feeRecords.map { feeRecord ->
                        val student = dao.getStudentById(feeRecord.studentId)

                        FeeListItem(
                            feeRecord = feeRecord,
                            studentName = student?.name ?: "Unknown Student",
                            studentRollNumber = student?.rollNumber ?: "N/A",
                            formattedDate = dateFormat.format(Date(feeRecord.date)),
                            formattedAmount = "₹${String.format(Locale.US, "%.2f", feeRecord.amountPaid)}"
                        )
                    }.sortedByDescending { it.feeRecord.date } // Most recent first
                }

                allFeeItems = feeItems
                _feeList.value = feeItems

                // Calculate total collected
                val total = feeItems.sumOf { it.feeRecord.amountPaid }
                _totalCollected.value = total

                _uiState.value = if (feeItems.isEmpty()) {
                    FeeListUiState.Empty
                } else {
                    FeeListUiState.Success
                }

                isInitialLoadDone = true

            } catch (e: Exception) {
                _uiState.value = FeeListUiState.Error("Failed to load fee records: ${e.message}")
            }
        }
    }

    /**
     * Ensure data is loaded (call from Activity)
     */
    fun ensureDataLoaded() {
        if (!isInitialLoadDone) {
            loadFeeRecords()
        }
    }

    /**
     * Search fee records by student name or roll number
     */
    fun searchFeeRecords(query: String) {
        if (query.isEmpty()) {
            _feeList.value = allFeeItems
            _uiState.value = if (allFeeItems.isEmpty()) FeeListUiState.Empty else FeeListUiState.Success
            return
        }

        val filtered = allFeeItems.filter {
            it.studentName.contains(query, ignoreCase = true) ||
            it.studentRollNumber.contains(query, ignoreCase = true) ||
            it.feeRecord.receiptId.contains(query, ignoreCase = true)
        }

        _feeList.value = filtered
        _uiState.value = if (filtered.isEmpty()) FeeListUiState.Empty else FeeListUiState.Success
    }

    /**
     * Filter by payment method
     */
    fun filterByPaymentMethod(method: String) {
        if (method == "ALL") {
            _feeList.value = allFeeItems
        } else {
            val filtered = allFeeItems.filter { it.feeRecord.paymentMethod == method }
            _feeList.value = filtered
        }
        _uiState.value = if (_feeList.value.isNullOrEmpty()) FeeListUiState.Empty else FeeListUiState.Success
    }

    /**
     * Filter by date range
     */
    fun filterByDateRange(startDate: Long, endDate: Long) {
        val filtered = allFeeItems.filter {
            it.feeRecord.date >= startDate && it.feeRecord.date <= endDate
        }
        _feeList.value = filtered
        _uiState.value = if (filtered.isEmpty()) FeeListUiState.Empty else FeeListUiState.Success
    }

    /**
     * Filter by specific student
     */
    fun filterByStudent(studentId: Int) {
        val filtered = allFeeItems.filter { it.feeRecord.studentId == studentId }
        _feeList.value = filtered
        _uiState.value = if (filtered.isEmpty()) FeeListUiState.Empty else FeeListUiState.Success
    }

    /**
     * Refresh data
     */
    fun refresh() {
        loadFeeRecords()
    }

    /**
     * Delete (void) a fee record
     */
    fun deleteFeeRecord(feeRecordId: Int, reason: String) {
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    val feeRecord = dao.getAllFeeRecords().find { it.id == feeRecordId }
                    if (feeRecord != null) {
                        // Mark as deleted (voided transaction)
                        dao.updateFeeRecord(feeRecord.copy(
                            isDeleted = true,
                            deletedAt = System.currentTimeMillis(),
                            voidReason = reason,
                            syncPending = true
                        ))

                        // Recalculate and update cached paidFees
                        val student = dao.getStudentById(feeRecord.studentId)
                        if (student != null) {
                            val updatedPaidFees = dao.getStudentPaidFees(student.id)
                            dao.updateStudent(student.copy(
                                paidFees = updatedPaidFees,
                                updatedAt = System.currentTimeMillis(),
                                syncPending = true
                            ))
                        }
                    }
                }
                loadFeeRecords() // Refresh list
            } catch (e: Exception) {
                _uiState.value = FeeListUiState.Error("Failed to delete record: ${e.message}")
            }
        }
    }
}
