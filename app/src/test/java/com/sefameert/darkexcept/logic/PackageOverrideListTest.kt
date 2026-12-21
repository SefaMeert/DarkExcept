package com.sefameert.darkexcept.logic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PackageOverrideListTest {

    @Test
    fun `parse treats null and blank values as empty`() {
        assertEquals(emptyList<String>(), PackageOverrideList.parse(null))
        assertEquals(emptyList<String>(), PackageOverrideList.parse(""))
        assertEquals(emptyList<String>(), PackageOverrideList.parse(" , ,, "))
    }

    @Test
    fun `parse trims entries and preserves order and duplicates`() {
        assertEquals(
            listOf("com.b", "com.a", "com.b"),
            PackageOverrideList.parse(" com.b ,com.a,, com.b "),
        )
    }

    @Test
    fun `add appends a missing package`() {
        assertEquals(
            listOf("com.a", "com.b"),
            PackageOverrideList.add(listOf("com.a"), "com.b"),
        )
    }

    @Test
    fun `add leaves an existing list untouched`() {
        val existing = listOf("com.a", "com.b", "com.a")
        assertEquals(existing, PackageOverrideList.add(existing, "com.a"))
    }

    @Test
    fun `remove only removes the target and keeps unknown entries`() {
        assertEquals(
            listOf("com.keep", "com.uninstalled", "com.keep"),
            PackageOverrideList.remove(
                listOf("com.keep", "com.target", "com.uninstalled", "com.target", "com.keep"),
                "com.target",
            ),
        )
    }

    @Test
    fun `serialize and parse round trip preserves uninstalled packages`() {
        val original = listOf("com.one", "com.two.not.installed", "com.three")
        assertEquals(original, PackageOverrideList.parse(PackageOverrideList.serialize(original)))
    }

    @Test
    fun `isExcluded checks the disable list`() {
        assertTrue(PackageOverrideList.isExcluded(listOf("com.a"), "com.a"))
        assertFalse(PackageOverrideList.isExcluded(listOf("com.a"), "com.b"))
    }
}
