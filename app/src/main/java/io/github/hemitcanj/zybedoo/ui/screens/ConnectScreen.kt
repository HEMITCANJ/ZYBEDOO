package io.github.hemitcanj.zybedoo.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Launch
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircleOutline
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import io.github.hemitcanj.zybedoo.mdns.PairingScanner
import io.github.hemitcanj.zybedoo.mdns.PairingTarget
import io.github.hemitcanj.zybedoo.notify.WirelessDebugListener
import io.github.hemitcanj.zybedoo.shizuku.PermissionDialog
import io.github.hemitcanj.zybedoo.shizuku.ShizukuEngine
import io.github.hemitcanj.zybedoo.ui.AppViewModel
import io.github.hemitcanj.zybedoo.ui.IntentJump
import io.github.hemitcanj.zybedoo.ui.calibration.CalibrationDialog
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.LinearProgressIndicator
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** 引擎名徽标：配对启动 = "ADB"，Shizuku 启动 = "AdbApi"。 */
@Composable
fun EngineBadge(name: String) {
    Surface(
        color = MiuixTheme.colorScheme.primary.copy(alpha = 0.14f),
        shape = RoundedCornerShape(50)
    ) {
        Text(
            name,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = MiuixTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
        )
    }
}

/** 激活查看状态卡（KernelSU 风格，渐变背景）：未激活 = 1，已激活 = 2。 */
@Composable
private fun ActivationStatusCard(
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

    // 液态玻璃分支才叠玻璃高光边框；原版 Miuix 保持干净
    val glassRim = if (LocalGlassMode.current) {
        Modifier.border(
            width = 10.dp,
            brush = Brush.linearGradient(
                listOf(
                    Color.White.copy(alpha = 0.70f),
                    Color.White.copy(alpha = 0.18f),
                    Color.White.copy(alpha = 0.50f),
                    Color.White.copy(alpha = 0.12f),
                    Color.White.copy(alpha = 0.60f)
                )
            ),
            shape = RoundedCornerShape(20.dp)
        )
    } else {
        Modifier
    }

    Box(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(brush)
            .then(glassRim)
    ) {
        // 渐变光泽层（miuix 卡片微光效果）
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
                        start = androidx.compose.ui.geometry.Offset(0f, 0f),
                        end = androidx.compose.ui.geometry.Offset(
                            Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY
                        )
                    )
                )
        )
        // 水印图标置于右上，避免与底部按钮行重叠
        Box(
            Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopEnd
        ) {
            Icon(
                if (active) Icons.Rounded.CheckCircleOutline else Icons.Rounded.Cancel,
                null,
                tint = Color.White.copy(alpha = 0.16f),
                modifier = Modifier.padding(top = 12.dp, end = 20.dp).size(84.dp)
            )
        }
        Column(Modifier.fillMaxWidth().padding(18.dp, 16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    if (active) "已激活" else "未激活",
                    fontSize = 26.sp,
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
                            fontSize = 12.sp,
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
                fontSize = 14.sp,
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
                fontSize = 12.sp,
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
                            fontSize = 15.sp,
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
                            fontSize = 15.sp,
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
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = onGradient
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ConnectScreen(viewModel: AppViewModel) {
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
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // 状态卡：配对 / 启动 / 启动指南
            ActivationStatusCard(
                viewModel,
                onPair = { onPairClick() },
                onGuide = { guideOpen = true }
            )

            // 流程进度
            viewModel.pairFlowStep?.let { step ->
                Surface(
                    color = MiuixTheme.colorScheme.primary.copy(alpha = 0.1f),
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
                            style = MiuixTheme.textStyles.body2,
                            color = MiuixTheme.colorScheme.primary
                        )
                    }
                }
            }

            // ---------- 激活方式一：配对码配对（ADB） ----------
            SectionTitle(Icons.Outlined.Link, "激活方式一 · 配对码配对（ADB）")
            Card(Modifier.fillMaxWidth().liquidGlassBorder()) {
                Column(
                    Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Link, null, tint = MiuixTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "配对启动",
                            style = MiuixTheme.textStyles.subtitle,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(Modifier.weight(1f))
                        EngineBadge("ADB")
                    }
                    Text(
                        "点击顶部「配对」：自动跳转无线调试页 → 自动扫描配对端口与本机 IP（mDNS + 通知双路）→ " +
                            "截取配对码弹窗截图（30 秒内自动 OCR）→ 自动完成配对。",
                        style = MiuixTheme.textStyles.footnote2,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                    )

                    // 通知监听状态
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Outlined.Notifications, null,
                            tint = if (listening) Color(0xFF16A34A)
                            else MiuixTheme.colorScheme.onSurfaceVariantSummary,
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
                            style = MiuixTheme.textStyles.footnote2,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                        )
                        Spacer(Modifier.weight(1f))
                        if (!listening) {
                            TextButton(
                                text = "去授权",
                                onClick = { viewModel.openNotificationAccess() }
                            )
                        }
                    }

                    // mDNS 扫描（辅助发现）
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        LinearProgressIndicator(Modifier.width(40.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "自动扫描中 · 打开「使用配对码配对」弹窗即可被发现",
                            style = MiuixTheme.textStyles.footnote2,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary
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
                                    MiuixTheme.colorScheme.primary.copy(alpha = 0.1f)
                                } else {
                                    MiuixTheme.colorScheme.surfaceContainer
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
                                        tint = MiuixTheme.colorScheme.primary
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Column {
                                        Text(target.serviceName, style = MiuixTheme.textStyles.body2)
                                        Text(
                                            target.display,
                                            style = MiuixTheme.textStyles.footnote2,
                                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                                        )
                                    }
                                    Spacer(Modifier.weight(1f))
                                    if (selectedName == target.serviceName) {
                                        Icon(
                                            Icons.Rounded.CheckCircleOutline,
                                            "已选中",
                                            tint = Color(0xFF16A34A)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    TextButton(
                        text = if (manualOpen) "收起手动配对 ▲" else "手动配对（输入配对码）▼",
                        onClick = { manualOpen = !manualOpen },
                        modifier = Modifier.fillMaxWidth()
                    )
                    AnimatedVisibility(visible = manualOpen) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextField(
                                value = host,
                                onValueChange = { host = it },
                                label = "主机 IP（本机）",
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            TextField(
                                value = pairPort,
                                onValueChange = { pairPort = it },
                                label = "配对端口",
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            TextField(
                                value = pairCode,
                                onValueChange = { pairCode = it },
                                label = "配对码（6 位）",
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
                    TextField(
                        value = connectPort,
                        onValueChange = { connectPort = it },
                        label = "连接端口（无线调试主页面）",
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
                        TextButton(
                            text = "断开全部",
                            onClick = { viewModel.disconnectAll() },
                            enabled = !viewModel.busy,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    TextButton(
                        text = "一键打开无线调试设置页",
                        onClick = { viewModel.launchIntentUri(IntentJump.WIRELESS_DEBUG_URI) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // ---------- 激活方式二：Shizuku 启动（AdbApi） ----------
            SectionTitle(Icons.Outlined.Security, "激活方式二 · Shizuku 启动")
            Card(Modifier.fillMaxWidth().liquidGlassBorder()) {
                Column(
                    Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Security, null, tint = MiuixTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "Shizuku 启动",
                            style = MiuixTheme.textStyles.subtitle,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(Modifier.weight(1f))
                        EngineBadge("AdbApi")
                    }
                    Text(
                        "直接发送 Shizuku API 授权申请（不依赖包名检测），适配 Shizuku 各类分支；" +
                            "激活后命令经 AdbApi 通道执行。",
                        style = MiuixTheme.textStyles.footnote2,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                    )
                    InfoRow(
                        "Shizuku 状态",
                        when {
                            viewModel.shizukuGranted -> "运行中，已授权"
                            viewModel.shizukuRunning -> "运行中，未授权"
                            else -> "未检测到服务（可尝试直接申请）"
                        }
                    )
                    InfoRow(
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
                            style = MiuixTheme.textStyles.footnote2,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary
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
                        text = "打开 Shizuku",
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
                    )
                }
            }

            // ---------- 设备列表 ----------
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                SectionTitle(Icons.Outlined.Terminal, "设备列表")
                Spacer(Modifier.weight(1f))
                IconButton(onClick = {
                    viewModel.refreshDevices()
                    viewModel.refreshActivation()
                }) {
                    Icon(Icons.Outlined.Refresh, "刷新设备")
                }
            }
            Card(Modifier.fillMaxWidth().liquidGlassBorder()) {
                Column(Modifier.padding(16.dp)) {
                    if (viewModel.devices.isEmpty()) {
                        Text(
                            "暂无设备。配对并启动成功后点击右上角刷新。",
                            style = MiuixTheme.textStyles.footnote2,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                        )
                    } else {
                        viewModel.devices.forEach { device ->
                            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                                Icon(
                                    Icons.Outlined.PhoneAndroid, null,
                                    tint = MiuixTheme.colorScheme.primary
                                )
                                Spacer(Modifier.width(8.dp))
                                Column {
                                    Text(device.serial, style = MiuixTheme.textStyles.body2)
                                    Text(
                                        buildString {
                                            append("状态: ${device.state}")
                                            if (device.model.isNotEmpty()) append(" · ${device.model}")
                                        },
                                        style = MiuixTheme.textStyles.footnote2,
                                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
            Text(
                "提示：配对启动（ADB）使用应用内置 adb，无需 Root；Shizuku 启动（AdbApi）支持各类 Shizuku 分支。",
                style = MiuixTheme.textStyles.footnote2,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary
            )
        }

        // 校准弹窗（假配对码 114514，记录坐标后立即退出）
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

        // 启动指南（自绘底部弹层，避免 OverlayBottomSheet 兼容性闪退）
        if (guideOpen) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.45f))
                    .clickable { guideOpen = false },
                contentAlignment = Alignment.BottomCenter
            ) {
                Surface(
                    shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                    color = MiuixTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier
                        .fillMaxWidth()
                        .pointerInput(Unit) { detectTapGestures { } }
                ) {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .heightIn(max = 560.dp)
                            .verticalScroll(rememberScrollState())
                            .padding(bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "启动指南",
                                style = MiuixTheme.textStyles.subtitle,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 18.sp
                            )
                            Spacer(Modifier.weight(1f))
                            TextButton(text = "关闭", onClick = { guideOpen = false })
                        }
                        GuideContent(onGrantListener = {
                            guideOpen = false
                            viewModel.openNotificationAccess()
                        })
                    }
                }
            }
        }
    }
}

/** 启动指南内容：怎么配对 → 怎么启动。 */
@Composable
private fun GuideContent(onGrantListener: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        GuideStep(
            "1", "开启无线调试",
            "设置 → 关于手机 → 连点版本号 7 次开启开发者选项 → 系统/更多设置 → 开发者选项 → 无线调试，打开开关。"
        )
        GuideStep(
            "2", "点「配对」自动配对",
            "点击顶部「配对」按钮：应用先弹出校准窗（与真弹窗同款样式、假配对码 114514，记录坐标后立即消失），" +
                "随后自动跳转无线调试页，并自动扫描配对端口与本机 IP（mDNS + 通知双路）。请点开「使用配对码配对设备」弹窗。"
        )
        GuideStep(
            "3", "截取配对码弹窗",
            "读取到端口后 30 秒内，对配对码弹窗截一张图（截屏），应用自动 OCR 识别配对码并完成配对。" +
                "首次使用需授予「媒体读取」权限。"
        )
        GuideStep(
            "4", "点「启动」完成激活",
            "配对成功后点击「启动」，应用连接无线调试主端口，状态变为「已激活（状态 2 · ADB）」。"
        )
        GuideStep(
            "5", "Shizuku 分支（AdbApi）",
            "安装任意 Shizuku 分支并启动服务后，点击「直接发送 API 申请激活」即可，无需配对。"
        )
        TextButton(
            text = "授予「通知读取」权限（自动读取端口必需）",
            onClick = onGrantListener,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun GuideStep(index: String, title: String, body: String) {
    Row(verticalAlignment = Alignment.Top) {
        Surface(
            color = MiuixTheme.colorScheme.primary.copy(alpha = 0.14f),
            shape = RoundedCornerShape(50)
        ) {
            Box(
                Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    index,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = MiuixTheme.colorScheme.primary
                )
            }
        }
        Spacer(Modifier.width(10.dp))
        Column {
            Text(
                title,
                style = MiuixTheme.textStyles.body1,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                body,
                style = MiuixTheme.textStyles.footnote2,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary
            )
        }
    }
}
