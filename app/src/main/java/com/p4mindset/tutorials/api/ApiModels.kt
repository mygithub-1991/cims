package com.p4mindset.tutorials.api

import com.google.gson.annotations.SerializedName

// Authentication models
data class LoginRequest(
    val username: String,
    val password: String
)

data class LoginResponse(
    @SerializedName("access_token") val accessToken: String,
    @SerializedName("token_type") val tokenType: String,
    val user: UserResponse
)

data class UserResponse(
    val id: Int,
    val username: String,
    val email: String,
    @SerializedName("full_name") val fullName: String,
    val role: String,
    @SerializedName("is_active") val isActive: Boolean,
    @SerializedName("created_at") val createdAt: Long,
    @SerializedName("last_login_at") val lastLoginAt: Long?
)

data class PermissionsResponse(val role: String, val modules: Map<String, String>)

data class AppUser(
    val id: Int,
    val username: String,
    val email: String,
    @SerializedName("full_name") val fullName: String,
    val role: String,
    @SerializedName("is_active") val isActive: Boolean,
    @SerializedName("last_login_at") val lastLoginAt: Long?
)

data class LinkedChild(
    @SerializedName("student_id") val studentId: Int,
    val name: String,
    @SerializedName("roll_number") val rollNumber: String
)

data class ChildPayment(
    @SerializedName("receipt_id") val receiptId: String,
    val amount: Double,
    val method: String,
    val date: Long
)

data class ChildYear(
    @SerializedName("academic_year") val academicYear: String,
    @SerializedName("total_fees") val totalFees: Double,
    @SerializedName("paid_fees") val paidFees: Double,
    val pending: Double,
    val payments: List<ChildPayment>
)

data class Announcement(val id: Int, val title: String, val message: String, @SerializedName("created_at") val createdAt: Long)

data class ChildAttendance(val present: Int, val total: Int)

data class ParentChild(
    val name: String,
    @SerializedName("roll_number") val rollNumber: String,
    val batch: String?,
    @SerializedName("attendance_30d") val attendance30d: ChildAttendance,
    val years: List<ChildYear>
)

data class RolePermissions(
    val role: String,
    val permissions: List<String>
)

// API Request/Response models
data class SchoolApi(
    val id: Int? = null,
    @SerializedName("client_id") val clientId: Int? = null,
    @SerializedName("school_name") val schoolName: String,
    val address: String,
    val pincode: String,
    @SerializedName("is_deleted") val isDeleted: Boolean = false,
    @SerializedName("deleted_at") val deletedAt: Long? = null,
    @SerializedName("created_at") val createdAt: Long,
    @SerializedName("updated_at") val updatedAt: Long,
    @SerializedName("device_id") val deviceId: String? = null
)

data class TeacherApi(
    val id: Int? = null,
    @SerializedName("client_id") val clientId: Int? = null,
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
    @SerializedName("client_id") val clientId: Int? = null,
    val name: String,
    val time: String,
    @SerializedName("teacher_id") val teacherId: Int,
    @SerializedName("academic_year") val academicYear: String? = null,
    @SerializedName("is_deleted") val isDeleted: Boolean = false,
    @SerializedName("deleted_at") val deletedAt: Long? = null,
    @SerializedName("created_at") val createdAt: Long,
    @SerializedName("updated_at") val updatedAt: Long,
    @SerializedName("device_id") val deviceId: String? = null
)

data class StudentApi(
    val id: Int? = null,
    @SerializedName("client_id") val clientId: Int? = null,
    @SerializedName("roll_number") val rollNumber: String,
    val name: String,
    @SerializedName("contact_number") val contactNumber: String,
    @SerializedName("total_fees") val totalFees: Double,
    @SerializedName("paid_fees") val paidFees: Double,
    @SerializedName("batch_id") val batchId: Int,
    @SerializedName("payment_mode") val paymentMode: String,
    @SerializedName("installment_type") val installmentType: String?,
    @SerializedName("referred_by") val referredBy: String?,
    val board: String?,
    @SerializedName("school_id") val schoolId: Int?,
    @SerializedName("academic_year") val academicYear: String? = null,
    @SerializedName("person_key") val personKey: String? = null,
    @SerializedName("is_deleted") val isDeleted: Boolean = false,
    @SerializedName("deleted_at") val deletedAt: Long? = null,
    @SerializedName("delete_reason") val deleteReason: String? = null,
    @SerializedName("cancelled_at") val cancelledAt: Long? = null,
    @SerializedName("cancel_reason") val cancelReason: String? = null,
    @SerializedName("offer_id") val offerId: Int? = null,
    @SerializedName("discount_amount") val discountAmount: Double = 0.0,
    @SerializedName("created_at") val createdAt: Long,
    @SerializedName("updated_at") val updatedAt: Long,
    @SerializedName("device_id") val deviceId: String? = null
)

