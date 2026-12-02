# Sync Failure Debugging & Fix Guide

## Issue Description
```
Sync Failed: Downloaded server data, but couldn't upload 2 local changes
Consecutive failures: 18
Status: CRITICAL (5+ consecutive failures)
```

## Root Cause Analysis

### What's Happening
1. ✅ **Pull (Download) Works** - Server data is being downloaded
2. ❌ **Push (Upload) Fails** - 2 local records can't be uploaded
3. 🔁 **Keeps Retrying** - Same 2 records fail repeatedly (18 times)

### Why This Happens

#### Possible Causes:
1. **Invalid Server IDs** - Records have `serverId` that doesn't match format
2. **API Validation Errors** - Server rejects data (missing fields, wrong format)
3. **Network Timeouts** - Request times out mid-upload
4. **Server 500 Errors** - Backend crashes processing specific records
5. **Duplicate Keys** - Server thinks record already exists

---

## Debugging Steps

### Step 1: Enable Detailed Logging

Add this to `SyncManager.kt` in `pushLocalChanges()`:

```kotlin
private suspend fun pushLocalChanges(): Boolean {
    val deviceId = getDeviceId()
    var allSuccess = true
    val failures = mutableListOf<String>()  // ADD THIS

    try {
        // ... existing code ...

        // For each entity type, add detailed error logging:
        val students = dao.getPendingStudents()
        if (students.isNotEmpty()) {
            Log.d(TAG, "Pushing ${students.size} pending students...")
            students.forEach { student ->
                Log.d(TAG, "  - Student ID: ${student.id}, ServerId: ${student.serverId}, RollNo: ${student.rollNumber}")
            }
            
            val response = apiService.pushStudents(BulkStudentsRequest(students.map { it.toApiModel(deviceId) }))
            if (response.isSuccessful) {
                Log.d(TAG, "✅ Students pushed successfully")
                students.forEach { student ->
                    dao.updateStudent(student.copy(syncPending = false))
                }
            } else {
                val errorBody = response.errorBody()?.string() ?: "No error details"
                Log.e(TAG, "❌ Failed to push students: ${response.code()} ${response.message()}")
                Log.e(TAG, "   Error body: $errorBody")
                failures.add("Students: ${response.code()} - $errorBody")
                allSuccess = false
            }
        }

        // ... repeat for other entity types ...

    } catch (e: Exception) {
        e.printStackTrace()
        Log.e(TAG, "Exception in pushLocalChanges: ${e.javaClass.name} - ${e.message}")
        Log.e(TAG, "Stack trace: ${e.stackTraceToString()}")
        return false
    }

    if (!allSuccess) {
        Log.e(TAG, "Push failures summary:")
        failures.forEach { Log.e(TAG, "  - $it") }
    }

    return allSuccess
}
```

### Step 2: Check Pending Records

Run in Android Studio's Database Inspector or add debug code:

```kotlin
// Temporary debug code - add to DashboardActivity
lifecycleScope.launch {
    val db = AppDatabase.getDatabase(this@DashboardActivity)
    val dao = db.appDao()
    
    val pendingStudents = dao.getPendingStudents()
    val pendingTeachers = dao.getPendingTeachers()
    val pendingBatches = dao.getPendingBatches()
    val pendingExpenses = dao.getPendingExpenses()
    val pendingFeeRecords = dao.getPendingFeeRecords()
    
    Log.d("DEBUG_SYNC", "=== PENDING RECORDS ===")
    Log.d("DEBUG_SYNC", "Students: ${pendingStudents.size}")
    pendingStudents.forEach {
        Log.d("DEBUG_SYNC", "  - ID: ${it.id}, ServerId: ${it.serverId}, Roll: ${it.rollNumber}")
    }
    
    Log.d("DEBUG_SYNC", "Teachers: ${pendingTeachers.size}")
    Log.d("DEBUG_SYNC", "Batches: ${pendingBatches.size}")
    Log.d("DEBUG_SYNC", "Expenses: ${pendingExpenses.size}")
    Log.d("DEBUG_SYNC", "FeeRecords: ${pendingFeeRecords.size}")
}
```

