package com.p4mindset.tutorials.utils

import java.util.Calendar

/** Pure money / date rules, kept free of Android types so they can be unit-tested on the JVM. */
object FeeMath {

    /** Unpaid balance; a cancelled admission has its balance written off. */
    fun pending(total: Double, paid: Double, cancelled: Boolean): Double =
        if (cancelled) 0.0 else maxOf(0.0, total - paid)

    /** Why a refund request is not allowed, or null when it is fine. */
    fun refundError(paid: Double, refund: Double, refundReason: String): String? = when {
        refund < 0 -> "Refund cannot be negative"
        refund > paid + 0.005 -> "Refund cannot exceed the amount paid (" + String.format(java.util.Locale.US, "%.2f", paid) + ")"
        refund > 0 && refundReason.isBlank() -> "Enter why the refund is being given"
        else -> null
    }

    /** "2026-2027" -> 2026 */
    fun startYear(label: String): Int = label.substringBefore('-').toInt()

    /** 0 = April ... 11 = March of the academic year starting in [startYear]; -1 when outside it. */
    fun monthIndex(dateMs: Long, startYear: Int): Int {
        val c = Calendar.getInstance().apply { timeInMillis = dateMs }
        val y = c.get(Calendar.YEAR)
        val m = c.get(Calendar.MONTH) // 0 = Jan
        return when {
            y == startYear && m >= Calendar.APRIL -> m - Calendar.APRIL
            y == startYear + 1 && m <= Calendar.MARCH -> m + 9
            else -> -1
        }
    }

    /** Sum of (date, amount) pairs per month of the academic year; dates outside the year are ignored. */
    fun bucketByMonth(items: List<Pair<Long, Double>>, startYear: Int): DoubleArray {
        val out = DoubleArray(12)
        items.forEach { (date, amount) -> monthIndex(date, startYear).let { if (it >= 0) out[it] += amount } }
        return out
    }
}
