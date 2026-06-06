package com.example.framespace

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import com.example.framespace.ui.HomeTabSelector
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.framespace.ui.LazyListPaginationEffect
import com.example.framespace.ui.ListPaginationFooter

@Composable
fun MovieHomeScreen(
    viewModel: MovieHomeViewModel,
    onMovieClick: (localId: Long?, tmdbId: Int?) -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()
    val currentTab by viewModel.currentTab.collectAsState()
    val filter by viewModel.filter.collectAsState()
    val genres by viewModel.genres.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val isSearching = searchQuery.isNotBlank()

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "影格",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.width(40.dp)
            )
            OutlinedTextField(
                value = searchQuery,
                onValueChange = viewModel::updateSearchQuery,
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp),
                placeholder = {
                    Text(
                        text = "搜索电影",
                        style = MaterialTheme.typography.bodySmall
                    )
                },
                textStyle = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                leadingIcon = {
                    Icon(
                        Icons.Rounded.Search,
                        contentDescription = null,
                        modifier = Modifier.height(18.dp)
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(
                            onClick = viewModel::clearSearch,
                            modifier = Modifier.height(32.dp)
                        ) {
                            Icon(Icons.Rounded.Clear, contentDescription = "清除")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f),
                )
            )
        }

        if (!isSearching) {
            HomeTabSelector(
                selectedTab = currentTab,
                onTabSelected = viewModel::selectTab
            )
            MovieFilterBar(
                tab = currentTab,
                filter = filter,
                genres = genres,
                onRegionChange = viewModel::updateRegion,
                onGenreChange = viewModel::updateGenre,
                onYearChange = viewModel::updateYear
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            when (val state = uiState) {
                is MovieHomeViewModel.UiState.Loading -> {
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 24.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp
                        )
                        Text(
                            text = "加载中…",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                is MovieHomeViewModel.UiState.Error -> {
                    Column(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(horizontal = 24.dp, vertical = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = state.msg,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error,
                            textAlign = TextAlign.Center
                        )
                        Button(onClick = { viewModel.loadPage(0) }) {
                            Text("重试")
                        }
                    }
                }

                is MovieHomeViewModel.UiState.Success -> {
                    val movies = state.data.toMovies()
                    val listState = rememberLazyListState()
                    LazyListPaginationEffect(
                        listState = listState,
                        itemCount = movies.size,
                        hasMore = state.hasMore,
                        loadingMore = state.loadingMore,
                        onLoadMore = viewModel::loadMore
                    )
                    if (movies.isEmpty()) {
                        Text(
                            text = if (isSearching) "未找到相关电影" else "暂无符合条件的电影",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = 32.dp)
                        )
                    } else {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                            contentPadding = PaddingValues(top = 2.dp, bottom = 16.dp)
                        ) {
                            items(
                                items = movies,
                                key = { "${it.id}_${it.tmdbId}" }
                            ) { movie ->
                                MovieItem(
                                    movie = movie,
                                    showRank = !isSearching && currentTab == MovieTab.TOP500,
                                    onClick = {
                                        val localId = movie.id.toLongOrNull()
                                        val tmdbId = movie.tmdbId
                                        if (localId != null) onMovieClick(localId, tmdbId)
                                        else if (tmdbId != null) onMovieClick(null, tmdbId)
                                    },
                                    modifier = Modifier.animateItem()
                                )
                            }
                            item(key = "pagination_footer") {
                                ListPaginationFooter(
                                    loadingMore = state.loadingMore,
                                    hasMore = state.hasMore
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Preview(showSystemUi = true)
@Composable
fun MovieHomeScreenPreview() {
    MaterialTheme {
        MovieItem(movie = PreviewSamples.movie, showRank = true)
    }
}
