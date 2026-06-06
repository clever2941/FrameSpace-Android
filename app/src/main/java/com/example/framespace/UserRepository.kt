package com.example.framespace

import android.content.Context
import android.net.Uri
import com.example.framespace.network.RetrofitClient
import com.example.framespace.network.TokenManager
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody

class UserRepository(
    private val apiService: ApiService = RetrofitClient.apiService
) {
    suspend fun refreshSession() {
        val profile = fetchApi { apiService.getMyProfile() }
        TokenManager.saveSession(TokenManager.token, profile.id)
    }

    suspend fun getMyProfile(): UserProfileDto =
        fetchApi { apiService.getMyProfile() }

    suspend fun getUserSpace(userId: Long): UserSpaceDto =
        fetchApi { apiService.getUserSpace(userId) }

    suspend fun updateProfile(request: UpdateProfileRequest): UserProfileDto =
        fetchApi { apiService.updateProfile(request) }

    suspend fun getNotifications(): List<NotificationDto> =
        fetchApi { apiService.getNotifications() }

    suspend fun getUnreadNotificationCount(): Long =
        fetchApi { apiService.getUnreadNotificationCount() }.count

    suspend fun markNotificationRead(id: Long) {
        fetchApi { apiService.markNotificationRead(id) }
    }

    suspend fun markAllNotificationsRead() {
        fetchApi { apiService.markAllNotificationsRead() }
    }

    suspend fun uploadAvatar(context: Context, uri: Uri): String {
        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: throw IllegalArgumentException("无法读取图片")
        val mime = context.contentResolver.getType(uri) ?: "image/jpeg"
        val body = bytes.toRequestBody(mime.toMediaTypeOrNull())
        val part = MultipartBody.Part.createFormData("file", "avatar.jpg", body)
        return fetchApi { apiService.uploadAvatar(part) }.avatarUrl
    }
}
