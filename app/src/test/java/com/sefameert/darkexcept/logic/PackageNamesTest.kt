package com.sefameert.darkexcept.logic

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PackageNamesTest {

    @Test
    fun `accepts normal android package names`() {
        assertTrue(PackageNames.isValid("com.example.app"))
        assertTrue(PackageNames.isValid("com.pryshedko.mtisland"))
        assertTrue(PackageNames.isValid("a.b2.c_d"))
    }

    @Test
    fun `rejects names that could inject shell syntax`() {
        assertFalse(PackageNames.isValid("com.example; rm -rf /"))
        assertFalse(PackageNames.isValid("com.example'"))
        assertFalse(PackageNames.isValid("com.example$(id)"))
        assertFalse(PackageNames.isValid("com.example app"))
        assertFalse(PackageNames.isValid("com.example\nid"))
    }

    @Test
    fun `rejects malformed names`() {
        assertFalse(PackageNames.isValid(""))
        assertFalse(PackageNames.isValid("single"))
        assertFalse(PackageNames.isValid(".com.example"))
        assertFalse(PackageNames.isValid("com..example"))
        assertFalse(PackageNames.isValid("com.1example"))
    }
}
