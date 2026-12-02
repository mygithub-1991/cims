package com.p4mindset.tutorials.presentation.teacher

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.p4mindset.tutorials.Teacher
import com.p4mindset.tutorials.data.ResultWrapper
import com.p4mindset.tutorials.data.repository.TeacherRepository
import com.p4mindset.tutorials.utils.ValidationUtils
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AddTeacherViewModel @Inject constructor(
    private val teacherRepository: TeacherRepository
) : ViewModel() {

    private val _uiState = MutableLiveData<AddTeacherUiState>()
    val uiState: LiveData<AddTeacherUiState> = _uiState

    private val _teacherData = MutableLiveData<Teacher?>()
    val teacherData: LiveData<Teacher?> = _teacherData

    fun loadTeacher(teacherId: Int) {
        _uiState.value = AddTeacherUiState.Loading

        viewModelScope.launch {
            when (val result = teacherRepository.getTeacherById(teacherId)) {
                is ResultWrapper.Success -> {
                    _teacherData.value = result.data
                    _uiState.value = AddTeacherUiState.Loaded
                }
                is ResultWrapper.Failure -> {
                    _uiState.value = AddTeacherUiState.Error(
                        result.exception.message ?: "Failed to load teacher"
                    )
                }
            }
        }
    }

    fun saveTeacher(
        name: String,
        subject: String,
        contact: String,
        salary: String,
        dateOfJoining: Long,
        existingTeacher: Teacher? = null
    ) {
        val validation = ValidationUtils.FormValidator()
            .required(name, "Teacher name")
            .validName(name, "Teacher name")
            .required(subject, "Subject")
            .minLength(subject, 2, "Subject")
            .maxLength(subject, 50, "Subject")
            .required(contact, "Contact number")
            .validPhone(contact, "Contact number")
            .required(salary, "Salary")
            .validAmount(salary, "Salary")
            .custom(ValidationUtils.isReasonableDate(dateOfJoining), "Please select a valid joining date")
            .validate()

        if (!validation.isValid()) {
            val errorMsg = (validation as ValidationUtils.ValidationResult.Error).messages.first()
            _uiState.value = AddTeacherUiState.ValidationError(errorMsg)
            return
        }

        _uiState.value = AddTeacherUiState.Saving

        viewModelScope.launch {
            val teacher = existingTeacher?.copy(
                name = name, subject = subject, contactNumber = contact,
                salary = salary.toDouble(), dateOfJoining = dateOfJoining,
                updatedAt = System.currentTimeMillis(), syncPending = true
            ) ?: Teacher(
                name = name, subject = subject, contactNumber = contact,
                salary = salary.toDouble(), dateOfJoining = dateOfJoining
            )

            if (existingTeacher != null) {
                when (teacherRepository.updateTeacher(teacher)) {
                    is ResultWrapper.Success -> {
                        _uiState.value = AddTeacherUiState.Saved("Teacher Updated")
                    }
                    is ResultWrapper.Failure -> {
                        _uiState.value = AddTeacherUiState.Error("Failed to update teacher")
                    }
                }
            } else {
                when (teacherRepository.saveTeacher(teacher)) {
                    is ResultWrapper.Success -> {
                        _uiState.value = AddTeacherUiState.Saved("Teacher Saved")
                    }
                    is ResultWrapper.Failure -> {
                        _uiState.value = AddTeacherUiState.Error("Failed to save teacher")
                    }
                }
            }
        }
    }
}

sealed class AddTeacherUiState {
    object Loading : AddTeacherUiState()
    object Loaded : AddTeacherUiState()
    object Saving : AddTeacherUiState()
    data class Saved(val message: String) : AddTeacherUiState()
    data class ValidationError(val message: String) : AddTeacherUiState()
    data class Error(val message: String) : AddTeacherUiState()
}
