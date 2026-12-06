package io.github.hemitcanj.zybedoo.ui.pair

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.RemoteInput
import io.github.hemitcanj.zybedoo.adb.AdbManager
import io.github.hemitcanj.zybedoo.data.SettingsStore

/** 处理通知栏回复的配对码，后台执行 adb pair 并回执结果。 */
class PairingReplyReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != PairingNotifier.ACTION_PAIR_REPLY) return

        val code = RemoteInput.getResultsFromIntent(intent)
            ?.getCharSequence(PairingNotifier.KEY_PAIR_CODE)
            ?.toString()
            ?.trim()
        if (code.isNullOrBlank()) return

        val settings = SettingsStore(context)
        val host = settings.host.trim()
        val port = settings.pairPort.trim().toIntOrNull()
        if (host.isBlank() || port == null) {
            PairingNotifier.showResult(context, "配对失败：请先在应用内填写主机与配对端口")
            return
        }

        val pendingResult = goAsync()
        Thread {
            try {
                val adb = AdbManager(context)
                adb.startServer()
                val result = adb.pair(host, port, code)
                val ok = result.output.contains("Successfully paired")
                if (ok) settings.pairCode = code
                PairingNotifier.showResult(
                    context,
                    if (ok) {
                        "配对成功：$host:$port"
                    } else {
                        "配对失败：${result.output.take(160).ifBlank { "无输出" }}"
                    }
                )
            } finally {
                pendingResult.finish()
            }
        }.start()
    }
}
