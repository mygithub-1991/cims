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
    private val healthMonitor = SyncHealthMonitor(context)

    private fun getDeviceId(): String {
        return Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID)
    }

    suspend fun syncAll(): SyncResult = withContext(Dispatchers.IO) {
        val startTime = System.currentTimeMillis()
        var recordsPulled = 0

        try {
            Log.d(TAG, "═══════════════════════════════════════")
            Log.d(TAG, "Starting sync operation...")
            Log.d(TAG, "═══════════════════════════════════════")

            // Count pending records before push
            val recordsPushed = dao.getPendingStudents().size +
                    dao.getPendingTeachers().size +
                    dao.getPendingBatches().size +
                    dao.getPendingExpenses().size +
                    dao.getPendingFeeRecords().size

            // 1. Push local changes to server
            val pushResult = pushLocalChanges()

            // 2. Pull server changes to local
            val pullResult = pullServerChanges()
            if (pullResult) repairStaleServerIds()

            val duration = System.currentTimeMillis() - startTime

            // Improved user feedback based on actual sync results
            return@withContext when {
                pushResult && pullResult -> {
                    healthMonitor.recordSyncSuccess(recordsPushed, recordsPulled, duration)
                    Log.d(TAG, "✅ Sync completed in ${duration}ms")
                    healthMonitor.logHealthReport()

                    val message = if (recordsPushed > 0) {
                        "Synced $recordsPushed records with server"
                    } else {
                        "Synced with server (no local changes)"
                    }
                    SyncResult.Success(message)
                }

                !pushResult && pullResult -> {
                    // Pull succeeded but push had issues
                    if (recordsPushed == 0) {
                        // No data to push, so pull-only is still success
                        healthMonitor.recordSyncSuccess(0, recordsPulled, duration)
                        Log.d(TAG, "✅ Sync completed (pull-only) in ${duration}ms")
                        SyncResult.Success("Downloaded server data (no local changes)")
                    } else {
                        // Had data to push but failed
                        val errorMsg = "Downloaded server data, but couldn't upload $recordsPushed local changes"
                        healthMonitor.recordSyncFailure(errorMsg)
                        Log.e(TAG, "⚠️ Partial sync: $errorMsg")
                        SyncResult.Error(errorMsg)
                    }
                }

                pushResult && !pullResult -> {
                    val errorMsg = if (recordsPushed > 0) {
                        "Uploaded $recordsPushed records, but couldn't download server data"
                    } else {
                        "Couldn't download server data"
                    }
                    healthMonitor.recordSyncFailure(errorMsg)
                    Log.e(TAG, "⚠️ Partial sync: $errorMsg")
                    SyncResult.Error(errorMsg)
                }

                else -> {
                    val errorMsg = "Sync failed - check your internet connection"
                    healthMonitor.recordSyncFailure(errorMsg)
                    Log.e(TAG, "❌ Sync failed completely after ${duration}ms")
                    SyncResult.Error(errorMsg)
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
            val duration = System.currentTimeMillis() - startTime
            val errorMsg = "Sync failed: ${e.message}"
            healthMonitor.recordSyncFailure(errorMsg)
            Log.e(TAG, "❌ Sync failed after ${duration}ms: ${e.message}")
            SyncResult.Error(errorMsg)
        }
    }

    // ---- local id <-> server id for foreign keys (ids can differ between phone and server) ----
    // null = that parent has no server id yet; the child is held back instead of sending a guessed id
    private suspend fun teacherSid(local: Int) = dao.getTeacherById(local)?.serverId
    private suspend fun batchSid(local: Int) = dao.getBatchById(local)?.serverId
    private suspend fun schoolSid(local: Int) = dao.getSchoolById(local)?.serverId
    private suspend fun studentSid(local: Int) = dao.getStudentById(local)?.serverId
    private suspend fun teacherLocal(sid: Int) = dao.getTeacherByServerId(sid)?.id ?: sid
    private suspend fun batchLocal(sid: Int) = dao.getBatchByServerId(sid)?.id ?: sid
    private suspend fun schoolLocal(sid: Int) = dao.getSchoolByServerId(sid)?.id ?: sid
    private suspend fun studentLocal(sid: Int) = dao.getStudentByServerId(sid)?.id ?: sid

    /** Keys of rows the server reported as failed inside an HTTP 200 reply. */
    private fun failedKeys(body: BulkSyncResponse?, key: String): Set<String> =
        body?.errors?.mapNotNull { it[key] }?.toSet() ?: emptySet()

    private suspend fun pushLocalChanges(): Boolean {
        val deviceId = getDeviceId()
        var allSuccess = true

        try {
            // Push only records with syncPending=true to avoid duplicates
            Log.d(TAG, "Starting push of pending records...")

            // Push schools (only pending)
            val schools = dao.getPendingSchools()
            if (schools.isNotEmpty()) {
                Log.d(TAG, "Pushing ${schools.size} pending schools...")
                val response = apiService.pushSchools(BulkSchoolsRequest(schools.map { it.toApiModel(deviceId) }))
                if (response.isSuccessful) {
                    Log.d(TAG, "✅ Schools pushed successfully - marking as synced")
                    // Mark all pushed schools as synced
                    response.body()?.ids?.forEach { dao.setSchoolServerId(it.clientId, it.id) }
                    val failed = failedKeys(response.body(), "school")
                    if (failed.isNotEmpty()) { Log.e(TAG, "Server rejected schools: $failed"); allSuccess = false }
                    schools.filter { it.schoolName !in failed }.forEach { school ->
                        dao.updateSchool(school.copy(syncPending = false))
                    }
                } else {
                    Log.e(TAG, "❌ Failed to push schools: ${response.code()} ${response.message()}")
                    allSuccess = false
                }
            }

            // Push teachers (only pending)
            val teachers = dao.getPendingTeachers()
            if (teachers.isNotEmpty()) {
                Log.d(TAG, "Pushing ${teachers.size} pending teachers...")
                val response = apiService.pushTeachers(BulkTeachersRequest(teachers.map { it.toApiModel(deviceId) }))
                if (response.isSuccessful) {
                    Log.d(TAG, "✅ Teachers pushed successfully - marking as synced")
                    // Mark all pushed teachers as synced
                    response.body()?.ids?.forEach { dao.setTeacherServerId(it.clientId, it.id) }
                    val failed = failedKeys(response.body(), "teacher")
                    if (failed.isNotEmpty()) { Log.e(TAG, "Server rejected teachers: $failed"); allSuccess = false }
                    teachers.filter { it.name !in failed }.forEach { teacher ->
                        dao.updateTeacher(teacher.copy(syncPending = false))
                    }
                } else {
                    Log.e(TAG, "❌ Failed to push teachers: ${response.code()} ${response.message()}")
                    allSuccess = false
                }
            }

            // Push batches (only pending)
            val batches = dao.getPendingBatches().filter { b ->
                (teacherSid(b.teacherId) != null).also { ok -> if (!ok) { Log.w(TAG, "Holding batch ${b.name}: teacher not synced yet"); allSuccess = false } }
            }
            if (batches.isNotEmpty()) {
                Log.d(TAG, "Pushing ${batches.size} pending batches...")
                val response = apiService.pushBatches(BulkBatchesRequest(batches.map { it.toApiModel(deviceId, teacherSid(it.teacherId)!!) }))
                if (response.isSuccessful) {
                    Log.d(TAG, "✅ Batches pushed successfully - marking as synced")
                    // Mark all pushed batches as synced
                    response.body()?.ids?.forEach { dao.setBatchServerId(it.clientId, it.id) }
                    val failed = failedKeys(response.body(), "batch")
                    if (failed.isNotEmpty()) { Log.e(TAG, "Server rejected batches: $failed"); allSuccess = false }
                    batches.filter { it.name !in failed }.forEach { batch ->
                        dao.updateBatch(batch.copy(syncPending = false))
                    }
                } else {
                    Log.e(TAG, "❌ Failed to push batches: ${response.code()} ${response.message()}")
                    allSuccess = false
                }
            }

            // Push students (only pending)
            // A student whose batch/school has no server id yet is held back, not sent with a guessed id
            val students = dao.getPendingStudents().filter { s ->
                val ok = batchSid(s.batchId) != null && (s.schoolId == null || schoolSid(s.schoolId) != null)
                if (!ok) { Log.w(TAG, "Holding student ${s.rollNumber}: batch/school not synced yet"); allSuccess = false }
                ok
            }
            if (students.isNotEmpty()) {
                Log.d(TAG, "Pushing ${students.size} pending students...")
                // Calculate paid fees for each student before sending to API
                val studentsWithFees = students.map { student ->
                    val paidFees = dao.getStudentPaidFees(student.id)
                    student.toApiModel(deviceId, paidFees, batchSid(student.batchId)!!, student.schoolId?.let { schoolSid(it) })
                }
                val response = apiService.pushStudents(BulkStudentsRequest(studentsWithFees))
                if (response.isSuccessful) {
                    Log.d(TAG, "✅ Students pushed successfully - marking as synced")
                    // Mark all pushed students as synced
                    response.body()?.ids?.forEach { dao.setStudentServerId(it.clientId, it.id) }
                    val failed = failedKeys(response.body(), "student")
                    if (failed.isNotEmpty()) { Log.e(TAG, "Server rejected students: $failed"); allSuccess = false }
                    students.filter { it.rollNumber !in failed }.forEach { student ->
                        dao.updateStudent(student.copy(syncPending = false))
                    }
                } else {
                    Log.e(TAG, "❌ Failed to push students: ${response.code()} ${response.message()}")
                    allSuccess = false
                }
            }

            // Push fee records (only pending)
            val feeRecords = dao.getPendingFeeRecords().filter { f ->
                (studentSid(f.studentId) != null).also { ok -> if (!ok) { Log.w(TAG, "Holding fee ${f.receiptId}: student not synced yet"); allSuccess = false } }
            }
            if (feeRecords.isNotEmpty()) {
                Log.d(TAG, "Pushing ${feeRecords.size} pending fee records...")
                val response = apiService.pushFeeRecords(BulkFeeRecordsRequest(feeRecords.map { it.toApiModel(deviceId, studentSid(it.studentId)!!) }))
                if (response.isSuccessful) {
                    Log.d(TAG, "✅ Fee records pushed successfully - marking as synced")
                    // Mark all pushed fee records as synced
                    response.body()?.ids?.forEach { dao.setFeeRecordServerId(it.clientId, it.id) }
                    val failed = failedKeys(response.body(), "receipt_id")
                    if (failed.isNotEmpty()) { Log.e(TAG, "Server rejected feeRecords: $failed"); allSuccess = false }
                    feeRecords.filter { it.receiptId !in failed }.forEach { feeRecord ->
                        dao.updateFeeRecord(feeRecord.copy(syncPending = false))
                    }
                } else {
                    Log.e(TAG, "❌ Failed to push fee records: ${response.code()} ${response.message()}")
                    allSuccess = false
                }
            }

            // Push attendance created since the last successful attendance push
            // (it used to be only the last 30 days, so longer offline stretches were lost)
            val attPrefs = context.getSharedPreferences("sync_prefs", Context.MODE_PRIVATE)
            val attSince = attPrefs.getLong("attendance_pushed_until", 0L)
            val attNow = System.currentTimeMillis()
            val attAll = dao.getAttendanceSince(attSince)
            val attendance = attAll.filter { studentSid(it.studentId) != null }.map { it.toApiModel(deviceId, studentSid(it.studentId)!!) }
            // rows of a not-yet-synced student are held back: do not move the 'pushed until' mark past them
            val attHeld = attAll.size - attendance.size
            if (attHeld > 0) { Log.w(TAG, "Holding $attHeld attendance rows: student not synced yet"); allSuccess = false }
            if (attendance.isNotEmpty()) {
                Log.d(TAG, "Pushing ${attendance.size} attendance records...")
                val response = apiService.pushAttendance(BulkAttendanceRequest(attendance))
                if (response.isSuccessful && response.body()?.errors.isNullOrEmpty()) {
                    Log.d(TAG, "Attendance pushed successfully")
                    if (attHeld == 0) attPrefs.edit().putLong("attendance_pushed_until", attNow - 60_000L).apply()
                } else {
                    Log.e(TAG, "Failed to push attendance: ${response.code()} ${response.message()}")
                    allSuccess = false
                }
            } else if (attHeld == 0) {
                attPrefs.edit().putLong("attendance_pushed_until", attNow - 60_000L).apply()
            }

            // Push expenses (only pending)
            val expenses = dao.getPendingExpenses()
            if (expenses.isNotEmpty()) {
                Log.d(TAG, "Pushing ${expenses.size} pending expenses...")
                val response = apiService.pushExpenses(BulkExpensesRequest(expenses.map { it.toApiModel(deviceId) }))
                if (response.isSuccessful) {
                    Log.d(TAG, "✅ Expenses pushed successfully - marking as synced")
                    // Mark all pushed expenses as synced
                    response.body()?.ids?.forEach { dao.setExpenseServerId(it.clientId, it.id) }
                    val failed = failedKeys(response.body(), "description")
                    if (failed.isNotEmpty()) { Log.e(TAG, "Server rejected expenses: $failed"); allSuccess = false }
                    expenses.filter { it.description !in failed }.forEach { expense ->
                        dao.updateExpense(expense.copy(syncPending = false))
                    }
                } else {
                    Log.e(TAG, "❌ Failed to push expenses: ${response.code()} ${response.message()}")
                    allSuccess = false
                }
            }

        } catch (e: Exception) {
            e.printStackTrace()
            Log.e(TAG, "Error pushing local changes: ${e.message}")
            return false
        }

        return allSuccess
    }

    /**
     * Rows whose serverId no longer exists on the server (server reloaded / moved, ids renumbered)
     * would push foreign keys that do not exist. Clear those ids and mark the rows pending: the server
     * matches them again by their natural key (roll no + year, receipt id, name) and hands out the right id.
     */
    private suspend fun repairStaleServerIds() {
        try {
            val resp = apiService.getServerIds()
            val ids = resp.body() ?: return
            if (!resp.isSuccessful) return
            suspend fun fix(label: String, rows: List<IdPair>, valid: List<Int>, reset: suspend (List<Int>) -> Unit) {
                val ok = valid.toHashSet()
                val stale = rows.filter { it.serverId !in ok }.map { it.id }
                if (stale.isNotEmpty()) {
                    Log.w(TAG, "Repairing ${stale.size} $label with a stale serverId")
                    stale.chunked(500).forEach { reset(it) }
                }
            }
            fix("schools", dao.schoolIdPairs(), ids.schools) { dao.resetSchoolServerIds(it) }
            fix("teachers", dao.teacherIdPairs(), ids.teachers) { dao.resetTeacherServerIds(it) }
            fix("batches", dao.batchIdPairs(), ids.batches) { dao.resetBatchServerIds(it) }
            fix("students", dao.studentIdPairs(), ids.students) { dao.resetStudentServerIds(it) }
            fix("fee records", dao.feeRecordIdPairs(), ids.feeRecords) { dao.resetFeeRecordServerIds(it) }
            fix("expenses", dao.expenseIdPairs(), ids.expenses) { dao.resetExpenseServerIds(it) }
        } catch (e: Exception) {
            Log.w(TAG, "Stale-id check skipped: ${e.message}")
        }
    }

    private suspend fun pullServerChanges(): Boolean {
        try {
            val deviceId = getDeviceId()
            val lastSync = getLastSyncTimestamp()

            Log.d(TAG, "Pulling server changes (lastSync: $lastSync)...")
            val response = apiService.pullSync(SyncRequest(deviceId, lastSync))

            if (response.isSuccessful) {
                Log.d(TAG, "✅ Successfully received data from server")
                response.body()?.let { syncResponse ->
                    // Update local database with server changes

                    // Schools: Two-way sync with deletion support
                    Log.d(TAG, "Syncing ${syncResponse.data.schools.size} schools from server")
                    syncResponse.data.schools.forEach { schoolApi ->
                        syncSchool(schoolApi)
                    }

                    // Teachers: Two-way sync with deletion support
                    Log.d(TAG, "Syncing ${syncResponse.data.teachers.size} teachers from server")
                    syncResponse.data.teachers.forEach { teacherApi ->
                        syncTeacher(teacherApi)
                    }

                    // Batches: Two-way sync with deletion support
                    Log.d(TAG, "Syncing ${syncResponse.data.batches.size} batches from server")
                    syncResponse.data.batches.forEach { batchApi ->
                        syncBatch(batchApi)
                    }

                    // Students: Two-way sync with deletion support
                    Log.d(TAG, "Syncing ${syncResponse.data.students.size} students from server")
                    syncResponse.data.students.forEach { studentApi ->
                        syncStudent(studentApi)
                    }

                    // Fee Records: Two-way sync with deletion support
                    Log.d(TAG, "Syncing ${syncResponse.data.feeRecords.size} fee records from server")
                    syncResponse.data.feeRecords.forEach { feeApi ->
                        syncFeeRecord(feeApi)
                    }

                    // Attendance - avoid duplicates
                    syncResponse.data.attendance.forEach { attendanceApi ->
                        val studentId = studentLocal(attendanceApi.studentId)
                        val existing = dao.getAttendanceByStudentAndDate(studentId, attendanceApi.date)
                        when {
                            attendanceApi.isDeleted ->
                                existing?.let { dao.updateAttendance(it.copy(isDeleted = true, deletedAt = System.currentTimeMillis())) }
                            existing == null ->
                                dao.insertAttendance(attendanceApi.toRoomModel().copy(id = 0, studentId = studentId))
                            existing.isPresent != attendanceApi.isPresent ->
                                dao.updateAttendance(existing.copy(isPresent = attendanceApi.isPresent))
                        }
                    }

                    // Expenses: Two-way sync with deletion support
                    Log.d(TAG, "Syncing ${syncResponse.data.expenses.size} expenses from server")
                    syncResponse.data.expenses.forEach { expenseApi ->
                        syncExpense(expenseApi)
                    }

                    // Rows permanently deleted on the server (web) -> remove here too
                    applyTombstones(syncResponse.data.tombstones ?: emptyList())

                    // Academic years master list (for the year picker)
                    try {
                        apiService.getAcademicYears().body()?.map { it.label }?.let {
                            com.p4mindset.tutorials.utils.AcademicYear.cacheYears(context, it)
                        }
                    } catch (e: Exception) {
                        Log.w(TAG, "Could not refresh academic years: ${e.message}")
                    }

                    // Save sync timestamp
                    saveLastSyncTimestamp(syncResponse.serverTimestamp)
                    return true
                } ?: run {
                    Log.e(TAG, "❌ Pull failed: Response body is null")
                    return false
                }
            } else {
                Log.e(TAG, "❌ Pull failed: ${response.code()} ${response.message()}")
                Log.e(TAG, "Error body: ${response.errorBody()?.string()}")
                return false
            }
        } catch (e: Exception) {
            e.printStackTrace()
            Log.e(TAG, "❌ Pull exception: ${e.javaClass.simpleName} - ${e.message}")
            return false
        }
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

    /**
     * Force a full sync by resetting lastSyncTimestamp to 0
     * This will fetch all records from server (not just incremental changes)
     * Use when: data corruption, after reinstall, or manual "refresh all" action
     */
    suspend fun forceFullSync(): SyncResult = withContext(Dispatchers.IO) {
        try {
            Log.d(TAG, "Starting FULL sync (resetting lastSyncTimestamp)")

            // Reset last sync timestamp to force full sync
            val originalTimestamp = getLastSyncTimestamp()
            saveLastSyncTimestamp(0)

            // Perform sync with timestamp=0 (fetches everything)
            val result = syncAll()

            // If sync fails, restore original timestamp
            if (result is SyncResult.Error) {
                Log.e(TAG, "Full sync failed, restoring previous timestamp")
                saveLastSyncTimestamp(originalTimestamp)
            }

            result
        } catch (e: Exception) {
            e.printStackTrace()
            SyncResult.Error("Full sync failed: ${e.message}")
        }
    }

    /**
     * Get sync status information for UI display
     */
    fun getSyncInfo(): SyncInfo {
        val lastSync = getLastSyncTimestamp()
        val timeSinceSync = System.currentTimeMillis() - lastSync

        return SyncInfo(
            lastSyncTimestamp = lastSync,
            timeSinceLastSync = timeSinceSync,
            neverSynced = lastSync == 0L
        )
    }

    data class SyncInfo(
        val lastSyncTimestamp: Long,
        val timeSinceLastSync: Long,
        val neverSynced: Boolean
    )

    /**
     * Get sync health status for monitoring
     */
    suspend fun getHealthStatus(): SyncHealthReport {
        return healthMonitor.getHealthReport()
    }

    /**
     * Check if sync health is critical
     */
    fun isSyncHealthCritical(): Boolean {
        return healthMonitor.isCriticalHealth()
    }

    private suspend fun applyTombstones(list: List<Tombstone>) {
        val now = System.currentTimeMillis()
        list.forEach { t ->
            when (t.entity) {
                "students" -> dao.getStudentByServerId(t.entityId)?.let { dao.updateStudent(it.copy(isDeleted = true, deletedAt = now, syncPending = false)) }
                "batches" -> dao.getBatchByServerId(t.entityId)?.let { dao.updateBatch(it.copy(isDeleted = true, deletedAt = now, syncPending = false)) }
                "teachers" -> dao.getTeacherByServerId(t.entityId)?.let { dao.updateTeacher(it.copy(isDeleted = true, deletedAt = now, syncPending = false)) }
                "schools" -> dao.getSchoolByServerId(t.entityId)?.let { dao.updateSchool(it.copy(isDeleted = true, deletedAt = now, syncPending = false)) }
                "expenses" -> dao.getExpenseByServerId(t.entityId)?.let { dao.updateExpense(it.copy(isDeleted = true, deletedAt = now, syncPending = false)) }
                "fee_records" -> dao.getFeeRecordByServerId(t.entityId)?.let { dao.updateFeeRecord(it.copy(isDeleted = true, deletedAt = now, syncPending = false)) }
            }
        }
    }

    /**
     * Two-way sync for Teacher entity with conflict resolution
     */
    private suspend fun syncTeacher(serverTeacher: TeacherApi) {
        // 1. Try to find by serverId first (most reliable)
        var localTeacher = serverTeacher.id?.let { dao.getTeacherByServerId(it) }

        // 2. Fallback: find by unique fields
        if (localTeacher == null) {
            localTeacher = dao.getTeacherByNameAndContact(serverTeacher.name, serverTeacher.contactNumber)
        }

        if (localTeacher == null) {
            // New record from server → Insert
            Log.d(TAG, "Inserting new teacher from server: ${serverTeacher.name}")
            dao.insertTeacher(serverTeacher.toRoomModel().copy(
                id = 0,
                serverId = serverTeacher.id,
                syncPending = false
            ))
        } else {
            // Existing record → Apply two-way sync logic
            if (serverTeacher.isDeleted) {
                // Server deleted this record
                Log.d(TAG, "Server deleted teacher: ${serverTeacher.name}, soft-deleting locally")
                dao.softDeleteTeacher(localTeacher.id, serverTeacher.deletedAt ?: System.currentTimeMillis())
            } else {
                // Server record is active
                if (localTeacher.syncPending) {
                    // Local has pending changes → Keep local, update serverId only
                    Log.d(TAG, "Teacher has local changes, keeping local version: ${serverTeacher.name}")
                    if (localTeacher.serverId == null) {
                        dao.updateTeacher(localTeacher.copy(serverId = serverTeacher.id))
                    }
                } else {
                    // Clean local record → Accept server changes (server wins)
                    Log.d(TAG, "Updating teacher from server: ${serverTeacher.name}")
                    val updated = localTeacher.copy(
                        serverId = serverTeacher.id,
                        name = serverTeacher.name,
                        subject = serverTeacher.subject,
                        contactNumber = serverTeacher.contactNumber,
                        salary = serverTeacher.salary,
                        dateOfJoining = serverTeacher.dateOfJoining,
                        isDeleted = serverTeacher.isDeleted,
                        deletedAt = serverTeacher.deletedAt,
                        updatedAt = serverTeacher.updatedAt,
                        syncPending = false
                    )
                    dao.updateTeacher(updated)
                }
            }
        }
    }

    /**
     * Two-way sync for Batch entity with conflict resolution
     */
    private suspend fun syncBatch(serverBatch: BatchApi) {
        var localBatch = serverBatch.id?.let { dao.getBatchByServerId(it) }

        if (localBatch == null) {
            localBatch = dao.getBatchByNameInYear(serverBatch.name, serverBatch.academicYear ?: com.p4mindset.tutorials.utils.AcademicYear.DEFAULT)
        }

        if (localBatch == null) {
            Log.d(TAG, "Inserting new batch from server: ${serverBatch.name}")
            dao.insertBatch(serverBatch.toRoomModel().copy(
                id = 0,
                teacherId = teacherLocal(serverBatch.teacherId),
                serverId = serverBatch.id,
                syncPending = false
            ))
        } else {
            if (serverBatch.isDeleted) {
                Log.d(TAG, "Server deleted batch: ${serverBatch.name}, soft-deleting locally")
                dao.softDeleteBatch(localBatch.id, serverBatch.deletedAt ?: System.currentTimeMillis())
            } else {
                if (localBatch.syncPending) {
                    Log.d(TAG, "Batch has local changes, keeping local version: ${serverBatch.name}")
                    if (localBatch.serverId == null) {
                        dao.updateBatch(localBatch.copy(serverId = serverBatch.id))
                    }
                } else {
                    Log.d(TAG, "Updating batch from server: ${serverBatch.name}")
                    val updated = localBatch.copy(
                        serverId = serverBatch.id,
                        name = serverBatch.name,
                        time = serverBatch.time,
                        teacherId = teacherLocal(serverBatch.teacherId),
                        academicYear = serverBatch.academicYear ?: localBatch.academicYear,
                        isDeleted = serverBatch.isDeleted,
                        deletedAt = serverBatch.deletedAt,
                        updatedAt = serverBatch.updatedAt,
                        syncPending = false
                    )
                    dao.updateBatch(updated)
                }
            }
        }
    }

    /**
     * Two-way sync for Student entity with conflict resolution
     */
    private suspend fun syncStudent(serverStudent: StudentApi) {
        var localStudent = serverStudent.id?.let { dao.getStudentByServerId(it) }

        if (localStudent == null) {
            localStudent = dao.getStudentByRollInYear(serverStudent.rollNumber, serverStudent.academicYear ?: com.p4mindset.tutorials.utils.AcademicYear.DEFAULT)
        }

        if (localStudent == null) {
            Log.d(TAG, "Inserting new student from server: ${serverStudent.rollNumber}")
            dao.insertStudent(serverStudent.toRoomModel().copy(
                id = 0,
                batchId = batchLocal(serverStudent.batchId),
                schoolId = serverStudent.schoolId?.let { schoolLocal(it) },
                serverId = serverStudent.id,
                syncPending = false
            ))
        } else {
            if (serverStudent.isDeleted) {
                Log.d(TAG, "Server deleted student: ${serverStudent.rollNumber}, soft-deleting locally")
                dao.softDeleteStudent(localStudent.id, serverStudent.deletedAt ?: System.currentTimeMillis(), serverStudent.deleteReason)
            } else {
                if (localStudent.syncPending) {
                    Log.d(TAG, "Student has local changes, keeping local version: ${serverStudent.rollNumber}")
                    if (localStudent.serverId == null) {
                        dao.updateStudent(localStudent.copy(serverId = serverStudent.id))
                    }
                } else {
                    Log.d(TAG, "Updating student from server: ${serverStudent.rollNumber}")
                    val updated = localStudent.copy(
                        serverId = serverStudent.id,
                        name = serverStudent.name,
                        contactNumber = serverStudent.contactNumber,
                        totalFees = serverStudent.totalFees,
                        paidFees = serverStudent.paidFees, // Use server's calculated value (trusted source)
                        batchId = batchLocal(serverStudent.batchId),
                        academicYear = serverStudent.academicYear ?: localStudent.academicYear,
                        personKey = serverStudent.personKey ?: localStudent.personKey,
                        paymentMode = serverStudent.paymentMode,
                        installmentType = serverStudent.installmentType,
                        referredBy = serverStudent.referredBy,
                        board = serverStudent.board,
                        schoolId = serverStudent.schoolId?.let { schoolLocal(it) },
                        isDeleted = serverStudent.isDeleted,
                        deletedAt = serverStudent.deletedAt,
                        deleteReason = serverStudent.deleteReason,
                        cancelledAt = serverStudent.cancelledAt,
                        cancelReason = serverStudent.cancelReason,
                        offerId = serverStudent.offerId,
                        discountAmount = serverStudent.discountAmount,
                        updatedAt = serverStudent.updatedAt,
                        syncPending = false
                    )
                    dao.updateStudent(updated)
                }
            }
        }
    }

    /**
     * Two-way sync for FeeRecord entity with conflict resolution
     */
    private suspend fun syncFeeRecord(serverFeeRecord: FeeRecordApi) {
        var localFeeRecord = serverFeeRecord.id?.let { dao.getFeeRecordByServerId(it) }

        if (localFeeRecord == null) {
            localFeeRecord = dao.getFeeRecordByReceiptId(serverFeeRecord.receiptId)
        }

        if (localFeeRecord == null) {
            Log.d(TAG, "Inserting new fee record from server: ${serverFeeRecord.receiptId}")
            dao.insertFeeRecord(serverFeeRecord.toRoomModel().copy(
                id = 0,
                studentId = studentLocal(serverFeeRecord.studentId),
                serverId = serverFeeRecord.id,
                syncPending = false
            ))
        } else {
            if (serverFeeRecord.isDeleted) {
                Log.d(TAG, "Server deleted fee record: ${serverFeeRecord.receiptId}, soft-deleting locally")
                dao.updateFeeRecord(localFeeRecord.copy(
                    isDeleted = true,
                    deletedAt = serverFeeRecord.deletedAt ?: System.currentTimeMillis(),
                    voidReason = serverFeeRecord.voidReason ?: localFeeRecord.voidReason
                ))
            } else {
                if (localFeeRecord.syncPending) {
                    Log.d(TAG, "Fee record has local changes, keeping local version: ${serverFeeRecord.receiptId}")
                    if (localFeeRecord.serverId == null) {
                        dao.updateFeeRecord(localFeeRecord.copy(serverId = serverFeeRecord.id))
                    }
                } else {
                    Log.d(TAG, "Updating fee record from server: ${serverFeeRecord.receiptId}")
                    dao.updateFeeRecord(localFeeRecord.copy(
                        serverId = serverFeeRecord.id,
                        studentId = studentLocal(serverFeeRecord.studentId),
                        amountPaid = serverFeeRecord.amountPaid,
                        paymentMethod = serverFeeRecord.paymentMethod,
                        date = serverFeeRecord.date,
                        remarks = serverFeeRecord.remarks,
                        isDeleted = serverFeeRecord.isDeleted,
                        deletedAt = serverFeeRecord.deletedAt,
                        voidReason = serverFeeRecord.voidReason,
                        syncPending = false
                    ))
                }
            }
        }
    }

    /**
     * Two-way sync for Expense entity with conflict resolution
     */
    private suspend fun syncExpense(serverExpense: ExpenseApi) {
        var localExpense = serverExpense.id?.let { dao.getExpenseByServerId(it) }

        if (localExpense == null) {
            // Fallback: find by unique fields (less reliable for expenses)
            val allExpenses = dao.getAllExpenses()
            localExpense = allExpenses.find {
                it.description == serverExpense.description &&
                it.amount == serverExpense.amount &&
                it.expenseDate == serverExpense.expenseDate
            }
        }

        if (localExpense == null) {
            Log.d(TAG, "Inserting new expense from server: ${serverExpense.description}")
            dao.insertExpense(serverExpense.toRoomModel().copy(
                id = 0,
                serverId = serverExpense.id,
                syncPending = false
            ))
        } else {
            if (serverExpense.isDeleted) {
                Log.d(TAG, "Server deleted expense: ${serverExpense.description}, soft-deleting locally")
                dao.softDeleteExpense(localExpense.id, serverExpense.deletedAt ?: System.currentTimeMillis())
            } else {
                if (localExpense.syncPending) {
                    Log.d(TAG, "Expense has local changes, keeping local version: ${serverExpense.description}")
                    if (localExpense.serverId == null) {
                        dao.updateExpense(localExpense.copy(serverId = serverExpense.id))
                    }
                } else {
                    Log.d(TAG, "Updating expense from server: ${serverExpense.description}")
                    val updated = localExpense.copy(
                        serverId = serverExpense.id,
                        category = serverExpense.category,
                        description = serverExpense.description,
                        amount = serverExpense.amount,
                        expenseDate = serverExpense.expenseDate,
                        paymentMethod = serverExpense.paymentMethod,
                        vendorName = serverExpense.vendorName,
                        receiptNumber = serverExpense.receiptNumber,
                        notes = serverExpense.notes,
                        isDeleted = serverExpense.isDeleted,
                        deletedAt = serverExpense.deletedAt,
                        updatedAt = serverExpense.updatedAt,
                        syncPending = false
                    )
                    dao.updateExpense(updated)
                }
            }
        }
    }

    /**
     * Two-way sync for School entity with conflict resolution
     */
    private suspend fun syncSchool(serverSchool: SchoolApi) {
        // 1. Try to find by serverId first (most reliable)
        var localSchool = serverSchool.id?.let { dao.getSchoolByServerId(it) }

        // 2. Fallback: find by unique fields (school name + pincode)
        if (localSchool == null) {
            localSchool = dao.getSchoolByNameAndPincode(serverSchool.schoolName, serverSchool.pincode)
        }

        if (localSchool == null) {
            // New record from server → Insert
            Log.d(TAG, "Inserting new school from server: ${serverSchool.schoolName}")
            dao.insertSchool(serverSchool.toRoomModel().copy(
                serverId = serverSchool.id,
                syncPending = false
            ))
        } else {
            // Existing record → Apply two-way sync logic
            if (serverSchool.isDeleted) {
                // Server deleted this record
                Log.d(TAG, "Server deleted school: ${serverSchool.schoolName}, soft-deleting locally")
                dao.softDeleteSchool(localSchool.id, serverSchool.deletedAt ?: System.currentTimeMillis())
            } else {
                // Server record is active
                if (localSchool.syncPending) {
                    // Local has pending changes → Keep local, update serverId only
                    Log.d(TAG, "School has local changes, keeping local version: ${serverSchool.schoolName}")
                    if (localSchool.serverId == null) {
                        dao.updateSchool(localSchool.copy(serverId = serverSchool.id))
                    }
                } else {
                    // Clean local record → Accept server changes (server wins)
                    Log.d(TAG, "Updating school from server: ${serverSchool.schoolName}")
                    val updated = localSchool.copy(
                        serverId = serverSchool.id,
                        schoolName = serverSchool.schoolName,
                        address = serverSchool.address,
                        pincode = serverSchool.pincode,
                        isDeleted = serverSchool.isDeleted,
                        deletedAt = serverSchool.deletedAt,
                        updatedAt = serverSchool.updatedAt,
                        syncPending = false
                    )
                    dao.updateSchool(updated)
                }
            }
        }
    }
}

sealed class SyncResult {
    data class Success(val message: String) : SyncResult()
    data class Error(val message: String) : SyncResult()
}

// Extension functions to convert between Room entities and API models
fun School.toApiModel(deviceId: String) = SchoolApi(
    id = this.serverId,
    clientId = this.id,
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
    id = 0, // Let Room auto-generate local ID
    serverId = this.id, // Store server ID separately
    schoolName = this.schoolName,
    address = this.address,
    pincode = this.pincode,
    syncPending = false, // Coming from server, no need to sync
    isDeleted = this.isDeleted,
    deletedAt = this.deletedAt,
    createdAt = this.createdAt,
    updatedAt = this.updatedAt
)

fun Teacher.toApiModel(deviceId: String) = TeacherApi(
    id = this.serverId,
    clientId = this.id,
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

fun Batch.toApiModel(deviceId: String, teacherServerId: Int) = BatchApi(
    id = this.serverId,
    clientId = this.id,
    name = this.name,
    time = this.time,
    teacherId = teacherServerId,
    academicYear = this.academicYear,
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
    updatedAt = this.updatedAt,
    academicYear = this.academicYear ?: com.p4mindset.tutorials.utils.AcademicYear.DEFAULT
)

fun Student.toApiModel(deviceId: String, paidFees: Double, batchServerId: Int, schoolServerId: Int?) = StudentApi(
    id = this.serverId,
    clientId = this.id,
    rollNumber = this.rollNumber,
    name = this.name,
    contactNumber = this.contactNumber,
    totalFees = this.totalFees,
    paidFees = paidFees, // Calculated from fee_records before calling this function
    batchId = batchServerId,
    academicYear = this.academicYear,
    personKey = this.personKey,
    paymentMode = this.paymentMode,
    installmentType = this.installmentType,
    referredBy = this.referredBy,
    board = this.board,
    schoolId = schoolServerId,
    isDeleted = this.isDeleted,
    deletedAt = this.deletedAt,
    deleteReason = this.deleteReason,
    cancelledAt = this.cancelledAt,
    cancelReason = this.cancelReason,
    offerId = this.offerId,
    discountAmount = this.discountAmount,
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
    paidFees = this.paidFees, // Accept server's calculated value (trusted source)
    batchId = this.batchId,
    paymentMode = this.paymentMode,
    installmentType = this.installmentType,
    referredBy = this.referredBy,
    board = this.board,
    schoolId = this.schoolId,
    syncPending = false,
    isDeleted = this.isDeleted,
    deletedAt = this.deletedAt,
    deleteReason = this.deleteReason,
    cancelledAt = this.cancelledAt,
    cancelReason = this.cancelReason,
    offerId = this.offerId,
    discountAmount = this.discountAmount,
    createdAt = this.createdAt,
    updatedAt = this.updatedAt,
    academicYear = this.academicYear ?: com.p4mindset.tutorials.utils.AcademicYear.DEFAULT,
    personKey = this.personKey ?: java.util.UUID.randomUUID().toString()
)

fun FeeRecord.toApiModel(deviceId: String, studentServerId: Int) = FeeRecordApi(
    id = this.serverId,
    clientId = this.id,
    studentId = studentServerId,
    amountPaid = this.amountPaid,
    paymentMethod = this.paymentMethod,
    date = this.date,
    receiptId = this.receiptId,
    remarks = this.remarks,
    isDeleted = this.isDeleted,
    deletedAt = this.deletedAt,
    voidReason = this.voidReason,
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
    isDeleted = this.isDeleted,
    deletedAt = this.deletedAt,
    voidReason = this.voidReason,
    createdAt = this.createdAt
)

fun Attendance.toApiModel(deviceId: String, studentServerId: Int) = AttendanceApi(
    id = null,
    clientId = this.id,
    studentId = studentServerId,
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
    id = this.serverId, // null until the server assigns one - a local id must never be sent as a server id
    clientId = this.id,
    category = this.category,
    description = this.description,
    amount = this.amount,
    expenseDate = this.expenseDate,
    paymentMethod = this.paymentMethod,
    academicYear = this.academicYear,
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
    updatedAt = this.updatedAt,
    academicYear = this.academicYear ?: com.p4mindset.tutorials.utils.AcademicYear.DEFAULT
)
