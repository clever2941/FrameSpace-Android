package com.example.framespace.network

import okhttp3.Interceptor
import okhttp3.Response

/**
 * 为每个请求自动附加 JWT：`Authorization: Bearer <token>`
 */
class AuthInterceptor : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val original = chain.request()
        val token = TokenManager.token.trim()

        val request = if (token.isNotEmpty()) {
            original.newBuilder()
                .header(AUTHORIZATION_HEADER, "Bearer $token")
                .build()
        } else {
            original
        }

        return chain.proceed(request)
    }

    private companion object {
        const val AUTHORIZATION_HEADER = "Authorization"
    }
}
