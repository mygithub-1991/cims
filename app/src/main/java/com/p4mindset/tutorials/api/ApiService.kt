package com.p4mindset.tutorials.api

import retrofit2.Response
import retrofit2.http.*

interface ApiService {

    // Authentication endpoints
    @POST("api/auth/login")
    suspend fun login(@Body request: LoginRequest): Response<LoginResponse>

    @GET("api/auth/me")
    suspend fun getCurrentUser(): Response<UserResponse>

    @GET("api/auth/roles/permissions")
    suspend fun getRolePermissions(): Response<List<RolePermissions>>

    // Sync endpoints
    @GET("api/sync/ids")
    suspend fun getServerIds(): Response<ServerIdsResponse>

    @POST("api/sync/pull")
    suspend fun pullSync(@Body request: SyncRequest): Response<SyncResponse>

    @POST("api/sync/push/schools")
    suspend fun pushSchools(@Body request: BulkSchoolsRequest): Response<BulkSyncResponse>

    @POST("api/sync/push/teachers")
    suspend fun pushTeachers(@Body request: BulkTeachersRequest): Response<BulkSyncResponse>

    @POST("api/sync/push/batches")
    suspend fun pushBatches(@Body request: BulkBatchesRequest): Response<BulkSyncResponse>

    @POST("api/sync/push/students")
    suspend fun pushStudents(@Body request: BulkStudentsRequest): Response<BulkSyncResponse>

    @POST("api/sync/push/fee-records")
    suspend fun pushFeeRecords(@Body request: BulkFeeRecordsRequest): Response<BulkSyncResponse>

    @POST("api/sync/push/attendance")
    suspend fun pushAttendance(@Body request: BulkAttendanceRequest): Response<BulkSyncResponse>

    @POST("api/sync/push/expenses")
    suspend fun pushExpenses(@Body request: BulkExpensesRequest): Response<BulkSyncResponse>

    @GET("api/academic-years/")
    suspend fun getAcademicYears(): Response<List<AcademicYearApi>>

    // Health check
    @GET("health")
    suspend fun healthCheck(): Response<Map<String, String>>
}
