# Comprehensive Sync Test Plan

## Test Environment Setup

### **Prerequisites**
- ✅ Mobile app installed with latest build
- ✅ Backend server running with sync endpoints
- ✅ Database accessible for manual SQL operations
- ✅ Test user account created
- ✅ Internet connection controllable (can toggle on/off)

---

## Test Categories

### **Category 1: Server-Side Deletions**
### **Category 2: Server-Side Updates**
### **Category 3: Offline Mode**
### **Category 4: Conflict Resolution**
### **Category 5: Full Sync**
### **Category 6: Contact Picker**
### **Category 7: Duplicate Prevention**

---

## Category 1: Server-Side Deletions

### **Test 1.1: Delete Student via SQL**

**Objective**: Verify server-side deletions sync to mobile

**Steps**:
1. Open mobile app, note student count (e.g., 10 students)
2. Note a specific student name (e.g., "John Doe", ID=5)
3. On server, run SQL:
   ```sql
   UPDATE students 
   SET is_deleted=1, deleted_at=EXTRACT(EPOCH FROM NOW())*1000, updated_at=EXTRACT(EPOCH FROM NOW())*1000
   WHERE id=5;
   ```
4. On mobile app, navigate to Dashboard
5. Wait for auto-sync (15 minutes) OR tap "Sync with Server" button
6. Navigate to Student List

**Expected Result**:
- ✅ Student "John Doe" no longer appears in list
- ✅ Student count decreased by 1 (now 9 students)
- ✅ No error messages during sync

**Actual Result**: _____________

**Status**: ⬜ Pass ⬜ Fail

---

### **Test 1.2: Delete Teacher via SQL**

**Steps**:
1. Open mobile app, go to Teacher List
2. Note teacher count and select a specific teacher (e.g., "Jane Smith", ID=3)
3. On server, run SQL:
   ```sql
   UPDATE teachers 
   SET is_deleted=1, deleted_at=EXTRACT(EPOCH FROM NOW())*1000, updated_at=EXTRACT(EPOCH FROM NOW())*1000
   WHERE id=3;
   ```
4. On mobile, trigger manual sync
5. Go back to Teacher List

**Expected Result**:
- ✅ Teacher "Jane Smith" removed from list
- ✅ Sync completed successfully

**Actual Result**: _____________

**Status**: ⬜ Pass ⬜ Fail

---

### **Test 1.3: Delete Batch via SQL**

**Steps**:
1. Note batch count in mobile app
2. Select a batch (e.g., "Morning Batch", ID=2)
3. On server:
   ```sql
   UPDATE batches 
   SET is_deleted=1, deleted_at=EXTRACT(EPOCH FROM NOW())*1000
   WHERE id=2;
   ```
4. Sync mobile app
5. Check Batch List

**Expected Result**:
- ✅ Batch removed from list
- ✅ Any students in that batch still visible (FK not cascade)

**Actual Result**: _____________

**Status**: ⬜ Pass ⬜ Fail

---

### **Test 1.4: Delete Expense via SQL**

**Steps**:
1. Open Expenses, note an expense (e.g., "Rent Payment", ID=7)
2. On server:
   ```sql
   UPDATE expenses 
   SET is_deleted=1, deleted_at=EXTRACT(EPOCH FROM NOW())*1000
   WHERE id=7;
   ```
3. Sync and verify expense gone

**Expected Result**:
- ✅ Expense removed from mobile

**Actual Result**: _____________

**Status**: ⬜ Pass ⬜ Fail

---

## Category 2: Server-Side Updates

### **Test 2.1: Update Student Fees on Server**

**Objective**: Verify server changes sync to clean mobile records

**Steps**:
1. On mobile, view student "Alice Brown" (ID=10)
2. Note current `total_fees` (e.g., 5000)
3. On server:
   ```sql
   UPDATE students 
   SET total_fees=7500, updated_at=EXTRACT(EPOCH FROM NOW())*1000
   WHERE id=10;
   ```
4. On mobile, sync
5. View student "Alice Brown" details

**Expected Result**:
- ✅ Fees updated to 7500
- ✅ No duplicate student created

**Actual Result**: _____________

**Status**: ⬜ Pass ⬜ Fail

---

### **Test 2.2: Update Teacher Salary on Server**

**Steps**:
1. View teacher "Bob Wilson" (ID=4), note salary (e.g., 50000)
2. On server:
   ```sql
   UPDATE teachers 
   SET salary=65000
   WHERE id=4;
   ```
3. Sync mobile
4. Verify teacher salary updated to 65000

**Expected Result**:
- ✅ Salary updated correctly

**Actual Result**: _____________

**Status**: ⬜ Pass ⬜ Fail

---

### **Test 2.3: Update Multiple Fields**

**Steps**:
1. On server, update multiple fields of a student:
   ```sql
   UPDATE students 
   SET name='Alice Brown-Smith', contact_number='9999999999', total_fees=8000
   WHERE id=10;
   ```
2. Sync mobile
3. Verify all fields updated

**Expected Result**:
- ✅ All fields (name, contact, fees) updated on mobile

