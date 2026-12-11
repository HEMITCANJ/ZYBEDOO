package io.github.hemitcanj.zybedoo.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import io.github.hemitcanj.zybedoo.mdns.PairingScanner
import io.github.hemitcanj.zybedoo.mdns.PairingTarget
import io.github.hemitcanj.zybedoo.notify.WirelessDebugListener
import io.github.hemitcanj.zybedoo.shizuku.PermissionDialog
import io.github.hemitcanj.zybedoo.shizuku.ShizukuEngine
import io.github.hemitcanj.zybedoo.ui.AppViewModel
import io.github.hemitcanj.zybedoo.ui.IntentJump
import io.github.hemitcanj.zybedoo.ui.calibration.CalibrationDialog

/** 激活查看状态卡（Material 风格，渐变背景）：未激活 = 1，已激活 = 2。 */
@Composable
private fun M3ActivationStatusCard(
    viewModel: AppViewModel,
    onPair: () -> Unit,
    onGuide: () -> Unit
) {
    val active = viewModel.activationState == 2
    val brush = if (active) {
        Brush.horizontalGradient(listOf(Color(0xFF2FBF71), Color(0xFF16A34A)))
    } else {
        Brush.horizontalGradient(listOf(Color(0xFFE46A5E), Color(0xFFC94438)))
    }
    val onGradient = Color.White

    Box(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(brush)
    ) {
        // 渐变光泽层
        Box(
            Modifier
                .matchParentSize()
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.14f),
                            Color.Transparent,
                            Color.White.copy(alpha = 0.06f)
                        ),
                        start = Offset(0f, 0f),
                        end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
                    )
                )
        )
        Column(Modifier.fillMaxWidth().padding(18.dp, 16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    if (active) Icons.Default.CheckCircle else Icons.Default.ErrorOutline,
                    contentDescription = null,
                    tint = onGradient,
                    modifier = Modifier.size(34.dp)
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    if (active) "已激活" else "未激活",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = onGradient
                )
                Spacer(Modifier.width(10.dp))
                if (viewModel.engineName != null) {
                    Surface(
                        color = Color.White.copy(alpha = 0.22f),
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(
                            viewModel.engineName!!,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = onGradient,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                        )
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
            Text(
                "状态 ${viewModel.activationState} · ${viewModel.engineName ?: "无引擎"}",
                style = MaterialTheme.typography.bodyMedium,
                color = onGradient.copy(alpha = 0.9f)
            )
            Text(
                when {
                    viewModel.engineName == "ADB" ->
                        "${viewModel.devices.count { it.state == "device" }} 台设备已连接"
                    viewModel.engineName == ShizukuEngine.ENGINE_NAME ->
                        "Shizuku 服务可用，命令经 AdbApi 执行"
                    else -> "点击「配对」自动完成配对，或点「启动指南」查看教程"
                },
                style = MaterialTheme.typography.bodySmall,
                color = onGradient.copy(alpha = 0.75f)
            )
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    onClick = onPair,
                    color = Color.White,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(Modifier.fillMaxWidth().padding(vertical = 11.dp), contentAlignment = Alignment.Center) {
                        Text(
                            "配对",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (active) Color(0xFF16A34A) else Color(0xFFC94438)
                        )
                    }
                }
                Surface(
                    onClick = { viewModel.quickStart() },
                    color = Color.White.copy(alpha = 0.22f),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(Modifier.fillMaxWidth().padding(vertical = 11.dp), contentAlignment = Alignment.Center) {
                        Text(
                            "启动",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = onGradient
                        )
                    }
                }
                Surface(
                    onClick = onGuide,
                    color = Color.White.copy(alpha = 0.22f),
                    shape = RoundedCornerShape(50)
                ) {
                    Box(Modifier.padding(horizontal = 14.dp, vertical = 11.dp)) {
                        Text(
                            "启动指南",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = onGradient
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConnectScreenMaterial(viewModel: AppViewModel) {
    var host by remember { mutableStateOf(viewModel.settings.host) }
    var pairPort by remember { mutableStateOf(viewModel.settings.pairPort) }
    var pairCode by remember { mutableStateOf(viewModel.settings.pairCode) }
    var connectPort by remember { mutableStateOf(viewModel.settings.connectPort) }
    var manualOpen by remember { mutableStateOf(false) }
    var selectedName by remember { mutableStateOf<String?>(null) }
    var guideOpen by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val scanTargets = remember { mutableStateOf<List<PairingTarget>>(emptyList()) }
    val scanner = remember {
        PairingScanner(context.applicationContext) { scanTargets.value = it }
    }
    DisposableEffect(Unit) {
        scanner.start()
        onDispose { scanner.stop() }
    }
    LaunchedEffect(Unit) { viewModel.refreshActivation() }

    val listening by WirelessDebugListener.listening.collectAsState()
    val endpoint by WirelessDebugListener.endpoint.collectAsState()

    val mediaPermission = if (Build.VERSION.SDK_INT >= 33) {
        Manifest.permission.READ_MEDIA_IMAGES
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }
    val permLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.startAutoPairFlow()
        } else {
            viewModel.message = "需要媒体读取权限才能自动识别截图中的配对码"
        }
    }
    val onPairClick = {
        val granted = ContextCompat.checkSelfPermission(context, mediaPermission) ==
            PackageManager.PERMISSION_GRANTED
        if (granted) viewModel.startAutoPairFlow() else permLauncher.launch(mediaPermission)
    }

    Box(Modifier.fillMaxSize()) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            M3ActivationStatusCard(
                viewModel,
                onPair = { onPairClick() },
                onGuide = { guideOpen = true }
            )

            // 流程进度
            viewModel.pairFlowStep?.let { step ->
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        Modifier.fillMaxWidth().padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LinearProgressIndicator(Modifier.width(36.dp))
                        Spacer(Modifier.width(10.dp))
                        Text(
                            step,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }

            // ---------- 激活方式一：配对码配对（ADB） ----------
            M3SectionTitle(Icons.Outlined.Link, "激活方式一 · 配对码配对（ADB）")
            Card(Modifier.fillMaxWidth()) {
                Column(
                    Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Link, null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "配对启动",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(Modifier.weight(1f))
                        M3EngineBadge("ADB")
                    }
                    Text(
                        "点击顶部「配对」：自动跳转无线调试页 → 自动扫描配对端口与本机 IP（mDNS + 通知双路）→ " +
                            "截取配对码弹窗截图（30 秒内自动 OCR）→ 自动完成配对。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Outlined.Notifications, null,
                            tint = if (listening) Color(0xFF16A34A)
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            when {
                                listening && endpoint != null ->
                                    "通知已监听 · ${endpoint!!.display}"
                                listening -> "通知已监听 · 等待无线调试通知…"
                                else -> "通知读取未授权"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.weight(1f))
                        if (!listening) {
                            TextButton(onClick = { viewModel.openNotificationAccess() }) {
                                Text("去授权")
                            }
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        LinearProgressIndicator(Modifier.width(40.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "自动扫描中 · 打开「使用配对码配对」弹窗即可被发现",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (scanTargets.value.isNotEmpty()) {
                        scanTargets.value.forEach { target ->
                            Surface(
                                onClick = {
                                    selectedName = target.serviceName
                                    host = target.host
                                    pairPort = target.port.toString()
                                },
                                color = if (selectedName == target.serviceName) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerHigh
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    Modifier.fillMaxWidth().padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Outlined.PhoneAndroid, null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Column {
                                        Text(target.serviceName, style = MaterialTheme.typography.bodyMedium)
                                        Text(
                                            target.display,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Spacer(Modifier.weight(1f))
                                    if (selectedName == target.serviceName) {
                                        Icon(
                                            Icons.Default.CheckCircle,
                                            "已选中",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }

                    TextButton(
                        onClick = { manualOpen = !manualOpen },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (manualOpen) "收起手动配对 ▲" else "手动配对（输入配对码）▼")
                    }
                    AnimatedVisibility(visible = manualOpen) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = host,
                                onValueChange = { host = it },
                                label = { Text("主机 IP（本机）") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = pairPort,
                                onValueChange = { pairPort = it },
                                label = { Text("配对端口") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = pairCode,
                                onValueChange = { pairCode = it },
                                label = { Text("配对码（6 位）") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Button(
                                onClick = { viewModel.pair(host, pairPort, pairCode) },
                                enabled = !viewModel.busy,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("输入配对码配对")
                            }
                        }
                    }

                    HorizontalDivider()
                    OutlinedTextField(
                        value = connectPort,
                        onValueChange = { connectPort = it },
                        label = { Text("连接端口（无线调试主页面）") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { viewModel.connect(host, connectPort) },
                            enabled = !viewModel.busy,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("连接")
                        }
                        OutlinedButton(
                            onClick = { viewModel.disconnectAll() },
                            enabled = !viewModel.busy,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("断开全部")
                        }
                    }
                    TextButton(
                        onClick = { viewModel.launchIntentUri(IntentJump.WIRELESS_DEBUG_URI) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("一键打开无线调试设置页")
                    }
                }
            }

            // ---------- 激活方式二：Shizuku 启动（AdbApi） ----------
            M3SectionTitle(Icons.Outlined.Security, "激活方式二 · Shizuku 启动")
            Card(Modifier.fillMaxWidth()) {
                Column(
                    Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Security, null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "Shizuku 启动",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(Modifier.weight(1f))
                        M3EngineBadge("AdbApi")
                    }
                    Text(
                        "直接发送 Shizuku API 授权申请（不依赖包名检测），适配 Shizuku 各类分支；" +
                            "激活后命令经 AdbApi 通道执行。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    M3InfoRow(
                        "Shizuku 状态",
                        when {
                            viewModel.shizukuGranted -> "运行中，已授权"
                            viewModel.shizukuRunning -> "运行中，未授权"
                            else -> "未检测到服务（可尝试直接申请）"
                        }
                    )
                    M3InfoRow(
                        "当前引擎",
                        if (viewModel.engineName == ShizukuEngine.ENGINE_NAME) {
                            "AdbApi（激活）"
                        } else {
                            "未激活"
                        }
                    )
                    viewModel.serverStatus?.let { status ->
                        Text(
                            status,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Button(
                        onClick = { viewModel.startShizukuServer() },
                        enabled = !viewModel.busy,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("启动 Shizuku 服务端（给其他应用授权）")
                    }
                    Button(
                        onClick = { viewModel.requestShizukuPermission() },
                        enabled = !viewModel.busy,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("直接发送 API 申请激活")
                    }
                    TextButton(
                        onClick = {
                            val intent = context.packageManager
                                .getLaunchIntentForPackage(ShizukuEngine.SHIZUKU_PACKAGE)
                            if (intent != null) {
                                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                context.startActivity(intent)
                            } else {
                                viewModel.message = "未找到 Shizuku 应用，请手动打开你安装的 Shizuku 分支"
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("打开 Shizuku")
                    }
                }
            }

            // ---------- 设备列表 ----------
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                M3SectionTitle(Icons.Outlined.Terminal, "设备列表")
                Spacer(Modifier.weight(1f))
                IconButton(onClick = {
                    viewModel.refreshDevices()
                    viewModel.refreshActivation()
                }) {
                    Icon(Icons.Outlined.Refresh, "刷新设备")
                }
            }
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    if (viewModel.devices.isEmpty()) {
                        Text(
                            "暂无设备。配对并启动成功后点击右上角刷新。",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        viewModel.devices.forEach { device ->
                            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                                Icon(
                                    Icons.Outlined.PhoneAndroid, null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(Modifier.width(8.dp))
                                Column {
                                    Text(device.serial, style = MaterialTheme.typography.bodyMedium)
                                    Text(
                                        buildString {
                                            append("状态: ${device.state}")
                                            if (device.model.isNotEmpty()) append(" · ${device.model}")
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Text(
                "提示：配对启动（ADB）使用应用内置 adb，无需 Root；Shizuku 启动（AdbApi）支持各类 Shizuku 分支。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // 校准弹窗（假配对码 114514）
        if (viewModel.calibrating) {
            CalibrationDialog(
                onRecorded = { rect -> viewModel.onCalibrationRecorded(rect) },
                onDismiss = { viewModel.cancelCalibration() }
            )
        }

        // 其他应用 Shizuku 权限请求弹窗
        viewModel.pendingPermission?.let { req ->
            PermissionDialog(
                packageName = req.packageName,
                onChoice = { choice -> viewModel.handlePermissionChoice(choice) }
            )
        }

        // 启动指南
        if (guideOpen) {
            ModalBottomSheet(onDismissRequest = { guideOpen = false }) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        "启动指南",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    M3GuideStep(
                        "1", "开启无线调试",
                        "设置 → 关于手机 → 连点版本号 7 次开启开发者选项 → 系统/更多设置 → 开发者选项 → 无线调试，打开开关。"
                    )
                    M3GuideStep(
                        "2", "点「配对」自动配对",
                        "点击顶部「配对」按钮：应用先弹出校准窗（与真弹窗同款样式、假配对码 114514，记录坐标后立即消失），" +
                            "随后自动跳转无线调试页，并自动扫描配对端口与本机 IP（mDNS + 通知双路）。请点开「使用配对码配对设备」弹窗。"
                    )
                    M3GuideStep(
                        "3", "截取配对码弹窗",
                        "读取到端口后 30 秒内，对配对码弹窗截一张图（截屏），应用自动 OCR 识别配对码并完成配对。" +
                            "首次使用需授予「媒体读取」权限。"
                    )
                    M3GuideStep(
                        "4", "点「启动」完成激活",
                        "配对成功后点击「启动」，应用连接无线调试主端口，状态变为「已激活（状态 2 · ADB）」。"
                    )
                    M3GuideStep(
                        "5", "Shizuku 分支（AdbApi）",
                        "安装任意 Shizuku 分支并启动服务后，点击「直接发送 API 申请激活」即可，无需配对。"
                    )
                    TextButton(
                        onClick = {
                            guideOpen = false
                            viewModel.openNotificationAccess()
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("授予「通知读取」权限（自动读取端口必需）")
                    }
                    Spacer(Modifier.padding(bottom = 24.dp))
                }
            }
        }
    }
}

@Composable
private fun M3GuideStep(index: String, title: String, body: String) {
    Row(verticalAlignment = Alignment.Top) {
        Surface(
            color = MaterialTheme.colorScheme.primaryContainer,
            shape = RoundedCornerShape(50)
        ) {
            Box(
                Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    index,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }
        Spacer(Modifier.width(10.dp))
        Column {
            Text(
                title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                body,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
