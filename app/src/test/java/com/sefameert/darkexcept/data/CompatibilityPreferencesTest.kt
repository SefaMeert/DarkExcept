package com.sefameert.darkexcept.data

import com.sefameert.darkexcept.privilege.PrivilegeBackend
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CompatibilityPreferencesTest {

    private val fingerprint = "google/panther/panther:16/BUILD/12345:user/release-keys"
    private val record = CompatibilityRecord(PrivilegeBackend.ROOT, 36, fingerprint)

    private fun isValid(
        candidate: CompatibilityRecord? = record,
        backend: PrivilegeBackend = PrivilegeBackend.ROOT,
        sdkInt: Int = 36,
        buildFingerprint: String = fingerprint,
    ) = CompatibilityRecordPolicy.isValid(candidate, backend, sdkInt, buildFingerprint)

    @Test
    fun `a matching record is valid`() {
        assertTrue(isValid())
    }

    @Test
    fun `a different backend invalidates the record`() {
        assertFalse(isValid(backend = PrivilegeBackend.SHIZUKU))
    }

    @Test
    fun `a different sdk invalidates the record`() {
        assertFalse(isValid(sdkInt = 37))
    }

    @Test
    fun `a different system build invalidates the record`() {
        assertFalse(isValid(buildFingerprint = "other/build"))
    }

    @Test
    fun `no record is never valid`() {
        assertFalse(isValid(candidate = null))
    }

    @Test
    fun `parsing rejects unknown or incomplete records`() {
        assertNull(CompatibilityRecord.parse(null, 36, fingerprint))
        assertNull(CompatibilityRecord.parse("AUTO", 36, fingerprint))
        assertNull(CompatibilityRecord.parse("ROOT", -1, fingerprint))
        assertNull(CompatibilityRecord.parse("ROOT", 36, null))
        assertNull(CompatibilityRecord.parse("ROOT", 36, ""))
        assertEquals(record, CompatibilityRecord.parse("ROOT", 36, fingerprint))
    }
}
