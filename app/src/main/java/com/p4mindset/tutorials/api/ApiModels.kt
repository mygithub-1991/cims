package com.p4mindset.tutorials.api

import com.google.gson.annotations.SerializedName

// API Request/Response models
data class TeacherApi(
    val id: Int? = null,
    val name: String,
    val subject: String,
    @SerializedName("contact_number") val contactNumber: String,
    val salary: Double,
    @SerializedName("date_of_joining") val dateOfJoining: Long,
    @SerializedName("is_deleted") val isDeleted: Boolean = false,
    @SerializedName("deleted_at") val deletedAt: Long? = null,
    @SerializedName("created_at") val createdAt: Long,
    @SerializedName("updated_at") val updatedAt: Long,
    @SerializedName("device_id") val deviceId: String? = null
)

data class BatchApi(
    val id: Int? = null,
    val name: String,
    val time: String,
    @SerializedName("teacher_id") val teacherId: Int,
    @SerializedName("is_deleted") val isDeleted: Boolean = false,
    @SerializedName("deleted_at") val deletedAt: Long? = null,
    @SerializedName("created_at") val createdAt: Long,
    @SerializedName("updated_at") val updatedAt: Long,
    @SerializedName("device_id") val deviceId: String? = null
)

data class StudentApi(
    val id: Int? = null,
    @SerializedName("roll_number") val rollNumber: String,
    val name: String,
    @SerializedName("contact_number") val contactNumber: String,
    @SerializedName("total_fees") val totalFees: Double,
    @SerializedName("paid_fees") val paidFees: Double,
    @SerializedName("batch_id") val batchId: Int,
    @SerializedName("payment_mode") val paymentMode: String,
    @SerializedName("installment_type") val installmentType: String?,
    @SerializedName("referred_by") val referredBy: String?,
    @SerializedName("is_deleted") val isDeleted: Boolean = false,
    @SerializedName("deleted_at") val deletedAt: Long? = null,
    @SerializedName("created_at") val createdAt: Long,
    @SerializedName("updated_at") val updatedAt: Long,
    @SerializedName("device_id") val deviceId: String? = null
)

data class FeeRecordApi(
    val id: Int? = null,
    @SerializedName("student_id") val studentId: Int,
    @SerializedName("amount_paid") val amountPaid: Double,
    @SerializedName("payment_method") val paymentMethod: String,
    val date: Long,
    @SerializedName("receipt_id") val receiptId: String,
    val remarks: String?,
    @SerializedName("created_at") val createdAt: Long,
    @SerializedName("device_id") val deviceId: String? = null
)

data class AttendanceApi(
    val id: Int? = null,
    @SerializedName("student_id") val studentId: Int,
    val date: Long,
    @SerializedName("is_present") val isPresent: Boolean,
    @SerializedName("created_at") val createdAt: Long,
    @SerializedName("device_id") val deviceId: String? = null
)

// Sync models
data class SyncRequest(
    @SerializedName("device_id") val deviceId: String,
    @SerializedName("last_sync_timestamp") val lastSyncTimestamp: Long
)

data class SyncData(
    val teachers: List<TeacherApi> = emptyList(),
    val batches: List<BatchApi> = emptyList(),
    val students: List<StudentApi> = emptyList(),
    @SerializedName("fee_records") val feeRecords: List<FeeRecordApi> = emptyList(),
    val attendance: List<AttendanceApi> = emptyList()
)

data class SyncResponse(
    val success: Boolean,
    val message: String,
    @SerializedName("server_timestamp") val serverTimestamp: Long,
    val data: SyncData
)

// Bulk push models
data class BulkTeachersRequest(val teachers: List<TeacherApi>)
data class BulkBatchesRequest(val batches: List<BatchApi>)
data class BulkStudentsRequest(val students: List<StudentApi>)
data class BulkFeeRecordsRequest(@SerializedName("fee_records") val feeRecords: List<FeeRecordApi>)
data class BulkAttendanceRequest(val attendance: List<AttendanceApi>)

data class BulkSyncResponse(
    val success: Boolean,
    val created: Int,
    val updated: Int? = null,
    val errors: List<Map<String, String>> = emptyList()
)
