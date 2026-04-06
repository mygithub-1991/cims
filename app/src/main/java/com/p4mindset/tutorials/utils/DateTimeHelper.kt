package com.p4mindset.tutorials.utils

import java.text.SimpleDateFormat
import java.util.*

/**
 * Helper class for datetime formatting in IST timezone
 *
 * The backend stores all timestamps in IST, and Android System.currentTimeMillis()
 * returns UTC-based timestamps. This helper ensures consistent IST display throughout the app.
 */
object DateTimeHelper {

    private val IST_TIMEZONE = TimeZone.getTimeZone("Asia/Kolkata")

    /**
     * Format timestamp (milliseconds) as date in IST
     * @param timestamp Unix timestamp in milliseconds
     * @return Formatted date string in dd-MM-yyyy format (IST)
     */
    fun formatDate(timestamp: Long): String {
        val sdf = SimpleDateFormat("dd-MM-yyyy", Locale.getDefault())
        sdf.timeZone = IST_TIMEZONE
        return sdf.format(Date(timestamp))
    }

    /**
     * Format timestamp (milliseconds) as date and time in IST
     * @param timestamp Unix timestamp in milliseconds
     * @return Formatted datetime string in dd-MM-yyyy hh:mm a format (IST)
     */
    fun formatDateTime(timestamp: Long): String {
        val sdf = SimpleDateFormat("dd-MM-yyyy hh:mm a", Locale.getDefault())
        sdf.timeZone = IST_TIMEZONE
        return sdf.format(Date(timestamp))
    }

    /**
     * Format timestamp (milliseconds) as time only in IST
     * @param timestamp Unix timestamp in milliseconds
     * @return Formatted time string in hh:mm a format (IST)
     */
    fun formatTime(timestamp: Long): String {
        val sdf = SimpleDateFormat("hh:mm a", Locale.getDefault())
        sdf.timeZone = IST_TIMEZONE
        return sdf.format(Date(timestamp))
    }

    /**
     * Get current timestamp in milliseconds (UTC-based but will be displayed as IST)
     * @return Current time in milliseconds since epoch
     */
    fun getCurrentTimestamp(): Long {
        return System.currentTimeMillis()
    }

    /**
     * Get start of day (00:00:00) for given timestamp in IST
     * @param timestamp Unix timestamp in milliseconds
     * @return Timestamp for start of that day in IST
     */
    fun getStartOfDay(timestamp: Long): Long {
        val calendar = Calendar.getInstance(IST_TIMEZONE)
        calendar.timeInMillis = timestamp
        calendar.set(Calendar.HOUR_OF_DAY, 0)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)
        return calendar.timeInMillis
    }

    /**
     * Get end of day (23:59:59.999) for given timestamp in IST
     * @param timestamp Unix timestamp in milliseconds
     * @return Timestamp for end of that day in IST
     */
    fun getEndOfDay(timestamp: Long): Long {
        val calendar = Calendar.getInstance(IST_TIMEZONE)
        calendar.timeInMillis = timestamp
        calendar.set(Calendar.HOUR_OF_DAY, 23)
        calendar.set(Calendar.MINUTE, 59)
        calendar.set(Calendar.SECOND, 59)
        calendar.set(Calendar.MILLISECOND, 999)
        return calendar.timeInMillis
    }

    /**
     * Check if timestamp is today in IST
     * @param timestamp Unix timestamp in milliseconds
     * @return true if the date is today in IST timezone
     */
    fun isToday(timestamp: Long): Boolean {
        val calendar = Calendar.getInstance(IST_TIMEZONE)
        val today = calendar.clone() as Calendar

        calendar.timeInMillis = timestamp

        return calendar.get(Calendar.YEAR) == today.get(Calendar.YEAR) &&
                calendar.get(Calendar.DAY_OF_YEAR) == today.get(Calendar.DAY_OF_YEAR)
    }

    /**
     * Format timestamp relative to now (e.g., "Today", "Yesterday", or date)
     * @param timestamp Unix timestamp in milliseconds
     * @return Formatted string with relative time
     */
    fun formatRelativeDate(timestamp: Long): String {
        val calendar = Calendar.getInstance(IST_TIMEZONE)
        val now = calendar.clone() as Calendar
        calendar.timeInMillis = timestamp

        return when {
            isToday(timestamp) -> "Today"
            isSameDay(timestamp, now.timeInMillis - 24 * 60 * 60 * 1000) -> "Yesterday"
            else -> formatDate(timestamp)
        }
    }

    private fun isSameDay(timestamp1: Long, timestamp2: Long): Boolean {
        val cal1 = Calendar.getInstance(IST_TIMEZONE)
        val cal2 = Calendar.getInstance(IST_TIMEZONE)
        cal1.timeInMillis = timestamp1
        cal2.timeInMillis = timestamp2

        return cal1.get(Calendar.YEAR) == cal2.get(Calendar.YEAR) &&
                cal1.get(Calendar.DAY_OF_YEAR) == cal2.get(Calendar.DAY_OF_YEAR)
    }
}
