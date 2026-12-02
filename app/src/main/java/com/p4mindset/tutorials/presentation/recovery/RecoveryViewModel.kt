package com.p4mindset.tutorials.presentation.recovery

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.p4mindset.tutorials.Batch
import com.p4mindset.tutorials.Expense
import com.p4mindset.tutorials.Student
import com.p4mindset.tutorials.Teacher
import com.p4mindset.tutorials.data.ResultWrapper
import com.p4mindset.tutorials.data.repository.BatchRepository
import com.p4mindset.tutorials.data.repository.ExpenseRepository
import com.p4mindset.tutorials.data.repository.StudentRepository
import com.p4mindset.tutorials.data.repository.TeacherRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * UI States for Recovery
 */
sealed class RecoveryUiState {
    object Loading : RecoveryUiState()
    object Empty : RecoveryUiState()
    object Success : RecoveryUiState()
    data class Error(val message: String) : RecoveryUiState()
}

/**
 * Recovery View Types
 */
enum class RecoveryView {
    STUDENTS, TEACHERS, BATCHES, EXPENSES
}

/**
 * ViewModel for RecoveryActivity
 *
 * Manages:
 * - Loading deleted records across all entities
 * - Restore operations
 * - Multi-view state management
 * - UI state (Loading, Success, Empty, Error)
 */
@HiltViewModel
class RecoveryViewModel @Inject constructor(
    private val studentRepository: StudentRepository,
    private val teacherRepository: TeacherRepository,
    private val batchRepository: BatchRepository,
    private val expenseRepository: ExpenseRepository
) : ViewModel() {

    private val _uiState = MutableLiveData<RecoveryUiState>()
    val uiState: LiveData<RecoveryUiState> = _uiState

    private val _currentView = MutableLiveData<RecoveryView>(RecoveryView.STUDENTS)
    val currentView: LiveData<RecoveryView> = _currentView

    private val _deletedStudents = MutableLiveData<List<Student>>()
    val deletedStudents: LiveData<List<Student>> = _deletedStudents

    private val _deletedTeachers = MutableLiveData<List<Teacher>>()
    val deletedTeachers: LiveData<List<Teacher>> = _deletedTeachers

    private val _deletedBatches = MutableLiveData<List<Batch>>()
    val deletedBatches: LiveData<List<Batch>> = _deletedBatches

    private val _deletedExpenses = MutableLiveData<List<Expense>>()
    val deletedExpenses: LiveData<List<Expense>> = _deletedExpenses

    init {
        loadDeletedStudents()
    }

    /**
     * Switch to students view
     */
    fun showStudents() {
        _currentView.value = RecoveryView.STUDENTS
        loadDeletedStudents()
    }

    /**
     * Switch to teachers view
     */
    fun showTeachers() {
        _currentView.value = RecoveryView.TEACHERS
        loadDeletedTeachers()
    }

    /**
     * Switch to batches view
     */
    fun showBatches() {
        _currentView.value = RecoveryView.BATCHES
        loadDeletedBatches()
    }

    /**
     * Switch to expenses view
     */
    fun showExpenses() {
        _currentView.value = RecoveryView.EXPENSES
        loadDeletedExpenses()
    }

    /**
     * Load deleted students
     */
    private fun loadDeletedStudents() {
        viewModelScope.launch {
            _uiState.value = RecoveryUiState.Loading

            when (val result = studentRepository.getDeletedStudents()) {
                is ResultWrapper.Success -> {
                    _deletedStudents.value = result.data
                    _uiState.value = if (result.data.isEmpty()) {
                        RecoveryUiState.Empty
                    } else {
                        RecoveryUiState.Success
                    }
                }
                is ResultWrapper.Failure -> {
                    _uiState.value = RecoveryUiState.Error(
                        result.exception.message ?: "Failed to load deleted students"
                    )
                }
            }
        }
    }

    /**
     * Load deleted teachers
     */
    private fun loadDeletedTeachers() {
        viewModelScope.launch {
            _uiState.value = RecoveryUiState.Loading

            when (val result = teacherRepository.getDeletedTeachers()) {
                is ResultWrapper.Success -> {
                    _deletedTeachers.value = result.data
                    _uiState.value = if (result.data.isEmpty()) {
                        RecoveryUiState.Empty
                    } else {
                        RecoveryUiState.Success
                    }
                }
                is ResultWrapper.Failure -> {
                    _uiState.value = RecoveryUiState.Error(
                        result.exception.message ?: "Failed to load deleted teachers"
                    )
                }
            }
        }
    }

    /**
     * Load deleted batches
     */
    private fun loadDeletedBatches() {
        viewModelScope.launch {
            _uiState.value = RecoveryUiState.Loading

            when (val result = batchRepository.getDeletedBatches()) {
                is ResultWrapper.Success -> {
                    _deletedBatches.value = result.data
                    _uiState.value = if (result.data.isEmpty()) {
                        RecoveryUiState.Empty
                    } else {
                        RecoveryUiState.Success
                    }
                }
                is ResultWrapper.Failure -> {
                    _uiState.value = RecoveryUiState.Error(
                        result.exception.message ?: "Failed to load deleted batches"
                    )
                }
            }
        }
    }

    /**
     * Load deleted expenses
     */
    private fun loadDeletedExpenses() {
        viewModelScope.launch {
            _uiState.value = RecoveryUiState.Loading

            when (val result = expenseRepository.getDeletedExpenses()) {
                is ResultWrapper.Success -> {
                    _deletedExpenses.value = result.data
                    _uiState.value = if (result.data.isEmpty()) {
                        RecoveryUiState.Empty
                    } else {
                        RecoveryUiState.Success
                    }
                }
                is ResultWrapper.Failure -> {
                    _uiState.value = RecoveryUiState.Error(
                        result.exception.message ?: "Failed to load deleted expenses"
                    )
                }
            }
        }
    }

    /**
     * Restore a deleted student
     */
    fun restoreStudent(studentId: Int) {
        viewModelScope.launch {
            when (studentRepository.restoreStudent(studentId)) {
                is ResultWrapper.Success -> {
                    loadDeletedStudents() // Reload list
                }
                is ResultWrapper.Failure -> {
                    _uiState.value = RecoveryUiState.Error("Failed to restore student")
                }
            }
        }
    }

    /**
     * Restore a deleted teacher
     */
    fun restoreTeacher(teacherId: Int) {
        viewModelScope.launch {
            when (teacherRepository.restoreTeacher(teacherId)) {
                is ResultWrapper.Success -> {
                    loadDeletedTeachers() // Reload list
                }
                is ResultWrapper.Failure -> {
                    _uiState.value = RecoveryUiState.Error("Failed to restore teacher")
                }
            }
        }
    }

    /**
     * Restore a deleted batch
     */
    fun restoreBatch(batchId: Int) {
        viewModelScope.launch {
            when (batchRepository.restoreBatch(batchId)) {
                is ResultWrapper.Success -> {
                    loadDeletedBatches() // Reload list
                }
                is ResultWrapper.Failure -> {
                    _uiState.value = RecoveryUiState.Error("Failed to restore batch")
                }
            }
        }
    }

    /**
     * Restore a deleted expense
     */
    fun restoreExpense(expenseId: Int) {
        viewModelScope.launch {
            when (expenseRepository.restoreExpense(expenseId)) {
                is ResultWrapper.Success -> {
                    loadDeletedExpenses() // Reload list
                }
                is ResultWrapper.Failure -> {
                    _uiState.value = RecoveryUiState.Error("Failed to restore expense")
                }
            }
        }
    }
}
