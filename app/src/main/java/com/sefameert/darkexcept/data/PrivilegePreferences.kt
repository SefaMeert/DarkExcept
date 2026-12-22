package com.sefameert.darkexcept.data

import android.content.Context
import com.sefameert.darkexcept.privilege.PrivilegeBackend

class PrivilegePreferences(context: Context) {
    private val preferences =
        context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    fun loadBackend(): PrivilegeBackend =
        parseBackend(preferences.getString(KEY_BACKEND, null))

    fun saveBackend(backend: PrivilegeBackend) {
        preferences.edit().putString(KEY_BACKEND, backend.name).apply()
    }

    companion object {
        private const val PREFERENCES_NAME = "privilege"
        private const val KEY_BACKEND = "backend"

        fun parseBackend(value: String?): PrivilegeBackend =
            PrivilegeBackend.entries.firstOrNull { it.name == value } ?: PrivilegeBackend.ROOT
    }
}
