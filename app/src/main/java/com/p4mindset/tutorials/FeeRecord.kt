package com.p4mindset.tutorials

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.ForeignKey

@Entity(
    tableName = "fee_records",
    foreignKeys = [
        ForeignKey(
            entity = Student::class,
            parentColumns = ["id"],
            childColumns = ["studentId"],
            onDelete = ForeignKey.NO_ACTION // Changed from CASCADE - prevent hard delete
        )
    ]
)
data class FeeRecord(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val studentId: Int,
    val amountPaid: Double,
    val date: Long, // Timestamp
    val remarks: String? = null,
    val isDeleted: Boolean = false, // Soft delete flag (for canceling/voiding transactions)
    val deletedAt: Long? = null, // Timestamp when soft deleted
    val createdAt: Long = System.currentTimeMillis() // Record creation timestamp
)
