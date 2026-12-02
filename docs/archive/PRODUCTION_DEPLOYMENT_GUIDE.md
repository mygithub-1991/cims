# Production Deployment Guide

## Pre-Deployment Checklist

### **1. Code Review & Quality**
- [ ] All sync-related code reviewed and tested
- [ ] No TODO/FIXME comments in production code
- [ ] No hardcoded test data or credentials
- [ ] Proper error handling in all sync methods
- [ ] Logging statements appropriate (not excessive DEBUG logs)

### **2. Database**
- [ ] Current database version: `___`
- [ ] All migrations tested (v3 → v11)
- [ ] Schema export verified at `app/schemas/`
- [ ] Backup of production database taken
- [ ] Migration rollback plan documented

### **3. Testing**
- [ ] All 21 tests in SYNC_TEST_PLAN.md passed
- [ ] Critical scenarios tested (server deletions, offline mode, conflicts)
- [ ] Contact picker tested on multiple Android versions
- [ ] App tested on Android 6.0+ (runtime permissions)
- [ ] Memory leak testing completed (no leaks in sync operations)
- [ ] Battery consumption acceptable

### **4. Backend**
- [ ] Backend sync endpoints updated per BACKEND_SYNC_SPECIFICATION.md
- [ ] `/api/sync` returns deleted records (is_deleted=true)
- [ ] All tables have is_deleted, deleted_at, updated_at columns
- [ ] Database indexes added for performance
- [ ] Backend tested with mobile app

### **5. Security**
- [ ] No sensitive data in logs
- [ ] READ_CONTACTS permission justified to users
- [ ] API authentication working correctly
- [ ] Token refresh mechanism tested
- [ ] HTTPS enforced on all API calls

---

## Deployment Steps

### **Phase 1: Backend Deployment**

#### **Step 1.1: Database Migration**

```sql
-- Run on production database (after backup!)

-- Add soft delete columns to all tables
ALTER TABLE schools ADD COLUMN IF NOT EXISTS is_deleted BOOLEAN DEFAULT FALSE NOT NULL;
ALTER TABLE schools ADD COLUMN IF NOT EXISTS deleted_at BIGINT DEFAULT NULL;
ALTER TABLE teachers ADD COLUMN IF NOT EXISTS is_deleted BOOLEAN DEFAULT FALSE NOT NULL;
ALTER TABLE teachers ADD COLUMN IF NOT EXISTS deleted_at BIGINT DEFAULT NULL;
ALTER TABLE batches ADD COLUMN IF NOT EXISTS is_deleted BOOLEAN DEFAULT FALSE NOT NULL;
ALTER TABLE batches ADD COLUMN IF NOT EXISTS deleted_at BIGINT DEFAULT NULL;
ALTER TABLE students ADD COLUMN IF NOT EXISTS is_deleted BOOLEAN DEFAULT FALSE NOT NULL;
ALTER TABLE students ADD COLUMN IF NOT EXISTS deleted_at BIGINT DEFAULT NULL;
ALTER TABLE fee_records ADD COLUMN IF NOT EXISTS is_deleted BOOLEAN DEFAULT FALSE NOT NULL;
ALTER TABLE fee_records ADD COLUMN IF NOT EXISTS deleted_at BIGINT DEFAULT NULL;
ALTER TABLE expenses ADD COLUMN IF NOT EXISTS is_deleted BOOLEAN DEFAULT FALSE NOT NULL;
ALTER TABLE expenses ADD COLUMN IF NOT EXISTS deleted_at BIGINT DEFAULT NULL;
ALTER TABLE attendance ADD COLUMN IF NOT EXISTS is_deleted BOOLEAN DEFAULT FALSE NOT NULL;
ALTER TABLE attendance ADD COLUMN IF NOT EXISTS deleted_at BIGINT DEFAULT NULL;

-- Add device_id for tracking
ALTER TABLE schools ADD COLUMN IF NOT EXISTS device_id VARCHAR(255) DEFAULT NULL;
ALTER TABLE teachers ADD COLUMN IF NOT EXISTS device_id VARCHAR(255) DEFAULT NULL;
ALTER TABLE batches ADD COLUMN IF NOT EXISTS device_id VARCHAR(255) DEFAULT NULL;
ALTER TABLE students ADD COLUMN IF NOT EXISTS device_id VARCHAR(255) DEFAULT NULL;
ALTER TABLE fee_records ADD COLUMN IF NOT EXISTS device_id VARCHAR(255) DEFAULT NULL;
ALTER TABLE expenses ADD COLUMN IF NOT EXISTS device_id VARCHAR(255) DEFAULT NULL;

-- Add performance indexes (CRITICAL)
CREATE INDEX IF NOT EXISTS idx_teachers_updated_at ON teachers(updated_at);
CREATE INDEX IF NOT EXISTS idx_teachers_deleted_at ON teachers(deleted_at);
CREATE INDEX IF NOT EXISTS idx_batches_updated_at ON batches(updated_at);
CREATE INDEX IF NOT EXISTS idx_batches_deleted_at ON batches(deleted_at);
CREATE INDEX IF NOT EXISTS idx_students_updated_at ON students(updated_at);
CREATE INDEX IF NOT EXISTS idx_students_deleted_at ON students(deleted_at);
CREATE INDEX IF NOT EXISTS idx_expenses_updated_at ON expenses(updated_at);
CREATE INDEX IF NOT EXISTS idx_expenses_deleted_at ON expenses(deleted_at);
CREATE INDEX IF NOT EXISTS idx_fee_records_created_at ON fee_records(created_at);

-- Verify migration
SELECT 
    'teachers' as table_name,
    COUNT(*) as total_records,
    COUNT(CASE WHEN is_deleted THEN 1 END) as deleted_records
FROM teachers
UNION ALL
SELECT 'students', COUNT(*), COUNT(CASE WHEN is_deleted THEN 1 END) FROM students
UNION ALL
SELECT 'batches', COUNT(*), COUNT(CASE WHEN is_deleted THEN 1 END) FROM batches;
```

