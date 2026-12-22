package com.sefameert.darkexcept.data

import com.sefameert.darkexcept.privilege.PrivilegeBackend
import org.junit.Assert.assertEquals
import org.junit.Test

class PrivilegePreferencesTest {

    @Test
    fun `missing or unknown values fall back to root`() {
        assertEquals(PrivilegeBackend.ROOT, PrivilegePreferences.parseBackend(null))
        assertEquals(PrivilegeBackend.ROOT, PrivilegePreferences.parseBackend(""))
        assertEquals(PrivilegeBackend.ROOT, PrivilegePreferences.parseBackend("AUTO"))
    }

    @Test
    fun `saved backend names are restored`() {
        assertEquals(PrivilegeBackend.ROOT, PrivilegePreferences.parseBackend("ROOT"))
        assertEquals(PrivilegeBackend.SHIZUKU, PrivilegePreferences.parseBackend("SHIZUKU"))
    }
}
