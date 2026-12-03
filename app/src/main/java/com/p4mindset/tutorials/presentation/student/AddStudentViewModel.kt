package com.p4mindset.tutorials.presentation.student

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.p4mindset.tutorials.Student
import com.p4mindset.tutorials.data.ResultWrapper
import com.p4mindset.tutorials.data.repository.StudentRepository
import com.p4mindset.tutorials.utils.ValidationUtils
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * ViewModel for Add/Edit Student screen
 *
 * Handles:
 * - Form validation
 * - Student creation/update
 * - Loading state
 * - Error handling
 */
@HiltViewModel
class AddStudentViewModel @Inject constructor(
    private val studentRepository: StudentRepository
) : ViewModel() {

    // UI State
    private val _uiState = MutableLiveData<AddStudentUiState>()
    val uiState: LiveData<AddStudentUiState> = _uiState

    // Form data (for restoration after config change)
    private val _studentData = MutableLiveData<Student?>()
    val studentData: LiveData<Student?> = _studentData

    /**
     * Load student for editing
     */
    fun loadStudent(studentId: Int) {
        _uiState.value = AddStudentUiState.Loading

        viewModelScope.launch {
            when (val result = studentRepository.getStudentById(studentId)) {
                is ResultWrapper.Success -> {
                    _studentData.value = result.data
                    _uiState.value = AddStudentUiState.Loaded
                }
                is ResultWrapper.Failure -> {
                    _uiState.value = AddStudentUiState.Error(
                        result.exception.message ?: "Failed to load student"
                    )
                }
            }
        }
    }

    /**
     * Generate roll number for new student
     */
    fun generateRollNumber() {
        viewModelScope.launch {
            when (studentRepository.generateRollNumber()) {
                is ResultWrapper.Success -> {
                    // Roll number generated successfully
                }
                is ResultWrapper.Failure -> {
                    // Handle error
                }
            }
        }
    }

    /**
     * Validate and save student
     */
    fun saveStudent(
        rollNumber: String,
        name: String,
        contact: String,
        totalFees: String,
        batchId: Int,
        paymentMode: String,
        installmentType: String?,
        referredBy: String?,
        board: String?,
        schoolId: Int?,
        offerId: Int? = null,
        discountAmount: Double = 0.0,
        existingStudent: Student? = null
    ) {
        // Validate
        val validation = ValidationUtils.FormValidator()
            .required(name, "Student name")
            .validName(name, "Student name")
            .required(contact, "Contact number")
            .validPhone(contact, "Contact number")
            .required(totalFees, "Total fees")
            .validAmount(totalFees, "Total fees")
            .custom(batchId != -1, "Please select a batch")
            .validate()

        if (!validation.isValid()) {
            val errorMsg = (validation as ValidationUtils.ValidationResult.Error).messages.first()
            _uiState.value = AddStudentUiState.ValidationError(errorMsg)
            return
        }

        // Save
        _uiState.value = AddStudentUiState.Saving

        viewModelScope.launch {
            val student = existingStudent?.copy(
                name = name,
                contactNumber = contact,
                totalFees = totalFees.toDouble(),
                batchId = batchId,
                paymentMode = paymentMode,
                installmentType = installmentType,
                referredBy = referredBy,
                board = board,
                schoolId = schoolId,
                offerId = offerId,
                discountAmount = discountAmount,
                updatedAt = System.currentTimeMillis(),
                syncPending = true
            ) ?: Student(
                rollNumber = rollNumber,
                name = name,
                contactNumber = contact,
                totalFees = totalFees.toDouble(),
                // paidFees removed - calculated from fee_records
                batchId = batchId,
                paymentMode = paymentMode,
                installmentType = installmentType,
                referredBy = referredBy,
                board = board,
                schoolId = schoolId,
                offerId = offerId,
                discountAmount = discountAmount
            )

            if (existingStudent != null) {
                // Update existing
                when (studentRepository.updateStudent(student)) {
                    is ResultWrapper.Success -> {
                        _uiState.value = AddStudentUiState.Saved("Student Updated")
                    }
                    is ResultWrapper.Failure -> {
                        _uiState.value = AddStudentUiState.Error("Failed to update student")
                    }
                }
            } else {
                // Create new
                when (studentRepository.saveStudent(student)) {
                    is ResultWrapper.Success -> {
                        _uiState.value = AddStudentUiState.Saved("Admission Successful")
                    }
                    is ResultWrapper.Failure -> {
                        _uiState.value = AddStudentUiState.Error("Failed to save student")
                    }
                }
            }
        }
    }
}

/**
 * UI State for Add/Edit Student screen
 */
sealed class AddStudentUiState {
    object Loading : AddStudentUiState()
    object Loaded : AddStudentUiState()
    object Saving : AddStudentUiState()
    data class Saved(val message: String) : AddStudentUiState()
    data class ValidationError(val message: String) : AddStudentUiState()
    data class Error(val message: String) : AddStudentUiState()
}
