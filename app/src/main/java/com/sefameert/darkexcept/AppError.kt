package com.sefameert.darkexcept

enum class AppErrorKind {
    ROOT_UNAVAILABLE,
    SHIZUKU_NOT_RUNNING,
    SHIZUKU_PERMISSION_DENIED,
    SHIZUKU_CONNECTION_FAILED,
    ROM_UNVERIFIED,
    SETTINGS_READ_FAILED,
    SETTINGS_WRITE_FAILED,
    INVALID_PACKAGE,
    APPS_LOAD_FAILED,
}

/**
 * User-facing error. Technical details are optional and are only shown after an explicit
 * expansion in the error dialog.
 */
data class AppError(
    val kind: AppErrorKind,
    val technicalDetails: String? = null,
)
