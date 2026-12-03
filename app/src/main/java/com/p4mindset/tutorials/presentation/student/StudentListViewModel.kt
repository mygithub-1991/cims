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
    var showCancelled = false
        private set
    var pendingOnly = false
        private set
    var schoolFilterId: Int? = null
        private set

    private val _schools = MutableLiveData<List<com.p4mindset.tutorials.School>>()
    val schools: LiveData<List<com.p4mindset.tutorials.School>> = _schools

    fun loadSchools() {
        viewModelScope.launch {
            _schools.postValue(kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { studentRepository.dao.getAllSchools() })
        }
    }

    fun setPendingOnly(on: Boolean) {
        if (on == pendingOnly) return
        pendingOnly = on
        if (currentQuery.isEmpty()) loadStudents() else searchStudents(currentQuery)
    }

    fun setSchoolFilter(id: Int?) {
        if (id == schoolFilterId) return
        schoolFilterId = id
        if (currentQuery.isEmpty()) loadStudents() else searchStudents(currentQuery)
    }

    /** batch + pending-fees + school filters, applied to both the plain list and search results */
    private fun List<StudentWithFees>.filtered() = filter {
        (batchFilterId == null || it.student.batchId == batchFilterId) &&
            (!pendingOnly || it.remainingFees > 0.5) &&
            (schoolFilterId == null || it.student.schoolId == schoolFilterId)
    }

    fun setShowCancelled(show: Boolean) {
        if (show == showCancelled) return
        showCancelled = show
        loadStudents()
    }

    /** Live (not voided) fee records of a student: a student with fees is cancelled, not deleted. */
    fun liveFeeCount(studentId: Int, onResult: (Int) -> Unit) {
        viewModelScope.launch {
            val n = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { studentRepository.dao.countLiveFeeRecords(studentId) }
            onResult(n)
        }
    }

    fun cancelAdmission(
        student: com.p4mindset.tutorials.Student, reason: String, refund: Double,
        mode: String, refundReason: String, reference: String, onResult: (String?) -> Unit
    ) {
        viewModelScope.launch {
            when (val r = studentRepository.cancelAdmission(student, reason, refund, mode, refundReason, reference)) {
                is ResultWrapper.Success -> { loadStudents(); onResult(null) }
                is ResultWrapper.Failure -> onResult(r.exception.message ?: "Could not cancel the admission")
            }
        }
    }

    fun reinstateAdmission(studentId: Int, onResult: (String?) -> Unit) {
        viewModelScope.launch {
            when (val r = studentRepository.reinstateAdmission(studentId)) {
                is ResultWrapper.Success -> { loadStudents(); onResult(null) }
                is ResultWrapper.Failure -> onResult(r.exception.message ?: "Could not reinstate")
            }
        }
    }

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

            when (val result = studentRepository.getAllStudentsWithFees(showCancelled)) {
                is ResultWrapper.Success -> {
                    val studentList = result.data.filtered()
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

    /** Batches of any academic year (used by the promote dialog). */
    fun loadBatchesForYear(year: String, onResult: (List<Batch>) -> Unit) {
        viewModelScope.launch {
            val list = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                studentRepository.dao.getBatchesForYear(year)
            }
            onResult(list)
        }
    }

    /** Copy one batch (name, timing, teacher) into another year, skipping names already there. */
    fun copyBatches(fromYear: String, toYear: String, onlyBatchId: Int, onDone: () -> Unit) {
        viewModelScope.launch {
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                val dao = studentRepository.dao
                dao.getBatchesForYear(fromYear).filter { it.id == onlyBatchId }.forEach { b ->
                    if (dao.getBatchByNameInYear(b.name, toYear) == null) {
                        dao.insertBatch(Batch(name = b.name, time = b.time, teacherId = b.teacherId, academicYear = toYear))
                    }
                }
            }
            onDone()
        }
    }

    /**
     * Promote a student: a NEW record in the target year (own batch, fees, attendance) that keeps the
     * same personKey, so it is the same student across years. The old year's record is untouched.
     * Calls back with an error message, or null on success.
     */
    fun promoteStudent(
        student: Student, toYear: String, batchId: Int, rollNumber: String, totalFees: Double,
        paymentMode: String, installmentType: String?, onResult: (String?) -> Unit
    ) {
        viewModelScope.launch {
            val error = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                val dao = studentRepository.dao
                when {
                    dao.getStudentByPersonInYear(student.personKey, toYear) != null ->
                        "${student.name} is already in $toYear"
                    dao.getStudentByRollInYear(rollNumber, toYear) != null ->
                        "Roll number $rollNumber is already used in $toYear"
                    else -> {
                        dao.insertStudent(
                            Student(
                                rollNumber = rollNumber,
                                name = student.name,
                                contactNumber = student.contactNumber,
                                totalFees = totalFees,
                                paidFees = 0.0,
                                batchId = batchId,
                                paymentMode = paymentMode,
                                installmentType = installmentType,
                                referredBy = student.referredBy,
                                board = student.board,
                                schoolId = student.schoolId,
                                syncPending = true,
                                academicYear = toYear,
                                personKey = student.personKey
                            )
                        )
                        null
                    }
                }
            }
            onResult(error)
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
                        result.data.map { student ->
                            val paidFees = studentRepository.dao.getStudentPaidFees(student.id)
                            StudentWithFees(student, paidFees)
                        }.filtered()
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
    fun deleteStudent(studentId: Int, reason: String, onResult: (String?) -> Unit) {
        viewModelScope.launch {
            when (val r = studentRepository.deleteStudent(studentId, reason)) {
                is ResultWrapper.Success -> {
                    loadStudents() // Refresh list
                    onResult(null)
                }
                is ResultWrapper.Failure -> onResult(r.exception.message ?: "Failed to delete student")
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
