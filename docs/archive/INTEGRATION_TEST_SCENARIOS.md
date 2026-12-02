# Integration Test Scenarios
## End-to-End Workflows Testing App + Backend + Database

This document covers complete user workflows that test the entire system integration.

---

## Scenario 1: New Student Admission Flow

**Duration**: 15 minutes  
**Participants**: Mobile App + Backend API + Database

### Story
A new student walks into the coaching center. The admin admits them using the mobile app, and they immediately start attending classes.

### Prerequisites
- Mobile app logged in
- Backend running
- Internet connection available

### Steps

1. **Admin admits student on mobile**
   - Open app → Students → Add Student
   - Fill details:
     - Name: "Integration Test Student"
     - Contact: "9988776655"
     - Fees: "8000"
     - Batch: "Morning Batch"
     - Payment Mode: Installments (Monthly)
     - Board: CBSE
   - Tap "Complete Admission"

2. **Verify sync to backend**
   ```bash
   # Check logs
   adb logcat | grep "Pushing.*students"
   # Should see: "Pushing 1 pending students..."
   ```

3. **Verify in database**
   ```sql
   SELECT * FROM students 
   WHERE name='Integration Test Student'
   ORDER BY created_at DESC 
   LIMIT 1;
   ```

4. **Record first fee payment**
   - Go to Fees → Select student
   - Amount: "2000"
   - Method: UPI
   - Add Remarks: "First installment"
   - Tap "Record Payment"

5. **Verify fee record created**
   ```sql
   SELECT * FROM fee_records 
   WHERE student_id=(
     SELECT id FROM students 
     WHERE name='Integration Test Student'
   );
   ```

6. **Mark attendance**
   - Go to Attendance → Select batch
   - Mark "Integration Test Student" as Present
   - Tap "Submit Attendance"

7. **Verify attendance in database**
   ```sql
   SELECT * FROM attendance 
   WHERE student_id=(
     SELECT id FROM students 
     WHERE name='Integration Test Student'
   )
   AND date >= CURRENT_DATE;
   ```

### Success Criteria
- ✅ Student created in database with correct details
- ✅ Fee record linked to student
- ✅ Student paid_fees updated to 2000
- ✅ Attendance marked for today
- ✅ All data synced within 30 seconds

---

## Scenario 2: Multi-Device Sync

**Duration**: 20 minutes  
**Participants**: 2 Mobile Devices + Backend + Database

### Story
Two admins are working simultaneously - one at front desk, another in office. They need to see each other's changes in real-time.

### Prerequisites
- 2 mobile devices (or 1 physical + 1 emulator)
- Both logged into same account
- Internet enabled on both

### Steps

1. **Device A: Add Teacher**
   - Add teacher: "Multi Device Teacher A"
   - Subject: "Chemistry"
   - Salary: "60000"
   - Wait for sync to complete

2. **Device B: Trigger Sync**
   - Wait 15 minutes for auto-sync OR
   - Manually tap "Sync with Server"

3. **Device B: Verify Teacher Appears**
   - Go to Teachers list
   - Look for "Multi Device Teacher A"
   - ✅ Should appear

4. **Device B: Add Batch**
   - Add batch: "Evening Batch Multi"
   - Assign to "Multi Device Teacher A"
   - Save

5. **Device A: Trigger Sync**
   - Manual or auto sync

6. **Device A: Verify Batch Appears**
   - Go to Batches
   - Look for "Evening Batch Multi"
   - ✅ Should appear with correct teacher

7. **Device A: Edit Teacher Salary**
   - Edit "Multi Device Teacher A"
   - Change salary to "65000"
   - Save

8. **Device B: Sync and Verify**
   - Trigger sync
   - Check teacher salary
   - ✅ Should show 65000

### Success Criteria
- ✅ Changes from Device A visible on Device B after sync
- ✅ Changes from Device B visible on Device A after sync
- ✅ No conflicts or data loss
- ✅ No duplicate records created

---

## Scenario 3: Offline-to-Online Workflow

**Duration**: 15 minutes  
**Participants**: Mobile App + Backend

### Story
Admin is in an area with no internet. They continue working and data syncs when connection restored.

### Steps

1. **Turn OFF Internet (Airplane Mode)**

2. **Add Student Offline**
   - Name: "Offline Student 1"
   - Contact: "8877665544"
   - Fees: "7000"
   - Batch: Any
   - Save

3. **Add Teacher Offline**
   - Name: "Offline Teacher 1"
   - Subject: "Biology"
   - Salary: "55000"
   - Save

4. **Add Expense Offline**
   - Category: "Utilities"
   - Description: "Electricity Bill Offline"
   - Amount: "3000"
   - Save

5. **Verify Local Storage**
   - All 3 records should be visible in lists
   - Check logcat: "No internet, sync will happen automatically when connected"

