package com.example.framespace.network

import com.example.framespace.BuildConfig
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

object ImageUrlUtil {

    enum class ImageType { POSTER, BACKDROP, PROFILE, STILL, AVATAR }

    /** TMDB 官方宽度档位，经后端代理时通过 size 参数选用，避免拉取过大原图。 */
    enum class TmdbWidth(val param: String) {
        W92("w92"),
        W154("w154"),
        W185("w185"),
        W342("w342"),
        W500("w500"),
        W780("w780"),
    }

    fun suggestTmdbWidth(maxDisplayPx: Int): TmdbWidth = when {
        maxDisplayPx <= 96 -> TmdbWidth.W92
        maxDisplayPx <= 160 -> TmdbWidth.W154
        maxDisplayPx <= 240 -> TmdbWidth.W185
        maxDisplayPx <= 400 -> TmdbWidth.W342
        maxDisplayPx <= 600 -> TmdbWidth.W500
        else -> TmdbWidth.W780
    }

    fun suggestAvatarMax(displayPx: Int): Int =
        (displayPx * 2).coerceIn(96, 256)

    fun resolve(
        url: String?,
        type: ImageType = ImageType.POSTER,
        tmdbWidth: TmdbWidth? = null,
        displayPx: Int? = null,
    ): String {
        if (url.isNullOrBlank()) return ""
        if (url.contains("/api/images/")) {
            val absolute = if (url.startsWith("http")) url else {
                val base = BuildConfig.BASE_URL.trimEnd('/')
                "$base/${url.trimStart('/')}"
            }
            return when (type) {
                ImageType.AVATAR -> applyAvatarMax(absolute, displayPx)
                else -> applySizeParam(absolute, type, tmdbWidth)
            }
        }
        val base = BuildConfig.BASE_URL.trimEnd('/')
        if (url.startsWith("/api/")) {
            val absolute = "$base/${url.trimStart('/')}"
            return when (type) {
                ImageType.AVATAR -> applyAvatarMax(absolute, displayPx)
                else -> applySizeParam(absolute, type, tmdbWidth)
            }
        }
        if (type == ImageType.AVATAR && url.startsWith("avatars/")) {
            val encoded = URLEncoder.encode(url, StandardCharsets.UTF_8.toString())
            return applyAvatarMax("$base/api/images/avatar?file=$encoded", displayPx)
        }
        val path = extractTmdbPath(url) ?: return url
        val proxyType = when (type) {
            ImageType.BACKDROP -> "backdrop"
            ImageType.PROFILE -> "profile"
            ImageType.STILL -> "still"
            ImageType.POSTER -> "poster"
            ImageType.AVATAR -> return url
        }
        val encoded = URLEncoder.encode(path, StandardCharsets.UTF_8.toString())
        val sizeQuery = tmdbWidth?.let { "&size=${it.param}" }.orEmpty()
        return "$base/api/images/$proxyType?path=$encoded$sizeQuery"
    }

    private fun applyAvatarMax(url: String, displayPx: Int?): String {
        if (!url.contains("/api/images/avatar")) return url
        val max = suggestAvatarMax(displayPx ?: 128)
        return if (url.contains("max=")) {
            url.replace(Regex("max=\\d+"), "max=$max")
        } else {
            val sep = if (url.contains('?')) "&" else "?"
            "$url${sep}max=$max"
        }
    }

    private fun applySizeParam(url: String, type: ImageType, tmdbWidth: TmdbWidth?): String {
        if (tmdbWidth == null || type == ImageType.AVATAR) return url
        if (!url.contains("/api/images/")) return url
        val size = tmdbWidth.param
        return if (url.contains("size=")) {
            url.replace(Regex("size=w\\d+"), "size=$size")
        } else {
            val sep = if (url.contains('?')) "&" else "?"
            "$url${sep}size=$size"
        }
    }

    private fun extractTmdbPath(url: String): String? {
        val marker = "/t/p/"
        if (!url.contains(marker)) return null
        val after = url.substringAfter(marker)
        val slash = after.indexOf('/')
        if (slash < 0 || slash >= after.length - 1) return null
        return after.substring(slash)
    }
}
