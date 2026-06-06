package com.example.framespace

import com.google.gson.annotations.SerializedName

data class FriendUserDto(
    @SerializedName("id") val id: Long,
    @SerializedName("username") val username: String,
    @SerializedName("nickname") val nickname: String? = null,
    @SerializedName("avatarUrl") val avatarUrl: String? = null
) {
    val displayName: String get() = nickname?.takeIf { it.isNotBlank() } ?: username
}

data class FriendRequestDto(
    @SerializedName("id") val id: Long,
    @SerializedName("fromUser") val fromUser: FriendUserDto,
    @SerializedName("createdAt") val createdAt: String
)

data class FriendshipStatusDto(
    @SerializedName("status") val status: String,
    @SerializedName("requestId") val requestId: Long? = null
)

data class PrivateMessageDto(
    @SerializedName("id") val id: Long,
    @SerializedName("senderId") val senderId: Long,
    @SerializedName("receiverId") val receiverId: Long,
    @SerializedName("messageType") val messageType: String,
    @SerializedName("content") val content: String? = null,
    @SerializedName("movieId") val movieId: Long? = null,
    @SerializedName("movieTitle") val movieTitle: String? = null,
    @SerializedName("moviePosterUrl") val moviePosterUrl: String? = null,
    @SerializedName("read") val read: Boolean,
    @SerializedName("createdAt") val createdAt: String,
    @SerializedName("senderName") val senderName: String,
    @SerializedName("senderAvatarUrl") val senderAvatarUrl: String? = null
) {
    val preview: String
        get() = when (messageType) {
            "MOVIE_PUSH" -> "推荐电影《${movieTitle.orEmpty()}》"
            else -> content.orEmpty()
        }
}

data class ConversationDto(
    @SerializedName("peer") val peer: FriendUserDto,
    @SerializedName("lastMessage") val lastMessage: PrivateMessageDto? = null,
    @SerializedName("unreadCount") val unreadCount: Long,
    @SerializedName("updatedAt") val updatedAt: String? = null
)

data class SendMessageRequest(
    @SerializedName("receiverId") val receiverId: Long,
    @SerializedName("content") val content: String
)

data class PushMovieRequest(
    @SerializedName("friendIds") val friendIds: List<Long>,
    @SerializedName("message") val message: String? = null
)

data class PushMovieResultDto(
    @SerializedName("sentCount") val sentCount: Int
)

data class DmUnreadCountDto(
    @SerializedName("count") val count: Long
)
