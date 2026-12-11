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
import io.github.hemitcanj.zybedoo.media.RecentScreenshot
import io.github.hemitcanj.zybedoo.mdns.PairingScanner
import io.github.hemitcanj.zybedoo.mdns.PairingTarget
import io.github.hemitcanj.zybedoo.notify.DebugEndpoint
import io.github.hemitcanj.zybedoo.notify.FlowNotification
import io.github.hemitcanj.zybedoo.notify.WirelessDebugListener
import io.github.hemitcanj.zybedoo.ocr.PairingOcr
import io.github.hemitcanj.zybedoo.shizuku.PermissionMonitor
import io.github.hemitcanj.zybedoo.shizuku.ShizukuEngine
import io.github.hemitcanj.zybedoo.shizuku.ShizukuServerManager
import io.github.hemitcanj.zybedoo.ui.pair.PairingNotifier
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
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

    /**
     * 检测 Shizuku = 直接发送 API 授权申请（不依赖包名检测），
     * 适配 Shizuku 的各类分支/发行版（binder 由任意兼容分支提供）。
     */
    fun requestShizukuPermission() {
        refreshActivation()
        if (shizukuGranted) {
            message = "Shizuku 已授权（${ShizukuEngine.ENGINE_NAME}）"
            return
        }
        try {
            ShizukuEngine.requestPermission(shizukuPermissionListener)
            message = if (ShizukuEngine.isRunning()) {
                "已直接发送 Shizuku API 授权申请，请在弹窗中允许"
            } else {
                "已发送 API 申请。若未弹出授权框，请先启动任意 Shizuku 分支的服务"
            }
        } catch (e: Throwable) {
            message = "发送 Shizuku API 申请失败（未检测到可用服务）。请安装并启动任意 Shizuku 分支后重试"
        }
    }

    // ---------- 自动配对流程 ----------

    /** 校准弹窗（假配对码）是否显示。 */
    var calibrating by mutableStateOf(false)
        private set

    /** 自动配对流程的进度提示。 */
    var pairFlowStep by mutableStateOf<String?>(null)
        private set

    private var portDetectedAt = 0L

    // ---------- 通知进度 / Shizuku 服务端 / 权限监控 ----------

    private val flowNotif get() = FlowNotification

    private val serverManager by lazy {
        ShizukuServerManager(getApplication(), adb)
    }

    private val permMonitor by lazy { PermissionMonitor(adb) }

    /** 待处理的其他应用 Shizuku 权限请求（用于弹窗）。 */
    var pendingPermission by mutableStateOf<PermissionMonitor.PendingRequest?>(null)
        private set

    /** Shizuku 服务端启动状态提示。 */
    var serverStatus by mutableStateOf<String?>(null)
        private set

    private val binderOnReceived: () -> Unit = { message = "Shizuku binder 已连接" }
    private val binderOnDead: () -> Unit = {
        message = "Shizuku binder 已断开，可尝试重新激活"
    }

    init {
        // Binder 生命周期：服务端重启后自动感知
        ShizukuEngine.addLifecycleListeners(binderOnReceived, binderOnDead)
        // 监听其他应用的权限请求
        permMonitor.start(viewModelScope)
        viewModelScope.launch {
            permMonitor.pending.collect { req -> pendingPermission = req }
        }
    }

    override fun onCleared() {
        super.onCleared()
        ShizukuEngine.removeLifecycleListeners(binderOnReceived, binderOnDead)
        permMonitor.stop()
        // 「仅此一次」授权：关闭应用时收回
        val uids = synchronized(sessionGrantedUids) { sessionGrantedUids.toList() }
        if (uids.isNotEmpty()) {
            Thread {
                uids.forEach { uid ->
                    try {
                        adb.shell(
                            "sed -i '/uid.$uid=/d' " +
                                "/data/local/tmp/shizuku/shizuku.prop " +
                                "/data/misc/shizuku/shizuku.prop 2>/dev/null"
                        )
                    } catch (_: Exception) {
                        // 忽略
                    }
                }
            }.start()
        }
    }

    /** 启动内置 Shizuku 服务端（给其他应用授权的前提）。 */
    fun startShizukuServer() {
        viewModelScope.launch {
            busy = true
            serverStatus = "正在启动 Shizuku 服务端…"
            val result = withContext(Dispatchers.IO) { serverManager.startServer() }
            busy = false
            serverStatus = when (result) {
                is ShizukuServerManager.StartResult.Success ->
                    "服务端已启动（${result.mode}）"
                is ShizukuServerManager.StartResult.Failed ->
                    "启动失败：${result.reason}"
            }
            message = serverStatus
            refreshActivation()
        }
    }

    /** 处理权限弹窗选择。 */
    fun handlePermissionChoice(choice: io.github.hemitcanj.zybedoo.shizuku.GrantChoice) {
        val req = pendingPermission ?: return
        pendingPermission = null
        permMonitor.clearPending()
        viewModelScope.launch {
            when (choice) {
                io.github.hemitcanj.zybedoo.shizuku.GrantChoice.ALWAYS,
                io.github.hemitcanj.zybedoo.shizuku.GrantChoice.ONCE -> {
                    val out = withContext(Dispatchers.IO) { grantUid(req.uid) }
                    if (out.contains("Permission denied") || out.contains("denied")) {
                        message = "授权写入失败（权限不足）：${out.take(100)}"
                    } else {
                        if (choice ==
                            io.github.hemitcanj.zybedoo.shizuku.GrantChoice.ONCE
                        ) {
                            synchronized(sessionGrantedUids) {
                                sessionGrantedUids.add(req.uid)
                            }
                        }
                        message = if (choice ==
                            io.github.hemitcanj.zybedoo.shizuku.GrantChoice.ALWAYS
                        ) {
                            "已始终允许 ${req.packageName} 使用 Shizuku"
                        } else {
                            "已允许 ${req.packageName}（关闭应用后自动收回）"
                        }
                    }
                }
                io.github.hemitcanj.zybedoo.shizuku.GrantChoice.DENY -> {
                    message = "已拒绝 ${req.packageName} 的 Shizuku 权限"
                }
            }
        }
    }

    /** 会话内（仅此一次）授予的 uid，关闭应用时收回。 */
    private val sessionGrantedUids = mutableListOf<Int>()

    /** 写入服务端权限存储（两处候选路径），返回 shell 输出供诊断。 */
    private fun grantUid(uid: Int): String = listOf(
        "/data/local/tmp/shizuku/shizuku.prop",
        "/data/misc/shizuku/shizuku.prop"
    ).joinToString(" ") { path ->
        try {
            adb.shell("echo 'uid.$uid=true' >> $path 2>&1 || echo 'denied:$path'")
                .output.trim()
        } catch (e: Exception) {
            "error:${e.message}"
        }
    }

    /** 配对按钮入口：先校准（假配对码记录坐标），再跳转并自动识别。 */
    fun startAutoPairFlow() {
        if (busy) return
        // 截图读取需要媒体权限（Android 13+ 为 READ_MEDIA_IMAGES）
        if (mediaPermissionGate?.invoke() == false) {
            message = "已请求截图（媒体）权限，请在系统弹窗中允许后再次点「配对」"
            return
        }
        calibrating = true
        pairFlowStep = "校准中：记录假配对码坐标…"
    }

    /** 由 MainActivity 注入：请求媒体权限，已授权返回 true。 */
    var mediaPermissionGate: (() -> Boolean)? = null

    fun cancelCalibration() {
        calibrating = false
        pairFlowStep = null
    }

    /** 校准完成（坐标已记录并持久化；坐标无效时沿用已存坐标）→ 跳转并自动扫描配对。 */
    fun onCalibrationRecorded(rect: android.graphics.Rect?) {
        if (rect != null && rect.width() > 0 && rect.height() > 0) {
            settings.pairRegion = rect
        }
        calibrating = false
        runPairFlow()
    }

    private fun runPairFlow() {
        viewModelScope.launch {
            try {
                WirelessDebugListener.clear()
                val ctx = getApplication<Application>()
                fun step(s: String) {
                    pairFlowStep = s
                    flowNotif.update(ctx, s)
                }
                step("正在跳转无线调试页面…")
                launchIntentUriInternal(IntentJump.WIRELESS_DEBUG_URI)
                delay(1200)
                step("检测到无线调试，自动扫描端口中…请打开「使用配对码配对设备」弹窗")

                // 双路自动扫描：mDNS 发现与通知提取，谁先到用谁
                val mdns = kotlinx.coroutines.flow.MutableStateFlow<PairingTarget?>(null)
                val scanner = PairingScanner(getApplication()) { list ->
                    mdns.value = list.firstOrNull()
                }
                scanner.start()
                val ep = try {
                    withTimeoutOrNull(45_000) {
                        kotlinx.coroutines.flow.merge(
                            mdns.mapNotNull { t ->
                                t?.let { DebugEndpoint(it.host, it.port) }
                            },
                            WirelessDebugListener.endpoint.mapNotNull { it }
                        ).first()
                    }
                } finally {
                    scanner.stop()
                }
                if (ep == null) {
                    pairFlowStep = null
                    flowNotif.cancel(ctx)
                    message = "45 秒内未扫描到配对端口。请打开配对码弹窗，或授予「通知读取」权限后重试"
                    return@launch
                }
                settings.host = ep.host
                settings.pairPort = ep.port.toString()
                portDetectedAt = System.currentTimeMillis()
                step("检测到无线调试 ${ep.display}，开始截屏监听…请截取配对码弹窗截图")

                val resolver = getApplication<Application>().contentResolver
                var shot: RecentScreenshot.Shot? = null
                val deadline = System.currentTimeMillis() + 30_000
                while (shot == null && System.currentTimeMillis() < deadline) {
                    shot = RecentScreenshot.latestWithinWindow(resolver, portDetectedAt)
                    if (shot == null) delay(1000)
                }
                if (shot == null) {
                    pairFlowStep = null
                    flowNotif.cancel(ctx)
                    message = "30 秒内未检测到截图，请截取配对码弹窗后重试（并确认已授予媒体权限）"
                    return@launch
                }

                step("截屏监听到截图，OCR 识别配对码中…")
                // 校准坐标为屏幕原始像素，按截图实际缩放比例换算
                val scaledRegion = settings.pairRegion?.let { r ->
                    android.graphics.Rect(
                        (r.left * shot.scaleX).toInt(),
                        (r.top * shot.scaleY).toInt(),
                        (r.right * shot.scaleX).toInt(),
                        (r.bottom * shot.scaleY).toInt()
                    )
                }
                val code = PairingOcr.extractCode(shot.bitmap, scaledRegion)
                shot.bitmap.recycle()
                if (code == null) {
                    pairFlowStep = null
                    flowNotif.cancel(ctx)
                    message = "未能从截图识别配对码，请重新截取弹窗截图"
                    return@launch
                }

                step("识别到配对码 $code，正在配对…")
                val result = withContext(Dispatchers.IO) {
                    adb.startServer()
                    adb.pair(ep.host, ep.port, code)
                }
                appendOutput(result.output)
                settings.pairCode = code
                val ok = result.output.contains("Successfully paired")
                if (ok) {
                    step("配对成功！点击「启动」完成激活")
                    flowNotif.update(ctx, "配对成功！点击「启动」完成激活", finished = true)
                    message = "配对成功（${ep.display}），请点击「启动」激活"
                } else {
                    pairFlowStep = null
                    flowNotif.cancel(ctx)
                    message = "配对结果: ${result.output.take(160).ifBlank { "无输出" }}"
                }
            } catch (e: Throwable) {
                pairFlowStep = null
                flowNotif.cancel(getApplication())
                message = "配对流程出错: ${e.message}"
            }
        }
    }

    /** 打开系统「通知读取权限」设置页。 */
    fun openNotificationAccess() {
        try {
            val intent = Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS")
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            getApplication<Application>().startActivity(intent)
        } catch (e: Exception) {
            message = "无法打开通知读取设置: ${e.message}"
        }
    }

    /** 启动按钮：用保存的主机/连接端口建立连接并激活。 */
    fun quickStart() {
        connect(settings.host, settings.connectPort)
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

    /** 静默跳转（配对流程内部使用，不覆盖 message）。 */
    private suspend fun launchIntentUriInternal(uri: String) {
        try {
            val intent = Intent.parseUri(uri, Intent.URI_INTENT_SCHEME)
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            getApplication<Application>().startActivity(intent)
        } catch (e: Exception) {
            withContext(Dispatchers.IO) { adb.startActivityUri(uri) }
        }
    }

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
