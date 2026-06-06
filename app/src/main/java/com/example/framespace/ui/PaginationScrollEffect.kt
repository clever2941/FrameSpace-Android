package com.example.framespace.ui

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember

/**
 * 仅在用户真正滑到列表底部附近时触发加载，避免首屏内容未铺满时连环请求所有页。
 */
@Composable
fun LazyListPaginationEffect(
    listState: LazyListState,
    itemCount: Int,
    hasMore: Boolean,
    loadingMore: Boolean,
    onLoadMore: () -> Unit,
    prefetchThreshold: Int = 2,
) {
    val shouldLoadMore by remember(itemCount, hasMore, loadingMore) {
        derivedStateOf {
            if (!hasMore || loadingMore || itemCount <= 0) return@derivedStateOf false

            val layoutInfo = listState.layoutInfo
            val lastVisibleIndex = layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: return@derivedStateOf false
            val lastContentIndex = itemCount - 1
            val nearEnd = lastVisibleIndex >= lastContentIndex - prefetchThreshold
            if (!nearEnd) return@derivedStateOf false

            val userHasScrolled =
                listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 48
            val canScrollForward = listState.canScrollForward

            nearEnd && (userHasScrolled || canScrollForward)
        }
    }

    LaunchedEffect(shouldLoadMore) {
        if (shouldLoadMore) onLoadMore()
    }
}
