package com.example.framespace

import com.google.gson.annotations.SerializedName

data class AppUpdateCheckDto(
    @SerializedName("hasUpdate")
    val hasUpdate: Boolean,
    @SerializedName("versionCode")
    val versionCode: Int,
    @SerializedName("versionName")
    val versionName: String,
    @SerializedName("releaseNotes")
    val releaseNotes: String,
    @SerializedName("forceUpdate")
    val forceUpdate: Boolean,
    @SerializedName("downloadUrl")
    val downloadUrl: String,
    @SerializedName("apkSizeBytes")
    val apkSizeBytes: Long = 0L
)
