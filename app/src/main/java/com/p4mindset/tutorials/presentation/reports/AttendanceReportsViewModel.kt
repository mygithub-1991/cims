package com.p4mindset.tutorials.presentation.reports

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.p4mindset.tutorials.AppDao
import com.p4mindset.tutorials.Batch
import com.p4mindset.tutorials.Student
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.*
import javax.inject.Inject

data class AttendanceReportItem(
    val title: String,
    val subtitle: String,
    val details: String
)

data class AttendanceReportData(
    val items: List<AttendanceReportItem>,
    val summary: String
)

sealed class AttendanceReportUiState {
    object Idle : AttendanceReportUiState()
    object Loading : AttendanceReportUiState()
    data class Success(val data: AttendanceReportData) : AttendanceReportUiState()
    data class Error(val message: String) : AttendanceReportUiState()
}

@HiltViewModel
class AttendanceReportsViewModel @Inject constructor(
    private val dao: AppDao
) : ViewModel() {

    private val _uiState = MutableLiveData<AttendanceReportUiState>(AttendanceReportUiState.Idle)
    val uiState: LiveData<AttendanceReportUiState> = _uiState

    private val _batches = MutableLiveData<List<Batch>>()
    val batches: LiveData<List<Batch>> = _batches

    private val _students = MutableLiveData<List<Student>>()
    val students: LiveData<List<Student>> = _students

    fun loadBatches() {
        viewModelScope.launch {
            try {
                val batchesList = withContext(Dispatchers.IO) {
                    dao.getAllBatches()
                }
                _batches.value = batchesList
            } catch (e: Exception) {
                _uiState.value = AttendanceReportUiState.Error("Failed to load batches: ${e.message}")
            }
        }
    }

    fun loadStudents() {
        viewModelScope.launch {
            try {
                val studentsList = withContext(Dispatchers.IO) {
                    dao.getAllStudents()
                }
                _students.value = studentsList
            } catch (e: Exception) {
                _uiState.value = AttendanceReportUiState.Error("Failed to load students: ${e.message}")
            }
        }
    }

    fun loadBatchReport(batchId: Int, startDate: Long, endDate: Long) {
        if (batchId == -1) {
            _uiState.value = AttendanceReportUiState.Error("Please select a batch")
            return
        }

        viewModelScope.launch {
            _uiState.value = AttendanceReportUiState.Loading

            try {
                val data = withContext(Dispatchers.IO) {
                    val attendance = dao.getAttendanceByBatchBetweenDates(batchId, startDate, endDate)
                    val reportData = mutableListOf<AttendanceReportItem>()
                    val dateFormat = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())

                    // Group by date
                    val byDate = attendance.groupBy { it.date }

                    byDate.forEach { (date, records) ->
                        val presentCount = records.count { it.isPresent }
                        val absentCount = records.size - presentCount
                        val percentage = if (records.isNotEmpty()) (presentCount * 100.0 / records.size) else 0.0

                        reportData.add(AttendanceReportItem(
                            title = dateFormat.format(date),
                            subtitle = "Present: $presentCount | Absent: $absentCount | ${String.format("%.1f%%", percentage)}",
                            details = ""
                        ))
                    }

                    // Summary
                    val totalPresent = attendance.count { it.isPresent }
                    val totalRecords = attendance.size
                    val avgPercentage = if (totalRecords > 0) (totalPresent * 100.0 / totalRecords) else 0.0
                    val summary = "Total Records: $totalRecords | Present: $totalPresent | Avg: ${String.format("%.1f%%", avgPercentage)}"

                    AttendanceReportData(reportData, summary)
                }

                _uiState.value = AttendanceReportUiState.Success(data)
            } catch (e: Exception) {
                _uiState.value = AttendanceReportUiState.Error("Failed to load report: ${e.message}")
            }
        }
    }

    fun loadStudentReport(studentId: Int, startDate: Long, endDate: Long) {
        if (studentId == -1) {
            _uiState.value = AttendanceReportUiState.Error("Please select a student")
            return
        }

        viewModelScope.launch {
            _uiState.value = AttendanceReportUiState.Loading

            try {
                val data = withContext(Dispatchers.IO) {
                    val allAttendance = dao.getAttendanceForStudent(studentId)
                    val attendance = allAttendance.filter { it.date >= startDate && it.date <= endDate }
                    val student = dao.getStudentById(studentId)

                    val reportData = mutableListOf<AttendanceReportItem>()
                    val dateFormat = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())

                    attendance.sortedByDescending { it.date }.forEach { record ->
                        reportData.add(AttendanceReportItem(
                            title = dateFormat.format(record.date),
                            subtitle = if (record.isPresent) "Present ✓" else "Absent ✗",
                            details = student?.name ?: ""
                        ))
                    }

                    // Summary
                    val presentCount = attendance.count { it.isPresent }
                    val absentCount = attendance.size - presentCount
                    val percentage = if (attendance.isNotEmpty()) (presentCount * 100.0 / attendance.size) else 0.0
                    val summary = "Total: ${attendance.size} | Present: $presentCount | Absent: $absentCount | ${String.format("%.1f%%", percentage)}"

                    AttendanceReportData(reportData, summary)
                }

                _uiState.value = AttendanceReportUiState.Success(data)
            } catch (e: Exception) {
                _uiState.value = AttendanceReportUiState.Error("Failed to load report: ${e.message}")
            }
        }
    }

    fun loadDateReport(startDate: Long, endDate: Long) {
        viewModelScope.launch {
            _uiState.value = AttendanceReportUiState.Loading

            try {
                val data = withContext(Dispatchers.IO) {
                    val attendance = dao.getAttendanceBetweenDates(startDate, endDate)
                    val reportData = mutableListOf<AttendanceReportItem>()
                    val dateFormat = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())

                    // Group by date
                    val byDate = attendance.groupBy { it.date }

                    byDate.toSortedMap(reverseOrder()).forEach { (date, records) ->
                        val presentCount = records.count { it.isPresent }
                        val absentCount = records.size - presentCount

                        reportData.add(AttendanceReportItem(
                            title = dateFormat.format(date),
                            subtitle = "Total Students: ${records.size}",
                            details = "Present: $presentCount | Absent: $absentCount"
                        ))
                    }

                    // Summary
                    val totalPresent = attendance.count { it.isPresent }
                    val totalRecords = attendance.size
                    val summary = "Total Records: $totalRecords | Present: $totalPresent | Absent: ${totalRecords - totalPresent}"

                    AttendanceReportData(reportData, summary)
                }

                _uiState.value = AttendanceReportUiState.Success(data)
            } catch (e: Exception) {
                _uiState.value = AttendanceReportUiState.Error("Failed to load report: ${e.message}")
            }
        }
    }
}
