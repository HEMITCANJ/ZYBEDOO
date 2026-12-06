package io.github.hemitcanj.zybedoo.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import io.github.hemitcanj.zybedoo.ui.UiMode
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.platformDynamicColors
import top.yukonga.miuix.kmp.theme.darkColorScheme as miuixDarkColorScheme
import top.yukonga.miuix.kmp.theme.lightColorScheme as miuixLightColorScheme

@Composable
fun ZBEDOOTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    val colors = when {
        dynamicColor -> platformDynamicColors(darkTheme)
        darkTheme -> miuixDarkColorScheme()
        else -> miuixLightColorScheme()
    }
    MiuixTheme(colors = colors, content = content)
}

/** Material You（Material 3）主题：支持 Android 12+ 动态取色。 */
@Composable
fun ZBEDOOThemeMaterial(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val colorScheme = when {
        Build.VERSION.SDK_INT >= 31 && darkTheme -> dynamicDarkColorScheme(context)
        Build.VERSION.SDK_INT >= 31 -> dynamicLightColorScheme(context)
        darkTheme -> darkColorScheme()
        else -> lightColorScheme()
    }
    MaterialTheme(colorScheme = colorScheme, content = content)
}

/** 顶层主题：按界面风格切换两套主题。 */
@Composable
fun AppTheme(
    uiMode: String,
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    when (uiMode) {
        UiMode.MATERIAL -> ZBEDOOThemeMaterial(darkTheme, content)
        else -> ZBEDOOTheme(darkTheme, content = content)
    }
}