### Step 3: Check API Response Format

The server might be rejecting records due to:

1. **Server ID Format**
   - Check if `serverId` is null when it should have a value
   - Check if local `id` is being sent when `serverId` is null

2. **Missing Required Fields**
   - Server might require fields that are optional in Room
   - Check API documentation for required fields

3. **Foreign Key Issues**
   - Student references invalid `batchId`
   - Batch references invalid `teacherId`
   - FeeRecord references invalid `studentId`

---

## Quick Fixes

### Fix 1: Reset Sync Pending Flags (Emergency)

If 2 records are stuck in infinite retry loop:

```kotlin
// Add to DashboardActivity - temporary debug button
btnResetSync.setOnClickListener {
    lifecycleScope.launch {
        val db = AppDatabase.getDatabase(this@DashboardActivity)
        val dao = db.appDao()
        
        // Option 1: Reset ALL pending flags (nuclear option)
        dao.getAllStudents().forEach {
            if (it.syncPending) {
                dao.updateStudent(it.copy(syncPending = false))
                Log.d("SYNC_RESET", "Reset student ${it.rollNumber}")
            }
        }
        
        // Repeat for other entities...
        
        ToastHelper.success(this@DashboardActivity, "Sync flags reset")
    }
}
```

### Fix 2: Add Retry Logic with Exponential Backoff

Modify `SyncManager.kt`:

```kotlin
private var retryAttempts = mutableMapOf<String, Int>()
private val MAX_RETRIES_PER_RECORD = 5

private suspend fun pushEntityWithRetry(
    entityType: String,
    entityId: Int,
    pushAction: suspend () -> Response<*>
): Boolean {
    val key = "$entityType-$entityId"
    val attempts = retryAttempts[key] ?: 0
    
    if (attempts >= MAX_RETRIES_PER_RECORD) {
        Log.e(TAG, "Max retries reached for $key - skipping")
        retryAttempts.remove(key)
        return false // Skip this record
    }
    
    return try {
        val response = pushAction()
        if (response.isSuccessful) {
            retryAttempts.remove(key)
            true
        } else {
            retryAttempts[key] = attempts + 1
            Log.e(TAG, "Retry ${attempts + 1}/$MAX_RETRIES_PER_RECORD for $key")
            false
        }
    } catch (e: Exception) {
        retryAttempts[key] = attempts + 1
        false
    }
}
```

### Fix 3: Add Manual Conflict Resolution UI

Create a debug screen to view and fix problematic records:

```kotlin
// ConflictResolutionActivity.kt
@AndroidEntryPoint
class ConflictResolutionActivity : AppCompatActivity() {
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        lifecycleScope.launch {
            val dao = AppDatabase.getDatabase(this@ConflictResolutionActivity).appDao()
            
            // Show pending records with options:
            // 1. Force sync (try again)
            // 2. Mark as synced (skip)
            // 3. Delete record (remove)
            // 4. Edit record (fix data)
        }
    }
}
```

---

## Immediate Action Plan

### 1. Check Logcat (Priority 1)
```bash
# On device, run:
adb logcat -d | grep -E "SyncManager|Failed to push|Error pushing" > sync_log.txt

# Look for:
# - HTTP error codes (400, 422, 500, etc.)
# - Error body messages from server
# - Exception stack traces
```

### 2. Inspect Database (Priority 2)
```sql
-- Run in Database Inspector
SELECT * FROM students WHERE syncPending = 1;
SELECT * FROM teachers WHERE syncPending = 1;
SELECT * FROM batches WHERE syncPending = 1;
SELECT * FROM expenses WHERE syncPending = 1;
SELECT * FROM fee_records WHERE syncPending = 1;

-- Check for orphaned foreign keys
SELECT s.* FROM students s 
WHERE s.batchId NOT IN (SELECT id FROM batches WHERE isDeleted = 0)
AND s.syncPending = 1;
```

