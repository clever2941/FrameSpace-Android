package com.example.framespace

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.framespace.network.CommentWebSocketClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MovieDetailViewModel(
    private val socialRepository: SocialRepository = SocialRepository(),
    private val friendRepository: FriendRepository = FriendRepository()
) : ViewModel() {

    sealed interface UiState {
        data object Loading : UiState
        data class Success(val detail: MovieDetailDto) : UiState
        data class Error(val msg: String) : UiState
    }

    private val _uiState = MutableStateFlow<UiState>(UiState.Loading)
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    private var webSocketClient: CommentWebSocketClient? = null
    private var currentMovieId: Long = -1L

    private val _pushFriends = MutableStateFlow<List<FriendUserDto>>(emptyList())
    val pushFriends: StateFlow<List<FriendUserDto>> = _pushFriends.asStateFlow()

    private val _pushResult = MutableStateFlow<String?>(null)
    val pushResult: StateFlow<String?> = _pushResult.asStateFlow()

    fun loadMovie(movieId: Long, force: Boolean = false) {
        if (!force && currentMovieId == movieId && _uiState.value is UiState.Success) return
        currentMovieId = movieId
        viewModelScope.launch {
            _uiState.value = UiState.Loading
            try {
                val detail = withContext(Dispatchers.IO) {
                    socialRepository.getMovieDetail(movieId)
                }
                _uiState.value = UiState.Success(detail)
                connectWebSocket(movieId)
            } catch (e: ApiException) {
                _uiState.value = UiState.Error(e.message ?: "加载详情失败")
            } catch (e: NetworkException) {
                _uiState.value = UiState.Error(e.message)
            } catch (e: Exception) {
                _uiState.value = UiState.Error(e.message ?: "加载详情失败")
            }
        }
    }

    fun postComment(content: String, parentCommentId: Long? = null) {
        val movieId = currentMovieId
        if (movieId <= 0 || content.isBlank()) return
        viewModelScope.launch {
            try {
                val posted = withContext(Dispatchers.IO) {
                    socialRepository.postComment(movieId, content, parentCommentId)
                }
                mergeIncomingComment(posted)
            } catch (e: Exception) {
                val state = _uiState.value
                if (state is UiState.Error) return@launch
                _uiState.value = UiState.Error(e.message ?: "发送评论失败")
            }
        }
    }

    fun toggleMovieLike() {
        val movieId = currentMovieId
        if (movieId <= 0) return
        viewModelScope.launch {
            try {
                val (liked, count) = withContext(Dispatchers.IO) {
                    socialRepository.toggleMovieLike(movieId)
                }
                updateDetail { it.copy(likedByMe = liked, movieLikeCount = count) }
            } catch (_: Exception) {
            }
        }
    }

    fun toggleFavorite(onChanged: () -> Unit = {}) {
        val movieId = currentMovieId
        if (movieId <= 0) return
        viewModelScope.launch {
            try {
                val favorited = withContext(Dispatchers.IO) {
                    socialRepository.toggleFavorite(movieId)
                }
                updateDetail { it.copy(favoritedByMe = favorited) }
                onChanged()
            } catch (e: Exception) {
                val state = _uiState.value
                if (state is UiState.Success) {
                    _uiState.value = UiState.Error(e.message ?: "收藏操作失败")
                }
            }
        }
    }

    fun loadPushFriends() {
        viewModelScope.launch {
            try {
                val friends = withContext(Dispatchers.IO) { friendRepository.listFriends() }
                _pushFriends.value = friends
            } catch (_: Exception) {
                _pushFriends.value = emptyList()
            }
        }
    }

    fun pushMovieToFriends(friendIds: List<Long>, message: String?) {
        val movieId = currentMovieId
        if (movieId <= 0 || friendIds.isEmpty()) return
        viewModelScope.launch {
            try {
                val result = withContext(Dispatchers.IO) {
                    friendRepository.pushMovie(movieId, friendIds, message)
                }
                _pushResult.value = "已推送给 ${result.sentCount} 位好友"
            } catch (e: Exception) {
                _pushResult.value = e.message ?: "推送失败"
            }
        }
    }

    fun clearPushResult() {
        _pushResult.value = null
    }

    fun deleteComment(commentId: Long) {
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    socialRepository.deleteComment(commentId)
                }
                updateDetail { detail -> removeComment(detail, commentId) }
            } catch (e: Exception) {
                val state = _uiState.value
                if (state is UiState.Success) {
                    _uiState.value = UiState.Error(e.message ?: "删除评论失败")
                }
            }
        }
    }

    fun likeComment(commentId: Long) {
        viewModelScope.launch {
            try {
                val updated = withContext(Dispatchers.IO) {
                    socialRepository.likeComment(commentId)
                }
                updateDetail { detail ->
                    detail.copy(
                        comments = detail.comments.map { root ->
                            when {
                                root.id == commentId -> updated
                                else -> root.copy(
                                    replies = root.replies.map { reply ->
                                        if (reply.id == commentId) updated else reply
                                    }
                                )
                            }
                        }
                    )
                }
            } catch (_: Exception) {
            }
        }
    }

    private fun connectWebSocket(movieId: Long) {
        webSocketClient?.disconnect()
        webSocketClient = CommentWebSocketClient { comment ->
            updateDetail { detail -> mergeComment(detail, comment) }
        }.also { it.connect(movieId) }
    }

    private fun mergeIncomingComment(comment: CommentDto) {
        updateDetail { detail -> mergeComment(detail, comment) }
    }

    private fun mergeComment(detail: MovieDetailDto, incoming: CommentDto): MovieDetailDto {
        if (detail.comments.any { it.id == incoming.id } ||
            detail.comments.any { root -> root.replies.any { it.id == incoming.id } }
        ) {
            return detail
        }
        val parentId = incoming.parentCommentId
        if (parentId == null) {
            return detail.copy(comments = listOf(incoming) + detail.comments)
        }
        return detail.copy(
            comments = detail.comments.map { root ->
                if (root.id == parentId) root.copy(replies = root.replies + incoming)
                else root
            }
        )
    }

    private fun removeComment(detail: MovieDetailDto, commentId: Long): MovieDetailDto {
        val updatedRoots = detail.comments.mapNotNull { root ->
            when {
                root.id == commentId -> null
                root.replies.any { it.id == commentId } ->
                    root.copy(replies = root.replies.filter { it.id != commentId })
                else -> root
            }
        }
        return detail.copy(comments = updatedRoots)
    }

    private fun updateDetail(transform: (MovieDetailDto) -> MovieDetailDto) {
        val state = _uiState.value
        if (state is UiState.Success) {
            _uiState.value = UiState.Success(transform(state.detail))
        }
    }

    override fun onCleared() {
        webSocketClient?.disconnect()
        super.onCleared()
    }
}
