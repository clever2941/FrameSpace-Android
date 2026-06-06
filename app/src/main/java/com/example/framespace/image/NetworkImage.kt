package com.example.framespace.image

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import coil.compose.SubcomposeAsyncImage
import coil.compose.SubcomposeAsyncImageContent
import coil.request.CachePolicy
import coil.request.ImageRequest
import coil.size.Scale
import com.example.framespace.network.ImageUrlUtil
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * 低带宽场景下的统一网络图片组件：
 * - 内存 + 磁盘缓存全开
 * - 先加载极小缩略图，再渐进显示目标分辨率
 * - 请求尺寸与 ImageView/Compose 控件实际像素对齐
 * - 底层占位色 + crossfade，避免加载/失败时界面闪烁
 */
@Composable
fun NetworkImage(
    url: String?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    width: Dp,
    height: Dp = width,
    imageType: ImageUrlUtil.ImageType = ImageUrlUtil.ImageType.POSTER,
    tmdbWidth: ImageUrlUtil.TmdbWidth? = null,
    contentScale: ContentScale = ContentScale.Crop,
    placeholderColor: Color = MaterialTheme.colorScheme.surfaceVariant,
    errorColor: Color = MaterialTheme.colorScheme.surfaceVariant,
    crossfadeMillis: Int = 250,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val widthPx = with(density) { width.roundToPx().coerceAtLeast(1) }
    val heightPx = with(density) { height.roundToPx().coerceAtLeast(1) }
    val resolvedWidth = tmdbWidth ?: ImageUrlUtil.suggestTmdbWidth(max(widthPx, heightPx))
    val displayPx = max(widthPx, heightPx)
    val resolvedUrl = remember(url, imageType, resolvedWidth, displayPx) {
        ImageUrlUtil.resolve(url, imageType, resolvedWidth, displayPx = displayPx)
    }
    val enableThumbnail = imageType != ImageUrlUtil.ImageType.AVATAR

    val stablePlaceholder = remember(placeholderColor) { placeholderColor }
    val stableError = remember(errorColor) { errorColor }

    Box(
        modifier = modifier.background(stablePlaceholder),
        contentAlignment = Alignment.Center
    ) {
        if (resolvedUrl.isBlank()) {
            Box(Modifier.fillMaxSize().background(stableError))
            return@Box
        }

        val thumbUrl = remember(url, imageType, displayPx) {
            if (!enableThumbnail) "" else ImageUrlUtil.resolve(url, imageType, ImageUrlUtil.TmdbWidth.W92)
        }
        val thumbW = (widthPx * 0.2f).roundToInt().coerceAtLeast(1)
        val thumbH = (heightPx * 0.2f).roundToInt().coerceAtLeast(1)

        val mainRequest = remember(resolvedUrl, widthPx, heightPx, crossfadeMillis) {
            buildSizedRequest(
                context = context,
                url = resolvedUrl,
                widthPx = widthPx,
                heightPx = heightPx,
                crossfadeMillis = if (enableThumbnail) crossfadeMillis else 0,
            )
        }

        if (enableThumbnail && thumbUrl.isNotBlank() && thumbUrl != resolvedUrl) {
            val thumbRequest = remember(thumbUrl, thumbW, thumbH) {
                buildSizedRequest(
                    context = context,
                    url = thumbUrl,
                    widthPx = thumbW,
                    heightPx = thumbH,
                    crossfadeMillis = 0,
                )
            }
            SubcomposeAsyncImage(
                model = thumbRequest,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = contentScale,
                loading = {},
                error = {},
                success = { SubcomposeAsyncImageContent() }
            )
        }

        SubcomposeAsyncImage(
            model = mainRequest,
            contentDescription = contentDescription,
            modifier = Modifier.fillMaxSize(),
            contentScale = contentScale,
            loading = {},
            error = {
                Box(Modifier.fillMaxSize().background(stableError))
            },
            success = { SubcomposeAsyncImageContent() }
        )
    }
}

private fun buildSizedRequest(
    context: android.content.Context,
    url: String,
    widthPx: Int,
    heightPx: Int,
    crossfadeMillis: Int,
): ImageRequest {
    return ImageRequest.Builder(context)
        .data(url)
        .size(widthPx, heightPx)
        .scale(Scale.FILL)
        .apply {
            if (crossfadeMillis > 0) crossfade(crossfadeMillis)
        }
        .diskCachePolicy(CachePolicy.ENABLED)
        .memoryCachePolicy(CachePolicy.ENABLED)
        .networkCachePolicy(CachePolicy.ENABLED)
        .build()
}
