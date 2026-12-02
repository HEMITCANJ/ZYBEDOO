package io.github.hemitcanj.zybedoo.adb

import android.content.Context
import java.io.File
import java.util.concurrent.TimeUnit

data class AdbResult(val exitCode: Int, val output: String) {
    val isSuccess: Boolean get() = exitCode == 0
}

/**
 * 执行内置 adb 二进制（打包为 jniLibs/libadb.so，安装后位于 nativeLibraryDir）。
 * HOME 重定向到应用私有目录，adb 密钥可持久保存，无需 Shizuku / Root。
 */
class AdbEngine(context: Context) {

    private val adbPath: String =
        File(context.applicationInfo.nativeLibraryDir, "libadb.so").absolutePath

    private val homeDir: File =
        File(context.filesDir, "adb-home").apply { mkdirs() }

    fun execute(vararg args: String, timeoutMs: Long = 30_000): AdbResult {
        val command = listOf(adbPath) + args
        return try {
            val process = ProcessBuilder(command)
                .redirectErrorStream(true)
                .apply { environment()["HOME"] = homeDir.absolutePath }
                .start()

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
                process.destroyForcibly()
                collector.join(1000)
                val text = synchronized(output) { output.toString() }.trim()
                AdbResult(-1, text + "\n[命令超时 ${timeoutMs}ms]")
            } else {
                collector.join(1000)
                AdbResult(process.exitValue(), synchronized(output) { output.toString() }.trim())
            }
        } catch (e: Exception) {
            AdbResult(-1, "执行失败: $e")
        }
    }
}
