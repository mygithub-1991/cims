package com.p4mindset.tutorials.presentation.reports

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.p4mindset.tutorials.AppDao
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

data class ReportData(
    val totalExpected: Double,
    val totalCollected: Double,
    val totalOutstanding: Double,
    val totalStudents: Int,
    val totalBatches: Int,
    val totalExpenses: Double,
    val netProfit: Double
)

sealed class ReportsUiState {
    object Loading : ReportsUiState()
    data class Success(val data: ReportData) : ReportsUiState()
    data class Error(val message: String) : ReportsUiState()
}

@HiltViewModel
class ReportsViewModel @Inject constructor(
    private val dao: AppDao
) : ViewModel() {

    private val _uiState = MutableLiveData<ReportsUiState>()
    val uiState: LiveData<ReportsUiState> = _uiState

    init {
        loadReportData()
    }

    fun loadReportData() {
        viewModelScope.launch {
            _uiState.value = ReportsUiState.Loading

            try {
                val data = withContext(Dispatchers.IO) {
                    val students = dao.getAllStudents()
                    val batches = dao.getAllBatches()

                    var totalExpected = 0.0
                    var livePaid = 0.0

                    students.forEach {
                        totalExpected += it.totalFees
                        livePaid += dao.getStudentPaidFees(it.id)
                    }
                    // Money received counts even if the student was deleted later (matches Fees screen + web)
                    val totalCollected = dao.getAllFeeRecords().sumOf { it.amountPaid }

                    val totalExpenses = dao.getTotalExpenses() ?: 0.0
                    ReportData(
                        totalExpected = totalExpected,
                        totalCollected = totalCollected,
                        totalOutstanding = totalExpected - livePaid,
                        totalStudents = students.size,
                        totalBatches = batches.size,
                        totalExpenses = totalExpenses,
                        netProfit = totalCollected - totalExpenses
                    )
                }

                _uiState.value = ReportsUiState.Success(data)
            } catch (e: Exception) {
                _uiState.value = ReportsUiState.Error(e.message ?: "Failed to load reports")
            }
        }
    }
}
