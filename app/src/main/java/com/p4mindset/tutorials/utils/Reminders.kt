package com.p4mindset.tutorials.utils

/** Pure helpers shared by the Absentees / Pending Fees / Parent Updates screens (unit tested). */
object Whatsapp {
    /** wa.me link for a parent's number; null when there is no usable number. 10-digit numbers get +91. */
    fun url(phone: String?, message: String): String? {
        val digits = phone.orEmpty().filter { it.isDigit() }
        if (digits.isEmpty()) return null
        val to = if (digits.length == 10) "91$digits" else digits
        return "https://wa.me/$to?text=" + java.net.URLEncoder.encode(message, "UTF-8").replace("+", "%20")
    }
}

object Absence {
    data class Streak(val count: Int, val since: Long)

    /** Consecutive latest sessions missed (newest first until a present), and when that run began. */
    fun streak(records: List<Pair<Long, Boolean>>): Streak {
        val sorted = records.sortedByDescending { it.first }
        val n = sorted.takeWhile { !it.second }.size
        return Streak(n, if (n > 0) sorted[n - 1].first else 0L)
    }
}
