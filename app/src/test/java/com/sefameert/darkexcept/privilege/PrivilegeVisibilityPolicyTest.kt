package com.sefameert.darkexcept.privilege

import org.junit.Assert.assertEquals
import org.junit.Test

class PrivilegeVisibilityPolicyTest {

    private fun visibility(
        active: PrivilegeBackend = PrivilegeBackend.ROOT,
        rootAvailable: Boolean = false,
        shizukuAvailable: Boolean = false,
        rootBusy: Boolean = false,
        shizukuBusy: Boolean = false,
    ) = PrivilegeVisibilityPolicy.visibility(
        active = active,
        rootAvailable = rootAvailable,
        shizukuAvailable = shizukuAvailable,
        rootBusy = rootBusy,
        shizukuBusy = shizukuBusy,
    )

    @Test
    fun `root success hides shizuku`() {
        assertEquals(
            PrivilegeCardVisibility(showRootRow = true, showShizukuRow = false, showGeneralError = false),
            visibility(rootAvailable = true),
        )
    }

    @Test
    fun `shizuku success hides root`() {
        assertEquals(
            PrivilegeCardVisibility(showRootRow = false, showShizukuRow = true, showGeneralError = false),
            visibility(shizukuAvailable = true),
        )
    }

    @Test
    fun `both successful shows only the active method`() {
        assertEquals(
            PrivilegeCardVisibility(showRootRow = true, showShizukuRow = false, showGeneralError = false),
            visibility(
                active = PrivilegeBackend.ROOT,
                rootAvailable = true,
                shizukuAvailable = true,
            ),
        )
        assertEquals(
            PrivilegeCardVisibility(showRootRow = false, showShizukuRow = true, showGeneralError = false),
            visibility(
                active = PrivilegeBackend.SHIZUKU,
                rootAvailable = true,
                shizukuAvailable = true,
            ),
        )
    }

    @Test
    fun `neither available shows both rows and the general error`() {
        assertEquals(
            PrivilegeCardVisibility(showRootRow = true, showShizukuRow = true, showGeneralError = true),
            visibility(),
        )
    }

    @Test
    fun `no early error while root is being checked`() {
        assertEquals(
            PrivilegeCardVisibility(showRootRow = true, showShizukuRow = true, showGeneralError = false),
            visibility(rootBusy = true),
        )
    }

    @Test
    fun `no early error while shizuku is connecting`() {
        assertEquals(
            PrivilegeCardVisibility(showRootRow = true, showShizukuRow = true, showGeneralError = false),
            visibility(shizukuBusy = true),
        )
    }

    @Test
    fun `a regained method hides the other row and the general error`() {
        assertEquals(
            PrivilegeCardVisibility(showRootRow = true, showShizukuRow = false, showGeneralError = false),
            visibility(rootAvailable = true, shizukuBusy = true),
        )
        assertEquals(
            PrivilegeCardVisibility(showRootRow = false, showShizukuRow = true, showGeneralError = false),
            visibility(rootBusy = true, shizukuAvailable = true),
        )
    }

    @Test
    fun `root success hides a connecting shizuku row`() {
        assertEquals(
            PrivilegeCardVisibility(showRootRow = true, showShizukuRow = false, showGeneralError = false),
            visibility(rootAvailable = true, shizukuBusy = true),
        )
    }
}
