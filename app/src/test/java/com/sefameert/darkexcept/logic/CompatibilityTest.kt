package com.sefameert.darkexcept.logic

import org.junit.Assert.assertEquals
import org.junit.Test

class CompatibilityTest {

    private fun evidence(
        sdkInt: Int = 36,
        privilegeGranted: Boolean = true,
        enabledKey: KeyEvidence = verified(),
        disableKey: KeyEvidence = verified(),
        enableKey: KeyEvidence = read(value = "com.a"),
    ) = CompatibilityEvidence(sdkInt, privilegeGranted, enabledKey, disableKey, enableKey)

    private fun verified(value: String = "1") = KeyEvidence(
        readStatus = KeyReadStatus.VALUE,
        value = value,
        writeStatus = KeyWriteStatus.SUCCESS,
    )

    private fun read(value: String? = null, status: KeyReadStatus = KeyReadStatus.VALUE) =
        KeyEvidence(readStatus = status, value = value)

    @Test
    fun `older sdk is unsupported`() {
        assertEquals(
            CompatibilityStatus.UNSUPPORTED,
            Compatibility.evaluate(evidence(sdkInt = 35)),
        )
    }

    @Test
    fun `android 16 is supported with verified access`() {
        assertEquals(
            CompatibilityStatus.SUPPORTED,
            Compatibility.evaluate(evidence(sdkInt = 36)),
        )
    }

    @Test
    fun `android 17 has no upper sdk limit`() {
        assertEquals(
            CompatibilityStatus.SUPPORTED,
            Compatibility.evaluate(evidence(sdkInt = 37)),
        )
    }

    @Test
    fun `a much higher sdk is still evaluated by evidence`() {
        assertEquals(
            CompatibilityStatus.SUPPORTED,
            Compatibility.evaluate(evidence(sdkInt = 45)),
        )
        assertEquals(
            CompatibilityStatus.UNVERIFIED,
            Compatibility.evaluate(
                evidence(sdkInt = 45, enabledKey = read(status = KeyReadStatus.MISSING)),
            ),
        )
    }

    @Test
    fun `no privilege is unverified`() {
        assertEquals(
            CompatibilityStatus.UNVERIFIED,
            Compatibility.evaluate(evidence(privilegeGranted = false)),
        )
    }

    @Test
    fun `a missing key is unverified not unsupported`() {
        assertEquals(
            CompatibilityStatus.UNVERIFIED,
            Compatibility.evaluate(
                evidence(
                    enabledKey = read(status = KeyReadStatus.MISSING),
                    disableKey = read(status = KeyReadStatus.MISSING),
                ),
            ),
        )
    }

    @Test
    fun `an empty value without write verification is unverified`() {
        assertEquals(
            CompatibilityStatus.UNVERIFIED,
            Compatibility.evaluate(
                evidence(enabledKey = read(value = "", status = KeyReadStatus.EMPTY)),
            ),
        )
    }

    @Test
    fun `an empty value verified by write is supported`() {
        assertEquals(
            CompatibilityStatus.SUPPORTED,
            Compatibility.evaluate(
                evidence(
                    enabledKey = KeyEvidence(
                        KeyReadStatus.EMPTY,
                        "",
                        KeyWriteStatus.SUCCESS,
                    ),
                ),
            ),
        )
    }

    @Test
    fun `a read failure is an access error`() {
        assertEquals(
            CompatibilityStatus.ACCESS_ERROR,
            Compatibility.evaluate(
                evidence(enabledKey = read(status = KeyReadStatus.ERROR)),
            ),
        )
    }

    @Test
    fun `a write failure is an access error`() {
        assertEquals(
            CompatibilityStatus.ACCESS_ERROR,
            Compatibility.evaluate(
                evidence(
                    enabledKey = KeyEvidence(
                        KeyReadStatus.VALUE,
                        "1",
                        KeyWriteStatus.ERROR,
                    ),
                ),
            ),
        )
    }

    @Test
    fun `a read back mismatch is an access error`() {
        assertEquals(
            CompatibilityStatus.ACCESS_ERROR,
            Compatibility.evaluate(
                evidence(
                    disableKey = KeyEvidence(
                        KeyReadStatus.VALUE,
                        "com.a",
                        KeyWriteStatus.MISMATCH,
                    ),
                ),
            ),
        )
    }

    @Test
    fun `a concurrent change is unverified not an access error`() {
        assertEquals(
            CompatibilityStatus.UNVERIFIED,
            Compatibility.evaluate(
                evidence(
                    enabledKey = KeyEvidence(
                        KeyReadStatus.VALUE,
                        "1",
                        KeyWriteStatus.SKIPPED_CHANGED,
                    ),
                ),
            ),
        )
    }

    @Test
    fun `the read only enable key does not change the decision`() {
        val withoutEnableKey = Compatibility.evaluate(
            evidence(enableKey = read(status = KeyReadStatus.MISSING)),
        )
        val withEnableKey = Compatibility.evaluate(
            evidence(enableKey = read(value = "com.b")),
        )

        assertEquals(CompatibilityStatus.SUPPORTED, withoutEnableKey)
        assertEquals(withEnableKey, withoutEnableKey)
    }
}
