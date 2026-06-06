package com.example.framespace

object PreviewSamples {
    val movie = Movie(
        id = "1",
        tmdbId = 157336,
        title = "星际穿越",
        englishName = "Interstellar",
        rating = 8.4,
        posterUrl = "https://image.tmdb.org/t/p/w500/gEU2QniE6E77NI6lCU6MxlNBvIx.jpg",
        backdropUrl = "https://image.tmdb.org/t/p/w780/xu9zaAevzQ5nnrsXN60J2ccUiGu.jpg",
        intro = "爱是一种可以超越时间与空间的维度，让我们感知其存在的力量。",
        year = "2014",
        region = "US",
        genres = "科幻,剧情,冒险",
        rankNum = 28,
        runtime = 169,
        director = "克里斯托弗·诺兰",
        castList = "马修·麦康纳,安妮·海瑟薇,杰西卡·查斯坦"
    )

    val movieEntity = MovieEntity(
        id = 1L,
        tmdbId = 157336,
        title = "星际穿越",
        originalTitle = "Interstellar",
        posterUrl = movie.posterUrl,
        backdropUrl = movie.backdropUrl,
        rating = 8.4,
        summary = movie.intro,
        releaseYear = "2014",
        category = "TOP500",
        region = "GLOBAL",
        genres = movie.genres,
        genreIds = "878,18,12",
        rankNum = 28,
        runtime = 169,
        director = movie.director,
        castList = movie.castList
    )
}
