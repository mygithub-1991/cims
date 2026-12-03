package com.p4mindset.tutorials

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "students",
    indices = [Index(value = ["rollNumber", "academicYear"], unique = true)]
)
data class Student(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val serverId: Int? = null, // Server-assigned ID after sync
    val rollNumber: String,
    val name: String,
    val contactNumber: String,
    val totalFees: Double,
    /**
     * Cached paid fees value from server.
     * - Updated from API responses (server calculates from fee_records)
     * - Calculated locally only when offline or after new fee collection
     * - NEVER synced TO server (server computes this field)
     */
    val paidFees: Double = 0.0,
    val batchId: Int,
    val paymentMode: String, // One-time or Installments
    val installmentType: String?, // Monthly, Quarterly, Half-yearly
    val referredBy: String?,
    val board: String?, // State Board, ICSE, CBSE, Others, or custom text
    val schoolId: Int?, // Foreign key to schools table
    val syncPending: Boolean = true, // True if needs to be synced to server
    val isDeleted: Boolean = false,
    val deletedAt: Long? = null,
    val deleteReason: String? = null, // why it was deleted (asked from the user)
    val cancelledAt: Long? = null,    // admission cancelled (withdrawn): money kept, balance written off
    val cancelReason: String? = null,
    val offerId: Int? = null,          // SERVER id of the offer linked at admission (offers are an admin master on the server)
    val discountAmount: Double = 0.0,  // totalFees is already net of this; list fee = totalFees + discountAmount
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val academicYear: String = com.p4mindset.tutorials.utils.AcademicYear.selected,
    /** Same value for the same person in every academic year (promotion keeps it). */
    val personKey: String = java.util.UUID.randomUUID().toString()
)
