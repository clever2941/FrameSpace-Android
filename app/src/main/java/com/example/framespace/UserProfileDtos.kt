package com.example.framespace

import com.google.gson.annotations.SerializedName

data class UserProfileDto(
    @SerializedName("id")
    val id: Long,
    @SerializedName("username")
    val username: String,
    @SerializedName("nickname")
    val nickname: String?,
    @SerializedName("avatarUrl")
    val avatarUrl: String?,
    @SerializedName("bio")
    val bio: String?,
    @SerializedName("isSelf")
    val isSelf: Boolean = false
) {
    val displayName: String get() = nickname?.takeIf { it.isNotBlank() } ?: username
}

data class UpdateProfileRequest(
    @SerializedName("nickname")
    val nickname: String? = null,
    @SerializedName("avatarUrl")
    val avatarUrl: String? = null,
    @SerializedName("bio")
    val bio: String? = null
)

data class UserCommentItemDto(
    @SerializedName("id")
    val id: Long,
    @SerializedName("movieId")
    val movieId: Long,
    @SerializedName("movieTitle")
    val movieTitle: String,
    @SerializedName("content")
    val content: String,
    @SerializedName("likeCount")
    val likeCount: Int,
    @SerializedName("createdAt")
    val createdAt: String
)

data class UserSpaceDto(
    @SerializedName("profile")
    val profile: UserProfileDto,
    @SerializedName("comments")
    val comments: List<UserCommentItemDto>,
    @SerializedName("favorites")
    val favorites: List<FavoriteMovieDto>,
    @SerializedName("friendshipStatus")
    val friendshipStatus: String? = null,
    @SerializedName("friendRequestId")
    val friendRequestId: Long? = null
)

data class FavoriteToggleDto(
    @SerializedName("favorited")
    val favorited: Boolean
)

data class AvatarUploadDto(
    @SerializedName("avatarUrl")
    val avatarUrl: String
)
