package com.sefameert.darkexcept.data

import com.sefameert.darkexcept.logic.KeyReadStatus
import com.sefameert.darkexcept.logic.KeyWriteStatus
import com.sefameert.darkexcept.privilege.SettingsService
import com.sefameert.darkexcept.privilege.ShizukuSettingsRunner
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CompatibilityProbeTest {

    private val enabled = SettingsKeys.FORCE_INVERT_ENABLED_SECURE
    private val disable = SettingsKeys.OVERRIDE_DISABLE_SYSTEM
    private val enable = SettingsKeys.OVERRIDE_ENABLE_SYSTEM

    @Test
    fun `only the three force invert keys are queried`() {
        val runner = FakeRunner(
            mutableMapOf(enabled to "1", disable to "com.a", enable to "com.b"),
        )

        CompatibilityProbe(runner).run()

        assertTrue(runner.commands.none { it.startsWith("settings list") })
        val touchedKeys = runner.commands
            .filter { it.startsWith("settings ") }
            .map { it.split(' ')[3] }
            .toSet()
        assertEquals(setOf(enabled, disable, enable), touchedKeys)
    }

    @Test
    fun `existing values are written back unchanged and verified`() {
        val runner = FakeRunner(mutableMapOf(enabled to "1", disable to "com.a,com.b"))

        val result = CompatibilityProbe(runner).run()

        assertEquals(KeyWriteStatus.SUCCESS, result.enabledKey.writeStatus)
        assertEquals(KeyWriteStatus.SUCCESS, result.disableKey.writeStatus)
        assertEquals("1", runner.values[enabled])
        assertEquals("com.a,com.b", runner.values[disable])
        assertTrue(runner.commands.contains("settings put secure $enabled '1'"))
        assertTrue(runner.commands.contains("settings put system $disable 'com.a,com.b'"))
    }

    @Test
    fun `missing keys are never created`() {
        val runner = FakeRunner()

        val result = CompatibilityProbe(runner).run()

        assertEquals(KeyReadStatus.MISSING, result.enabledKey.readStatus)
        assertEquals(KeyReadStatus.MISSING, result.disableKey.readStatus)
        assertEquals(KeyWriteStatus.NOT_ATTEMPTED, result.enabledKey.writeStatus)
        assertTrue(runner.commands.none { it.startsWith("settings put") })
    }

    @Test
    fun `an empty value is distinguished and written back`() {
        val runner = FakeRunner(mutableMapOf(enabled to ""))

        val result = CompatibilityProbe(runner).run()

        assertEquals(KeyReadStatus.EMPTY, result.enabledKey.readStatus)
        assertEquals(KeyWriteStatus.SUCCESS, result.enabledKey.writeStatus)
        assertTrue(runner.commands.contains("settings put secure $enabled ''"))
    }

    @Test
    fun `a read error is reported without a write`() {
        val runner = FakeRunner(mutableMapOf(enabled to "1")).apply {
            failReads += enabled
        }

        val result = CompatibilityProbe(runner).run()

        assertEquals(KeyReadStatus.ERROR, result.enabledKey.readStatus)
        assertEquals(KeyWriteStatus.NOT_ATTEMPTED, result.enabledKey.writeStatus)
        assertTrue(runner.commands.none { it.startsWith("settings put secure $enabled") })
    }

    @Test
    fun `a failed write is reported`() {
        val runner = FakeRunner(mutableMapOf(enabled to "1")).apply {
            failWrites = true
        }

        val result = CompatibilityProbe(runner).run()

        assertEquals(KeyWriteStatus.ERROR, result.enabledKey.writeStatus)
    }

    @Test
    fun `a read back mismatch is reported`() {
        val runner = FakeRunner(mutableMapOf(enabled to "1")).apply {
            corruptWrites = true
        }

        val result = CompatibilityProbe(runner).run()

        assertEquals(KeyWriteStatus.MISMATCH, result.enabledKey.writeStatus)
    }

    @Test
    fun `a value changed before the write is not overwritten`() {
        val runner = FakeRunner(mutableMapOf(enabled to "1")).apply {
            changeOnSecondRead = enabled to "0"
        }

        val result = CompatibilityProbe(runner).run()

        assertEquals(KeyWriteStatus.SKIPPED_CHANGED, result.enabledKey.writeStatus)
        assertEquals("0", runner.values[enabled])
        assertTrue(runner.commands.none { it.startsWith("settings put secure $enabled") })
    }

    @Test
    fun `root and shizuku runners produce the same evidence`() {
        val initial = mapOf(enabled to "1", disable to "com.a")
        val rootResult = CompatibilityProbe(FakeRunner(initial.toMutableMap())).run()

        val serviceValues = initial.entries.associateTo(mutableMapOf()) { (key, value) ->
            val namespace = if (key == enabled) "secure" else "system"
            "$namespace:$key" to value
        }
        val shizukuResult = CompatibilityProbe(
            ShizukuSettingsRunner(FakeSettingsService(serviceValues)),
        ).run()

        assertEquals(rootResult, shizukuResult)
        assertFalse(shizukuResult.enabledKey.writeStatus == KeyWriteStatus.NOT_ATTEMPTED)
    }
}

private class FakeRunner(
    val values: MutableMap<String, String> = mutableMapOf(),
) : CommandRunner {
    val commands = mutableListOf<String>()
    val failReads = mutableSetOf<String>()
    var failWrites = false
    var corruptWrites = false
    var changeOnSecondRead: Pair<String, String>? = null
    private val reads = mutableMapOf<String, Int>()

    override fun run(command: String): ShellResult {
        commands += command
        return when {
            command.startsWith("settings get ") -> {
                val key = command.split(' ')[3]
                if (key in failReads) return ShellResult(1, "read failed")
                val count = reads.getOrDefault(key, 0) + 1
                reads[key] = count
                changeOnSecondRead?.let { (changedKey, newValue) ->
                    if (count == 2 && changedKey == key) values[key] = newValue
                }
                ShellResult(0, values[key] ?: "null")
            }

            command.startsWith("settings put ") -> {
                if (failWrites) return ShellResult(1, "write failed")
                val rest = command.removePrefix("settings put ")
                val afterNamespace = rest.substringAfter(' ')
                val key = afterNamespace.substringBefore(' ')
                val value = unquote(afterNamespace.substringAfter(' ', ""))
                values[key] = if (corruptWrites) "$value-corrupted" else value
                ShellResult(0, "")
            }

            else -> ShellResult(1, "unsupported command: $command")
        }
    }

    private fun unquote(raw: String): String =
        if (raw.length >= 2 && raw.startsWith("'") && raw.endsWith("'")) {
            raw.substring(1, raw.length - 1).replace("'\\''", "'")
        } else {
            raw
        }
}

private class FakeSettingsService(
    val values: MutableMap<String, String> = mutableMapOf(),
) : SettingsService {
    override fun getUid(): Int = 2000

    override fun getSetting(namespace: String, key: String): String? =
        values["$namespace:$key"]

    override fun putSetting(namespace: String, key: String, value: String): Boolean {
        values["$namespace:$key"] = value
        return true
    }
}
