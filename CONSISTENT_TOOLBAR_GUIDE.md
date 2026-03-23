# Consistent Toolbar Implementation Guide

## Overview

All pages now have a consistent sticky top bar with:
- ✅ Page title on the left
- ✅ Hamburger menu icon (☰) for navigation drawer
- ✅ Logout button on the right
- ✅ Consistent styling across all screens
- ✅ Material Design elevation/shadow

## Implementation

### Common Toolbar Layout

Created `toolbar_common.xml` - a reusable toolbar that can be included in all layouts:

```xml
<include layout="@layout/toolbar_common" />
```

This toolbar includes:
- Material Design styling
- Primary color background
- White text and icons
- Logout button on the right
- Proper elevation/shadow

### BaseNavigationActivity Enhanced

The base class now handles:
1. **Page Title** - Set via parameter
2. **Logout Button** - Automatic setup with confirmation dialog
3. **Navigation Drawer** - Hamburger menu integration
4. **Consistent Behavior** - Same across all screens

### Usage in Activities

#### Step 1: Extend BaseNavigationActivity

```kotlin
class StudentListActivity : BaseNavigationActivity() {
```

#### Step 2: Use Layout with Drawer

Your layout should have:
```xml
<androidx.drawerlayout.widget.DrawerLayout>
    <androidx.coordinatorlayout.widget.CoordinatorLayout>
        <!-- Include common toolbar -->
        <include layout="@layout/toolbar_common" />

        <!-- Your content here -->

    </androidx.coordinatorlayout.widget.CoordinatorLayout>

    <com.google.android.material.navigation.NavigationView ... />
</androidx.drawerlayout.widget.DrawerLayout>
```

#### Step 3: Setup in onCreate()

```kotlin
override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    setContentView(R.layout.activity_student_list_with_drawer)

    // Setup navigation drawer with page title
    setupNavigationDrawer(R.id.toolbar, "Students")

    // Rest of your code...
}
```

## Page Titles

Use these titles for consistency:

| Activity | Title |
|----------|-------|
| DashboardActivity | "Dashboard" |
| StudentListActivity | "Students" |
| TeacherListActivity | "Teachers" |
| BatchListActivity | "Batches" |
| AttendanceActivity | "Attendance" |
| FeeActivity | "Fees" |
| ReportsActivity | "Reports" |
| RecoveryActivity | "Recovery" |
| AddStudentActivity | "Add Student" |
| AddTeacherActivity | "Add Teacher" |
| AddBatchActivity | "Add Batch" |

## Features

### 1. Sticky Toolbar
- Always visible at the top
- Doesn't scroll away with content
- Consistent height across all screens

### 2. Logout Confirmation
Clicking logout shows a confirmation dialog:
```
"Are you sure you want to logout?"
[Cancel] [Yes]
```

### 3. Navigation Integration
- Hamburger icon (☰) opens navigation drawer
- Page title shows current location
- Logout always accessible

### 4. Material Design
- Proper elevation (shadow)
- Primary color background
- White text/icons for contrast
- Touch ripple effects

## Layout Templates

### For List Screens (Students, Teachers, Batches)

```xml
<?xml version="1.0" encoding="utf-8"?>
<androidx.drawerlayout.widget.DrawerLayout xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:app="http://schemas.android.com/apk/res-auto"
    android:id="@+id/drawer_layout"
    android:layout_width="match_parent"
    android:layout_height="match_parent">

    <androidx.coordinatorlayout.widget.CoordinatorLayout
        android:layout_width="match_parent"
        android:layout_height="match_parent">

        <!-- Include common toolbar -->
        <include layout="@layout/toolbar_common" />

        <!-- Content -->
        <androidx.recyclerview.widget.RecyclerView
            android:id="@+id/recyclerView"
            android:layout_width="match_parent"
            android:layout_height="match_parent"
            android:layout_marginTop="?attr/actionBarSize" />

        <!-- FAB -->
        <com.google.android.material.floatingactionbutton.FloatingActionButton
            android:id="@+id/fabAdd"
            android:layout_width="wrap_content"
            android:layout_height="wrap_content"
            android:layout_gravity="bottom|end"
            android:layout_margin="16dp"
            android:src="@android:drawable/ic_input_add" />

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

### For Form Screens (Attendance, Fees)

```xml
<?xml version="1.0" encoding="utf-8"?>
<androidx.drawerlayout.widget.DrawerLayout xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:app="http://schemas.android.com/apk/res-auto"
    android:id="@+id/drawer_layout"
    android:layout_width="match_parent"
    android:layout_height="match_parent">

    <androidx.coordinatorlayout.widget.CoordinatorLayout
        android:layout_width="match_parent"
        android:layout_height="match_parent">

        <!-- Include common toolbar -->
        <include layout="@layout/toolbar_common" />

        <!-- Scrollable content -->
        <androidx.core.widget.NestedScrollView
            android:layout_width="match_parent"
            android:layout_height="match_parent"
            android:layout_marginTop="?attr/actionBarSize">

            <LinearLayout
                android:layout_width="match_parent"
                android:layout_height="wrap_content"
                android:orientation="vertical"
                android:padding="16dp">

                <!-- Your form fields here -->

            </LinearLayout>

        </androidx.core.widget.NestedScrollView>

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

