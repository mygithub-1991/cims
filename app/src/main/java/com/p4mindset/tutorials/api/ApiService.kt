package com.p4mindset.tutorials.api

import retrofit2.Response
import retrofit2.http.*

interface ApiService {

    // Authentication endpoints
    @POST("api/auth/login")
    suspend fun login(@Body request: LoginRequest): Response<LoginResponse>

    @GET("api/auth/permissions")
    suspend fun getPermissions(): Response<PermissionsResponse>

    @GET("api/auth/users")
    suspend fun getUsers(): Response<List<AppUser>>

    @POST("api/auth/register")
    suspend fun createUser(@Body body: Map<String, String>): Response<AppUser>

    @PUT("api/auth/users/{id}")
    suspend fun updateUser(@Path("id") id: Int, @Body body: Map<String, @JvmSuppressWildcards Any>): Response<AppUser>

    @DELETE("api/auth/users/{id}")
    suspend fun deleteUser(@Path("id") id: Int): Response<Map<String, String>>

    @PUT("api/auth/users/{id}/password")
    suspend fun resetUserPassword(@Path("id") id: Int, @Body body: Map<String, String>): Response<Map<String, String>>

    @GET("api/parent/links/{id}")
    suspend fun getParentLinks(@Path("id") id: Int): Response<List<LinkedChild>>

    @PUT("api/parent/links/{id}")
    suspend fun setParentLinks(@Path("id") id: Int, @Body body: Map<String, List<Int>>): Response<Map<String, Int>>

    @GET("api/parent/announcements")
    suspend fun getAnnouncements(): Response<List<Announcement>>

    @DELETE("api/parent/announcements/{id}")
    suspend fun deleteAnnouncement(@Path("id") id: Int): Response<Map<String, Int>>

    @POST("api/parent/announcements")
    suspend fun publishAnnouncement(@Body body: Map<String, String>): Response<Announcement>

    @GET("api/parent/children")
    suspend fun getMyChildren(): Response<List<ParentChild>>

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

    @GET("api/offers/")
    suspend fun getOffers(@Query("active_only") activeOnly: Boolean = false): Response<List<OfferApi>>

    @GET("api/enquiries/")
    suspend fun getEnquiries(
        @Query("academic_year") year: String?, @Query("status") status: String?,
        @Query("q") q: String?, @Query("due") due: Boolean
    ): Response<List<EnquiryApi>>

    @GET("api/enquiries/check")
    suspend fun checkEnquiryPhone(@Query("phone") phone: String): Response<Map<String, Double>>

    @POST("api/enquiries/")
    suspend fun createEnquiry(@Body body: Map<String, @JvmSuppressWildcards Any?>): Response<EnquiryApi>

    @PUT("api/enquiries/{id}")
    suspend fun updateEnquiry(@Path("id") id: Int, @Body body: Map<String, @JvmSuppressWildcards Any?>): Response<EnquiryApi>

    @POST("api/enquiries/{id}/followup")
    suspend fun addFollowUp(@Path("id") id: Int, @Body body: Map<String, @JvmSuppressWildcards Any?>): Response<EnquiryApi>

    @DELETE("api/enquiries/{id}")
    suspend fun deleteEnquiry(@Path("id") id: Int): Response<Unit>

    @GET("api/academic-years/")
    suspend fun getAcademicYears(): Response<List<AcademicYearApi>>

    // Health check
    @GET("health")
    suspend fun healthCheck(): Response<Map<String, String>>
}
