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
import androidx.compose.foundation.layout.widthIn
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
 * 调试校准：弹出与系统「与设备配对」弹窗高度相似的假弹窗（信息全为虚拟：
 * 假配对码 114514、假 IP 与端口），记录配对码坐标范围后立即自动退出。
 *
 * 必须画在主窗口（全屏 overlay）而非独立 Dialog 窗口：
 * positionInWindow 返回的才是屏幕绝对坐标，与截图像素一一对应。
 */
@Composable
fun CalibrationDialog(
    onRecorded: (Rect?) -> Unit,
    onDismiss: () -> Unit
) {
    var codeBounds by remember { mutableStateOf<Rect?>(null) }
    var finished by remember { mutableStateOf(false) }

    // 等待布局完成并校验坐标，随后立即退下；超时兜底强制退出，杜绝「关不掉」
    LaunchedEffect(Unit) {
        var rect: Rect? = null
        var waited = 0
        while (waited < 2000) {
            delay(100)
            waited += 100
            val r = codeBounds
            if (r != null && r.width() > 0 && r.height() > 0) {
                rect = r
                break
            }
        }
        if (finished) return@LaunchedEffect
        finished = true
        delay(350)
        onRecorded(rect)
    }

    fun manualDismiss() {
        if (finished) return
        finished = true
        onDismiss()
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.45f))
            .clickable { manualDismiss() },
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = Color.White,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .widthIn(max = 420.dp)
        ) {
            Column(
                Modifier.padding(start = 24.dp, end = 24.dp, top = 20.dp, bottom = 10.dp)
            ) {
                Text(
                    "与设备配对",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Normal,
                    color = Color(0xFF1F1F1F)
                )
                Spacer(Modifier.height(14.dp))
                Text(
                    "WLAN 配对码",
                    fontSize = 13.sp,
                    color = Color(0xFF777777)
                )
                Text(
                    "114514",
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 2.sp,
                    color = Color(0xFF111111),
                    modifier = Modifier.onGloballyPositioned { coords ->
                        val pos = coords.positionInWindow()
                        if (coords.size.width > 0 && coords.size.height > 0) {
                            codeBounds = Rect(
                                pos.x.toInt(),
                                pos.y.toInt(),
                                (pos.x + coords.size.width).toInt(),
                                (pos.y + coords.size.height).toInt()
                            )
                        }
                    }
                )
                Spacer(Modifier.height(14.dp))
                Text(
                    "IP 地址和端口",
                    fontSize = 13.sp,
                    color = Color(0xFF777777)
                )
                Text(
                    "192.168.0.100:45465",
                    fontSize = 15.sp,
                    color = Color(0xFF444444)
                )
                Spacer(Modifier.height(6.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    Text(
                        "取消",
                        fontSize = 16.sp,
                        color = Color(0xFF5C6BC0),
                        modifier = Modifier
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                            .clickable { manualDismiss() }
                    )
                }
            }
        }
    }
}
