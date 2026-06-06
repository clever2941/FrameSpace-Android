package com.example.framespace

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class MovieTab {
    NOW_PLAYING,
    TOP500
}

data class MovieFilter(
    val region: String = "ALL",
    val genreId: Int? = null,
    val year: String? = null
)

class MovieHomeViewModel(
    private val repository: MovieRepository = MovieRepository(),
    private val pageSize: Long = DEFAULT_PAGE_SIZE
) : ViewModel() {

    sealed interface UiState {
        data object Loading : UiState
        data class Success(
            val data: List<MovieEntity>,
            val total: Long,
            val loadingMore: Boolean = false,
            val hasMore: Boolean = false
        ) : UiState
        data class Error(val msg: String) : UiState
    }

    private val _currentTab = MutableStateFlow(MovieTab.NOW_PLAYING)
    val currentTab: StateFlow<MovieTab> = _currentTab.asStateFlow()

    private val _filter = MutableStateFlow(MovieFilter())
    val filter: StateFlow<MovieFilter> = _filter.asStateFlow()

    private val _genres = MutableStateFlow<List<GenreDto>>(emptyList())
    val genres: StateFlow<List<GenreDto>> = _genres.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _uiState = MutableStateFlow<UiState>(UiState.Loading)
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    private var searchDebounceJob: Job? = null
    private var pageLoadJob: Job? = null
    private var currentPage = 0L

    init {
        loadGenres()
        loadPage(0)
    }

    fun selectTab(tab: MovieTab) {
        if (_currentTab.value == tab) return
        _currentTab.value = tab
        if (_searchQuery.value.isBlank()) {
            loadPage(0)
        }
    }

    fun updateRegion(region: String) {
        _filter.value = _filter.value.copy(region = region)
        if (_searchQuery.value.isBlank()) loadPage(0)
    }

    fun updateGenre(genreId: Int?) {
        _filter.value = _filter.value.copy(genreId = genreId)
        if (_searchQuery.value.isBlank()) loadPage(0)
    }

    fun updateYear(year: String?) {
        _filter.value = _filter.value.copy(year = year)
        if (_searchQuery.value.isBlank()) loadPage(0)
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
        searchDebounceJob?.cancel()
        if (query.isBlank()) {
            loadPage(0)
            return
        }
        searchDebounceJob = viewModelScope.launch {
            delay(400)
            loadPage(0)
        }
    }

    fun clearSearch() {
        updateSearchQuery("")
    }

    fun loadPage(page: Long = 0) {
        pageLoadJob?.cancel()
        currentPage = page
        pageLoadJob = viewModelScope.launch {
            if (page == 0L) {
                _uiState.value = UiState.Loading
            } else {
                val current = _uiState.value
                if (current is UiState.Success) {
                    _uiState.value = current.copy(loadingMore = true)
                }
            }
            try {
                val pageData = withContext(Dispatchers.IO) { fetchMoviePage(page) }
                val merged = if (page == 0L) {
                    pageData.records
                } else {
                    val prev = (_uiState.value as? UiState.Success)?.data.orEmpty()
                    (prev + pageData.records).distinctBy { it.id ?: it.tmdbId }
                }
                val hasMore = pageData.records.isNotEmpty() &&
                    (page + 1) * pageSize < pageData.total
                _uiState.value = UiState.Success(
                    data = merged,
                    total = pageData.total,
                    loadingMore = false,
                    hasMore = hasMore
                )
                currentPage = page
            } catch (e: ApiException) {
                if (page == 0L) {
                    _uiState.value = UiState.Error(e.message ?: "加载失败")
                } else {
                    restoreAfterLoadMoreFailed()
                }
            } catch (e: NetworkException) {
                if (page == 0L) {
                    _uiState.value = UiState.Error(e.message)
                } else {
                    restoreAfterLoadMoreFailed()
                }
            } catch (e: Exception) {
                if (page == 0L) {
                    _uiState.value = UiState.Error(e.message ?: "加载电影列表失败")
                } else {
                    restoreAfterLoadMoreFailed()
                }
            }
        }
    }

    fun loadMore() {
        val state = _uiState.value
        if (state !is UiState.Success || state.loadingMore || !state.hasMore) return
        loadPage(currentPage + 1)
    }

    /** 兼容旧调用 */
    fun loadMovies(page: Long = 0) = loadPage(page)

    private suspend fun fetchMoviePage(page: Long): MoviePageDto {
        val query = _searchQuery.value.trim()
        if (query.isNotEmpty()) {
            return repository.searchMovies(query, page, pageSize)
        }
        val filterValue = _filter.value
        return when (_currentTab.value) {
            MovieTab.NOW_PLAYING -> repository.getNowPlaying(
                page = page,
                pageSize = pageSize,
                region = filterValue.region,
                genreId = filterValue.genreId,
                year = filterValue.year
            )
            MovieTab.TOP500 -> repository.getTop500(
                page = page,
                pageSize = pageSize,
                genreId = filterValue.genreId,
                year = filterValue.year
            )
        }
    }

    private fun restoreAfterLoadMoreFailed() {
        val current = _uiState.value
        if (current is UiState.Success) {
            _uiState.value = current.copy(loadingMore = false)
        }
    }

    private fun loadGenres() {
        viewModelScope.launch {
            try {
                val list = withContext(Dispatchers.IO) { repository.getGenres() }
                _genres.value = list
            } catch (_: Exception) {
            }
        }
    }
}
