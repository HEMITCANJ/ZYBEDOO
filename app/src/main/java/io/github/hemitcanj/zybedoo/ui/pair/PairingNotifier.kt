package io.github.hemitcanj.zybedoo.ui.pair

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.RemoteInput
import io.github.hemitcanj.zybedoo.R

/**
 * 通知配对：把「无线调试」弹窗中的 6 位配对码通过通知栏回复直接完成配对，
 * 无需在应用与设置页之间反复切换。
 */
object PairingNotifier {

    const val CHANNEL_ID = "zbedoo_pairing"
    const val ACTION_PAIR_REPLY = "io.github.hemitcanj.zybedoo.action.PAIR_REPLY"
    const val KEY_PAIR_CODE = "pair_code"

    private const val REQUEST_ID = 71001
    private const val RESULT_ID = 71002

    fun ensureChannel(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java)
        if (manager.getNotificationChannel(CHANNEL_ID) == null) {
            manager.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ID,
                    "无线配对",
                    NotificationManager.IMPORTANCE_HIGH
                )
            )
        }
    }

    /** 发起配对通知：展开通知直接回复配对码即可触发后台配对。 */
    fun requestPairingCode(context: Context) {
        ensureChannel(context)
        val remoteInput = RemoteInput.Builder(KEY_PAIR_CODE)
            .setLabel("输入 6 位配对码")
            .build()
        val replyIntent = Intent(context, PairingReplyReceiver::class.java)
            .setAction(ACTION_PAIR_REPLY)
        val replyPendingIntent = PendingIntent.getBroadcast(
            context,
            REQUEST_ID,
            replyIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
        )
        val action = NotificationCompat.Action.Builder(
            R.drawable.ic_notification,
            "回复配对码",
            replyPendingIntent
        )
            .addRemoteInput(remoteInput)
            .setAllowGeneratedReplies(true)
            .build()

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("输入配对码完成无线配对")
            .setContentText("打开「无线调试 → 使用配对码配对设备」，在此通知中回复 6 位配对码")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setAutoCancel(true)
            .addAction(action)
            .build()

        notify(context, REQUEST_ID, notification)
    }

    /** 配对结果回执。 */
    fun showResult(context: Context, text: String) {
        ensureChannel(context)
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("通知配对结果")
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build()
        notify(context, RESULT_ID, notification)
    }

    private fun notify(context: Context, id: Int, notification: android.app.Notification) {
        val manager = NotificationManagerCompat.from(context)
        if (!manager.areNotificationsEnabled()) return
        try {
            manager.notify(id, notification)
        } catch (_: SecurityException) {
            // 未授予 POST_NOTIFICATIONS 权限时静默忽略
        }
    }
}
