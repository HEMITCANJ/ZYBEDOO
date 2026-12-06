package io.github.hemitcanj.zybedoo.ui

import android.app.Application
import android.content.Intent
import android.content.pm.PackageManager
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.hemitcanj.zybedoo.adb.AdbDevice
import io.github.hemitcanj.zybedoo.adb.AdbManager
import io.github.hemitcanj.zybedoo.adb.AdbResult
import io.github.hemitcanj.zybedoo.data.AppInfo
import io.github.hemitcanj.zybedoo.data.AppRepository
import io.github.hemitcanj.zybedoo.data.SettingsStore
import io.github.hemitcanj.zybedoo.data.SystemRepository
import io.github.hemitcanj.zybedoo.shizuku.ShizukuEngine
import io.github.hemitcanj.zybedoo.ui.pair.PairingNotifier
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import rikka.shizuku.Shizuku

/** 界面风格（对应 KernelSU Style UI Kit 的两套风格）。 */
object UiMode {
    const val MIUIX = "miuix"
    const val MATERIAL = "material"
}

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

    /** 界面风格：UiMode.MIUIX / UiMode.MATERIAL。 */
    var uiMode by mutableStateOf(settings.uiMode)
        private set

    fun switchUiMode(mode: String) {
        settings.uiMode = mode
        uiMode = mode
        message = if (mode == UiMode.MATERIAL) "已切换到 Material 风格" else "已切换到 Miuix 风格"
    }

    /** 激活状态：1 = 未激活，2 = 已激活。 */
    var activationState by mutableStateOf(1)
        private set

    /** 激活引擎名："ADB"（配对启动）/ "AdbApi"（Shizuku 启动），未激活为 null。 */
    var engineName by mutableStateOf<String?>(null)
        private set

    var shizukuInstalled by mutableStateOf(false)
        private set

    var shizukuRunning by mutableStateOf(false)
        private set

    var shizukuGranted by mutableStateOf(false)
        private set

    private val shizukuPermissionListener =
        Shizuku.OnRequestPermissionResultListener { _, grantResult ->
            val granted = grantResult == PackageManager.PERMISSION_GRANTED
            refreshActivation()
            message = if (granted) {
                "Shizuku 授权成功，已激活（${ShizukuEngine.ENGINE_NAME}）"
            } else {
                "Shizuku 授权被拒绝"
            }
        }

    init {
        refreshActivation()
    }

    /**
     * 刷新激活状态：有 ADB 已连接设备 → 2 + "ADB"（优先）；
     * 否则 Shizuku 服务可用且已授权 → 2 + "AdbApi"；否则 1。
     */
    fun refreshActivation() {
        shizukuInstalled = ShizukuEngine.isInstalled(getApplication())
        shizukuRunning = ShizukuEngine.isRunning()
        shizukuGranted = ShizukuEngine.isPermissionGranted()
        val adbActive = devices.any { it.state == "device" }
        activationState = if (adbActive || shizukuGranted) 2 else 1
        engineName = when {
            adbActive -> "ADB"
            shizukuGranted -> ShizukuEngine.ENGINE_NAME
            else -> null
        }
    }

    /** 请求 Shizuku 授权，成功后激活引擎 AdbApi。 */
    fun requestShizukuPermission() {
        refreshActivation()
        if (!shizukuInstalled) {
            message = "未安装 Shizuku，请先安装并启动 Shizuku"
            return
        }
        if (!shizukuRunning) {
            message = "Shizuku 未运行，请先打开 Shizuku 并启动服务"
            return
        }
        if (shizukuGranted) {
            message = "Shizuku 已授权（${ShizukuEngine.ENGINE_NAME}）"
            return
        }
        try {
            ShizukuEngine.requestPermission(shizukuPermissionListener)
            message = "已请求 Shizuku 授权"
        } catch (e: Exception) {
            message = "请求授权失败: ${e.message}"
        }
    }

    /** 当前激活引擎为 AdbApi（Shizuku）时命令走 Shizuku，否则走内置 ADB。 */
    private fun useShizuku(): Boolean = engineName == ShizukuEngine.ENGINE_NAME

    private fun execShell(command: String): AdbResult =
        if (useShizuku()) ShizukuEngine.shell(command) else adb.shell(command)

    fun clearMessage() {
        message = null
    }

    override fun onCleared() {
        ShizukuEngine.removePermissionListener(shizukuPermissionListener)
        super.onCleared()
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
        refreshActivation()
        if (list.isEmpty()) message = "当前无已连接设备"
    }

    // ---------- Shell ----------

    fun shellCommand(command: String) {
        if (command.isBlank()) return
        viewModelScope.launch {
            busy = true
            val result = withContext(Dispatchers.IO) { execShell(command.trim()) }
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
            val result = withContext(Dispatchers.IO) {
                if (useShizuku()) ShizukuEngine.launch(packageName) else adb.launch(packageName)
            }
            appendOutput(result.output)
            message = "已通过 $engineName 启动 $packageName"
            busy = false
        }
    }

    fun forceStop(packageName: String) {
        viewModelScope.launch {
            busy = true
            val result = withContext(Dispatchers.IO) {
                if (useShizuku()) ShizukuEngine.forceStop(packageName) else adb.forceStop(packageName)
            }
            appendOutput(result.output)
            message = "已强制停止 $packageName"
            busy = false
        }
    }

    fun uninstallApp(packageName: String) {
        viewModelScope.launch {
            busy = true
            val result = withContext(Dispatchers.IO) {
                if (useShizuku()) ShizukuEngine.uninstall(packageName) else adb.uninstall(packageName)
            }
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
                val result = withContext(Dispatchers.IO) {
                    if (useShizuku()) ShizukuEngine.startActivityUri(uri) else adb.startActivityUri(uri)
                }
                appendOutput(result.output)
                message = if (result.isSuccess) {
                    "已通过 $engineName 发起跳转"
                } else {
                    "跳转失败: ${e.message ?: result.output.take(160)}"
                }
            }
        }
    }
}
