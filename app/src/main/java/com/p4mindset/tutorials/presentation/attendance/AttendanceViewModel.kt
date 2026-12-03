package com.p4mindset.tutorials.presentation.attendance

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.p4mindset.tutorials.AppDao
import com.p4mindset.tutorials.Attendance
import com.p4mindset.tutorials.Batch
import com.p4mindset.tutorials.Student
import com.p4mindset.tutorials.data.ResultWrapper
import com.p4mindset.tutorials.data.repository.BatchRepository
import com.p4mindset.tutorials.data.repository.StudentRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Calendar
import javax.inject.Inject

/**
 * UI States for Attendance
 */
sealed class AttendanceUiState {
    object Loading : AttendanceUiState()
    object Ready : AttendanceUiState()
    object Saving : AttendanceUiState()
    data class StudentsLoaded(val students: List<Student>, val percent: Map<Int, Int> = emptyMap()) : AttendanceUiState()
    data class Saved(val message: String) : AttendanceUiState()
    data class Error(val message: String) : AttendanceUiState()
}

/**
 * ViewModel for AttendanceActivity
 */
@HiltViewModel
class AttendanceViewModel @Inject constructor(
    private val batchRepository: BatchRepository,
    private val studentRepository: StudentRepository,
    private val dao: AppDao
) : ViewModel() {

    private val _uiState = MutableLiveData<AttendanceUiState>(AttendanceUiState.Ready)
    val uiState: LiveData<AttendanceUiState> = _uiState

    private val _batches = MutableLiveData<List<Batch>>()
    val batches: LiveData<List<Batch>> = _batches

    val attendanceMap = mutableMapOf<Int, Boolean>()

    init {
        loadBatches()
    }

    private fun loadBatches() {
        viewModelScope.launch {
            when (val result = batchRepository.getAllBatches()) {
                is ResultWrapper.Success -> {
                    _batches.value = result.data
                }
                is ResultWrapper.Failure -> {
                    _uiState.value = AttendanceUiState.Error("Failed to load batches")
                }
            }
        }
    }

    fun loadStudentsForBatch(batchId: Int) {
        viewModelScope.launch {
            _uiState.value = AttendanceUiState.Loading

            val students = withContext(Dispatchers.IO) {
                dao.getStudentsByBatch(batchId)
            }

            if (students.isEmpty()) {
                _uiState.value = AttendanceUiState.Error("No students in this batch")
            } else {
                // Default all to present
                students.forEach { attendanceMap[it.id] = true }
                // attendance % so far, per student (students with no records yet are left out)
                val percent = withContext(Dispatchers.IO) {
                    students.mapNotNull { s ->
                        val rows = dao.getAttendanceForStudent(s.id)
                        if (rows.isEmpty()) null else s.id to (rows.count { it.isPresent } * 100 / rows.size)
                    }.toMap()
                }
                _uiState.value = AttendanceUiState.StudentsLoaded(students, percent)
            }
        }
    }

    fun saveAttendance(students: List<Student>) {
        viewModelScope.launch {
            _uiState.value = AttendanceUiState.Saving

            try {
                if (students.isEmpty()) {
                    _uiState.value = AttendanceUiState.Error("No students to mark attendance for")
                    return@launch
                }

                val today = Calendar.getInstance().apply {
                    set(Calendar.HOUR_OF_DAY, 0)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }.timeInMillis

                // Get batch ID from first student (all students in list belong to same batch)
                val batchId = students.first().batchId

                // Check if attendance already exists FOR THIS BATCH
                val existingAttendance = withContext(Dispatchers.IO) {
                    dao.getAttendanceByBatchAndDate(batchId, today)
                }

                if (existingAttendance.isNotEmpty()) {
                    _uiState.value = AttendanceUiState.Error("Attendance for this batch has already been marked today!")
                    return@launch
                }

                // Save attendance
                withContext(Dispatchers.IO) {
                    students.forEach { student ->
                        val attendance = Attendance(
                            studentId = student.id,
                            date = today,
                            isPresent = attendanceMap[student.id] ?: false
                        )
                        dao.insertAttendance(attendance)
                    }
                }

                _uiState.value = AttendanceUiState.Saved("Attendance saved successfully for ${students.size} students!")
            } catch (e: Exception) {
                _uiState.value = AttendanceUiState.Error(e.message ?: "Failed to save attendance")
            }
        }
    }
}
