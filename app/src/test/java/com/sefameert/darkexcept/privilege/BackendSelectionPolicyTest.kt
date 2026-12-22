package com.sefameert.darkexcept.privilege

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BackendSelectionPolicyTest {

    @Test
    fun `cold start with both methods available prefers root`() {
        assertEquals(
            PrivilegeBackend.ROOT,
            BackendSelectionPolicy.select(
                active = null,
                rootAvailable = true,
                shizukuAvailable = true,
                coldStart = true,
            ),
        )
    }

    @Test
    fun `cold start ignores a persisted shizuku active method`() {
        assertEquals(
            PrivilegeBackend.ROOT,
            BackendSelectionPolicy.select(
                active = PrivilegeBackend.SHIZUKU,
                rootAvailable = true,
                shizukuAvailable = true,
                coldStart = true,
            ),
        )
    }

    @Test
    fun `the working method is kept after startup`() {
        assertEquals(
            PrivilegeBackend.ROOT,
            BackendSelectionPolicy.select(
                active = PrivilegeBackend.ROOT,
                rootAvailable = true,
                shizukuAvailable = true,
                coldStart = false,
            ),
        )
        assertEquals(
            PrivilegeBackend.SHIZUKU,
            BackendSelectionPolicy.select(
                active = PrivilegeBackend.SHIZUKU,
                rootAvailable = true,
                shizukuAvailable = true,
                coldStart = false,
            ),
        )
    }

    @Test
    fun `the only available method is selected`() {
        assertEquals(
            PrivilegeBackend.ROOT,
            BackendSelectionPolicy.select(null, true, false, coldStart = true),
        )
        assertEquals(
            PrivilegeBackend.SHIZUKU,
            BackendSelectionPolicy.select(null, false, true, coldStart = true),
        )
    }

    @Test
    fun `a lost active method switches to the other one`() {
        assertEquals(
            PrivilegeBackend.SHIZUKU,
            BackendSelectionPolicy.select(
                active = PrivilegeBackend.ROOT,
                rootAvailable = false,
                shizukuAvailable = true,
                coldStart = false,
            ),
        )
        assertEquals(
            PrivilegeBackend.ROOT,
            BackendSelectionPolicy.select(
                active = PrivilegeBackend.SHIZUKU,
                rootAvailable = true,
                shizukuAvailable = false,
                coldStart = false,
            ),
        )
    }

    @Test
    fun `no method available selects nothing`() {
        assertNull(
            BackendSelectionPolicy.select(
                active = PrivilegeBackend.SHIZUKU,
                rootAvailable = false,
                shizukuAvailable = false,
                coldStart = false,
            ),
        )
    }
}
