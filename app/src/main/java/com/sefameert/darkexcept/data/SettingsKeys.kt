package com.sefameert.darkexcept.data

object SettingsKeys {
    const val FORCE_INVERT_ENABLED_SECURE = "accessibility_force_invert_color_enabled"
    const val OVERRIDE_DISABLE_SYSTEM = "accessibility_force_invert_color_override_packages_to_disable"
    const val OVERRIDE_ENABLE_SYSTEM = "accessibility_force_invert_color_override_packages_to_enable"

    val secure = setOf(FORCE_INVERT_ENABLED_SECURE)
    val system = setOf(OVERRIDE_DISABLE_SYSTEM, OVERRIDE_ENABLE_SYSTEM)
}
