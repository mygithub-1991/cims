package com.p4mindset.tutorials.auth

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.google.gson.Gson
import com.p4mindset.tutorials.api.UserResponse

/**
 * SessionManager - Secure session storage using EncryptedSharedPreferences
 *
 * Security improvements:
 * - Encrypted storage for auth tokens and sensitive user data
 * - AES256-GCM encryption for values
 * - AES256-SIV encryption for keys
 * - Hardware-backed keystore when available
 */
class SessionManager(context: Context) {

    private val prefs: SharedPreferences by lazy {
        try {
            // Create or retrieve MasterKey for encryption
            val masterKey = MasterKey.Builder(context)
                .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                .build()

            // Create encrypted SharedPreferences
            EncryptedSharedPreferences.create(
                context,
                PREF_NAME,
                masterKey,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            )
        } catch (e: Exception) {
            Log.e(TAG, "Failed to create encrypted preferences, falling back to standard", e)
            // Fallback to standard SharedPreferences if encryption fails
            context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        }
    }

    private val gson = Gson()

    companion object {
        private const val TAG = "SessionManager"
        private const val PREF_NAME = "CIMSSession_Encrypted"
        private const val KEY_AUTH_TOKEN = "auth_token"
        private const val KEY_USER_DATA = "user_data"
        private const val KEY_IS_LOGGED_IN = "is_logged_in"
        private const val KEY_PERMISSIONS = "permissions"
    }

    fun saveAuthToken(token: String) {
        prefs.edit().putString(KEY_AUTH_TOKEN, token).apply()
    }

    fun getAuthToken(): String? {
        return prefs.getString(KEY_AUTH_TOKEN, null)
    }

    fun saveUserData(user: UserResponse) {
        val userJson = gson.toJson(user)
        prefs.edit()
            .putString(KEY_USER_DATA, userJson)
            .putBoolean(KEY_IS_LOGGED_IN, true)
            .apply()
    }

    fun getUserData(): UserResponse? {
        val userJson = prefs.getString(KEY_USER_DATA, null) ?: return null
        return try {
            gson.fromJson(userJson, UserResponse::class.java)
        } catch (e: Exception) {
            null
        }
    }

    /** Role + module levels from GET /api/auth/permissions; the role also overrides the one saved at login. */
    fun savePermissions(role: String, modules: Map<String, String>) {
        prefs.edit().putString(KEY_PERMISSIONS, gson.toJson(modules)).apply()
        getUserData()?.let { if (it.role != role) saveUserData(it.copy(role = role)) }
    }

    fun getPermissions(): Map<String, String>? {
        val json = prefs.getString(KEY_PERMISSIONS, null) ?: return null
        return try {
            gson.fromJson<Map<String, String>>(json, object : com.google.gson.reflect.TypeToken<Map<String, String>>() {}.type)
        } catch (e: Exception) { null }
    }

    fun isLoggedIn(): Boolean {
        return prefs.getBoolean(KEY_IS_LOGGED_IN, false) && getAuthToken() != null
    }

    fun clearSession() {
        prefs.edit().clear().apply()
    }

    fun getUserRole(): String? {
        return getUserData()?.role
    }

    fun hasPermission(permission: String): Boolean {
        val role = getUserRole() ?: return false

        // Define role permissions
        val rolePermissions = mapOf(
            "admin" to listOf(
                "manage_users",
                "manage_teachers",
                "manage_students",
                "manage_batches",
                "manage_fees",
                "manage_attendance",
                "view_reports",
                "manage_settings"
            ),
            "teacher" to listOf(
                "view_students",
                "manage_attendance",
                "view_batches",
                "view_reports"
            ),
            "accountant" to listOf(
                "view_students",
                "manage_fees",
                "view_reports"
            ),
            "reception" to listOf(
                "manage_students",
                "view_batches",
                "view_teachers"
            )
        )

        return rolePermissions[role]?.contains(permission) ?: false
    }

    fun canAccessModule(module: String): Boolean {
        return when (module) {
            "students" -> hasPermission("manage_students") || hasPermission("view_students")
            "teachers" -> hasPermission("manage_teachers") || hasPermission("view_teachers")
            "batches" -> hasPermission("manage_batches") || hasPermission("view_batches")
            "fees" -> hasPermission("manage_fees")
            "attendance" -> hasPermission("manage_attendance")
            "reports" -> hasPermission("view_reports")
            "users" -> hasPermission("manage_users")
            else -> false
        }
    }
}
