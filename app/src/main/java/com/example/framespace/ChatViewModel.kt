package com.example.framespace

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.framespace.notification.AppNotificationHelper
import com.example.framespace.notification.DmNotifier
import com.example.framespace.network.SocialRealtimeEvent
import com.example.framespace.network.SocialRealtimeManager
import com.example.framespace.network.TokenManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class ChatViewModel(
    private val friendRepository: FriendRepository = FriendRepository()
) : ViewModel() {

    sealed interface UiState {
        data object Loading : UiState
        data class Success(
            val peer: FriendUserDto,
            val messages: List<PrivateMessageDto>
        ) : UiState
        data class Error(val msg: String) : UiState
    }

    sealed interface ConversationsState {
        data object Loading : ConversationsState
        data class Success(val conversations: List<ConversationDto>) : ConversationsState
        data class Error(val msg: String) : ConversationsState
    }

    private val _uiState = MutableStateFlow<UiState>(UiState.Loading)
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    private val _conversations = MutableStateFlow<ConversationsState>(ConversationsState.Loading)
    val conversations: StateFlow<ConversationsState> = _conversations.asStateFlow()

    private var pollJob: Job? = null

    init {
        viewModelScope.launch {
            SocialRealtimeManager.events.collect { event ->
                when (event) {
                    is SocialRealtimeEvent.NewDm -> handleIncomingDm(event.message)
                    is SocialRealtimeEvent.FriendsChanged -> refreshConversations()
                    else -> Unit
                }
            }
        }
    }

    fun loadConversations(force: Boolean = false) {
        if (!force && _conversations.value is ConversationsState.Success) {
            refreshConversations()
            return
        }
        viewModelScope.launch {
            _conversations.value = ConversationsState.Loading
            refreshConversationsInternal()
        }
    }

    fun refreshConversations() {
        viewModelScope.launch {
            refreshConversationsInternal()
        }
    }

    private suspend fun refreshConversationsInternal() {
        try {
            val list = withContext(Dispatchers.IO) { friendRepository.listConversations() }
            _conversations.value = ConversationsState.Success(list)
        } catch (e: Exception) {
            if (_conversations.value !is ConversationsState.Success) {
                _conversations.value = ConversationsState.Error(e.message ?: "加载私信失败")
            }
        }
    }

    fun openChat(peer: FriendUserDto) {
        viewModelScope.launch {
            _uiState.value = UiState.Loading
            try {
                val messages = withContext(Dispatchers.IO) { friendRepository.getMessages(peer.id) }
                withContext(Dispatchers.IO) { friendRepository.markConversationRead(peer.id) }
                _uiState.value = UiState.Success(peer, messages)
                AppNotificationHelper.activeChatPeerId = peer.id
                refreshConversationsInternal()
                startChatPolling(peer.id)
            } catch (e: Exception) {
                _uiState.value = UiState.Error(e.message ?: "加载聊天失败")
            }
        }
    }

    fun refreshActiveChat() {
        val state = _uiState.value as? UiState.Success ?: return
        viewModelScope.launch {
            try {
                val messages = withContext(Dispatchers.IO) { friendRepository.getMessages(state.peer.id) }
                val current = _uiState.value as? UiState.Success ?: return@launch
                if (current.peer.id != state.peer.id) return@launch
                _uiState.value = current.copy(messages = messages)
                withContext(Dispatchers.IO) { friendRepository.markConversationRead(state.peer.id) }
                refreshConversationsInternal()
            } catch (_: Exception) {
            }
        }
    }

    fun sendMessage(content: String) {
        val state = _uiState.value as? UiState.Success ?: return
        if (content.isBlank()) return
        viewModelScope.launch {
            try {
                val sent = withContext(Dispatchers.IO) {
                    friendRepository.sendMessage(state.peer.id, content)
                }
                mergeMessage(sent)
                upsertConversationPreview(sent)
            } catch (e: Exception) {
                _uiState.value = UiState.Error(e.message ?: "发送失败")
            }
        }
    }

    fun clearChat() {
        pollJob?.cancel()
        pollJob = null
        AppNotificationHelper.activeChatPeerId = null
        _uiState.value = UiState.Loading
    }

    private fun handleIncomingDm(message: PrivateMessageDto) {
        upsertConversationPreview(message)
        mergeMessage(message)
        DmNotifier.maybeNotify(message)
        val myId = TokenManager.userId ?: return
        val peerId = if (message.senderId == myId) message.receiverId else message.senderId
        val state = _uiState.value as? UiState.Success ?: return
        if (state.peer.id == peerId && message.receiverId == myId) {
            viewModelScope.launch {
                withContext(Dispatchers.IO) { friendRepository.markConversationRead(peerId) }
                upsertConversationPreview(message.copy(read = true))
            }
        }
    }

    private fun upsertConversationPreview(message: PrivateMessageDto) {
        val myId = TokenManager.userId ?: return
        val peerId = if (message.senderId == myId) message.receiverId else message.senderId
        val existingList = when (val state = _conversations.value) {
            is ConversationsState.Success -> state.conversations
            else -> emptyList()
        }
        val existing = existingList.find { it.peer.id == peerId }
        val peer = existing?.peer ?: run {
            val chatState = _uiState.value as? UiState.Success
            if (chatState?.peer?.id == peerId) {
                chatState.peer
            } else {
                FriendUserDto(
                    id = peerId,
                    username = if (message.senderId == peerId) message.senderName else "好友",
                    nickname = if (message.senderId == peerId) message.senderName else null,
                    avatarUrl = if (message.senderId == peerId) message.senderAvatarUrl else null
                )
            }
        }
        val isIncoming = message.receiverId == myId
        val inActiveChat = AppNotificationHelper.activeChatPeerId == peerId
        val isDuplicate = existing?.lastMessage?.id == message.id
        val unreadCount = when {
            !isIncoming -> existing?.unreadCount ?: 0L
            message.read || inActiveChat -> 0L
            isDuplicate -> existing?.unreadCount ?: 0L
            else -> (existing?.unreadCount ?: 0L) + 1
        }
        val updated = ConversationDto(
            peer = peer,
            lastMessage = message,
            unreadCount = unreadCount,
            updatedAt = message.createdAt
        )
        val list = (listOf(updated) + existingList.filter { it.peer.id != peerId })
            .sortedByDescending { it.updatedAt.orEmpty() }
        _conversations.value = ConversationsState.Success(list)
    }

    private fun mergeMessage(message: PrivateMessageDto) {
        val state = _uiState.value as? UiState.Success ?: return
        val myId = TokenManager.userId
        val peerId = when {
            myId != null && message.senderId == myId -> message.receiverId
            myId != null && message.receiverId == myId -> message.senderId
            else -> return
        }
        if (state.peer.id != peerId) return
        if (state.messages.any { it.id == message.id }) return
        _uiState.value = state.copy(messages = state.messages + message)
    }

    private fun startChatPolling(peerId: Long) {
        pollJob?.cancel()
        pollJob = viewModelScope.launch {
            while (isActive) {
                delay(8_000)
                val state = _uiState.value as? UiState.Success ?: continue
                if (state.peer.id != peerId) continue
                refreshActiveChat()
            }
        }
    }

    override fun onCleared() {
        pollJob?.cancel()
        super.onCleared()
    }
}
