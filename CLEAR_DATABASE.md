# Clear Database After Migration Fix

The migration has been fixed, but your device has a database in a bad state. Here's how to clear it:

## Option 1: Clear App Data (Recommended)

### Via Android Studio:
1. Run → Edit Configurations
2. Select your app configuration
3. Go to "Miscellaneous" tab
4. Check "Clear app data on launch"
5. Run the app again

### Via Device Settings:
1. Settings → Apps → P4 Mindset Tutorials
2. Storage → Clear Storage / Clear Data
3. Run the app again

### Via ADB:
```bash
adb shell pm clear com.p4mindset.tutorials
```

## Option 2: Uninstall and Reinstall

```bash
# Uninstall
adb uninstall com.p4mindset.tutorials

# Then run from Android Studio
```

## Option 3: Delete Database File Directly

```bash
adb shell
cd /data/data/com.p4mindset.tutorials/databases/
rm coaching_database*
exit
```

## What Was Fixed

The migration now properly:
1. ✅ Adds soft delete columns to all tables
2. ✅ Recreates `fee_records` and `attendance` tables with `NO_ACTION` foreign keys
3. ✅ Preserves all existing data during migration
4. ✅ Uses consistent timestamp for all records

## After Clearing

The app will create a fresh database at version 3 with:
- All soft delete columns
- NO_ACTION foreign keys
- Proper audit timestamps

No further migration issues should occur.
