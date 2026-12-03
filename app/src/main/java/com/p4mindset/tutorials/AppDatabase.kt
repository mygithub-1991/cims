package com.p4mindset.tutorials

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(entities = [Student::class, Teacher::class, Batch::class, FeeRecord::class, Attendance::class, School::class, Expense::class, AppSetting::class], version = 17, exportSchema = true)
abstract class AppDatabase : RoomDatabase() {
    abstract fun appDao(): AppDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        /**
         * Migration from version 6 to 7: Add expenses table
         */
        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(database: SupportSQLiteDatabase) {
                val timestamp = System.currentTimeMillis()
                // Create expenses table
                database.execSQL("""
                    CREATE TABLE expenses (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        category TEXT NOT NULL,
                        description TEXT NOT NULL,
                        amount REAL NOT NULL,
                        expenseDate INTEGER NOT NULL,
                        paymentMethod TEXT NOT NULL,
                        vendorName TEXT,
                        receiptNumber TEXT,
                        notes TEXT,
                        isDeleted INTEGER NOT NULL DEFAULT 0,
                        deletedAt INTEGER,
                        createdAt INTEGER NOT NULL DEFAULT $timestamp,
                        updatedAt INTEGER NOT NULL DEFAULT $timestamp
                    )
                """)
            }
        }

        /**
         * Migration from version 7 to 8: Add sync tracking fields
         * Adds serverId and syncPending columns to all tables for proper sync management
         */
        val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(database: SupportSQLiteDatabase) {
                // Add sync fields to students table
                database.execSQL("ALTER TABLE students ADD COLUMN serverId INTEGER")
                database.execSQL("ALTER TABLE students ADD COLUMN syncPending INTEGER NOT NULL DEFAULT 1")

                // Add sync fields to teachers table
                database.execSQL("ALTER TABLE teachers ADD COLUMN serverId INTEGER")
                database.execSQL("ALTER TABLE teachers ADD COLUMN syncPending INTEGER NOT NULL DEFAULT 1")

                // Add sync fields to batches table
                database.execSQL("ALTER TABLE batches ADD COLUMN serverId INTEGER")
                database.execSQL("ALTER TABLE batches ADD COLUMN syncPending INTEGER NOT NULL DEFAULT 1")

                // Add sync fields to expenses table
                database.execSQL("ALTER TABLE expenses ADD COLUMN serverId INTEGER")
                database.execSQL("ALTER TABLE expenses ADD COLUMN syncPending INTEGER NOT NULL DEFAULT 1")
            }
        }

        /**
         * Migration from version 10 to 11: Add sync tracking fields to fee_records
         */
        val MIGRATION_10_11 = object : Migration(10, 11) {
            override fun migrate(database: SupportSQLiteDatabase) {
                // Add sync fields to fee_records table
                database.execSQL("ALTER TABLE fee_records ADD COLUMN serverId INTEGER")
                database.execSQL("ALTER TABLE fee_records ADD COLUMN syncPending INTEGER NOT NULL DEFAULT 1")
            }
        }

        /**
         * Migration from version 11 to 12: Add sync tracking fields to schools
         * Fixes school duplication issue by adding serverId and syncPending columns
         */
        /**
         * Migration 12 -> 13: academic years. Existing data belongs to 2026-2027.
         * - app_settings holds the selected year; students/batches/expenses get academicYear
         * - students get personKey (same student across years); roll number is unique per year
         */
        /** Migration 13 -> 14: remember why a student was deleted. */
        val MIGRATION_13_14 = object : Migration(13, 14) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE students ADD COLUMN deleteReason TEXT")
            }
        }

        /** Migration 14 -> 15: cancelled (withdrawn) admissions. */
        val MIGRATION_14_15 = object : Migration(14, 15) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE students ADD COLUMN cancelledAt INTEGER")
                database.execSQL("ALTER TABLE students ADD COLUMN cancelReason TEXT")
            }
        }

        /** Migration 15 -> 16: remember why a fee payment was voided. */
        val MIGRATION_15_16 = object : Migration(15, 16) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE fee_records ADD COLUMN voidReason TEXT")
            }
        }

        /** Migration 16 -> 17: offer + discount on students. */
        val MIGRATION_16_17 = object : Migration(16, 17) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE students ADD COLUMN offerId INTEGER")
                database.execSQL("ALTER TABLE students ADD COLUMN discountAmount REAL NOT NULL DEFAULT 0")
            }
        }

        val MIGRATION_12_13 = object : Migration(12, 13) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("CREATE TABLE IF NOT EXISTS `app_settings` (`settingKey` TEXT NOT NULL, `settingValue` TEXT NOT NULL, PRIMARY KEY(`settingKey`))")
                database.execSQL("INSERT OR REPLACE INTO app_settings (settingKey, settingValue) VALUES ('academic_year', '2026-2027')")
                database.execSQL("ALTER TABLE students ADD COLUMN academicYear TEXT NOT NULL DEFAULT '2026-2027'")
                database.execSQL("ALTER TABLE students ADD COLUMN personKey TEXT NOT NULL DEFAULT ''")
                database.execSQL("UPDATE students SET personKey = lower(hex(randomblob(16)))")
                database.execSQL("ALTER TABLE batches ADD COLUMN academicYear TEXT NOT NULL DEFAULT '2026-2027'")
                database.execSQL("ALTER TABLE expenses ADD COLUMN academicYear TEXT NOT NULL DEFAULT '2026-2027'")
                database.execSQL("DROP INDEX IF EXISTS `index_students_rollNumber`")
                database.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_students_rollNumber_academicYear` ON `students` (`rollNumber`, `academicYear`)")
            }
        }

        val MIGRATION_11_12 = object : Migration(11, 12) {
            override fun migrate(database: SupportSQLiteDatabase) {
                // Add sync fields to schools table
                database.execSQL("ALTER TABLE schools ADD COLUMN serverId INTEGER")
                database.execSQL("ALTER TABLE schools ADD COLUMN syncPending INTEGER NOT NULL DEFAULT 1")
            }
        }

        /**
         * Migration from version 9 to 10: Add unique index on students.rollNumber
         */
        val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(database: SupportSQLiteDatabase) {
                // Add unique index to prevent duplicate roll numbers
                database.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_students_rollNumber ON students(rollNumber)")
            }
        }

        /**
         * Migration from version 8 to 9: Add unique index on attendance (studentId, date)
         */
        val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(database: SupportSQLiteDatabase) {
                // Add unique index to prevent duplicate attendance for same student on same day
                database.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_attendance_studentId_date ON attendance(studentId, date)")
            }
        }

        /**
         * Migration from version 5 to 6: Add schoolId to students table
         */
        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(database: SupportSQLiteDatabase) {
                // Add schoolId column to students table
                database.execSQL("ALTER TABLE students ADD COLUMN schoolId INTEGER")
            }
        }

        /**
         * Migration from version 4 to 5: Add schools table
         */
        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(database: SupportSQLiteDatabase) {
                val timestamp = System.currentTimeMillis()
                // Create schools table
                database.execSQL("""
                    CREATE TABLE schools (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        schoolName TEXT NOT NULL,
                        address TEXT NOT NULL,
                        pincode TEXT NOT NULL,
                        isDeleted INTEGER NOT NULL DEFAULT 0,
                        deletedAt INTEGER,
                        createdAt INTEGER NOT NULL DEFAULT $timestamp,
                        updatedAt INTEGER NOT NULL DEFAULT $timestamp
                    )
                """)
            }
        }

        /**
         * Migration from version 3 to 4: Add board column to students table
         */
        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(database: SupportSQLiteDatabase) {
                // Add board column to students table
                database.execSQL("ALTER TABLE students ADD COLUMN board TEXT")
            }
        }

        /**
         * Migration from version 2 to 3: Add soft delete and audit columns
         * Note: Must recreate tables to change foreign key constraints from CASCADE to NO_ACTION
         */
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(database: SupportSQLiteDatabase) {
                val timestamp = System.currentTimeMillis()

                // === MIGRATE STUDENTS TABLE ===
                database.execSQL("ALTER TABLE students ADD COLUMN isDeleted INTEGER NOT NULL DEFAULT 0")
                database.execSQL("ALTER TABLE students ADD COLUMN deletedAt INTEGER")
                database.execSQL("ALTER TABLE students ADD COLUMN createdAt INTEGER NOT NULL DEFAULT $timestamp")
                database.execSQL("ALTER TABLE students ADD COLUMN updatedAt INTEGER NOT NULL DEFAULT $timestamp")

                // === MIGRATE TEACHERS TABLE ===
                database.execSQL("ALTER TABLE teachers ADD COLUMN isDeleted INTEGER NOT NULL DEFAULT 0")
                database.execSQL("ALTER TABLE teachers ADD COLUMN deletedAt INTEGER")
                database.execSQL("ALTER TABLE teachers ADD COLUMN createdAt INTEGER NOT NULL DEFAULT $timestamp")
                database.execSQL("ALTER TABLE teachers ADD COLUMN updatedAt INTEGER NOT NULL DEFAULT $timestamp")

                // === MIGRATE BATCHES TABLE ===
                database.execSQL("ALTER TABLE batches ADD COLUMN isDeleted INTEGER NOT NULL DEFAULT 0")
                database.execSQL("ALTER TABLE batches ADD COLUMN deletedAt INTEGER")
                database.execSQL("ALTER TABLE batches ADD COLUMN createdAt INTEGER NOT NULL DEFAULT $timestamp")
                database.execSQL("ALTER TABLE batches ADD COLUMN updatedAt INTEGER NOT NULL DEFAULT $timestamp")

                // === MIGRATE FEE_RECORDS TABLE (Must recreate to change FK) ===
                // Create new table with NO_ACTION foreign key
                database.execSQL("""
                    CREATE TABLE fee_records_new (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        studentId INTEGER NOT NULL,
                        amountPaid REAL NOT NULL,
                        date INTEGER NOT NULL,
                        remarks TEXT,
                        isDeleted INTEGER NOT NULL DEFAULT 0,
                        deletedAt INTEGER,
                        createdAt INTEGER NOT NULL DEFAULT $timestamp,
                        FOREIGN KEY(studentId) REFERENCES students(id) ON DELETE NO ACTION
                    )
                """)

                // Copy existing data
                database.execSQL("""
                    INSERT INTO fee_records_new (id, studentId, amountPaid, date, remarks, isDeleted, deletedAt, createdAt)
                    SELECT id, studentId, amountPaid, date, remarks, 0, NULL, $timestamp FROM fee_records
                """)

                // Drop old table and rename new one
                database.execSQL("DROP TABLE fee_records")
                database.execSQL("ALTER TABLE fee_records_new RENAME TO fee_records")

                // === MIGRATE ATTENDANCE TABLE (Must recreate to change FK) ===
                // Create new table with NO_ACTION foreign key
                database.execSQL("""
                    CREATE TABLE attendance_new (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        studentId INTEGER NOT NULL,
                        date INTEGER NOT NULL,
                        isPresent INTEGER NOT NULL,
                        isDeleted INTEGER NOT NULL DEFAULT 0,
                        deletedAt INTEGER,
                        createdAt INTEGER NOT NULL DEFAULT $timestamp,
                        FOREIGN KEY(studentId) REFERENCES students(id) ON DELETE NO ACTION
                    )
                """)

                // Copy existing data
                database.execSQL("""
                    INSERT INTO attendance_new (id, studentId, date, isPresent, isDeleted, deletedAt, createdAt)
                    SELECT id, studentId, date, isPresent, 0, NULL, $timestamp FROM attendance
                """)

                // Drop old table and rename new one
                database.execSQL("DROP TABLE attendance")
                database.execSQL("ALTER TABLE attendance_new RENAME TO attendance")
            }
        }

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "coaching_database"
                )
                .addMigrations(MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9, MIGRATION_9_10, MIGRATION_10_11, MIGRATION_11_12, MIGRATION_12_13, MIGRATION_13_14, MIGRATION_14_15, MIGRATION_15_16, MIGRATION_16_17)
                // DEVELOPMENT ONLY: Uncomment the line below to reset database during testing
                // Remove this line before production release!
                // .fallbackToDestructiveMigration()
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
