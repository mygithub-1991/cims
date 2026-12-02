package com.p4mindset.tutorials.utils

import android.content.Context
import androidx.appcompat.app.AppCompatDelegate

/** Persisted Light / Dark / System theme choice. */
object ThemeMode {
    private const val PREFS = "theme_prefs"
    private const val KEY = "mode"

    private fun prefs(context: Context) = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun current(context: Context): Int =
        prefs(context).getInt(KEY, AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM)

    /** Call once from Application.onCreate. */
    fun apply(context: Context) = AppCompatDelegate.setDefaultNightMode(current(context))

    fun label(mode: Int): String = when (mode) {
        AppCompatDelegate.MODE_NIGHT_NO -> "Light"
        AppCompatDelegate.MODE_NIGHT_YES -> "Dark"
        else -> "System"
    }

    /** Light -> Dark -> System. Returns the new mode; the visible activity recreates itself. */
    fun cycle(context: Context): Int {
        val next = when (current(context)) {
            AppCompatDelegate.MODE_NIGHT_NO -> AppCompatDelegate.MODE_NIGHT_YES
            AppCompatDelegate.MODE_NIGHT_YES -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
            else -> AppCompatDelegate.MODE_NIGHT_NO
        }
        prefs(context).edit().putInt(KEY, next).apply()
        AppCompatDelegate.setDefaultNightMode(next)
        return next
    }
}
