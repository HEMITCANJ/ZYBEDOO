package io.github.hemitcanj.zybedoo.ui.pair

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.RemoteInput
import io.github.hemitcanj.zybedoo.adb.AdbManager
import io.github.hemitcanj.zybedoo.data.SettingsStore

/** 接收通知栏 RemoteInput 回复，解析「配对端口 配对码」并在后台执行 adb pair。 */
class PairingReplyReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            PairingNotifier.ACTION_CANCEL -> {
                PairingNotifier.cancel(context)
                return
            }

            PairingNotifier.ACTION_REPLY -> {
                val reply = RemoteInput.getResultsFromIntent(intent)
                    ?.getCharSequence(PairingNotifier.EXTRA_REPLY)
                    ?.toString()
                    ?.trim()
                if (reply.isNullOrEmpty()) return
                val pendingResult = goAsync()
                Thread {
                    try {
                        val message = try {
                            handleReply(context.applicationContext, reply)
                        } catch (e: Exception) {
                            "配对失败: ${e.message ?: e}"
                        }
                        PairingNotifier.showResult(context, message)
                    } finally {
                        pendingResult.finish()
                    }
                }.start()
            }
        }
    }

    private fun handleReply(context: Context, reply: String): String {
        val settings = SettingsStore(context)
        val target = parseReply(reply, settings)
            ?: return "格式不正确，请回复「配对端口 配对码」，如 37853 123456"
        settings.pairPort = target.port.toString()
        settings.pairCode = target.code
        val adb = AdbManager(context)
        adb.startServer()
        val result = adb.pair(target.host, target.port, target.code)
        return if (result.output.contains("Successfully paired")) {
            "配对成功 ${target.host}:${target.port}"
        } else {
            "配对失败: ${result.output.take(120).ifBlank { "无输出" }}"
        }
    }

    private data class PairTarget(val host: String, val port: Int, val code: String)

    /** 支持「ip:端口 配对码」「端口 配对码」「配对码」（此时用上次保存的配对端口）三种格式。 */
    private fun parseReply(reply: String, settings: SettingsStore): PairTarget? {
        val parts = reply.trim().split(Regex("\\s+"))
        val host = settings.host.trim().ifBlank { "127.0.0.1" }
        return when (parts.size) {
            1 -> settings.pairPort.trim().toIntOrNull()
                ?.let { PairTarget(host, it, parts[0]) }

            2 -> {
                val target = parts[0]
                val code = parts[1]
                if (target.contains(":")) {
                    val idx = target.lastIndexOf(':')
                    val hostPart = target.substring(0, idx)
                    val port = target.substring(idx + 1).toIntOrNull()
                    if (hostPart.isBlank() || port == null) null
                    else PairTarget(hostPart, port, code)
                } else {
                    target.toIntOrNull()?.let { PairTarget(host, it, code) }
                }
            }

            else -> null
        }
    }
}
