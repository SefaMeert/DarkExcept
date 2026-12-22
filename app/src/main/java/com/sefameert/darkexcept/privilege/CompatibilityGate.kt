package com.sefameert.darkexcept.privilege

/** What the compatibility check should do for the current state. */
enum class CompatibilityAction {
    NONE,
    USE_RECORD,
    RUN_PROBE,
}

/**
 * Central state machine for compatibility checks.
 *
 * Only the active method's readiness is considered, so a connection or permission loss of
 * the inactive method never affects the working one. A method that was never ready in this
 * process is "not yet established", not "lost": only a ready -> not ready transition marks
 * a real privilege loss. Repeated callbacks cannot start a second probe for the same
 * backend, and changing the active method forces one new probe.
 */
class CompatibilityGate {
    private var trackedBackend: PrivilegeBackend? = null
    private var wasReady = false
    private var established = false
    private var lost = false
    private var forceProbe = false
    private var checkedBackend: PrivilegeBackend? = null

    fun onState(
        active: PrivilegeBackend,
        rootReady: Boolean,
        shizukuReady: Boolean,
        recordValid: Boolean,
    ): CompatibilityAction {
        syncBackend(active)
        val ready = when (active) {
            PrivilegeBackend.ROOT -> rootReady
            PrivilegeBackend.SHIZUKU -> shizukuReady
        }

        if (!ready) {
            if (wasReady) lost = true
            wasReady = false
            return CompatibilityAction.NONE
        }

        wasReady = true
        established = true
        if (forceProbe) {
            forceProbe = false
            lost = false
            checkedBackend = active
            return CompatibilityAction.RUN_PROBE
        }
        if (recordValid && !lost) {
            checkedBackend = active
            return CompatibilityAction.USE_RECORD
        }
        if (!lost && checkedBackend == active) {
            return CompatibilityAction.NONE
        }

        lost = false
        checkedBackend = active
        return CompatibilityAction.RUN_PROBE
    }

    /** A failed read invalidates the stored success until access is healthy again. */
    fun onRecordInvalidated() {
        checkedBackend = null
    }

    private fun syncBackend(backend: PrivilegeBackend) {
        val previous = trackedBackend
        if (previous == backend) return

        val previousWasEstablished = established
        trackedBackend = backend
        wasReady = false
        established = false
        lost = false
        checkedBackend = null
        // Resolving the startup hint into the first usable backend is a start, not a
        // change. Only a switch away from a backend that really worked forces a probe.
        if (previous != null && previousWasEstablished) forceProbe = true
    }
}

object CompatibilityResultPolicy {
    /**
     * A probe result may be applied or stored only if it belongs to the backend and the
     * generation that are still current.
     */
    fun isCurrent(
        resultBackend: PrivilegeBackend,
        currentBackend: PrivilegeBackend,
        resultGeneration: Int,
        currentGeneration: Int,
    ): Boolean = resultBackend == currentBackend && resultGeneration == currentGeneration
}
