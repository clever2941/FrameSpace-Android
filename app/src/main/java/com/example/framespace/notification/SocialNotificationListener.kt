package com.example.framespace.notification

import android.content.Context
import com.example.framespace.network.SocialRealtimeEvent
import com.example.framespace.network.SocialRealtimeManager
import com.example.framespace.network.TokenManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

object SocialNotificationListener {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var started = false

    fun start(context: Context) {
        if (started) return
        started = true
        val appContext = context.applicationContext
        AppNotificationHelper.ensureChannels(appContext)
        scope.launch {
            SocialRealtimeManager.events.collect { event ->
                when (event) {
                    is SocialRealtimeEvent.NewDm -> {
                        DmNotifier.maybeNotify(appContext, event.message)
                    }
                    is SocialRealtimeEvent.FriendRequest -> {
                        AppNotificationHelper.showFriendRequestNotification(
                            context = appContext,
                            fromName = event.request.fromUser.displayName,
                            requestId = event.request.id
                        )
                    }
                    else -> Unit
                }
            }
        }
    }
}
