package com.p4mindset.tutorials.auth

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AccessTest {
    private val reception = mapOf("students" to "rw", "fee_records" to "r", "expenses" to "")

    @Test fun adminCanDoAnythingEvenWithoutPermissionData() {
        assertTrue(Access.can("admin", null, "expenses", write = true))
        assertEquals("rw", Access.level("admin", emptyMap(), "users"))
    }

    @Test fun readOnlyModuleAllowsViewButNotChange() {
        assertTrue(Access.can("reception", reception, "fee_records"))
        assertFalse(Access.can("reception", reception, "fee_records", write = true))
    }

    @Test fun writableModule() = assertTrue(Access.can("reception", reception, "students", write = true))

    @Test fun missingOrEmptyModuleIsDenied() {
        assertFalse(Access.can("reception", reception, "expenses"))
        assertFalse(Access.can("reception", reception, "unknown"))
    }

    @Test fun noRoleOrNoPermissionsMeansDeniedForStaff() {
        assertFalse(Access.can(null, reception, "students"))
        assertFalse(Access.can("teacher", null, "attendance"))
    }
}
