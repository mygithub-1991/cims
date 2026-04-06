package com.p4mindset.tutorials

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "attendance",
    foreignKeys = [
        ForeignKey(
            entity = Student::class,
            parentColumns = ["id"],
            childColumns = ["studentId"],
            onDelete = ForeignKey.NO_ACTION // Changed from CASCADE - prevent hard delete
        )
    ],
    indices = [
        Index(value = ["studentId", "date"], unique = true) // Prevent duplicate attendance for same student on same day
    ]
)
data class Attendance(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val studentId: Int,
    val date: Long, // Timestamp
    val isPresent: Boolean,
    val isDeleted: Boolean = false, // Soft delete flag (for correcting mistakes)
    val deletedAt: Long? = null, // Timestamp when soft deleted
    val createdAt: Long = System.currentTimeMillis() // Record creation timestamp
)
