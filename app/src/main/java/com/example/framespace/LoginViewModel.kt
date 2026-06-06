package com.example.framespace

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class LoginViewModel(
    private val authRepository: AuthRepository = AuthRepository()
) : ViewModel() {

    sealed interface UiState {
        data object Idle : UiState
        data object Loading : UiState
        data class Success(val msg: String) : UiState
        data class Error(val msg: String) : UiState
    }

    private val _uiState = MutableStateFlow<UiState>(UiState.Idle)
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    fun login(username: String, password: String, onSuccess: () -> Unit) {
        if (username.isBlank() || password.isBlank()) {
            _uiState.value = UiState.Error("用户名和密码不能为空")
            return
        }
        if (password.length < 6) {
            _uiState.value = UiState.Error("密码长度不能小于 6 位")
            return
        }

        viewModelScope.launch {
            _uiState.value = UiState.Loading
            try {
                withContext(Dispatchers.IO) {
                    authRepository.login(username.trim(), password)
                }
                _uiState.value = UiState.Idle
                onSuccess()
            } catch (e: ApiException) {
                _uiState.value = UiState.Error(e.message ?: "登录失败")
            } catch (e: NetworkException) {
                _uiState.value = UiState.Error(e.message)
            } catch (e: Exception) {
                _uiState.value = UiState.Error(e.message ?: "登录失败")
            }
        }
    }

    fun register(username: String, password: String) {
        if (username.isBlank() || password.isBlank()) {
            _uiState.value = UiState.Error("用户名和密码不能为空")
            return
        }
        if (password.length < 6) {
            _uiState.value = UiState.Error("密码长度不能小于 6 位")
            return
        }

        viewModelScope.launch {
            _uiState.value = UiState.Loading
            try {
                val message = withContext(Dispatchers.IO) {
                    authRepository.register(username.trim(), password)
                }
                _uiState.value = UiState.Success(message.ifBlank { "注册成功，请登录" })
            } catch (e: ApiException) {
                _uiState.value = UiState.Error(e.message ?: "注册失败")
            } catch (e: NetworkException) {
                _uiState.value = UiState.Error(e.message)
            } catch (e: Exception) {
                _uiState.value = UiState.Error(e.message ?: "注册失败")
            }
        }
    }

    fun clearMessage() {
        when (_uiState.value) {
            is UiState.Error, is UiState.Success -> _uiState.value = UiState.Idle
            else -> Unit
        }
    }
}
