package io.github.hemitcanj.zybedoo.shizuku

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import io.github.hemitcanj.zybedoo.adb.AdbManager
import io.github.hemitcanj.zybedoo.shizuku.ShizukuEngine.Companion.SHIZUKU_PACKAGE
import java.io.File

/**
 * 内置 Shizuku 服务端管理：将 shizuku_server.dex 推送至设备并通过 app_process 启动，
 * 使其他应用无需安装 Shizuku 官方 App 也能使用 Shizuku 权限。
 *
 * DEX 放置于 assets/shizuku_server.dex（若缺失则回退到已安装 Shizuku App 的启动脚本）。
 */
class ShizukuServerManager(
    private val context: Context,
    private val adb: AdbManager
) {

    companion object {
        private const val DEVICE_DEX_PATH = "/data/local/tmp/zybedoo_shizuku.dex"
        private const val SERVER_CLASS = "sh.rikka.shizuku.server.ShizukuService"
        private const val START_SCRIPT =
            "/sdcard/Android/data/$SHIZUKU_PACKAGE/files/start.sh"
    }

    /** 尝试启动 Shizuku 服务端。优先使用内置 DEX，回退到已安装 Shizuku App 的启动脚本。 */
    suspend fun startServer(): StartResult {
        // 方式一：内置 DEX 推送启动
        if (hasBundledDex()) {
            try {
                pushBundledDex()
                val result = adb.shell(
                    "CLASSPATH=$DEVICE_DEX_PATH app_process /system/bin $SERVER_CLASS"
                )
                if (result.isSuccess || result.output.contains("Shizuku")) {
                    return StartResult.DexStarted
                }
            } catch (_: Exception) {
                // fall through to script
            }
        }
        // 方式二：已安装 Shizuku App 的启动脚本
        try {
            val installed = context.packageManager.getPackageInfo(
                SHIZUKU_PACKAGE, PackageManager.GET_META_DATA
            ) != null
            if (installed) {
                val result = adb.shell("sh $START_SCRIPT")
                if (result.isSuccess) return StartResult.ScriptStarted
            }
        } catch (_: Exception) {
            // ignore
        }
        return StartResult.Failed
    }

    /** 服务端是否已在运行（通过 pingBinder 或进程检测）。 */
    fun isServerRunning(): Boolean = ShizukuEngine.isRunning()

    private fun hasBundledDex(): Boolean = try {
        context.assets.open("shizuku_server.dex").use { true }
    } catch (_: Exception) {
        false
    }

    private suspend fun pushBundledDex() {
        val tmp = File(context.cacheDir, "shizuku_server.dex")
        context.assets.open("shizuku_server.dex").use { input ->
            tmp.outputStream().use { output -> input.copyTo(output) }
        }
        adb.pushFile(tmp.absolutePath, DEVICE_DEX_PATH)
        tmp.delete()
    }

    /** 启动结果。 */
    enum class StartResult { DexStarted, ScriptStarted, Failed }
}
