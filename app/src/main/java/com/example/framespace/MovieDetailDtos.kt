package com.example.framespace

import com.google.gson.annotations.SerializedName

data class MovieDetailDto(
    @SerializedName("movie")
    val movie: MovieEntity,
    @SerializedName("stills")
    val stills: List<String>,
    @SerializedName("directors")
    val directors: List<PersonDto>,
    @SerializedName("cast")
    val cast: List<PersonDto>,
    @SerializedName("reviews")
    val reviews: List<ReviewDto>,
    @SerializedName("comments")
    val comments: List<CommentDto>,
    @SerializedName("movieLikeCount")
    val movieLikeCount: Long,
    @SerializedName("likedByMe")
    val likedByMe: Boolean,
    @SerializedName("favoritedByMe")
    val favoritedByMe: Boolean
)

data class PersonDto(
    @SerializedName("id")
    val id: Int,
    @SerializedName("name")
    val name: String,
    @SerializedName("role")
    val role: String,
    @SerializedName("photoUrl")
    val photoUrl: String?
)

data class ReviewDto(
    @SerializedName("author")
    val author: String,
    @SerializedName("content")
    val content: String,
    @SerializedName("rating")
    val rating: Double?,
    @SerializedName("source")
    val source: String
)

data class CommentDto(
    @SerializedName("id")
    val id: Long,
    @SerializedName("userId")
    val userId: Long,
    @SerializedName("username")
    val username: String,
    @SerializedName("nickname")
    val nickname: String? = null,
    @SerializedName("avatarUrl")
    val avatarUrl: String? = null,
    @SerializedName("content")
    val content: String,
    @SerializedName("likeCount")
    val likeCount: Int,
    @SerializedName("likedByMe")
    val likedByMe: Boolean,
    @SerializedName("createdAt")
    val createdAt: String,
    @SerializedName("parentCommentId")
    val parentCommentId: Long? = null,
    @SerializedName("replyToUserId")
    val replyToUserId: Long? = null,
    @SerializedName("replyToUsername")
    val replyToUsername: String? = null,
    @SerializedName("replies")
    val replies: List<CommentDto> = emptyList()
)

data class PostCommentRequest(
    @SerializedName("content")
    val content: String,
    @SerializedName("parentCommentId")
    val parentCommentId: Long? = null
)

data class FavoriteMovieDto(
    @SerializedName("movie")
    val movie: MovieEntity,
    @SerializedName("favoritedAt")
    val favoritedAt: String
)
