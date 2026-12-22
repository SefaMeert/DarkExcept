package com.sefameert.darkexcept.privilege

import com.sefameert.darkexcept.data.CompatibilityRecord
import com.sefameert.darkexcept.logic.CompatibilityStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CompatibilitySessionTest {

    private val fingerprint = "google/panther/panther:16/BUILD/12345:user/release-keys"
    private val rootRecord = CompatibilityRecord(PrivilegeBackend.ROOT, 36, fingerprint)
    private val shizukuRecord = CompatibilityRecord(PrivilegeBackend.SHIZUKU, 36, fingerprint)

    private fun state(
        backend: PrivilegeBackend,
        rootReady: Boolean = false,
        shizukuReady: Boolean = false,
        sdkInt: Int = 36,
        buildFingerprint: String = fingerprint,
    ) = CompatibilityState(backend, rootReady, shizukuReady, sdkInt, buildFingerprint)

    @Test
    fun `a stale shizuku hint does not force a probe when root is selected`() {
        val session = CompatibilitySession()
        val records = FakeRecords(rootRecord)
        val hint = FakeHint(PrivilegeBackend.SHIZUKU)

        assertEquals(
            CompatibilitySessionAction.NONE,
            session.onState(state(PrivilegeBackend.SHIZUKU), records, hint),
        )
        assertEquals(
            CompatibilitySessionAction.USE_RECORD,
            session.onState(state(PrivilegeBackend.ROOT, rootReady = true), records, hint),
        )
        assertEquals(PrivilegeBackend.ROOT, hint.backend)
        assertEquals(0, records.saves)
    }

    @Test
    fun `the reverse direction also reuses the record`() {
        val session = CompatibilitySession()
        val records = FakeRecords(shizukuRecord)
        val hint = FakeHint(PrivilegeBackend.ROOT)

        assertEquals(
            CompatibilitySessionAction.NONE,
            session.onState(state(PrivilegeBackend.ROOT), records, hint),
        )
        assertEquals(
            CompatibilitySessionAction.USE_RECORD,
            session.onState(state(PrivilegeBackend.SHIZUKU, shizukuReady = true), records, hint),
        )
        assertEquals(PrivilegeBackend.SHIZUKU, hint.backend)
    }

    @Test
    fun `a new process with the updated hint reuses the record`() {
        val session = CompatibilitySession()
        val records = FakeRecords(rootRecord)
        val hint = FakeHint(PrivilegeBackend.ROOT)

        assertEquals(
            CompatibilitySessionAction.USE_RECORD,
            session.onState(state(PrivilegeBackend.ROOT, rootReady = true), records, hint),
        )
    }

    @Test
    fun `upgrading from an older version corrects the hint without a probe`() {
        // The old version left SHIZUKU in privilege.xml while the record is for ROOT.
        val session = CompatibilitySession()
        val records = FakeRecords(rootRecord)
        val hint = FakeHint(PrivilegeBackend.SHIZUKU)

        session.onState(state(PrivilegeBackend.SHIZUKU), records, hint)
        assertEquals(
            CompatibilitySessionAction.USE_RECORD,
            session.onState(state(PrivilegeBackend.ROOT, rootReady = true), records, hint),
        )
        assertEquals(PrivilegeBackend.ROOT, hint.backend)
    }

    @Test
    fun `a real backend change still runs the probe`() {
        val session = CompatibilitySession()
        val records = FakeRecords(rootRecord)
        val hint = FakeHint(PrivilegeBackend.ROOT)

        assertEquals(
            CompatibilitySessionAction.USE_RECORD,
            session.onState(state(PrivilegeBackend.ROOT, rootReady = true), records, hint),
        )

        records.record = shizukuRecord
        assertEquals(
            CompatibilitySessionAction.RUN_PROBE,
            session.onState(state(PrivilegeBackend.SHIZUKU, shizukuReady = true), records, hint),
        )
    }

    @Test
    fun `a real loss and regain still runs the probe`() {
        val session = CompatibilitySession()
        val records = FakeRecords(rootRecord)
        val hint = FakeHint(PrivilegeBackend.ROOT)

        assertEquals(
            CompatibilitySessionAction.USE_RECORD,
            session.onState(state(PrivilegeBackend.ROOT, rootReady = true), records, hint),
        )
        assertEquals(
            CompatibilitySessionAction.NONE,
            session.onState(state(PrivilegeBackend.ROOT), records, hint),
        )
        assertEquals(
            CompatibilitySessionAction.RUN_PROBE,
            session.onState(state(PrivilegeBackend.ROOT, rootReady = true), records, hint),
        )
    }

    @Test
    fun `an invalid record or a system update runs the probe`() {
        val session = CompatibilitySession()
        val records = FakeRecords(rootRecord.copy(fingerprint = "old/build"))
        val hint = FakeHint(PrivilegeBackend.ROOT)

        assertEquals(
            CompatibilitySessionAction.RUN_PROBE,
            session.onState(state(PrivilegeBackend.ROOT, rootReady = true), records, hint),
        )
    }

    @Test
    fun `a delayed result from an old backend changes nothing`() {
        val session = CompatibilitySession()
        val records = FakeRecords(rootRecord)
        val hint = FakeHint(PrivilegeBackend.ROOT)

        val applied = session.onProbeResult(
            backend = PrivilegeBackend.SHIZUKU,
            currentBackend = PrivilegeBackend.ROOT,
            generation = 4,
            currentGeneration = 5,
            sdkInt = 36,
            fingerprint = fingerprint,
            status = CompatibilityStatus.ACCESS_ERROR,
            records = records,
        )

        assertFalse(applied)
        assertEquals(rootRecord, records.record)
        assertEquals(0, records.clears)
        assertEquals(PrivilegeBackend.ROOT, hint.backend)
    }

    @Test
    fun `a current successful result is stored`() {
        val session = CompatibilitySession()
        val records = FakeRecords()

        val applied = session.onProbeResult(
            backend = PrivilegeBackend.ROOT,
            currentBackend = PrivilegeBackend.ROOT,
            generation = 5,
            currentGeneration = 5,
            sdkInt = 36,
            fingerprint = fingerprint,
            status = CompatibilityStatus.SUPPORTED,
            records = records,
        )

        assertTrue(applied)
        assertEquals(rootRecord, records.record)
    }

    @Test
    fun `repeated callbacks start only one probe`() {
        val session = CompatibilitySession()
        val records = FakeRecords()
        val hint = FakeHint(PrivilegeBackend.ROOT)

        assertEquals(
            CompatibilitySessionAction.RUN_PROBE,
            session.onState(state(PrivilegeBackend.ROOT, rootReady = true), records, hint),
        )
        repeat(5) {
            assertEquals(
                CompatibilitySessionAction.NONE,
                session.onState(state(PrivilegeBackend.ROOT, rootReady = true), records, hint),
            )
        }
    }

    @Test
    fun `the hint is not saved before access is verified`() {
        val session = CompatibilitySession()
        val records = FakeRecords()
        val hint = FakeHint(PrivilegeBackend.ROOT)

        assertEquals(
            CompatibilitySessionAction.NONE,
            session.onState(state(PrivilegeBackend.SHIZUKU), records, hint),
        )
        assertEquals(0, hint.saves)
        assertEquals(PrivilegeBackend.ROOT, hint.backend)
    }
}

private class FakeRecords(var record: CompatibilityRecord? = null) : CompatibilityRecordStore {
    var saves = 0
    var clears = 0

    override fun load(): CompatibilityRecord? = record

    override fun save(backend: PrivilegeBackend, sdkInt: Int, fingerprint: String) {
        record = CompatibilityRecord(backend, sdkInt, fingerprint)
        saves++
    }

    override fun clear() {
        record = null
        clears++
    }
}

private class FakeHint(var backend: PrivilegeBackend) : BackendHintStore {
    var saves = 0

    override fun load(): PrivilegeBackend = backend

    override fun save(backend: PrivilegeBackend) {
        this.backend = backend
        saves++
    }
}
