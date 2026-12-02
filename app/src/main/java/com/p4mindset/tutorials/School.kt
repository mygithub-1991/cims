package com.p4mindset.tutorials

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "schools")
data class School(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val serverId: Int? = null, // Server-assigned ID after sync
    val schoolName: String,
    val address: String,
    val pincode: String,
    val syncPending: Boolean = true, // True if needs to be synced to server
    val isDeleted: Boolean = false,
    val deletedAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)