**Verification**:
```sql
-- Ensure all columns exist
SELECT column_name, data_type 
FROM information_schema.columns 
WHERE table_name = 'students' 
AND column_name IN ('is_deleted', 'deleted_at', 'device_id');
```

#### **Step 1.2: Deploy Backend Code**

```bash
# 1. Deploy updated backend with sync endpoints
git pull origin main
# Build and restart backend service

# 2. Verify endpoints
curl -X GET https://your-api.com/api/health
# Should return 200 OK

# 3. Test sync endpoint
curl -X POST https://your-api.com/api/sync \
  -H "Authorization: Bearer {test_token}" \
  -H "Content-Type: application/json" \
  -d '{"device_id": "test", "last_sync_timestamp": 0}'
# Should return all records including is_deleted fields
```

#### **Step 1.3: Backend Rollback Plan**

If backend deployment fails:

```bash
# 1. Rollback to previous version
git revert HEAD
# Restart service

# 2. Database columns are backward compatible
# Old code will ignore new columns (is_deleted, deleted_at)
# Can keep database as-is
```

---

### **Phase 2: Mobile App Deployment**

#### **Step 2.1: Build Release APK**

```bash
# In project directory
./gradlew assembleRelease

# APK location:
# app/build/outputs/apk/release/app-release.apk
```

#### **Step 2.2: Test Release Build**

- [ ] Install release APK on test devices
- [ ] Run critical tests (server deletion, offline mode, contact picker)
- [ ] Verify no crashes
- [ ] Check ProGuard hasn't broken anything

#### **Step 2.3: Play Store Deployment**

**Staged Rollout Recommended**:

1. **Internal Testing** (Day 1)
   - Release to internal testers (5-10 users)
   - Monitor crash reports in Play Console
   - Check sync logs

2. **Alpha Testing** (Day 2-3)
   - Release to alpha testers (20-50 users)
   - Monitor sync health metrics
   - Gather feedback

3. **Beta Testing** (Day 4-7)
   - Release to beta testers (100-500 users)
   - Monitor for 3 days
   - Watch for sync failures

