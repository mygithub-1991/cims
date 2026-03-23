# Quick Fix for Migration Crash

## Problem
App crashes with migration error because existing database has old schema.

## Fastest Solution (Choose One)

### Option A: Clear App Data (No Code Changes)
```bash
adb shell pm clear com.p4mindset.tutorials
```
Then run the app - it will create fresh database at v3.

### Option B: Temporarily Enable Destructive Migration (For Testing Only)

1. Open `app/src/main/java/com/p4mindset/tutorials/AppDatabase.kt`
2. Find line 107 (the commented `.fallbackToDestructiveMigration()`)
3. Uncomment it temporarily:
```kotlin
.fallbackToDestructiveMigration() // TEMP: Remove before production!
```
4. Run the app - database will be recreated
5. **IMPORTANT**: Comment it back out before committing!

### Option C: Use Android Studio
1. Run → Edit Configurations
2. Miscellaneous tab → Check "Clear app data on launch"
3. Run the app

## After Fix

Once the database is cleared and recreated at version 3, the migration will work properly for future upgrades.

## For Production

**Never** ship with `.fallbackToDestructiveMigration()` uncommented! The proper migration from v2 to v3 is already in place and will work for real user upgrades.

This crash only happens during development when testing the migration multiple times.
