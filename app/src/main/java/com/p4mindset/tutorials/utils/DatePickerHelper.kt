package com.p4mindset.tutorials.utils

import android.app.DatePickerDialog
import android.content.Context
import java.text.SimpleDateFormat
import java.util.*

/**
 * DatePickerHelper - Reusable date picker utility
 *
 * Eliminates duplicate date picker code across 3+ activities
 * Provides consistent date selection experience
 *
 * Usage:
 * ```
 * DatePickerHelper.showDatePicker(
 *     context = this,
 *     initialDate = selectedDate,
 *     maxDate = System.currentTimeMillis(), // Optional: restrict future dates
 *     onDateSelected = { timestamp ->
 *         selectedDate = timestamp
 *         btnDate.text = timestamp.toDateString()
 *     }
 * )
 * ```
 */
object DatePickerHelper {

    /**
     * Show date picker dialog
     *
     * @param context The context
     * @param initialDate Initial date in milliseconds (default: today)
     * @param minDate Minimum selectable date in milliseconds (optional)
     * @param maxDate Maximum selectable date in milliseconds (optional)
     * @param onDateSelected Callback when date is selected
     */
    fun showDatePicker(
        context: Context,
        initialDate: Long = System.currentTimeMillis(),
        minDate: Long? = null,
        maxDate: Long? = null,
        onDateSelected: (Long) -> Unit
    ) {
        val calendar = Calendar.getInstance().apply {
            timeInMillis = initialDate
        }

        val dialog = DatePickerDialog(
            context,
            { _, year, month, dayOfMonth ->
                calendar.set(year, month, dayOfMonth)
                onDateSelected(calendar.timeInMillis)
            },
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
        )

        // Set min/max dates if provided
        minDate?.let { dialog.datePicker.minDate = it }
        maxDate?.let { dialog.datePicker.maxDate = it }

        dialog.show()
    }

    /**
     * Show date picker for past dates only (for DOB, joining date, etc.)
     */
    fun showPastDatePicker(
        context: Context,
        initialDate: Long = System.currentTimeMillis(),
        minDate: Long? = null,
        onDateSelected: (Long) -> Unit
    ) {
        showDatePicker(
            context = context,
            initialDate = initialDate,
            minDate = minDate,
            maxDate = System.currentTimeMillis(),
            onDateSelected = onDateSelected
        )
    }

    /**
     * Show date picker for date range
     */
    fun showDateRangePicker(
        context: Context,
        initialDate: Long = System.currentTimeMillis(),
        minYearsAgo: Int = 100,
        maxYearsAhead: Int = 0,
        onDateSelected: (Long) -> Unit
    ) {
        val calendar = Calendar.getInstance()
        val minDate = calendar.apply {
            add(Calendar.YEAR, -minYearsAgo)
        }.timeInMillis

        calendar.timeInMillis = System.currentTimeMillis()
        val maxDate = calendar.apply {
            add(Calendar.YEAR, maxYearsAhead)
        }.timeInMillis

        showDatePicker(
            context = context,
            initialDate = initialDate,
            minDate = minDate,
            maxDate = maxDate,
            onDateSelected = onDateSelected
        )
    }

    /**
     * Format timestamp to display string
     */
    fun formatDate(timestamp: Long, pattern: String = "dd/MM/yyyy"): String {
        return SimpleDateFormat(pattern, Locale.getDefault()).format(Date(timestamp))
    }

    /**
     * Format timestamp to display string with default pattern
     */
    fun formatDateDefault(timestamp: Long): String {
        return formatDate(timestamp, "dd/MM/yyyy")
    }

    /**
     * Get current timestamp
     */
    fun getCurrentTimestamp(): Long = System.currentTimeMillis()

    /**
     * Get timestamp for start of day
     */
    fun getStartOfDay(timestamp: Long): Long {
        return Calendar.getInstance().apply {
            timeInMillis = timestamp
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    /**
     * Get timestamp for end of day
     */
    fun getEndOfDay(timestamp: Long): Long {
        return Calendar.getInstance().apply {
            timeInMillis = timestamp
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }.timeInMillis
    }

    /**
     * Check if two timestamps are on the same day
     */
    fun isSameDay(timestamp1: Long, timestamp2: Long): Boolean {
        val cal1 = Calendar.getInstance().apply { timeInMillis = timestamp1 }
        val cal2 = Calendar.getInstance().apply { timeInMillis = timestamp2 }

        return cal1.get(Calendar.YEAR) == cal2.get(Calendar.YEAR) &&
                cal1.get(Calendar.DAY_OF_YEAR) == cal2.get(Calendar.DAY_OF_YEAR)
    }
}