4. **Production Rollout** (Day 8+)
   - Start with 10% of users
   - Increase to 25% after 24 hours (if stable)
   - Increase to 50% after 48 hours
   - Increase to 100% after 72 hours

**Rollback Plan**:
- Keep previous version APK available
- Can rollback in Play Console if critical issues found
- Users will auto-update to previous version

---

### **Phase 3: Monitoring**

#### **Step 3.1: Backend Monitoring**

Monitor these metrics:

```
- Sync endpoint response times (should be < 2 seconds)
- Sync endpoint error rate (should be < 1%)
- Database query performance (check slow query log)
- Number of deleted records being returned
- API authentication failures
```

#### **Step 3.2: Mobile Monitoring**

Use Firebase Crashlytics or similar:

```kotlin
// Log sync events
FirebaseAnalytics.logEvent("sync_completed") {
    param("records_pushed", recordsPushed)
    param("records_pulled", recordsPulled)
    param("duration_ms", durationMs)
}

// Log sync failures
Crashlytics.log("Sync failed: $errorMessage")
```

#### **Step 3.3: Health Check Dashboard**

Create a simple admin dashboard showing:

- Number of devices with pending syncs
- Average sync duration
- Sync failure rate
- Most common sync errors
- Devices with 5+ consecutive failures (critical)

---

## Post-Deployment Verification

### **Day 1 Checklist**

- [ ] Backend sync endpoint working (test manually)
- [ ] No spike in crash reports
- [ ] Sync completion rate > 95%
- [ ] No user complaints about missing data
- [ ] Database performance acceptable

### **Week 1 Checklist**

- [ ] All staged rollout phases completed
- [ ] Sync health metrics stable
- [ ] No data integrity issues reported
- [ ] Contact picker working (no permission errors)
- [ ] Battery usage acceptable

### **Week 2 Checklist**

- [ ] Monitor for edge cases
- [ ] Review sync logs for patterns
- [ ] Optimize if needed
- [ ] Document lessons learned

---

## Rollback Procedures

### **Scenario 1: Critical Bug Found**

**Symptoms**: App crashes on sync, data loss, severe performance issues

**Action**:
1. Immediately rollback to previous version in Play Console
2. Pause rollout at current percentage
3. Investigate logs
4. Fix issue
5. Re-test thoroughly before re-deploying

### **Scenario 2: Sync Failures > 10%**

**Symptoms**: Many users reporting sync failures

**Action**:
1. Check backend logs for errors
2. Verify backend endpoints responding correctly
3. Check database indexes are present
4. If backend issue: fix backend, no app rollback needed
5. If app issue: rollback and investigate

### **Scenario 3: Data Integrity Issues**

**Symptoms**: Users seeing duplicate data, missing data after sync

**Action**:
1. IMMEDIATELY pause rollout
2. Investigate root cause
3. If backend issue: fix backend sync logic
4. If app issue: rollback app
5. Users may need to trigger "Force Full Sync" to recover

---

## Communication Plan

### **Internal Team**

- **Before Deployment**: Send email with deployment plan and timeline
- **During Deployment**: Slack channel for real-time updates
- **After Deployment**: Daily status reports for first week

### **Users**

- **App Update Notes**:
  ```
  Version X.X.X - What's New:
  - Improved sync reliability
  - Fixed issue where server changes weren't reflected in app
  - Added contact picker for phone numbers
  - Enhanced sync status display
  - Performance improvements
  ```

- **If Issues Arise**:
  ```
  "We're aware of sync issues and are working on a fix. 
   In the meantime, try: Settings > Force Full Sync.
   Your data is safe and will sync once issue is resolved."
  ```

---

## Database Migration Details

### **Current Schema Version**: 11

### **Migration Path**:
```
v3  → v8  : Add serverId, syncPending to Teachers, Batches, Students, Expenses
v8  → v9  : (skipped if doesn't exist)
v9  → v10 : (skipped if doesn't exist)
v10 → v11 : Add serverId, syncPending to FeeRecords
```

### **Testing Migration**:

