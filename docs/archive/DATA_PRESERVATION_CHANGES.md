# Data Preservation Changes

## What Changed

### Before
```kotlin
Room.databaseBuilder(...)
    .fallbackToDestructiveMigration() // ❌ Wiped data on schema changes
    .build()
```

### After
```kotlin
Room.databaseBuilder(...)
    // ✅ No destructive migration - requires explicit migrations
    .build()
```

## Why This Matters

The coaching center app stores critical business data:
- Student enrollment records
- Complete attendance history
- Fee payment transactions
- Teacher and batch information

**With destructive migration enabled**, all this data would be **permanently lost** whenever:
- You add a new column to any table
- You create a new entity
- You modify any database schema
- Users upgrade the app

**Now**, the app will:
- Preserve all user data across app upgrades
- Require explicit migration code for schema changes
- Crash if migration is missing (forcing you to write proper migrations)
- Export schema files for documentation and testing

## What You Need to Know

### For Future Schema Changes

1. **Increment database version** in `AppDatabase.kt`
2. **Write a Migration object** with SQL to transform the old schema to the new schema
3. **Add the migration** to the database builder
4. **Test the migration** with real data before releasing

### Example Migration Workflow

If you want to add an `email` field to students:

```kotlin
// 1. Update Student entity
@Entity(tableName = "students")
data class Student(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val rollNumber: String,
    val contactNumber: String,
    val email: String = "", // ← New field
    val totalFees: Double,
    val paidFees: Double,
    val batchId: Int = -1
)

// 2. Update database version
@Database(..., version = 3) // Was 2, now 3
abstract class AppDatabase : RoomDatabase() { ... }

// 3. Define migration
val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(database: SupportSQLiteDatabase) {
        database.execSQL("ALTER TABLE students ADD COLUMN email TEXT NOT NULL DEFAULT ''")
    }
}

// 4. Add to builder
Room.databaseBuilder(...)
    .addMigrations(MIGRATION_2_3)
    .build()
```

## Documentation

See `app/MIGRATION_GUIDE.md` for:
- Complete migration examples
- Testing strategies
- Common migration patterns
- Schema export location

## Schema Files

Room now exports schema files to `app/schemas/` after each build:
- `app/schemas/com.p4mindset.tutorials.AppDatabase/2.json` (current)
- Future versions will be added here

**These files should be committed to git** to track database evolution over time.

## Testing Checklist

Before releasing any database changes:

- [ ] Database version incremented
- [ ] Migration object created with correct SQL
- [ ] Migration added to database builder
- [ ] Schema export file generated
- [ ] Tested with real data from previous version
- [ ] No data loss confirmed
- [ ] App doesn't crash on upgrade

## Impact

✅ **User data is now safe** across app updates
✅ **Schema changes are documented** in exported JSON files
✅ **Migrations are testable** using Room's MigrationTestHelper
⚠️ **Requires more work** when changing database schema (but worth it!)

## Current Database Version: 2

All future changes must include proper migrations starting from version 2.
