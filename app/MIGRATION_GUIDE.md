# Database Migration Guide

## Overview
This app uses Room database with **data preservation** enabled. The destructive migration strategy has been removed to protect user data during app upgrades.

## Current Status
- **Database Version**: 2
- **Schema Location**: `app/schemas/`
- **Export Enabled**: Yes

## When to Create a Migration

Create a migration whenever you:
- Add, remove, or rename a table
- Add, remove, or rename a column
- Change column types or constraints
- Add or modify indexes or foreign keys

## How to Create a Migration

### Step 1: Update Entity and Increment Version
```kotlin
@Database(
    entities = [Student::class, Teacher::class, Batch::class, FeeRecord::class, Attendance::class],
    version = 3, // Increment version number
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {
    // ...
}
```

### Step 2: Define Migration Object
```kotlin
// In AppDatabase.kt companion object
val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(database: SupportSQLiteDatabase) {
        // Example: Add new column
        database.execSQL("ALTER TABLE students ADD COLUMN email TEXT")

        // Example: Create new table
        database.execSQL("""
            CREATE TABLE IF NOT EXISTS exam_scores (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                studentId INTEGER NOT NULL,
                subject TEXT NOT NULL,
                score REAL NOT NULL,
                date INTEGER NOT NULL,
                FOREIGN KEY(studentId) REFERENCES students(id) ON DELETE CASCADE
            )
        """)
    }
}
```

### Step 3: Add Migration to Database Builder
```kotlin
fun getDatabase(context: Context): AppDatabase {
    return INSTANCE ?: synchronized(this) {
        val instance = Room.databaseBuilder(
            context.applicationContext,
            AppDatabase::class.java,
            "coaching_database"
        )
        .addMigrations(MIGRATION_2_3) // Add your migration here
        .build()
        INSTANCE = instance
        instance
    }
}
```

## Migration Examples

### Adding a Column
```kotlin
val MIGRATION_X_Y = object : Migration(X, Y) {
    override fun migrate(database: SupportSQLiteDatabase) {
        database.execSQL("ALTER TABLE students ADD COLUMN email TEXT DEFAULT '' NOT NULL")
    }
}
```

### Renaming a Column (requires creating temp table)
```kotlin
val MIGRATION_X_Y = object : Migration(X, Y) {
    override fun migrate(database: SupportSQLiteDatabase) {
        // 1. Create new table with correct schema
        database.execSQL("""
            CREATE TABLE students_new (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                name TEXT NOT NULL,
                roll_number TEXT NOT NULL, -- renamed from rollNumber
                contactNumber TEXT NOT NULL,
                totalFees REAL NOT NULL,
                paidFees REAL NOT NULL,
                batchId INTEGER NOT NULL
            )
        """)

        // 2. Copy data
        database.execSQL("""
            INSERT INTO students_new (id, name, roll_number, contactNumber, totalFees, paidFees, batchId)
            SELECT id, name, rollNumber, contactNumber, totalFees, paidFees, batchId FROM students
        """)

        // 3. Drop old table
        database.execSQL("DROP TABLE students")

        // 4. Rename new table
        database.execSQL("ALTER TABLE students_new RENAME TO students")
    }
}
```

### Adding a New Table
```kotlin
val MIGRATION_X_Y = object : Migration(X, Y) {
    override fun migrate(database: SupportSQLiteDatabase) {
        database.execSQL("""
            CREATE TABLE IF NOT EXISTS notifications (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                title TEXT NOT NULL,
                message TEXT NOT NULL,
                timestamp INTEGER NOT NULL,
                isRead INTEGER NOT NULL DEFAULT 0
            )
        """)
    }
}
```

## Testing Migrations

### Manual Testing
1. Install app version X
2. Add test data
3. Build and install app version Y
4. Verify data persists and app doesn't crash

### Automated Testing
```kotlin
@RunWith(AndroidJUnit4::class)
class MigrationTest {
    private val TEST_DB = "migration-test"

    @get:Rule
    val helper: MigrationTestHelper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        AppDatabase::class.java
    )

    @Test
    fun migrate2To3() {
        // Create database with version 2
        helper.createDatabase(TEST_DB, 2).apply {
            execSQL("INSERT INTO students VALUES (1, 'Test', '001', '1234567890', 5000.0, 2000.0, 1)")
            close()
        }

        // Run migration
        helper.runMigrationsAndValidate(TEST_DB, 3, true, MIGRATION_2_3)

        // Verify data
        val db = helper.runMigrationsAndValidate(TEST_DB, 3, true, MIGRATION_2_3)
        val cursor = db.query("SELECT * FROM students WHERE id = 1")
        assertTrue(cursor.moveToFirst())
        cursor.close()
    }
}
```

## Important Notes

⚠️ **Never use `.fallbackToDestructiveMigration()`** in production — it wipes all user data!

✅ **Always test migrations** before releasing to production

✅ **Keep schema files** in version control (app/schemas/) for reference

✅ **Document breaking changes** in release notes

## Schema Export Location
Room automatically exports schema JSON files to `app/schemas/` after each build. These files:
- Document the exact structure of each database version
- Help you write accurate migrations
- Should be committed to version control

## Current Database Structure

### Version 2 Schema
- **students**: id, name, rollNumber, contactNumber, totalFees, paidFees, batchId
- **teachers**: id, name, subject, contactNumber
- **batches**: id, name, time, teacherId
- **fee_records**: id, studentId (FK), amountPaid, date, remarks
- **attendance**: id, studentId (FK), date, isPresent

## Need Help?
- Room Migration Docs: https://developer.android.com/training/data-storage/room/migrating-db-versions
- Testing Migrations: https://developer.android.com/training/data-storage/room/migrating-db-versions#test
