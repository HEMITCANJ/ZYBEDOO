package io.github.hemitcanj.zybedoo.ui.calibration

import android.graphics.Rect
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

/**
 * 调试校准：在主窗口内弹出与真配对码弹窗布局相近的假弹窗（假配对码 114514），
 * 记录配对码坐标范围后立即自动退出。
 *
 * 必须画在主窗口（全屏 overlay）而非独立 Dialog 窗口：
 * positionInWindow 返回的才是屏幕绝对坐标，与截图像素一一对应。
 */
@Composable
fun CalibrationDialog(
    onRecorded: (Rect) -> Unit,
    onDismiss: () -> Unit
) {
    var codeBounds by remember { mutableStateOf<Rect?>(null) }
    var recorded by remember { mutableStateOf(false) }

    // 记录完成后立即退下
    LaunchedEffect(codeBounds, recorded) {
        val rect = codeBounds
        if (rect != null && !recorded) {
            recorded = true
            delay(300) // 留一帧确保坐标稳定
            onRecorded(rect)
            onDismiss()
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.45f))
            .clickable(enabled = !recorded) { onDismiss() },
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = Color(0xFFFAFAFA),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 36.dp)
                .clickable(enabled = false) { }
        ) {
            Column(
                Modifier.padding(horizontal = 24.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "使用配对码配对设备",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color(0xFF1A1A1A)
                )
                Text(
                    "配对码",
                    fontSize = 13.sp,
                    color = Color(0xFF666666)
                )
                Box(
                    Modifier
                        .fillMaxWidth()
                        .background(Color(0xFFF0F0F0), RoundedCornerShape(14.dp))
                        .padding(vertical = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "114514",
                        fontSize = 40.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 6.sp,
                        color = Color(0xFF111111),
                        modifier = Modifier.onGloballyPositioned { coords ->
                            val pos = coords.positionInWindow()
                            codeBounds = Rect(
                                pos.x.toInt(),
                                pos.y.toInt(),
                                (pos.x + coords.size.width).toInt(),
                                (pos.y + coords.size.height).toInt()
                            )
                        }
                    )
                }
                Text(
                    "校准中，即将自动退出…",
                    fontSize = 12.sp,
                    color = Color(0xFF888888)
                )
                Spacer(Modifier.height(2.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    Text(
                        "取消",
                        fontSize = 15.sp,
                        color = Color(0xFF16A34A),
                        modifier = Modifier
                            .padding(vertical = 6.dp)
                            .clickable(enabled = !recorded) { onDismiss() }
                    )
                }
            }
        }
    }
}
