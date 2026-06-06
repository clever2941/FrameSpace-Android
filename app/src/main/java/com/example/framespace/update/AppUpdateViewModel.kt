package com.example.framespace.update

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.framespace.AppUpdateCheckDto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class AppUpdateViewModel(
    application: Application
) : AndroidViewModel(application) {

    sealed interface DialogState {
        data object Hidden : DialogState
        data class Available(val info: AppUpdateCheckDto) : DialogState
        data class Downloading(
            val progress: Float,
            val downloadedBytes: Long,
            val totalBytes: Long,
            val info: AppUpdateCheckDto,
            val hint: String = ""
        ) : DialogState
        data class Failed(val message: String, val info: AppUpdateCheckDto?) : DialogState
    }

    private val repository = AppUpdateRepository()
    private val _dialogState = MutableStateFlow<DialogState>(DialogState.Hidden)
    val dialogState: StateFlow<DialogState> = _dialogState.asStateFlow()

    private var lastCheckedAt = 0L

    fun checkForUpdate(force: Boolean = false) {
        val now = System.currentTimeMillis()
        if (!force && now - lastCheckedAt < 30 * 60 * 1000L) return
        if (_dialogState.value is DialogState.Downloading) return

        viewModelScope.launch {
            try {
                val info = withContext(Dispatchers.IO) { repository.checkUpdate() }
                lastCheckedAt = now
                if (info.hasUpdate) {
                    _dialogState.value = DialogState.Available(info)
                }
            } catch (_: Exception) {
            }
        }
    }

    fun dismiss() {
        val current = _dialogState.value
        if (current is DialogState.Available && current.info.forceUpdate) return
        _dialogState.value = DialogState.Hidden
    }

    fun startDownload(info: AppUpdateCheckDto) {
        viewModelScope.launch {
            _dialogState.value = DialogState.Downloading(
                progress = 0f,
                downloadedBytes = 0L,
                totalBytes = info.apkSizeBytes,
                info = info
            )
            try {
                val apkFile = File(getApplication<Application>().cacheDir, "updates/framespace-latest.apk")
                repository.downloadApk(
                    downloadUrl = info.downloadUrl,
                    targetFile = apkFile,
                    knownTotalBytes = info.apkSizeBytes
                ) { downloaded, total, hint ->
                    val effectiveTotal = when {
                        total > 0L -> total
                        info.apkSizeBytes > 0L -> info.apkSizeBytes
                        else -> 0L
                    }
                    val progress = if (effectiveTotal > 0L) {
                        (downloaded.toFloat() / effectiveTotal).coerceIn(0f, 1f)
                    } else {
                        -1f
                    }
                    _dialogState.value = DialogState.Downloading(
                        progress = progress,
                        downloadedBytes = downloaded,
                        totalBytes = effectiveTotal,
                        info = info,
                        hint = hint
                    )
                }
                ApkInstaller.install(getApplication(), apkFile)
                _dialogState.value = DialogState.Hidden
            } catch (e: Exception) {
                _dialogState.value = DialogState.Failed(e.message ?: "下载失败", info)
            }
        }
    }
}
