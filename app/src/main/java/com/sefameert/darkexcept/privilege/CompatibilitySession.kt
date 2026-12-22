package com.sefameert.darkexcept.privilege

import com.sefameert.darkexcept.data.CompatibilityRecord
import com.sefameert.darkexcept.data.CompatibilityRecordPolicy
import com.sefameert.darkexcept.logic.CompatibilityStatus

/** Stores the last successful compatibility result. */
interface CompatibilityRecordStore {
    fun load(): CompatibilityRecord?
    fun save(backend: PrivilegeBackend, sdkInt: Int, fingerprint: String)
    fun clear()
}

/**
 * Stores the backend hint. It is only a starting hint and never proof that the backend is
 * usable right now.
 */
interface BackendHintStore {
    fun load(): PrivilegeBackend
    fun save(backend: PrivilegeBackend)
}

data class CompatibilityState(
    val backend: PrivilegeBackend,
    val rootReady: Boolean,
    val shizukuReady: Boolean,
    val sdkInt: Int,
    val fingerprint: String,
) {
    val privilegeReady: Boolean
        get() = when (backend) {
            PrivilegeBackend.ROOT -> rootReady
            PrivilegeBackend.SHIZUKU -> shizukuReady
        }
}

enum class CompatibilitySessionAction {
    NONE,
    USE_RECORD,
    RUN_PROBE,
}

/**
 * Coordinates the stored record, the backend hint, and [CompatibilityGate].
 *
 * The hint is updated only after the active backend's access is real, so a stale value
 * from an older version is corrected on the first successful selection. The hint never
 * decides whether access exists.
 */
class CompatibilitySession(
    private val gate: CompatibilityGate = CompatibilityGate(),
) {
    fun onState(
        state: CompatibilityState,
        records: CompatibilityRecordStore,
        hint: BackendHintStore,
    ): CompatibilitySessionAction {
        val recordValid = CompatibilityRecordPolicy.isValid(
            record = records.load(),
            backend = state.backend,
            sdkInt = state.sdkInt,
            fingerprint = state.fingerprint,
        )
        val action = gate.onState(
            active = state.backend,
            rootReady = state.rootReady,
            shizukuReady = state.shizukuReady,
            recordValid = recordValid,
        )
        if (state.privilegeReady) {
            hint.save(state.backend)
        }
        return when (action) {
            CompatibilityAction.RUN_PROBE -> CompatibilitySessionAction.RUN_PROBE
            CompatibilityAction.USE_RECORD -> CompatibilitySessionAction.USE_RECORD
            CompatibilityAction.NONE -> CompatibilitySessionAction.NONE
        }
    }

    fun onRecordInvalidated(records: CompatibilityRecordStore) {
        records.clear()
        gate.onRecordInvalidated()
    }

    /**
     * Stores a probe result only if it belongs to the current backend and generation.
     * A stale result changes neither the record nor the hint.
     */
    fun onProbeResult(
        backend: PrivilegeBackend,
        currentBackend: PrivilegeBackend,
        generation: Int,
        currentGeneration: Int,
        sdkInt: Int,
        fingerprint: String,
        status: CompatibilityStatus,
        records: CompatibilityRecordStore,
    ): Boolean {
        if (!CompatibilityResultPolicy.isCurrent(
                resultBackend = backend,
                currentBackend = currentBackend,
                resultGeneration = generation,
                currentGeneration = currentGeneration,
            )
        ) {
            return false
        }
        when (status) {
            CompatibilityStatus.SUPPORTED -> records.save(backend, sdkInt, fingerprint)
            CompatibilityStatus.ACCESS_ERROR -> onRecordInvalidated(records)
            else -> Unit
        }
        return true
    }
}
