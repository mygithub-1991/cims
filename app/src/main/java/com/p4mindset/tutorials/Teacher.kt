package com.p4mindset.tutorials

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "teachers")
data class Teacher(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val subject: String,
    val contactNumber: String,
    val isDeleted: Boolean = false, // Soft delete flag
    val deletedAt: Long? = null, // Timestamp when soft deleted
    val createdAt: Long = System.currentTimeMillis(), // Record creation timestamp
    val updatedAt: Long = System.currentTimeMillis() // Last update timestamp
)