```bash
# Test on fresh install (new user)
adb uninstall com.p4mindset.tutorials
adb install app-release.apk
# Should create v11 schema directly

# Test on upgrade (existing user with v3 database)
# Keep old version installed
adb install -r app-release.apk
# Should migrate v3 → v11
# All data preserved, new columns added
```

---

## Performance Benchmarks

### **Expected Sync Performance**:

```
Records Count | Expected Duration | Acceptable Duration | Alert If
--------------|-------------------|---------------------|----------
< 100         | < 1 second        | < 3 seconds         | > 5 seconds
100-500       | 1-3 seconds       | < 5 seconds         | > 10 seconds
500-1000      | 3-5 seconds       | < 8 seconds         | > 15 seconds
1000+         | 5-10 seconds      | < 15 seconds        | > 30 seconds
```

### **Database Query Performance**:

```sql
-- Should execute in < 100ms
EXPLAIN ANALYZE
SELECT * FROM students 
WHERE updated_at >= 1234567890 OR deleted_at >= 1234567890;

-- Verify indexes are being used
-- Look for "Index Scan" not "Seq Scan"
```

---

## Support & Troubleshooting

### **Common Issues**

#### **Issue 1: "Sync failed: Connection timeout"**
- **Cause**: Backend slow or down
- **Fix**: Check backend health, optimize queries, add caching

#### **Issue 2: "Duplicates appearing after sync"**
- **Cause**: syncPending not set to false after push
- **Fix**: Check SyncManager.pushLocalChanges() is marking records as synced

#### **Issue 3: "Deleted records still showing"**
- **Cause**: Backend not returning deleted records
- **Fix**: Update backend sync query to include `OR deleted_at >= lastSync`

#### **Issue 4: "Contact picker permission denied"**
- **Cause**: User denied permission
- **Fix**: User can manually type number, or go to Settings > Apps > Permissions to grant

---

## Success Criteria

Deployment is considered successful if:

- ✅ Sync completion rate > 95%
- ✅ Average sync duration < 5 seconds
- ✅ Crash-free rate > 99%
- ✅ No data integrity issues reported
- ✅ Server deletions properly reflected on mobile
- ✅ Offline mode works correctly
- ✅ No duplicate data created
- ✅ Battery usage acceptable
- ✅ User satisfaction maintained

---

## Documentation

### **Updated Documentation**:
- ✅ SYNC_ARCHITECTURE.md - Design specification
- ✅ TWO_WAY_SYNC_IMPLEMENTATION.md - Implementation details
- ✅ BACKEND_SYNC_SPECIFICATION.md - Backend requirements
- ✅ SYNC_TEST_PLAN.md - Testing procedures
- ✅ This file - Deployment guide

### **User-Facing Documentation**:
- In-app help text for sync status
- FAQ about "Force Full Sync" option
- Contact picker permission explanation

---

## Sign-Off

- [ ] **Developer**: Code complete and tested _______________
- [ ] **QA**: All tests passed _______________ 
- [ ] **Backend Team**: Endpoints deployed _______________
- [ ] **Database Admin**: Migration complete _______________
- [ ] **Product Owner**: Approved for release _______________
- [ ] **DevOps**: Monitoring configured _______________

**Deployment Date**: _______________

**Deployed By**: _______________

**Production Release Version**: _______________

---

## Appendix: Quick Reference

### **Useful Commands**

```bash
# Check app version
adb shell dumpsys package com.p4mindset.tutorials | grep versionName

# View sync logs
adb logcat -s SyncManager:D SyncHealthMonitor:D

# Force stop app
adb shell am force-stop com.p4mindset.tutorials

# Clear app data (test fresh install)
adb shell pm clear com.p4mindset.tutorials

# Monitor network traffic
adb shell tcpdump -i any -s 0 -w /sdcard/capture.pcap

# Export database for inspection
adb exec-out run-as com.p4mindset.tutorials cat databases/cims_database > local_database.db
```

### **Emergency Contacts**

- Backend Team: _______________
- Database Admin: _______________
- Mobile Team Lead: _______________
- Product Owner: _______________
- On-Call Engineer: _______________

---

**DEPLOYMENT STATUS**: ⬜ Not Started ⬜ In Progress ⬜ Completed ⬜ Rolled Back
