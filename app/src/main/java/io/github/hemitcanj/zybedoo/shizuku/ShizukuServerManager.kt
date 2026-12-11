package io.github.hemitcanj.zybedoo.shizuku

import android.content.Context
import android.content.pm.PackageManager
import io.github.hemitcanj.zybedoo.adb.AdbManager
import java.io.File
import kotlinx.coroutines.delay

/**
 * 内置 Shizuku 服务端管理：将 assets/shizuku.apk（含服务端 dex）推送至设备，
 * 通过 app_process 启动服务端，使其他应用无需安装 Shizuku 官方 App 也能使用 Shizuku。
 *
 * 启动策略（按优先级，任一成功即止）：
 *  1. 已安装 Shizuku App 的官方 start.sh
 *  2. 内置 starter（官方参数：package=Shizuku / class=服务端入口 / uid=shell）
 *  3. 内置 starter（本应用作为管理器，接收权限确认回调）
 *  4. 直接启动服务端入口类
 */
class ShizukuServerManager(
    private val context: Context,
    private val adb: AdbManager
) {

    sealed class StartResult {
        data class Success(val mode: String) : StartResult()
        data class Failed(val reason: String) : StartResult()
    }

    companion object {
        private const val SHIZUKU_PKG = "moe.shizuku.privileged.api"
        private const val START_SCRIPT =
            "/sdcard/Android/data/$SHIZUKU_PKG/files/start.sh"
        private const val SERVER_ENTRY = "rikka.shizuku.server.ShizukuService"
        private const val STARTER = "moe.shizuku.starter.ServiceStarter"
        private const val DEVICE_APK = "/data/local/tmp/zybedoo_shizuku.apk"
        private const val CONFIG = "/data/local/tmp/shizuku/shizuku.json"
        private const val OUR_SERVICE =
            "io.github.hemitcanj.zybedoo.shizuku.ZyPermissionService"
    }

    /** 尝试启动 Shizuku 服务端（幂等：已在运行则直接返回成功）。 */
    suspend fun startServer(): StartResult {
        if (alive()) return StartResult.Success("服务端已在运行")

        // 策略 1：官方启动脚本（设备已装 Shizuku App 时最可靠）
        try {
            val installed = context.packageManager.getPackageInfo(
                SHIZUKU_PKG, PackageManager.GET_META_DATA
            ) != null
            if (installed) {
                adb.shell("sh $START_SCRIPT >/dev/null 2>&1 &")
                if (awaitAlive()) return StartResult.Success("Shizuku 启动脚本")
            }
        } catch (_: Exception) {
            // 继续下一策略
        }

        // 策略 2-4：内置 APK
        val apk = ensureBundledApk()
            ?: return StartResult.Failed(
                "assets/shizuku.apk 缺失，且未检测到 Shizuku 启动脚本"
            )
        val token = generateToken()
        val ourApk = context.applicationInfo.sourceDir
        val uid = android.os.Process.myUid()
        val strategies = listOf(
            "内置 starter（官方参数）" to
                "CLASSPATH='$apk' app_process /system/bin --nice-name='zybedoo_shizuku' " +
                "$STARTER --token='$token' --package='$SHIZUKU_PKG' " +
                "--class='$SERVER_ENTRY' --uid=2000 >/dev/null 2>&1 &",
            "内置 starter（本应用为管理器）" to
                "CLASSPATH='$apk:$ourApk' app_process /system/bin --nice-name='zybedoo_shizuku' " +
                "$STARTER --token='$token' --package='${context.packageName}' " +
                "--class='$OUR_SERVICE' --uid=$uid >/dev/null 2>&1 &",
            "直启服务端入口类" to
                "CLASSPATH='$apk' app_process /system/bin --nice-name='zybedoo_shizuku' " +
                "$SERVER_ENTRY --token='$token' --package='$SHIZUKU_PKG' " +
                "--class='$SERVER_ENTRY' --uid=2000 >/dev/null 2>&1 &"
        )
        val errors = mutableListOf<String>()
        for ((name, cmd) in strategies) {
            try {
                val r = adb.shell(cmd)
                if (!r.isSuccess) {
                    errors += "$name: ${r.output.take(80).ifBlank { "执行失败" }}"
                    continue
                }
                if (awaitAlive()) return StartResult.Success(name)
                errors += "$name: 未生成 shizuku.json"
            } catch (e: Exception) {
                errors += "$name: ${e.message}"
            }
        }
        return StartResult.Failed(
            "启动失败：${errors.joinToString("；").take(260)}"
        )
    }

    /** 服务端是否存活：binder 可用或配置文件已生成。 */
    fun isServerRunning(): Boolean = ShizukuEngine.isRunning()

    private suspend fun alive(): Boolean {
        if (ShizukuEngine.isRunning()) return true
        return try {
            adb.shell("test -s $CONFIG && echo OK").output.contains("OK")
        } catch (_: Exception) {
            false
        }
    }

    private suspend fun awaitAlive(): Boolean {
        repeat(4) {
            delay(1000)
            if (alive()) return true
        }
        return false
    }

    /** 将 assets/shizuku.apk 推送到设备（幂等）。 */
    private suspend fun ensureBundledApk(): String? = try {
        context.assets.open("shizuku.apk").use { input ->
            val tmp = File(context.cacheDir, "shizuku.apk")
            tmp.outputStream().use { output -> input.copyTo(output) }
            adb.pushFile(tmp.absolutePath, DEVICE_APK)
            tmp.delete()
        }
        DEVICE_APK
    } catch (_: Exception) {
        null
    }

    private fun generateToken(): String =
        (1..32).joinToString("") { "0123456789abcdef".random().toString() }
}
