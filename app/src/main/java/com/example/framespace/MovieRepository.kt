package com.example.framespace

import com.example.framespace.network.RetrofitClient

class MovieRepository(
    private val apiService: ApiService = RetrofitClient.apiService
) {

    suspend fun getNowPlaying(
        page: Long = 0,
        pageSize: Long = DEFAULT_PAGE_SIZE,
        region: String = "ALL",
        genreId: Int? = null,
        year: String? = null
    ): MoviePageDto {
        return fetchApi { apiService.getNowPlaying(page, pageSize, region, genreId, year) }
    }

    suspend fun getTop500(
        page: Long = 0,
        pageSize: Long = DEFAULT_PAGE_SIZE,
        genreId: Int? = null,
        year: String? = null
    ): MoviePageDto {
        return fetchApi { apiService.getTop500(page, pageSize, genreId, year) }
    }

    suspend fun getGenres(): List<GenreDto> {
        return fetchApi { apiService.getGenres() }
    }

    suspend fun searchMovies(
        query: String,
        page: Long = 0,
        pageSize: Long = DEFAULT_PAGE_SIZE
    ): MoviePageDto {
        return fetchApi { apiService.searchMovies(query, page, pageSize) }
    }

    suspend fun ensureMovie(tmdbId: Int): Long {
        return fetchApi { apiService.ensureMovie(tmdbId) }.id
    }

    suspend fun getPersonMovies(
        personId: Int,
        kind: String,
        sort: String,
        page: Long = 0,
        pageSize: Long = DEFAULT_PAGE_SIZE
    ): PersonFilmographyDto {
        return fetchApi { apiService.getPersonMovies(personId, kind, sort, page, pageSize) }
    }
}

class ApiException(
    val code: Int,
    override val message: String
) : Exception(message)

class NetworkException(
    override val message: String,
    override val cause: Throwable? = null
) : Exception(message, cause)
