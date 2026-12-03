package com.p4mindset.tutorials

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update

/** SQL for "the academic year currently selected in the app". */
private const val YEAR = "(SELECT COALESCE((SELECT settingValue FROM app_settings WHERE settingKey = 'academic_year'), '2026-2027'))"

@Dao
interface AppDao {
    // Teacher operations
    @Insert
    suspend fun insertTeacher(teacher: Teacher): Long

    @Update
    suspend fun updateTeacher(teacher: Teacher)

    @Query("SELECT * FROM teachers WHERE isDeleted = 0")
    suspend fun getAllTeachers(): List<Teacher>

    @Query("SELECT * FROM teachers WHERE isDeleted = 1")
    suspend fun getDeletedTeachers(): List<Teacher>

    @Query("SELECT * FROM teachers WHERE id = :id")
    suspend fun getTeacherById(id: Int): Teacher?

    @Query("UPDATE teachers SET isDeleted = 1, deletedAt = :timestamp, syncPending = 1 WHERE id = :id")
    suspend fun softDeleteTeacher(id: Int, timestamp: Long)

    @Query("UPDATE teachers SET isDeleted = 0, deletedAt = NULL WHERE id = :id")
    suspend fun restoreTeacher(id: Int)

    // Student operations
    @Insert
    suspend fun insertStudent(student: Student): Long

    @Update
    suspend fun updateStudent(student: Student)

    // REMOVED: @Delete annotation - hard deletes not allowed
    // Use softDeleteStudent() instead to preserve data
    // @Delete
    // suspend fun deleteStudent(student: Student)

    @Query("SELECT * FROM students WHERE isDeleted = 0 AND cancelledAt IS NULL AND academicYear = $YEAR")
    suspend fun getAllStudents(): List<Student>

    @Query("SELECT * FROM students WHERE isDeleted = 0 AND academicYear = $YEAR")
    suspend fun getAllStudentsIncludingCancelled(): List<Student>

    @Query("UPDATE students SET cancelledAt = :ts, cancelReason = :reason, updatedAt = :ts, syncPending = 1 WHERE id = :id")
    suspend fun cancelStudent(id: Int, ts: Long, reason: String)

    @Query("UPDATE students SET cancelledAt = NULL, cancelReason = NULL, updatedAt = :ts, syncPending = 1 WHERE id = :id")
    suspend fun reinstateStudent(id: Int, ts: Long)

    @Query("SELECT * FROM students WHERE isDeleted = 1 AND academicYear = $YEAR")
    suspend fun getDeletedStudents(): List<Student>

    @Query("SELECT * FROM students WHERE batchId = :batchId AND isDeleted = 0 AND cancelledAt IS NULL")
    suspend fun getStudentsByBatch(batchId: Int): List<Student>

    @Query("SELECT COUNT(id) FROM students WHERE academicYear = $YEAR")
    suspend fun getStudentCount(): Int

    @Query("SELECT * FROM students WHERE id = :id")
    suspend fun getStudentById(id: Int): Student?

    @Query("UPDATE students SET isDeleted = 1, deletedAt = :timestamp, deleteReason = :reason, syncPending = 1 WHERE id = :id")
    suspend fun softDeleteStudent(id: Int, timestamp: Long, reason: String?)

    @Query("UPDATE students SET isDeleted = 0, deletedAt = NULL, deleteReason = NULL WHERE id = :id")
    suspend fun restoreStudent(id: Int)

    @Query("SELECT COUNT(*) FROM fee_records WHERE studentId = :studentId AND isDeleted = 0")
    suspend fun countLiveFeeRecords(studentId: Int): Int

    // Batch operations
    @Insert
    suspend fun insertBatch(batch: Batch): Long

    @Update
    suspend fun updateBatch(batch: Batch)

    @Query("SELECT * FROM batches WHERE isDeleted = 0 AND academicYear = $YEAR")
    suspend fun getAllBatches(): List<Batch>

    @Query("SELECT * FROM batches WHERE isDeleted = 1 AND academicYear = $YEAR")
    suspend fun getDeletedBatches(): List<Batch>

