package io.github.hemitcanj.zybedoo.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import io.github.hemitcanj.zybedoo.data.AppInfo
import io.github.hemitcanj.zybedoo.ui.AppViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppsScreenMaterial(viewModel: AppViewModel) {
    var query by remember { mutableStateOf("") }
    var selected by remember { mutableStateOf<AppInfo?>(null) }
    var showSheet by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { viewModel.loadApps() }

    val filtered = remember(query, viewModel.apps) {
        viewModel.apps.filter {
            it.label.contains(query, ignoreCase = true) ||
                it.packageName.contains(query, ignoreCase = true)
        }
    }

    Column(Modifier.fillMaxSize()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                label = { Text("搜索应用 / 包名") },
                leadingIcon = { Icon(Icons.Outlined.Search, null) },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = { viewModel.loadApps() }) {
                Icon(Icons.Outlined.Refresh, "刷新应用列表")
            }
        }

        if (viewModel.busy && viewModel.apps.isEmpty()) {
            LinearProgressIndicator(Modifier.fillMaxWidth())
        }

        if (filtered.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    if (viewModel.apps.isEmpty()) "加载中…" else "无匹配应用",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(Modifier.fillMaxSize()) {
                items(filtered, key = { it.packageName }) { app ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                selected = app
                                showSheet = true
                            }
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                    ) {
                        val iconBitmap = remember(app) {
                            app.icon?.toBitmap()?.asImageBitmap()
                        }
                        if (iconBitmap != null) {
                            Image(
                                bitmap = iconBitmap,
                                contentDescription = null,
                                modifier = Modifier.size(40.dp)
                            )
                        } else {
                            Icon(
                                Icons.Outlined.Apps, null,
                                modifier = Modifier.size(40.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(app.label, style = MaterialTheme.typography.bodyLarge)
                            Text(
                                "${app.packageName} · v${app.versionName}" +
                                    if (app.isSystem) " · 系统" else "",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }

    if (showSheet) {
        val app = selected
        if (app != null) {
            ModalBottomSheet(onDismissRequest = { showSheet = false }) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(app.label, style = MaterialTheme.typography.titleMedium)
                    M3InfoRow("包名", app.packageName)
                    M3InfoRow("版本", app.versionName)
                    M3InfoRow("类型", if (app.isSystem) "系统应用" else "用户应用")

                    HorizontalDivider(Modifier.padding(vertical = 4.dp))

                    Button(
                        onClick = {
                            viewModel.launchApp(app.packageName)
                            showSheet = false
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Outlined.PlayArrow, null)
                        Spacer(Modifier.width(8.dp))
                        Text("启动应用")
                    }
                    Button(
                        onClick = {
                            viewModel.forceStop(app.packageName)
                            showSheet = false
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Outlined.Stop, null)
                        Spacer(Modifier.width(8.dp))
                        Text("强制停止 (ADB)")
                    }
                    TextButton(
                        onClick = {
                            viewModel.uninstallApp(app.packageName)
                            showSheet = false
                        },
                        enabled = !app.isSystem,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("卸载 (ADB)")
                    }
                    Spacer(Modifier.padding(bottom = 16.dp))
                }
            }
        }
    }
}