### 3. Test API Manually (Priority 3)
Use Postman/curl to test pushing the exact JSON:

```bash
curl -X POST https://cims-backend-stgz.onrender.com/api/students/bulk \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer <token>" \
  -d '{
    "students": [{
      "id": 1,
      "rollNumber": "TEST001",
      "name": "Test Student",
      ...
    }]
  }'
```

---

## Common Issues & Solutions

### Issue 1: Server ID Mismatch
**Symptom**: Records have `serverId` that doesn't exist on server

**Solution**:
```kotlin
// Before push, validate serverIds
val student = dao.getStudentById(localId)
if (student.serverId != null) {
    // Verify this serverId exists on server
    val serverRecord = apiService.getStudent(student.serverId)
    if (serverRecord.code() == 404) {
        // Server doesn't know this record - clear serverId
        dao.updateStudent(student.copy(serverId = null))
    }
}
```

### Issue 2: Foreign Key Violations
**Symptom**: Student references deleted batch, or batch references deleted teacher

**Solution**:
```kotlin
// Validate before push
val student = dao.getStudentById(localId)
val batch = dao.getBatchById(student.batchId)
if (batch == null || batch.isDeleted) {
    Log.e(TAG, "Student ${student.rollNumber} references invalid batch ${student.batchId}")
    // Option 1: Set to null
    dao.updateStudent(student.copy(batchId = null))
    // Option 2: Don't sync this record
    dao.updateStudent(student.copy(syncPending = false))
}
```

### Issue 3: Duplicate Roll Numbers
**Symptom**: Server says "Student with this roll number already exists"

**Solution**:
```kotlin
// Check if server already has this roll number
val response = apiService.getStudentByRollNumber(student.rollNumber)
if (response.isSuccessful) {
    val serverStudent = response.body()
    // Update local record with server ID
    dao.updateStudent(student.copy(
        serverId = serverStudent.id,
        syncPending = false
    ))
}
```

### Issue 4: Network Timeout
**Symptom**: Large requests timeout

**Solution**:
```kotlin
// In RetrofitClient.kt, increase timeout
val client = OkHttpClient.Builder()
    .connectTimeout(60, TimeUnit.SECONDS)  // Increase from 30
    .readTimeout(60, TimeUnit.SECONDS)     // Increase from 30
    .writeTimeout(60, TimeUnit.SECONDS)    // Add write timeout
    .build()
```

---

## Prevention Strategies

### 1. Add Validation Before Save
```kotlin
// In StudentRepository.kt
suspend fun saveStudent(student: Student): ResultWrapper<Student> {
    // Validate before saving
    if (student.batchId != null) {
        val batch = dao.getBatchById(student.batchId)
        if (batch == null || batch.isDeleted) {
            return ResultWrapper.Failure("Selected batch is not available")
        }
    }
    
    // Save with validation passed
    dao.insertStudent(student.copy(syncPending = true))
    return ResultWrapper.Success(student)
}
```

### 2. Implement Sync Health Check
```kotlin
// Add to SyncManager
suspend fun diagnoseSync(): SyncDiagnosis {
    val pendingStudents = dao.getPendingStudents()
    val issues = mutableListOf<SyncIssue>()
    
    pendingStudents.forEach { student ->
        // Check foreign keys
        if (student.batchId != null) {
            val batch = dao.getBatchById(student.batchId)
            if (batch == null || batch.isDeleted) {
                issues.add(SyncIssue.InvalidForeignKey(
                    "Student ${student.rollNumber} -> Batch ${student.batchId}"
                ))
            }
        }
        
        // Check server ID format
        if (student.serverId != null && student.serverId <= 0) {
            issues.add(SyncIssue.InvalidServerId(
                "Student ${student.rollNumber} has invalid serverId: ${student.serverId}"
            ))
        }
    }
    
    return SyncDiagnosis(
        totalPending = pendingStudents.size,
        issues = issues,
        isHealthy = issues.isEmpty()
    )
}
```

