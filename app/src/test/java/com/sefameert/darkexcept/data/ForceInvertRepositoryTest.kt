package com.sefameert.darkexcept.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ForceInvertRepositoryTest {

    private val enabledKey = SettingsKeys.FORCE_INVERT_ENABLED_SECURE
    private val disableKey = SettingsKeys.OVERRIDE_DISABLE_SYSTEM

    @Test
    fun `root check accepts uid zero`() {
        assertTrue(ForceInvertRepository(FakeSettingsRunner()).isRootAvailable())
    }

    @Test
    fun `root check rejects a shell uid`() {
        assertFalse(ForceInvertRepository(FakeSettingsRunner(root = false)).isRootAvailable())
    }

    @Test
    fun `root probe reports a detail when access is unavailable`() {
        val probe = ForceInvertRepository(FakeSettingsRunner(root = false)).probeRoot()

        assertFalse(probe.available)
        assertTrue(!probe.detail.isNullOrBlank())
    }

    @Test
    fun `enabling writes the value and verifies it`() {
        val fake = FakeSettingsRunner()
        val result = ForceInvertRepository(fake).setForceInvertEnabled(true)

        assertTrue(result.success)
        assertEquals(true, result.actual)
        assertEquals("1", fake.values[enabledKey])
    }

    @Test
    fun `a write that the system drops is reported as failure with the actual value`() {
        val fake = FakeSettingsRunner(initial = mapOf(enabledKey to "0"))
        fake.ignoreWrites = true

        val result = ForceInvertRepository(fake).setForceInvertEnabled(true)

        assertFalse(result.success)
        assertEquals(false, result.actual)
    }

    @Test
    fun `excluding a package preserves other entries including uninstalled ones`() {
        val fake = FakeSettingsRunner(
            initial = mapOf(disableKey to "com.keep.one,com.not.installed"),
        )

        val result = ForceInvertRepository(fake)
            .setPackageExcluded("com.example.new", excluded = true)

        assertTrue(result.success)
        assertEquals(
            listOf("com.keep.one", "com.not.installed", "com.example.new"),
            result.actualList,
        )
        assertEquals(
            "com.keep.one,com.not.installed,com.example.new",
            fake.values[disableKey],
        )
    }

    @Test
    fun `un-excluding removes only the target package`() {
        val fake = FakeSettingsRunner(
            initial = mapOf(disableKey to "com.a,com.keep,com.a"),
        )

        val result = ForceInvertRepository(fake)
            .setPackageExcluded("com.a", excluded = false)

        assertTrue(result.success)
        assertEquals(listOf("com.keep"), result.actualList)
    }

    @Test
    fun `invalid package name never runs a settings command`() {
        val fake = FakeSettingsRunner()

        val result = ForceInvertRepository(fake)
            .setPackageExcluded("com.example; id", excluded = true)

        assertFalse(result.success)
        assertTrue(fake.commands.none { it.startsWith("settings put") })
    }

    @Test
    fun `exclusion write that the system drops is a failure`() {
        val fake = FakeSettingsRunner(initial = mapOf(disableKey to "com.keep"))
        fake.ignoreWrites = true

        val result = ForceInvertRepository(fake)
            .setPackageExcluded("com.new", excluded = true)

        assertFalse(result.success)
        assertEquals(false, result.actualExcluded)
        assertEquals(listOf("com.keep"), result.actualList)
    }

    @Test
    fun `observed keys come from the settings lists`() {
        val fake = FakeSettingsRunner(
            initial = mapOf(
                enabledKey to "1",
                disableKey to "com.a",
            ),
        )

        assertEquals(
            setOf(enabledKey, disableKey),
            ForceInvertRepository(fake).observedSettingKeys(),
        )
    }

    @Test
    fun `missing values read as unset`() {
        val repository = ForceInvertRepository(FakeSettingsRunner())

        assertEquals(false, repository.readForceInvertEnabled())
        assertEquals(emptyList<String>(), repository.readExcludedPackages())
        assertEquals(SystemState(false, emptyList()), repository.readState())
    }
}

/**
 * Small in-memory stand-in for `settings` and `su`. It only understands the commands that
 * the repository is allowed to issue, which also documents that surface.
 */
private class FakeSettingsRunner(
    initial: Map<String, String> = emptyMap(),
    private val root: Boolean = true,
) : CommandRunner {
    val values: MutableMap<String, String> = initial.toMutableMap()
    val commands = mutableListOf<String>()
    var ignoreWrites = false

    private val namespaces = mapOf(
        SettingsKeys.FORCE_INVERT_ENABLED_SECURE to "secure",
        SettingsKeys.OVERRIDE_DISABLE_SYSTEM to "system",
        SettingsKeys.OVERRIDE_ENABLE_SYSTEM to "system",
    )

    override fun run(command: String): ShellResult {
        commands += command
        return when {
            command == "id" -> ShellResult(
                0,
                if (root) {
                    "uid=0(root) gid=0(root) contexts=u:r:su:s0"
                } else {
                    "uid=2000(shell) gid=2000(shell)"
                },
            )

            command.startsWith("settings get ") -> {
                val key = command.split(' ')[3]
                ShellResult(0, values[key] ?: "null")
            }

            command.startsWith("settings put ") -> {
                val remainder = command.removePrefix("settings put ")
                val afterNamespace = remainder.substringAfter(' ')
                val key = afterNamespace.substringBefore(' ')
                val rawValue = afterNamespace.substringAfter(' ', "")
                val value = unquote(rawValue)
                if (!ignoreWrites) {
                    values[key] = value
                }
                ShellResult(0, "")
            }

            command.startsWith("settings list ") -> {
                val namespace = command.removePrefix("settings list ")
                val output = values.entries
                    .filter { namespaces[it.key] == namespace }
                    .joinToString("\n") { "${it.key}=${it.value}" }
                ShellResult(0, output)
            }

            else -> ShellResult(1, "unsupported command: $command")
        }
    }

    private fun unquote(raw: String): String {
        if (raw.length >= 2 && raw.startsWith("'") && raw.endsWith("'")) {
            return raw.substring(1, raw.length - 1).replace("'\\''", "'")
        }
        return raw
    }
}
