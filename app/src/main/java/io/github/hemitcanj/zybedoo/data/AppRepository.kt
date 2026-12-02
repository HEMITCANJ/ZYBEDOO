package io.github.hemitcanj.zybedoo.data

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable

data class AppInfo(
    val label: String,
    val packageName: String,
    val versionName: String,
    val isSystem: Boolean,
    val icon: Drawable?
)

class AppRepository(private val context: Context) {

    fun loadApps(): List<AppInfo> {
        val pm = context.packageManager
        return pm.getInstalledApplications(PackageManager.GET_META_DATA)
            .map { info ->
                val versionName = try {
                    pm.getPackageInfo(info.packageName, 0).versionName ?: "-"
                } catch (_: Exception) {
                    "-"
                }
                AppInfo(
                    label = pm.getApplicationLabel(info).toString(),
                    packageName = info.packageName,
                    versionName = versionName,
                    isSystem = (info.flags and ApplicationInfo.FLAG_SYSTEM) != 0,
                    icon = try {
                        pm.getApplicationIcon(info)
                    } catch (_: Exception) {
                        null
                    }
                )
            }
            .sortedBy { it.label.lowercase() }
    }
}
