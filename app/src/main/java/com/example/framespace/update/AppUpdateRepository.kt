package com.example.framespace.update

import com.example.framespace.AppUpdateCheckDto
import com.example.framespace.BuildConfig
import com.example.framespace.fetchApi
import com.example.framespace.network.RetrofitClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import okio.appendingSink
import okio.buffer
import okio.sink
import java.io.File
import java.io.IOException
import java.io.RandomAccessFile
import java.util.concurrent.TimeUnit
import kotlin.math.min

class AppUpdateRepository {

    private val downloadClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(60, TimeUnit.SECONDS)
            .readTimeout(90, TimeUnit.SECONDS)
            .writeTimeout(60, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .build()
    }

    suspend fun checkUpdate(): AppUpdateCheckDto =
        fetchApi { RetrofitClient.apiService.checkAppUpdate(BuildConfig.VERSION_CODE) }

    /**
     * 分片下载：穿透代理常在大约 8MB（约 40%）处掐断单条长连接，
     * 改为每片 1MB 独立请求，避免卡在固定进度。
     */
    suspend fun downloadApk(
        downloadUrl: String,
        targetFile: File,
        knownTotalBytes: Long,
        onProgress: suspend (downloaded: Long, total: Long, hint: String) -> Unit
    ) = withContext(Dispatchers.IO) {
        val total = knownTotalBytes.takeIf { it > 0 }
            ?: throw IllegalStateException("无法获取安装包大小")
        targetFile.parentFile?.mkdirs()
        if (targetFile.exists() && targetFile.length() > total) {
            targetFile.delete()
        }

        val totalChunks = ((total + CHUNK_SIZE - 1) / CHUNK_SIZE).toInt()
        var chunkIndex = (targetFile.length() / CHUNK_SIZE).toInt()

        while (chunkIndex < totalChunks) {
            val start = chunkIndex * CHUNK_SIZE
            val endInclusive = min(start + CHUNK_SIZE - 1, total - 1)
            truncateToLength(targetFile, start)
            withContext(Dispatchers.Main.immediate) {
                onProgress(
                    start,
                    total,
                    "下载分片 ${chunkIndex + 1}/$totalChunks…"
                )
            }
            downloadChunkWithRetry(
                downloadUrl = downloadUrl,
                targetFile = targetFile,
                start = start,
                endInclusive = endInclusive,
                total = total,
                onProgress = onProgress
            )
            chunkIndex++
        }

        if (targetFile.length() < total) {
            throw IOException("文件不完整 (${targetFile.length()}/$total)")
        }
        withContext(Dispatchers.Main.immediate) {
            onProgress(total, total, "")
        }
    }

    private suspend fun downloadChunkWithRetry(
        downloadUrl: String,
        targetFile: File,
        start: Long,
        endInclusive: Long,
        total: Long,
        onProgress: suspend (downloaded: Long, total: Long, hint: String) -> Unit
    ) {
        var attempts = 0
        while (attempts < 6) {
            try {
                truncateToLength(targetFile, start)
                downloadChunk(
                    downloadUrl = downloadUrl,
                    targetFile = targetFile,
                    start = start,
                    endInclusive = endInclusive,
                    total = total,
                    onProgress = onProgress
                )
                return
            } catch (e: IOException) {
                attempts++
                if (attempts >= 6) throw e
                truncateToLength(targetFile, start)
                withContext(Dispatchers.Main.immediate) {
                    onProgress(
                        start,
                        total,
                        "分片失败，重试 $attempts/6…"
                    )
                }
                delay(1500L * attempts)
            }
        }
    }

    private suspend fun downloadChunk(
        downloadUrl: String,
        targetFile: File,
        start: Long,
        endInclusive: Long,
        total: Long,
        onProgress: suspend (downloaded: Long, total: Long, hint: String) -> Unit
    ) {
        val expectedBytes = endInclusive - start + 1
        val rangeHeader = "bytes=$start-$endInclusive"
        val request = Request.Builder()
            .url(downloadUrl)
            .header("Accept-Encoding", "identity")
            .header("Connection", "close")
            .header("Range", rangeHeader)
            .get()
            .build()

        downloadClient.newCall(request).execute().use { response ->
            if (response.code !in setOf(200, 206)) {
                throw IllegalStateException("下载失败 (${response.code})")
            }
            val body = response.body ?: throw IllegalStateException("下载内容为空")
            val sink = if (start == 0L && !targetFile.exists()) {
                targetFile.sink().buffer()
            } else {
                targetFile.appendingSink().buffer()
            }

            sink.use { bufferedSink ->
                val source = body.source()
                val buffer = okio.Buffer()
                var chunkDownloaded = 0L
                var lastReported = -1L

                while (chunkDownloaded < expectedBytes) {
                    buffer.clear()
                    val toRead = min(64 * 1024L, expectedBytes - chunkDownloaded)
                    val read = source.read(buffer, toRead)
                    if (read == -1L) break
                    bufferedSink.write(buffer, read)
                    chunkDownloaded += read
                    val overall = start + chunkDownloaded
                    if (overall - lastReported >= 64 * 1024 || chunkDownloaded >= expectedBytes) {
                        lastReported = overall
                        withContext(Dispatchers.Main.immediate) {
                            onProgress(overall.coerceAtMost(total), total, "")
                        }
                    }
                }
                bufferedSink.flush()
            }

            if (targetFile.length() < start + expectedBytes) {
                throw IOException(
                    "分片不完整 (${targetFile.length()}/${start + expectedBytes})"
                )
            }
        }
    }

    private fun truncateToLength(file: File, length: Long) {
        if (length == 0L) {
            if (file.exists()) file.delete()
            return
        }
        if (!file.exists()) return
        if (file.length() == length) return
        if (file.length() < length) return
        RandomAccessFile(file, "rw").use { it.setLength(length) }
    }

    companion object {
        private const val CHUNK_SIZE = 1024 * 1024L
    }
}