data class FeeRecordApi(
    val id: Int? = null,
    @SerializedName("client_id") val clientId: Int? = null,
    @SerializedName("student_id") val studentId: Int,
    @SerializedName("amount_paid") val amountPaid: Double,
    @SerializedName("payment_method") val paymentMethod: String,
    val date: Long,
    @SerializedName("receipt_id") val receiptId: String,
    val remarks: String?,
    @SerializedName("is_deleted") val isDeleted: Boolean = false,
    @SerializedName("deleted_at") val deletedAt: Long? = null,
    @SerializedName("void_reason") val voidReason: String? = null,
    @SerializedName("created_at") val createdAt: Long,
    @SerializedName("device_id") val deviceId: String? = null
)

data class AttendanceApi(
    val id: Int? = null,
    @SerializedName("client_id") val clientId: Int? = null,
    @SerializedName("student_id") val studentId: Int,
    val date: Long,
    @SerializedName("is_present") val isPresent: Boolean,
    @SerializedName("is_deleted") val isDeleted: Boolean = false,
    @SerializedName("created_at") val createdAt: Long,
    @SerializedName("device_id") val deviceId: String? = null
)

data class ExpenseApi(
    val id: Int? = null,
    @SerializedName("client_id") val clientId: Int? = null,
    val category: String,
    val description: String,
    val amount: Double,
    @SerializedName("expense_date") val expenseDate: Long,
    @SerializedName("payment_method") val paymentMethod: String,
    @SerializedName("academic_year") val academicYear: String? = null,
    @SerializedName("vendor_name") val vendorName: String?,
    @SerializedName("receipt_number") val receiptNumber: String?,
    val notes: String?,
    @SerializedName("is_deleted") val isDeleted: Boolean = false,
    @SerializedName("deleted_at") val deletedAt: Long?,
    @SerializedName("created_at") val createdAt: Long,
    @SerializedName("updated_at") val updatedAt: Long,
    @SerializedName("device_id") val deviceId: String? = null
)

// Sync models
data class SyncRequest(
    @SerializedName("device_id") val deviceId: String,
    @SerializedName("last_sync_timestamp") val lastSyncTimestamp: Long
)

data class SyncData(
    val schools: List<SchoolApi> = emptyList(),
    val teachers: List<TeacherApi> = emptyList(),
    val batches: List<BatchApi> = emptyList(),
    val students: List<StudentApi> = emptyList(),
    @SerializedName("fee_records") val feeRecords: List<FeeRecordApi> = emptyList(),
    val attendance: List<AttendanceApi> = emptyList(),
    val expenses: List<ExpenseApi> = emptyList(),
    val tombstones: List<Tombstone>? = null
)

/** A row permanently deleted on the server (web), to be removed here too. */
data class Tombstone(
    val entity: String,
    @SerializedName("entity_id") val entityId: Int
)

/** Server id assigned to a row the phone pushed (client_id = the phone's local id). */
data class IdMap(
    @SerializedName("client_id") val clientId: Int,
    val id: Int
)

data class SyncResponse(
    val success: Boolean,
    val message: String,
    @SerializedName("server_timestamp") val serverTimestamp: Long,
    val data: SyncData
)

// Bulk push models
data class BulkSchoolsRequest(val schools: List<SchoolApi>)
data class BulkTeachersRequest(val teachers: List<TeacherApi>)
data class BulkBatchesRequest(val batches: List<BatchApi>)
data class BulkStudentsRequest(val students: List<StudentApi>)
data class BulkFeeRecordsRequest(@SerializedName("fee_records") val feeRecords: List<FeeRecordApi>)
data class BulkAttendanceRequest(val attendance: List<AttendanceApi>)
data class BulkExpensesRequest(val expenses: List<ExpenseApi>)

data class BulkSyncResponse(
    val success: Boolean,
    val created: Int,
    val updated: Int? = null,
    val errors: List<Map<String, String>> = emptyList(),
    val ids: List<IdMap>? = null
)


data class AcademicYearApi(val id: Int, val label: String)

/** Ids that exist on the server (used to spot rows whose serverId went stale). */
data class ServerIdsResponse(
    val schools: List<Int> = emptyList(),
    val teachers: List<Int> = emptyList(),
    val batches: List<Int> = emptyList(),
    val students: List<Int> = emptyList(),
    @SerializedName("fee_records") val feeRecords: List<Int> = emptyList(),
    val expenses: List<Int> = emptyList()
)

/** Admin-managed offer (read-only on the phone). offer_type: percent | flat | perk */
data class OfferApi(
    val id: Int,
    val name: String,
    @SerializedName("offer_type") val offerType: String,
    val value: Double = 0.0,
    val description: String? = null,
    @SerializedName("is_active") val isActive: Boolean = true
)

data class EnquiryApi(
    val id: Int,
    @SerializedName("child_name") val childName: String,
    @SerializedName("parent_name") val parentName: String? = null,
    @SerializedName("contact_number") val contactNumber: String,
    @SerializedName("class_name") val className: String? = null,
    @SerializedName("school_name") val schoolName: String? = null,
    val source: String? = null,
    @SerializedName("referred_by") val referredBy: String? = null,
    val status: String,
    @SerializedName("lost_reason") val lostReason: String? = null,
    @SerializedName("next_followup") val nextFollowup: Long? = null,
    val notes: String? = null,
    @SerializedName("offer_id") val offerId: Int? = null
)
