package com.sefameert.darkexcept.data

import com.sefameert.darkexcept.logic.PackageNames
import com.sefameert.darkexcept.logic.PackageOverrideList

data class SystemState(
    val forceInvertEnabled: Boolean,
    val excludedPackages: List<String>,
)

data class EnabledWriteResult(
    val success: Boolean,
    val actual: Boolean?,
)

data class PackageWriteResult(
    val success: Boolean,
    val actualExcluded: Boolean?,
    val actualList: List<String>?,
)

data class RootProbe(
    val available: Boolean,
    val detail: String?,
)

/**
 * Reads and writes the Android 16 force-invert settings through a root shell.
 *
 * Every write is followed by a fresh read. The caller only receives success when the value
 * that the system reports back matches what was requested.
 */
class ForceInvertRepository(
    private val runner: CommandRunner,
) {
    fun probeRoot(): RootProbe {
        val result = runner.run("id")
        val available = result.succeeded && ROOT_UID.containsMatchIn(result.output)
        val detail = if (available) {
            null
        } else {
            result.trimmedOutput.ifEmpty { "exit code ${result.exitCode}" }
        }
        return RootProbe(available, detail)
    }

    fun isRootAvailable(): Boolean = probeRoot().available

    fun readForceInvertEnabled(): Boolean? {
        val result = runner.run("settings get secure ${SettingsKeys.FORCE_INVERT_ENABLED_SECURE}")
        if (!result.succeeded) return null
        return when (val value = result.trimmedOutput) {
            "", "null", "0" -> false
            "1" -> true
            else -> value.toIntOrNull()?.let { it != 0 }
        }
    }

    fun readExcludedPackages(): List<String>? {
        val result = runner.run("settings get system ${SettingsKeys.OVERRIDE_DISABLE_SYSTEM}")
        if (!result.succeeded) return null
        return if (result.trimmedOutput == "null") {
            emptyList()
        } else {
            PackageOverrideList.parse(result.trimmedOutput)
        }
    }

    fun readState(): SystemState? {
        val enabled = readForceInvertEnabled() ?: return null
        val excluded = readExcludedPackages() ?: return null
        return SystemState(enabled, excluded)
    }

    /**
     * Returns the subset of the force-invert keys that the settings provider currently knows.
     * Used as ROM evidence; absence is reported as "unverified", never as "supported".
     */
    fun observedSettingKeys(): Set<String> {
        val observed = mutableSetOf<String>()
        collectKeys("secure", SettingsKeys.secure, observed)
        collectKeys("system", SettingsKeys.system, observed)
        return observed
    }

    private fun collectKeys(namespace: String, keys: Set<String>, into: MutableSet<String>) {
        val result = runner.run("settings list $namespace")
        if (!result.succeeded) return
        result.output.lineSequence()
            .map { it.substringBefore('=').trim() }
            .filter { it in keys }
            .forEach { into += it }
    }

    fun setForceInvertEnabled(enabled: Boolean): EnabledWriteResult {
        val value = if (enabled) "1" else "0"
        val write = runner.run("settings put secure ${SettingsKeys.FORCE_INVERT_ENABLED_SECURE} $value")
        val actual = readForceInvertEnabled()
        return EnabledWriteResult(write.succeeded && actual == enabled, actual)
    }

    fun setPackageExcluded(packageName: String, excluded: Boolean): PackageWriteResult {
        if (!PackageNames.isValid(packageName)) {
            return PackageWriteResult(false, null, null)
        }

        val current = readExcludedPackages()
            ?: return PackageWriteResult(false, null, null)
        val updated = if (excluded) {
            PackageOverrideList.add(current, packageName)
        } else {
            PackageOverrideList.remove(current, packageName)
        }

        val serialized = PackageOverrideList.serialize(updated)
        val write = runner.run(
            "settings put system ${SettingsKeys.OVERRIDE_DISABLE_SYSTEM} ${ShellQuote.quote(serialized)}",
        )

        val actualList = readExcludedPackages()
        val actualExcluded = actualList?.contains(packageName)
        val success = write.succeeded &&
            actualList != null &&
            actualExcluded == excluded &&
            actualList == updated

        return PackageWriteResult(success, actualExcluded, actualList)
    }

    companion object {
        private val ROOT_UID = Regex("(^|\\s)uid=0(\\s|\\()")
    }
}

object ShellQuote {
    /** POSIX single-quote escaping, safe for any value. */
    fun quote(value: String): String = "'" + value.replace("'", "'\\''") + "'"
}
