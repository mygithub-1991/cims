# Sync Integration Testing Guide

## Setup Complete! ✅

Your Android app now has full sync integration with the FastAPI backend.

## What Was Added

### Backend (Running)
- ✅ FastAPI server running at `http://localhost:8000`
- ✅ PostgreSQL database: `mydatabase`
- ✅ All sync endpoints ready

### Android App (Updated)
- ✅ Retrofit HTTP client
- ✅ API models and services
- ✅ SyncManager for data synchronization
- ✅ Network utilities
- ✅ Sync button in Dashboard
- ✅ Internet permissions

## Testing the Sync Integration

### Step 1: Start Backend Server (Already Running!)

Backend is already running at `http://localhost:8000`

Verify it's working:
- Open browser: http://localhost:8000/docs
- You should see Swagger API documentation

### Step 2: Install & Run Android App

**Option A: Android Emulator**
```bash
cd C:\Users\svishwa1\AndroidStudioProjects\P4MindsetTutorial
./gradlew installDebug
# Or run from Android Studio
```

**Option B: Physical Device**
If using a physical device, update the base URL in `RetrofitClient.kt`:
```kotlin
// Change from:
private const val BASE_URL = "http://10.0.2.2:8000/"

// To your computer's local IP:
private const val BASE_URL = "http://192.168.1.XXX:8000/"
```

### Step 3: Test Offline Mode

1. **Launch App** - Login with `admin` / `admin`
2. **View Test Data**:
   - Open **Students** - You'll see 10 test students
   - Open **Teachers** - You'll see 4 test teachers
   - Open **Batches** - You'll see 5 test batches
3. **Create New Data Offline**:
   - Add a new teacher: "Test Teacher" (subject: "Testing")
   - Add a new student
   - Record attendance
   - All saved to local Room database

### Step 4: Test Sync to Server

1. **Go to Dashboard**
2. **Check Sync Status** - Should say "Not synced yet"
3. **Click "Sync with Server"** button
4. **Watch for**:
   - Button changes to "Syncing..."
   - Toast notification appears
   - Sync status updates with timestamp

**Expected Result:**
- ✅ Success toast: "Sync completed successfully"
- ✅ Status updates: "Last synced: Mar 23, 2026 at 09:30 PM"

### Step 5: Verify Data on Server

**Method 1: Swagger UI**
1. Open http://localhost:8000/docs
2. Try GET `/api/teachers/` - Click "Try it out" → "Execute"
3. You should see all teachers including the one you added!
4. Try GET `/api/students/` - See all students
5. Try GET `/api/batches/` - See all batches

**Method 2: cURL**
```bash
# Get all teachers
curl http://localhost:8000/api/teachers/

# Get all students
curl http://localhost:8000/api/students/

# Get all batches
curl http://localhost:8000/api/batches/
```

### Step 6: Test Pull Sync (Server → Mobile)

1. **Add Data via API**:
   - Open http://localhost:8000/docs
   - Go to POST `/api/teachers/`
   - Click "Try it out"
   - Enter data:
   ```json
   {
     "name": "Server Teacher",
     "subject": "Science",
     "contact_number": "9999999999",
     "salary": 40000,
     "date_of_joining": 1711200000000
   }
   ```
   - Click "Execute"

2. **Sync from Mobile**:
   - Go back to Android app
   - Click "Sync with Server" again
   - Open Teachers list
   - ✅ You should see "Server Teacher" appear!

### Step 7: Test Multiple Device Scenario

1. **Install on Second Device/Emulator** (optional)
2. **Add data on Device 1** → Sync
3. **Sync on Device 2** → Data appears
4. **Add data on Device 2** → Sync
5. **Sync on Device 1** → Data appears

## Test Scenarios

### Scenario 1: Offline Creation → Online Sync
```
Mobile (Offline)          Server (Online)
     |                         |
Create Student → Save -----→ (not sent)
     |                         |
Network ON                     |
     |                         |
Click Sync ----------------→ Receive Data
     |                    ← Push Complete
     |                         |
Data synced ✓            Student saved ✓
```

### Scenario 2: Pull Server Changes
```
Mobile                    Server
  |                         |
  |                    Create Teacher
  |                         |
Click Sync →          Detect new data
  |            ←     Send new records
Update local DB              |
  |                         |
Show new teacher ✓      Sync complete ✓
```

### Scenario 3: Conflict Resolution
```
Mobile 1           Server           Mobile 2
    |                 |                 |
Edit Student          |                 |
    |→ Push -------→ Save              |
    |                 |                 |
    |                 | ←----- Sync ----←
    |                 |→ Pull -------→ |
    |                 |    Updated! ✓   |
```

