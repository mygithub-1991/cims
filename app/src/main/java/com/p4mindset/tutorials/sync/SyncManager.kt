package com.p4mindset.tutorials.sync

import android.content.Context
import android.provider.Settings
import com.p4mindset.tutorials.*
import com.p4mindset.tutorials.api.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class SyncManager(private val context: Context) {

    private val apiService = RetrofitClient.apiService
    private val db = AppDatabase.getDatabase(context)
    private val dao = db.appDao()

    private fun getDeviceId(): String {
        return Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID)
    }

    suspend fun syncAll(): SyncResult = withContext(Dispatchers.IO) {
        try {
            // 1. Push local changes to server
            val pushResult = pushLocalChanges()

            // 2. Pull server changes to local
            val pullResult = pullServerChanges()

            if (pushResult && pullResult) {
                SyncResult.Success("Sync completed successfully")
            } else {
                SyncResult.Error("Partial sync completed with some errors")
            }
        } catch (e: Exception) {
            e.printStackTrace()
            SyncResult.Error("Sync failed: ${e.message}")
        }
    }

    private suspend fun pushLocalChanges(): Boolean {
        val deviceId = getDeviceId()
        var allSuccess = true

        try {
            // Push teachers
            val teachers = dao.getAllTeachers().map { it.toApiModel(deviceId) }
            if (teachers.isNotEmpty()) {
                val response = apiService.pushTeachers(BulkTeachersRequest(teachers))
                allSuccess = allSuccess && response.isSuccessful
            }

            // Push batches
            val batches = dao.getAllBatches().map { it.toApiModel(deviceId) }
            if (batches.isNotEmpty()) {
                val response = apiService.pushBatches(BulkBatchesRequest(batches))
                allSuccess = allSuccess && response.isSuccessful
            }

            // Push students
            val students = dao.getAllStudents().map { it.toApiModel(deviceId) }
            if (students.isNotEmpty()) {
                val response = apiService.pushStudents(BulkStudentsRequest(students))
                allSuccess = allSuccess && response.isSuccessful
            }

            // Push fee records
            val feeRecords = dao.getAllFeeRecords().map { it.toApiModel(deviceId) }
            if (feeRecords.isNotEmpty()) {
                val response = apiService.pushFeeRecords(BulkFeeRecordsRequest(feeRecords))
                allSuccess = allSuccess && response.isSuccessful
            }

            // Push attendance (last 30 days only to avoid too much data)
            val thirtyDaysAgo = System.currentTimeMillis() - (30L * 24 * 60 * 60 * 1000)
            val attendance = dao.getAttendanceSince(thirtyDaysAgo).map { it.toApiModel(deviceId) }
            if (attendance.isNotEmpty()) {
                val response = apiService.pushAttendance(BulkAttendanceRequest(attendance))
                allSuccess = allSuccess && response.isSuccessful
            }

        } catch (e: Exception) {
            e.printStackTrace()
            return false
        }

        return allSuccess
    }

    private suspend fun pullServerChanges(): Boolean {
        try {
            val deviceId = getDeviceId()
            val lastSync = getLastSyncTimestamp()

            val response = apiService.pullSync(SyncRequest(deviceId, lastSync))

            if (response.isSuccessful) {
                response.body()?.let { syncResponse ->
                    // Update local database with server changes

                    // Teachers: Insert or update based on server data
                    syncResponse.data.teachers.forEach { teacherApi ->
                        val existing = teacherApi.id?.let { dao.getTeacherById(it) }
                        if (existing != null) {
                            // Update existing
                            dao.updateTeacher(teacherApi.toRoomModel())
                        } else {
                            // Insert new (server will assign ID)
                            dao.insertTeacher(teacherApi.toRoomModel())
                        }
                    }

                    // Batches
                    syncResponse.data.batches.forEach { batchApi ->
                        val existing = batchApi.id?.let { dao.getBatchById(it) }
                        if (existing != null) {
                            dao.updateBatch(batchApi.toRoomModel())
                        } else {
                            dao.insertBatch(batchApi.toRoomModel())
                        }
                    }

                    // Students
                    syncResponse.data.students.forEach { studentApi ->
                        val existing = dao.getStudentByRollNumber(studentApi.rollNumber)
                        if (existing != null) {
                            dao.updateStudent(studentApi.toRoomModel())
                        } else {
                            dao.insertStudent(studentApi.toRoomModel())
                        }
                    }

                    // Fee Records - only insert new ones (receipts are immutable)
                    syncResponse.data.feeRecords.forEach { feeApi ->
                        val existing = dao.getFeeRecordByReceiptId(feeApi.receiptId)
                        if (existing == null) {
                            dao.insertFeeRecord(feeApi.toRoomModel())
                        }
                    }

                    // Attendance - avoid duplicates
                    syncResponse.data.attendance.forEach { attendanceApi ->
                        val existing = dao.getAttendanceByStudentAndDate(
                            attendanceApi.studentId,
                            attendanceApi.date
                        )
                        if (existing == null) {
                            dao.insertAttendance(attendanceApi.toRoomModel())
                        }
                    }

                    // Save sync timestamp
                    saveLastSyncTimestamp(syncResponse.serverTimestamp)
                    return true
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }

        return false
    }

    private fun getLastSyncTimestamp(): Long {
        val prefs = context.getSharedPreferences("sync_prefs", Context.MODE_PRIVATE)
        return prefs.getLong("last_sync", 0)
    }

    private fun saveLastSyncTimestamp(timestamp: Long) {
        context.getSharedPreferences("sync_prefs", Context.MODE_PRIVATE)
            .edit()
            .putLong("last_sync", timestamp)
            .apply()
    }

    suspend fun testConnection(): Boolean {
        return try {
            val response = apiService.healthCheck()
            response.isSuccessful
        } catch (e: Exception) {
            false
        }
    }
}

sealed class SyncResult {
    data class Success(val message: String) : SyncResult()
    data class Error(val message: String) : SyncResult()
}

// Extension functions to convert between Room entities and API models
fun Teacher.toApiModel(deviceId: String) = TeacherApi(
    id = this.id,
    name = this.name,
    subject = this.subject,
    contactNumber = this.contactNumber,
    salary = this.salary,
    dateOfJoining = this.dateOfJoining,
    isDeleted = this.isDeleted,
    deletedAt = this.deletedAt,
    createdAt = this.createdAt,
    updatedAt = this.updatedAt,
    deviceId = deviceId
)

fun TeacherApi.toRoomModel() = Teacher(
    id = this.id ?: 0,
    name = this.name,
    subject = this.subject,
    contactNumber = this.contactNumber,
    salary = this.salary,
    dateOfJoining = this.dateOfJoining,
    isDeleted = this.isDeleted,
    deletedAt = this.deletedAt,
    createdAt = this.createdAt,
    updatedAt = this.updatedAt
)

fun Batch.toApiModel(deviceId: String) = BatchApi(
    id = this.id,
    name = this.name,
    time = this.time,
    teacherId = this.teacherId,
    isDeleted = this.isDeleted,
    deletedAt = this.deletedAt,
    createdAt = this.createdAt,
    updatedAt = this.updatedAt,
    deviceId = deviceId
)

fun BatchApi.toRoomModel() = Batch(
    id = this.id ?: 0,
    name = this.name,
    time = this.time,
    teacherId = this.teacherId,
    isDeleted = this.isDeleted,
    deletedAt = this.deletedAt,
    createdAt = this.createdAt,
    updatedAt = this.updatedAt
)

fun Student.toApiModel(deviceId: String) = StudentApi(
    id = this.id,
    rollNumber = this.rollNumber,
    name = this.name,
    contactNumber = this.contactNumber,
    totalFees = this.totalFees,
    paidFees = this.paidFees,
    batchId = this.batchId,
    paymentMode = this.paymentMode,
    installmentType = this.installmentType,
    referredBy = this.referredBy,
    isDeleted = this.isDeleted,
    deletedAt = this.deletedAt,
    createdAt = this.createdAt,
    updatedAt = this.updatedAt,
    deviceId = deviceId
)

fun StudentApi.toRoomModel() = Student(
    id = this.id ?: 0,
    rollNumber = this.rollNumber,
    name = this.name,
    contactNumber = this.contactNumber,
    totalFees = this.totalFees,
    paidFees = this.paidFees,
    batchId = this.batchId,
    paymentMode = this.paymentMode,
    installmentType = this.installmentType,
    referredBy = this.referredBy,
    isDeleted = this.isDeleted,
    deletedAt = this.deletedAt,
    createdAt = this.createdAt,
    updatedAt = this.updatedAt
)

fun FeeRecord.toApiModel(deviceId: String) = FeeRecordApi(
    id = this.id,
    studentId = this.studentId,
    amountPaid = this.amountPaid,
    paymentMethod = this.paymentMethod,
    date = this.date,
    receiptId = this.receiptId,
    remarks = this.remarks,
    createdAt = this.createdAt,
    deviceId = deviceId
)

fun FeeRecordApi.toRoomModel() = FeeRecord(
    id = this.id ?: 0,
    studentId = this.studentId,
    amountPaid = this.amountPaid,
    paymentMethod = this.paymentMethod,
    date = this.date,
    receiptId = this.receiptId,
    remarks = this.remarks,
    isDeleted = false,
    deletedAt = null,
    createdAt = this.createdAt
)

fun Attendance.toApiModel(deviceId: String) = AttendanceApi(
    id = this.id,
    studentId = this.studentId,
    date = this.date,
    isPresent = this.isPresent,
    createdAt = this.createdAt,
    deviceId = deviceId
)

fun AttendanceApi.toRoomModel() = Attendance(
    id = this.id ?: 0,
    studentId = this.studentId,
    date = this.date,
    isPresent = this.isPresent,
    isDeleted = false,
    deletedAt = null,
    createdAt = this.createdAt
)
