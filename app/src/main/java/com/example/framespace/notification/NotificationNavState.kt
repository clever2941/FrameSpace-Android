package com.example.framespace.notification

import com.example.framespace.FriendUserDto
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class NotificationNavTarget(
    val openMessagesTab: Boolean = true,
    val openFriendsTab: Boolean = false,
    val chatPeer: FriendUserDto? = null
)

object NotificationNavState {
    private val _pending = MutableStateFlow<NotificationNavTarget?>(null)
    val pending: StateFlow<NotificationNavTarget?> = _pending.asStateFlow()

    fun publish(target: NotificationNavTarget) {
        _pending.value = target
    }

    fun consume() {
        _pending.value = null
    }
}
