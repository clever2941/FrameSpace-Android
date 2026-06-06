package com.example.framespace

import com.example.framespace.network.RetrofitClient

class SocialRepository(
    private val apiService: ApiService = RetrofitClient.apiService
) {
    suspend fun getMovieDetail(movieId: Long): MovieDetailDto =
        fetchApi { apiService.getMovieDetailFull(movieId) }

    suspend fun postComment(movieId: Long, content: String, parentCommentId: Long? = null): CommentDto =
        fetchApi { apiService.postComment(movieId, PostCommentRequest(content, parentCommentId)) }

    suspend fun likeComment(commentId: Long): CommentDto =
        fetchApi { apiService.likeComment(commentId) }

    suspend fun deleteComment(commentId: Long) {
        fetchApi { apiService.deleteComment(commentId) }
    }

    suspend fun toggleMovieLike(movieId: Long): Pair<Boolean, Long> {
        val data = fetchApi { apiService.toggleMovieLike(movieId) }
        @Suppress("UNCHECKED_CAST")
        val liked = data["liked"] as? Boolean ?: false
        val count = (data["likeCount"] as? Number)?.toLong() ?: 0L
        return liked to count
    }

    suspend fun toggleFavorite(movieId: Long): Boolean {
        val data = fetchApi { apiService.toggleFavorite(movieId) }
        return data.favorited
    }

    suspend fun getFavorites(): List<FavoriteMovieDto> =
        fetchApi { apiService.getFavorites() }

    suspend fun getHistory(): List<MovieEntity> =
        fetchApi { apiService.getHistory() }
}
