package com.p4mindset.tutorials.sync

import android.content.Context
import android.provider.Settings
import android.util.Log
import com.p4mindset.tutorials.*
import com.p4mindset.tutorials.api.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class SyncManager(private val context: Context) {

    companion object {
        private const val TAG = "SyncManager"
    }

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
            // Push only records with syncPending=true to avoid duplicates
            Log.d(TAG, "Starting push of pending records...")

            // Push schools (all schools for now - they don't have syncPending yet)
            val schools = dao.getAllSchools().map { it.toApiModel(deviceId) }
            if (schools.isNotEmpty()) {
                Log.d(TAG, "Pushing ${schools.size} schools...")
                val response = apiService.pushSchools(BulkSchoolsRequest(schools))
                allSuccess = allSuccess && response.isSuccessful
                if (response.isSuccessful) {
                    Log.d(TAG, "Schools pushed successfully")
                }
            }

            // Push teachers (only pending)
            val teachers = dao.getPendingTeachers().map { it.toApiModel(deviceId) }
            if (teachers.isNotEmpty()) {
                Log.d(TAG, "Pushing ${teachers.size} pending teachers...")
                val response = apiService.pushTeachers(BulkTeachersRequest(teachers))
                allSuccess = allSuccess && response.isSuccessful
                if (response.isSuccessful) {
                    Log.d(TAG, "Teachers pushed successfully")
                }
            }

            // Push batches (only pending)
            val batches = dao.getPendingBatches().map { it.toApiModel(deviceId) }
            if (batches.isNotEmpty()) {
                Log.d(TAG, "Pushing ${batches.size} pending batches...")
                val response = apiService.pushBatches(BulkBatchesRequest(batches))
                allSuccess = allSuccess && response.isSuccessful
                if (response.isSuccessful) {
                    Log.d(TAG, "Batches pushed successfully")
                }
            }

            // Push students (only pending)
            val students = dao.getPendingStudents().map { it.toApiModel(deviceId) }
            if (students.isNotEmpty()) {
                Log.d(TAG, "Pushing ${students.size} pending students...")
                val response = apiService.pushStudents(BulkStudentsRequest(students))
                allSuccess = allSuccess && response.isSuccessful
                if (response.isSuccessful) {
                    Log.d(TAG, "Students pushed successfully")
                }
            }

            // Push fee records (only pending)
            val feeRecords = dao.getPendingFeeRecords().map { it.toApiModel(deviceId) }
            if (feeRecords.isNotEmpty()) {
                Log.d(TAG, "Pushing ${feeRecords.size} pending fee records...")
                val response = apiService.pushFeeRecords(BulkFeeRecordsRequest(feeRecords))
                allSuccess = allSuccess && response.isSuccessful
                if (response.isSuccessful) {
                    Log.d(TAG, "Fee records pushed successfully")
                }
            }

            // Push attendance (last 30 days only to avoid too much data)
            val thirtyDaysAgo = System.currentTimeMillis() - (30L * 24 * 60 * 60 * 1000)
            val attendance = dao.getAttendanceSince(thirtyDaysAgo).map { it.toApiModel(deviceId) }
            if (attendance.isNotEmpty()) {
                Log.d(TAG, "Pushing ${attendance.size} attendance records...")
                val response = apiService.pushAttendance(BulkAttendanceRequest(attendance))
                allSuccess = allSuccess && response.isSuccessful
                if (response.isSuccessful) {
                    Log.d(TAG, "Attendance pushed successfully")
                }
            }

            // Push expenses (only pending)
            val expenses = dao.getPendingExpenses()
            if (expenses.isNotEmpty()) {
                Log.d(TAG, "Pushing ${expenses.size} pending expenses...")
                val response = apiService.pushExpenses(BulkExpensesRequest(expenses.map { it.toApiModel(deviceId) }))
                allSuccess = allSuccess && response.isSuccessful
                if (response.isSuccessful) {
                    Log.d(TAG, "Expenses pushed successfully")
                }
            }

        } catch (e: Exception) {
            e.printStackTrace()
            Log.e(TAG, "Error pushing local changes: ${e.message}")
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

                    // Schools
                    syncResponse.data.schools.forEach { schoolApi ->
                        val existing = schoolApi.id?.let { dao.getSchoolById(it) }
                        if (existing != null) {
                            dao.updateSchool(schoolApi.toRoomModel())
                        } else {
                            dao.insertSchool(schoolApi.toRoomModel())
                        }
                    }

                    // Teachers: Insert or update based on server data
                    Log.d(TAG, "Syncing ${syncResponse.data.teachers.size} teachers from server")
                    syncResponse.data.teachers.forEach { teacherApi ->
                        // Check by unique fields (name + contact) to avoid duplicates
                        val existingByFields = dao.getTeacherByNameAndContact(teacherApi.name, teacherApi.contactNumber)

                        if (existingByFields != null) {
                            // Update existing record with server ID and mark as synced
                            Log.d(TAG, "Updating existing teacher: ${teacherApi.name} (local ID: ${existingByFields.id}, server ID: ${teacherApi.id})")
                            val updated = existingByFields.copy(
                                serverId = teacherApi.id,
                                syncPending = false,
                                updatedAt = teacherApi.updatedAt
                            )
                            dao.updateTeacher(updated)
                        } else {
                            // Insert new teacher from server
                            Log.d(TAG, "Inserting new teacher from server: ${teacherApi.name}")
                            dao.insertTeacher(teacherApi.toRoomModel().copy(
                                serverId = teacherApi.id,
                                syncPending = false
                            ))
                        }
                    }

                    // Batches
                    Log.d(TAG, "Syncing ${syncResponse.data.batches.size} batches from server")
                    syncResponse.data.batches.forEach { batchApi ->
                        // Check by batch name to avoid duplicates
                        val existingByName = dao.getBatchByName(batchApi.name)

                        if (existingByName != null) {
                            // Update existing record with server ID and mark as synced
                            Log.d(TAG, "Updating existing batch: ${batchApi.name} (local ID: ${existingByName.id}, server ID: ${batchApi.id})")
                            val updated = existingByName.copy(
                                serverId = batchApi.id,
                                syncPending = false,
                                updatedAt = batchApi.updatedAt
                            )
                            dao.updateBatch(updated)
                        } else {
                            // Insert new batch from server
                            Log.d(TAG, "Inserting new batch from server: ${batchApi.name}")
                            dao.insertBatch(batchApi.toRoomModel().copy(
                                serverId = batchApi.id,
                                syncPending = false
                            ))
                        }
                    }

                    // Students
                    Log.d(TAG, "Syncing ${syncResponse.data.students.size} students from server")
                    syncResponse.data.students.forEach { studentApi ->
                        val existing = dao.getStudentByRollNumber(studentApi.rollNumber)
                        if (existing != null) {
                            // Update existing record with server ID and mark as synced
                            Log.d(TAG, "Updating existing student: ${studentApi.rollNumber} (local ID: ${existing.id}, server ID: ${studentApi.id})")
                            val updated = existing.copy(
                                serverId = studentApi.id,
                                syncPending = false,
                                updatedAt = studentApi.updatedAt,
                                paidFees = studentApi.paidFees // Update paid fees from server
                            )
                            dao.updateStudent(updated)
                        } else {
                            // Insert new student from server
                            Log.d(TAG, "Inserting new student from server: ${studentApi.rollNumber}")
                            dao.insertStudent(studentApi.toRoomModel().copy(
                                serverId = studentApi.id,
                                syncPending = false
                            ))
                        }
                    }

                    // Fee Records
                    Log.d(TAG, "Syncing ${syncResponse.data.feeRecords.size} fee records from server")
                    syncResponse.data.feeRecords.forEach { feeApi ->
                        val existing = dao.getFeeRecordByReceiptId(feeApi.receiptId)
                        if (existing != null) {
                            // Update existing fee record with server ID and mark as synced
                            Log.d(TAG, "Updating existing fee record: ${feeApi.receiptId} (local ID: ${existing.id}, server ID: ${feeApi.id})")
                            val updated = existing.copy(
                                serverId = feeApi.id,
                                syncPending = false
                            )
                            dao.updateFeeRecord(updated)
                        } else {
                            // Insert new fee record from server
                            Log.d(TAG, "Inserting new fee record from server: ${feeApi.receiptId}")
                            dao.insertFeeRecord(feeApi.toRoomModel().copy(
                                serverId = feeApi.id,
                                syncPending = false
                            ))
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

                    // Expenses
                    Log.d(TAG, "Syncing ${syncResponse.data.expenses.size} expenses from server")
                    syncResponse.data.expenses.forEach { expenseApi ->
                        // Try to find by unique fields (description + amount + date)
                        val allExpenses = dao.getAllExpenses()
                        val existing = allExpenses.find {
                            it.description == expenseApi.description &&
                            it.amount == expenseApi.amount &&
                            it.expenseDate == expenseApi.expenseDate
                        }

                        if (existing != null) {
                            // Update existing record with server ID and mark as synced
                            Log.d(TAG, "Updating existing expense: ${expenseApi.description} (local ID: ${existing.id}, server ID: ${expenseApi.id})")
                            val updated = existing.copy(
                                serverId = expenseApi.id,
                                syncPending = false,
                                updatedAt = expenseApi.updatedAt
                            )
                            dao.updateExpense(updated)
                        } else {
                            // Insert new expense from server
                            Log.d(TAG, "Inserting new expense from server: ${expenseApi.description}")
                            dao.insertExpense(expenseApi.toRoomModel().copy(
                                serverId = expenseApi.id,
                                syncPending = false
                            ))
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
fun School.toApiModel(deviceId: String) = SchoolApi(
    id = this.id,
    schoolName = this.schoolName,
    address = this.address,
    pincode = this.pincode,
    isDeleted = this.isDeleted,
    deletedAt = this.deletedAt,
    createdAt = this.createdAt,
    updatedAt = this.updatedAt,
    deviceId = deviceId
)

fun SchoolApi.toRoomModel() = School(
    id = this.id ?: 0,
    schoolName = this.schoolName,
    address = this.address,
    pincode = this.pincode,
    isDeleted = this.isDeleted,
    deletedAt = this.deletedAt,
    createdAt = this.createdAt,
    updatedAt = this.updatedAt
)

fun Teacher.toApiModel(deviceId: String) = TeacherApi(
    id = this.serverId ?: this.id, // Use serverId if available, otherwise local ID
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
    serverId = this.id,
    name = this.name,
    subject = this.subject,
    contactNumber = this.contactNumber,
    salary = this.salary,
    dateOfJoining = this.dateOfJoining,
    syncPending = false,
    isDeleted = this.isDeleted,
    deletedAt = this.deletedAt,
    createdAt = this.createdAt,
    updatedAt = this.updatedAt
)

fun Batch.toApiModel(deviceId: String) = BatchApi(
    id = this.serverId ?: this.id, // Use serverId if available, otherwise local ID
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
    serverId = this.id,
    name = this.name,
    time = this.time,
    teacherId = this.teacherId,
    syncPending = false,
    isDeleted = this.isDeleted,
    deletedAt = this.deletedAt,
    createdAt = this.createdAt,
    updatedAt = this.updatedAt
)

fun Student.toApiModel(deviceId: String) = StudentApi(
    id = this.serverId ?: this.id, // Use serverId if available, otherwise local ID
    rollNumber = this.rollNumber,
    name = this.name,
    contactNumber = this.contactNumber,
    totalFees = this.totalFees,
    paidFees = this.paidFees,
    batchId = this.batchId,
    paymentMode = this.paymentMode,
    installmentType = this.installmentType,
    referredBy = this.referredBy,
    board = this.board,
    schoolId = this.schoolId,
    isDeleted = this.isDeleted,
    deletedAt = this.deletedAt,
    createdAt = this.createdAt,
    updatedAt = this.updatedAt,
    deviceId = deviceId
)

fun StudentApi.toRoomModel() = Student(
    id = this.id ?: 0,
    serverId = this.id,
    rollNumber = this.rollNumber,
    name = this.name,
    contactNumber = this.contactNumber,
    totalFees = this.totalFees,
    paidFees = this.paidFees,
    batchId = this.batchId,
    paymentMode = this.paymentMode,
    installmentType = this.installmentType,
    referredBy = this.referredBy,
    board = this.board,
    schoolId = this.schoolId,
    syncPending = false,
    isDeleted = this.isDeleted,
    deletedAt = this.deletedAt,
    createdAt = this.createdAt,
    updatedAt = this.updatedAt
)

fun FeeRecord.toApiModel(deviceId: String) = FeeRecordApi(
    id = this.serverId ?: this.id, // Use serverId if available, otherwise local ID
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
    serverId = this.id,
    studentId = this.studentId,
    amountPaid = this.amountPaid,
    paymentMethod = this.paymentMethod,
    date = this.date,
    receiptId = this.receiptId,
    remarks = this.remarks,
    syncPending = false,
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

// Expense mappings
fun Expense.toApiModel(deviceId: String) = ExpenseApi(
    id = this.serverId ?: this.id, // Use serverId if available, otherwise local ID
    category = this.category,
    description = this.description,
    amount = this.amount,
    expenseDate = this.expenseDate,
    paymentMethod = this.paymentMethod,
    vendorName = this.vendorName,
    receiptNumber = this.receiptNumber,
    notes = this.notes,
    isDeleted = this.isDeleted,
    deletedAt = this.deletedAt,
    createdAt = this.createdAt,
    updatedAt = this.updatedAt,
    deviceId = deviceId
)

fun ExpenseApi.toRoomModel() = Expense(
    id = this.id ?: 0,
    serverId = this.id,
    category = this.category,
    description = this.description,
    amount = this.amount,
    expenseDate = this.expenseDate,
    paymentMethod = this.paymentMethod,
    vendorName = this.vendorName,
    receiptNumber = this.receiptNumber,
    notes = this.notes,
    syncPending = false,
    isDeleted = this.isDeleted,
    deletedAt = this.deletedAt,
    createdAt = this.createdAt,
    updatedAt = this.updatedAt
)
