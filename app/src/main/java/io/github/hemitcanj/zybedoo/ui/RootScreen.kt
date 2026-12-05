package io.github.hemitcanj.zybedoo.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Link
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import io.github.hemitcanj.zybedoo.ui.screens.AppsScreen
import io.github.hemitcanj.zybedoo.ui.screens.ConnectScreen
import io.github.hemitcanj.zybedoo.ui.screens.SystemScreen
import io.github.hemitcanj.zybedoo.ui.screens.ToolsScreen
import top.yukonga.miuix.kmp.basic.NavigationBar
import top.yukonga.miuix.kmp.basic.NavigationBarItem
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SmallTopAppBar
import top.yukonga.miuix.kmp.basic.SnackbarHost
import top.yukonga.miuix.kmp.basic.SnackbarHostState

private data class TabItem(val icon: ImageVector, val label: String)

private val tabs = listOf(
    TabItem(Icons.Outlined.Link, "连接"),
    TabItem(Icons.Outlined.Apps, "应用管理"),
    TabItem(Icons.Outlined.Info, "系统信息"),
    TabItem(Icons.Outlined.Build, "工具")
)

@Composable
fun RootScreen(viewModel: AppViewModel) {
    var tab by remember { mutableStateOf(0) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(viewModel.message) {
        val msg = viewModel.message ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearMessage()
    }

    Scaffold(
        topBar = { SmallTopAppBar(title = tabs[tab].label) },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            NavigationBar {
                tabs.forEachIndexed { index, item ->
                    NavigationBarItem(
                        selected = tab == index,
                        onClick = { tab = index },
                        icon = item.icon,
                        label = item.label
                    )
                }
            }
        }
    ) { padding ->
        Box(Modifier.padding(padding)) {
            when (tab) {
                0 -> ConnectScreen(viewModel)
                1 -> AppsScreen(viewModel)
                2 -> SystemScreen(viewModel)
                3 -> ToolsScreen(viewModel)
            }
        }
    }
}
