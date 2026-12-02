# School Duplication Fix

## Problem Statement

School records were being duplicated in the local database every time a sync operation occurred.

## Root Cause Analysis

### The Issue

In `SyncManager.kt` lines 252-260, the school sync logic was incorrectly comparing IDs:

```kotlin
// ❌ BROKEN CODE:
syncResponse.data.schools.forEach { schoolApi ->
    val existing = schoolApi.id?.let { dao.getSchoolById(it) }  // WRONG!
    if (existing != null) {
        dao.updateSchool(schoolApi.toRoomModel())
    } else {
        dao.insertSchool(schoolApi.toRoomModel())  // Always inserted!
    }
}
```

### Why It Failed

1. **`schoolApi.id`** = Backend PostgreSQL database ID (e.g., 5, 10, 15)
2. **`dao.getSchoolById(it)`** = Searches for local Room database ID (auto-generated: 1, 2, 3...)
3. **Backend ID ≠ Local ID** → Query always returns `null` → Always inserts new record

### Example Duplication Flow

```
Initial State:
  Backend: School(id=5, name="ABC School", pincode="123456")
  Local:   School(id=1, name="ABC School", pincode="123456")  [local auto-gen ID]

First Sync:
  ├─ getSchoolById(5) searches WHERE id = 5
  ├─ Local only has id=1, not id=5
  ├─ Returns null (not found)
  └─ INSERT → Now local has BOTH id=1 AND id=2 with same data ❌

Second Sync:
  ├─ getSchoolById(5) searches WHERE id = 5
  ├─ Still no match (local has id=1, id=2)
  └─ INSERT → Now local has id=1, id=2, AND id=3 ❌

Result: Infinite duplicates on every sync!
```

### Why Other Entities Didn't Duplicate

Other entities (Students, Teachers, Batches, Expenses) had proper implementation:

```kotlin
// ✅ CORRECT: Uses serverId field
var localTeacher = serverTeacher.id?.let { dao.getTeacherByServerId(it) }

// ✅ CORRECT: Fallback to unique fields
if (localTeacher == null) {
    localTeacher = dao.getTeacherByNameAndContact(
        serverTeacher.name,
        serverTeacher.contactNumber
    )
}
```

## Solution Implemented

### 1. Updated School Entity

Added `serverId` and `syncPending` fields to track backend ID separately:

**File:** `School.kt`

```kotlin
@Entity(tableName = "schools")
data class School(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,  // Local Room ID
    val serverId: Int? = null,                          // ✅ Backend DB ID (NEW)
    val schoolName: String,
    val address: String,
    val pincode: String,
    val syncPending: Boolean = true,                     // ✅ Sync flag (NEW)
    val isDeleted: Boolean = false,
    val deletedAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)
```

### 2. Added DAO Queries

**File:** `AppDao.kt`

```kotlin
// Find by server ID (primary lookup)
@Query("SELECT * FROM schools WHERE serverId = :serverId LIMIT 1")
suspend fun getSchoolByServerId(serverId: Int): School?

// Find by unique fields (fallback)
@Query("SELECT * FROM schools WHERE schoolName = :schoolName AND pincode = :pincode LIMIT 1")
suspend fun getSchoolByNameAndPincode(schoolName: String, pincode: String): School?

// Get pending records for push sync
@Query("SELECT * FROM schools WHERE syncPending = 1 AND isDeleted = 0")
suspend fun getPendingSchools(): List<School>
```

### 3. Implemented Two-Way Sync Method

**File:** `SyncManager.kt`

```kotlin
private suspend fun syncSchool(serverSchool: SchoolApi) {
    // 1. Try to find by serverId first (most reliable)
    var localSchool = serverSchool.id?.let { dao.getSchoolByServerId(it) }
    
    // 2. Fallback: find by unique fields (school name + pincode)
    if (localSchool == null) {
        localSchool = dao.getSchoolByNameAndPincode(
            serverSchool.schoolName,
            serverSchool.pincode
        )
    }
    
    if (localSchool == null) {
        // New record from server → Insert
        dao.insertSchool(serverSchool.toRoomModel().copy(
            serverId = serverSchool.id,
            syncPending = false
        ))
    } else {
        // Existing record → Update or handle conflict
        if (serverSchool.isDeleted) {
            dao.softDeleteSchool(localSchool.id, serverSchool.deletedAt ?: System.currentTimeMillis())
        } else {
            if (localSchool.syncPending) {
                // Local has pending changes → Keep local, update serverId only
                if (localSchool.serverId == null) {
                    dao.updateSchool(localSchool.copy(serverId = serverSchool.id))
                }
            } else {
                // Accept server changes (server wins)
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
```

### 4. Updated Pull Sync Logic

**File:** `SyncManager.kt` lines 250-256

```kotlin
// ✅ FIXED: Uses proper sync method
syncResponse.data.schools.forEach { schoolApi ->
    syncSchool(schoolApi)  // Proper two-way sync with deduplication
}
```

### 5. Updated Push Sync Logic

**File:** `SyncManager.kt` lines 116-129

```kotlin
// ✅ FIXED: Only push pending schools
val schools = dao.getPendingSchools()  // Not getAllSchools()
if (schools.isNotEmpty()) {
    val response = apiService.pushSchools(BulkSchoolsRequest(schools.map { it.toApiModel(deviceId) }))
    if (response.isSuccessful) {
        // Mark all pushed schools as synced
        schools.forEach { school ->
            dao.updateSchool(school.copy(syncPending = false))
        }
    }
}
```

