package io.github.hemitcanj.zybedoo.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Launch
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import io.github.hemitcanj.zybedoo.ui.AppViewModel
import io.github.hemitcanj.zybedoo.ui.IntentJump
import io.github.hemitcanj.zybedoo.ui.pair.PairingNotifier
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun ConnectScreen(viewModel: AppViewModel) {
    var host by remember { mutableStateOf(viewModel.settings.host) }
    var pairPort by remember { mutableStateOf(viewModel.settings.pairPort) }
    var pairCode by remember { mutableStateOf(viewModel.settings.pairCode) }
    var connectPort by remember { mutableStateOf(viewModel.settings.connectPort) }
    val context = LocalContext.current

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        SectionTitle(Icons.Outlined.Link, "无线调试配对")
        Card(Modifier.fillMaxWidth()) {
            Column(
                Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TextField(
                    host, { host = it },
                    label = "主机 IP（本机）",
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                TextField(
                    pairPort, { pairPort = it },
                    label = "配对端口",
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                TextField(
                    pairCode, { pairCode = it },
                    label = "配对码（6 位）",
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = { viewModel.pair(host, pairPort, pairCode) },
                    enabled = !viewModel.busy,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("配对")
                }
            }
        }

        SectionTitle(Icons.Outlined.Notifications, "通知配对")
        Card(Modifier.fillMaxWidth()) {
            Column(
                Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    "发送一条常驻通知，在通知栏直接回复「配对端口 配对码」即可完成配对，" +
                        "无需切回应用。例如：37853 123456；也可带主机：192.168.1.5:37853 123456。",
                    style = MiuixTheme.textStyles.footnote2,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                )
                Button(
                    onClick = { PairingNotifier.showPairingNotification(context) },
                    enabled = !viewModel.busy,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Outlined.Notifications, null)
                    Spacer(Modifier.width(8.dp))
                    Text("发送配对通知")
                }
            }
        }

        SectionTitle(Icons.Outlined.Wifi, "ADB 连接")
        Card(Modifier.fillMaxWidth()) {
            Column(
                Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TextField(
                    connectPort, { connectPort = it },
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

        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SectionTitle(Icons.Outlined.Terminal, "设备列表")
            Spacer(Modifier.weight(1f))
            IconButton(onClick = { viewModel.refreshDevices() }) {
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
            "提示：无需 Shizuku / Root，应用内置 adb 可直接完成配对与连接。" +
                "配对码与端口位于「无线调试」页面的「使用配对码配对设备」弹窗中。",
            style = MiuixTheme.textStyles.footnote2,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary
        )
    }
}
