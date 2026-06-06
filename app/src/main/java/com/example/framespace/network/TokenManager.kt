package com.example.framespace.network

import android.content.Context

object TokenManager {
    private const val PREFS = "framespace_auth"
    private const val KEY_TOKEN = "jwt_token"
    private const val KEY_USER_ID = "user_id"

    private var prefs: android.content.SharedPreferences? = null

    var token: String = ""
        private set

    var userId: Long? = null
        private set

    fun init(context: Context) {
        if (prefs != null) return
        prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        token = prefs?.getString(KEY_TOKEN, "").orEmpty()
        val id = prefs?.getLong(KEY_USER_ID, -1L) ?: -1L
        userId = id.takeIf { it > 0 }
    }

    fun hasToken(): Boolean = token.isNotBlank()

    fun saveToken(token: String) {
        this.token = token
        prefs?.edit()?.putString(KEY_TOKEN, token)?.apply()
    }

    fun saveUserId(userId: Long) {
        this.userId = userId
        prefs?.edit()?.putLong(KEY_USER_ID, userId)?.apply()
    }

    fun saveSession(token: String, userId: Long) {
        saveToken(token)
        saveUserId(userId)
    }

    fun clear() {
        token = ""
        userId = null
        prefs?.edit()
            ?.remove(KEY_TOKEN)
            ?.remove(KEY_USER_ID)
            ?.apply()
    }
}
