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
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.hemitcanj.zybedoo.ui.AppViewModel
import io.github.hemitcanj.zybedoo.ui.IntentJump

@Composable
fun ConnectScreen(viewModel: AppViewModel) {
    var host by remember { mutableStateOf(viewModel.settings.host) }
    var pairPort by remember { mutableStateOf(viewModel.settings.pairPort) }
    var pairCode by remember { mutableStateOf(viewModel.settings.pairCode) }
    var connectPort by remember { mutableStateOf(viewModel.settings.connectPort) }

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
                OutlinedTextField(
                    host, { host = it },
                    label = { Text("主机 IP（本机）") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    pairPort, { pairPort = it },
                    label = { Text("配对端口") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    pairCode, { pairCode = it },
                    label = { Text("配对码（6 位）") },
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

        SectionTitle(Icons.Outlined.Wifi, "ADB 连接")
        Card(Modifier.fillMaxWidth()) {
            Column(
                Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    connectPort, { connectPort = it },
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
                OutlinedButton(
                    onClick = { viewModel.launchIntentUri(IntentJump.WIRELESS_DEBUG_URI) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.AutoMirrored.Filled.Launch, null)
                    Spacer(Modifier.width(8.dp))
                    Text("一键打开无线调试设置页")
                }
            }
        }

        Row(Modifier.fillMaxWidth(), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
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
                                Text(
                                    device.serial,
                                    style = MaterialTheme.typography.bodyMedium
                                )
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

        Spacer(Modifier.height(8.dp))
        Text(
            "提示：无需 Shizuku / Root，应用内置 adb 可直接完成配对与连接。" +
                "配对码与端口位于「无线调试」页面的「使用配对码配对设备」弹窗中。",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
