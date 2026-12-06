package io.github.hemitcanj.zybedoo.notify

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

data class DebugEndpoint(val host: String, val port: Int) {
    val display: String get() = "$host:$port"
}

/**
 * 通知监听：从系统「无线调试」等通知中自动提取配对端口与本机 IP。
 * 需要用户在设置中授予本应用「通知使用权限」（通知读取）。
 */
class WirelessDebugListener : NotificationListenerService() {

    override fun onListenerConnected() {
        _listening.value = true
    }

    override fun onListenerDisconnected() {
        _listening.value = false
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        val extras = sbn.notification.extras ?: return
        val text = buildString {
            extras.getCharSequence(Notification.EXTRA_TITLE)?.let { append(it).append(' ') }
            extras.getCharSequence(Notification.EXTRA_TEXT)?.let { append(it).append(' ') }
            extras.getCharSequence(Notification.EXTRA_SUB_TEXT)?.let { append(it).append(' ') }
        }
        val match = ENDPOINT_REGEX.find(text) ?: return
        val host = match.groupValues[1]
        val port = match.groupValues[2].toIntOrNull() ?: return
        if (port !in 1024..65535) return
        _endpoint.value = DebugEndpoint(host, port)
    }

    companion object {
        private val ENDPOINT_REGEX =
            Regex("(\\d{1,3}\\.\\d{1,3}\\.\\d{1,3}\\.\\d{1,3})\\s*[:：]\\s*(\\d{4,5})")

        private val _endpoint = MutableStateFlow<DebugEndpoint?>(null)
        /** 从通知中提取到的最新 IP:端口。 */
        val endpoint: StateFlow<DebugEndpoint?> = _endpoint

        private val _listening = MutableStateFlow(false)
        /** 通知监听是否已授权并连接。 */
        val listening: StateFlow<Boolean> = _listening

        fun clear() {
            _endpoint.value = null
        }
    }
}