6. **Try Manual Sync (Should Fail)**
   - Tap "Sync with Server"
   - ✅ Warning: "No internet connection. Working offline."

7. **Turn ON Internet**

8. **Wait for Auto-Sync (15 minutes) OR Trigger Manual Sync**

9. **Verify Sync Success**
   ```bash
   adb logcat | grep "Sync"
   # Should see: "Sync completed successfully"
   ```

10. **Verify in Database**
    ```sql
    SELECT * FROM students WHERE name='Offline Student 1';
    SELECT * FROM teachers WHERE name='Offline Teacher 1';
    SELECT * FROM expenses WHERE description LIKE '%Offline%';
    ```

### Success Criteria
- ✅ All 3 records saved locally while offline
- ✅ All 3 records synced to server when online
- ✅ No data loss
- ✅ syncPending flag set correctly

---

## Scenario 4: Server-Side Admin Changes

**Duration**: 10 minutes  
**Participants**: Backend Database + Mobile App

### Story
A web admin makes changes directly in the database. Mobile app should reflect these changes.

### Steps

1. **Via Database: Add Student**
   ```sql
   INSERT INTO students (
     roll_number, name, contact_number, total_fees, paid_fees,
     batch_id, payment_mode, board, is_deleted, created_at, updated_at
   ) VALUES (
     'P4999', 'Server Added Student', '7766554433', 9000, 0,
     1, 'One-time', 'State Board', false,
     EXTRACT(EPOCH FROM NOW())*1000,
     EXTRACT(EPOCH FROM NOW())*1000
   );
   ```

2. **Mobile: Sync**
   - Trigger sync on mobile app

3. **Mobile: Verify Student Appears**
   - Go to Students list
   - ✅ "Server Added Student" should appear

4. **Via Database: Update Student Fees**
   ```sql
   UPDATE students 
   SET total_fees=12000, 
       updated_at=EXTRACT(EPOCH FROM NOW())*1000
   WHERE name='Server Added Student';
   ```

5. **Mobile: Sync and Verify**
   - Trigger sync
   - Check student details
   - ✅ Fees should show 12000

6. **Via Database: Soft Delete Student**
   ```sql
   UPDATE students 
   SET is_deleted=true,
       deleted_at=EXTRACT(EPOCH FROM NOW())*1000,
       updated_at=EXTRACT(EPOCH FROM NOW())*1000
   WHERE name='Server Added Student';
   ```

7. **Mobile: Sync and Verify**
   - Trigger sync
   - Check students list
   - ✅ "Server Added Student" should be GONE

### Success Criteria
- ✅ Server additions appear on mobile
- ✅ Server updates reflected on mobile
- ✅ Server deletions remove records from mobile
- ✅ No crashes or errors

---

## Scenario 5: Complete Student Lifecycle

**Duration**: 25 minutes  
**Participants**: All components

### Story
Track a student from admission to course completion.

### Steps

1. **Week 1: Admission**
   - Add student: "Lifecycle Student"
   - Fees: "10000"
   - Payment Mode: Installments (Monthly)
   - First payment: "2500"

2. **Week 2-5: Regular Attendance**
   - Mark present for 20 consecutive days
   - Record 2nd installment: "2500"

3. **Week 6: Mid-term Changes**
   - Student changes batch
   - Edit student → Change batch
   - Verify sync

4. **Week 7-10: Continue**
   - Mark attendance
   - Record 3rd payment: "2500"

5. **Week 11: Fee Completion**
   - Record final payment: "2500"
   - Verify total_fees = paid_fees (10000)

6. **Week 12: Generate Reports**
   - Go to Reports
   - View student attendance report
   - View fee report
   - Generate PDF receipt

7. **Final: Verify Complete Data**
   ```sql
   -- Student record
   SELECT * FROM students WHERE name='Lifecycle Student';
   
   -- All fee records (should be 4)
   SELECT COUNT(*) FROM fee_records 
   WHERE student_id=(
     SELECT id FROM students WHERE name='Lifecycle Student'
   );
   
   -- Attendance count (should be ~60 for 3 months)
   SELECT COUNT(*) FROM attendance 
   WHERE student_id=(
     SELECT id FROM students WHERE name='Lifecycle Student'
   ) AND is_present=true;
   ```

### Success Criteria
- ✅ All payments recorded (total 10000)
- ✅ Attendance tracked correctly
- ✅ Batch change reflected
- ✅ Reports generated successfully
- ✅ Data integrity maintained throughout

---

## Scenario 6: Conflict Resolution Test

**Duration**: 15 minutes  
**Participants**: Mobile App + Backend

### Story
Test what happens when same record modified in two places simultaneously.

### Steps

1. **Setup: Create Test Student**
   - Add student: "Conflict Test"
   - Fees: "5000"
   - Sync to server

