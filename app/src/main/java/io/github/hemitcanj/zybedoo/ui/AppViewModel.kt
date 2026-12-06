package io.github.hemitcanj.zybedoo.ui

import android.app.Application
import android.content.Intent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.hemitcanj.zybedoo.adb.AdbDevice
import io.github.hemitcanj.zybedoo.adb.AdbManager
import io.github.hemitcanj.zybedoo.data.AppInfo
import io.github.hemitcanj.zybedoo.data.AppRepository
import io.github.hemitcanj.zybedoo.data.SettingsStore
import io.github.hemitcanj.zybedoo.data.SystemRepository
import io.github.hemitcanj.zybedoo.ui.pair.PairingNotifier
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Intent URI 构造：一键跳转无线调试 + 自定义 Fragment 跳转。 */
object IntentJump {

    const val WIRELESS_DEBUG_URI =
        "intent:#Intent;component=com.android.settings/com.android.settings.inputmethod.InputMethodAndSubtypeEnablerActivity;" +
            "S.:settings:show_fragment=com.android.settings.development.WirelessDebuggingFragment;end"

    private const val ACTIVITY =
        "com.android.settings.inputmethod.InputMethodAndSubtypeEnablerActivity"

    /** intent:#Intent;component=应用包名/...EnablerActivity;S.:settings:show_fragment=组件名;end */
    fun build(packageName: String, fragment: String): String =
        "intent:#Intent;component=$packageName/$ACTIVITY;" +
            "S.:settings:show_fragment=$fragment;end"
}

class AppViewModel(application: Application) : AndroidViewModel(application) {

    private val adb = AdbManager(application)
    private val appRepo = AppRepository(application)
    private val systemRepo = SystemRepository(application)
    val settings = SettingsStore(application)

    var devices by mutableStateOf<List<AdbDevice>>(emptyList())
        private set

    var apps by mutableStateOf<List<AppInfo>>(emptyList())
        private set

    var systemRows by mutableStateOf<List<Pair<String, String>>>(emptyList())
        private set

    var consoleOutput by mutableStateOf("")
        private set

    var busy by mutableStateOf(false)
        private set

    var message by mutableStateOf<String?>(null)

    fun clearMessage() {
        message = null
    }

    /** 通知配对：发送可回复配对码的通知，配对在通知栏直接完成。 */
    fun startNotificationPairing(host: String, port: String) {
        val portNum = port.trim().toIntOrNull()
        if (host.isBlank() || portNum == null) {
            message = "请先填写主机与配对端口"
            return
        }
        settings.host = host.trim()
        settings.pairPort = port.trim()
        PairingNotifier.requestPairingCode(getApplication())
        message = "已发送配对通知，请在通知栏回复 6 位配对码"
    }

    private fun appendOutput(text: String) {
        if (text.isBlank()) return
        consoleOutput = (consoleOutput + "\n" + text.trim()).trim().takeLast(8000)
    }

    // ---------- ADB 连接 ----------

    fun pair(host: String, port: String, code: String) {
        val portNum = port.trim().toIntOrNull()
        if (host.isBlank() || portNum == null || code.isBlank()) {
            message = "请填写完整的主机、配对端口与配对码"
            return
        }
        settings.host = host.trim()
        settings.pairPort = port.trim()
        settings.pairCode = code.trim()
        viewModelScope.launch {
            busy = true
            val result = withContext(Dispatchers.IO) {
                adb.startServer()
                adb.pair(host.trim(), portNum, code)
            }
            appendOutput(result.output)
            message = if (result.output.contains("Successfully paired")) {
                "配对成功"
            } else {
                "配对结果: ${result.output.take(160).ifBlank { "无输出" }}"
            }
            busy = false
        }
    }

