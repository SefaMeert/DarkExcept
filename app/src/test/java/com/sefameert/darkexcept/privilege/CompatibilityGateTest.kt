package com.sefameert.darkexcept.privilege

import com.sefameert.darkexcept.privilege.CompatibilityAction.NONE
import com.sefameert.darkexcept.privilege.CompatibilityAction.RUN_PROBE
import com.sefameert.darkexcept.privilege.CompatibilityAction.USE_RECORD
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CompatibilityGateTest {

    private val gate = CompatibilityGate()

    private fun state(
        active: PrivilegeBackend = PrivilegeBackend.ROOT,
        rootReady: Boolean = false,
        shizukuReady: Boolean = false,
        recordValid: Boolean = false,
    ) = gate.onState(active, rootReady, shizukuReady, recordValid)

    @Test
    fun `a normal root start before connection is not a loss`() {
        assertEquals(NONE, state(active = PrivilegeBackend.ROOT))
        assertEquals(USE_RECORD, state(rootReady = true, recordValid = true))
    }

    @Test
    fun `a normal shizuku start before the user service connects is not a loss`() {
        assertEquals(NONE, state(active = PrivilegeBackend.SHIZUKU))
        assertEquals(NONE, state(active = PrivilegeBackend.SHIZUKU, recordValid = true))
        assertEquals(
            USE_RECORD,
            state(active = PrivilegeBackend.SHIZUKU, shizukuReady = true, recordValid = true),
        )
    }

    @Test
    fun `a valid record on a normal relaunch does not run the probe`() {
        assertEquals(USE_RECORD, state(rootReady = true, recordValid = true))
        assertEquals(USE_RECORD, state(rootReady = true, recordValid = true))
    }

    @Test
    fun `the first successful privilege runs the probe`() {
        assertEquals(RUN_PROBE, state(rootReady = true))
    }

    @Test
    fun `a real loss and regain runs the probe`() {
        assertEquals(RUN_PROBE, state(rootReady = true))
        assertEquals(NONE, state(rootReady = false))
        assertEquals(RUN_PROBE, state(rootReady = true, recordValid = true))
    }

    @Test
    fun `a loss of the inactive method never runs a probe`() {
        assertEquals(RUN_PROBE, state(active = PrivilegeBackend.ROOT, rootReady = true))
        // Shizuku is not ready, but it is not the active method.
        assertEquals(NONE, state(active = PrivilegeBackend.ROOT, rootReady = true))
    }

    @Test
    fun `changing the active method runs one new probe`() {
        assertEquals(USE_RECORD, state(active = PrivilegeBackend.ROOT, rootReady = true, recordValid = true))
        assertEquals(
            RUN_PROBE,
            state(active = PrivilegeBackend.SHIZUKU, shizukuReady = true, recordValid = true),
        )
        assertEquals(
            USE_RECORD,
            state(active = PrivilegeBackend.SHIZUKU, shizukuReady = true, recordValid = true),
        )
    }

    @Test
    fun `a changed sdk or fingerprint runs the probe through an invalid record`() {
        assertEquals(USE_RECORD, state(rootReady = true, recordValid = true))

        // A new process (relaunch after an update) sees the record as invalid.
        val relaunched = CompatibilityGate()
        assertEquals(
            RUN_PROBE,
            relaunched.onState(
                active = PrivilegeBackend.ROOT,
                rootReady = true,
                shizukuReady = false,
                recordValid = false,
            ),
        )
    }

    @Test
    fun `a read error invalidates the record and allows a new probe`() {
        assertEquals(USE_RECORD, state(rootReady = true, recordValid = true))
        gate.onRecordInvalidated()
        assertEquals(RUN_PROBE, state(rootReady = true, recordValid = false))
    }

    @Test
    fun `repeated start and connection callbacks do not duplicate the probe`() {
        assertEquals(RUN_PROBE, state(rootReady = true))
        repeat(5) {
            assertEquals(NONE, state(rootReady = true))
        }
    }

    @Test
    fun `a stale backend result is not current`() {
        assertTrue(
            CompatibilityResultPolicy.isCurrent(
                resultBackend = PrivilegeBackend.ROOT,
                currentBackend = PrivilegeBackend.ROOT,
                resultGeneration = 3,
                currentGeneration = 3,
            ),
        )
        assertFalse(
            CompatibilityResultPolicy.isCurrent(
                resultBackend = PrivilegeBackend.ROOT,
                currentBackend = PrivilegeBackend.SHIZUKU,
                resultGeneration = 3,
                currentGeneration = 3,
            ),
        )
        assertFalse(
            CompatibilityResultPolicy.isCurrent(
                resultBackend = PrivilegeBackend.ROOT,
                currentBackend = PrivilegeBackend.ROOT,
                resultGeneration = 2,
                currentGeneration = 3,
            ),
        )
    }
}
