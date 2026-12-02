package com.p4mindset.tutorials.api

import android.content.Context
import com.p4mindset.tutorials.BuildConfig
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

object RetrofitClient {

    // Base URL is now configured in BuildConfig for security
    private const val BASE_URL = BuildConfig.API_BASE_URL

    private var authToken: String? = null
    private var session: com.p4mindset.tutorials.auth.SessionManager? = null

    /** Call once from Application.onCreate so background sync can read the saved token. */
    fun init(context: Context) {
        session = com.p4mindset.tutorials.auth.SessionManager(context.applicationContext)
    }

    fun setAuthToken(token: String?) {
        authToken = token
    }

    fun getAuthToken(): String? = authToken ?: session?.getAuthToken()

    /**
     * HTTP Logging Interceptor - Only enabled in debug builds
     * IMPORTANT: Never log in production as it exposes sensitive data (tokens, passwords)
     */
    private val loggingInterceptor = HttpLoggingInterceptor().apply {
        level = if (BuildConfig.DEBUG) {
            HttpLoggingInterceptor.Level.BODY
        } else {
            HttpLoggingInterceptor.Level.NONE // No logging in production
        }
    }

    // Interceptor to add JWT token to requests
    private val authInterceptor = Interceptor { chain ->
        val request = chain.request()
        val token = getAuthToken()
        val newRequest = if (token != null && !request.url.encodedPath.contains("/login")) {
            request.newBuilder()
                .addHeader("Authorization", "Bearer $token")
                .build()
        } else {
            request
        }
        chain.proceed(newRequest)
    }

    private val okHttpClient = OkHttpClient.Builder()
        .addInterceptor(authInterceptor)
        .addInterceptor(loggingInterceptor)
        .connectTimeout(60, TimeUnit.SECONDS) // Increased for backend cold starts
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    private val retrofit = Retrofit.Builder()
        .baseUrl(BASE_URL)
        .client(okHttpClient)
        .addConverterFactory(GsonConverterFactory.create())
        .build()

    val apiService: ApiService = retrofit.create(ApiService::class.java)
}
