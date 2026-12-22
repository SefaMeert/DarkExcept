package com.sefameert.darkexcept.logic

import com.sefameert.darkexcept.data.SettingsKeys

enum class CompatibilityStatus {
    CHECKING,
    SUPPORTED,
    UNVERIFIED,
    UNSUPPORTED,
}

data class CompatibilityFacts(
    val sdkInt: Int,
    val privilegeGranted: Boolean,
    val observedSettingKeys: Set<String>,
)

/**
 * Decides whether writes may be attempted.
 *
 * Android 16 (SDK 36) is necessary but not sufficient: the force-invert mechanism is a
 * framework feature that an OEM may omit even when the SDK level matches. We only mark the
 * ROM as supported when at least one of the relevant settings keys has actually been
 * observed in the settings provider. Merely being able to run `settings get` is not treated
 * as proof.
 */
object Compatibility {
    const val REQUIRED_SDK = 36

    fun evaluate(facts: CompatibilityFacts): CompatibilityStatus = when {
        facts.sdkInt < REQUIRED_SDK -> CompatibilityStatus.UNSUPPORTED
        !facts.privilegeGranted -> CompatibilityStatus.UNVERIFIED
        facts.observedSettingKeys.isEmpty() -> CompatibilityStatus.UNVERIFIED
        else -> CompatibilityStatus.SUPPORTED
    }

    fun allRelevantKeys(): Set<String> = setOf(
        SettingsKeys.FORCE_INVERT_ENABLED_SECURE,
        SettingsKeys.OVERRIDE_DISABLE_SYSTEM,
        SettingsKeys.OVERRIDE_ENABLE_SYSTEM,
    )
}
