package com.example.framespace

import com.example.framespace.network.RetrofitClient
import com.example.framespace.network.TokenManager

class AuthRepository(
    private val apiService: ApiService = RetrofitClient.apiService,
    private val userRepository: UserRepository = UserRepository()
) {

    suspend fun register(username: String, password: String): String {
        return fetchApi {
            apiService.register(AuthRequest(username = username, password = password))
        }
    }

    suspend fun login(username: String, password: String) {
        val token = fetchApi {
            apiService.login(AuthRequest(username = username, password = password))
        }
        TokenManager.saveToken(token)
        val profile = userRepository.getMyProfile()
        TokenManager.saveSession(token, profile.id)
    }
}
