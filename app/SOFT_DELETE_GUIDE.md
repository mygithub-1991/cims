# Soft Delete Implementation Guide

## Overview

The application now uses **soft delete** for all entities instead of hard delete. This means:
- ✅ No data is ever permanently removed from the database
- ✅ Deleted records can be recovered
- ✅ Complete audit trail is maintained
- ✅ Referential integrity is preserved

## What Changed

### Database Schema (Version 3)

All entities now include these audit columns:

| Column | Type | Purpose |
|--------|------|---------|
| `isDeleted` | Boolean | Flag indicating if record is soft-deleted |
| `deletedAt` | Long? | Timestamp when record was deleted (null if active) |
| `createdAt` | Long | Timestamp when record was created |
| `updatedAt` | Long | Timestamp of last update (Student/Teacher/Batch only) |

### Foreign Key Changes

Changed from `CASCADE` to `NO_ACTION` to prevent accidental deletion of child records:
- When a student is soft-deleted, fee records and attendance remain intact
- Prevents data loss from cascading deletes

## Usage

### Soft Deleting Records

**OLD WAY (Hard Delete - DON'T USE):**
```kotlin
// ❌ This is now removed
dao.deleteStudent(student)
```

**NEW WAY (Soft Delete):**
```kotlin
// ✅ Soft delete - record is marked as deleted
lifecycleScope.launch {
    val studentId = 123
    dao.softDeleteStudent(studentId) // Uses current timestamp
    // Or with custom timestamp:
    dao.softDeleteStudent(studentId, System.currentTimeMillis())
}
```

### Retrieving Active Records

All query methods now automatically filter out soft-deleted records:

```kotlin
// Returns only active (non-deleted) students
val students = dao.getAllStudents()

// Get specific active student
val student = dao.getStudentById(studentId)

// Get active students in a batch
val batchStudents = dao.getStudentsByBatch(batchId)
```

### Restoring Deleted Records

```kotlin
lifecycleScope.launch {
    // Restore a soft-deleted record
    dao.restoreStudent(studentId)
    // This sets isDeleted = false and deletedAt = null
}
```

### Viewing Deleted Records (Admin Feature)

```kotlin
lifecycleScope.launch {
    // Get all soft-deleted students
    val deletedStudents = dao.getDeletedStudents()

    // Show in a recovery UI
    deletedStudents.forEach { student ->
        println("Deleted: ${student.name} on ${Date(student.deletedAt!!)}")
    }
}
```

## Implementation for Each Entity

### Student
```kotlin
// Soft delete
dao.softDeleteStudent(studentId)

// Restore
dao.restoreStudent(studentId)

// Get deleted
dao.getDeletedStudents()
```

### Teacher
```kotlin
dao.softDeleteTeacher(teacherId)
dao.restoreTeacher(teacherId)
dao.getDeletedTeachers()
```

### Batch
```kotlin
dao.softDeleteBatch(batchId)
dao.restoreBatch(batchId)
dao.getDeletedBatches()
```

### Fee Record
```kotlin
// Soft delete (for voiding transactions)
dao.softDeleteFeeRecord(feeRecordId)

// Restore (for un-voiding)
dao.restoreFeeRecord(feeRecordId)
```

### Attendance
```kotlin
// Soft delete (for correcting mistakes)
dao.softDeleteAttendance(attendanceId)

// Restore
dao.restoreAttendance(attendanceId)
```

## Audit Trail Benefits

### Track Record Lifecycle
```kotlin
val student = dao.getStudentById(123)
println("Created: ${Date(student.createdAt)}")
println("Updated: ${Date(student.updatedAt)}")
if (student.isDeleted) {
    println("Deleted: ${Date(student.deletedAt!!)}")
}
```

### Generate Reports
```kotlin
// Recently deleted students (last 30 days)
val recentlyDeleted = dao.getDeletedStudents().filter {
    it.deletedAt!! > System.currentTimeMillis() - (30 * 24 * 60 * 60 * 1000L)
}

// Student enrollment duration
val daysEnrolled = (student.deletedAt ?: System.currentTimeMillis()) - student.createdAt
val days = daysEnrolled / (24 * 60 * 60 * 1000)
```

## Best Practices

### 1. Always Update `updatedAt` Timestamp
When updating records, set the `updatedAt` field:
```kotlin
val updatedStudent = student.copy(
    name = newName,
    updatedAt = System.currentTimeMillis()
)
dao.updateStudent(updatedStudent)
```

### 2. Provide Undo Functionality
Show a Snackbar after soft delete with option to restore:
```kotlin
lifecycleScope.launch {
    dao.softDeleteStudent(studentId)

    Snackbar.make(view, "Student deleted", Snackbar.LENGTH_LONG)
        .setAction("UNDO") {
            lifecycleScope.launch {
                dao.restoreStudent(studentId)
            }
        }
        .show()
}
```

### 3. Build Recovery UI
Create an admin screen to view and restore deleted records:
```kotlin
class RecoveryActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        lifecycleScope.launch {
            val deletedStudents = dao.getDeletedStudents()
            // Display in RecyclerView with "Restore" buttons
        }
    }
}
```

### 4. Periodic Cleanup (Optional)
For compliance or storage, you can permanently delete old soft-deleted records:
```kotlin
// Hard delete records soft-deleted more than 1 year ago
@Query("""
    DELETE FROM students
    WHERE isDeleted = 1
    AND deletedAt < :cutoffDate
""")
suspend fun purgeOldDeletedStudents(cutoffDate: Long)

// Usage:
val oneYearAgo = System.currentTimeMillis() - (365 * 24 * 60 * 60 * 1000L)
dao.purgeOldDeletedStudents(oneYearAgo)
```

## UI Implementation Example

### Delete with Confirmation
```kotlin
fun deleteStudentWithConfirmation(student: Student) {
    AlertDialog.Builder(this)
        .setTitle("Delete Student?")
        .setMessage("${student.name} will be archived. You can restore them later.")
        .setPositiveButton("Delete") { _, _ ->
            lifecycleScope.launch {
                dao.softDeleteStudent(student.id)
                Toast.makeText(this@StudentListActivity, "Student archived", Toast.LENGTH_SHORT).show()
                refreshList()
            }
        }
        .setNegativeButton("Cancel", null)
        .show()
}
```

### Show Deleted Count
```kotlin
lifecycleScope.launch {
    val deletedCount = dao.getDeletedStudents().size
    if (deletedCount > 0) {
        tvDeletedInfo.text = "$deletedCount archived students"
        tvDeletedInfo.visibility = View.VISIBLE
        tvDeletedInfo.setOnClickListener {
            // Open recovery activity
            startActivity(Intent(this@MainActivity, RecoveryActivity::class.java))
        }
    }
}
```

## Migration from Version 2 to 3

The migration automatically:
1. Adds `isDeleted`, `deletedAt`, `createdAt`, `updatedAt` columns to all tables
2. Sets default values for existing records:
   - `isDeleted = 0` (false, all existing records are active)
   - `deletedAt = NULL`
   - `createdAt = current timestamp`
   - `updatedAt = current timestamp`

Existing data is preserved and automatically marked as active.

## Testing Checklist

- [ ] Soft delete marks record as deleted but doesn't remove from DB
- [ ] Soft deleted records don't appear in normal queries
- [ ] Restore functionality works correctly
- [ ] Deleted records visible in recovery UI
- [ ] Timestamps are correctly recorded
- [ ] Foreign key relationships preserved
- [ ] No cascade deletes occur

## Security Considerations

1. **Access Control**: Only admins should access `getDeletedX()` methods
2. **Data Retention Policy**: Define how long deleted records are kept
3. **Permanent Deletion**: If implementing purge, require extra authentication
4. **Audit Logs**: Consider logging who deleted/restored records

## Performance Considerations

- Indexes on `isDeleted` column for faster filtering:
```kotlin
@Entity(
    tableName = "students",
    indices = [Index(value = ["isDeleted"])]
)
```

- For large datasets, consider archiving very old deleted records to a separate table

## Future Enhancements

1. **Who deleted tracking**: Add `deletedBy` column to track which user performed the delete
2. **Deletion reason**: Add `deletionReason` text field
3. **Version history**: Track all changes, not just deletes
4. **Automatic archival**: Move very old deleted records to archive tables
