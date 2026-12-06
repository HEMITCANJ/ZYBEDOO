package io.github.hemitcanj.zybedoo.ui.screens

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.hemitcanj.zybedoo.mdns.PairingScanner
import io.github.hemitcanj.zybedoo.mdns.PairingTarget
import io.github.hemitcanj.zybedoo.shizuku.ShizukuEngine
import io.github.hemitcanj.zybedoo.ui.AppViewModel
import io.github.hemitcanj.zybedoo.ui.IntentJump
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
        color = MiuixTheme.colorScheme.primary.copy(alpha = 0.12f),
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

/** 激活查看状态卡（KernelSU 风格）：未激活 = 状态 1，已激活 = 状态 2。 */
@Composable
private fun ActivationStatusCard(viewModel: AppViewModel) {
    val active = viewModel.activationState == 2
    val containerColor = if (active) Color(0xFFDFFAE4) else Color(0xFFF8E2E2)
    val iconColor = if (active) Color(0xFF36D167) else Color(0xFFF72727)
    val textColor = Color(0xFF111111)

    Surface(
        color = containerColor,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
            Box(
                Modifier.fillMaxSize().offset(27.dp, 31.dp),
                contentAlignment = Alignment.BottomEnd
            ) {
                Icon(
                    if (active) Icons.Rounded.CheckCircleOutline else Icons.Rounded.Cancel,
                    null,
                    tint = iconColor,
                    modifier = Modifier.size(110.dp)
                )
            }
            Column(Modifier.fillMaxWidth().padding(16.dp, 14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        if (active) "已激活" else "未激活",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = textColor
                    )
                    Spacer(Modifier.width(8.dp))
                    if (viewModel.engineName != null) {
                        EngineBadge(viewModel.engineName!!)
                    }
                }
                Spacer(Modifier.height(1.dp))
                Text(
                    "状态 ${viewModel.activationState} · ${viewModel.engineName ?: "无引擎"}",
                    fontSize = 15.sp,
                    color = textColor
                )
                Text(
                    when {
                        viewModel.engineName == "ADB" ->
                            "${viewModel.devices.count { it.state == "device" }} 台设备已连接"
                        viewModel.engineName == ShizukuEngine.ENGINE_NAME ->
                            "Shizuku 服务可用，命令经 AdbApi 执行"
                        else -> "请选择下方任一方式激活"
                    },
                    fontSize = 13.sp,
                    color = textColor.copy(alpha = 0.7f)
                )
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

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        ActivationStatusCard(viewModel)

        // ---------- 激活方式一：通知配对（ADB） ----------
        SectionTitle(Icons.Outlined.Link, "激活方式一 · 通知配对")
        Card(Modifier.fillMaxWidth()) {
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
                    "自动扫描当前无线调试可用设备：打开「无线调试 → 使用配对码配对设备」弹窗即会被发现，" +
                        "选中设备后输入配对码即可完成激活。",
                    style = MiuixTheme.textStyles.footnote2,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    LinearProgressIndicator(Modifier.width(40.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "正在扫描 ${PairingScanner.SERVICE_TYPE} …",
                        style = MiuixTheme.textStyles.footnote2,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                    )
                }

                if (scanTargets.value.isEmpty()) {
                    Text(
                        "未发现配对设备。请在手机上打开「使用配对码配对设备」弹窗保持显示。",
                        style = MiuixTheme.textStyles.footnote2,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                    )
                } else {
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
                                        tint = Color(0xFF36D167)
                                    )
                                }
                            }
                        }
                    }
                }

                TextField(
                    value = pairCode,
                    onValueChange = { pairCode = it },
                    label = "配对码（6 位）",
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { viewModel.pair(host, pairPort, pairCode) },
                        enabled = !viewModel.busy,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("配对")
                    }
                    TextButton(
                        text = "通知配对",
                        onClick = { viewModel.startNotificationPairing(host, pairPort) },
                        enabled = !viewModel.busy,
                        modifier = Modifier.weight(1f)
                    )
                }

                TextButton(
                    text = if (manualOpen) "收起手动输入 ▲" else "手动输入主机 / 端口 ▼",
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
        Card(Modifier.fillMaxWidth()) {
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
                    "通过 Shizuku 获得 ADB 级权限，无需无线配对即可激活，命令经 AdbApi 通道执行。",
                    style = MiuixTheme.textStyles.footnote2,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                )
                InfoRow(
                    "Shizuku 状态",
                    when {
                        !viewModel.shizukuInstalled -> "未安装"
                        !viewModel.shizukuRunning -> "已安装，未运行"
                        viewModel.shizukuGranted -> "运行中，已授权"
                        else -> "运行中，未授权"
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
                Button(
                    onClick = { viewModel.requestShizukuPermission() },
                    enabled = !viewModel.busy,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("请求 Shizuku 授权激活")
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
                            viewModel.message = "未安装 Shizuku"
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
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                if (viewModel.devices.isEmpty()) {
                    Text(
                        "暂无设备。配对并连接成功后点击右上角刷新。",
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
                                Text(
                                    device.serial,
                                    style = MiuixTheme.textStyles.body2
                                )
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
            "提示：配对启动（ADB）使用应用内置 adb，无需 Root；Shizuku 启动（AdbApi）需要先安装 Shizuku。" +
                "配对码与端口位于「无线调试」页面的「使用配对码配对设备」弹窗中。",
            style = MiuixTheme.textStyles.footnote2,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary
        )
    }
}
