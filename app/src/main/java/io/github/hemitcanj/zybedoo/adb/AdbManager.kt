package io.github.hemitcanj.zybedoo.adb

import android.content.Context

data class AdbDevice(
    val serial: String,
    val state: String,
    val model: String = "",
    val product: String = ""
)

/** 基于内置 adb 的连接管理：配对 / 连接 / 设备 / shell 封装。 */
class AdbManager(context: Context) {

    private val engine = AdbEngine(context)

    fun startServer(): AdbResult = engine.execute("start-server")

    fun pair(host: String, port: Int, pairingCode: String): AdbResult =
        engine.execute("pair", "$host:$port", pairingCode.trim())

    fun connect(host: String, port: Int): AdbResult =
        engine.execute("connect", "$host:$port")

    fun disconnect(target: String? = null): AdbResult =
        if (target.isNullOrBlank()) engine.execute("disconnect")
        else engine.execute("disconnect", target)

    fun devices(): Pair<AdbResult, List<AdbDevice>> {
        val result = engine.execute("devices", "-l")
        val devices = result.output.lines()
            .dropWhile { !it.startsWith("List of devices attached") }
            .drop(1)
            .map { it.trim() }
            .filter { it.isNotEmpty() && !it.startsWith("*") }
            .mapNotNull { line ->
                val parts = line.split(Regex("\\s+"))
                if (parts.size < 2) return@mapNotNull null
                AdbDevice(
                    serial = parts[0],
                    state = parts[1],
                    model = Regex("model:(\\S+)").find(line)?.groupValues?.getOrNull(1) ?: "",
                    product = Regex("product:(\\S+)").find(line)?.groupValues?.getOrNull(1) ?: ""
                )
            }
        return result to devices
    }

    fun shell(command: String): AdbResult = engine.execute("shell", command)

    fun uninstall(packageName: String): AdbResult =
        engine.execute("shell", "pm", "uninstall", packageName)

    fun forceStop(packageName: String): AdbResult =
        engine.execute("shell", "am", "force-stop", packageName)

    fun launch(packageName: String): AdbResult =
        engine.execute(
            "shell", "monkey", "-p", packageName,
            "-c", "android.intent.category.LAUNCHER", "1"
        )

    fun startActivityUri(uri: String): AdbResult =
        engine.execute("shell", "am", "start", "-a", "android.intent.action.VIEW", "-d", uri)

    fun pushFile(localPath: String, remotePath: String): AdbResult =
        engine.execute("push", localPath, remotePath)
}
