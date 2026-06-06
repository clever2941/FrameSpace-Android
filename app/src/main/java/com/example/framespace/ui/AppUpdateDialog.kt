package com.example.framespace.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.framespace.update.AppUpdateViewModel

@Composable
fun AppUpdateDialog(
    state: AppUpdateViewModel.DialogState,
    onDismiss: () -> Unit,
    onConfirmDownload: () -> Unit
) {
    when (state) {
        is AppUpdateViewModel.DialogState.Available -> {
            AlertDialog(
                onDismissRequest = { if (!state.info.forceUpdate) onDismiss() },
                title = {
                    Text(
                        text = "发现新版本 ${state.info.versionName}",
                        fontWeight = FontWeight.Bold
                    )
                },
                text = {
                    Column {
                        Text(
                            text = state.info.releaseNotes.ifBlank { "建议更新到最新版本。" },
                            style = MaterialTheme.typography.bodyMedium
                        )
                        if (state.info.apkSizeBytes > 0) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "安装包约 ${formatSize(state.info.apkSizeBytes)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = onConfirmDownload) {
                        Text("立即更新")
                    }
                },
                dismissButton = if (!state.info.forceUpdate) {
                    {
                        TextButton(onClick = onDismiss) {
                            Text("稍后")
                        }
                    }
                } else null
            )
        }
        is AppUpdateViewModel.DialogState.Downloading -> {
            val hasKnownTotal = state.progress >= 0f && state.totalBytes > 0L
            AlertDialog(
                onDismissRequest = {},
                title = { Text("正在下载更新…") },
                text = {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        if (hasKnownTotal) {
                            LinearProgressIndicator(
                                progress = { state.progress.coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = when {
                                    state.hint.isNotBlank() -> state.hint
                                    state.downloadedBytes <= 0L ->
                                        "正在连接服务器…  共 ${formatSize(state.totalBytes)}"
                                    else ->
                                        "${formatSize(state.downloadedBytes)} / ${formatSize(state.totalBytes)}  " +
                                            "(${(state.progress * 100).toInt()}%)"
                                },
                                style = MaterialTheme.typography.bodySmall
                            )
                        } else {
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "已下载 ${formatSize(state.downloadedBytes)}",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = {}, enabled = false) {
                        Text("请稍候")
                    }
                }
            )
        }
        is AppUpdateViewModel.DialogState.Failed -> {
            AlertDialog(
                onDismissRequest = onDismiss,
                title = { Text("更新失败") },
                text = { Text(state.message) },
                confirmButton = {
                    if (state.info != null) {
                        TextButton(onClick = onConfirmDownload) {
                            Text("重试")
                        }
                    }
                },
                dismissButton = {
                    TextButton(onClick = onDismiss) {
                        Text("关闭")
                    }
                }
            )
        }
        AppUpdateViewModel.DialogState.Hidden -> Unit
    }
}

private fun formatSize(bytes: Long): String = when {
    bytes >= 1024 * 1024 -> String.format("%.1f MB", bytes / 1024.0 / 1024.0)
    bytes >= 1024 -> String.format("%.0f KB", bytes / 1024.0)
    else -> "$bytes B"
}
