package com.p4mindset.tutorials

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "batches")
data class Batch(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val time: String,
    val teacherId: Int,
    val isDeleted: Boolean = false, // Soft delete flag
    val deletedAt: Long? = null, // Timestamp when soft deleted
    val createdAt: Long = System.currentTimeMillis(), // Record creation timestamp
    val updatedAt: Long = System.currentTimeMillis() // Last update timestamp
)
