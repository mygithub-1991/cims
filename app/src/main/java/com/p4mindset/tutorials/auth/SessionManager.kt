package com.p4mindset.tutorials.auth

import android.content.Context
import android.content.SharedPreferences
import com.google.gson.Gson
import com.p4mindset.tutorials.api.UserResponse

class SessionManager(context: Context) {

    private val prefs: SharedPreferences = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
    private val gson = Gson()

    companion object {
        private const val PREF_NAME = "CIMSSession"
        private const val KEY_AUTH_TOKEN = "auth_token"
        private const val KEY_USER_DATA = "user_data"
        private const val KEY_IS_LOGGED_IN = "is_logged_in"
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
