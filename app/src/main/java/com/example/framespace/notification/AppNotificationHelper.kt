package com.example.framespace.notification

import android.Manifest
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.framespace.MainActivity
import com.example.framespace.R

object AppNotificationHelper {
    const val CHANNEL_MESSAGES = "framespace_messages"
    const val CHANNEL_FRIENDS = "framespace_friends"

    const val EXTRA_OPEN_MESSAGES = "extra_open_messages"
    const val EXTRA_OPEN_CHAT_PEER_ID = "extra_open_chat_peer_id"
    const val EXTRA_OPEN_CHAT_PEER_NAME = "extra_open_chat_peer_name"

    @Volatile
    var activeChatPeerId: Long? = null

    fun hasNotificationPermission(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val messages = android.app.NotificationChannel(
            CHANNEL_MESSAGES,
            context.getString(R.string.notification_channel_messages),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = context.getString(R.string.notification_channel_messages_desc)
        }
        val friends = android.app.NotificationChannel(
            CHANNEL_FRIENDS,
            context.getString(R.string.notification_channel_friends),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = context.getString(R.string.notification_channel_friends_desc)
        }
        manager.createNotificationChannel(messages)
        manager.createNotificationChannel(friends)
    }

    fun showDmNotification(
        context: Context,
        senderName: String,
        preview: String,
        peerId: Long,
        messageId: Long
    ) {
        if (!hasNotificationPermission(context)) return
        if (activeChatPeerId == peerId) return

        ensureChannels(context)
        val intent = launchIntent(context, openMessages = true, peerId = peerId, peerName = senderName)
        val pending = PendingIntent.getActivity(
            context,
            messageId.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_MESSAGES)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(senderName)
            .setContentText(preview)
            .setStyle(NotificationCompat.BigTextStyle().bigText(preview))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pending)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(dmNotificationId(messageId), notification)
        } catch (_: SecurityException) {
        }
    }

    fun showFriendRequestNotification(
        context: Context,
        fromName: String,
        requestId: Long
    ) {
        if (!hasNotificationPermission(context)) return
        ensureChannels(context)
        val intent = launchIntent(context, openMessages = true, openFriendsTab = true)
        val pending = PendingIntent.getActivity(
            context,
            requestId.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val text = context.getString(R.string.notification_friend_request_body, fromName)
        val notification = NotificationCompat.Builder(context, CHANNEL_FRIENDS)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(context.getString(R.string.notification_friend_request_title))
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pending)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(friendRequestNotificationId(requestId), notification)
        } catch (_: SecurityException) {
        }
    }

    private fun dmNotificationId(messageId: Long): Int = (messageId % Int.MAX_VALUE).toInt()

    private fun friendRequestNotificationId(requestId: Long): Int =
        (1_000_000 + (requestId % 1_000_000)).toInt()

    fun launchIntent(
        context: Context,
        openMessages: Boolean = false,
        openFriendsTab: Boolean = false,
        peerId: Long? = null,
        peerName: String? = null
    ): Intent = Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        putExtra(EXTRA_OPEN_MESSAGES, openMessages)
        putExtra("extra_open_friends_tab", openFriendsTab)
        peerId?.let { putExtra(EXTRA_OPEN_CHAT_PEER_ID, it) }
        peerName?.let { putExtra(EXTRA_OPEN_CHAT_PEER_NAME, it) }
    }
}
