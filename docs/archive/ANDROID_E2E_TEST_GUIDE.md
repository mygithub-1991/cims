# Android App End-to-End Testing Guide

## Test Environment Setup

### Prerequisites
- [ ] Android device or emulator running Android 6.0+
- [ ] Latest APK installed
- [ ] Backend server running at https://cims-backend-stgz.onrender.com
- [ ] Test account credentials (admin/admin or your credentials)
- [ ] Ability to control internet connection (WiFi on/off)

### Installation
```bash
# Build and install APK
./gradlew assembleDebug
adb install app/build/outputs/apk/debug/app-debug.apk

# Or for release build
./gradlew assembleRelease
adb install app/build/outputs/apk/release/app-release.apk
```

### Enable Logging
```bash
# View app logs in real-time
adb logcat -s SyncManager:D SyncHealthMonitor:D ContactPickerHelper:D

# Clear logs before test
adb logcat -c
```

---

## Test Suite 1: Basic Functionality

### Test 1.1: App Launch & Login
**Duration**: 2 minutes

**Steps**:
1. Launch app
2. Enter username: `admin`
3. Enter password: `admin`
4. Tap "Login"

**Expected**:
- ✅ Dashboard loads successfully
- ✅ No crashes
- ✅ Sync status card visible at top

**Fail Criteria**:
- App crashes
- Login fails with valid credentials
- White screen after login

---

### Test 1.2: Navigation Drawer
**Duration**: 2 minutes

**Steps**:
1. On Dashboard, tap hamburger menu (☰)
2. Verify all menu items visible
3. Tap each menu item:
   - Students
   - Teachers
   - Batches
   - Attendance
   - Fees
   - Expenses
   - Reports
   - Recovery

**Expected**:
- ✅ Drawer opens smoothly
- ✅ All screens load without crash
- ✅ Back button returns to previous screen

---

### Test 1.3: Dashboard Cards
**Duration**: 2 minutes

**Steps**:
1. On Dashboard, tap each card:
   - Students
   - Teachers
   - Batches
   - Attendance
   - Fees
   - Expenses

**Expected**:
- ✅ Each card navigates to correct screen
- ✅ Data loads properly
- ✅ No blank screens

---

## Test Suite 2: CRUD Operations

### Test 2.1: Add Student (Online)
**Duration**: 3 minutes

**Steps**:
1. Go to Students → Tap "Add Student" (+ button)
2. Fill form:
   - Roll Number: Auto-generated (e.g., P4100)
   - Name: "Test Student Online"
   - Contact: "9876543210"
   - Total Fees: "5000"
   - Batch: Select any
   - Payment Mode: One-time
   - Board: CBSE
3. Tap "Complete Admission"

**Expected**:
- ✅ Success toast: "Admission Successful"
- ✅ Student appears in list
- ✅ Check logcat for: "Pushing X pending students..."
- ✅ syncPending should become false after sync

**Verify in Backend**:
```bash
# Check backend has the student
python test_backend_api.py
# Look for "Test Student Online" in sync response
```

---

### Test 2.2: Add Student (Offline)
**Duration**: 5 minutes

**Steps**:
1. **Turn OFF WiFi** (Airplane mode)
2. Go to Students → Add Student
3. Fill form:
   - Name: "Test Student Offline"
   - Contact: "9876543211"
   - Fees: "6000"
   - Batch: Any
4. Tap "Complete Admission"
5. Verify student appears in local list
6. Try to sync manually:
   - Go to Dashboard
   - Tap "Sync with Server"
7. **Turn ON WiFi**
8. Wait 30 seconds OR tap "Sync with Server"
9. Check logs for sync

**Expected**:
- ✅ Student saved locally while offline
- ✅ Warning: "No internet connection. Working offline."
- ✅ Student visible in list immediately
- ✅ After internet restored: "Sync completed successfully"
- ✅ Student pushed to server

**Verify**:
```bash
# Check student synced to backend
adb logcat | grep "Pushing.*students"
# Should see: "Pushing 1 pending students..."
# Then: "Students pushed successfully"
```

---

### Test 2.3: Edit Student
**Duration**: 3 minutes

**Steps**:
1. On Student List, tap any student
2. Tap edit icon (pencil)
3. Change name: Add " - EDITED"
4. Change fees: Increase by 1000
5. Tap "Update Student"

**Expected**:
- ✅ Success toast: "Student Updated"
- ✅ Changes visible in list
- ✅ Sync triggers automatically

---

