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
import java.text.SimpleDateFormat
import java.util.*
import javax.inject.Inject

data class ExpenseReportItem(
    val title: String,
    val subtitle: String,
    val details: String
)

data class ExpenseReportData(
    val items: List<ExpenseReportItem>,
    val summary: String
)

sealed class ExpenseReportUiState {
    object Idle : ExpenseReportUiState()
    object Loading : ExpenseReportUiState()
    data class Success(val data: ExpenseReportData) : ExpenseReportUiState()
    data class Error(val message: String) : ExpenseReportUiState()
}

@HiltViewModel
class ExpenseReportsViewModel @Inject constructor(
    private val dao: AppDao
) : ViewModel() {

    private val _uiState = MutableLiveData<ExpenseReportUiState>(ExpenseReportUiState.Idle)
    val uiState: LiveData<ExpenseReportUiState> = _uiState

    fun loadDateReport(startDate: Long, endDate: Long) {
        viewModelScope.launch {
            _uiState.value = ExpenseReportUiState.Loading

            try {
                val data = withContext(Dispatchers.IO) {
                    val expenses = dao.getExpensesBetweenDates(startDate, endDate)
                    val reportData = mutableListOf<ExpenseReportItem>()
                    val dateFormat = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())

                    // Group by date
                    val byDate = expenses.groupBy { dateFormat.format(it.expenseDate) }

                    byDate.entries.sortedByDescending { it.value.first().expenseDate }.forEach { (date, records) ->
                        val totalAmount = records.sumOf { it.amount }

                        reportData.add(ExpenseReportItem(
                            title = date,
                            subtitle = "Total: ₹${String.format("%.2f", totalAmount)}",
                            details = "${records.size} expense(s)"
                        ))
                    }

                    // Summary
                    val totalExpenses = expenses.sumOf { it.amount }
                    val summary = "Total Expenses: ₹${String.format("%.2f", totalExpenses)} | Count: ${expenses.size}"

                    ExpenseReportData(reportData, summary)
                }

                _uiState.value = ExpenseReportUiState.Success(data)
            } catch (e: Exception) {
                _uiState.value = ExpenseReportUiState.Error("Failed to load report: ${e.message}")
            }
        }
    }

    /** Expense totals for every academic year, side by side. */
    fun loadYearReport() {
        viewModelScope.launch {
            _uiState.value = ExpenseReportUiState.Loading
            try {
                val data = withContext(Dispatchers.IO) {
                    val rows = dao.getExpenseTotalsByYear()
                    val items = rows.map {
                        ExpenseReportItem(
                            title = it.year,
                            subtitle = "Total: ₹${String.format("%.2f", it.total)}",
                            details = "${it.count} expense(s)"
                        )
                    }
                    val grand = rows.sumOf { it.total }
                    ExpenseReportData(items, "All academic years: ₹${String.format("%.2f", grand)} | ${rows.sumOf { it.count }} expenses")
                }
                _uiState.value = ExpenseReportUiState.Success(data)
            } catch (e: Exception) {
                _uiState.value = ExpenseReportUiState.Error("Failed to load report: ${e.message}")
            }
        }
    }

    fun loadCategoryReport(category: String, startDate: Long, endDate: Long) {
        viewModelScope.launch {
            _uiState.value = ExpenseReportUiState.Loading

            try {
                val data = withContext(Dispatchers.IO) {
                    val expenses = if (category == "All") {
                        dao.getExpensesBetweenDates(startDate, endDate)
                    } else {
                        dao.getExpensesByCategory(category)
                            .filter { it.expenseDate >= startDate && it.expenseDate <= endDate }
                    }

                    val reportData = mutableListOf<ExpenseReportItem>()

                    // Group by category
                    val byCategory = expenses.groupBy { it.category }

                    byCategory.entries.sortedByDescending { it.value.sumOf { expense -> expense.amount } }.forEach { (cat, records) ->
                        val totalAmount = records.sumOf { it.amount }

                        reportData.add(ExpenseReportItem(
                            title = cat,
                            subtitle = "Total: ₹${String.format("%.2f", totalAmount)}",
                            details = "${records.size} expense(s)"
                        ))
                    }

                    // Summary
                    val totalExpenses = expenses.sumOf { it.amount }
                    val summary = "Total Expenses: ₹${String.format("%.2f", totalExpenses)} | Count: ${expenses.size}"

                    ExpenseReportData(reportData, summary)
                }

                _uiState.value = ExpenseReportUiState.Success(data)
            } catch (e: Exception) {
                _uiState.value = ExpenseReportUiState.Error("Failed to load report: ${e.message}")
            }
        }
    }
}
