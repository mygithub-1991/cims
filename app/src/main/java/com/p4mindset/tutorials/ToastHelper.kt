package com.p4mindset.tutorials

import android.content.Context
import android.view.Gravity
import android.view.LayoutInflater
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import com.google.android.material.card.MaterialCardView

object ToastHelper {

    enum class ToastType {
        SUCCESS, ERROR, INFO, WARNING
    }

    fun showToast(context: Context, message: String, type: ToastType = ToastType.INFO) {
        val inflater = LayoutInflater.from(context)
        val layout = inflater.inflate(R.layout.custom_toast, null)

        val cardView = layout.findViewById<MaterialCardView>(R.id.toast_card)
        val icon = layout.findViewById<ImageView>(R.id.toast_icon)
        val text = layout.findViewById<TextView>(R.id.toast_text)

        text.text = message

        // Set icon and color based on type
        when (type) {
            ToastType.SUCCESS -> {
                icon.setImageResource(android.R.drawable.checkbox_on_background)
                icon.setColorFilter(context.getColor(R.color.success_green))
                cardView.setCardBackgroundColor(context.getColor(R.color.success_green))
            }
            ToastType.ERROR -> {
                icon.setImageResource(android.R.drawable.ic_delete)
                icon.setColorFilter(context.getColor(R.color.error_red))
                cardView.setCardBackgroundColor(context.getColor(R.color.error_red))
            }
            ToastType.WARNING -> {
                icon.setImageResource(android.R.drawable.ic_dialog_alert)
                icon.setColorFilter(context.getColor(R.color.warning_yellow))
                cardView.setCardBackgroundColor(context.getColor(R.color.warning_yellow))
            }
            ToastType.INFO -> {
                icon.setImageResource(android.R.drawable.ic_dialog_info)
                icon.setColorFilter(context.getColor(R.color.info_blue))
                cardView.setCardBackgroundColor(context.getColor(R.color.info_blue))
            }
        }

        with(Toast(context)) {
            duration = Toast.LENGTH_SHORT
            setGravity(Gravity.TOP or Gravity.FILL_HORIZONTAL, 0, 100)
            view = layout
            show()
        }
    }

    fun success(context: Context, message: String) {
        showToast(context, message, ToastType.SUCCESS)
    }

    fun error(context: Context, message: String) {
        showToast(context, message, ToastType.ERROR)
    }

    fun info(context: Context, message: String) {
        showToast(context, message, ToastType.INFO)
    }

    fun warning(context: Context, message: String) {
        showToast(context, message, ToastType.WARNING)
    }
}
