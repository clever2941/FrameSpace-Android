package com.example.framespace

data class Movie(
    val id: String,
    val title: String,
    val englishName: String,
    val rating: Double,
    val posterUrl: String,
    val intro: String,
    val year: String
)

object MockData {
    val movies: List<Movie> = listOf(
        Movie(
            id = "m001",
            title = "星际穿越",
            englishName = "Interstellar",
            rating = 9.4,
            posterUrl = "https://images.unsplash.com/photo-1534447677768-be436bb09401?w=500&q=80",
            intro = "爱是一种力量，能让我们超越时空的维度来感知它的存在。",
            year = "2014"
        ),
        Movie(
            id = "m002",
            title = "流浪地球",
            englishName = "The Wandering Earth",
            rating = 7.9,
            posterUrl = "https://images.unsplash.com/photo-1446776811953-b23d57bd21aa?w=500&q=80",
            intro = "希望，是这个时代像钻石一样珍贵的东西。",
            year = "2019"
        ),
        Movie(
            id = "m003",
            title = "肖申克的救赎",
            englishName = "The Shawshank Redemption",
            rating = 9.7,
            posterUrl = "https://images.unsplash.com/photo-1534294228306-bd54eb9a7ba8?w=500&q=80",
            intro = "希望让人自由。",
            year = "1994"
        ),
        Movie(
            id = "m004",
            title = "楚门的世界",
            englishName = "The Truman Show",
            rating = 9.4,
            posterUrl = "https://images.unsplash.com/photo-1585647347384-2593bc35786b?w=500&q=80",
            intro = "如果再也不能见到你，祝你早安，午安，晚安。",
            year = "1998"
        ),
        Movie(
            id = "m005",
            title = "盗梦空间",
            englishName = "Inception",
            rating = 9.4,
            posterUrl = "https://images.unsplash.com/photo-1618519764620-7403abdbdf9c?w=500&q=80",
            intro = "既然做梦，就做大点。",
            year = "2010"
        ),
        Movie(
            id = "m006",
            title = "千与千寻",
            englishName = "Spirited Away",
            rating = 9.4,
            posterUrl = "https://images.unsplash.com/photo-1541562232579-512a21360020?w=500&q=80",
            intro = "人生就是一列开往坟墓的列车，路途上会有很多站。",
            year = "2001"
        ),
        Movie(
            id = "m007",
            title = "阿甘正传",
            englishName = "Forrest Gump",
            rating = 9.5,
            posterUrl = "https://images.unsplash.com/photo-1498622205843-cb9e8c9c0490?w=500&q=80",
            intro = "人生就像一盒巧克力，你永远不知道下一块会是什么味道。",
            year = "1994"
        ),
        Movie(
            id = "m008",
            title = "黑客帝国",
            englishName = "The Matrix",
            rating = 9.1,
            posterUrl = "https://images.unsplash.com/photo-1526374965328-7f61d4dc18c5?w=500&q=80",
            intro = "欢迎来到真实的世界。",
            year = "1999"
        )
    )
}