package com.p4mindset.tutorials.utils

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.Calendar

class FeeMathTest {

    private fun ms(year: Int, month: Int, day: Int) =
        Calendar.getInstance().apply { clear(); set(year, month, day, 12, 0) }.timeInMillis

    @Test fun pendingIsTotalMinusPaid() = assertEquals(3000.0, FeeMath.pending(16000.0, 13000.0, false), 0.001)

    @Test fun pendingNeverNegative() = assertEquals(0.0, FeeMath.pending(1000.0, 1500.0, false), 0.001)

    @Test fun cancelledAdmissionWritesOffBalance() = assertEquals(0.0, FeeMath.pending(16000.0, 2000.0, true), 0.001)

    @Test fun noRefundIsFine() = assertNull(FeeMath.refundError(5000.0, 0.0, ""))

    @Test fun refundWithinPaidWithReasonIsFine() = assertNull(FeeMath.refundError(5000.0, 1000.0, "medical"))

    @Test fun refundCannotExceedPaid() = assertNotNull(FeeMath.refundError(5000.0, 5000.01 + 0.01, "x"))

    @Test fun refundOfFullPaidAmountAllowed() = assertNull(FeeMath.refundError(5000.0, 5000.0, "x"))

    @Test fun negativeRefundRejected() = assertNotNull(FeeMath.refundError(5000.0, -1.0, "x"))

    @Test fun refundNeedsReason() = assertNotNull(FeeMath.refundError(5000.0, 100.0, "  "))

    @Test fun startYearFromLabel() = assertEquals(2026, FeeMath.startYear("2026-2027"))

    @Test fun monthIndexRunsAprilToMarch() {
        assertEquals(0, FeeMath.monthIndex(ms(2026, Calendar.APRIL, 1), 2026))
        assertEquals(8, FeeMath.monthIndex(ms(2026, Calendar.DECEMBER, 31), 2026))
        assertEquals(9, FeeMath.monthIndex(ms(2027, Calendar.JANUARY, 1), 2026))
        assertEquals(11, FeeMath.monthIndex(ms(2027, Calendar.MARCH, 31), 2026))
    }

    @Test fun datesOutsideTheYearAreIgnored() {
        assertEquals(-1, FeeMath.monthIndex(ms(2026, Calendar.MARCH, 31), 2026))
        assertEquals(-1, FeeMath.monthIndex(ms(2027, Calendar.APRIL, 1), 2026))
    }

    @Test fun bucketsSumPerMonth() {
        val out = FeeMath.bucketByMonth(
            listOf(
                ms(2026, Calendar.APRIL, 5) to 1000.0,
                ms(2026, Calendar.APRIL, 20) to 500.0,
                ms(2027, Calendar.FEBRUARY, 2) to 250.0,
                ms(2025, Calendar.JUNE, 2) to 999.0, // other year: ignored
            ),
            2026
        )
        val expected = DoubleArray(12).also { it[0] = 1500.0; it[10] = 250.0 }
        assertArrayEquals(expected, out, 0.001)
    }

    @Test fun refundEntryReducesNetCollected() {
        // a payment of 5000 and a refund booked as -1000 nets to 4000 in the same month
        val out = FeeMath.bucketByMonth(listOf(ms(2026, Calendar.JULY, 1) to 5000.0, ms(2026, Calendar.JULY, 9) to -1000.0), 2026)
        assertEquals(4000.0, out[3], 0.001)
    }
}
