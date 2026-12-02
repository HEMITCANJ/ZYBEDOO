package io.github.hemitcanj.zybedoo.data

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import java.util.Locale

class SystemRepository(private val context: Context) {

    fun collect(): List<Pair<String, String>> {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val mem = ActivityManager.MemoryInfo().also { am.getMemoryInfo(it) }
        val stat = StatFs(Environment.getDataDirectory().path)
        val battery = collectBattery()
        val dm = context.resources.displayMetrics

        return listOf(
            "设备" to Build.MODEL,
            "品牌" to Build.MANUFACTURER,
            "产品" to Build.PRODUCT,
            "硬件" to Build.HARDWARE,
            "Android 版本" to Build.VERSION.RELEASE,
            "SDK 版本" to Build.VERSION.SDK_INT.toString(),
            "安全补丁" to (Build.VERSION.SECURITY_PATCH.takeIf { it.isNotEmpty() } ?: "-"),
            "构建号" to Build.DISPLAY,
            "CPU 架构" to Build.SUPPORTED_ABIS.joinToString(", "),
            "CPU 核心" to Runtime.getRuntime().availableProcessors().toString(),
            "总内存" to formatBytes(mem.totalMem),
            "可用内存" to formatBytes(mem.availMem),
            "低内存状态" to if (mem.lowMemory) "是" else "否",
            "存储总空间" to formatBytes(stat.blockCountLong * stat.blockSizeLong),
            "存储可用" to formatBytes(stat.availableBlocksLong * stat.blockSizeLong),
            "屏幕分辨率" to "${dm.widthPixels} × ${dm.heightPixels}",
            "屏幕密度" to String.format(
                Locale.US, "%.1f dpi (%.1fx)", dm.densityDpi.toFloat(), dm.density
            ),
            "电池电量" to battery.first,
            "电池状态" to battery.second
        )
    }

    private fun collectBattery(): Pair<String, String> {
        val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val status = intent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val pct = if (level >= 0) "${(level * 100f / scale).toInt()}%" else "-"
        val statusText = when (status) {
            BatteryManager.BATTERY_STATUS_CHARGING -> "充电中"
            BatteryManager.BATTERY_STATUS_DISCHARGING -> "放电中"
            BatteryManager.BATTERY_STATUS_FULL -> "已充满"
            BatteryManager.BATTERY_STATUS_NOT_CHARGING -> "未充电"
            else -> "未知"
        }
        return pct to statusText
    }

    private fun formatBytes(bytes: Long): String {
        val kb = 1024.0
        val mb = kb * 1024
        val gb = mb * 1024
        return when {
            bytes >= gb -> String.format(Locale.US, "%.2f GB", bytes / gb)
            bytes >= mb -> String.format(Locale.US, "%.1f MB", bytes / mb)
            bytes >= kb -> String.format(Locale.US, "%.0f KB", bytes / kb)
            else -> "$bytes B"
        }
    }
}