**Actual Result**: _____________

**Status**: ⬜ Pass ⬜ Fail

---

## Category 3: Offline Mode

### **Test 3.1: Add Student Offline**

**Objective**: Verify offline changes sync when internet returns

**Steps**:
1. Disconnect internet (Airplane mode)
2. On mobile, add new student:
   - Name: "Offline Student"
   - Contact: "1111111111"
   - Fees: 5000
   - Batch: Any
3. Verify student appears in local list
4. Try to sync → Should show "No internet" message
5. Reconnect internet
6. Wait for auto-sync OR trigger manual sync
7. Check server database for new student

**Expected Result**:
- ✅ Student saved locally while offline
- ✅ Student appears in list immediately
- ✅ Sync fails gracefully with message
- ✅ After reconnect, student syncs to server
- ✅ Student has serverId assigned after sync
- ✅ syncPending changed to false

**Actual Result**: _____________

**Status**: ⬜ Pass ⬜ Fail

---

### **Test 3.2: Add Teacher Offline**

**Steps**:
1. Airplane mode ON
2. Add teacher:
   - Name: "Offline Teacher"
   - Subject: "Physics"
   - Contact: "2222222222"
   - Salary: 45000
3. Verify locally visible
4. Internet ON
5. Sync and verify on server

**Expected Result**:
- ✅ Teacher syncs successfully

**Actual Result**: _____________

**Status**: ⬜ Pass ⬜ Fail

---

### **Test 3.3: Add Batch Offline**

**Steps**:
1. Offline mode
2. Add batch: "Offline Batch", Time: "10:00 AM", Teacher: Any
3. Verify local save
4. Online mode, sync
5. Verify on server

**Expected Result**:
- ✅ Batch syncs successfully

**Actual Result**: _____________

**Status**: ⬜ Pass ⬜ Fail

---

### **Test 3.4: Add Expense Offline**

**Steps**:
1. Offline mode
2. Add expense: Category: "Utilities", Amount: 5000
3. Online, sync
4. Verify on server

**Expected Result**:
- ✅ Expense syncs successfully

**Actual Result**: _____________

**Status**: ⬜ Pass ⬜ Fail

---

## Category 4: Conflict Resolution

### **Test 4.1: Server Wins on Clean Local**

**Objective**: Verify server changes overwrite clean local records

**Steps**:
1. On mobile, view student "Bob Test" (ID=15), no local changes
2. On server, update:
   ```sql
   UPDATE students SET total_fees=9999 WHERE id=15;
   ```
3. On mobile, sync
4. Verify fees changed to 9999

**Expected Result**:
- ✅ Server value accepted (server wins)

**Actual Result**: _____________

**Status**: ⬜ Pass ⬜ Fail

---

### **Test 4.2: Local Pending Changes Preserved**

**Objective**: Verify local unsaved changes kept during sync

**Steps**:
1. On mobile, edit student "Charlie Test" (ID=20)
2. Change name to "Charlie Test-Modified"
3. **DO NOT save** (or if auto-save, note syncPending=true)
4. On server, update same student:
   ```sql
   UPDATE students SET total_fees=7777 WHERE id=20;
   ```
5. On mobile, trigger sync while name change is pending
6. Check student record after sync

**Expected Result**:
- ✅ Name change preserved locally (syncPending=true)
- ✅ Fees NOT updated from server (local pending takes priority)
- ✅ On next save, name change will push to server

**Actual Result**: _____________

**Status**: ⬜ Pass ⬜ Fail

---

### **Test 4.3: Server Deletion Wins Over Local Pending**

**Objective**: Verify server deletions apply even with local changes

**Steps**:
1. On mobile, edit student "Delete Test" (ID=25)
2. Change contact number, leave unsaved (syncPending=true)
3. On server, delete student:
   ```sql
   UPDATE students SET is_deleted=1, deleted_at=EXTRACT(EPOCH FROM NOW())*1000 WHERE id=25;
   ```
4. On mobile, sync
5. Check student list

**Expected Result**:
- ✅ Student removed from list (server deletion wins)
- ✅ Local pending changes discarded

**Actual Result**: _____________

**Status**: ⬜ Pass ⬜ Fail

---

## Category 5: Full Sync

### **Test 5.1: Force Full Sync**

**Objective**: Verify force full sync re-downloads all data

**Steps**:
1. On mobile Dashboard, note last sync time
2. Tap the sync status card
3. Confirm "Force Full Sync" dialog
4. Wait for completion
5. Check sync status card for updated time

**Expected Result**:
- ✅ Dialog appears asking for confirmation
- ✅ Sync status shows "Performing full sync..."
- ✅ All data re-downloaded (check logcat for record counts)
- ✅ Last sync time updated
- ✅ Success toast message shown

**Actual Result**: _____________

**Status**: ⬜ Pass ⬜ Fail

---

### **Test 5.2: Full Sync After Data Corruption**

**Steps**:
1. Simulate data corruption (delete some local records manually via DB inspector)
2. Trigger force full sync
3. Verify all data restored from server

