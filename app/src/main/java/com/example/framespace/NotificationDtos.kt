package com.example.framespace

import com.google.gson.annotations.SerializedName

data class NotificationDto(
    @SerializedName("id")
    val id: Long,
    @SerializedName("type")
    val type: String,
    @SerializedName("actorId")
    val actorId: Long,
    @SerializedName("actorName")
    val actorName: String,
    @SerializedName("actorAvatarUrl")
    val actorAvatarUrl: String? = null,
    @SerializedName("commentId")
    val commentId: Long,
    @SerializedName("movieId")
    val movieId: Long? = null,
    @SerializedName("movieTitle")
    val movieTitle: String? = null,
    @SerializedName("preview")
    val preview: String? = null,
    @SerializedName("read")
    val read: Boolean,
    @SerializedName("createdAt")
    val createdAt: String
) {
    val summary: String
        get() = when (type) {
            "COMMENT_LIKE" -> "$actorName 赞了你的评论"
            "COMMENT_REPLY" -> "$actorName 回复了你：${preview.orEmpty()}"
            else -> "$actorName 与你互动"
        }
}

data class UnreadCountDto(
    @SerializedName("count")
    val count: Long
)