2. **Mobile: Start Editing (DON'T SAVE YET)**
   - Open edit form
   - Change name to "Conflict Test - MOBILE CHANGE"
   - Keep form open, don't save

3. **Backend: Make Conflicting Change**
   ```sql
   UPDATE students 
   SET total_fees=8888,
       updated_at=EXTRACT(EPOCH FROM NOW())*1000
   WHERE name='Conflict Test';
   ```

4. **Mobile: Trigger Sync (Form Still Open)**
   - Go to Dashboard (form remains in background)
   - Tap "Sync with Server"

5. **Mobile: Save Form**
   - Return to edit form
   - Save name change

6. **Verify Conflict Resolution**
   - Check student details
   - ✅ Name should be "Conflict Test - MOBILE CHANGE" (local pending preserved)
   - ✅ Fees might be 5000 or 8888 depending on timing

7. **Trigger Final Sync**
   - Sync again
   - Name change should push to server

8. **Verify in Database**
   ```sql
   SELECT * FROM students 
   WHERE name LIKE 'Conflict Test%';
   ```
   - ✅ Should show mobile name change

### Success Criteria
- ✅ Local pending changes preserved
- ✅ Eventually consistent (both changes applied)
- ✅ No data loss
- ✅ Server-wins strategy works correctly

---

## Scenario 7: Performance Under Load

**Duration**: 20 minutes  
**Participants**: Mobile App + Backend + Large Dataset

### Prerequisites
- Database with 1000+ students, 100+ teachers, 50+ batches

### Steps

1. **Full Sync Performance**
   - Clear app data
   - Login
   - Trigger sync
   - Measure time
   - ✅ Should complete in < 15 seconds

2. **List Scrolling Performance**
   - Open Students list (1000+ records)
   - Scroll rapidly
   - ✅ No lag, smooth scrolling

3. **Search Performance**
   - Search for student by name
   - ✅ Results in < 1 second

4. **Concurrent Operations**
   - Add student
   - Immediately add teacher
   - Immediately add expense
   - All at once (don't wait for sync)
   - ✅ All save successfully
   - ✅ All sync without issues

5. **Incremental Sync Performance**
   - After full sync, trigger another sync
   - ✅ Should complete in < 2 seconds (no changes)

### Success Criteria
- ✅ Full sync < 15 seconds for 1000+ records
- ✅ Smooth UI with large datasets
- ✅ Fast search
- ✅ Concurrent operations handled

---

## Scenario 8: Recovery from Errors

**Duration**: 15 minutes  
**Participants**: Mobile App + Backend

### Story
Test app resilience when things go wrong.

### Steps

1. **Backend Down Scenario**
   - Stop backend server (or block network to backend)
   - Add student on mobile
   - Try to sync
   - ✅ Error message shown
   - ✅ Data saved locally
   - ✅ App doesn't crash

2. **Restore Backend**
   - Start backend
   - Sync again
   - ✅ Data pushes successfully

3. **Corrupted Sync Response**
   - (Requires backend modification or proxy)
   - Send malformed JSON
   - ✅ App handles gracefully
   - ✅ No crash

4. **Token Expiry**
   - Wait for token to expire OR manually invalidate
   - Try to sync
   - ✅ Shows "Authentication failed" or auto-refreshes token

5. **Data Corruption Recovery**
   - Force full sync
   - ✅ All data re-downloaded
   - ✅ Data integrity restored

### Success Criteria
- ✅ No crashes on errors
- ✅ Clear error messages
- ✅ Data never lost
- ✅ Recovery mechanisms work

---

## Integration Test Results

| Scenario | Duration | Status | Issues Found |
|----------|----------|--------|--------------|
| 1. New Student Admission | 15 min | | |
| 2. Multi-Device Sync | 20 min | | |
| 3. Offline-to-Online | 15 min | | |
| 4. Server-Side Changes | 10 min | | |
| 5. Student Lifecycle | 25 min | | |
| 6. Conflict Resolution | 15 min | | |
| 7. Performance Load | 20 min | | |
| 8. Error Recovery | 15 min | | |
| **TOTAL** | **135 min** | | |

---

## Critical Issues Log

| Issue | Severity | Scenario | Description | Resolution |
|-------|----------|----------|-------------|------------|
| | | | | |

---

## Sign-Off

- [ ] All integration scenarios passed
- [ ] No critical data integrity issues
- [ ] Performance acceptable under load
- [ ] Error handling robust
- [ ] Ready for production

**Integration Tester**: _______________  
**Date**: _______________  
**Environment**: _______________  

---

## Next Steps

After integration tests pass:
1. ✅ Review all test results
2. ✅ Fix any critical issues found
3. ✅ Re-run failed scenarios
4. ✅ Proceed to production deployment
