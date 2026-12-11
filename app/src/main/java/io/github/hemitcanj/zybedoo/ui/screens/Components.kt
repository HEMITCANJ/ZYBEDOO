package io.github.hemitcanj.zybedoo.ui.screens

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** 是否启用「液态玻璃」分支风格（Miuix + 液态玻璃层）。 */
val LocalGlassMode = staticCompositionLocalOf { false }

/** 10dp 液态玻璃边框：半透明白色渐变高光，模拟液态玻璃质感。
 *  仅在「液态玻璃」分支风格下生效；原版 Miuix 风格保持干净无边框。 */
@Composable
fun Modifier.liquidGlassBorder(shape: RoundedCornerShape = RoundedCornerShape(20.dp)): Modifier {
    if (!LocalGlassMode.current) return this
    return this
        .clip(shape)
        .border(
            width = 10.dp,
            brush = Brush.linearGradient(
                listOf(
                    Color.White.copy(alpha = 0.70f),
                    Color.White.copy(alpha = 0.18f),
                    Color.White.copy(alpha = 0.50f),
                    Color.White.copy(alpha = 0.12f),
                    Color.White.copy(alpha = 0.60f)
                )
            ),
            shape = shape
        )
}

@Composable
fun SectionTitle(icon: ImageVector, title: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(vertical = 8.dp)
    ) {
        Icon(icon, null, tint = MiuixTheme.colorScheme.primary)
        Spacer(Modifier.width(8.dp))
        Text(
            title,
            style = MiuixTheme.textStyles.subtitle,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
fun InfoRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
        Text(
            label,
            style = MiuixTheme.textStyles.body2,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            modifier = Modifier.width(110.dp)
        )
        Text(
            value,
            style = MiuixTheme.textStyles.body2,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
fun OutputBox(text: String) {
    Surface(
        color = MiuixTheme.colorScheme.surfaceContainerHighest,
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier.fillMaxWidth().heightIn(min = 80.dp, max = 260.dp)
    ) {
        Text(
            text.ifBlank { "（无输出）" },
            style = MiuixTheme.textStyles.footnote2,
            fontFamily = FontFamily.Monospace,
            modifier = Modifier.padding(12.dp)
        )
    }
}

@Composable
fun SectionCard(content: @Composable () -> Unit) {
    Card(Modifier.fillMaxWidth().liquidGlassBorder()) {
        Column(Modifier.padding(16.dp)) {
            content()
        }
    }
}
