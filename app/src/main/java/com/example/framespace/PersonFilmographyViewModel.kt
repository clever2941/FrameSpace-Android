package com.example.framespace

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class PersonFilmographyViewModel(
    private val repository: MovieRepository = MovieRepository(),
    private val pageSize: Long = DEFAULT_PAGE_SIZE
) : ViewModel() {

    sealed interface UiState {
        data object Loading : UiState
        data class Success(
            val personId: Int,
            val personName: String,
            val photoUrl: String?,
            val kind: String,
            val sort: String,
            val total: Long,
            val movies: List<PersonMovieDto>,
            val loadingMore: Boolean = false,
            val hasMore: Boolean = false
        ) : UiState
        data class Error(val msg: String) : UiState
    }

    private val _uiState = MutableStateFlow<UiState>(UiState.Loading)
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    private var currentPersonId: Int = -1
    private var currentKind: String = "cast"
    private var currentSort: String = "rating"
    private var currentPage = 0L
    private var pageLoadJob: Job? = null

    fun load(personId: Int, kind: String, sort: String = currentSort, force: Boolean = false) {
        loadPage(personId, kind, sort, page = 0, force = force)
    }

    fun loadMore() {
        val state = _uiState.value
        if (state !is UiState.Success || state.loadingMore || !state.hasMore) return
        loadPage(state.personId, state.kind, state.sort, page = currentPage + 1)
    }

    fun changeSort(sort: String) {
        if (currentPersonId <= 0) return
        loadPage(currentPersonId, currentKind, sort, page = 0, force = true)
    }

    private fun loadPage(
        personId: Int,
        kind: String,
        sort: String,
        page: Long,
        force: Boolean = false
    ) {
        if (!force && page == 0L && currentPersonId == personId && currentKind == kind &&
            currentSort == sort && _uiState.value is UiState.Success
        ) {
            return
        }
        currentPersonId = personId
        currentKind = kind
        currentSort = sort
        currentPage = page

        pageLoadJob?.cancel()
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
                val data = withContext(Dispatchers.IO) {
                    repository.getPersonMovies(personId, kind, sort, page, pageSize)
                }
                val merged = if (page == 0L) {
                    data.movies
                } else {
                    val prev = (_uiState.value as? UiState.Success)?.movies.orEmpty()
                    (prev + data.movies).distinctBy { it.tmdbId }
                }
                val hasMore = data.movies.isNotEmpty() &&
                    (page + 1) * pageSize < data.total
                _uiState.value = UiState.Success(
                    personId = data.personId,
                    personName = data.personName,
                    photoUrl = data.photoUrl,
                    kind = data.kind,
                    sort = data.sort,
                    total = data.total,
                    movies = merged,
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
                    _uiState.value = UiState.Error(e.message ?: "加载作品列表失败")
                } else {
                    restoreAfterLoadMoreFailed()
                }
            }
        }
    }

    private fun restoreAfterLoadMoreFailed() {
        val current = _uiState.value
        if (current is UiState.Success) {
            _uiState.value = current.copy(loadingMore = false)
        }
    }
}
