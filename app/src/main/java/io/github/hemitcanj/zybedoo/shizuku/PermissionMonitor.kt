package io.github.hemitcanj.zybedoo.shizuku

import io.github.hemitcanj.zybedoo.adb.AdbManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * 权限请求监控：周期性读取 logcat，检测 Shizuku 服务端的权限请求事件。
 * 当其他应用调用 Shizuku.requestPermission() 时触发回调。
 */
class PermissionMonitor(private val adb: AdbManager) {

    /** 待处理的权限请求。 */
    data class PendingRequest(val packageName: String, val uid: Int)

    private val _pending = MutableStateFlow<PendingRequest?>(null)
    val pending: StateFlow<PendingRequest?> = _pending

    private var job: Job? = null
    private val seen = mutableSetOf<String>()

    fun start(scope: CoroutineScope) {
        if (job?.isActive == true) return
        job = scope.launch(Dispatchers.IO) {
            while (isActive) {
                try {
                    // 读取最近 logcat 中的 Shizuku 权限请求
                    val result = adb.shell("logcat -d -t 50 -s ShizukuService:* *:S")
                    result.output.lines().forEach { line ->
                        parseLine(line)?.let { req ->
                            val key = "${req.packageName}:${req.uid}"
                            if (seen.add(key)) _pending.value = req
                        }
                    }
                } catch (_: Exception) {
                    // 忽略单次失败
                }
                delay(3000)
            }
        }
    }

    fun stop() {
        job?.cancel()
        job = null
        _pending.value = null
        seen.clear()
    }

    fun clearPending() {
        _pending.value = null
    }

    /** 解析 logcat 行，提取包名与 uid。 */
    private fun parseLine(line: String): PendingRequest? {
        val pkg = Regex("packageName=([\\w.]+)").find(line)?.groupValues?.get(1)
            ?: Regex("package=([\\w.]+)").find(line)?.groupValues?.get(1)
            ?: return null
        val uid = Regex("uid=(\\d+)").find(line)?.groupValues?.get(1)?.toIntOrNull() ?: 0
        if (uid == 0) return null
        return PendingRequest(pkg, uid)
    }
}
