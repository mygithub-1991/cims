package com.p4mindset.tutorials.api

import retrofit2.Response
import retrofit2.http.*

interface ApiService {

    // Sync endpoints
    @POST("api/sync/pull")
    suspend fun pullSync(@Body request: SyncRequest): Response<SyncResponse>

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

    // Health check
    @GET("health")
    suspend fun healthCheck(): Response<Map<String, String>>
}
