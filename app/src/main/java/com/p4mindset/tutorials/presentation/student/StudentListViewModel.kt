package com.p4mindset.tutorials.presentation.student

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.p4mindset.tutorials.Batch
import com.p4mindset.tutorials.Student
import com.p4mindset.tutorials.StudentWithFees
import com.p4mindset.tutorials.data.ResultWrapper
import com.p4mindset.tutorials.data.repository.StudentRepository
import com.p4mindset.tutorials.sync.SyncManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * ViewModel for Student List screen
 *
 * Responsibilities:
 * - Manage UI state (loading, success, error)
 * - Load students from repository
 * - Handle search/filter
 * - Handle delete/restore operations
 * - Trigger sync
 *
 * Benefits:
 * - Survives configuration changes (rotation)
 * - Testable (can mock repository)
 * - Separates business logic from UI
 * - Manages coroutines with viewModelScope
 */
@HiltViewModel
class StudentListViewModel @Inject constructor(
    private val studentRepository: StudentRepository,
    private val syncManager: SyncManager
) : ViewModel() {

    // UI State
    private val _uiState = MutableLiveData<StudentListUiState>()
    val uiState: LiveData<StudentListUiState> = _uiState

    // Students data with calculated fees
    private val _students = MutableLiveData<List<StudentWithFees>>()
    val students: LiveData<List<StudentWithFees>> = _students

    // Batches for the filter dropdown
    private val _batches = MutableLiveData<List<Batch>>()
    val batches: LiveData<List<Batch>> = _batches

    // Batch filter (null = all batches); combines with the search query
    var batchFilterId: Int? = null
        private set

    // Search query
    private var currentQuery: String = ""

    // Track if data has been loaded
    private var isInitialLoadDone = false

    /**
     * Load all students
     * Call this after observers are set up in Activity
     */
    fun loadStudents() {
        viewModelScope.launch {
            android.util.Log.d("StudentListViewModel", "loadStudents: Starting to load")
            _uiState.postValue(StudentListUiState.Loading)

            when (val result = studentRepository.getAllStudentsWithFees()) {
                is ResultWrapper.Success -> {
                    val studentList = batchFilterId?.let { b -> result.data.filter { it.student.batchId == b } } ?: result.data
                    android.util.Log.d("StudentListViewModel", "loadStudents: Loaded ${studentList.size} students")
                    _students.postValue(studentList)
                    _uiState.postValue(if (studentList.isEmpty()) {
                        StudentListUiState.Empty
                    } else {
                        StudentListUiState.Success
                    })
                    isInitialLoadDone = true
                }
                is ResultWrapper.Failure -> {
                    android.util.Log.e("StudentListViewModel", "loadStudents: Error - ${result.exception.message}")
                    _uiState.postValue(StudentListUiState.Error(
                        result.exception.message ?: "Failed to load students"
                    ))
                }
            }
        }
    }

    /**
     * Ensure data is loaded (call from Activity)
     */
    fun ensureDataLoaded() {
        android.util.Log.d("StudentListViewModel", "ensureDataLoaded: isInitialLoadDone=$isInitialLoadDone")
        if (!isInitialLoadDone) {
            loadStudents()
        } else {
            android.util.Log.d("StudentListViewModel", "ensureDataLoaded: Data already loaded, skipping")
        }
    }

    /** Load batches for the filter dropdown */
    fun loadBatches() {
        viewModelScope.launch {
            val list = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                studentRepository.dao.getAllBatches()
            }
            _batches.postValue(list)
        }
    }

    /** Show only the students of one batch (null = all) */
    fun setBatchFilter(batchId: Int?) {
        if (batchId == batchFilterId) return
        batchFilterId = batchId
        if (currentQuery.isEmpty()) loadStudents() else searchStudents(currentQuery)
    }

    /**
     * Search students by query
     */
    fun searchStudents(query: String) {
        currentQuery = query

        if (query.isEmpty()) {
            loadStudents()
            return
        }

        viewModelScope.launch {
            _uiState.postValue(StudentListUiState.Loading)

            when (val result = studentRepository.searchStudents(query)) {
                is ResultWrapper.Success -> {
                    // Wrap students with calculated fees
                    val studentsWithFees = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                        result.data.filter { batchFilterId == null || it.batchId == batchFilterId }.map { student ->
                            val paidFees = studentRepository.dao.getStudentPaidFees(student.id)
                            StudentWithFees(student, paidFees)
                        }
                    }
                    _students.postValue(studentsWithFees)
                    _uiState.postValue(if (studentsWithFees.isEmpty()) {
                        StudentListUiState.Empty
                    } else {
                        StudentListUiState.Success
                    })
                }
                is ResultWrapper.Failure -> {
                    _uiState.postValue(StudentListUiState.Error(
                        result.exception.message ?: "Search failed"
                    ))
                }
            }
        }
    }

    /**
     * Delete student (soft delete)
     */
    fun deleteStudent(studentId: Int) {
        viewModelScope.launch {
            when (studentRepository.deleteStudent(studentId)) {
                is ResultWrapper.Success -> {
                    loadStudents() // Refresh list
                }
                is ResultWrapper.Failure -> {
                    _uiState.value = StudentListUiState.Error("Failed to delete student")
                }
            }
        }
    }

    /**
     * Restore deleted student
     */
    fun restoreStudent(studentId: Int) {
        viewModelScope.launch {
            when (studentRepository.restoreStudent(studentId)) {
                is ResultWrapper.Success -> {
                    loadStudents() // Refresh list
                }
                is ResultWrapper.Failure -> {
                    _uiState.value = StudentListUiState.Error("Failed to restore student")
                }
            }
        }
    }

    /**
     * Refresh data (pull-to-refresh)
     */
    fun refresh() {
        // Sync with server
        viewModelScope.launch {
            syncManager.syncAll()
        }

        // Reload from database
        loadStudents()
    }

    /**
     * Get students by batch
     */
    fun loadStudentsByBatch(batchId: Int) {
        viewModelScope.launch {
            _uiState.postValue(StudentListUiState.Loading)

            when (val result = studentRepository.getStudentsByBatch(batchId)) {
                is ResultWrapper.Success -> {
                    // Wrap students with calculated fees
                    val studentsWithFees = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                        result.data.map { student ->
                            val paidFees = studentRepository.dao.getStudentPaidFees(student.id)
                            StudentWithFees(student, paidFees)
                        }
                    }
                    _students.postValue(studentsWithFees)
                    _uiState.postValue(if (studentsWithFees.isEmpty()) {
                        StudentListUiState.Empty
                    } else {
                        StudentListUiState.Success
                    })
                }
                is ResultWrapper.Failure -> {
                    _uiState.postValue(StudentListUiState.Error(
                        result.exception.message ?: "Failed to load students"
                    ))
                }
            }
        }
    }
}

/**
 * UI State for Student List screen
 */
sealed class StudentListUiState {
    object Loading : StudentListUiState()
    object Success : StudentListUiState()
    object Empty : StudentListUiState()
    data class Error(val message: String) : StudentListUiState()
}
