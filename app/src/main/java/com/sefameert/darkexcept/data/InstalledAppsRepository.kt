package com.sefameert.darkexcept.data

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import androidx.core.graphics.drawable.toBitmap
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap

data class AppEntry(
    val packageName: String,
    val label: String,
    val isSystem: Boolean,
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

        return applications
            .map { info ->
                AppEntry(
                    packageName = info.packageName,
                    label = packageManager.getApplicationLabel(info).toString(),
                    isSystem = (info.flags and ApplicationInfo.FLAG_SYSTEM) != 0,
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
