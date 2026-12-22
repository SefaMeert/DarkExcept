package com.sefameert.darkexcept.logic

import com.sefameert.darkexcept.data.AppEntry
import org.junit.Assert.assertEquals
import org.junit.Test

class AppListFilterTest {
    private val first = AppEntry("com.example.aurora", "Aurora", false, launcherVisible = true, icon = null)
    private val second = AppEntry("com.example.other", "aurora", false, launcherVisible = true, icon = null)
    private val system = AppEntry("com.example.system", "System", true, launcherVisible = true, icon = null)
    private val hidden = AppEntry("com.example.hidden", "Hidden", false, launcherVisible = false, icon = null)
    private val apps = listOf(first, second, system, hidden)
    private val excluded = setOf(second.packageName, system.packageName, hidden.packageName, "com.example.uninstalled")

    @Test
    fun defaultHidesSystemAndPreservesOrder() {
        assertEquals(
            listOf(first, second),
            AppListFilter.visible(apps, excluded, "", false, false, false),
        )
    }

    @Test
    fun launcherVisibleAppsMatchTheQuery() {
        // Both launcher entries match; the launcher-less app is not searched by default.
        assertEquals(
            listOf(first, second),
            AppListFilter.visible(apps, excluded, "AURORA", false, false, false),
        )
    }

    @Test
    fun appsWithoutLauncherEntryAreHiddenByDefault() {
        val result = AppListFilter.visible(apps, excluded, "", false, false, false)
        assertEquals(false, hidden in result)
    }

    @Test
    fun showAllAppsIncludesBothGroups() {
        assertEquals(
            listOf(first, second, hidden),
            AppListFilter.visible(apps, excluded, "", false, false, true),
        )
        assertEquals(
            listOf(first, second, system, hidden),
            AppListFilter.visible(apps, excluded, "", true, false, true),
        )
    }

    @Test
    fun excludedFilterReachesAppsWithoutLauncherEntry() {
        assertEquals(
            listOf(second, hidden),
            AppListFilter.visible(apps, excluded, "", false, true, false),
        )
        assertEquals(
            listOf(second, system, hidden),
            AppListFilter.visible(apps, excluded, "", true, true, false),
        )
    }

    @Test
    fun excludedFilterCombinesWithSystemVisibility() {
        assertEquals(listOf(second, hidden), AppListFilter.visible(apps, excluded, "", false, true, false))
    }

    @Test
    fun queryMatchesNameAndPackageCaseInsensitively() {
        assertEquals(
            listOf(first, second),
            AppListFilter.visible(apps, excluded, " AURORA ", false, false, false),
        )
        assertEquals(
            listOf(second),
            AppListFilter.visible(apps, excluded, "EXAMPLE.OTHER", false, false, false),
        )
        assertEquals(
            emptyList<AppEntry>(),
            AppListFilter.visible(apps, excluded, "no-match", true, false, true),
        )
    }

    @Test
    fun filterUpdatesWhenExceptionIsRemoved() {
        assertEquals(
            emptyList<AppEntry>(),
            AppListFilter.visible(apps, setOf(system.packageName), "", false, true, false),
        )
    }

    @Test
    fun filteringNeverChangesTheExclusionSet() {
        val original = setOf(first.packageName, hidden.packageName)
        val mutableCopy = original.toSet()

        AppListFilter.visible(apps, mutableCopy, "", true, false, true)
        AppListFilter.visible(apps, mutableCopy, "aurora", false, true, false)

        assertEquals(original, mutableCopy)
    }

    @Test
    fun duplicateLabelsIdentifyBothPackages() {
        assertEquals(setOf(first.packageName, second.packageName), AppListFilter.duplicatePackages(apps))
    }
}
