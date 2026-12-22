package com.sefameert.darkexcept.logic

enum class CompatibilityStatus {
    CHECKING,
    SUPPORTED,
    UNVERIFIED,
    ACCESS_ERROR,
    UNSUPPORTED,
}

/** Result of reading one settings key. Missing, empty, and failed reads differ. */
enum class KeyReadStatus {
    MISSING,
    EMPTY,
    VALUE,
    ERROR,
}

/** Result of writing the read value back and reading it again. */
enum class KeyWriteStatus {
    NOT_ATTEMPTED,
    SUCCESS,
    MISMATCH,
    ERROR,
    SKIPPED_CHANGED,
}

data class KeyEvidence(
    val readStatus: KeyReadStatus,
    val value: String? = null,
    val writeStatus: KeyWriteStatus = KeyWriteStatus.NOT_ATTEMPTED,
)

data class CompatibilityEvidence(
    val sdkInt: Int,
    val privilegeGranted: Boolean,
    val enabledKey: KeyEvidence,
    val disableKey: KeyEvidence,
    val enableKey: KeyEvidence,
)

/**
 * Decides the ROM compatibility state from real read/write evidence.
 *
 * Android 16 (SDK 36) or newer is required, with no upper SDK limit. The two settings that
 * DarkExcept uses must be readable and must accept writing the same value back, verified by
 * a second read. A missing key or an empty value is only "not verified", never
 * "unsupported". A failed command or a mismatched read-back is an access error, which is
 * not treated as a permanent ROM incompatibility.
 */
object Compatibility {
    const val REQUIRED_SDK = 36

    fun evaluate(evidence: CompatibilityEvidence): CompatibilityStatus = when {
        evidence.sdkInt < REQUIRED_SDK -> CompatibilityStatus.UNSUPPORTED
        !evidence.privilegeGranted -> CompatibilityStatus.UNVERIFIED
        evidence.enabledKey.writeStatus == KeyWriteStatus.SUCCESS &&
            evidence.disableKey.writeStatus == KeyWriteStatus.SUCCESS ->
            CompatibilityStatus.SUPPORTED

        evidence.enabledKey.hasAccessFailure() || evidence.disableKey.hasAccessFailure() ->
            CompatibilityStatus.ACCESS_ERROR

        else -> CompatibilityStatus.UNVERIFIED
    }

    private fun KeyEvidence.hasAccessFailure(): Boolean =
        readStatus == KeyReadStatus.ERROR ||
            writeStatus == KeyWriteStatus.ERROR ||
            writeStatus == KeyWriteStatus.MISMATCH
}
