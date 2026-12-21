package com.sefameert.darkexcept.logic

/**
 * Pure helpers for the comma-separated package override lists stored in Settings.System.
 *
 * Entries that are not installed on the device are intentionally preserved: the list belongs
 * to the system, not to this app.
 */
object PackageOverrideList {
    fun parse(raw: String?): List<String> =
        raw.orEmpty()
            .split(',')
            .map { it.trim() }
            .filter { it.isNotEmpty() }

    fun serialize(packages: List<String>): String = packages.joinToString(",")

    fun add(packages: List<String>, packageName: String): List<String> =
        if (packages.contains(packageName)) packages else packages + packageName

    fun remove(packages: List<String>, packageName: String): List<String> =
        packages.filterNot { it == packageName }

    fun isExcluded(packages: List<String>, packageName: String): Boolean =
        packages.contains(packageName)
}
