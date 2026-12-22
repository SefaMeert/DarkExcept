package com.sefameert.darkexcept.privilege

enum class PrivilegeBackend {
    ROOT,
    SHIZUKU,
}

enum class ShizukuStatus {
    NOT_RUNNING,
    READY,
    PERMISSION_REQUIRED,
    PERMISSION_DENIED,
    CONNECTING,
    CONNECTED,
    ERROR,
}

data class ShizukuReadiness(
    val binderAvailable: Boolean,
    val permissionGranted: Boolean,
    val serviceConnected: Boolean,
)

/**
 * Pure decisions shared by the test screen and its unit tests.
 *
 * The selected backend is authoritative: when Shizuku is selected but not ready, nothing
 * falls back to root.
 */
object PrivilegePolicy {
    fun canOperate(
        backend: PrivilegeBackend,
        rootAvailable: Boolean,
        shizuku: ShizukuReadiness,
    ): Boolean = when (backend) {
        PrivilegeBackend.ROOT -> rootAvailable
        PrivilegeBackend.SHIZUKU ->
            shizuku.binderAvailable && shizuku.permissionGranted && shizuku.serviceConnected
    }

    fun shizukuStatus(
        binderAvailable: Boolean,
        preV11: Boolean,
        permissionGranted: Boolean,
        showRationale: Boolean,
        connecting: Boolean,
        connected: Boolean,
    ): ShizukuStatus = when {
        !binderAvailable -> ShizukuStatus.NOT_RUNNING
        preV11 -> ShizukuStatus.ERROR
        connected -> ShizukuStatus.CONNECTED
        connecting -> ShizukuStatus.CONNECTING
        permissionGranted -> ShizukuStatus.READY
        showRationale -> ShizukuStatus.PERMISSION_DENIED
        else -> ShizukuStatus.PERMISSION_REQUIRED
    }
}

/**
 * Chooses which backend is active when both methods are evaluated together.
 *
 * The active method is kept while it stays usable. If only one method is usable, that method
 * is chosen. On a cold start where both are usable, Root is preferred. A null result means
 * that neither method is usable.
 */
object BackendSelectionPolicy {
    fun select(
        active: PrivilegeBackend?,
        rootAvailable: Boolean,
        shizukuAvailable: Boolean,
        coldStart: Boolean,
    ): PrivilegeBackend? = when {
        rootAvailable && shizukuAvailable ->
            if (coldStart || active == null) PrivilegeBackend.ROOT else active

        rootAvailable -> PrivilegeBackend.ROOT
        shizukuAvailable -> PrivilegeBackend.SHIZUKU
        else -> null
    }
}

/** Which parts of the privilege card are visible for the current state. */
data class PrivilegeCardVisibility(
    val showRootRow: Boolean,
    val showShizukuRow: Boolean,
    val showGeneralError: Boolean,
)

/**
 * Derives the privilege card visibility from the real method states.
 *
 * A successful method hides the other one. When both succeed, only the active method is
 * shown. The general error appears only when neither method is usable and no check or
 * reconnection is still in progress, so no early error is shown.
 */
object PrivilegeVisibilityPolicy {
    fun visibility(
        active: PrivilegeBackend,
        rootAvailable: Boolean,
        shizukuAvailable: Boolean,
        rootBusy: Boolean,
        shizukuBusy: Boolean,
    ): PrivilegeCardVisibility = when {
        rootAvailable && shizukuAvailable -> PrivilegeCardVisibility(
            showRootRow = active == PrivilegeBackend.ROOT,
            showShizukuRow = active == PrivilegeBackend.SHIZUKU,
            showGeneralError = false,
        )

        rootAvailable -> PrivilegeCardVisibility(
            showRootRow = true,
            showShizukuRow = false,
            showGeneralError = false,
        )

        shizukuAvailable -> PrivilegeCardVisibility(
            showRootRow = false,
            showShizukuRow = true,
            showGeneralError = false,
        )

        else -> PrivilegeCardVisibility(
            showRootRow = true,
            showShizukuRow = true,
            showGeneralError = !rootBusy && !shizukuBusy,
        )
    }
}

/**
 * Bounded automatic connection policy.
 *
 * Only the Shizuku backend is ever considered; there is no fallback to Root. Attempts stop
 * after [MAX_ATTEMPTS] until a new external event (binder received, permission granted, or
 * backend re-selected) resets the counter.
 */
object AutoConnectPolicy {
    const val MAX_ATTEMPTS = 3

    fun shouldAttempt(
        backend: PrivilegeBackend,
        binderAvailable: Boolean,
        permissionGranted: Boolean,
        serviceConnected: Boolean,
        connecting: Boolean,
        attempts: Int,
    ): Boolean = backend == PrivilegeBackend.SHIZUKU &&
        binderAvailable &&
        permissionGranted &&
        !serviceConnected &&
        !connecting &&
        attempts < MAX_ATTEMPTS

    fun delayMillis(attempts: Int): Long =
        (1_000L shl (attempts - 1).coerceIn(0, MAX_ATTEMPTS - 1))

    fun isExhausted(attempts: Int): Boolean = attempts >= MAX_ATTEMPTS

    /**
     * A permission granted outside the app (for example in Shizuku's own UI) re-enables
     * automatic connection. Other transitions leave the attempt counter alone.
     */
    fun shouldResetAttempts(
        previousPermissionGranted: Boolean,
        currentPermissionGranted: Boolean,
    ): Boolean = !previousPermissionGranted && currentPermissionGranted
}
