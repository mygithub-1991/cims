package com.p4mindset.tutorials

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "expenses")
data class Expense(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val serverId: Int? = null, // Server-assigned ID after sync
    val category: String, // Rent, Utilities, Salary, Stationery, Marketing, Maintenance, Others
    val description: String,
    val amount: Double,
    val expenseDate: Long, // Date of expense
    val paymentMethod: String, // Cash, UPI, Card, Bank Transfer, Cheque
    val vendorName: String? = null, // Optional vendor/payee name
    val receiptNumber: String? = null, // Optional receipt/bill number
    val notes: String? = null, // Additional notes
    val syncPending: Boolean = true, // True if needs to be synced to server
    val isDeleted: Boolean = false,
    val deletedAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val academicYear: String = com.p4mindset.tutorials.utils.AcademicYear.selected
)