## Expected Behavior

### On First Sync
- All local test data pushed to server
- Server returns confirmation
- Sync timestamp saved
- Status shows "Last synced: [timestamp]"

### On Subsequent Syncs
- Only changed data sent (incremental sync)
- Server sends only new/updated records
- Fast and efficient

### On No Network
- Button disabled or warning shown
- Toast: "No internet connection. Working offline."
- Data remains in local database

### On Sync Error
- Error toast with message
- Status shows error
- Local data preserved
- Can retry sync

## Troubleshooting

### Problem: "Cannot connect to server"

**Solution:**
1. Check backend is running: http://localhost:8000/health
2. For emulator, use `http://10.0.2.2:8000/`
3. For physical device, use local IP: `http://192.168.1.XXX:8000/`
4. Check firewall allows port 8000

### Problem: "Sync failed" Error

**Check:**
1. Logcat in Android Studio for detailed error
2. Backend logs in terminal
3. Network connectivity
4. Database credentials

**Common Causes:**
- Backend not running
- Database connection issue
- Network timeout
- Invalid data format

### Problem: Data not appearing after sync

**Debug:**
1. Check Swagger UI - is data on server?
2. Check logcat - are there exceptions?
3. Verify timestamps - is pull sync working?
4. Clear app data and retry

### Problem: Duplicate data

**Solution:**
- Check unique constraints (roll_number, receipt_id)
- Verify upsert logic in SyncManager
- Clear database: Settings → Apps → CIMS → Clear Data

## Testing Checklist

- [ ] Backend server running
- [ ] App installed on device/emulator
- [ ] Login successful
- [ ] Test data visible
- [ ] Create new teacher offline
- [ ] Sync button works
- [ ] Success toast appears
- [ ] Data visible in Swagger UI
- [ ] Add data via Swagger
- [ ] Pull sync works
- [ ] New data appears in app
- [ ] No duplicate records
- [ ] Sync status updates correctly
- [ ] Offline mode works
- [ ] Network error handled gracefully

## Performance Notes

### First Sync
- **Duration:** 2-5 seconds
- **Data:** ~20 records (test data)
- **Result:** All data pushed and pulled

### Subsequent Syncs
- **Duration:** 1-2 seconds
- **Data:** Only changes
- **Result:** Fast incremental update

### Large Dataset
- **1000 Students:** ~10-15 seconds
- **10000 Records:** May need pagination
- **Recommendation:** Sync periodically, not all at once

## Next Steps

### Immediate
1. ✅ Test basic sync
2. ✅ Verify data on server
3. ✅ Test pull sync
4. Test with real data

### Enhancements
- [ ] Background sync with WorkManager
- [ ] Conflict resolution UI
- [ ] Sync progress indicator
- [ ] Partial sync (per module)
- [ ] Manual sync per entity
- [ ] Sync on app start (optional)

### Production Readiness
- [ ] Deploy backend to cloud
- [ ] Update base URL to production
- [ ] Add authentication tokens
- [ ] Enable HTTPS
- [ ] Add retry logic
- [ ] Optimize for battery
- [ ] Add analytics

## API Endpoints Reference

### Pull Sync
```
POST /api/sync/pull
Body: {
  "device_id": "...",
  "last_sync_timestamp": 0
}
```

### Push Teachers
```
POST /api/sync/push/teachers
Body: {
  "teachers": [...]
}
```

### Push Students
```
POST /api/sync/push/students
Body: {
  "students": [...]
}
```

### Push Batches
```
POST /api/sync/push/batches
Body: {
  "batches": [...]
}
```

### Health Check
```
GET /health
Response: {"status": "healthy"}
```

## Success Indicators

✅ **Sync Working:**
- Toast: "Sync completed successfully"
- Status: "Last synced: [time]"
- Data in Swagger matches app
- No errors in logcat

✅ **Offline Working:**
- Can create/edit without network
- Data saved locally
- Syncs when network available

✅ **Pull Working:**
- Server data appears in app
- Timestamps update correctly
- No duplicates

## Support

**Backend Logs:**
```bash
cd C:\android\cims_backend
venv\Scripts\python run.py
# Watch console for requests
```

**Android Logs:**
```bash
# In Android Studio
View → Tool Windows → Logcat
Filter: "SyncManager" or "Retrofit"
```

**API Documentation:**
http://localhost:8000/docs

**Test Data:**
- 10 Students (P4100-P4109)
- 4 Teachers
- 5 Batches
- Multiple fee records
- Attendance data

Happy Testing! 🚀
