package io.github.hemitcanj.zybedoo.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Launch
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import io.github.hemitcanj.zybedoo.ui.AppViewModel
import io.github.hemitcanj.zybedoo.ui.IntentJump
import io.github.hemitcanj.zybedoo.ui.UiMode
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun ToolsScreen(viewModel: AppViewModel) {
    var pkg by remember { mutableStateOf("com.android.settings") }
    var fragment by remember {
        mutableStateOf("com.android.settings.development.WirelessDebuggingFragment")
    }
    var rawUri by remember { mutableStateOf("") }
    var shellCmd by remember { mutableStateOf("getprop ro.build.version.release") }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        SectionTitle(Icons.Outlined.Palette, "界面风格")
        Card(Modifier.fillMaxWidth().liquidGlassBorder()) {
            Column(
                Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    "三套风格内置：Miuix（HyperOS 卡片）、Miuix 液态玻璃（玻璃质感分支）、Material You（M3 动态取色）。",
                    style = MiuixTheme.textStyles.footnote2,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { viewModel.switchUiMode(UiMode.MIUIX) },
                        enabled = viewModel.uiMode != UiMode.MIUIX,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(if (viewModel.uiMode == UiMode.MIUIX) "Miuix（当前）" else "Miuix")
                    }
                    Button(
                        onClick = { viewModel.switchUiMode(UiMode.GLASS) },
                        enabled = viewModel.uiMode != UiMode.GLASS,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(if (viewModel.uiMode == UiMode.GLASS) "玻璃（当前）" else "液态玻璃")
                    }
                    Button(
                        onClick = { viewModel.switchUiMode(UiMode.MATERIAL) },
                        enabled = viewModel.uiMode != UiMode.MATERIAL,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(if (viewModel.uiMode == UiMode.MATERIAL) "Material（当前）" else "Material")
                    }
                }
            }
        }

        SectionTitle(Icons.AutoMirrored.Filled.Launch, "一键跳转无线调试")
        Card(Modifier.fillMaxWidth().liquidGlassBorder()) {
            Column(
                Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    "直达系统「无线调试」设置页，免去逐级进入开发者选项的查找。",
                    style = MiuixTheme.textStyles.footnote2,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                )
                Button(
                    onClick = { viewModel.launchIntentUri(IntentJump.WIRELESS_DEBUG_URI) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.AutoMirrored.Filled.Launch, null)
                    Spacer(Modifier.width(8.dp))
                    Text("跳转无线调试")
                }
            }
        }

        SectionTitle(Icons.AutoMirrored.Filled.Launch, "自定义 Intent 跳转")
        Card(Modifier.fillMaxWidth().liquidGlassBorder()) {
            Column(
                Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    "intent:#Intent;component=<应用包名>/com.android.settings.inputmethod." +
                        "InputMethodAndSubtypeEnablerActivity;S.:settings:show_fragment=<组件名>;end",
                    style = MiuixTheme.textStyles.footnote2,
                    fontFamily = FontFamily.Monospace,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                )
                TextField(
                    value = pkg,
                    onValueChange = { pkg = it },
                    label = "应用包名",
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                TextField(
                    value = fragment,
                    onValueChange = { fragment = it },
                    label = "组件 / Fragment 名",
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = {
                        viewModel.launchIntentUri(IntentJump.build(pkg.trim(), fragment.trim()))
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.AutoMirrored.Filled.Launch, null)
                    Spacer(Modifier.width(8.dp))
                    Text("跳转")
                }

                HorizontalDivider(Modifier.padding(vertical = 4.dp))

                TextField(
                    value = rawUri,
                    onValueChange = { rawUri = it },
                    label = "原始 Intent URI（可选）",
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                TextButton(
                    text = "执行原始 Intent",
                    onClick = { viewModel.launchIntentUri(rawUri.trim()) },
                    enabled = rawUri.isNotBlank(),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        SectionTitle(Icons.Outlined.Terminal, "ADB Shell 命令")
        Card(Modifier.fillMaxWidth().liquidGlassBorder()) {
            Column(
                Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TextField(
                    value = shellCmd,
                    onValueChange = { shellCmd = it },
                    label = "shell 命令",
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = { viewModel.shellCommand(shellCmd.trim()) },
                    enabled = shellCmd.isNotBlank() && !viewModel.busy,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Outlined.PlayArrow, null)
                    Spacer(Modifier.width(8.dp))
                    Text("执行")
                }
                OutputBox(viewModel.consoleOutput)
            }
        }
    }
}
