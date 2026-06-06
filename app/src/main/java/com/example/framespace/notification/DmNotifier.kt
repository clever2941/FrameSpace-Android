package com.example.framespace.notification

import android.content.Context
import com.example.framespace.PrivateMessageDto
import com.example.framespace.network.TokenManager

object DmNotifier {
    private lateinit var appContext: Context

    fun init(context: Context) {
        appContext = context.applicationContext
    }

    fun maybeNotify(message: PrivateMessageDto) {
        if (!::appContext.isInitialized) return
        maybeNotify(appContext, message)
    }

    fun maybeNotify(context: Context, message: PrivateMessageDto) {
        val myId = TokenManager.userId ?: return
        if (message.receiverId != myId) return
        if (AppNotificationHelper.activeChatPeerId == message.senderId) return

        val preview = when (message.messageType) {
            "MOVIE_PUSH" -> "推荐电影《${message.movieTitle.orEmpty()}》"
            else -> message.content.orEmpty()
        }
        AppNotificationHelper.showDmNotification(
            context = context.applicationContext,
            senderName = message.senderName,
            preview = preview.ifBlank { "发来一条新消息" },
            peerId = message.senderId,
            messageId = message.id
        )
    }
}
