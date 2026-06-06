package com.example.framespace.network

import com.example.framespace.BuildConfig
import com.example.framespace.CommentDto
import com.google.gson.Gson
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener

class CommentWebSocketClient(
    private val onNewComment: (CommentDto) -> Unit
) {
    private val gson = Gson()
    private var webSocket: WebSocket? = null
    private val client = OkHttpClient()

    fun connect(movieId: Long) {
        disconnect()
        val wsBase = BuildConfig.BASE_URL
            .trimEnd('/')
            .replace("https://", "wss://")
            .replace("http://", "ws://")
        val request = Request.Builder()
            .url("$wsBase/ws/movies/$movieId/comments")
            .build()
        webSocket = client.newWebSocket(request, object : WebSocketListener() {
            override fun onMessage(webSocket: WebSocket, text: String) {
                runCatching {
                    val wrapper = gson.fromJson(text, WsMessage::class.java)
                    if (wrapper.type == "NEW_COMMENT" && wrapper.data != null) {
                        onNewComment(wrapper.data)
                    }
                }
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) = Unit
        })
    }

    fun disconnect() {
        webSocket?.close(1000, null)
        webSocket = null
    }

    private data class WsMessage(val type: String, val data: CommentDto?)
}
