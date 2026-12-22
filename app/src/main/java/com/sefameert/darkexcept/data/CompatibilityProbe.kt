package com.sefameert.darkexcept.data

import com.sefameert.darkexcept.logic.KeyEvidence
import com.sefameert.darkexcept.logic.KeyReadStatus
import com.sefameert.darkexcept.logic.KeyWriteStatus

data class CompatibilityProbeResult(
    val enabledKey: KeyEvidence,
    val disableKey: KeyEvidence,
    val enableKey: KeyEvidence,
)

/**
 * Checks the three force-invert settings directly, without `settings list`.
 *
 * The two keys DarkExcept uses are read, written back with exactly the value that was
 * read, and read again. A key that does not exist is never created, and a value that
 * changed between the first read and the write is never written back. The third key is
 * read only, as additional evidence. The exclusion list is written back byte for byte, so
 * its content, order, and format are unchanged.
 */
class CompatibilityProbe(private val runner: CommandRunner) {

    fun run(): CompatibilityProbeResult = CompatibilityProbeResult(
        enabledKey = verifyWritable("secure", SettingsKeys.FORCE_INVERT_ENABLED_SECURE),
        disableKey = verifyWritable("system", SettingsKeys.OVERRIDE_DISABLE_SYSTEM),
        enableKey = readOnly("system", SettingsKeys.OVERRIDE_ENABLE_SYSTEM),
    )

    private fun readOnly(namespace: String, key: String): KeyEvidence {
        val read = read(namespace, key)
        return KeyEvidence(readStatus = read.status, value = read.value)
    }

    private fun verifyWritable(namespace: String, key: String): KeyEvidence {
        val first = read(namespace, key)
        if (first.status != KeyReadStatus.VALUE && first.status != KeyReadStatus.EMPTY) {
            return KeyEvidence(readStatus = first.status)
        }

        // Re-read right before writing. A concurrent external change aborts the write
        // instead of restoring an outdated value.
        val second = read(namespace, key)
        if (second.status != first.status || second.value != first.value) {
            return KeyEvidence(
                readStatus = first.status,
                value = first.value,
                writeStatus = KeyWriteStatus.SKIPPED_CHANGED,
            )
        }

        val write = runner.run(
            "settings put $namespace $key ${ShellQuote.quote(first.value.orEmpty())}",
        )
        if (!write.succeeded) {
            return KeyEvidence(
                readStatus = first.status,
                value = first.value,
                writeStatus = KeyWriteStatus.ERROR,
            )
        }

        val readBack = read(namespace, key)
        val matches = readBack.status == first.status && readBack.value == first.value
        return KeyEvidence(
            readStatus = first.status,
            value = first.value,
            writeStatus = if (matches) KeyWriteStatus.SUCCESS else KeyWriteStatus.MISMATCH,
        )
    }

    private fun read(namespace: String, key: String): RawRead {
        val result = runner.run("settings get $namespace $key")
        if (!result.succeeded) return RawRead(KeyReadStatus.ERROR, null)

        val raw = result.output.trimEnd('\r', '\n')
        return when {
            raw.trim() == "null" -> RawRead(KeyReadStatus.MISSING, null)
            raw.isEmpty() -> RawRead(KeyReadStatus.EMPTY, "")
            else -> RawRead(KeyReadStatus.VALUE, raw)
        }
    }

    private data class RawRead(val status: KeyReadStatus, val value: String?)
}
