package com.example.framespace.network

import com.example.framespace.BuildConfig
import com.example.framespace.FriendRequestDto
import com.example.framespace.PrivateMessageDto
import com.google.gson.Gson
import com.google.gson.JsonObject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import java.util.concurrent.TimeUnit

sealed interface SocialRealtimeEvent {
    data class NewDm(val message: PrivateMessageDto) : SocialRealtimeEvent
    data class FriendRequest(val request: FriendRequestDto) : SocialRealtimeEvent
    data object FriendsChanged : SocialRealtimeEvent
    data object Connected : SocialRealtimeEvent
    data object Disconnected : SocialRealtimeEvent
}

object SocialRealtimeManager {
    private val gson = Gson()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val client = OkHttpClient.Builder()
        .pingInterval(30, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .build()

    private val _events = MutableSharedFlow<SocialRealtimeEvent>(extraBufferCapacity = 32)
    val events: SharedFlow<SocialRealtimeEvent> = _events.asSharedFlow()

    private var webSocket: WebSocket? = null
    private var shouldStayConnected = false
    private var reconnectAttempt = 0

    fun connect() {
        shouldStayConnected = true
        if (webSocket != null) return
        val token = TokenManager.token.trim()
        if (token.isEmpty()) return

        val wsBase = BuildConfig.BASE_URL
            .trimEnd('/')
            .replace("https://", "wss://")
            .replace("http://", "ws://")
        val request = Request.Builder()
            .url("$wsBase/ws/social")
            .addHeader("Authorization", "Bearer $token")
            .build()

        webSocket = client.newWebSocket(request, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                reconnectAttempt = 0
                scope.launch { _events.emit(SocialRealtimeEvent.Connected) }
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                parseEvent(text)?.let { event ->
                    scope.launch { _events.emit(event) }
                }
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                scope.launch { _events.emit(SocialRealtimeEvent.Disconnected) }
                scheduleReconnect()
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                scope.launch { _events.emit(SocialRealtimeEvent.Disconnected) }
                scheduleReconnect()
            }
        })
    }

    fun disconnect() {
        shouldStayConnected = false
        reconnectAttempt = 0
        webSocket?.close(1000, null)
        webSocket = null
    }

    private fun scheduleReconnect() {
        webSocket = null
        if (!shouldStayConnected || TokenManager.token.isBlank()) return
        scope.launch {
            reconnectAttempt = (reconnectAttempt + 1).coerceAtMost(6)
            delay((1000L * reconnectAttempt).coerceAtMost(8000L))
            if (shouldStayConnected) connect()
        }
    }

    private fun parseEvent(text: String): SocialRealtimeEvent? = runCatching {
        val root = gson.fromJson(text, JsonObject::class.java)
        val type = root.get("type")?.asString ?: return null
        val data = root.get("data")
        when (type) {
            "NEW_DM" -> {
                val message = gson.fromJson(data, PrivateMessageDto::class.java)
                SocialRealtimeEvent.NewDm(message)
            }
            "FRIEND_REQUEST" -> {
                val request = gson.fromJson(data, FriendRequestDto::class.java)
                SocialRealtimeEvent.FriendRequest(request)
            }
            "FRIENDS_CHANGED" -> SocialRealtimeEvent.FriendsChanged
            else -> null
        }
    }.getOrNull()
}