### Test 2.4: Add Teacher with Contact Picker
**Duration**: 3 minutes

**Steps**:
1. Go to Teachers → Add Teacher
2. Fill name: "Test Teacher"
3. Fill subject: "Physics"
4. **Tap contact icon** (calendar icon next to contact field)
5. If first time: Grant permission "Allow"
6. Select a contact from phone
7. Verify number auto-filled
8. Fill salary: "50000"
9. Select date of joining
10. Tap "Save Teacher"

**Expected**:
- ✅ Permission dialog appears (first time)
- ✅ System contact picker opens
- ✅ Selected number fills field correctly
- ✅ Number formatted without spaces
- ✅ Teacher saved successfully

---

### Test 2.5: Add Batch
**Duration**: 2 minutes

**Steps**:
1. Go to Batches → Add Batch
2. Fill:
   - Name: "Morning Batch Test"
   - Time: "10:00 AM"
   - Teacher: Select any
3. Tap "Save Batch"

**Expected**:
- ✅ Success toast
- ✅ Batch appears in list
- ✅ Syncs to server

---

## Test Suite 3: Sync Scenarios

### Test 3.1: Server-Side Deletion Sync
**Duration**: 5 minutes

**Prerequisites**: Access to backend database

**Steps**:
1. Note a student from app (e.g., "John Doe", ID might be visible in logs)
2. On backend, run SQL:
   ```sql
   UPDATE students 
   SET is_deleted=1, 
       deleted_at=EXTRACT(EPOCH FROM NOW())*1000,
       updated_at=EXTRACT(EPOCH FROM NOW())*1000
   WHERE name='John Doe';
   ```
3. On app, go to Dashboard
4. Tap "Sync with Server" OR wait for auto-sync
5. Go to Student List

**Expected**:
- ✅ "John Doe" no longer in list
- ✅ No error during sync
- ✅ Logcat shows: "Server deleted student: John Doe, soft-deleting locally"

**Critical**: If student still appears, sync is not working correctly!

---

### Test 3.2: Server-Side Update Sync
**Duration**: 5 minutes

**Steps**:
1. Note a student's current fees (e.g., "Alice Brown" has 5000 fees)
2. On backend, run SQL:
   ```sql
   UPDATE students 
   SET total_fees=9999,
       updated_at=EXTRACT(EPOCH FROM NOW())*1000
   WHERE name='Alice Brown';
   ```
3. On app, sync manually
4. Check student details

**Expected**:
- ✅ Fees updated to 9999
- ✅ No duplicate student created

---

### Test 3.3: Force Full Sync
**Duration**: 3 minutes

**Steps**:
1. On Dashboard, tap the **Sync Status Card** (top card)
2. Dialog appears: "Force Full Sync"
3. Tap "Yes"
4. Wait for completion

**Expected**:
- ✅ Confirmation dialog shown
- ✅ Sync status shows "Performing full sync..."
- ✅ Success toast: "Full sync completed!"
- ✅ Last sync time updated
- ✅ Logcat shows all entities synced

---

### Test 3.4: Duplicate Prevention
**Duration**: 5 minutes

**Steps**:
1. Add a new student: "Duplicate Test"
2. Immediately tap "Sync with Server" (manual)
3. Wait for sync to complete
4. Tap "Sync with Server" again
5. Repeat 2 more times
6. Check backend for duplicates

**Expected**:
- ✅ Only 1 "Duplicate Test" student on server
- ✅ Logcat shows: "0 pending students" after first sync
- ✅ Subsequent syncs don't push same student

**Verify**:
```sql
SELECT COUNT(*) FROM students WHERE name='Duplicate Test';
-- Should return 1, not 4
```

---

## Test Suite 4: Conflict Resolution

### Test 4.1: Local Pending vs Server Update
**Duration**: 5 minutes

**Prerequisites**: Two devices OR ability to modify backend while app open

**Steps**:
1. On app, open edit student form for "Bob Test"
2. Change name to "Bob Test - MODIFIED" but **DON'T SAVE**
3. On backend, update same student:
   ```sql
   UPDATE students SET total_fees=7777 WHERE name='Bob Test';
   ```
4. On app, trigger sync (while form still open)
5. Save the form with name change
6. Sync again

**Expected**:
- ✅ Name change preserved locally (local pending wins)
- ✅ After save, name synced to server

---

## Test Suite 5: UI/UX Tests

### Test 5.1: Sync Status Indicator
**Duration**: 2 minutes

**Steps**:
1. On Dashboard, check Sync Status Card
2. Note last sync time
3. Tap "Sync with Server"
4. Watch status card update

