# Navigation Drawer Implementation Guide

## Overview

A left navigation drawer has been added to provide easy access to all app features from anywhere. The drawer shows:
- Dashboard
- Students
- Teachers
- Batches
- Attendance
- Fees
- Reports
- Recovery (Admin section)
- Logout

## Implementation

### Base Class Created

`BaseNavigationActivity` - All activities should extend this instead of `AppCompatActivity` to get consistent navigation.

### Files Added

1. **`BaseNavigationActivity.kt`** - Base class with drawer functionality
2. **`drawer_menu.xml`** - Menu items for the drawer
3. **`nav_header.xml`** - Header layout with app branding
4. **`activity_dashboard_with_drawer.xml`** - Example layout with drawer

### How to Add Drawer to an Activity

#### Step 1: Update the Activity Class

Change from:
```kotlin
class StudentListActivity : AppCompatActivity() {
```

To:
```kotlin
class StudentListActivity : BaseNavigationActivity() {
```

#### Step 2: Update the Layout

Wrap your existing layout with `DrawerLayout`:

**Before:**
```xml
<?xml version="1.0" encoding="utf-8"?>
<androidx.coordinatorlayout.widget.CoordinatorLayout>
    <Toolbar android:id="@+id/toolbar" />
    <!-- Your content here -->
</androidx.coordinatorlayout.widget.CoordinatorLayout>
```

**After:**
```xml
<?xml version="1.0" encoding="utf-8"?>
<androidx.drawerlayout.widget.DrawerLayout
    xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:app="http://schemas.android.com/apk/res-auto"
    android:id="@+id/drawer_layout"
    android:layout_width="match_parent"
    android:layout_height="match_parent">

    <!-- Main content (your existing layout) -->
    <androidx.coordinatorlayout.widget.CoordinatorLayout
        android:layout_width="match_parent"
        android:layout_height="match_parent">

        <Toolbar android:id="@+id/toolbar" />
        <!-- Your content here -->

    </androidx.coordinatorlayout.widget.CoordinatorLayout>

    <!-- Navigation Drawer -->
    <com.google.android.material.navigation.NavigationView
        android:id="@+id/nav_view"
        android:layout_width="wrap_content"
        android:layout_height="match_parent"
        android:layout_gravity="start"
        app:headerLayout="@layout/nav_header"
        app:menu="@menu/drawer_menu" />

</androidx.drawerlayout.widget.DrawerLayout>
```

#### Step 3: Setup in onCreate()

Add this after `setContentView()`:
```kotlin
override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    setContentView(R.layout.activity_student_list) // Your layout

    // Setup navigation drawer
    setupNavigationDrawer(R.id.toolbar) // Pass your toolbar ID

    // Rest of your onCreate code...
}
```

## Complete Example

### StudentListActivity.kt
```kotlin
package com.p4mindset.tutorials

import android.content.Intent
import android.os.Bundle
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.floatingactionbutton.FloatingActionButton
import kotlinx.coroutines.launch

class StudentListActivity : BaseNavigationActivity() {

    private lateinit var recyclerView: RecyclerView
    private lateinit var adapter: StudentAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_student_list_with_drawer)

        // Setup navigation drawer
        setupNavigationDrawer(R.id.toolbar)

        // Rest of your code...
        recyclerView = findViewById(R.id.recyclerViewStudents)
        recyclerView.layoutManager = LinearLayoutManager(this)

        findViewById<FloatingActionButton>(R.id.fabAddStudent).setOnClickListener {
            startActivity(Intent(this, AddStudentActivity::class.java))
        }
    }

    override fun onResume() {
        super.onResume()
        loadStudents()
    }

    // Rest of your activity code...
}
```

## Features

### Automatic Highlighting
The current screen is automatically highlighted in the drawer menu.

### Back Button Handling
- Pressing back closes the drawer if it's open
- Otherwise, performs normal back navigation

### Navigation
- Clicking a menu item navigates to that screen
- Won't recreate the activity if you're already on that screen
- Logout clears the back stack and returns to login

### Disable Drawer (Optional)
For activities where drawer shouldn't be accessible (like Add forms):
```kotlin
override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    setContentView(R.layout.activity_add_student)

    setupNavigationDrawer(R.id.toolbar)
    setDrawerEnabled(false) // Disable drawer on this screen
}
```

## Migration Checklist

For each activity that should have the drawer:

- [ ] Change to extend `BaseNavigationActivity`
- [ ] Wrap layout with `DrawerLayout`
- [ ] Add `NavigationView` to layout
- [ ] Call `setupNavigationDrawer(R.id.toolbar)` in `onCreate()`
- [ ] Remove any custom logout buttons (now in drawer)
- [ ] Test navigation to/from this activity

## Activities to Update

1. ✅ `DashboardActivity` - Already done
2. [ ] `StudentListActivity`
3. [ ] `TeacherListActivity`
4. [ ] `BatchListActivity`
5. [ ] `AttendanceActivity`
6. [ ] `FeeActivity`
7. [ ] `ReportsActivity`
8. [ ] `RecoveryActivity`

*Note: Add forms (AddStudent, AddTeacher, AddBatch) should NOT have the drawer - keep them as regular activities.*

## Customization

### Change Menu Items
Edit `res/menu/drawer_menu.xml`

### Change Header
Edit `res/layout/nav_header.xml`

### Change Header Info Dynamically
Override `setupNavigationHeader()` in your activity:
```kotlin
private fun setupNavigationHeader() {
    val headerView = navigationView.getHeaderView(0)
    val tvName = headerView.findViewById<TextView>(R.id.nav_header_title)
    tvName.text = "Welcome, Admin"
}
```

### Add Icons
Replace default Android icons with custom icons in `drawer_menu.xml`:
```xml
<item
    android:id="@+id/nav_students"
    android:icon="@drawable/ic_student"
    android:title="Students" />
```

## Benefits

✅ Consistent navigation across all screens
✅ Quick access to any module from anywhere
✅ Professional Material Design look
✅ Better UX than toolbar-only navigation
✅ Automatic menu highlighting
✅ Built-in back button handling
✅ Easy to add new menu items

## Troubleshooting

### Drawer not showing
- Ensure layout has `android:id="@+id/drawer_layout"`
- Ensure NavigationView has `android:id="@+id/nav_view"`
- Call `setupNavigationDrawer()` after `setContentView()`

### Toolbar not showing hamburger icon
- Ensure you're calling `setupNavigationDrawer()` with correct toolbar ID
- Ensure toolbar is defined in your layout

### Navigation not working
- Ensure activity is registered in `AndroidManifest.xml`
- Check that menu item IDs match in `drawer_menu.xml` and `BaseNavigationActivity`

### Drawer overlapping content
- Ensure main content is first child of DrawerLayout
- Ensure NavigationView is second child with `android:layout_gravity="start"`
