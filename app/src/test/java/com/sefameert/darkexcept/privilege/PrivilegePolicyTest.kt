package com.sefameert.darkexcept.privilege

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PrivilegePolicyTest {

    @Test
    fun `root backend only needs root`() {
        assertTrue(
            PrivilegePolicy.canOperate(
                backend = PrivilegeBackend.ROOT,
                rootAvailable = true,
                shizuku = ShizukuReadiness(false, false, false),
            ),
        )
    }

    @Test
    fun `shizuku backend needs binder permission and service`() {
        assertTrue(
            PrivilegePolicy.canOperate(
                backend = PrivilegeBackend.SHIZUKU,
                rootAvailable = false,
                shizuku = ShizukuReadiness(true, true, true),
            ),
        )
        assertFalse(
            PrivilegePolicy.canOperate(
                backend = PrivilegeBackend.SHIZUKU,
                rootAvailable = false,
                shizuku = ShizukuReadiness(true, true, false),
            ),
        )
    }

    @Test
    fun `shizuku selection never falls back to root`() {
        assertFalse(
            PrivilegePolicy.canOperate(
                backend = PrivilegeBackend.SHIZUKU,
                rootAvailable = true,
                shizuku = ShizukuReadiness(binderAvailable = false, permissionGranted = false, serviceConnected = false),
            ),
        )
    }

    @Test
    fun `status without binder is not running`() {
        assertEquals(
            ShizukuStatus.NOT_RUNNING,
            PrivilegePolicy.shizukuStatus(
                binderAvailable = false,
                preV11 = false,
                permissionGranted = false,
                showRationale = false,
                connecting = false,
                connected = false,
            ),
        )
    }

    @Test
    fun `pre v11 is an error`() {
        assertEquals(
            ShizukuStatus.ERROR,
            PrivilegePolicy.shizukuStatus(
                binderAvailable = true,
                preV11 = true,
                permissionGranted = false,
                showRationale = false,
                connecting = false,
                connected = false,
            ),
        )
    }

    @Test
    fun `permission states are distinguished`() {
        assertEquals(
            ShizukuStatus.PERMISSION_REQUIRED,
            PrivilegePolicy.shizukuStatus(true, false, false, false, false, false),
        )
        assertEquals(
            ShizukuStatus.PERMISSION_DENIED,
            PrivilegePolicy.shizukuStatus(true, false, false, true, false, false),
        )
        assertEquals(
            ShizukuStatus.READY,
            PrivilegePolicy.shizukuStatus(true, false, true, false, false, false),
        )
    }

    @Test
    fun `connected wins over connecting`() {
        assertEquals(
            ShizukuStatus.CONNECTED,
            PrivilegePolicy.shizukuStatus(true, false, true, false, true, true),
        )
        assertEquals(
            ShizukuStatus.CONNECTING,
            PrivilegePolicy.shizukuStatus(true, false, true, false, true, false),
        )
    }

    @Test
    fun `auto connect never runs for the root backend`() {
        assertFalse(
            AutoConnectPolicy.shouldAttempt(
                backend = PrivilegeBackend.ROOT,
                binderAvailable = true,
                permissionGranted = true,
                serviceConnected = false,
                connecting = false,
                attempts = 0,
            ),
        )
    }

    @Test
    fun `auto connect requires binder permission and an idle connection`() {
        fun attempt(
            binder: Boolean = true,
            permission: Boolean = true,
            connected: Boolean = false,
            connecting: Boolean = false,
        ) = AutoConnectPolicy.shouldAttempt(
            PrivilegeBackend.SHIZUKU,
            binder,
            permission,
            connected,
            connecting,
            0,
        )

        assertTrue(attempt())
        assertFalse(attempt(binder = false))
        assertFalse(attempt(permission = false))
        assertFalse(attempt(connected = true))
        assertFalse(attempt(connecting = true))
    }

    @Test
    fun `auto connect is bounded`() {
        assertTrue(
            AutoConnectPolicy.shouldAttempt(
                PrivilegeBackend.SHIZUKU, true, true, false, false, 2,
            ),
        )
        assertFalse(
            AutoConnectPolicy.shouldAttempt(
                PrivilegeBackend.SHIZUKU, true, true, false, false, 3,
            ),
        )
        assertTrue(AutoConnectPolicy.isExhausted(3))
        assertFalse(AutoConnectPolicy.isExhausted(2))
    }

    @Test
    fun `auto connect backoff grows and is capped`() {
        assertEquals(1_000L, AutoConnectPolicy.delayMillis(1))
        assertEquals(2_000L, AutoConnectPolicy.delayMillis(2))
        assertEquals(4_000L, AutoConnectPolicy.delayMillis(3))
        assertEquals(4_000L, AutoConnectPolicy.delayMillis(10))
    }

    @Test
    fun `external permission grant resets the auto connect counter`() {
        assertTrue(AutoConnectPolicy.shouldResetAttempts(false, true))
        assertFalse(AutoConnectPolicy.shouldResetAttempts(true, true))
        assertFalse(AutoConnectPolicy.shouldResetAttempts(true, false))
        assertFalse(AutoConnectPolicy.shouldResetAttempts(false, false))
    }

    @Test
    fun `foreground refresh does not duplicate a connection`() {
        assertFalse(
            AutoConnectPolicy.shouldAttempt(
                PrivilegeBackend.SHIZUKU, true, true, true, false, 0,
            ),
        )
        assertFalse(
            AutoConnectPolicy.shouldAttempt(
                PrivilegeBackend.SHIZUKU, true, true, false, true, 0,
            ),
        )
    }
}
