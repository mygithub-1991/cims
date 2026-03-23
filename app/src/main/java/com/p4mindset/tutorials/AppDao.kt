package com.p4mindset.tutorials

import androidx.room.*

@Dao
interface AppDao {
    // ===== TEACHER OPERATIONS =====
    @Insert
    suspend fun insertTeacher(teacher: Teacher)

    @Update
    suspend fun updateTeacher(teacher: Teacher)

    @Query("SELECT * FROM teachers WHERE isDeleted = 0")
    suspend fun getAllTeachers(): List<Teacher>

    @Query("SELECT * FROM teachers WHERE id = :teacherId AND isDeleted = 0")
    suspend fun getTeacherById(teacherId: Int): Teacher?

    @Query("UPDATE teachers SET isDeleted = 1, deletedAt = :timestamp WHERE id = :teacherId")
    suspend fun softDeleteTeacher(teacherId: Int, timestamp: Long = System.currentTimeMillis())

    @Query("UPDATE teachers SET isDeleted = 0, deletedAt = NULL WHERE id = :teacherId")
    suspend fun restoreTeacher(teacherId: Int)

    // ===== STUDENT OPERATIONS =====
    @Insert
    suspend fun insertStudent(student: Student)

    @Update
    suspend fun updateStudent(student: Student)

    @Query("SELECT * FROM students WHERE isDeleted = 0")
    suspend fun getAllStudents(): List<Student>

    @Query("SELECT * FROM students WHERE id = :studentId AND isDeleted = 0")
    suspend fun getStudentById(studentId: Int): Student?

    @Query("SELECT * FROM students WHERE batchId = :batchId AND isDeleted = 0")
    suspend fun getStudentsByBatch(batchId: Int): List<Student>

    @Query("UPDATE students SET isDeleted = 1, deletedAt = :timestamp WHERE id = :studentId")
    suspend fun softDeleteStudent(studentId: Int, timestamp: Long = System.currentTimeMillis())

    @Query("UPDATE students SET isDeleted = 0, deletedAt = NULL WHERE id = :studentId")
    suspend fun restoreStudent(studentId: Int)

    // ===== BATCH OPERATIONS =====
    @Insert
    suspend fun insertBatch(batch: Batch)

    @Update
    suspend fun updateBatch(batch: Batch)

    @Query("SELECT * FROM batches WHERE isDeleted = 0")
    suspend fun getAllBatches(): List<Batch>

    @Query("SELECT * FROM batches WHERE id = :batchId AND isDeleted = 0")
    suspend fun getBatchById(batchId: Int): Batch?

    @Query("UPDATE batches SET isDeleted = 1, deletedAt = :timestamp WHERE id = :batchId")
    suspend fun softDeleteBatch(batchId: Int, timestamp: Long = System.currentTimeMillis())

    @Query("UPDATE batches SET isDeleted = 0, deletedAt = NULL WHERE id = :batchId")
    suspend fun restoreBatch(batchId: Int)

    // ===== FEE OPERATIONS =====
    @Insert
    suspend fun insertFeeRecord(feeRecord: FeeRecord)

    @Query("SELECT * FROM fee_records WHERE studentId = :studentId AND isDeleted = 0")
    suspend fun getFeesForStudent(studentId: Int): List<FeeRecord>

    @Query("SELECT * FROM fee_records WHERE isDeleted = 0")
    suspend fun getAllFeeRecords(): List<FeeRecord>

    @Query("UPDATE fee_records SET isDeleted = 1, deletedAt = :timestamp WHERE id = :feeRecordId")
    suspend fun softDeleteFeeRecord(feeRecordId: Int, timestamp: Long = System.currentTimeMillis())

    @Query("UPDATE fee_records SET isDeleted = 0, deletedAt = NULL WHERE id = :feeRecordId")
    suspend fun restoreFeeRecord(feeRecordId: Int)

    // ===== ATTENDANCE OPERATIONS =====
    @Insert
    suspend fun insertAttendance(attendance: Attendance)

    @Query("SELECT * FROM attendance WHERE studentId = :studentId AND isDeleted = 0")
    suspend fun getAttendanceForStudent(studentId: Int): List<Attendance>

    @Query("SELECT * FROM attendance WHERE date = :date AND isDeleted = 0")
    suspend fun getAttendanceForDate(date: Long): List<Attendance>

    @Query("UPDATE attendance SET isDeleted = 1, deletedAt = :timestamp WHERE id = :attendanceId")
    suspend fun softDeleteAttendance(attendanceId: Int, timestamp: Long = System.currentTimeMillis())

    @Query("UPDATE attendance SET isDeleted = 0, deletedAt = NULL WHERE id = :attendanceId")
    suspend fun restoreAttendance(attendanceId: Int)

    // ===== DELETED RECORDS (FOR ADMIN/RECOVERY) =====
    @Query("SELECT * FROM students WHERE isDeleted = 1 ORDER BY deletedAt DESC")
    suspend fun getDeletedStudents(): List<Student>

    @Query("SELECT * FROM teachers WHERE isDeleted = 1 ORDER BY deletedAt DESC")
    suspend fun getDeletedTeachers(): List<Teacher>

    @Query("SELECT * FROM batches WHERE isDeleted = 1 ORDER BY deletedAt DESC")
    suspend fun getDeletedBatches(): List<Batch>
}
