package io.github.hemitcanj.zybedoo.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import io.github.hemitcanj.zybedoo.ui.screens.AppsScreenMaterial
import io.github.hemitcanj.zybedoo.ui.screens.ConnectScreenMaterial
import io.github.hemitcanj.zybedoo.ui.screens.SystemScreenMaterial
import io.github.hemitcanj.zybedoo.ui.screens.ToolsScreenMaterial

/** Material 风格顶层界面（对应 KernelSU Style UI Kit 的 Material 套件）。 */
@Composable
fun RootScreenMaterial(viewModel: AppViewModel) {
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
                        icon = { Icon(item.icon, contentDescription = item.label) },
                        label = { Text(item.label) }
                    )
                }
            }
        }
    ) { padding ->
        Box(Modifier.padding(padding)) {
            when (tab) {
                0 -> ConnectScreenMaterial(viewModel)
                1 -> AppsScreenMaterial(viewModel)
                2 -> SystemScreenMaterial(viewModel)
                3 -> ToolsScreenMaterial(viewModel)
            }
        }
    }
}
