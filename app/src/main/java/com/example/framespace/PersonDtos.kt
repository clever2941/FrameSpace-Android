package com.example.framespace

import com.google.gson.annotations.SerializedName

data class PersonFilmographyDto(
    @SerializedName("personId")
    val personId: Int,
    @SerializedName("personName")
    val personName: String,
    @SerializedName("photoUrl")
    val photoUrl: String?,
    @SerializedName("kind")
    val kind: String,
    @SerializedName("sort")
    val sort: String,
    @SerializedName("movies")
    val movies: List<PersonMovieDto>,
    @SerializedName("total")
    val total: Long = 0,
    @SerializedName("page")
    val page: Long = 0,
    @SerializedName("size")
    val size: Long = DEFAULT_PAGE_SIZE
)

data class PersonMovieDto(
    @SerializedName("tmdbId")
    val tmdbId: Int,
    @SerializedName("localId")
    val localId: Long?,
    @SerializedName("title")
    val title: String,
    @SerializedName("originalTitle")
    val originalTitle: String?,
    @SerializedName("posterUrl")
    val posterUrl: String?,
    @SerializedName("rating")
    val rating: Double,
    @SerializedName("releaseYear")
    val releaseYear: String?,
    @SerializedName("creditRole")
    val creditRole: String
)

data class EnsureMovieDto(
    @SerializedName("id")
    val id: Long,
    @SerializedName("tmdbId")
    val tmdbId: Int
)
