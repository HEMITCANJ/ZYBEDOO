package io.github.hemitcanj.zybedoo.shizuku

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.hemitcanj.zybedoo.R

/** 授权结果。 */
enum class GrantChoice { ALWAYS, ONCE, DENY }

/**
 * Shizuku 权限授权弹窗：始终允许 / 仅此一次 / 拒绝。
 */
@Composable
fun PermissionDialog(
    packageName: String,
    onChoice: (GrantChoice) -> Unit
) {
    AlertDialog(
        onDismissRequest = { onChoice(GrantChoice.DENY) },
        icon = {
            Icon(
                painterResource(R.drawable.ic_notification),
                contentDescription = null,
                modifier = Modifier.size(40.dp),
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text("Shizuku 权限请求", fontWeight = FontWeight.SemiBold)
        },
        text = {
            Column {
                Text(
                    "应用 $packageName 请求使用 Shizuku 权限。",
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    "始终允许：该应用以后每次自动授权；\n仅此一次：仅本次运行期间有效，关闭应用后失效；\n拒绝：不授予。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClick = { onChoice(GrantChoice.DENY) }) {
                    Text("拒绝")
                }
                TextButton(onClick = { onChoice(GrantChoice.ONCE) }) {
                    Text("仅此一次")
                }
                OutlinedButton(onClick = { onChoice(GrantChoice.ALWAYS) }) {
                    Text("始终允许")
                }
            }
        },
        dismissButton = {},
        shape = RoundedCornerShape(28.dp)
    )
}
