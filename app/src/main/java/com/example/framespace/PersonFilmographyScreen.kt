package com.example.framespace

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import com.example.framespace.image.NetworkImage
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.framespace.network.ImageUrlUtil
import com.example.framespace.ui.LazyListPaginationEffect
import com.example.framespace.ui.ListPaginationFooter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PersonFilmographyScreen(
    personId: Int,
    personName: String,
    kind: String,
    viewModel: PersonFilmographyViewModel,
    onBack: () -> Unit,
    onMovieClick: (localId: Long?, tmdbId: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()

    LaunchedEffect(personId, kind) {
        viewModel.load(personId, kind)
    }

    val titleSuffix = if (kind == "director") "导演作品" else "参演作品"

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text("$personName · $titleSuffix", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "返回")
                    }
                }
            )
        }
    ) { innerPadding ->
        when (val state = uiState) {
            is PersonFilmographyViewModel.UiState.Loading -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }
            is PersonFilmographyViewModel.UiState.Error -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(state.msg, color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center)
                    Button(onClick = { viewModel.load(personId, kind, force = true) }) {
                        Text("重试")
                    }
                }
            }
            is PersonFilmographyViewModel.UiState.Success -> {
                val listState = rememberLazyListState()
                if (state.movies.isNotEmpty()) {
                    LazyListPaginationEffect(
                        listState = listState,
                        itemCount = state.movies.size + 1,
                        hasMore = state.hasMore,
                        loadingMore = state.loadingMore,
                        onLoadMore = viewModel::loadMore
                    )
                }
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    item(key = "person_header") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            NetworkImage(
                                url = state.photoUrl,
                                contentDescription = state.personName,
                                imageType = ImageUrlUtil.ImageType.PROFILE,
                                width = 72.dp,
                                height = 72.dp,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.size(72.dp).clip(CircleShape)
                            )
                            Spacer(Modifier.width(16.dp))
                            Column {
                                Text(state.personName, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                Text(
                                    "${state.total} 部电影",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = state.sort == "rating",
                                onClick = { viewModel.changeSort("rating") },
                                label = { Text("按评分") }
                            )
                            FilterChip(
                                selected = state.sort == "release",
                                onClick = { viewModel.changeSort("release") },
                                label = { Text("按上映时间") }
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                    }
                    if (state.movies.isEmpty()) {
                        item(key = "empty") {
                            Text(
                                "暂无相关电影",
                                modifier = Modifier.padding(32.dp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        items(state.movies, key = { it.tmdbId }) { movie ->
                            PersonMovieItem(
                                movie = movie,
                                onClick = { onMovieClick(movie.localId, movie.tmdbId) }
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

@Composable
private fun PersonMovieItem(
    movie: PersonMovieDto,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.Top
    ) {
        NetworkImage(
            url = movie.posterUrl,
            contentDescription = movie.title,
            imageType = ImageUrlUtil.ImageType.POSTER,
            width = 72.dp,
            height = 108.dp,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .width(72.dp)
                .height(108.dp)
                .clip(RoundedCornerShape(8.dp))
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(movie.title, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (!movie.originalTitle.isNullOrBlank()) {
                Text(
                    movie.originalTitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Star, null, tint = androidx.compose.ui.graphics.Color(0xFFFFC107), modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(movie.rating.toString(), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                movie.releaseYear?.let {
                    Spacer(Modifier.width(12.dp))
                    Text(it, style = MaterialTheme.typography.labelMedium)
                }
            }
            Text(
                movie.creditRole,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
