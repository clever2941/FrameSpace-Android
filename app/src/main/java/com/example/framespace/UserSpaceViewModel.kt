package com.example.framespace

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.framespace.network.TokenManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class UserSpaceViewModel(
    private val userRepository: UserRepository = UserRepository(),
    private val friendRepository: FriendRepository = FriendRepository()
) : ViewModel() {

    sealed interface UiState {
        data object Loading : UiState
        data class Success(val space: UserSpaceDto) : UiState
        data class Error(val msg: String) : UiState
    }

    private val _uiState = MutableStateFlow<UiState>(UiState.Loading)
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    private var loadedUserId: Long = -1L

    fun load(userId: Long, force: Boolean = false) {
        if (userId <= 0) {
            _uiState.value = UiState.Error("用户不存在")
            return
        }
        if (!force && loadedUserId == userId && _uiState.value is UiState.Success) return
        loadedUserId = userId
        viewModelScope.launch {
            _uiState.value = UiState.Loading
            try {
                val space = withContext(Dispatchers.IO) {
                    userRepository.getUserSpace(userId)
                }
                _uiState.value = UiState.Success(space)
            } catch (e: Exception) {
                _uiState.value = UiState.Error(e.message ?: "加载用户空间失败")
            }
        }
    }

    fun refresh() {
        if (loadedUserId > 0) load(loadedUserId, force = true)
    }

    fun saveProfile(nickname: String, bio: String) {
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    userRepository.updateProfile(
                        UpdateProfileRequest(
                            nickname = nickname.trim(),
                            bio = bio.trim()
                        )
                    )
                }
                refresh()
            } catch (e: Exception) {
                _uiState.value = UiState.Error(e.message ?: "保存失败")
            }
        }
    }

    fun sendFriendRequest(targetUserId: Long) {
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) { friendRepository.sendFriendRequest(targetUserId) }
                refresh()
            } catch (e: Exception) {
                _uiState.value = UiState.Error(e.message ?: "发送好友申请失败")
            }
        }
    }

    fun acceptFriendRequest(requestId: Long) {
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) { friendRepository.acceptFriendRequest(requestId) }
                refresh()
            } catch (e: Exception) {
                _uiState.value = UiState.Error(e.message ?: "操作失败")
            }
        }
    }

    fun uploadAvatar(context: Context, uri: Uri) {
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    userRepository.uploadAvatar(context, uri)
                }
                refresh()
            } catch (e: Exception) {
                _uiState.value = UiState.Error(e.message ?: "头像上传失败")
            }
        }
    }
}
