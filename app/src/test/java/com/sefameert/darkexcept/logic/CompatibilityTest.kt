package com.sefameert.darkexcept.logic

import com.sefameert.darkexcept.data.SettingsKeys
import org.junit.Assert.assertEquals
import org.junit.Test

class CompatibilityTest {

    @Test
    fun `older sdk is unsupported even with root and keys`() {
        assertEquals(
            CompatibilityStatus.UNSUPPORTED,
            Compatibility.evaluate(
                CompatibilityFacts(
                    sdkInt = 35,
                    privilegeGranted = true,
                    observedSettingKeys = setOf(SettingsKeys.FORCE_INVERT_ENABLED_SECURE),
                ),
            ),
        )
    }

    @Test
    fun `sdk 36 without root is unverified`() {
        assertEquals(
            CompatibilityStatus.UNVERIFIED,
            Compatibility.evaluate(
                CompatibilityFacts(
                    sdkInt = 36,
                    privilegeGranted = false,
                    observedSettingKeys = emptySet(),
                ),
            ),
        )
    }

    @Test
    fun `sdk 36 with root but no observed keys is unverified`() {
        assertEquals(
            CompatibilityStatus.UNVERIFIED,
            Compatibility.evaluate(
                CompatibilityFacts(
                    sdkInt = 36,
                    privilegeGranted = true,
                    observedSettingKeys = emptySet(),
                ),
            ),
        )
    }

    @Test
    fun `sdk 36 with root and an observed key is supported`() {
        assertEquals(
            CompatibilityStatus.SUPPORTED,
            Compatibility.evaluate(
                CompatibilityFacts(
                    sdkInt = 36,
                    privilegeGranted = true,
                    observedSettingKeys = setOf(SettingsKeys.OVERRIDE_DISABLE_SYSTEM),
                ),
            ),
        )
    }
}
