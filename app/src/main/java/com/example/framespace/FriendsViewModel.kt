package com.example.framespace

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.framespace.network.SocialRealtimeEvent
import com.example.framespace.network.SocialRealtimeManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class FriendsViewModel(
    private val friendRepository: FriendRepository = FriendRepository()
) : ViewModel() {

    sealed interface UiState {
        data object Loading : UiState
        data class Success(
            val friends: List<FriendUserDto>,
            val requests: List<FriendRequestDto>,
            val searchResults: List<FriendUserDto>,
            val searchQuery: String
        ) : UiState
        data class Error(val msg: String) : UiState
    }

    private val _uiState = MutableStateFlow<UiState>(UiState.Loading)
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    private val _incomingRequestCount = MutableStateFlow(0)
    val incomingRequestCount: StateFlow<Int> = _incomingRequestCount.asStateFlow()

    private var pollJob: Job? = null

    init {
        viewModelScope.launch {
            SocialRealtimeManager.events.collect { event ->
                when (event) {
                    is SocialRealtimeEvent.FriendRequest -> {
                        prependRequest(event.request)
                        load(force = true)
                    }
                    is SocialRealtimeEvent.FriendsChanged -> load(force = true)
                    else -> Unit
                }
            }
        }
    }

    fun load(force: Boolean = false) {
        if (!force && _uiState.value is UiState.Success) return
        viewModelScope.launch {
            if (_uiState.value !is UiState.Success) {
                _uiState.value = UiState.Loading
            }
            reload()
        }
    }

    fun startPolling() {
        if (pollJob?.isActive == true) return
        pollJob = viewModelScope.launch {
            while (isActive) {
                delay(15_000)
                reload(quiet = true)
            }
        }
    }

    fun stopPolling() {
        pollJob?.cancel()
        pollJob = null
    }

    private suspend fun reload(quiet: Boolean = false) {
        try {
            val friends = withContext(Dispatchers.IO) { friendRepository.listFriends() }
            val requests = withContext(Dispatchers.IO) { friendRepository.listIncomingRequests() }
            val current = _uiState.value as? UiState.Success
            _incomingRequestCount.value = requests.size
            _uiState.value = UiState.Success(
                friends = friends,
                requests = requests,
                searchResults = current?.searchResults.orEmpty(),
                searchQuery = current?.searchQuery.orEmpty()
            )
        } catch (e: Exception) {
            if (!quiet) {
                _uiState.value = UiState.Error(e.message ?: "加载好友失败")
            }
        }
    }

    fun search(query: String) {
        viewModelScope.launch {
            val state = _uiState.value
            if (state !is UiState.Success) return@launch
            _uiState.value = state.copy(searchQuery = query)
            if (query.trim().length < 2) {
                _uiState.value = state.copy(searchQuery = query, searchResults = emptyList())
                return@launch
            }
            try {
                val results = withContext(Dispatchers.IO) { friendRepository.searchUsers(query.trim()) }
                val current = _uiState.value as? UiState.Success ?: return@launch
                _uiState.value = current.copy(searchResults = results)
            } catch (_: Exception) {
            }
        }
    }

    fun sendRequest(targetUserId: Long, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) { friendRepository.sendFriendRequest(targetUserId) }
                load(force = true)
                onDone()
            } catch (e: Exception) {
                _uiState.value = UiState.Error(e.message ?: "发送申请失败")
            }
        }
    }

    fun acceptRequest(requestId: Long) {
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) { friendRepository.acceptFriendRequest(requestId) }
                load(force = true)
            } catch (e: Exception) {
                _uiState.value = UiState.Error(e.message ?: "操作失败")
            }
        }
    }

    fun rejectRequest(requestId: Long) {
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) { friendRepository.rejectFriendRequest(requestId) }
                load(force = true)
            } catch (e: Exception) {
                _uiState.value = UiState.Error(e.message ?: "操作失败")
            }
        }
    }

    private fun prependRequest(request: FriendRequestDto) {
        val state = _uiState.value as? UiState.Success ?: return
        if (state.requests.any { it.id == request.id }) return
        _uiState.value = state.copy(requests = listOf(request) + state.requests)
        _incomingRequestCount.value = state.requests.size + 1
    }

    override fun onCleared() {
        stopPolling()
        super.onCleared()
    }
}
