package com.example.framespace

data class Movie(
    val id: String,
    val tmdbId: Int?,
    val title: String,
    val englishName: String,
    val rating: Double,
    val posterUrl: String,
    val backdropUrl: String,
    val intro: String,
    val year: String,
    val region: String,
    val genres: String,
    val rankNum: Int?,
    val runtime: Int?,
    val director: String,
    val castList: String
)