### 3. Add Sync Status UI
Show users which records are stuck:

```kotlin
// In DashboardActivity
private fun showSyncStatus() {
    lifecycleScope.launch {
        val diagnosis = syncManager.diagnoseSync()
        if (!diagnosis.isHealthy) {
            val message = "Sync issues detected:\n" + 
                diagnosis.issues.joinToString("\n") { "• ${it.description}" }
            
            AlertDialog.Builder(this@DashboardActivity)
                .setTitle("Sync Problems")
                .setMessage(message)
                .setPositiveButton("Fix Automatically") { _, _ ->
                    fixSyncIssues()
                }
                .setNegativeButton("Ignore") { _, _ -> }
                .show()
        }
    }
}
```

---

## Testing the Fix

### 1. Clear Sync State
```kotlin
// Reset to clean state
lifecycleScope.launch {
    val prefs = getSharedPreferences("sync_prefs", MODE_PRIVATE)
    prefs.edit().clear().apply()
    
    val db = AppDatabase.getDatabase(this@DashboardActivity)
    // Mark all as synced
    db.appDao().getAllStudents().forEach {
        db.appDao().updateStudent(it.copy(syncPending = false))
    }
}
```

### 2. Test with Single Record
```kotlin
// Add one test student
val testStudent = Student(
    rollNumber = "TEST_${System.currentTimeMillis()}",
    name = "Test Sync",
    contactNumber = "9999999999",
    totalFees = 1000.0,
    paidFees = 0.0,
    batchId = null,  // No foreign key issues
    syncPending = true
)
dao.insertStudent(testStudent)

// Try sync
syncManager.syncAll()
```

### 3. Monitor Logs
```bash
adb logcat -s SyncManager:* -s SyncHealthMonitor:*
```

---

## Emergency Recovery

If sync is completely broken and app is unusable:

```kotlin
// Add emergency button in debug menu
btnEmergencyReset.setOnClickListener {
    AlertDialog.Builder(this)
        .setTitle("Emergency Sync Reset")
        .setMessage("This will mark all records as synced and clear sync history. Use only if sync is completely broken.")
        .setPositiveButton("Reset") { _, _ ->
            lifecycleScope.launch {
                val db = AppDatabase.getDatabase(this@DashboardActivity)
                val dao = db.appDao()
                
                // Reset all syncPending flags
                dao.getAllStudents().forEach {
                    dao.updateStudent(it.copy(syncPending = false))
                }
                dao.getAllTeachers().forEach {
                    dao.updateTeacher(it.copy(syncPending = false))
                }
                dao.getAllBatches().forEach {
                    dao.updateBatch(it.copy(syncPending = false))
                }
                dao.getAllExpenses().forEach {
                    dao.updateExpense(it.copy(syncPending = false))
                }
                
                // Clear sync history
                getSharedPreferences("sync_prefs", MODE_PRIVATE)
                    .edit()
                    .clear()
                    .apply()
                
                ToastHelper.success(this@DashboardActivity, "Sync reset complete")
            }
        }
        .setNegativeButton("Cancel", null)
        .show()
}
```

---

## Next Steps

1. ✅ **Check logs** to identify which 2 records are failing
2. ✅ **Inspect database** to see their data
3. ✅ **Test API endpoint** manually with that data
4. ✅ **Fix root cause** (validation, foreign keys, server IDs)
5. ✅ **Add prevention** (validation before save)
6. ✅ **Add monitoring** (sync diagnosis UI)

---

**Status**: Debugging in progress  
**Impact**: High (sync completely blocked)  
**Priority**: P0 (Critical)  
**ETA to fix**: 30-60 minutes with proper logs
