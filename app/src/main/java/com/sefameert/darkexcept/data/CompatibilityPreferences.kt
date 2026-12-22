package com.sefameert.darkexcept.data

import android.content.Context
import androidx.core.content.edit
import com.sefameert.darkexcept.privilege.CompatibilityRecordStore
import com.sefameert.darkexcept.privilege.PrivilegeBackend

/**
 * A successful compatibility result. It is only trusted for the backend, SDK level, and
 * system build fingerprint it was recorded with. The fingerprint is internal and is never
 * shown to the user.
 */
data class CompatibilityRecord(
    val backend: PrivilegeBackend,
    val sdkInt: Int,
    val fingerprint: String,
) {
    companion object {
        fun parse(backend: String?, sdkInt: Int, fingerprint: String?): CompatibilityRecord? {
            val parsedBackend =
                PrivilegeBackend.entries.firstOrNull { it.name == backend } ?: return null
            if (sdkInt < 0 || fingerprint.isNullOrBlank()) return null
            return CompatibilityRecord(parsedBackend, sdkInt, fingerprint)
        }
    }
}

object CompatibilityRecordPolicy {
    /** A stored success is reused only for the exact same backend, SDK, and build. */
    fun isValid(
        record: CompatibilityRecord?,
        backend: PrivilegeBackend,
        sdkInt: Int,
        fingerprint: String,
    ): Boolean = record != null &&
        record.backend == backend &&
        record.sdkInt == sdkInt &&
        record.fingerprint == fingerprint
}

class CompatibilityPreferences(context: Context) : CompatibilityRecordStore {
    private val preferences =
        context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    override fun load(): CompatibilityRecord? = CompatibilityRecord.parse(
        backend = preferences.getString(KEY_BACKEND, null),
        sdkInt = preferences.getInt(KEY_SDK, -1),
        fingerprint = preferences.getString(KEY_FINGERPRINT, null),
    )

    override fun save(backend: PrivilegeBackend, sdkInt: Int, fingerprint: String) {
        preferences.edit(commit = true) {
            putString(KEY_BACKEND, backend.name)
            putInt(KEY_SDK, sdkInt)
            putString(KEY_FINGERPRINT, fingerprint)
        }
    }

    override fun clear() {
        preferences.edit(commit = true) { clear() }
    }

    companion object {
        private const val PREFERENCES_NAME = "compatibility"
        private const val KEY_BACKEND = "backend"
        private const val KEY_SDK = "sdk"
        private const val KEY_FINGERPRINT = "fingerprint"
    }
}
