package io.github.hemitcanj.zybedoo.notify

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import io.github.hemitcanj.zybedoo.MainActivity
import io.github.hemitcanj.zybedoo.R

/**
 * 配对流程实时进度通知：
 *  - 每个流程步骤更新文案（检测到无线调试 / 截屏监听 / OCR / 配对中…）
 *  - 流程中显示不确定进度条且常驻；成功后变为可滑动清除的完成通知
 *  - 点击通知回到应用；未授予通知权限时静默跳过
 */
object FlowNotification {
    private const val CHANNEL_ID = "flow_progress"
    private const val NOTIFICATION_ID = 1001

    fun update(context: Context, step: String, finished: Boolean = false) {
        if (!canPost(context)) return
        val manager =
            context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (manager.getNotificationChannel(CHANNEL_ID) == null) {
            manager.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ID, "配对进度",
                    if (finished) NotificationManager.IMPORTANCE_DEFAULT
                    else NotificationManager.IMPORTANCE_LOW
                )
            )
        }
        val contentIntent = PendingIntent.getActivity(
            context, 0,
            Intent(context, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setContentTitle("Z-BEDOO 配对进度")
            .setContentText(step)
            .setStyle(NotificationCompat.BigTextStyle().bigText(step))
            .setSmallIcon(R.drawable.ic_notification)
            .setContentIntent(contentIntent)
            .setProgress(0, 0, !finished)
            .setOngoing(!finished)
            .setAutoCancel(finished)
            .setOnlyAlertOnce(true)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .build()
        manager.notify(NOTIFICATION_ID, notification)
    }

    fun cancel(context: Context) {
        if (!canPost(context)) return
        val manager =
            context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.cancel(NOTIFICATION_ID)
    }

    private fun canPost(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(
                context, android.Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
}