    @Query("SELECT * FROM batches WHERE id = :id")
    suspend fun getBatchById(id: Int): Batch?

    @Query("UPDATE batches SET isDeleted = 1, deletedAt = :timestamp, syncPending = 1 WHERE id = :id")
    suspend fun softDeleteBatch(id: Int, timestamp: Long)

    @Query("UPDATE batches SET isDeleted = 0, deletedAt = NULL WHERE id = :id")
    suspend fun restoreBatch(id: Int)

    // Fees operations
    @Insert
    suspend fun insertFeeRecord(feeRecord: FeeRecord)

    @Update
    suspend fun updateFeeRecord(feeRecord: FeeRecord)

    @Query("SELECT * FROM fee_records WHERE studentId = :studentId")
    suspend fun getFeesForStudent(studentId: Int): List<FeeRecord>

    @Query("SELECT f.* FROM fee_records f INNER JOIN students s ON s.id = f.studentId WHERE f.isDeleted = 0 AND s.academicYear = $YEAR")
    suspend fun getAllFeeRecords(): List<FeeRecord>

    @Query("SELECT * FROM fee_records WHERE receiptId = :receiptId")
    suspend fun getFeeRecordByReceiptId(receiptId: String): FeeRecord?

    @Query("SELECT COUNT(id) FROM fee_records")
    suspend fun getFeeRecordCount(): Int

    /**
     * Calculate total paid fees for a student from fee_records table
     * This is the single source of truth for paid fees
     */
    @Query("SELECT COALESCE(SUM(amountPaid), 0.0) FROM fee_records WHERE studentId = :studentId AND isDeleted = 0")
    suspend fun getStudentPaidFees(studentId: Int): Double

    // ---- report helpers ----
    @Query("SELECT COALESCE(SUM(f.amountPaid), 0.0) FROM fee_records f WHERE f.isDeleted = 0 AND f.date BETWEEN :start AND :end")
    suspend fun getCollectedBetween(start: Long, end: Long): Double

    @Query("SELECT COALESCE(SUM(f.amountPaid), 0.0) FROM fee_records f INNER JOIN students s ON s.id = f.studentId WHERE f.isDeleted = 0 AND s.academicYear = :year")
    suspend fun getCollectedForYear(year: String): Double

    @Query("SELECT COALESCE(SUM(amount), 0.0) FROM expenses WHERE isDeleted = 0 AND academicYear = :year")
    suspend fun getExpensesForYear(year: String): Double

    @Query("SELECT COUNT(*) FROM students WHERE isDeleted = 0 AND cancelledAt IS NULL AND academicYear = :year")
    suspend fun getActiveStudentCountForYear(year: String): Int

    @Query("SELECT * FROM students WHERE isDeleted = 0 AND cancelledAt IS NOT NULL AND academicYear = $YEAR ORDER BY cancelledAt DESC")
    suspend fun getCancelledStudents(): List<Student>

    @Query("SELECT COALESCE(SUM(-amountPaid), 0.0) FROM fee_records WHERE studentId = :studentId AND amountPaid < 0 AND isDeleted = 0")
    suspend fun getRefundTotal(studentId: Int): Double

    @Query("SELECT COALESCE(SUM(amountPaid), 0.0) FROM fee_records WHERE studentId = :studentId AND amountPaid > 0 AND isDeleted = 0")
    suspend fun getGrossPaid(studentId: Int): Double

    // Attendance operations
    @Insert
    suspend fun insertAttendance(attendance: Attendance)

    @Query("SELECT * FROM attendance WHERE studentId = :studentId AND isDeleted = 0")
    suspend fun getAttendanceForStudent(studentId: Int): List<Attendance>

    @Query("SELECT a.* FROM attendance a INNER JOIN students s ON s.id = a.studentId WHERE a.date = :date AND a.isDeleted = 0 AND s.academicYear = $YEAR")
    suspend fun getAttendanceForDate(date: Long): List<Attendance>

    @Query("SELECT a.* FROM attendance a INNER JOIN students s ON s.id = a.studentId WHERE a.date BETWEEN :startDate AND :endDate AND a.isDeleted = 0 AND s.academicYear = $YEAR")
    suspend fun getAttendanceBetweenDates(startDate: Long, endDate: Long): List<Attendance>

