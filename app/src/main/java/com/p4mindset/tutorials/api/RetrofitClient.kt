package com.p4mindset.tutorials.api

import android.content.Context
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

object RetrofitClient {

    // Use 10.0.2.2 for Android emulator (points to localhost on host machine)
    // For physical device, use your computer's local IP (e.g., "http://192.168.1.100:8000/")
    //private const val BASE_URL = "http://10.0.2.2:8000/"
//    private const val BASE_URL = "http://192.168.29.126:8000/"

    private const val BASE_URL = "https://cims-backend-stgz.onrender.com/"


    private var authToken: String? = null

    fun setAuthToken(token: String?) {
        authToken = token
    }

    fun getAuthToken(): String? = authToken

    private val loggingInterceptor = HttpLoggingInterceptor().apply {
        level = HttpLoggingInterceptor.Level.BODY
    }

    // Interceptor to add JWT token to requests
    private val authInterceptor = Interceptor { chain ->
        val request = chain.request()
        val newRequest = if (authToken != null && !request.url.encodedPath.contains("/login")) {
            request.newBuilder()
                .addHeader("Authorization", "Bearer $authToken")
                .build()
        } else {
            request
        }
        chain.proceed(newRequest)
    }

    private val okHttpClient = OkHttpClient.Builder()
        .addInterceptor(authInterceptor)
        .addInterceptor(loggingInterceptor)
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    private val retrofit = Retrofit.Builder()
        .baseUrl(BASE_URL)
        .client(okHttpClient)
        .addConverterFactory(GsonConverterFactory.create())
        .build()

    val apiService: ApiService = retrofit.create(ApiService::class.java)
}
