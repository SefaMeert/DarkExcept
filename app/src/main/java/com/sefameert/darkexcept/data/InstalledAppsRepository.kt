package com.sefameert.darkexcept.data

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import androidx.core.graphics.drawable.toBitmap
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap

data class AppEntry(
    val packageName: String,
    val label: String,
    val isSystem: Boolean,
    /** Whether the app appears in the Android launcher. Not the same as user vs system. */
    val launcherVisible: Boolean,
    val icon: ImageBitmap?,
)

class InstalledAppsRepository(
    private val context: Context,
) {
    fun loadInstalledApps(): List<AppEntry> {
        val packageManager = context.packageManager
        val applications = packageManager.getInstalledApplications(
            PackageManager.ApplicationInfoFlags.of(0),
        )
        val launcherIntent = Intent(Intent.ACTION_MAIN)
            .addCategory(Intent.CATEGORY_LAUNCHER)
        val launcherPackages = packageManager
            .queryIntentActivities(launcherIntent, 0)
            .mapNotNull { it.activityInfo?.packageName }
            .toSet()

        return applications
            .map { info ->
                AppEntry(
                    packageName = info.packageName,
                    label = packageManager.getApplicationLabel(info).toString(),
                    isSystem = (info.flags and ApplicationInfo.FLAG_SYSTEM) != 0,
                    launcherVisible = info.packageName in launcherPackages,
                    icon = runCatching {
                        info.loadIcon(packageManager).toBitmap(ICON_SIZE, ICON_SIZE).asImageBitmap()
                    }.getOrNull(),
                )
            }
            .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.label })
    }

    private companion object {
        const val ICON_SIZE = 96
    }
}
