package com.sefameert.darkexcept.logic

import com.sefameert.darkexcept.data.AppEntry
import org.junit.Assert.assertEquals
import org.junit.Test

class AppListFilterTest {
    private val first = AppEntry("com.example.aurora", "Aurora", false, null)
    private val second = AppEntry("com.example.other", "aurora", false, null)
    private val system = AppEntry("com.example.system", "System", true, null)
    private val apps = listOf(first, second, system)
    private val excluded = setOf(second.packageName, system.packageName, "com.example.uninstalled")

    @Test
    fun defaultHidesSystemAndPreservesOrder() {
        assertEquals(listOf(first, second), AppListFilter.visible(apps, excluded, "", false, false))
    }

    @Test
    fun excludedFilterCombinesWithSystemVisibility() {
        assertEquals(listOf(second), AppListFilter.visible(apps, excluded, "", false, true))
        assertEquals(listOf(second, system), AppListFilter.visible(apps, excluded, "", true, true))
    }

    @Test
    fun queryMatchesNameAndPackageCaseInsensitively() {
        assertEquals(listOf(first, second), AppListFilter.visible(apps, excluded, " AURORA ", false, false))
        assertEquals(listOf(second), AppListFilter.visible(apps, excluded, "EXAMPLE.OTHER", false, false))
        assertEquals(emptyList<AppEntry>(), AppListFilter.visible(apps, excluded, "no-match", true, false))
    }

    @Test
    fun filterUpdatesWhenExceptionIsRemoved() {
        assertEquals(emptyList<AppEntry>(), AppListFilter.visible(apps, setOf(system.packageName), "", false, true))
    }

    @Test
    fun duplicateLabelsIdentifyBothPackages() {
        assertEquals(setOf(first.packageName, second.packageName), AppListFilter.duplicatePackages(apps))
    }
}
