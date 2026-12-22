package com.sefameert.darkexcept.privilege

import com.sefameert.darkexcept.data.SettingsKeys
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ShizukuSettingsRunnerTest {

    private fun runner(
        service: FakeSettingsService = FakeSettingsService(),
    ): ShizukuSettingsRunner = ShizukuSettingsRunner(service)

    @Test
    fun `id reports the service uid`() {
        val result = runner(FakeSettingsService(uidValue = 2000)).run("id")

        assertEquals(0, result.exitCode)
        assertTrue(result.output.contains("uid=2000"))
    }

    @Test
    fun `secure get is forwarded to the service`() {
        val service = FakeSettingsService().apply {
            values["secure:${SettingsKeys.FORCE_INVERT_ENABLED_SECURE}"] = "1"
        }

        val result = runner(service).run(
            "settings get secure ${SettingsKeys.FORCE_INVERT_ENABLED_SECURE}",
        )

        assertEquals(0, result.exitCode)
        assertEquals("1", result.trimmedOutput)
    }

    @Test
    fun `unset value is returned as null text`() {
        val result = runner().run(
            "settings get system ${SettingsKeys.OVERRIDE_DISABLE_SYSTEM}",
        )

        assertEquals(0, result.exitCode)
        assertEquals("null", result.trimmedOutput)
    }

    @Test
    fun `secure put is parsed and forwarded`() {
        val service = FakeSettingsService()

        val result = runner(service).run(
            "settings put secure ${SettingsKeys.FORCE_INVERT_ENABLED_SECURE} 1",
        )

        assertEquals(0, result.exitCode)
        assertEquals("1", service.values["secure:${SettingsKeys.FORCE_INVERT_ENABLED_SECURE}"])
    }

    @Test
    fun `quoted package list is unquoted before writing`() {
        val service = FakeSettingsService()

        val result = runner(service).run(
            "settings put system ${SettingsKeys.OVERRIDE_DISABLE_SYSTEM} 'com.a,com.b'",
        )

        assertEquals(0, result.exitCode)
        assertEquals("com.a,com.b", service.values["system:${SettingsKeys.OVERRIDE_DISABLE_SYSTEM}"])
    }

    @Test
    fun `failed service write becomes a failed shell result`() {
        val service = FakeSettingsService(failWrites = true)

        val result = runner(service).run(
            "settings put system ${SettingsKeys.OVERRIDE_DISABLE_SYSTEM} 'com.a'",
        )

        assertEquals(1, result.exitCode)
    }

    @Test
    fun `secure list only includes observed force invert keys`() {
        val service = FakeSettingsService().apply {
            values["secure:${SettingsKeys.FORCE_INVERT_ENABLED_SECURE}"] = "1"
        }

        val result = runner(service).run("settings list secure")

        assertEquals(0, result.exitCode)
        assertEquals(
            "${SettingsKeys.FORCE_INVERT_ENABLED_SECURE}=1",
            result.trimmedOutput,
        )
    }

    @Test
    fun `system list skips null values`() {
        val service = FakeSettingsService().apply {
            values["system:${SettingsKeys.OVERRIDE_DISABLE_SYSTEM}"] = "com.a"
            values["system:${SettingsKeys.OVERRIDE_ENABLE_SYSTEM}"] = "null"
        }

        val result = runner(service).run("settings list system")

        assertEquals(0, result.exitCode)
        assertEquals(
            "${SettingsKeys.OVERRIDE_DISABLE_SYSTEM}=com.a",
            result.trimmedOutput,
        )
    }

    @Test
    fun `unsupported command is rejected`() {
        val result = runner().run("rm -rf /")

        assertEquals(1, result.exitCode)
    }

    @Test
    fun `service exception becomes a failed shell result`() {
        val service = FakeSettingsService(throwOnGet = true)

        val result = runner(service).run(
            "settings get secure ${SettingsKeys.FORCE_INVERT_ENABLED_SECURE}",
        )

        assertEquals(1, result.exitCode)
    }
}

private class FakeSettingsService(
    var uidValue: Int = 2000,
    val values: MutableMap<String, String> = mutableMapOf(),
    var failWrites: Boolean = false,
    var throwOnGet: Boolean = false,
) : SettingsService {
    override fun getUid(): Int = uidValue

    override fun getSetting(namespace: String, key: String): String? {
        if (throwOnGet) throw IllegalStateException("service unavailable")
        return values["$namespace:$key"]
    }

    override fun putSetting(namespace: String, key: String, value: String): Boolean {
        if (failWrites) return false
        values["$namespace:$key"] = value
        return true
    }
}