    @Query("SELECT * FROM attendance WHERE createdAt >= :timestamp AND isDeleted = 0")
    suspend fun getAttendanceSince(timestamp: Long): List<Attendance>

    @Query("SELECT * FROM attendance WHERE studentId = :studentId AND date = :date AND isDeleted = 0 LIMIT 1")
    suspend fun getAttendanceByStudentAndDate(studentId: Int, date: Long): Attendance?

    @Query("""
        SELECT a.* FROM attendance a
        INNER JOIN students s ON a.studentId = s.id
        WHERE s.batchId = :batchId AND a.date = :date AND a.isDeleted = 0
    """)
    suspend fun getAttendanceByBatchAndDate(batchId: Int, date: Long): List<Attendance>

    @Query("""
        SELECT a.* FROM attendance a
        INNER JOIN students s ON a.studentId = s.id
        WHERE s.batchId = :batchId AND a.date BETWEEN :startDate AND :endDate AND a.isDeleted = 0
        ORDER BY a.date DESC
    """)
    suspend fun getAttendanceByBatchBetweenDates(batchId: Int, startDate: Long, endDate: Long): List<Attendance>

    @Update
    suspend fun updateAttendance(attendance: Attendance)

    // Server ids assigned after a push (local id -> server id)
    // ---- stale serverId repair (rows whose serverId no longer exists on the server) ----
    @Query("SELECT id, serverId FROM schools WHERE serverId IS NOT NULL")
    suspend fun schoolIdPairs(): List<IdPair>
    @Query("SELECT id, serverId FROM teachers WHERE serverId IS NOT NULL")
    suspend fun teacherIdPairs(): List<IdPair>
    @Query("SELECT id, serverId FROM batches WHERE serverId IS NOT NULL")
    suspend fun batchIdPairs(): List<IdPair>
    @Query("SELECT id, serverId FROM students WHERE serverId IS NOT NULL")
    suspend fun studentIdPairs(): List<IdPair>
    @Query("SELECT id, serverId FROM fee_records WHERE serverId IS NOT NULL")
    suspend fun feeRecordIdPairs(): List<IdPair>
    @Query("SELECT id, serverId FROM expenses WHERE serverId IS NOT NULL")
    suspend fun expenseIdPairs(): List<IdPair>

    @Query("UPDATE schools SET serverId = NULL, syncPending = 1 WHERE id IN (:ids)")
    suspend fun resetSchoolServerIds(ids: List<Int>)
    @Query("UPDATE teachers SET serverId = NULL, syncPending = 1 WHERE id IN (:ids)")
    suspend fun resetTeacherServerIds(ids: List<Int>)
    @Query("UPDATE batches SET serverId = NULL, syncPending = 1 WHERE id IN (:ids)")
    suspend fun resetBatchServerIds(ids: List<Int>)
    @Query("UPDATE students SET serverId = NULL, syncPending = 1 WHERE id IN (:ids)")
    suspend fun resetStudentServerIds(ids: List<Int>)
    @Query("UPDATE fee_records SET serverId = NULL, syncPending = 1 WHERE id IN (:ids)")
    suspend fun resetFeeRecordServerIds(ids: List<Int>)
    @Query("UPDATE expenses SET serverId = NULL, syncPending = 1 WHERE id IN (:ids)")
    suspend fun resetExpenseServerIds(ids: List<Int>)

    @Query("UPDATE schools SET serverId = :serverId WHERE id = :id")
    suspend fun setSchoolServerId(id: Int, serverId: Int)

    @Query("UPDATE teachers SET serverId = :serverId WHERE id = :id")
    suspend fun setTeacherServerId(id: Int, serverId: Int)

    @Query("UPDATE batches SET serverId = :serverId WHERE id = :id")
    suspend fun setBatchServerId(id: Int, serverId: Int)

    @Query("UPDATE students SET serverId = :serverId WHERE id = :id")
    suspend fun setStudentServerId(id: Int, serverId: Int)

