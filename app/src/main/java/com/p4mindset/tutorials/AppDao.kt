package com.p4mindset.tutorials

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update

@Dao
interface AppDao {
    // Teacher operations
    @Insert
    suspend fun insertTeacher(teacher: Teacher)

    @Update
    suspend fun updateTeacher(teacher: Teacher)

    @Query("SELECT * FROM teachers WHERE isDeleted = 0")
    suspend fun getAllTeachers(): List<Teacher>

    @Query("SELECT * FROM teachers WHERE isDeleted = 1")
    suspend fun getDeletedTeachers(): List<Teacher>

    @Query("SELECT * FROM teachers WHERE id = :id")
    suspend fun getTeacherById(id: Int): Teacher?

    @Query("UPDATE teachers SET isDeleted = 1, deletedAt = :timestamp WHERE id = :id")
    suspend fun softDeleteTeacher(id: Int, timestamp: Long)

    @Query("UPDATE teachers SET isDeleted = 0, deletedAt = NULL WHERE id = :id")
    suspend fun restoreTeacher(id: Int)

    // Student operations
    @Insert
    suspend fun insertStudent(student: Student)

    @Update
    suspend fun updateStudent(student: Student)

    @Delete
    suspend fun deleteStudent(student: Student)

    @Query("SELECT * FROM students WHERE isDeleted = 0")
    suspend fun getAllStudents(): List<Student>

    @Query("SELECT * FROM students WHERE isDeleted = 1")
    suspend fun getDeletedStudents(): List<Student>

    @Query("SELECT * FROM students WHERE batchId = :batchId AND isDeleted = 0")
    suspend fun getStudentsByBatch(batchId: Int): List<Student>

    @Query("SELECT COUNT(id) FROM students")
    suspend fun getStudentCount(): Int

    @Query("SELECT * FROM students WHERE id = :id")
    suspend fun getStudentById(id: Int): Student?

    @Query("UPDATE students SET isDeleted = 1, deletedAt = :timestamp WHERE id = :id")
    suspend fun softDeleteStudent(id: Int, timestamp: Long)

    @Query("UPDATE students SET isDeleted = 0, deletedAt = NULL WHERE id = :id")
    suspend fun restoreStudent(id: Int)

    // Batch operations
    @Insert
    suspend fun insertBatch(batch: Batch)

    @Update
    suspend fun updateBatch(batch: Batch)

    @Query("SELECT * FROM batches WHERE isDeleted = 0")
    suspend fun getAllBatches(): List<Batch>

    @Query("SELECT * FROM batches WHERE isDeleted = 1")
    suspend fun getDeletedBatches(): List<Batch>

    @Query("SELECT * FROM batches WHERE id = :id")
    suspend fun getBatchById(id: Int): Batch?

    @Query("UPDATE batches SET isDeleted = 1, deletedAt = :timestamp WHERE id = :id")
    suspend fun softDeleteBatch(id: Int, timestamp: Long)

    @Query("UPDATE batches SET isDeleted = 0, deletedAt = NULL WHERE id = :id")
    suspend fun restoreBatch(id: Int)

    // Fees operations
    @Insert
    suspend fun insertFeeRecord(feeRecord: FeeRecord)

    @Query("SELECT * FROM fee_records WHERE studentId = :studentId")
    suspend fun getFeesForStudent(studentId: Int): List<FeeRecord>

    @Query("SELECT * FROM fee_records WHERE isDeleted = 0")
    suspend fun getAllFeeRecords(): List<FeeRecord>

    @Query("SELECT * FROM fee_records WHERE receiptId = :receiptId")
    suspend fun getFeeRecordByReceiptId(receiptId: String): FeeRecord?

    @Query("SELECT COUNT(id) FROM fee_records")
    suspend fun getFeeRecordCount(): Int

    // Attendance operations
    @Insert
    suspend fun insertAttendance(attendance: Attendance)

    @Query("SELECT * FROM attendance WHERE studentId = :studentId")
    suspend fun getAttendanceForStudent(studentId: Int): List<Attendance>

    @Query("SELECT * FROM attendance WHERE date = :date")
    suspend fun getAttendanceForDate(date: Long): List<Attendance>

    @Query("SELECT * FROM attendance WHERE createdAt >= :timestamp")
    suspend fun getAttendanceSince(timestamp: Long): List<Attendance>

    @Query("SELECT * FROM attendance WHERE studentId = :studentId AND date = :date LIMIT 1")
    suspend fun getAttendanceByStudentAndDate(studentId: Int, date: Long): Attendance?

    // Sync helper queries
    @Query("SELECT * FROM students WHERE rollNumber = :rollNumber LIMIT 1")
    suspend fun getStudentByRollNumber(rollNumber: String): Student?
}
