package com.sefameert.darkexcept.privilege

import android.os.Process
import androidx.annotation.Keep
import com.sefameert.darkexcept.data.SettingsKeys
import java.util.concurrent.TimeUnit

/**
 * Shizuku UserService that runs with the identity of the Shizuku server (shell UID 2000
 * when Shizuku was started through ADB, or UID 0 when started through root).
 *
 * The AIDL surface is deliberately narrow: only the three force-invert keys known to
 * DarkExcept can be read or written, and values are validated before being passed as
 * separate argv entries to `/system/bin/settings` (no shell string is built).
 */
@Keep
class ShizukuSettingsService : IShizukuSettingsService.Stub() {

    override fun destroy() {
        System.exit(0)
    }

    override fun getUid(): Int = Process.myUid()

    override fun getSetting(namespace: String?, key: String?): String? {
        requireAllowed(namespace, key)
        return runSettings("get", namespace!!, key!!)
    }

    override fun putSetting(namespace: String?, key: String?, value: String?): Boolean {
        requireAllowed(namespace, key)
        require(value != null && isAllowedValue(key!!, value)) { "Unsupported setting value" }
        runSettings("put", namespace!!, key, value)
        return true
    }

    private fun requireAllowed(namespace: String?, key: String?) {
        val allowed = when (namespace) {
            "secure" -> key == SettingsKeys.FORCE_INVERT_ENABLED_SECURE
            "system" -> key == SettingsKeys.OVERRIDE_DISABLE_SYSTEM ||
                key == SettingsKeys.OVERRIDE_ENABLE_SYSTEM
            else -> false
        }
        require(allowed) { "Unsupported setting" }
    }

    private fun isAllowedValue(key: String, value: String): Boolean {
        if (value.length > MAX_VALUE_LENGTH || value.any { it.isISOControl() }) return false
        return when (key) {
            SettingsKeys.FORCE_INVERT_ENABLED_SECURE -> value == "0" || value == "1"
            SettingsKeys.OVERRIDE_DISABLE_SYSTEM,
            SettingsKeys.OVERRIDE_ENABLE_SYSTEM,
            -> PACKAGE_LIST.matches(value)
            else -> false
        }
    }

    private fun runSettings(vararg args: String): String {
        val process = ProcessBuilder(listOf(SETTINGS_BINARY) + args)
            .redirectErrorStream(true)
            .start()
        val output = process.inputStream.bufferedReader().use { it.readText() }.trim()
        if (!process.waitFor(TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
            process.destroyForcibly()
            throw IllegalStateException("settings command timed out")
        }
        check(process.exitValue() == 0) {
            "settings command failed with exit code ${process.exitValue()}"
        }
        return output
    }

    private companion object {
        const val SETTINGS_BINARY = "/system/bin/settings"
        const val TIMEOUT_SECONDS = 10L
        const val MAX_VALUE_LENGTH = 4096
        val PACKAGE_LIST = Regex("^[A-Za-z0-9_.,-]*$")
    }
}
