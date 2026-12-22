package com.sefameert.darkexcept.privilege

/**
 * Narrow settings surface used by [ShizukuSettingsRunner].
 *
 * Keeping this interface free of Android types makes the command mapping unit-testable
 * without a device or a running Shizuku service.
 */
interface SettingsService {
    fun getUid(): Int
    fun getSetting(namespace: String, key: String): String?
    fun putSetting(namespace: String, key: String, value: String): Boolean
}

class AidlSettingsService(
    private val service: IShizukuSettingsService,
) : SettingsService {
    override fun getUid(): Int = service.getUid()

    override fun getSetting(namespace: String, key: String): String? =
        service.getSetting(namespace, key)

    override fun putSetting(namespace: String, key: String, value: String): Boolean =
        service.putSetting(namespace, key, value)
}
