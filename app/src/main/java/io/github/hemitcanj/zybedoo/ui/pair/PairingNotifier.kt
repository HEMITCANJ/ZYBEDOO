package io.github.hemitcanj.zybedoo.ui.pair

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.RemoteInput
import io.github.hemitcanj.zybedoo.R

/**
 * 通知配对：发送常驻通知，用户在通知栏通过 RemoteInput
 * 回复「配对端口 配对码」即可完成 adb pair，无需切回应用。
 */
object PairingNotifier {

    const val CHANNEL_ID = "pairing"
    const val NOTIFICATION_ID = 1001
    const val RESULT_NOTIFICATION_ID = 1002
    const val EXTRA_REPLY = "reply"
    const val ACTION_REPLY = "io.github.hemitcanj.zybedoo.action.PAIRING_REPLY"
    const val ACTION_CANCEL = "io.github.hemitcanj.zybedoo.action.PAIRING_CANCEL"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        if (manager.getNotificationChannel(CHANNEL_ID) == null) {
            manager.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ID,
                    "无线调试配对",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply { description = "通知栏快捷回复完成无线调试配对" }
            )
        }
    }

    fun showPairingNotification(context: Context) {
        ensureChannel(context)
        if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) return

        val replyPendingIntent = PendingIntent.getBroadcast(
            context, 1,
            Intent(context, PairingReplyReceiver::class.java).setAction(ACTION_REPLY),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
        )
        val remoteInput = RemoteInput.Builder(EXTRA_REPLY)
            .setLabel("配对端口 配对码，如 37853 123456")
            .build()
        val replyAction = NotificationCompat.Action.Builder(
            R.drawable.ic_notification, "输入配对信息", replyPendingIntent
        )
            .addRemoteInput(remoteInput)
            .setAllowGeneratedReplies(true)
            .build()

        val cancelPendingIntent = PendingIntent.getBroadcast(
            context, 2,
            Intent(context, PairingReplyReceiver::class.java).setAction(ACTION_CANCEL),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val cancelAction = NotificationCompat.Action.Builder(
            R.drawable.ic_notification, "取消", cancelPendingIntent
        ).build()

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("无线调试配对")
            .setContentText("展开通知回复「配对端口 配对码」即可完成配对")
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .addAction(replyAction)
            .addAction(cancelAction)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
        }
    }

    fun showResult(context: Context, text: String) {
        ensureChannel(context)
        NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID)
        if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) return
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("配对结果")
            .setContentText(text)
            .setAutoCancel(true)
            .build()
        runCatching {
            NotificationManagerCompat.from(context).notify(RESULT_NOTIFICATION_ID, notification)
        }
    }

    fun cancel(context: Context) {
        NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID)
    }
}
