# Two-Way Sync Architecture Design

## Problem Statement

Current sync implementation has critical issues:
1. **One-way sync only**: App pushes changes and pulls new records, but doesn't detect server-side deletions
2. **No deletion sync**: When records are deleted directly in the database (SQL), mobile app still shows them
3. **No conflict resolution**: If same record is modified on server and locally, no strategy to resolve
4. **Inefficient pull**: Always fetches all active records instead of incremental changes

## Current Flow Issues

```
Server DB (SQL Delete)  →  Record marked isDeleted=1, deletedAt=timestamp
                           ↓
Mobile Sync (Pull)      →  Only fetches isDeleted=0 records
                           ↓
Mobile App             →  Still shows deleted record (never removed locally)
```

## Proposed Architecture

### **1. Timestamp-Based Incremental Sync**

**Concept**: Track `lastSyncTimestamp` and only fetch records modified after that time.

**Server API Contract**:
```
GET /api/sync?device_id={id}&last_sync={timestamp}

Response:
{
  "server_timestamp": 1234567890,
  "data": {
    "students": [
      // All students where updatedAt > last_sync OR deletedAt > last_sync
      {"id": 1, "name": "John", "isDeleted": false, "updatedAt": ...},
      {"id": 5, "name": "Jane", "isDeleted": true, "deletedAt": ...}  // DELETED
    ],
    "teachers": [...],
    // ... other entities
  }
}
```

**Key Points**:
- Server returns ALL records (active + deleted) modified since `lastSyncTimestamp`
- `isDeleted=true` records are included so mobile can soft-delete them locally
- Server uses `updatedAt >= lastSyncTimestamp OR deletedAt >= lastSyncTimestamp` filter

### **2. Conflict Resolution Strategy**

**Strategy: Server Wins (Last-Write-Wins with Server Priority)**

```
IF local record has syncPending=true AND server has newer updatedAt:
   → Keep local changes, push to server on next sync
   
IF local record is clean (syncPending=false) AND server has changes:
   → Accept server changes (overwrite local)
   
IF local record is deleted locally AND server has updates:
   → Accept server version (un-delete locally)
   
IF server record is deleted AND local has pending changes:
   → Mark local as deleted, discard pending changes
```

**Rationale**: Server is source of truth (handles web dashboard, other devices, admin actions)

### **3. Sync Matching Strategy**

Match local and server records using:

1. **serverId** (primary) - If local record has serverId, match by serverId
2. **Unique fields** (fallback) - If no serverId, match by:
   - Students: rollNumber
   - Teachers: name + contactNumber
   - Batches: name
   - FeeRecords: receiptId
   - Expenses: description + amount + expenseDate

### **4. Sync Algorithm**

```kotlin
fun syncEntity(serverRecords: List<EntityApi>) {
    serverRecords.forEach { serverRecord ->
        // 1. Find local record
        val localRecord = findLocalByServerIdOrUniqueFields(serverRecord)
        
        if (localRecord == null) {
            // 2a. New record from server → Insert
            insertFromServer(serverRecord)
        } else {
            // 2b. Existing record → Handle updates/deletions
            if (serverRecord.isDeleted) {
                // Server deleted this record
                if (localRecord.syncPending) {
                    // Local has pending changes but server deleted it
                    // → Server wins, soft delete locally
                    softDeleteLocal(localRecord)
                } else {
                    // Normal deletion sync
                    softDeleteLocal(localRecord)
                }
            } else {
                // Server record is active
                if (localRecord.isDeleted && !localRecord.syncPending) {
                    // Locally deleted but server has it active → resurrect
                    updateFromServer(serverRecord, undelete = true)
                } else if (!localRecord.syncPending) {
                    // Clean local record → accept server changes
                    updateFromServer(serverRecord)
                } else {
                    // localRecord.syncPending = true
                    // → Keep local changes, will push on next sync
                    // Only update serverId if missing
                    if (localRecord.serverId == null) {
                        updateServerId(localRecord, serverRecord.id)
                    }
                }
            }
        }
    }
}
```

### **5. Full Sync vs Incremental Sync**

**Incremental Sync** (Normal):
- Fetch records with `updatedAt >= lastSyncTimestamp OR deletedAt >= lastSyncTimestamp`
- Fast, efficient
- Run every 15 minutes

**Full Sync** (Fallback):
- Fetch all active records (ignores lastSyncTimestamp)
- Used when:
  - First time sync (lastSyncTimestamp = 0)
  - After app reinstall
  - After data corruption
  - Manually triggered by user

### **6. Deletion Detection**

**Problem**: If we only sync records modified after lastSync, how do we know a record was deleted on server?

**Solution**: Server must include deleted records in sync response where `deletedAt >= lastSyncTimestamp`

**Server Query Example**:
```sql
-- Students sync query
SELECT * FROM students 
WHERE updated_at >= :lastSync 
   OR deleted_at >= :lastSync
```

This ensures deleted records are included in sync response.

### **7. Orphan Cleanup** (Optional Enhancement)

After sync completes, detect orphaned local records:
- Local records with serverId that weren't in sync response
- Could mean they were hard-deleted on server
- Run cleanup query to mark these as deleted locally

```kotlin
fun cleanupOrphans() {
    // Get all local records with serverId
    val localRecordsWithServerId = dao.getAllStudentsWithServerId()
    
    // Get all serverIds from last sync response
    val syncedServerIds = lastSyncResponse.students.map { it.id }
    
    // Find orphans
    val orphans = localRecordsWithServerId.filter { 
        it.serverId !in syncedServerIds 
    }
    
    // Soft delete orphans
    orphans.forEach { dao.softDeleteStudent(it.id, System.currentTimeMillis()) }
}
```

## Implementation Checklist

- [x] Design architecture
- [ ] Update pullServerChanges() to handle isDeleted=true records
- [ ] Update pullServerChanges() to use serverId for matching
- [ ] Add conflict resolution logic (server-wins strategy)
- [ ] Update toRoomModel() conversions to preserve isDeleted/deletedAt from server
- [ ] Add DAO methods for finding by serverId
- [ ] Test scenarios:
  - [ ] Server-side SQL deletion
  - [ ] Server update vs local pending change
  - [ ] Server deletion vs local pending change
  - [ ] Record deleted locally then updated on server
- [ ] Add full sync fallback mechanism
- [ ] Add sync health check/validation

## Server Requirements

The backend must:
1. Include `isDeleted` and `deletedAt` fields in API responses
2. Filter sync responses by: `updatedAt >= lastSync OR deletedAt >= lastSync`
3. Return deleted records (isDeleted=true) in sync response
4. Accept bulk push with upsert logic (create or update by unique fields)

## Benefits

✅ **True two-way sync**: Server changes reflected on mobile
✅ **Deletion sync**: SQL deletions properly propagated
✅ **Conflict resolution**: Clear strategy for conflicts
✅ **Efficient**: Incremental sync reduces data transfer
✅ **Reliable**: Handles edge cases (offline changes, resurrection, etc.)
✅ **Scalable**: Works with multiple devices and web dashboard