### 6. Updated Extension Functions

**File:** `SyncManager.kt` bottom section

```kotlin
// Convert Room entity to API model
fun School.toApiModel(deviceId: String) = SchoolApi(
    id = this.serverId ?: this.id,  // Use serverId if available
    schoolName = this.schoolName,
    // ... other fields
)

// Convert API model to Room entity
fun SchoolApi.toRoomModel() = School(
    id = 0,                    // Let Room auto-generate local ID
    serverId = this.id,        // Store server ID separately
    syncPending = false,       // Coming from server, already synced
    // ... other fields
)
```

## How It Works Now

### Sync Flow (Pull from Server)

```
Server sends: School(id=5, name="ABC School", pincode="123456")
        ↓
syncSchool() called
        ↓
1. Look for serverId=5 in local database
        ↓
   Found? → UPDATE existing record
   Not found? ↓
        ↓
2. Look for schoolName="ABC School" AND pincode="123456"
        ↓
   Found? → UPDATE existing record + store serverId=5
   Not found? ↓
        ↓
3. INSERT new record with serverId=5
        ↓
✅ No duplicates! Each server record matched or inserted once
```

### Conflict Resolution

| Scenario | Action |
|----------|--------|
| Server has new school | Insert locally with serverId |
| Local has matching school (by name+pincode) | Update local, store serverId |
| Server deleted school | Soft delete local record |
| Local has pending changes | Keep local version, update serverId only |
| Server has updates | Accept server version (server wins) |

## Database Migration Required

**⚠️ IMPORTANT:** Since we added new columns to the School table, you need to:

1. **Option A: Increment database version** (Recommended for production)
   - Update `AppDatabase.kt` version number
   - Create proper migration
   - Preserves existing data

2. **Option B: Clear app data** (OK for development)
   - Uninstall and reinstall app
   - OR: Settings → Apps → P4 Mindset Tutorials → Storage → Clear Data
   - All local data will be lost (resync from server)

### Migration Example

```kotlin
// In AppDatabase.kt
@Database(
    entities = [...],
    version = 4,  // Increment version
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {
    companion object {
        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(database: SupportSQLiteDatabase) {
                // Add new columns with default values
                database.execSQL("ALTER TABLE schools ADD COLUMN serverId INTEGER")
                database.execSQL("ALTER TABLE schools ADD COLUMN syncPending INTEGER NOT NULL DEFAULT 1")
            }
        }
        
        fun getDatabase(context: Context): AppDatabase {
            return Room.databaseBuilder(context, AppDatabase::class.java, "cims_database")
                .addMigrations(MIGRATION_3_4)  // Add migration
                .build()
        }
    }
}
```

## Testing

### Verify Fix Works

1. **Clear existing duplicates:**
   ```sql
   -- In backend database, if duplicates exist
   DELETE FROM schools WHERE id IN (
       SELECT id FROM schools 
       WHERE (school_name, pincode) IN (
           SELECT school_name, pincode 
           FROM schools 
           GROUP BY school_name, pincode 
           HAVING COUNT(*) > 1
       )
       AND id NOT IN (
           SELECT MIN(id) 
           FROM schools 
           GROUP BY school_name, pincode
       )
   );
   ```

2. **Clear Android app data** (Settings → Apps → Clear Data)

3. **Add a school in backend:**
   ```sql
   INSERT INTO schools (school_name, address, pincode) 
   VALUES ('Test School', '123 Main St', '123456');
   ```

4. **Sync in Android app** (Pull to refresh or manual sync)

5. **Verify single record:**
   - Check Schools list shows one record
   - Sync again
   - Should still show one record (no duplication!)

6. **Update in backend:**
   ```sql
   UPDATE schools SET school_name = 'Updated School' WHERE school_name = 'Test School';
   ```

7. **Sync in Android app again**
   - Should show "Updated School"
   - Still only one record

8. **Add same school from Android app**
   - Should detect duplicate (by name+pincode)
   - Should update existing record, not create duplicate

## Files Changed

1. ✅ `School.kt` - Added `serverId` and `syncPending` fields
2. ✅ `AppDao.kt` - Added sync-related queries
3. ✅ `SyncManager.kt` - Implemented proper two-way sync for schools
4. ⚠️ `AppDatabase.kt` - Needs version increment + migration (TODO)

## Benefits

- ✅ **No more duplicates** - Each server school record is matched correctly
- ✅ **Idempotent sync** - Running sync multiple times produces same result
- ✅ **Conflict resolution** - Handles local vs server changes properly
- ✅ **Soft delete support** - Properly syncs deleted schools
- ✅ **Consistent with other entities** - Same pattern as Students, Teachers, etc.

## Related Issues

This same pattern should be verified for:
- ✅ Students - Already correct
- ✅ Teachers - Already correct
- ✅ Batches - Already correct
- ✅ Expenses - Already correct
- ✅ Fee Records - Already correct
- ✅ Schools - **FIXED**
- ⚠️ Attendance - Different pattern (no serverId, uses composite key)

---

**Status:** ✅ Fixed  
**Date:** 2026-04-07  
**Version:** 1.0
