# 📊 Data Sync Guide - Android App ↔ Neon Database

## 🔍 Understanding the Issue

When you add a teacher (or any data) in the Android app, it's stored **locally** in the device's Room database. This data is **NOT automatically synced** to the Neon cloud database.

### Current Architecture

```
┌─────────────────────┐         ┌──────────────────┐         ┌────────────────┐
│   Android App       │◄───────►│   Backend API    │◄───────►│ Neon Database  │
│  (Room Database)    │  Sync   │  (FastAPI)       │  SQL    │  (PostgreSQL)  │
└─────────────────────┘         └──────────────────┘         └────────────────┘
        LOCAL                       localhost:8000              CLOUD (Singapore)
```

### What Happens When You Add a Teacher

1. ✅ **Added to Android app** → Saved in local Room database
2. ❌ **NOT in Neon DB** → Data stays local until you sync
3. ⏳ **Sync Required** → Manual sync pushes data to cloud

---

## ✅ Solution 1: Use Sync Button (Recommended)

### Steps to Sync Data

1. **Open Android App** → Go to Dashboard
2. **Look for "Sync with Server" button** (usually at top of dashboard)
3. **Click Sync Button**
   - Status will show "Syncing..."
   - App will push local data to backend
   - Backend will save to Neon database
4. **Wait for Success Message**
   - Toast: "Sync completed successfully"
5. **Verify in Database**
   ```bash
   curl http://localhost:8000/api/teachers/
   ```

### Important Notes

- ⚠️ **Internet Required**: Sync needs active internet connection
- ⚠️ **Backend Must Be Running**: Backend API must be accessible
- ⚠️ **Emulator Connection**: If using emulator, backend should be on localhost:8000

---

## ✅ Solution 2: Add Data Directly via API

If you need immediate database access, add data directly to the backend:

### Add Teacher via API

```bash
curl -X POST http://localhost:8000/api/teachers/ \
  -H "Content-Type: application/json" \
  -d '{
    "name": "John Doe",
    "subject": "Mathematics",
    "contact_number": "9876543210",
    "salary": 50000,
    "date_of_joining": 1775033046000
  }'
```

### Add Batch via API

```bash
curl -X POST http://localhost:8000/api/batches/ \
  -H "Content-Type: application/json" \
  -d '{
    "name": "Math 10th Grade",
    "time": "10:00 AM - 11:30 AM",
    "teacher_id": 1
  }'
```

### Add Student via API

```bash
curl -X POST http://localhost:8000/api/students/ \
  -H "Content-Type: application/json" \
  -d '{
    "roll_number": "P4100",
    "name": "Rahul Sharma",
    "contact_number": "9876543211",
    "total_fees": 15000,
    "paid_fees": 0,
    "batch_id": 1,
    "payment_mode": "Installments",
    "installment_type": "Monthly",
    "referred_by": null,
    "board": "CBSE",
    "school_id": 2
  }'
```

### Then Pull to Android App

After adding data via API:
1. Open Android app
2. Click "Sync with Server" button
3. Data will be pulled from Neon DB to local Room DB
4. You'll see the new data in the app

---

## ✅ Solution 3: Automatic Sync (Advanced)

To enable automatic background sync, you would need to implement:

1. **WorkManager** for periodic background sync
2. **Sync on Add/Edit** - Trigger sync after each data modification
3. **Foreground Service** for continuous sync monitoring

**Note**: This is not currently implemented in the app.

---

## 🔧 Troubleshooting

### Issue: "Cannot connect to server"

**Cause**: Backend API is not accessible from Android device/emulator

**Solutions**:

1. **Check Backend Status**
   ```bash
   curl http://localhost:8000/health
   ```
   Should return: `{"status":"healthy"}`

2. **Emulator Configuration**
   - Emulator uses `10.0.2.2` to access host's localhost
   - Current app configuration: `http://10.0.2.2:8000/`
   - This should work if backend is running on localhost:8000

3. **Physical Device Configuration**
   - Device can't access localhost
   - Options:
     - Use your computer's local IP (e.g., `192.168.1.100:8000`)
     - Deploy backend to cloud and update BASE_URL
     - Use ngrok to expose local backend

### Issue: "No internet connection"

**Cause**: Android device/emulator has no internet access

**Solutions**:

1. Check emulator's internet connection
2. Restart emulator with network enabled
3. For physical device, check WiFi/mobile data

