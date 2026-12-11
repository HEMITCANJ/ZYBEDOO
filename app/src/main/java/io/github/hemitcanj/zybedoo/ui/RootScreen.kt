package io.github.hemitcanj.zybedoo.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Link
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import io.github.hemitcanj.zybedoo.ui.screens.AppsScreen
import io.github.hemitcanj.zybedoo.ui.screens.ConnectScreen
import io.github.hemitcanj.zybedoo.ui.screens.LocalGlassMode
import io.github.hemitcanj.zybedoo.ui.screens.SystemScreen
import io.github.hemitcanj.zybedoo.ui.screens.ToolsScreen
import top.yukonga.miuix.kmp.basic.NavigationBar
import top.yukonga.miuix.kmp.basic.NavigationBarItem
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SnackbarHost
import top.yukonga.miuix.kmp.basic.SnackbarHostState

internal data class TabItem(val icon: ImageVector, val label: String)

internal val tabs = listOf(
    TabItem(Icons.Outlined.Link, "连接"),
    TabItem(Icons.Outlined.Apps, "应用"),
    TabItem(Icons.Outlined.Info, "系统"),
    TabItem(Icons.Outlined.Build, "工具")
)

/** 顶层界面：按界面风格切换 Miuix / 液态玻璃 / Material 三套实现。 */
@Composable
fun RootScreen(viewModel: AppViewModel) {
    if (viewModel.uiMode == UiMode.MATERIAL) {
        RootScreenMaterial(viewModel)
    } else {
        val glass = viewModel.uiMode == UiMode.GLASS
        CompositionLocalProvider(LocalGlassMode provides glass) {
            RootScreenMiuix(viewModel, glass)
        }
    }
}

@Composable
private fun RootScreenMiuix(viewModel: AppViewModel, glass: Boolean = false) {
    var tab by remember { mutableStateOf(0) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(viewModel.message) {
        val msg = viewModel.message ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearMessage()
    }

    Scaffold(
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
        Box(
            Modifier
                .padding(padding)
                .then(
                    // 液态玻璃分支：整屏叠加一层淡蓝玻璃渐变底
                    if (glass) Modifier.background(
                        Brush.verticalGradient(
                            listOf(Color(0xFFF3F7FC), Color(0xFFE8EFF8))
                        )
                    ) else Modifier
                )
        ) {
            when (tab) {
                0 -> ConnectScreen(viewModel)
                1 -> AppsScreen(viewModel)
                2 -> SystemScreen(viewModel)
                3 -> ToolsScreen(viewModel)
            }
        }
    }
}
