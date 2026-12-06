package io.github.hemitcanj.zybedoo.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.darkColorScheme
import top.yukonga.miuix.kmp.theme.lightColorScheme
import top.yukonga.miuix.kmp.theme.platformDynamicColors

@Composable
fun ZBEDOOTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    val colors = when {
        dynamicColor -> platformDynamicColors(darkTheme)
        darkTheme -> darkColorScheme()
        else -> lightColorScheme()
    }
    MiuixTheme(colors = colors, content = content)
}