    @Query("UPDATE fee_records SET serverId = :serverId WHERE id = :id")
    suspend fun setFeeRecordServerId(id: Int, serverId: Int)

    @Query("UPDATE expenses SET serverId = :serverId WHERE id = :id")
    suspend fun setExpenseServerId(id: Int, serverId: Int)

    // ---- academic year support ----
    @Query("SELECT settingValue FROM app_settings WHERE settingKey = :key")
    suspend fun getSetting(key: String): String?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putSetting(setting: AppSetting)

    @Query("SELECT * FROM batches WHERE academicYear = :year AND isDeleted = 0 ORDER BY name")
    suspend fun getBatchesForYear(year: String): List<Batch>

    @Query("SELECT * FROM students WHERE rollNumber = :roll AND academicYear = :year LIMIT 1")
    suspend fun getStudentByRollInYear(roll: String, year: String): Student?

    @Query("SELECT * FROM students WHERE personKey = :personKey AND academicYear = :year AND isDeleted = 0 LIMIT 1")
    suspend fun getStudentByPersonInYear(personKey: String, year: String): Student?

    @Query("SELECT * FROM batches WHERE name = :name AND academicYear = :year LIMIT 1")
    suspend fun getBatchByNameInYear(name: String, year: String): Batch?

    /** Expense totals for EVERY academic year (not filtered by the selected one). */
    @Query("SELECT academicYear AS year, COALESCE(SUM(amount), 0.0) AS total, COUNT(*) AS count FROM expenses WHERE isDeleted = 0 GROUP BY academicYear ORDER BY academicYear DESC")
    suspend fun getExpenseTotalsByYear(): List<YearExpenseTotal>

    // Sync helper queries
    @Query("SELECT * FROM students WHERE rollNumber = :rollNumber LIMIT 1")
    suspend fun getStudentByRollNumber(rollNumber: String): Student?

    @Query("SELECT * FROM teachers WHERE name = :name AND contactNumber = :contactNumber LIMIT 1")
    suspend fun getTeacherByNameAndContact(name: String, contactNumber: String): Teacher?

    @Query("SELECT * FROM batches WHERE name = :name LIMIT 1")
    suspend fun getBatchByName(name: String): Batch?

    // Sync queries - find by serverId
    @Query("SELECT * FROM students WHERE serverId = :serverId LIMIT 1")
    suspend fun getStudentByServerId(serverId: Int): Student?

    @Query("SELECT * FROM teachers WHERE serverId = :serverId LIMIT 1")
    suspend fun getTeacherByServerId(serverId: Int): Teacher?

    @Query("SELECT * FROM batches WHERE serverId = :serverId LIMIT 1")
    suspend fun getBatchByServerId(serverId: Int): Batch?

    @Query("SELECT * FROM expenses WHERE serverId = :serverId LIMIT 1")
    suspend fun getExpenseByServerId(serverId: Int): Expense?

    @Query("SELECT * FROM fee_records WHERE serverId = :serverId LIMIT 1")
    suspend fun getFeeRecordByServerId(serverId: Int): FeeRecord?

    // School operations
    @Insert
    suspend fun insertSchool(school: School)

    @Update
    suspend fun updateSchool(school: School)

    @Query("SELECT * FROM schools WHERE isDeleted = 0")
    suspend fun getAllSchools(): List<School>

    @Query("SELECT * FROM schools WHERE isDeleted = 1")
    suspend fun getDeletedSchools(): List<School>

    @Query("SELECT * FROM schools WHERE id = :id")
    suspend fun getSchoolById(id: Int): School?

    @Query("UPDATE schools SET isDeleted = 1, deletedAt = :timestamp, syncPending = 1 WHERE id = :id")
    suspend fun softDeleteSchool(id: Int, timestamp: Long)

    @Query("UPDATE schools SET isDeleted = 0, deletedAt = NULL WHERE id = :id")
    suspend fun restoreSchool(id: Int)

    @Query("SELECT * FROM schools WHERE serverId = :serverId LIMIT 1")
    suspend fun getSchoolByServerId(serverId: Int): School?

