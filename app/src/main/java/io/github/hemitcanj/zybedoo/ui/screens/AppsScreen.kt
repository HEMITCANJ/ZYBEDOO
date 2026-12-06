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
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Stop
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
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.LinearProgressIndicator
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.overlay.OverlayBottomSheet
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun AppsScreen(viewModel: AppViewModel) {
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
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            TextField(
                value = query,
                onValueChange = { query = it },
                label = "搜索应用 / 包名",
                useLabelAsPlaceholder = true,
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
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary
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
                            Text(app.label, style = MiuixTheme.textStyles.body1)
                            Text(
                                "${app.packageName} · v${app.versionName}" +
                                    if (app.isSystem) " · 系统" else "",
                                style = MiuixTheme.textStyles.footnote2,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                            )
                        }
                    }
                }
            }
        }
    }

    OverlayBottomSheet(
        show = showSheet,
        title = selected?.label,
        onDismissRequest = { showSheet = false }
    ) {
        val app = selected ?: return@OverlayBottomSheet
        Column(
            Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            InfoRow("包名", app.packageName)
            InfoRow("版本", app.versionName)
            InfoRow("类型", if (app.isSystem) "系统应用" else "用户应用")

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
                text = "卸载 (ADB)",
                enabled = !app.isSystem,
                onClick = {
                    viewModel.uninstallApp(app.packageName)
                    showSheet = false
                },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
