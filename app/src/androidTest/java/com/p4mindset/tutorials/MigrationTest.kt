package com.p4mindset.tutorials

import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

/**
 * Walks a v13 database up to the current version and checks the data survives.
 * Runs on a device/emulator only - do NOT run it on a phone that holds real data
 * (connected tests uninstall the app afterwards, which wipes its database).
 */
class MigrationTest {
    private val name = "migration-test"

    @get:Rule
    val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(), AppDatabase::class.java, emptyList(), FrameworkSQLiteOpenHelperFactory()
    )

    @Test
    fun migrate13toLatestKeepsStudents() {
        helper.createDatabase(name, 13).apply {
            execSQL(
                "INSERT INTO students (rollNumber, name, contactNumber, totalFees, paidFees, batchId, paymentMode, " +
                    "syncPending, isDeleted, createdAt, updatedAt, academicYear, personKey) " +
                    "VALUES ('P1', 'Test', '9999999999', 1000, 0, 1, 'One-time', 1, 0, 1, 1, '2026-2027', 'k1')"
            )
            close()
        }
        val db = helper.runMigrationsAndValidate(
            name, 16, true,
            AppDatabase.MIGRATION_13_14, AppDatabase.MIGRATION_14_15, AppDatabase.MIGRATION_15_16
        )
        db.query("SELECT name, deleteReason, cancelledAt, cancelReason FROM students").use { c ->
            assertEquals(1, c.count)
            c.moveToFirst()
            assertEquals("Test", c.getString(0))
            assertNull(c.getString(1)); assertEquals(true, c.isNull(2)); assertNull(c.getString(3))
        }
    }
}
