package com.p4mindset.tutorials

import android.app.Activity
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.view.View
import androidx.core.content.ContextCompat
import com.google.android.material.snackbar.Snackbar

object ToastHelper {

    enum class ToastType {
        SUCCESS, ERROR, INFO, WARNING
    }

    // Keep reference to current snackbar to dismiss it if needed
    private var currentSnackbar: Snackbar? = null

    // Handler to run on main thread
    private val mainHandler = Handler(Looper.getMainLooper())

    private fun showSnackbar(context: Context, message: String, type: ToastType) {
        // Ensure we're on the main thread
        if (Looper.myLooper() != Looper.getMainLooper()) {
            mainHandler.post {
                showSnackbarInternal(context, message, type)
            }
        } else {
            showSnackbarInternal(context, message, type)
        }
    }

    private fun showSnackbarInternal(context: Context, message: String, type: ToastType) {
        // Dismiss any existing snackbar
        currentSnackbar?.dismiss()

        // Get root view from activity
        val view = if (context is Activity) {
            context.findViewById<View>(android.R.id.content)
        } else {
            return // Can't show snackbar without activity context
        }

        try {
            currentSnackbar = Snackbar.make(view, message, Snackbar.LENGTH_LONG).apply {
                // Set background color based on type
                val backgroundColor = when (type) {
                    ToastType.SUCCESS -> R.color.success_green
                    ToastType.ERROR -> R.color.error_red
                    ToastType.WARNING -> R.color.warning_yellow
                    ToastType.INFO -> R.color.info_blue
                }

                setBackgroundTint(ContextCompat.getColor(context, backgroundColor))
                setTextColor(ContextCompat.getColor(context, R.color.white))

                // Position at top of screen for better visibility
                animationMode = Snackbar.ANIMATION_MODE_SLIDE

                show()
            }
        } catch (e: Exception) {
            e.printStackTrace()
            // Fallback to regular Toast if Snackbar fails
            android.widget.Toast.makeText(context, message, android.widget.Toast.LENGTH_SHORT).show()
        }
    }

    fun success(context: Context, message: String) {
        showSnackbar(context, message, ToastType.SUCCESS)
    }

    fun error(context: Context, message: String) {
        showSnackbar(context, message, ToastType.ERROR)
    }

    fun info(context: Context, message: String) {
        showSnackbar(context, message, ToastType.INFO)
    }

    fun warning(context: Context, message: String) {
        showSnackbar(context, message, ToastType.WARNING)
    }
}
