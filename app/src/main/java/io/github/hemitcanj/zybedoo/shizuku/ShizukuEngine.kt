package io.github.hemitcanj.zybedoo.shizuku

import android.content.Context
import android.content.pm.PackageManager
import io.github.hemitcanj.zybedoo.adb.AdbResult
import rikka.shizuku.Shizuku
import java.util.concurrent.TimeUnit

/**
 * Shizuku 引擎：通过 Shizuku 获得 ADB 级权限执行 shell 命令。
 * 该激活方式的引擎名为 "AdbApi"，作为内置 ADB（引擎名 "ADB"）之外的第二条执行通道。
 */
object ShizukuEngine {

    const val ENGINE_NAME = "AdbApi"
    const val SHIZUKU_PACKAGE = "moe.shizuku.privileged.api"

    private const val PERMISSION_CODE = 41701

    fun isInstalled(context: Context): Boolean = try {
        context.packageManager.getPackageInfo(SHIZUKU_PACKAGE, 0)
        true
    } catch (_: PackageManager.NameNotFoundException) {
        false
    }

    fun isRunning(): Boolean = try {
        Shizuku.pingBinder()
    } catch (_: Throwable) {
        false
    }

    fun isPermissionGranted(): Boolean = try {
        isRunning() && Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
    } catch (_: Throwable) {
        false
    }

    fun requestPermission(listener: Shizuku.OnRequestPermissionResultListener) {
        Shizuku.addRequestPermissionResultListener(listener)
        Shizuku.requestPermission(PERMISSION_CODE)
    }

    fun removePermissionListener(listener: Shizuku.OnRequestPermissionResultListener) {
        try {
            Shizuku.removeRequestPermissionResultListener(listener)
        } catch (_: Throwable) {
        }
    }

    /** 通过 Shizuku newProcess 执行 shell 命令并收集输出。 */
    fun exec(command: String, timeoutMs: Long = 30_000): AdbResult {
        return try {
            val process = Shizuku.newProcess(arrayOf("sh", "-c", "$command 2>&1"), null, null)
            val output = StringBuilder()
            val collector = Thread {
                process.inputStream.bufferedReader().forEachLine { line ->
                    synchronized(output) { output.appendLine(line) }
                }
            }
            collector.isDaemon = true
            collector.start()

            val finished = process.waitFor(timeoutMs, TimeUnit.MILLISECONDS)
            if (!finished) {
                process.destroy()
                collector.join(1000)
                val text = synchronized(output) { output.toString() }.trim()
                AdbResult(-1, text + "\n[命令超时 ${timeoutMs}ms]")
            } else {
                collector.join(1000)
                AdbResult(process.exitValue(), synchronized(output) { output.toString() }.trim())
            }
        } catch (e: Throwable) {
            AdbResult(-1, "Shizuku 执行失败: $e")
        }
    }

    fun shell(command: String): AdbResult = exec(command)

    fun uninstall(packageName: String): AdbResult = exec("pm uninstall $packageName")

    fun forceStop(packageName: String): AdbResult = exec("am force-stop $packageName")

    fun launch(packageName: String): AdbResult =
        exec("monkey -p $packageName -c android.intent.category.LAUNCHER 1")

    fun startActivityUri(uri: String): AdbResult =
        exec("am start -a android.intent.action.VIEW -d '$uri'")
}
