package com.example.framespace

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class ProfileViewModel(
    private val socialRepository: SocialRepository = SocialRepository()
) : ViewModel() {

    sealed interface UiState {
        data object Loading : UiState
        data class Success(
            val favorites: List<Movie>,
            val history: List<Movie>
        ) : UiState
        data class Error(val msg: String) : UiState
    }

    private val _uiState = MutableStateFlow<UiState>(UiState.Loading)
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            _uiState.value = UiState.Loading
            try {
                val favorites = withContext(Dispatchers.IO) {
                    socialRepository.getFavorites().map { it.movie.toMovie() }
                }
                val history = withContext(Dispatchers.IO) {
                    socialRepository.getHistory().toMovies()
                }
                _uiState.value = UiState.Success(favorites, history)
            } catch (e: Exception) {
                _uiState.value = UiState.Error(e.message ?: "加载失败")
            }
        }
    }
}
