package com.sefameert.darkexcept.logic

import com.sefameert.darkexcept.data.AppEntry
import java.util.Locale

/** Presentation only: no mutation of system settings or installed app data. */
internal object AppListFilter {
    fun visible(
        apps: List<AppEntry>,
        excludedPackages: Set<String>,
        query: String,
        showSystemApps: Boolean,
        onlyExcluded: Boolean,
    ): List<AppEntry> {
        val search = query.trim()
        return apps.filter { app ->
            (showSystemApps || !app.isSystem) &&
                (!onlyExcluded || app.packageName in excludedPackages) &&
                (search.isEmpty() ||
                    app.label.contains(search, ignoreCase = true) ||
                    app.packageName.contains(search, ignoreCase = true))
        }
    }

    fun duplicatePackages(apps: List<AppEntry>): Set<String> = apps
        .groupBy { it.label.lowercase(Locale.ROOT) }
        .values
        .filter { it.size > 1 }
        .flatten()
        .mapTo(mutableSetOf()) { it.packageName }
}
