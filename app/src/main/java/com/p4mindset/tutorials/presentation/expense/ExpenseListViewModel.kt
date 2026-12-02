package com.p4mindset.tutorials.presentation.expense

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.p4mindset.tutorials.Expense
import com.p4mindset.tutorials.data.ResultWrapper
import com.p4mindset.tutorials.data.repository.ExpenseRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * UI States for Expense List
 */
sealed class ExpenseListUiState {
    object Loading : ExpenseListUiState()
    object Success : ExpenseListUiState()
    object Empty : ExpenseListUiState()
    data class Error(val message: String) : ExpenseListUiState()
}

/**
 * ViewModel for ExpenseActivity
 *
 * Manages:
 * - Loading expense list
 * - Search/filter operations
 * - Total expenses calculation
 * - Delete operations
 * - UI state (Loading, Success, Empty, Error)
 */
@HiltViewModel
class ExpenseListViewModel @Inject constructor(
    private val expenseRepository: ExpenseRepository
) : ViewModel() {

    private val _uiState = MutableLiveData<ExpenseListUiState>()
    val uiState: LiveData<ExpenseListUiState> = _uiState

    private val _expenses = MutableLiveData<List<Expense>>()
    val expenses: LiveData<List<Expense>> = _expenses

    private val _totalExpenses = MutableLiveData<Double>()
    val totalExpenses: LiveData<Double> = _totalExpenses

    private var allExpenses: List<Expense> = emptyList()
    private var currentQuery: String = ""
    private var isInitialLoadDone = false

    /**
     * Load all expenses from repository
     */
    fun loadExpenses() {
        viewModelScope.launch {
            _uiState.value = ExpenseListUiState.Loading

            when (val result = expenseRepository.getAllExpenses()) {
                is ResultWrapper.Success -> {
                    allExpenses = result.data
                    applyFilter(currentQuery)

                    // Load total expenses
                    when (val totalResult = expenseRepository.getTotalExpenses()) {
                        is ResultWrapper.Success -> {
                            _totalExpenses.value = totalResult.data
                        }
                        is ResultWrapper.Failure -> {
                            _totalExpenses.value = 0.0
                        }
                    }
                    isInitialLoadDone = true
                }
                is ResultWrapper.Failure -> {
                    _uiState.value = ExpenseListUiState.Error(
                        result.exception.message ?: "Failed to load expenses"
                    )
                }
            }
        }
    }

    /**
     * Ensure data is loaded (call from Activity)
     */
    fun ensureDataLoaded() {
        if (!isInitialLoadDone) {
            loadExpenses()
        }
    }

    /**
     * Search expenses by category, description, vendor, or receipt number
     */
    fun searchExpenses(query: String) {
        currentQuery = query
        applyFilter(query)
    }

    private fun applyFilter(query: String) {
        val filtered = if (query.isEmpty()) {
            allExpenses
        } else {
            allExpenses.filter {
                it.category.contains(query, ignoreCase = true) ||
                it.description.contains(query, ignoreCase = true) ||
                it.vendorName?.contains(query, ignoreCase = true) == true ||
                it.receiptNumber?.contains(query, ignoreCase = true) == true
            }
        }

        _expenses.value = filtered
        _uiState.value = if (filtered.isEmpty()) {
            ExpenseListUiState.Empty
        } else {
            ExpenseListUiState.Success
        }
    }

    /**
     * Soft delete an expense
     */
    fun deleteExpense(expenseId: Int) {
        viewModelScope.launch {
            when (expenseRepository.deleteExpense(expenseId)) {
                is ResultWrapper.Success -> {
                    loadExpenses() // Reload list
                }
                is ResultWrapper.Failure -> {
                    _uiState.value = ExpenseListUiState.Error("Failed to delete expense")
                }
            }
        }
    }

    /**
     * Restore a soft-deleted expense
     */
    fun restoreExpense(expenseId: Int) {
        viewModelScope.launch {
            when (expenseRepository.restoreExpense(expenseId)) {
                is ResultWrapper.Success -> {
                    loadExpenses() // Reload list
                }
                is ResultWrapper.Failure -> {
                    _uiState.value = ExpenseListUiState.Error("Failed to restore expense")
                }
            }
        }
    }

    /**
     * Refresh data (for pull-to-refresh)
     */
    fun refresh() {
        loadExpenses()
    }
}
