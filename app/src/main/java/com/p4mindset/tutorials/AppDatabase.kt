package com.p4mindset.tutorials

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(entities = [Student::class, Teacher::class, Batch::class, FeeRecord::class, Attendance::class], version = 3, exportSchema = true)
abstract class AppDatabase : RoomDatabase() {
    abstract fun appDao(): AppDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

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
                .addMigrations(MIGRATION_2_3)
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
