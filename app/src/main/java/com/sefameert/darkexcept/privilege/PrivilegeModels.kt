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
