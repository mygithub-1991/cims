package com.p4mindset.tutorials

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "students")
data class Student(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val rollNumber: String,
    val name: String,
    val contactNumber: String,
    val totalFees: Double,
    val paidFees: Double,
    val batchId: Int,
    val paymentMode: String, // One-time or Installments
    val installmentType: String?, // Monthly, Quarterly, Half-yearly
    val referredBy: String?,
    val isDeleted: Boolean = false,
    val deletedAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)
