package com.p4mindset.tutorials

/**
 * Data class combining Student with calculated paid fees
 *
 * This is used throughout the app to display student data with their payment status.
 * The paidFees is calculated dynamically from fee_records table, not stored in the student record.
 */
data class StudentWithFees(
    val student: Student,
    val paidFees: Double
) {
    val remainingFees: Double
        get() = student.totalFees - paidFees

    val isFullyPaid: Boolean
        get() = paidFees >= student.totalFees

    val paymentPercentage: Int
        get() = if (student.totalFees > 0) {
            ((paidFees / student.totalFees) * 100).toInt()
        } else 0
}
