package com.sefameert.darkexcept.data

import android.content.Context
import com.sefameert.darkexcept.privilege.BackendHintStore
import com.sefameert.darkexcept.privilege.PrivilegeBackend

class PrivilegePreferences(context: Context) : BackendHintStore {
    private val preferences =
        context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    override fun load(): PrivilegeBackend =
        parseBackend(preferences.getString(KEY_BACKEND, null))

    override fun save(backend: PrivilegeBackend) {
        preferences.edit().putString(KEY_BACKEND, backend.name).apply()
    }

    fun loadBackend(): PrivilegeBackend = load()

    fun saveBackend(backend: PrivilegeBackend) = save(backend)

    companion object {
        private const val PREFERENCES_NAME = "privilege"
        private const val KEY_BACKEND = "backend"

        fun parseBackend(value: String?): PrivilegeBackend =
            PrivilegeBackend.entries.firstOrNull { it.name == value } ?: PrivilegeBackend.ROOT
    }
}