### For Add/Edit Screens (No Drawer)

For screens where users are filling forms, you may want to disable the drawer:

```kotlin
override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    setContentView(R.layout.activity_add_student)

    // Setup toolbar without drawer
    val toolbar = findViewById<Toolbar>(R.id.toolbar)
    setSupportActionBar(toolbar)
    supportActionBar?.title = "Add Student"
    supportActionBar?.setDisplayHomeAsUpEnabled(true)

    // Setup logout button manually
    findViewById<ImageButton>(R.id.btnLogout)?.setOnClickListener {
        // Show logout confirmation
    }
}
```

## Migration Checklist

For each activity:

### ✅ Completed
- [x] DashboardActivity
- [x] StudentListActivity

### 🔄 Remaining
- [ ] TeacherListActivity
- [ ] BatchListActivity
- [ ] AttendanceActivity
- [ ] FeeActivity
- [ ] ReportsActivity
- [ ] RecoveryActivity

### Steps for Each Activity

1. **Update Activity Class**
   - Change to extend `BaseNavigationActivity`
   - Update `onCreate()` to call `setupNavigationDrawer(R.id.toolbar, "Page Title")`

2. **Update Layout**
   - Wrap with `DrawerLayout`
   - Replace custom toolbar with `<include layout="@layout/toolbar_common" />`
   - Add margin/padding to content: `android:layout_marginTop="?attr/actionBarSize"`
   - Add NavigationView

3. **Remove Old Code**
   - Remove manual logout button setup
   - Remove custom toolbar styling
   - Remove duplicate navigation code

4. **Test**
   - Verify toolbar shows correctly
   - Test logout button
   - Test drawer navigation
   - Verify page title is correct

## Customization

### Change Toolbar Color

Edit `toolbar_common.xml`:
```xml
android:background="@color/yourColor"
```

### Add Custom Toolbar Actions

Override in specific activities:
```kotlin
override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    setContentView(R.layout.activity_student_list_with_drawer)

    setupNavigationDrawer(R.id.toolbar, "Students")

    // Add custom toolbar button
    val toolbar = findViewById<Toolbar>(R.id.toolbar)
    toolbar.inflateMenu(R.menu.student_menu)
    toolbar.setOnMenuItemClickListener { item ->
        when (item.itemId) {
            R.id.action_search -> {
                // Handle search
                true
            }
            else -> false
        }
    }
}
```

### Change Logout Icon

Edit `toolbar_common.xml`:
```xml
android:src="@drawable/your_logout_icon"
```

### Disable Logout on Specific Screen

```kotlin
findViewById<ImageButton>(R.id.btnLogout)?.visibility = View.GONE
```

## Benefits

✅ **Consistent UX** - Same toolbar everywhere
✅ **Easy Maintenance** - Update one file, affects all screens
✅ **Professional Look** - Material Design standards
✅ **Quick Navigation** - Drawer + logout always accessible
✅ **Less Code** - Reusable components
✅ **User Friendly** - Logout confirmation prevents accidents

## Troubleshooting

### Toolbar not showing
- Ensure `<include layout="@layout/toolbar_common" />` is inside CoordinatorLayout
- Check that content has `android:layout_marginTop="?attr/actionBarSize"`

### Logout button not working
- Verify `setupNavigationDrawer()` is called
- Check that R.id.btnLogout exists in toolbar_common.xml

### Title not showing
- Ensure you're passing the title in `setupNavigationDrawer(R.id.toolbar, "Title")`
- Check that toolbar has `app:titleTextColor="@color/white"`

### Content hidden under toolbar
- Add `android:layout_marginTop="?attr/actionBarSize"` to your content
- Or use `app:layout_behavior="@string/appbar_scrolling_view_behavior"` for scrolling content

### Drawer and toolbar conflict
- Ensure DrawerLayout is the root element
- Ensure CoordinatorLayout is first child of DrawerLayout
- Ensure NavigationView is second child with `android:layout_gravity="start"`
