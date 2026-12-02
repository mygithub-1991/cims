package com.p4mindset.tutorials

import android.app.Activity
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.view.View
import androidx.core.content.ContextCompat
import com.google.android.material.snackbar.Snackbar

/**
 * ToastHelper: Centralized utility for reliable notifications.
 * Uses standard Material Snackbars with clear branding colors.
 */
object ToastHelper {

    private val mainHandler = Handler(Looper.getMainLooper())

    private fun show(context: Context, message: String, colorRes: Int) {
        if (Looper.myLooper() != Looper.getMainLooper()) {
            mainHandler.post { showInternal(context, message, colorRes) }
        } else {
            showInternal(context, message, colorRes)
        }
    }

    private fun showInternal(context: Context, message: String, colorRes: Int) {
        val activity = context as? Activity
        if (activity == null || activity.isFinishing || activity.isDestroyed) {
            android.widget.Toast.makeText(context, message, android.widget.Toast.LENGTH_SHORT).show()
            return
        }

        // Find a good root view for the Snackbar
        val rootView = activity.findViewById<View>(android.R.id.content) ?: return

        try {
            Snackbar.make(rootView, message, Snackbar.LENGTH_LONG).apply {
                setBackgroundTint(ContextCompat.getColor(context, colorRes))
                setTextColor(ContextCompat.getColor(context, R.color.white))
                show()
            }
        } catch (e: Exception) {
            android.widget.Toast.makeText(context, message, android.widget.Toast.LENGTH_SHORT).show()
        }
    }

    fun success(context: Context, message: String) = show(context, message, R.color.success_green)
    fun error(context: Context, message: String) = show(context, message, R.color.error_red)
    fun info(context: Context, message: String) = show(context, message, R.color.info_blue)
    fun warning(context: Context, message: String) = show(context, message, R.color.warning_yellow)
}
