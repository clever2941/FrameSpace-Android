package com.example.framespace

import com.google.gson.annotations.SerializedName

data class MovieEntity(
    @SerializedName("id")
    val id: Long?,
    @SerializedName("tmdbId")
    val tmdbId: Int?,
    @SerializedName("title")
    val title: String?,
    @SerializedName("originalTitle")
    val originalTitle: String?,
    @SerializedName("posterUrl")
    val posterUrl: String?,
    @SerializedName("backdropUrl")
    val backdropUrl: String?,
    @SerializedName("rating")
    val rating: Double?,
    @SerializedName("summary")
    val summary: String?,
    @SerializedName("releaseYear")
    val releaseYear: String?,
    @SerializedName("category")
    val category: String?,
    @SerializedName("region")
    val region: String?,
    @SerializedName("genres")
    val genres: String?,
    @SerializedName("genreIds")
    val genreIds: String?,
    @SerializedName("rankNum")
    val rankNum: Int?,
    @SerializedName("runtime")
    val runtime: Int?,
    @SerializedName("director")
    val director: String?,
    @SerializedName("castList")
    val castList: String?
)

data class MoviePageDto(
    @SerializedName("records")
    val records: List<MovieEntity>,
    @SerializedName("total")
    val total: Long,
    @SerializedName("page")
    val page: Long,
    @SerializedName("size")
    val size: Long
)

data class GenreDto(
    @SerializedName("id")
    val id: Int,
    @SerializedName("name")
    val name: String
)

data class ApiResult<T>(
    @SerializedName("code")
    val code: Int,
    @SerializedName("msg")
    val msg: String,
    @SerializedName("data")
    val data: T?
) {
    val isSuccess: Boolean get() = code == 200
}
