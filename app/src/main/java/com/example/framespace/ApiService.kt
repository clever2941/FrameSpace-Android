package com.example.framespace

import okhttp3.MultipartBody
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.Query

interface ApiService {

    @POST("api/auth/login")
    suspend fun login(@Body request: AuthRequest): ApiResult<String>

    @POST("api/auth/register")
    suspend fun register(@Body request: AuthRequest): ApiResult<String>

    @GET("api/movies/now-playing")
    suspend fun getNowPlaying(
        @Query("page") page: Long,
        @Query("size") pageSize: Long,
        @Query("region") region: String,
        @Query("genreId") genreId: Int?,
        @Query("year") year: String?
    ): ApiResult<MoviePageDto>

    @GET("api/movies/top500")
    suspend fun getTop500(
        @Query("page") page: Long,
        @Query("size") pageSize: Long,
        @Query("genreId") genreId: Int?,
        @Query("year") year: String?
    ): ApiResult<MoviePageDto>

    @GET("api/movies/genres")
    suspend fun getGenres(): ApiResult<List<GenreDto>>

    @GET("api/movies/search")
    suspend fun searchMovies(
        @Query("q") query: String,
        @Query("page") page: Long,
        @Query("size") pageSize: Long
    ): ApiResult<MoviePageDto>

    @POST("api/movies/ensure/{tmdbId}")
    suspend fun ensureMovie(
        @Path("tmdbId") tmdbId: Int
    ): ApiResult<EnsureMovieDto>

    @GET("api/persons/{personId}/movies")
    suspend fun getPersonMovies(
        @Path("personId") personId: Int,
        @Query("kind") kind: String,
        @Query("sort") sort: String,
        @Query("page") page: Long,
        @Query("size") pageSize: Long
    ): ApiResult<PersonFilmographyDto>

    @GET("api/movies/{id}/detail")
    suspend fun getMovieDetailFull(
        @Path("id") id: Long
    ): ApiResult<MovieDetailDto>

    @GET("api/movies/{movieId}/comments")
    suspend fun getComments(
        @Path("movieId") movieId: Long
    ): ApiResult<List<CommentDto>>

    @POST("api/movies/{movieId}/comments")
    suspend fun postComment(
        @Path("movieId") movieId: Long,
        @Body body: PostCommentRequest
    ): ApiResult<CommentDto>

    @GET("api/user/notifications")
    suspend fun getNotifications(): ApiResult<List<NotificationDto>>

    @GET("api/user/notifications/unread-count")
    suspend fun getUnreadNotificationCount(): ApiResult<UnreadCountDto>

    @POST("api/user/notifications/{id}/read")
    suspend fun markNotificationRead(
        @Path("id") id: Long
    ): ApiResult<Unit>

    @POST("api/user/notifications/read-all")
    suspend fun markAllNotificationsRead(): ApiResult<Unit>

    @POST("api/comments/{commentId}/like")
    suspend fun likeComment(
        @Path("commentId") commentId: Long
    ): ApiResult<CommentDto>

    @DELETE("api/comments/{commentId}")
    suspend fun deleteComment(
        @Path("commentId") commentId: Long
    ): ApiResult<Unit>

    @POST("api/movies/{movieId}/like")
    suspend fun toggleMovieLike(
        @Path("movieId") movieId: Long
    ): ApiResult<Map<String, Any>>

    @POST("api/movies/{movieId}/favorite")
    suspend fun toggleFavorite(
        @Path("movieId") movieId: Long
    ): ApiResult<FavoriteToggleDto>

    @GET("api/user/favorites")
    suspend fun getFavorites(): ApiResult<List<FavoriteMovieDto>>

    @GET("api/user/history")
    suspend fun getHistory(): ApiResult<List<MovieEntity>>

    @GET("api/user/profile")
    suspend fun getMyProfile(): ApiResult<UserProfileDto>

    @PUT("api/user/profile")
    suspend fun updateProfile(
        @Body body: UpdateProfileRequest
    ): ApiResult<UserProfileDto>

    @Multipart
    @POST("api/user/avatar")
    suspend fun uploadAvatar(
        @Part file: MultipartBody.Part
    ): ApiResult<AvatarUploadDto>

    @GET("api/users/{userId}/space")
    suspend fun getUserSpace(
        @Path("userId") userId: Long
    ): ApiResult<UserSpaceDto>

    @GET("api/app/update/check")
    suspend fun checkAppUpdate(
        @Query("versionCode") versionCode: Int
    ): ApiResult<AppUpdateCheckDto>

    @GET("api/friends")
    suspend fun listFriends(): ApiResult<List<FriendUserDto>>

    @GET("api/friends/requests/incoming")
    suspend fun listIncomingFriendRequests(): ApiResult<List<FriendRequestDto>>

    @GET("api/friends/search")
    suspend fun searchUsers(@Query("q") query: String): ApiResult<List<FriendUserDto>>

    @POST("api/friends/request/{targetUserId}")
    suspend fun sendFriendRequest(@Path("targetUserId") targetUserId: Long): ApiResult<Unit>

    @POST("api/friends/requests/{requestId}/accept")
    suspend fun acceptFriendRequest(@Path("requestId") requestId: Long): ApiResult<Unit>

    @POST("api/friends/requests/{requestId}/reject")
    suspend fun rejectFriendRequest(@Path("requestId") requestId: Long): ApiResult<Unit>

    @DELETE("api/friends/{friendId}")
    suspend fun removeFriend(@Path("friendId") friendId: Long): ApiResult<Unit>

    @GET("api/messages/conversations")
    suspend fun listConversations(): ApiResult<List<ConversationDto>>

    @GET("api/messages/with/{peerId}")
    suspend fun getMessagesWith(@Path("peerId") peerId: Long): ApiResult<List<PrivateMessageDto>>

    @GET("api/messages/unread-count")
    suspend fun getDmUnreadCount(): ApiResult<DmUnreadCountDto>

    @POST("api/messages/send")
    suspend fun sendPrivateMessage(@Body body: SendMessageRequest): ApiResult<PrivateMessageDto>

    @POST("api/messages/with/{peerId}/read")
    suspend fun markConversationRead(@Path("peerId") peerId: Long): ApiResult<Unit>

    @POST("api/messages/movies/{movieId}/push")
    suspend fun pushMovie(
        @Path("movieId") movieId: Long,
        @Body body: PushMovieRequest
    ): ApiResult<PushMovieResultDto>
}
