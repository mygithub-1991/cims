package com.p4mindset.tutorials.data.repository

import android.content.Context
import com.p4mindset.tutorials.AppDao
import com.p4mindset.tutorials.Student
import com.p4mindset.tutorials.StudentWithFees
import com.p4mindset.tutorials.data.ResultWrapper
import com.p4mindset.tutorials.sync.ApiFirstSaveStrategy
import com.p4mindset.tutorials.sync.ApiFirstSaveStrategy.SaveResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Repository for Student data operations
 *
 * Responsibilities:
 * - Abstract data source (local DB, remote API)
 * - Handle data operations and business logic
 * - Provide clean API to ViewModels
 * - Manage sync strategy
 *
 * Benefits:
 * - Single source of truth for student data
 * - Testable (can mock DAO)
 * - Separation of concerns
 * - Easy to switch data sources
 */
class StudentRepository(
    val dao: AppDao, // Made public for calculating paid fees
    private val context: Context
) {

    /**
     * Get all active students
     */
    suspend fun getAllStudents(): ResultWrapper<List<Student>> = withContext(Dispatchers.IO) {
        try {
            val students = dao.getAllStudents()
            ResultWrapper.Success(students)
        } catch (e: Exception) {
            ResultWrapper.Failure(e)
        }
    }

    /**
     * Get all active students with calculated paid fees
     */
    suspend fun getAllStudentsWithFees(includeCancelled: Boolean = false): ResultWrapper<List<StudentWithFees>> = withContext(Dispatchers.IO) {
        try {
            val students = if (includeCancelled) dao.getAllStudentsIncludingCancelled() else dao.getAllStudents()
            val studentsWithFees = students.map { student ->
                val paidFees = dao.getStudentPaidFees(student.id)
                StudentWithFees(student, paidFees)
            }
            ResultWrapper.Success(studentsWithFees)
        } catch (e: Exception) {
            ResultWrapper.Failure(e)
        }
    }

    /**
     * Get students by batch
     */
    suspend fun getStudentsByBatch(batchId: Int): ResultWrapper<List<Student>> = withContext(Dispatchers.IO) {
        try {
            val students = dao.getStudentsByBatch(batchId)
            ResultWrapper.Success(students)
        } catch (e: Exception) {
            ResultWrapper.Failure(e)
        }
    }

    /**
     * Get student by ID
     */
    suspend fun getStudentById(id: Int): ResultWrapper<Student?> = withContext(Dispatchers.IO) {
        try {
            val student = dao.getStudentById(id)
            ResultWrapper.Success(student)
        } catch (e: Exception) {
            ResultWrapper.Failure(e)
        }
    }

    /**
     * Search students by query
     */
    suspend fun searchStudents(query: String): ResultWrapper<List<Student>> = withContext(Dispatchers.IO) {
        try {
            val allStudents = dao.getAllStudents()
            val filtered = allStudents.filter { student ->
                student.name.contains(query, ignoreCase = true) ||
                student.rollNumber.contains(query, ignoreCase = true) ||
                student.contactNumber.contains(query, ignoreCase = true)
            }
            ResultWrapper.Success(filtered)
        } catch (e: Exception) {
            ResultWrapper.Failure(e)
        }
    }

    /**
     * Save new student with API sync
     */
    suspend fun saveStudent(student: Student): ResultWrapper<SaveResult> = withContext(Dispatchers.IO) {
        try {
            val result = ApiFirstSaveStrategy.saveStudent(context, student)
            ResultWrapper.Success(result)
        } catch (e: Exception) {
            ResultWrapper.Failure(e)
        }
    }

    /**
     * Update existing student
     */
    suspend fun updateStudent(student: Student): ResultWrapper<Unit> = withContext(Dispatchers.IO) {
        try {
            dao.updateStudent(student.copy(
                updatedAt = System.currentTimeMillis(),
                syncPending = true
            ))
            ResultWrapper.Success(Unit)
        } catch (e: Exception) {
            ResultWrapper.Failure(e)
        }
    }

    /**
     * Soft delete student
     */
    suspend fun deleteStudent(id: Int, reason: String): ResultWrapper<Unit> = withContext(Dispatchers.IO) {
        try {
            if (reason.isBlank()) return@withContext ResultWrapper.Failure(IllegalArgumentException("A reason is required"))
            val fees = dao.countLiveFeeRecords(id)
            if (fees > 0) return@withContext ResultWrapper.Failure(
                IllegalStateException("Cannot delete: student has $fees fee record(s). Delete those first.")
            )
            dao.softDeleteStudent(id, System.currentTimeMillis(), reason.trim())
            ResultWrapper.Success(Unit)
        } catch (e: Exception) {
            ResultWrapper.Failure(e)
        }
    }

    /**
     * Cancel an admission. Fees paid are kept (non-refundable); a refund is an approved exception
     * recorded as a separate negative fee entry (RF-...).
     */
    suspend fun cancelAdmission(
        student: com.p4mindset.tutorials.Student, reason: String, refund: Double,
        mode: String, refundReason: String, reference: String
    ): ResultWrapper<Unit> = withContext(Dispatchers.IO) {
        try {
            val paid = dao.getStudentPaidFees(student.id)
            when {
                student.cancelledAt != null -> return@withContext ResultWrapper.Failure(IllegalStateException("Admission is already cancelled"))
                reason.isBlank() -> return@withContext ResultWrapper.Failure(IllegalArgumentException("A reason is required"))
                refund < 0 -> return@withContext ResultWrapper.Failure(IllegalArgumentException("Refund cannot be negative"))
                refund > paid + 0.005 -> return@withContext ResultWrapper.Failure(IllegalArgumentException("Refund cannot exceed the amount paid (" + String.format(java.util.Locale.US, "%.2f", paid) + ")"))
                refund > 0 && refundReason.isBlank() -> return@withContext ResultWrapper.Failure(IllegalArgumentException("Enter why the refund is being given"))
            }
            val now = System.currentTimeMillis()
            if (refund > 0) {
                val note = "Refund on cancellation: " + refundReason.trim() + (if (reference.isNotBlank()) " (ref " + reference.trim() + ")" else "")
                dao.insertFeeRecord(
                    com.p4mindset.tutorials.FeeRecord(
                        studentId = student.id, amountPaid = -refund, paymentMethod = mode, date = now,
                        receiptId = "RF-" + now, remarks = note
                    )
                )
            }
            dao.cancelStudent(student.id, now, reason.trim())
            ResultWrapper.Success(Unit)
        } catch (e: Exception) {
            ResultWrapper.Failure(e)
        }
    }

    suspend fun reinstateAdmission(id: Int): ResultWrapper<Unit> = withContext(Dispatchers.IO) {
        try {
            dao.reinstateStudent(id, System.currentTimeMillis())
            ResultWrapper.Success(Unit)
        } catch (e: Exception) {
            ResultWrapper.Failure(e)
        }
    }

    /**
     * Restore deleted student
     */
    suspend fun restoreStudent(id: Int): ResultWrapper<Unit> = withContext(Dispatchers.IO) {
        try {
            dao.restoreStudent(id)
            ResultWrapper.Success(Unit)
        } catch (e: Exception) {
            ResultWrapper.Failure(e)
        }
    }

    /**
     * Get deleted students
     */
    suspend fun getDeletedStudents(): ResultWrapper<List<Student>> = withContext(Dispatchers.IO) {
        try {
            val students = dao.getDeletedStudents()
            ResultWrapper.Success(students)
        } catch (e: Exception) {
            ResultWrapper.Failure(e)
        }
    }

    /**
     * Get student count
     */
    suspend fun getStudentCount(): ResultWrapper<Int> = withContext(Dispatchers.IO) {
        try {
            val count = dao.getStudentCount()
            ResultWrapper.Success(count)
        } catch (e: Exception) {
            ResultWrapper.Failure(e)
        }
    }

    /**
     * Generate next roll number
     */
    suspend fun generateRollNumber(): ResultWrapper<String> = withContext(Dispatchers.IO) {
        try {
            val count = dao.getStudentCount()
            val rollNumber = "P4${100 + count}"
            ResultWrapper.Success(rollNumber)
        } catch (e: Exception) {
            ResultWrapper.Failure(e)
        }
    }
}