**Expected**:
- ✅ Shows "Last synced: X min ago"
- ✅ Updates after sync
- ✅ Tap triggers force full sync dialog

---

### Test 5.2: Contact Picker Permission Denial
**Duration**: 2 minutes

**Steps**:
1. Go to Add Student
2. Tap contact icon
3. **Deny** permission when asked
4. Verify app doesn't crash
5. Try to type number manually

**Expected**:
- ✅ Warning toast: "Contact permission denied"
- ✅ No crash
- ✅ Can still manually type number

---

### Test 5.3: Custom Toast Messages
**Duration**: 3 minutes

**Steps**:
1. Add student → Check toast (should be styled)
2. Trigger error (e.g., empty form submit)
3. Sync successfully → Check toast
4. Go offline → Try sync → Check toast

**Expected**:
- ✅ All toasts use custom styling
- ✅ Success = green
- ✅ Error = red
- ✅ Warning = yellow
- ✅ Info = blue

---

## Test Suite 6: Edge Cases

### Test 6.1: Rapid Add Operations
**Duration**: 3 minutes

**Steps**:
1. Quickly add 5 students in succession
2. Don't wait for sync between additions
3. Check all saved
4. Trigger sync

**Expected**:
- ✅ All 5 students saved locally
- ✅ All 5 pushed to server in one sync
- ✅ No crashes or data loss

---

### Test 6.2: App Background/Foreground
**Duration**: 3 minutes

**Steps**:
1. Add a student
2. Press Home button (app to background)
3. Wait 30 seconds
4. Reopen app
5. Check student still there
6. Check if auto-sync ran

**Expected**:
- ✅ Data persists
- ✅ Auto-sync may have run (check logs)
- ✅ No data loss

---

### Test 6.3: Low Memory Scenario
**Duration**: 5 minutes

**Steps**:
1. Open app
2. Add student
3. Open many other apps (10+)
4. Return to app
5. Check data

**Expected**:
- ✅ App may restart, but data persists
- ✅ Last added student still visible

---

## Test Suite 7: Performance

### Test 7.1: Large Dataset
**Duration**: 5 minutes

**Prerequisites**: Database with 500+ students

**Steps**:
1. Open Students list
2. Scroll through list
3. Search for student
4. Open student details

**Expected**:
- ✅ List loads in < 3 seconds
- ✅ Smooth scrolling (no lag)
- ✅ Search responsive

---

### Test 7.2: Sync Performance
**Duration**: 3 minutes

**Steps**:
1. Clear app data (Settings → Apps → P4 Mindset → Clear Data)
2. Launch app, login
3. Trigger sync
4. Measure time

**Expected**:
- ✅ Full sync completes in < 10 seconds (for < 1000 records)
- ✅ No ANR (Application Not Responding)

---

## Smoke Test (Quick Verification)

**Duration**: 10 minutes total

Run these tests for quick verification:

1. ✅ Login works
2. ✅ Add student online
3. ✅ Add student offline → sync when online
4. ✅ Contact picker works
5. ✅ Server deletion syncs to mobile
6. ✅ Force full sync works
7. ✅ No duplicates on repeated sync
8. ✅ No crashes during any operation

---

## Test Results Template

| Test Suite | Tests | Passed | Failed | Notes |
|------------|-------|--------|--------|-------|
| 1. Basic Functionality | 3 | | | |
| 2. CRUD Operations | 5 | | | |
| 3. Sync Scenarios | 4 | | | |
| 4. Conflict Resolution | 1 | | | |
| 5. UI/UX | 3 | | | |
| 6. Edge Cases | 3 | | | |
| 7. Performance | 2 | | | |
| **TOTAL** | **21** | | | |

---

## Critical Issues Log

Document any critical issues found:

| Issue | Severity | Test | Description | Status |
|-------|----------|------|-------------|--------|
| | | | | |

---

## Sign-Off

- [ ] All smoke tests passed
- [ ] No critical bugs found
- [ ] Performance acceptable
- [ ] Ready for production

**Tester**: _______________  
**Date**: _______________  
**App Version**: _______________  
**Android Version**: _______________  

---

## Next Steps

After Android app tests pass:
1. ✅ Run integration tests (see `INTEGRATION_TEST_SCENARIOS.md`)
2. ✅ Verify backend tests pass (see `RUN_TESTS.md`)
3. ✅ Complete production deployment (see `PRODUCTION_DEPLOYMENT_GUIDE.md`)
