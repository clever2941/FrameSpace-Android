package com.example.framespace

import com.example.framespace.network.ImageUrlUtil

fun MovieEntity.toMovie(): Movie = Movie(
    id = id?.toString().orEmpty(),
    tmdbId = tmdbId,
    title = title.orEmpty(),
    englishName = originalTitle.orEmpty(),
    rating = rating ?: 0.0,
    posterUrl = ImageUrlUtil.resolve(posterUrl, ImageUrlUtil.ImageType.POSTER),
    backdropUrl = ImageUrlUtil.resolve(backdropUrl, ImageUrlUtil.ImageType.BACKDROP),
    intro = summary.orEmpty(),
    year = releaseYear.orEmpty(),
    region = region.orEmpty(),
    genres = genres.orEmpty(),
    rankNum = rankNum,
    runtime = runtime,
    director = director.orEmpty(),
    castList = castList.orEmpty()
)

fun List<MovieEntity>.toMovies(): List<Movie> = map { it.toMovie() }
