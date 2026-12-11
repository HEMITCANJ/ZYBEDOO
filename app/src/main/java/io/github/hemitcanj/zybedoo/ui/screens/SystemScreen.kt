package io.github.hemitcanj.zybedoo.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.hemitcanj.zybedoo.ui.AppViewModel
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun SystemScreen(viewModel: AppViewModel) {
    LaunchedEffect(Unit) { viewModel.refreshSystem() }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            SectionTitle(Icons.Outlined.Info, "系统信息")
            Spacer(Modifier.weight(1f))
            IconButton(onClick = { viewModel.refreshSystem() }) {
                Icon(Icons.Outlined.Refresh, "刷新")
            }
        }

        Card(Modifier.fillMaxWidth().liquidGlassBorder()) {
            Column(Modifier.padding(16.dp)) {
                if (viewModel.systemRows.isEmpty()) {
                    Text(
                        "加载中…",
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                    )
                } else {
                    viewModel.systemRows.forEach { (label, value) ->
                        InfoRow(label, value)
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))
        Text(
            "信息来自系统 Build / ActivityManager / StatFs，实时读取，无需 ADB 连接。",
            style = MiuixTheme.textStyles.footnote2,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary
        )
    }
}