    @Query("SELECT * FROM schools WHERE schoolName = :schoolName AND pincode = :pincode LIMIT 1")
    suspend fun getSchoolByNameAndPincode(schoolName: String, pincode: String): School?

    @Query("SELECT * FROM schools WHERE syncPending = 1 AND NOT (isDeleted = 1 AND serverId IS NULL)")
    suspend fun getPendingSchools(): List<School>

    // Expense operations
    @Insert
    suspend fun insertExpense(expense: Expense): Long

    @Update
    suspend fun updateExpense(expense: Expense)

    @Query("SELECT * FROM expenses WHERE isDeleted = 0 AND academicYear = $YEAR ORDER BY expenseDate DESC")
    suspend fun getAllExpenses(): List<Expense>

    @Query("SELECT * FROM expenses WHERE isDeleted = 1 AND academicYear = $YEAR")
    suspend fun getDeletedExpenses(): List<Expense>

    @Query("SELECT * FROM expenses WHERE id = :id")
    suspend fun getExpenseById(id: Int): Expense?

    @Query("SELECT * FROM expenses WHERE expenseDate BETWEEN :startDate AND :endDate AND isDeleted = 0 AND academicYear = $YEAR ORDER BY expenseDate DESC")
    suspend fun getExpensesBetweenDates(startDate: Long, endDate: Long): List<Expense>

    @Query("SELECT * FROM expenses WHERE category = :category AND isDeleted = 0 AND academicYear = $YEAR ORDER BY expenseDate DESC")
    suspend fun getExpensesByCategory(category: String): List<Expense>

    @Query("SELECT SUM(amount) FROM expenses WHERE isDeleted = 0 AND academicYear = $YEAR")
    suspend fun getTotalExpenses(): Double?

    @Query("SELECT SUM(amount) FROM expenses WHERE expenseDate BETWEEN :startDate AND :endDate AND isDeleted = 0 AND academicYear = $YEAR")
    suspend fun getTotalExpensesBetweenDates(startDate: Long, endDate: Long): Double?

    @Query("SELECT SUM(amount) FROM expenses WHERE category = :category AND isDeleted = 0 AND academicYear = $YEAR")
    suspend fun getTotalExpensesByCategory(category: String): Double?

    @Query("UPDATE expenses SET isDeleted = 1, deletedAt = :timestamp, syncPending = 1 WHERE id = :id")
    suspend fun softDeleteExpense(id: Int, timestamp: Long)

    @Query("UPDATE expenses SET isDeleted = 0, deletedAt = NULL WHERE id = :id")
    suspend fun restoreExpense(id: Int)

    @Query("SELECT * FROM expenses WHERE createdAt >= :timestamp")
    suspend fun getExpensesSince(timestamp: Long): List<Expense>

    @Query("SELECT COUNT(*) FROM expenses WHERE isDeleted = 0 AND academicYear = $YEAR")
    suspend fun getExpenseCount(): Int

    // Sync pending queries - fetch only records that need to be synced
    @Query("SELECT * FROM students WHERE syncPending = 1 AND NOT (isDeleted = 1 AND serverId IS NULL)")
    suspend fun getPendingStudents(): List<Student>

    @Query("SELECT * FROM teachers WHERE syncPending = 1 AND NOT (isDeleted = 1 AND serverId IS NULL)")
    suspend fun getPendingTeachers(): List<Teacher>

    @Query("SELECT * FROM batches WHERE syncPending = 1 AND NOT (isDeleted = 1 AND serverId IS NULL)")
    suspend fun getPendingBatches(): List<Batch>

    @Query("SELECT * FROM expenses WHERE syncPending = 1 AND NOT (isDeleted = 1 AND serverId IS NULL)")
    suspend fun getPendingExpenses(): List<Expense>

    @Query("SELECT * FROM fee_records WHERE syncPending = 1 AND NOT (isDeleted = 1 AND serverId IS NULL)")
    suspend fun getPendingFeeRecords(): List<FeeRecord>
}


/** One row of the "expenses by academic year" report. */
data class YearExpenseTotal(val year: String, val total: Double, val count: Int)

/** Local id with the server id it points to. */
data class IdPair(val id: Int, val serverId: Int)
