package com.example.framespace

import com.example.framespace.network.RetrofitClient

class FriendRepository(
    private val apiService: ApiService = RetrofitClient.apiService
) {
    suspend fun listFriends(): List<FriendUserDto> =
        fetchApi { apiService.listFriends() }

    suspend fun listIncomingRequests(): List<FriendRequestDto> =
        fetchApi { apiService.listIncomingFriendRequests() }

    suspend fun searchUsers(query: String): List<FriendUserDto> =
        fetchApi { apiService.searchUsers(query) }

    suspend fun sendFriendRequest(targetUserId: Long) {
        fetchApi { apiService.sendFriendRequest(targetUserId) }
    }

    suspend fun acceptFriendRequest(requestId: Long) {
        fetchApi { apiService.acceptFriendRequest(requestId) }
    }

    suspend fun rejectFriendRequest(requestId: Long) {
        fetchApi { apiService.rejectFriendRequest(requestId) }
    }

    suspend fun removeFriend(friendId: Long) {
        fetchApi { apiService.removeFriend(friendId) }
    }

    suspend fun listConversations(): List<ConversationDto> =
        fetchApi { apiService.listConversations() }

    suspend fun getMessages(peerId: Long): List<PrivateMessageDto> =
        fetchApi { apiService.getMessagesWith(peerId) }

    suspend fun sendMessage(receiverId: Long, content: String): PrivateMessageDto =
        fetchApi { apiService.sendPrivateMessage(SendMessageRequest(receiverId, content)) }

    suspend fun markConversationRead(peerId: Long) {
        fetchApi { apiService.markConversationRead(peerId) }
    }

    suspend fun getDmUnreadCount(): Long =
        fetchApi { apiService.getDmUnreadCount() }.count

    suspend fun pushMovie(movieId: Long, friendIds: List<Long>, message: String?): PushMovieResultDto =
        fetchApi { apiService.pushMovie(movieId, PushMovieRequest(friendIds, message)) }
}