**Expected Result**:
- ✅ Missing records restored

**Actual Result**: _____________

**Status**: ⬜ Pass ⬜ Fail

---

## Category 6: Contact Picker

### **Test 6.1: Pick Contact for Student**

**Objective**: Verify contact picker works correctly

**Steps**:
1. Go to Add Student screen
2. Tap contact icon next to "Contact Number" field
3. If first time, grant READ_CONTACTS permission
4. Select a contact from phone's contact list
5. Verify number auto-filled

**Expected Result**:
- ✅ Permission dialog appears (first time)
- ✅ System contact picker opens
- ✅ Selected contact's number fills field
- ✅ Number formatted correctly (no spaces)

**Actual Result**: _____________

**Status**: ⬜ Pass ⬜ Fail

---

### **Test 6.2: Pick Contact for Teacher**

**Steps**:
1. Go to Add Teacher screen
2. Tap contact icon
3. Select contact
4. Verify number filled

**Expected Result**:
- ✅ Contact picker works

**Actual Result**: _____________

**Status**: ⬜ Pass ⬜ Fail

---

### **Test 6.3: Deny Contact Permission**

**Steps**:
1. Go to Add Student
2. Tap contact icon
3. Deny permission when asked
4. Verify graceful failure

**Expected Result**:
- ✅ Warning toast: "Contact permission denied"
- ✅ No crash
- ✅ User can still manually type number

**Actual Result**: _____________

**Status**: ⬜ Pass ⬜ Fail

---

## Category 7: Duplicate Prevention

### **Test 7.1: No Duplicates on Repeated Sync**

**Objective**: Verify syncPending flag prevents duplicates

**Steps**:
1. On mobile, add new teacher "Duplicate Test"
2. Trigger manual sync → Teacher pushed to server
3. Immediately sync again (manually)
4. Sync a third time
5. Check server database for duplicate teachers

**Expected Result**:
- ✅ Only 1 "Duplicate Test" teacher exists on server
- ✅ syncPending=false after first sync
- ✅ Subsequent syncs don't push same teacher again

**Actual Result**: _____________

**Status**: ⬜ Pass ⬜ Fail

---

### **Test 7.2: No Duplicates on Auto-Sync**

**Steps**:
1. Add student offline
2. Connect internet
3. Wait 15 minutes for auto-sync
4. Manually trigger sync again
5. Check for duplicates on server

**Expected Result**:
- ✅ Only 1 student record on server

**Actual Result**: _____________

**Status**: ⬜ Pass ⬜ Fail

---

## Test Execution Summary

| Category | Tests | Passed | Failed | Notes |
|----------|-------|--------|--------|-------|
| 1. Server Deletions | 4 | | | |
| 2. Server Updates | 3 | | | |
| 3. Offline Mode | 4 | | | |
| 4. Conflict Resolution | 3 | | | |
| 5. Full Sync | 2 | | | |
| 6. Contact Picker | 3 | | | |
| 7. Duplicate Prevention | 2 | | | |
| **TOTAL** | **21** | | | |

---

## Critical Scenarios (Must Pass)

Priority order for testing:

1. ⭐ **Test 1.1**: Server deletion sync (core issue that was reported)
2. ⭐ **Test 3.1**: Offline student add (was not working)
3. ⭐ **Test 7.1**: No duplicates (was creating duplicates)
4. ⭐ **Test 4.3**: Server deletion wins (important for data integrity)
5. ⭐ **Test 2.1**: Server update sync (basic two-way sync)

---

## Debugging Tips

### **Check Sync Logs**
```bash
# Android Logcat
adb logcat -s SyncManager:D AutoSyncManager:D

# Look for:
# - "Starting push of pending records..."
# - "Syncing X teachers from server"
# - "Server deleted teacher: X, soft-deleting locally"
# - "Marking as synced"
```

### **Verify syncPending Flag**
```bash
# Using Android Studio Database Inspector
# Check students table for syncPending column
# Should be 0 after successful sync, 1 for pending
```

### **Verify serverId Assignment**
```bash
# After sync, check if local records have serverId populated
# NULL serverId means record hasn't been pushed to server yet
```

### **Check Backend Sync Response**
```bash
# Capture HTTP traffic using Charles Proxy or similar
# Verify /api/sync response includes is_deleted=true records
```

---

## Test Environment Details

- **Mobile App Version**: ___________
- **Android Version**: ___________
- **Backend Version**: ___________
- **Database Version**: ___________
- **Test Date**: ___________
- **Tester Name**: ___________

---

## Known Issues

Document any issues found during testing:

1. ___________________________________________
2. ___________________________________________
3. ___________________________________________

---

## Sign-Off

- [ ] All critical tests passed
- [ ] No data loss observed
- [ ] No crashes during sync
- [ ] Backend properly returns deleted records
- [ ] Offline mode works correctly
- [ ] Contact picker functional
- [ ] No duplicate data created

**Tester Signature**: _______________ **Date**: ___________

**Developer Signature**: _______________ **Date**: ___________

**Product Owner Approval**: _______________ **Date**: ___________
