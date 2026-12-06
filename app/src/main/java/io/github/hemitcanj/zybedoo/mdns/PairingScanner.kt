package io.github.hemitcanj.zybedoo.mdns

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo

data class PairingTarget(
    val serviceName: String,
    val host: String,
    val port: Int
) {
    val display: String get() = "$host:$port"
}

/**
 * mDNS 自动扫描无线调试配对设备（_adb-tls-pairing._tcp.）。
 * 手机上一打开「使用配对码配对设备」弹窗，系统即广播该服务，此处即可发现并列出。
 */
class PairingScanner(
    context: Context,
    private val onDevicesChanged: (List<PairingTarget>) -> Unit
) {

    private val nsdManager =
        context.getSystemService(Context.NSD_SERVICE) as NsdManager

    private val found = linkedMapOf<String, PairingTarget>()
    private var discovering = false

    private val resolveListener = object : NsdManager.ResolveListener {
        @Suppress("DEPRECATION")
        override fun onServiceResolved(serviceInfo: NsdServiceInfo) {
            val host = serviceInfo.host?.hostAddress ?: return
            val target = PairingTarget(serviceInfo.serviceName, host, serviceInfo.port)
            synchronized(found) {
                found[serviceInfo.serviceName] = target
                onDevicesChanged(found.values.toList())
            }
        }

        override fun onResolveFailed(serviceInfo: NsdServiceInfo, errorCode: Int) = Unit
    }

    private val discoveryListener = object : NsdManager.DiscoveryListener {

        override fun onDiscoveryStarted(serviceType: String) {
            discovering = true
        }

        @Suppress("DEPRECATION")
        override fun onServiceFound(serviceInfo: NsdServiceInfo) {
            try {
                nsdManager.resolveService(serviceInfo, resolveListener)
            } catch (_: Exception) {
                // 并发 resolve 或服务已消失时忽略
            }
        }

        override fun onServiceLost(serviceInfo: NsdServiceInfo) {
            synchronized(found) {
                found.remove(serviceInfo.serviceName)
                onDevicesChanged(found.values.toList())
            }
        }

        override fun onDiscoveryStopped(serviceType: String) {
            discovering = false
        }

        override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) {
            discovering = false
        }

        override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) = Unit
    }

    fun start() {
        if (discovering) return
        try {
            nsdManager.discoverServices(SERVICE_TYPE, NsdManager.PROTOCOL_DNS_SD, discoveryListener)
        } catch (_: IllegalArgumentException) {
            // 重复启动
        }
    }

    fun stop() {
        if (!discovering) return
        try {
            nsdManager.stopServiceDiscovery(discoveryListener)
        } catch (_: IllegalArgumentException) {
            // 已停止
        }
        discovering = false
    }

    companion object {
        const val SERVICE_TYPE = "_adb-tls-pairing._tcp."
    }
}
