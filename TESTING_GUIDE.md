# Testing Guide - P4 Mindset Tutorials App

## ✅ Build Status
- **Build**: SUCCESSFUL ✅
- **APK**: `app/build/outputs/apk/debug/app-debug.apk` (20MB)
- **Backend**: Running at http://localhost:8000

## Backend API Status

### Available Endpoints
- ✅ `/api/auth/login` - User authentication
- ✅ `/api/auth/me` - Get current user info
- ✅ `/api/auth/register` - Register new users (Admin only)
- ✅ `/api/sync/pull` - Pull data from server
- ✅ `/api/sync/push/*` - Push data to server
- ✅ `/api/teachers` - Teachers CRUD
- ✅ `/api/students` - Students CRUD
- ✅ `/api/batches` - Batches CRUD
- ✅ `/api/fee-records` - Fee records CRUD
- ✅ `/api/attendance` - Attendance CRUD

### API Documentation
Full API docs available at: http://localhost:8000/docs

## Test Credentials

### Admin Account (Already exists in backend)
- **Username**: `admin`
- **Password**: `admin`
- **Role**: admin
- **Email**: admin@example.com

## Testing Steps

### 1. Install the App

**On Emulator:**
```bash
cd C:\Users\svishwa1\AndroidStudioProjects\P4MindsetTutorial
adb install app/build/outputs/apk/debug/app-debug.apk
```

**Or run from Android Studio:**
- Open the project in Android Studio
- Click Run ▶️ button
- Select your emulator/device

### 2. Test Authentication

1. **Launch the app** - Should show login screen
2. **Enter credentials**:
   - Username: `admin`
   - Password: `admin`
3. **Click Login** - Should:
   - Show loading indicator
   - Display success toast: "Welcome Administrator!"
   - Navigate to Dashboard

### 3. Test Dashboard

After login, you should see:
- ✅ Dashboard title in toolbar
- ✅ Sync status (shows "Not synced yet" initially)
- ✅ Sync button
- ✅ Navigation drawer (hamburger menu icon)
- ✅ Logout button (top right)
- ✅ 6 module cards:
  - Students
  - Teachers
  - Batches
  - Attendance
  - Fees
  - Reports

### 4. Test Data Sync

1. **Click "Sync with Server" button**
   - Should show "Syncing..." message
   - If successful: Shows sync timestamp
   - If no data: Shows "Synced 0 teachers, 0 batches..." message

### 5. Test Navigation

**Via Navigation Drawer:**
1. Click hamburger menu icon (☰)
2. Drawer should slide in showing:
   - App name/logo
   - Menu items (Dashboard, Students, Teachers, etc.)
   - Current page highlighted
3. Click any menu item to navigate

**Via Module Cards:**
1. Click any card on dashboard
2. Should navigate to respective module

### 6. Test Logout

**Method 1 - Toolbar button:**
1. Click logout button (top right)
2. Should show confirmation dialog
3. Click "Yes"
4. Should clear session and return to login

**Method 2 - Navigation drawer:**
1. Open drawer
2. Click "Logout" menu item
3. Should show confirmation and logout

### 7. Test Session Persistence

1. Login to the app
2. Navigate to Dashboard
3. Close the app completely
4. Reopen the app
5. Should stay logged in (skip login, go to Dashboard)

### 8. Test Session Expiry

1. Login to the app
2. Close app
3. Wait for JWT token to expire (configured in backend)
4. Reopen app
5. API calls should fail with 401
6. App should redirect to login

## Backend Data Population (Optional)

The backend currently has no test data. To populate:

### Option 1: Use the Android app
1. Login to app
2. Navigate to each module (Teachers, Students, etc.)
3. Use the "+" button to add new records
4. Data will be stored locally in Room DB
5. Click "Sync" to push to backend

### Option 2: Use backend API directly
```bash
# Get auth token
TOKEN=$(curl -s -X POST http://localhost:8000/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"admin","password":"admin"}' | \
  python -c "import sys,json; print(json.load(sys.stdin)['access_token'])")

# Create a teacher
curl -X POST http://localhost:8000/api/teachers \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "name": "John Doe",
    "subject": "Mathematics",
    "contact_number": "1234567890",
    "salary": 50000,
    "date_of_joining": 1774287000000,
    "created_at": 1774287000000,
    "updated_at": 1774287000000
  }'
```

## Network Configuration

### Emulator Access
- Backend URL in app: `http://10.0.2.2:8000`
- This maps to `localhost:8000` on your host machine

### Physical Device Testing
If testing on a physical device:
1. Get your computer's local IP: `ipconfig` (Windows) or `ifconfig` (Mac/Linux)
2. Update `RetrofitClient.kt`:
   ```kotlin
   private const val BASE_URL = "http://YOUR_IP:8000/"
   ```
3. Ensure backend allows CORS from all origins
4. Rebuild the app

## Troubleshooting

### Login fails with "Connection error"
- ✅ Check backend is running: `curl http://localhost:8000/health`
- ✅ Check emulator can reach backend: `adb shell curl http://10.0.2.2:8000/health`
- ✅ Check Logcat for detailed error messages

### "Invalid username or password"
- ✅ Verify credentials: username=`admin`, password=`admin`
- ✅ Check backend user exists
- ✅ Try creating new user via bootstrap endpoint

### Sync fails
- ✅ Ensure you're logged in (token is valid)
- ✅ Check network connectivity
- ✅ Check Logcat for API error responses

### App crashes on module navigation
- ✅ Check if activity is declared in AndroidManifest.xml
- ✅ Check Logcat for crash stack trace
- ✅ Some modules may not be fully implemented yet

## Expected Behavior

### Working Features ✅
- Login/Logout with backend authentication
- Session management
- JWT token storage and automatic inclusion in requests
- Navigation drawer
- Toolbar with page titles
- Sync functionality
- Dashboard module cards
- Role-based permissions (stored in SessionManager)

### Data Flow
1. User logs in → JWT token stored in SharedPreferences
2. User performs CRUD operations → Data saved to Room database
3. User clicks Sync → App pushes local changes to backend
4. Backend processes and stores data in PostgreSQL
5. App pulls latest data from backend
6. App updates Room database with synced data

## Next Steps for Development

1. Implement remaining module activities (if not done)
2. Test CRUD operations in each module
3. Test offline mode (work without network)
4. Test conflict resolution during sync
5. Add data validation and error handling
6. Implement soft delete recovery UI
7. Add search and filter functionality
8. Generate PDF reports
