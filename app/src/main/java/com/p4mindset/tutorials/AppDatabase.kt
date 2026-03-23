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
         */
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(database: SupportSQLiteDatabase) {
                // Add soft delete columns to students table
                database.execSQL("ALTER TABLE students ADD COLUMN isDeleted INTEGER NOT NULL DEFAULT 0")
                database.execSQL("ALTER TABLE students ADD COLUMN deletedAt INTEGER")
                database.execSQL("ALTER TABLE students ADD COLUMN createdAt INTEGER NOT NULL DEFAULT ${System.currentTimeMillis()}")
                database.execSQL("ALTER TABLE students ADD COLUMN updatedAt INTEGER NOT NULL DEFAULT ${System.currentTimeMillis()}")

                // Add soft delete columns to teachers table
                database.execSQL("ALTER TABLE teachers ADD COLUMN isDeleted INTEGER NOT NULL DEFAULT 0")
                database.execSQL("ALTER TABLE teachers ADD COLUMN deletedAt INTEGER")
                database.execSQL("ALTER TABLE teachers ADD COLUMN createdAt INTEGER NOT NULL DEFAULT ${System.currentTimeMillis()}")
                database.execSQL("ALTER TABLE teachers ADD COLUMN updatedAt INTEGER NOT NULL DEFAULT ${System.currentTimeMillis()}")

                // Add soft delete columns to batches table
                database.execSQL("ALTER TABLE batches ADD COLUMN isDeleted INTEGER NOT NULL DEFAULT 0")
                database.execSQL("ALTER TABLE batches ADD COLUMN deletedAt INTEGER")
                database.execSQL("ALTER TABLE batches ADD COLUMN createdAt INTEGER NOT NULL DEFAULT ${System.currentTimeMillis()}")
                database.execSQL("ALTER TABLE batches ADD COLUMN updatedAt INTEGER NOT NULL DEFAULT ${System.currentTimeMillis()}")

                // Add soft delete columns to fee_records table
                database.execSQL("ALTER TABLE fee_records ADD COLUMN isDeleted INTEGER NOT NULL DEFAULT 0")
                database.execSQL("ALTER TABLE fee_records ADD COLUMN deletedAt INTEGER")
                database.execSQL("ALTER TABLE fee_records ADD COLUMN createdAt INTEGER NOT NULL DEFAULT ${System.currentTimeMillis()}")

                // Add soft delete columns to attendance table
                database.execSQL("ALTER TABLE attendance ADD COLUMN isDeleted INTEGER NOT NULL DEFAULT 0")
                database.execSQL("ALTER TABLE attendance ADD COLUMN deletedAt INTEGER")
                database.execSQL("ALTER TABLE attendance ADD COLUMN createdAt INTEGER NOT NULL DEFAULT ${System.currentTimeMillis()}")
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
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
