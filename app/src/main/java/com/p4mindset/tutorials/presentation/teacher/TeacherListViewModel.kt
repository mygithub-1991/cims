package com.p4mindset.tutorials.presentation.teacher

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.p4mindset.tutorials.Teacher
import com.p4mindset.tutorials.data.ResultWrapper
import com.p4mindset.tutorials.data.repository.TeacherRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * UI States for Teacher List
 */
sealed class TeacherListUiState {
    object Loading : TeacherListUiState()
    object Success : TeacherListUiState()
    object Empty : TeacherListUiState()
    data class Error(val message: String) : TeacherListUiState()
}

/**
 * ViewModel for TeacherListActivity
 *
 * Manages:
 * - Loading teacher list
 * - Search/filter operations
 * - Delete operations
 * - UI state (Loading, Success, Empty, Error)
 */
@HiltViewModel
class TeacherListViewModel @Inject constructor(
    private val teacherRepository: TeacherRepository
) : ViewModel() {

    private val _uiState = MutableLiveData<TeacherListUiState>()
    val uiState: LiveData<TeacherListUiState> = _uiState

    private val _teachers = MutableLiveData<List<Teacher>>()
    val teachers: LiveData<List<Teacher>> = _teachers

    private var allTeachers: List<Teacher> = emptyList()
    private var currentQuery: String = ""
    private var isInitialLoadDone = false

    /**
     * Load all teachers from repository
     */
    fun loadTeachers() {
        viewModelScope.launch {
            _uiState.value = TeacherListUiState.Loading

            when (val result = teacherRepository.getAllTeachers()) {
                is ResultWrapper.Success -> {
                    allTeachers = result.data
                    applyFilter(currentQuery)
                    isInitialLoadDone = true
                }
                is ResultWrapper.Failure -> {
                    _uiState.value = TeacherListUiState.Error(
                        result.exception.message ?: "Failed to load teachers"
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
            loadTeachers()
        }
    }

    /**
     * Search teachers by name or subject
     */
    fun searchTeachers(query: String) {
        currentQuery = query
        applyFilter(query)
    }

    private fun applyFilter(query: String) {
        val filtered = if (query.isEmpty()) {
            allTeachers
        } else {
            allTeachers.filter {
                it.name.contains(query, ignoreCase = true) ||
                it.subject.contains(query, ignoreCase = true)
            }
        }

        _teachers.value = filtered
        _uiState.value = if (filtered.isEmpty()) {
            TeacherListUiState.Empty
        } else {
            TeacherListUiState.Success
        }
    }

    /**
     * Soft delete a teacher
     */
    fun deleteTeacher(teacherId: Int) {
        viewModelScope.launch {
            when (teacherRepository.deleteTeacher(teacherId)) {
                is ResultWrapper.Success -> {
                    loadTeachers() // Reload list
                }
                is ResultWrapper.Failure -> {
                    _uiState.value = TeacherListUiState.Error("Failed to delete teacher")
                }
            }
        }
    }

    /**
     * Restore a soft-deleted teacher
     */
    fun restoreTeacher(teacherId: Int) {
        viewModelScope.launch {
            when (teacherRepository.restoreTeacher(teacherId)) {
                is ResultWrapper.Success -> {
                    loadTeachers() // Reload list
                }
                is ResultWrapper.Failure -> {
                    _uiState.value = TeacherListUiState.Error("Failed to restore teacher")
                }
            }
        }
    }

    /**
     * Refresh data (for pull-to-refresh)
     */
    fun refresh() {
        loadTeachers()
    }
}
