package com.p4mindset.tutorials.presentation.expense

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.p4mindset.tutorials.Expense
import com.p4mindset.tutorials.data.ResultWrapper
import com.p4mindset.tutorials.data.repository.ExpenseRepository
import com.p4mindset.tutorials.utils.ValidationUtils
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * UI States for Add/Edit Expense
 */
sealed class AddExpenseUiState {
    object Loading : AddExpenseUiState()
    object Loaded : AddExpenseUiState()
    object Saving : AddExpenseUiState()
    data class Saved(val message: String) : AddExpenseUiState()
    data class ValidationError(val message: String) : AddExpenseUiState()
    data class Error(val message: String) : AddExpenseUiState()
}

/**
 * ViewModel for AddExpenseActivity
 *
 * Handles:
 * - Form validation
 * - Expense save/update logic
 * - Loading state management
 * - Survives configuration changes
 */
@HiltViewModel
class AddExpenseViewModel @Inject constructor(
    private val expenseRepository: ExpenseRepository
) : ViewModel() {

    private val _uiState = MutableLiveData<AddExpenseUiState>(AddExpenseUiState.Loaded)
    val uiState: LiveData<AddExpenseUiState> = _uiState

    private val _expenseData = MutableLiveData<Expense?>()
    val expenseData: LiveData<Expense?> = _expenseData

    /**
     * Load existing expense for editing
     */
    fun loadExpense(expenseId: Int) {
        viewModelScope.launch {
            _uiState.value = AddExpenseUiState.Loading

            when (val result = expenseRepository.getExpenseById(expenseId)) {
                is ResultWrapper.Success -> {
                    _expenseData.value = result.data
                    _uiState.value = AddExpenseUiState.Loaded
                }
                is ResultWrapper.Failure -> {
                    _uiState.value = AddExpenseUiState.Error(
                        result.exception.message ?: "Failed to load expense"
                    )
                }
            }
        }
    }

    /**
     * Save or update expense
     */
    fun saveExpense(
        category: String,
        description: String,
        amount: String,
        expenseDate: Long,
        paymentMethod: String,
        vendorName: String,
        receiptNumber: String,
        notes: String,
        existingExpense: Expense?
    ) {
        viewModelScope.launch {
            // Validate form
            val validation = ValidationUtils.FormValidator()
                .required(description, "Description")
                .minLength(description, 3, "Description")
                .maxLength(description, 200, "Description")
                .required(amount, "Amount")
                .validAmount(amount, "Amount")
                .maxLength(vendorName, 100, "Vendor name")
                .maxLength(receiptNumber, 50, "Receipt number")
                .maxLength(notes, 500, "Notes")
                .custom(ValidationUtils.isNotFutureDate(expenseDate),
                    "Expense date cannot be in the future")
                .validate()

            if (!validation.isValid()) {
                val errorMsg = (validation as ValidationUtils.ValidationResult.Error).messages.first()
                _uiState.value = AddExpenseUiState.ValidationError(errorMsg)
                return@launch
            }

            _uiState.value = AddExpenseUiState.Saving

            try {
                val amountValue = amount.toDouble()

                if (existingExpense != null) {
                    // Update existing expense
                    val updatedExpense = existingExpense.copy(
                        category = category,
                        description = description,
                        amount = amountValue,
                        expenseDate = expenseDate,
                        paymentMethod = paymentMethod,
                        vendorName = vendorName.ifEmpty { null },
                        receiptNumber = receiptNumber.ifEmpty { null },
                        notes = notes.ifEmpty { null },
                        updatedAt = System.currentTimeMillis(),
                        syncPending = true
                    )

                    when (expenseRepository.updateExpense(updatedExpense)) {
                        is ResultWrapper.Success -> {
                            _uiState.value = AddExpenseUiState.Saved("Expense updated successfully")
                        }
                        is ResultWrapper.Failure -> {
                            _uiState.value = AddExpenseUiState.Error("Failed to update expense")
                        }
                    }
                } else {
                    // Create new expense
                    val expense = Expense(
                        category = category,
                        description = description,
                        amount = amountValue,
                        expenseDate = expenseDate,
                        paymentMethod = paymentMethod,
                        vendorName = vendorName.ifEmpty { null },
                        receiptNumber = receiptNumber.ifEmpty { null },
                        notes = notes.ifEmpty { null }
                    )

                    when (val result = expenseRepository.saveExpense(expense)) {
                        is ResultWrapper.Success -> {
                            val message = when (result.data) {
                                is com.p4mindset.tutorials.sync.ApiFirstSaveStrategy.SaveResult.SavedAndSynced -> {
                                    "Expense saved to server"
                                }
                                is com.p4mindset.tutorials.sync.ApiFirstSaveStrategy.SaveResult.SavedLocally -> {
                                    "Expense saved locally. Will sync when online."
                                }
                            }
                            _uiState.value = AddExpenseUiState.Saved(message)
                        }
                        is ResultWrapper.Failure -> {
                            _uiState.value = AddExpenseUiState.Error(
                                result.exception.message ?: "Failed to save expense"
                            )
                        }
                    }
                }
            } catch (e: Exception) {
                _uiState.value = AddExpenseUiState.Error(
                    e.message ?: "Failed to save expense"
                )
            }
        }
    }
}
