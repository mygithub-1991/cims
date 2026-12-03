package com.p4mindset.tutorials.utils

import android.content.Context
import android.view.View
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.lifecycleScope
import com.p4mindset.tutorials.AppDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * Extension functions to reduce boilerplate code
 */

// ============================================================================
// View Extensions
// ============================================================================

/**
 * Show/hide view with visibility
 */
fun View.show() {
    visibility = View.VISIBLE
}

fun View.hide() {
    visibility = View.GONE
}

fun View.invisible() {
    visibility = View.INVISIBLE
}

/**
 * Show/hide based on condition
 */
fun View.showIf(condition: Boolean) {
    visibility = if (condition) View.VISIBLE else View.GONE
}

/**
 * Enable/disable view
 */
fun View.enable() {
    isEnabled = true
}

fun View.disable() {
    isEnabled = false
}

// ============================================================================
// EditText Extensions
// ============================================================================

/**
 * Get trimmed text from EditText
 */
fun EditText.textTrimmed(): String = text.toString().trim()

/**
 * Get sanitized text (removes dangerous chars)
 */
fun EditText.textSanitized(): String = ValidationUtils.sanitizeInput(text.toString())

/**
 * Check if EditText is empty
 */
fun EditText.isEmpty(): Boolean = textTrimmed().isEmpty()

/**
 * Check if EditText is not empty
 */
fun EditText.isNotEmpty(): Boolean = !isEmpty()

/**
 * Hide keyboard
 */
fun View.hideKeyboard() {
    val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
    imm.hideSoftInputFromWindow(windowToken, 0)
}

/**
 * Show keyboard
 */
fun View.showKeyboard() {
    requestFocus()
    val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
    imm.showSoftInput(this, InputMethodManager.SHOW_IMPLICIT)
}

// ============================================================================
// Context Extensions
// ============================================================================

/**
 * Get database instance
 */
fun Context.getDatabase(): AppDatabase {
    return AppDatabase.getDatabase(this)
}

// ============================================================================
// Coroutine Extensions
// ============================================================================

/**
 * Launch coroutine with error handling
 */
fun LifecycleOwner.launchSafe(
    onError: ((Exception) -> Unit)? = null,
    block: suspend CoroutineScope.() -> Unit
) {
    lifecycleScope.launch {
        try {
            block()
        } catch (e: Exception) {
            onError?.invoke(e) ?: e.printStackTrace()
        }
    }
}

// ============================================================================
// String Extensions
// ============================================================================

/**
 * Truncate string to max length
 */
fun String.truncate(maxLength: Int, ellipsis: String = "..."): String {
    return if (length <= maxLength) this
    else take(maxLength - ellipsis.length) + ellipsis
}

/**
 * Capitalize first letter
 */
fun String.capitalizeFirst(): String {
    return if (isEmpty()) this
    else this[0].uppercase() + substring(1)
}

/**
 * Check if string is a valid phone number
 */
fun String.isValidPhone(): Boolean = ValidationUtils.isValidIndianPhone(this)

/**
 * Check if string is a valid email
 */
fun String.isValidEmail(): Boolean = ValidationUtils.isValidEmail(this)

/**
 * Check if string is a valid amount
 */
fun String.isValidAmount(): Boolean = ValidationUtils.isValidAmountString(this)

// ============================================================================
// Number Extensions
// ============================================================================

/**
 * Format double as currency (INR)
 */
fun Double.toRupees(): String =
    "₹" + java.lang.String.format(java.util.Locale("en", "IN"), if (this % 1.0 == 0.0) "%,.0f" else "%,.2f", this)

/**
 * Format int as currency (INR)
 */
fun Int.toRupees(): String = toDouble().toRupees()

// ============================================================================
// Date Extensions
// ============================================================================

/**
 * Format timestamp to date string
 */
fun Long.toDateString(): String {
    return java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.getDefault())
        .format(java.util.Date(this))
}

/**
 * Format timestamp to date-time string
 */
fun Long.toDateTimeString(): String {
    return java.text.SimpleDateFormat("dd/MM/yyyy HH:mm", java.util.Locale.getDefault())
        .format(java.util.Date(this))
}

/**
 * Check if timestamp is today
 */
fun Long.isToday(): Boolean {
    val today = java.util.Calendar.getInstance()
    val date = java.util.Calendar.getInstance().apply { timeInMillis = this@isToday }
    return today.get(java.util.Calendar.YEAR) == date.get(java.util.Calendar.YEAR) &&
            today.get(java.util.Calendar.DAY_OF_YEAR) == date.get(java.util.Calendar.DAY_OF_YEAR)
}

// ============================================================================
// Collection Extensions
// ============================================================================

/**
 * Safe get element at index
 */
fun <T> List<T>.getOrNull(index: Int): T? = if (index in indices) get(index) else null

/**
 * Check if list is not null and not empty
 */
fun <T> List<T>?.isNotNullOrEmpty(): Boolean = this != null && isNotEmpty()