### Issue: Data shows in app but not in Neon DB

**Cause**: Sync hasn't been performed

**Solution**: Click "Sync with Server" button on Dashboard

### Issue: Data shows in Neon DB but not in app

**Cause**: Need to pull data from backend

**Solution**: Click "Sync with Server" button - it pulls AND pushes data

---

## 📋 Verification Checklist

Use this checklist to verify your setup:

### Backend Status
- [ ] Backend running on localhost:8000
- [ ] Health check responds: `curl http://localhost:8000/health`
- [ ] API docs accessible: http://localhost:8000/docs
- [ ] Connected to Neon database

### Android App Status
- [ ] App installed and running
- [ ] Can add teachers/students locally
- [ ] Sync button visible on Dashboard
- [ ] Internet connection available

### Sync Test
- [ ] Add a teacher in Android app
- [ ] Click "Sync with Server" button
- [ ] See success toast message
- [ ] Verify teacher in backend: `curl http://localhost:8000/api/teachers/`
- [ ] Teacher appears in Neon database ✅

---

## 🎯 Quick Test Workflow

### Test 1: Android → Neon (Push)

1. Open Android app
2. Add teacher: "Test Teacher 1"
3. Go to Dashboard
4. Click "Sync with Server"
5. Check backend:
   ```bash
   curl http://localhost:8000/api/teachers/
   ```
6. ✅ Should see "Test Teacher 1"

### Test 2: Neon → Android (Pull)

1. Add teacher via API:
   ```bash
   curl -X POST http://localhost:8000/api/teachers/ \
     -H "Content-Type: application/json" \
     -d '{"name":"API Teacher","subject":"Science","contact_number":"9999999999","salary":60000,"date_of_joining":1775033046000}'
   ```
2. Open Android app
3. Go to Dashboard
4. Click "Sync with Server"
5. Go to Teachers list
6. ✅ Should see "API Teacher"

---

## 💡 Best Practices

### For Development/Testing

1. **Use API for Initial Setup**
   - Add schools, teachers, batches via API
   - These are master data that don't change often
   - Then sync to Android app

2. **Use Android App for Daily Operations**
   - Add students, mark attendance, record fees
   - Sync periodically to backup to cloud

3. **Regular Syncs**
   - Sync at start of day
   - Sync after major data entry
   - Sync before closing app

### For Production

1. **Deploy Backend to Cloud**
   - Use Render, Railway, or similar
   - Update Android BASE_URL to cloud URL

2. **Enable Background Sync**
   - Implement WorkManager for automatic sync
   - Sync every hour or on WiFi connection

3. **Conflict Resolution**
   - Handle cases where data is modified on both sides
   - Implement "last write wins" or conflict UI

---

## 📊 Current Neon Database Status

As of now:

```bash
# Check all tables
curl http://localhost:8000/api/schools/    # 4 schools
curl http://localhost:8000/api/teachers/   # 1 test teacher (added via API)
curl http://localhost:8000/api/batches/    # 0 batches
curl http://localhost:8000/api/students/   # 0 students
```

---

## 🚀 Next Steps

### Immediate Action Required

**Add the teacher you created in the app to Neon DB:**

1. Open Android app
2. Go to Dashboard  
3. Click **"Sync with Server"** button
4. Wait for "Sync completed successfully"
5. Verify:
   ```bash
   curl http://localhost:8000/api/teachers/
   ```

### For Ongoing Use

1. **Sync Daily**: Click sync button once per day
2. **Sync After Bulk Entry**: After adding multiple records
3. **Monitor Sync Status**: Check "Last synced" timestamp on Dashboard

---

## 📞 Support Commands

### Check if teacher exists locally (Android)
- Go to Teachers list in app
- You should see the teacher there

### Check if teacher exists on backend
```bash
curl http://localhost:8000/api/teachers/
```

### Check last sync time
- Look at Dashboard → "Last synced: [timestamp]"

### Force sync
- Dashboard → Click "Sync with Server" button

---

## Summary

**Your Situation:**
- ✅ Added teacher in Android app (stored locally)
- ❌ Teacher NOT in Neon database (not synced yet)

**Solution:**
1. Open Android app → Dashboard
2. Click "Sync with Server" button
3. Teacher will appear in Neon database

**Alternative:**
- Add teachers directly via API (see Solution 2)
- Then pull to app with sync button

---

**The data IS saved - it's just in two separate places that need to be synchronized!**
