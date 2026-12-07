package com.p4mindset.tutorials.utils

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RemindersTest {
    private val day = 86_400_000L
    private fun r(d: Int, present: Boolean) = d * day to present

    @Test fun addsCountryCodeToTenDigits() =
        assertEquals("https://wa.me/919876543210?text=hi", Whatsapp.url("98765 43210", "hi"))

    @Test fun keepsExistingCountryCode() =
        assertEquals("https://wa.me/919876543210?text=x", Whatsapp.url("+91-98765-43210", "x"))

    @Test fun encodesSpacesAndNewlines() =
        assertTrue(Whatsapp.url("9876543210", "a b\nc")!!.endsWith("text=a%20b%0Ac"))

    @Test fun nullWithoutNumber() {
        assertNull(Whatsapp.url("", "x"))
        assertNull(Whatsapp.url(null, "x"))
        assertNull(Whatsapp.url("n/a", "x"))
    }

    @Test fun noRecordsNoStreak() = assertEquals(Absence.Streak(0, 0L), Absence.streak(emptyList()))

    @Test fun latestPresentMeansNoStreak() =
        assertEquals(0, Absence.streak(listOf(r(1, false), r(2, false), r(3, true))).count)

    @Test fun countsLatestRunInAnyInputOrder() {
        val s = Absence.streak(listOf(r(3, false), r(1, true), r(5, false), r(4, false), r(2, true)))
        assertEquals(3, s.count)
        assertEquals(3 * day, s.since)
    }

    @Test fun presentDayEndsTheRun() =
        assertEquals(1, Absence.streak(listOf(r(5, false), r(4, true), r(3, false))).count)
}
