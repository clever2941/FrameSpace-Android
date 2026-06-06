package com.example.framespace

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.framespace.network.SocialRealtimeEvent
import com.example.framespace.network.SocialRealtimeManager
import com.example.framespace.network.TokenManager
import com.example.framespace.notification.AppNotificationHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MessagesViewModel(
    private val userRepository: UserRepository = UserRepository(),
    private val friendRepository: FriendRepository = FriendRepository()
) : ViewModel() {

    sealed interface UiState {
        data object Loading : UiState
        data class Success(
            val notifications: List<NotificationDto>,
            val unreadCount: Long
        ) : UiState
        data class Error(val msg: String) : UiState
    }

    private val _uiState = MutableStateFlow<UiState>(UiState.Loading)
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    private val _unreadBadge = MutableStateFlow(0L)
    val unreadBadge: StateFlow<Long> = _unreadBadge.asStateFlow()

    init {
        viewModelScope.launch {
            SocialRealtimeManager.events.collect { event ->
                when (event) {
                    is SocialRealtimeEvent.NewDm -> {
                        val myId = TokenManager.userId
                        if (myId != null &&
                            event.message.receiverId == myId &&
                            AppNotificationHelper.activeChatPeerId != event.message.senderId
                        ) {
                            _unreadBadge.value += 1
                        }
                        refreshUnreadCount()
                    }
                    is SocialRealtimeEvent.FriendRequest -> refreshUnreadCount()
                    else -> Unit
                }
            }
        }
    }

    fun load(force: Boolean = false) {
        if (!force && _uiState.value is UiState.Success) return
        viewModelScope.launch {
            _uiState.value = UiState.Loading
            try {
                val notifications = withContext(Dispatchers.IO) { userRepository.getNotifications() }
                val unread = withContext(Dispatchers.IO) { userRepository.getUnreadNotificationCount() }
                _uiState.value = UiState.Success(notifications, unread)
                refreshUnreadCount()
            } catch (e: ApiException) {
                _uiState.value = UiState.Error(e.message ?: "加载消息失败")
            } catch (e: NetworkException) {
                _uiState.value = UiState.Error(e.message)
            } catch (e: Exception) {
                _uiState.value = UiState.Error(e.message ?: "加载消息失败")
            }
        }
    }

    fun refreshUnreadCount() {
        viewModelScope.launch {
            try {
                val notif = withContext(Dispatchers.IO) { userRepository.getUnreadNotificationCount() }
                val dm = withContext(Dispatchers.IO) { friendRepository.getDmUnreadCount() }
                _unreadBadge.value = notif + dm
                val state = _uiState.value
                if (state is UiState.Success) {
                    _uiState.value = state.copy(unreadCount = notif)
                }
            } catch (_: Exception) {
            }
        }
    }

    fun markRead(notificationId: Long) {
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) { userRepository.markNotificationRead(notificationId) }
                val state = _uiState.value
                if (state is UiState.Success) {
                    val updated = state.notifications.map {
                        if (it.id == notificationId) it.copy(read = true) else it
                    }
                    _uiState.value = UiState.Success(updated, updated.count { !it.read }.toLong())
                }
                refreshUnreadCount()
            } catch (_: Exception) {
            }
        }
    }

    fun markAllRead() {
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) { userRepository.markAllNotificationsRead() }
                val state = _uiState.value
                if (state is UiState.Success) {
                    val updated = state.notifications.map { it.copy(read = true) }
                    _uiState.value = UiState.Success(updated, 0)
                }
                refreshUnreadCount()
            } catch (_: Exception) {
            }
        }
    }
}
