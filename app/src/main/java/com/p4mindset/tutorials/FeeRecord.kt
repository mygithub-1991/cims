package com.p4mindset.tutorials

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "fee_records",
    foreignKeys = [
        ForeignKey(
            entity = Student::class,
            parentColumns = ["id"],
            childColumns = ["studentId"],
            onDelete = ForeignKey.NO_ACTION // Changed from CASCADE
        )
    ],
    indices = [
        Index(value = ["studentId"]) // Index for foreign key performance
    ]
)
data class FeeRecord(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val serverId: Int? = null, // Server-assigned ID after sync
    val studentId: Int,
    val amountPaid: Double,
    val paymentMethod: String, // CASH, CHEQUE, UPI
    val date: Long,
    val receiptId: String,
    val remarks: String? = null,
    val syncPending: Boolean = true, // True if needs to be synced to server
    val isDeleted: Boolean = false, // Voided transaction
    val deletedAt: Long? = null,
    val voidReason: String? = null, // why the payment was voided
    val createdAt: Long = System.currentTimeMillis()
)
