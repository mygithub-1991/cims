package com.p4mindset.tutorials.auth

import android.content.Context

/**
 * Role-based access. The permission table lives on the server (GET /api/auth/permissions); this just reads it.
 * shortcut: this only hides screens and buttons. The phone keeps a full local copy of the data (offline sync),
 * so a non-admin's stored data is not protected from someone with the device - the server does enforce the rules.
 */
object Access {
    const val PARENT = "parent"
    const val ADMIN = "admin"

    /** '' (none), 'r' (read) or 'rw' for [module]. Admin is always 'rw'. */
    fun level(role: String?, modules: Map<String, String>?, module: String): String = when {
        role == ADMIN -> "rw"
        role == null || modules == null -> ""
        else -> modules[module].orEmpty()
    }

    fun can(role: String?, modules: Map<String, String>?, module: String, write: Boolean = false): Boolean {
        val l = level(role, modules, module)
        return if (write) l == "rw" else l.isNotEmpty()
    }

    fun can(context: Context, module: String, write: Boolean = false): Boolean {
        val s = SessionManager(context)
        return can(s.getUserRole(), s.getPermissions(), module, write)
    }

    fun isParent(context: Context) = SessionManager(context).getUserRole() == PARENT

    /** Fetch the latest permissions (role changes by an admin apply on the next refresh). Keeps the old ones when offline. */
    suspend fun refresh(context: Context) {
        try {
            val r = com.p4mindset.tutorials.api.RetrofitClient.apiService.getPermissions()
            r.body()?.let { SessionManager(context).savePermissions(it.role, it.modules) }
        } catch (_: Exception) { }
    }
}
