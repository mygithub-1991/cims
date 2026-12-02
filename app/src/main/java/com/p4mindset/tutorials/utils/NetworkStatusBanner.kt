package com.p4mindset.tutorials.utils

import android.content.Context
import android.graphics.Color
import android.util.AttributeSet
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import com.p4mindset.tutorials.R

/**
 * A banner view that displays the current network connectivity status.
 * Shows "You are Online" in green when connected, "You are Offline" in red when disconnected.
 */
class NetworkStatusBanner @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : LinearLayout(context, attrs, defStyleAttr) {

    private val statusTextView: TextView

    init {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER
        setPadding(16, 12, 16, 12)
        elevation = 4f

        statusTextView = TextView(context).apply {
            layoutParams = LayoutParams(
                LayoutParams.WRAP_CONTENT,
                LayoutParams.WRAP_CONTENT
            )
            textSize = 14f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
        }

        addView(statusTextView)

        // Start with checking current status
        updateStatus(NetworkUtils.isNetworkAvailable(context))
    }

    /**
     * Updates the banner to show online or offline status
     * @param isOnline true if network is available, false otherwise
     */
    fun updateStatus(isOnline: Boolean) {
        if (isOnline) {
            showOnline()
        } else {
            showOffline()
        }
    }

    /**
     * Shows the "You are Online" state
     */
    private fun showOnline() {
        statusTextView.text = "✓ You are Online"
        setBackgroundColor(ContextCompat.getColor(context, R.color.success_green))
        visibility = View.VISIBLE

        // Auto-hide after 3 seconds when online
        postDelayed({
            if (statusTextView.text.contains("Online")) {
                fadeOut()
            }
        }, 3000)
    }

    /**
     * Shows the "You are Offline" state
     */
    private fun showOffline() {
        statusTextView.text = "✗ You are Offline"
        setBackgroundColor(ContextCompat.getColor(context, R.color.error_red))
        visibility = View.VISIBLE
        alpha = 1f // Make sure it's fully visible
    }

    /**
     * Fades out the banner smoothly
     */
    private fun fadeOut() {
        animate()
            .alpha(0f)
            .setDuration(300)
            .withEndAction {
                visibility = View.GONE
                alpha = 1f // Reset alpha for next show
            }
            .start()
    }

    /**
     * Forces the banner to be visible (useful when user performs an action)
     */
    fun show() {
        visibility = View.VISIBLE
        alpha = 1f
    }
}
