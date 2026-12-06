package io.github.hemitcanj.zybedoo.ui.screens

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Launch
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.contentColorFor
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.hemitcanj.zybedoo.mdns.PairingScanner
import io.github.hemitcanj.zybedoo.mdns.PairingTarget
import io.github.hemitcanj.zybedoo.shizuku.ShizukuEngine
import io.github.hemitcanj.zybedoo.ui.AppViewModel
import io.github.hemitcanj.zybedoo.ui.IntentJump

/** 激活查看状态卡（Material 风格）：未激活 = 状态 1，已激活 = 状态 2。 */
@Composable
private fun M3ActivationStatusCard(viewModel: AppViewModel) {
    val active = viewModel.activationState == 2
    val containerColor =
        if (active) MaterialTheme.colorScheme.secondaryContainer
        else MaterialTheme.colorScheme.errorContainer
    val contentColor = MaterialTheme.colorScheme.contentColorFor(containerColor)

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = containerColor,
        contentColor = contentColor,
        shape = MaterialTheme.shapes.large
    ) {
        Row(
            Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                if (active) Icons.Default.CheckCircle else Icons.Default.ErrorOutline,
                contentDescription = null,
                modifier = Modifier.size(48.dp)
            )
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        if (active) "已激活" else "未激活",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.width(8.dp))
                    if (viewModel.engineName != null) {
                        M3EngineBadge(viewModel.engineName!!)
                    }
                }
                Text(
                    "状态 ${viewModel.activationState} · ${viewModel.engineName ?: "无引擎"}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = contentColor.copy(alpha = 0.8f)
                )
                Text(
                    when {
                        viewModel.engineName == "ADB" ->
                            "${viewModel.devices.count { it.state == "device" }} 台设备已连接"
                        viewModel.engineName == ShizukuEngine.ENGINE_NAME ->
                            "Shizuku 服务可用，命令经 AdbApi 执行"
                        else -> "请选择下方任一方式激活"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = contentColor.copy(alpha = 0.7f)
                )
            }
        }
    }
}

@Composable
fun ConnectScreenMaterial(viewModel: AppViewModel) {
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
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        M3ActivationStatusCard(viewModel)

        // ---------- 激活方式一：通知配对（ADB） ----------
        M3SectionTitle(Icons.Outlined.Link, "激活方式一 · 通知配对")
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
                    "自动扫描当前无线调试可用设备：打开「无线调试 → 使用配对码配对设备」弹窗即会被发现，" +
                        "选中设备后输入配对码即可完成激活。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    LinearProgressIndicator(Modifier.width(40.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "正在扫描 ${PairingScanner.SERVICE_TYPE} …",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (scanTargets.value.isEmpty()) {
                    Text(
                        "未发现配对设备。请在手机上打开「使用配对码配对设备」弹窗保持显示。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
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

                OutlinedTextField(
                    value = pairCode,
                    onValueChange = { pairCode = it },
                    label = { Text("配对码（6 位）") },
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
                    FilledTonalButton(
                        onClick = { viewModel.startNotificationPairing(host, pairPort) },
                        enabled = !viewModel.busy,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("通知配对")
                    }
                }

                TextButton(
                    onClick = { manualOpen = !manualOpen },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (manualOpen) "收起手动输入 ▲" else "手动输入主机 / 端口 ▼")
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
                    "通过 Shizuku 获得 ADB 级权限，无需无线配对即可激活，命令经 AdbApi 通道执行。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                M3InfoRow(
                    "Shizuku 状态",
                    when {
                        !viewModel.shizukuInstalled -> "未安装"
                        !viewModel.shizukuRunning -> "已安装，未运行"
                        viewModel.shizukuGranted -> "运行中，已授权"
                        else -> "运行中，未授权"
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
                Button(
                    onClick = { viewModel.requestShizukuPermission() },
                    enabled = !viewModel.busy,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("请求 Shizuku 授权激活")
                }
                TextButton(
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
                        "暂无设备。配对并连接成功后点击右上角刷新。",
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
            "提示：配对启动（ADB）使用应用内置 adb，无需 Root；Shizuku 启动（AdbApi）需要先安装 Shizuku。" +
                "配对码与端口位于「无线调试」页面的「使用配对码配对设备」弹窗中。",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
