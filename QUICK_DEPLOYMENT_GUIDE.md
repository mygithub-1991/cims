# Quick Deployment Guide

## Backend Deployment

### 1. Run Database Migration
```bash
cd C:\android\cims_backend
alembic upgrade head
```

Expected output:
```
INFO  [alembic.runtime.migration] Running upgrade 20260401_000005 -> 20260401_000006, add expenses table
```

### 2. Start Backend Server
```bash
cd C:\android\cims_backend
uvicorn app.main:app --reload --host 0.0.0.0 --port 8000
```

Backend will be available at: `http://localhost:8000`

---

## Android App Deployment

### 1. Build APK
```bash
cd C:\Users\svishwa1\AndroidStudioProjects\P4MindsetTutorial
./gradlew assembleDebug
```

### 2. Install on Device
```bash
adb install app/build/outputs/apk/debug/app-debug.apk
```

---

## Testing the New Features

### Test Attendance Reports
1. Open app → Go to Attendance
2. Click "View Reports" button
3. Try all 3 tabs:
   - By Batch
   - By Student
   - By Date
4. Test date range filtering

### Test Expense Module
1. Open app → Go to Dashboard
2. Click "Expenses" card
3. Click FAB (+) to add expense
4. Fill form and save
5. Verify it appears in list
6. Click "View Reports" button
7. Test both report views:
   - By Date
   - By Category

---

## API Testing

### Test Attendance API
```bash
# Get attendance with date range
curl -X GET "http://localhost:8000/api/attendance/?start_date=1710000000000&end_date=1720000000000" \
  -H "Authorization: Bearer YOUR_TOKEN"

# Get batch attendance
curl -X GET "http://localhost:8000/api/attendance/by-batch/1?start_date=1710000000000&end_date=1720000000000" \
  -H "Authorization: Bearer YOUR_TOKEN"

# Get statistics
curl -X GET "http://localhost:8000/api/attendance/stats/summary?batch_id=1&start_date=1710000000000&end_date=1720000000000" \
  -H "Authorization: Bearer YOUR_TOKEN"
```

### Test Expense API
```bash
# Create expense
curl -X POST "http://localhost:8000/api/expenses/" \
  -H "Authorization: Bearer YOUR_TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "category": "Rent",
    "description": "Office rent for January",
    "amount": 15000.00,
    "expense_date": 1710000000000,
    "payment_method": "Bank Transfer",
    "vendor_name": "Landlord Name",
    "receipt_number": "RENT-001"
  }'

# Get all expenses
curl -X GET "http://localhost:8000/api/expenses/" \
  -H "Authorization: Bearer YOUR_TOKEN"

# Get expense statistics
curl -X GET "http://localhost:8000/api/expenses/summary/stats?start_date=1710000000000&end_date=1720000000000" \
  -H "Authorization: Bearer YOUR_TOKEN"
```

---

## Sync Testing

1. Turn OFF internet on device
2. Add 2-3 expenses offline
3. Turn ON internet
4. Wait 5 seconds
5. Check Dashboard - should show "🔄 Syncing now..."
6. Verify expenses appear in backend:
```bash
curl -X GET "http://localhost:8000/api/expenses/" \
  -H "Authorization: Bearer YOUR_TOKEN"
```

---

## Verification Checklist

- [ ] Backend migration successful
- [ ] Backend API running
- [ ] Android app installed
- [ ] Attendance reports loading
- [ ] Expense CRUD operations working
- [ ] Reports generating correctly
- [ ] Auto-sync functioning
- [ ] Offline mode working

---

## Troubleshooting

### Backend Issues
**Problem**: Migration fails  
**Solution**: Check database connection in `.env` file

**Problem**: API returns 401  
**Solution**: Login first to get auth token

### Android Issues
**Problem**: Build fails  
**Solution**: Run `./gradlew clean` then `./gradlew assembleDebug`

**Problem**: Sync not working  
**Solution**: Check backend URL in `RetrofitClient.kt`

---

## Quick Links

- API Docs: http://localhost:8000/docs
- Health Check: http://localhost:8000/health
- Main Summary: `ATTENDANCE_AND_EXPENSE_IMPLEMENTATION.md`
