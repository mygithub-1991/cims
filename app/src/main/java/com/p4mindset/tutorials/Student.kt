package com.p4mindset.tutorials

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "students")
data class Student(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val rollNumber: String,
    val contactNumber: String,
    val totalFees: Double,
    val paidFees: Double,
    val batchId: Int = -1, // Added to link students to batches
    val isDeleted: Boolean = false, // Soft delete flag
    val deletedAt: Long? = null, // Timestamp when soft deleted
    val createdAt: Long = System.currentTimeMillis(), // Record creation timestamp
    val updatedAt: Long = System.currentTimeMillis() // Last update timestamp
)