    fun connect(host: String, port: String) {
        val portNum = port.trim().toIntOrNull()
        if (host.isBlank() || portNum == null) {
            message = "请填写主机与连接端口"
            return
        }
        settings.host = host.trim()
        settings.connectPort = port.trim()
        viewModelScope.launch {
            busy = true
            val result = withContext(Dispatchers.IO) {
                adb.startServer()
                adb.connect(host.trim(), portNum)
            }
            appendOutput(result.output)
            message = if (result.output.contains("connected")) {
                "连接成功: ${host.trim()}:$portNum"
            } else {
                "连接结果: ${result.output.take(160).ifBlank { "无输出" }}"
            }
            refreshDevicesInternal()
            busy = false
        }
    }

    fun disconnectAll() {
        viewModelScope.launch {
            busy = true
            val result = withContext(Dispatchers.IO) { adb.disconnect() }
            appendOutput(result.output)
            message = "已断开全部连接"
            refreshDevicesInternal()
            busy = false
        }
    }

    fun refreshDevices() {
        viewModelScope.launch {
            busy = true
            refreshDevicesInternal()
            busy = false
        }
    }

    private suspend fun refreshDevicesInternal() {
        val (result, list) = withContext(Dispatchers.IO) { adb.devices() }
        appendOutput(result.output)
        devices = list
        if (list.isEmpty()) message = "当前无已连接设备"
    }

    // ---------- Shell ----------

    fun shellCommand(command: String) {
        if (command.isBlank()) return
        viewModelScope.launch {
            busy = true
            val result = withContext(Dispatchers.IO) { adb.shell(command.trim()) }
            appendOutput("$ $command\n${result.output}")
            if (!result.isSuccess) message = "命令执行异常 (exit=${result.exitCode})"
            busy = false
        }
    }

    // ---------- 应用管理 ----------

    fun loadApps() {
        viewModelScope.launch {
            busy = true
            apps = withContext(Dispatchers.IO) { appRepo.loadApps() }
            busy = false
        }
    }

    fun launchApp(packageName: String) {
        val context = getApplication<Application>()
        val intent = context.packageManager.getLaunchIntentForPackage(packageName)
        if (intent != null) {
            try {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
                message = "已启动 $packageName"
            } catch (e: Exception) {
                message = "启动失败: ${e.message}"
            }
            return
        }
        viewModelScope.launch {
            busy = true
            val result = withContext(Dispatchers.IO) { adb.launch(packageName) }
            appendOutput(result.output)
            message = "已通过 ADB 启动 $packageName"
            busy = false
        }
    }

    fun forceStop(packageName: String) {
        viewModelScope.launch {
            busy = true
            val result = withContext(Dispatchers.IO) { adb.forceStop(packageName) }
            appendOutput(result.output)
            message = "已强制停止 $packageName"
            busy = false
        }
    }

    fun uninstallApp(packageName: String) {
        viewModelScope.launch {
            busy = true
            val result = withContext(Dispatchers.IO) { adb.uninstall(packageName) }
            appendOutput(result.output)
            message = if (result.output.contains("Success")) {
                "已卸载 $packageName"
            } else {
                "卸载结果: ${result.output.take(160).ifBlank { "无输出" }}"
            }
            apps = withContext(Dispatchers.IO) { appRepo.loadApps() }
            busy = false
        }
    }

    // ---------- 系统信息 ----------

    fun refreshSystem() {
        viewModelScope.launch {
            systemRows = withContext(Dispatchers.IO) { systemRepo.collect() }
        }
    }

    // ---------- Intent 跳转 ----------

    /** 优先本地解析 Intent URI 跳转，失败回退 ADB am start。 */
    fun launchIntentUri(uri: String) {
        if (uri.isBlank()) {
            message = "Intent URI 不能为空"
            return
        }
        viewModelScope.launch {
            try {
                val intent = Intent.parseUri(uri, Intent.URI_INTENT_SCHEME)
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                getApplication<Application>().startActivity(intent)
                message = "已发起跳转"
            } catch (e: Exception) {
                val result = withContext(Dispatchers.IO) { adb.startActivityUri(uri) }
                appendOutput(result.output)
                message = if (result.isSuccess) {
                    "已通过 ADB 发起跳转"
                } else {
                    "跳转失败: ${e.message ?: result.output.take(160)}"
                }
            }
        }
    }
}
