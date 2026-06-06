package com.example.framespace

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UserSpaceScreen(
    userId: Long,
    viewModel: UserSpaceViewModel,
    onMovieClick: (Long) -> Unit,
    modifier: Modifier = Modifier,
    showBack: Boolean = false,
    onBack: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsState()
    var tabIndex by remember { mutableIntStateOf(0) }

    LaunchedEffect(userId) {
        viewModel.load(userId)
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            if (showBack) {
                TopAppBar(
                    title = { Text("用户空间") },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "返回")
                        }
                    }
                )
            } else {
                TopAppBar(title = { Text("我的空间", fontWeight = FontWeight.Bold) })
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (val state = uiState) {
                is UserSpaceViewModel.UiState.Loading -> {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                }
                is UserSpaceViewModel.UiState.Error -> {
                    Column(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(state.msg, color = MaterialTheme.colorScheme.error)
                        Button(onClick = { viewModel.load(userId, force = true) }) { Text("重试") }
                    }
                }
                is UserSpaceViewModel.UiState.Success -> {
                    val space = state.space
                    val context = LocalContext.current
                    Column(modifier = Modifier.fillMaxSize()) {
                        ProfileHeader(
                            profile = space.profile,
                            friendshipStatus = space.friendshipStatus,
                            friendRequestId = space.friendRequestId,
                            onSave = { nickname, bio -> viewModel.saveProfile(nickname, bio) },
                            onPickAvatar = { uri -> viewModel.uploadAvatar(context, uri) },
                            onAddFriend = { viewModel.sendFriendRequest(space.profile.id) },
                            onAcceptFriend = { id -> viewModel.acceptFriendRequest(id) }
                        )
                        TabRow(selectedTabIndex = tabIndex) {
                            Tab(
                                selected = tabIndex == 0,
                                onClick = { tabIndex = 0 },
                                text = { Text("评论 (${space.comments.size})") }
                            )
                            Tab(
                                selected = tabIndex == 1,
                                onClick = { tabIndex = 1 },
                                text = { Text("收藏 (${space.favorites.size})") }
                            )
                        }
                        when (tabIndex) {
                            0 -> CommentsTab(space.comments, onMovieClick)
                            1 -> FavoritesTab(space.favorites, onMovieClick)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileHeader(
    profile: UserProfileDto,
    friendshipStatus: String? = null,
    friendRequestId: Long? = null,
    onSave: (String, String) -> Unit,
    onPickAvatar: (Uri) -> Unit,
    onAddFriend: () -> Unit = {},
    onAcceptFriend: (Long) -> Unit = {}
) {
    var editing by remember(profile.id) { mutableStateOf(false) }
    var nickname by remember(profile.id) { mutableStateOf(profile.nickname ?: profile.username) }
    var bio by remember(profile.id) { mutableStateOf(profile.bio.orEmpty()) }
    val pickImage = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) onPickAvatar(uri)
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                UserAvatar(
                    name = profile.displayName,
                    avatarUrl = profile.avatarUrl,
                    size = 72.dp
                )
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f)) {
                    Text(profile.displayName, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text("@${profile.username}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (!editing && !profile.bio.isNullOrBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text(profile.bio, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            if (profile.isSelf) {
                if (editing) {
                    OutlinedTextField(
                        value = nickname,
                        onValueChange = { nickname = it },
                        label = { Text("昵称") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = bio,
                        onValueChange = { bio = it },
                        label = { Text("个性签名") },
                        modifier = Modifier.fillMaxWidth(),
                        maxLines = 3
                    )
                    Button(onClick = { pickImage.launch("image/*") }) {
                        Text("从相册选择头像")
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = {
                            onSave(nickname, bio)
                            editing = false
                        }) { Text("保存") }
                        Button(onClick = { editing = false }) { Text("取消") }
                    }
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { editing = true }) { Text("编辑资料") }
                        Button(onClick = { pickImage.launch("image/*") }) { Text("更换头像") }
                    }
                }
            } else when (friendshipStatus) {
                "NONE" -> {
                    Button(onClick = onAddFriend) { Text("加好友") }
                }
                "PENDING_SENT" -> {
                    Text("好友申请已发送", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                "PENDING_RECEIVED" -> {
                    friendRequestId?.let { requestId ->
                        Button(onClick = { onAcceptFriend(requestId) }) { Text("同意好友申请") }
                    }
                }
                "FRIENDS" -> {
                    Text("已是好友", color = MaterialTheme.colorScheme.primary)
                }
                else -> if (!profile.bio.isNullOrBlank()) {
                    Text(profile.bio, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun CommentsTab(
    comments: List<UserCommentItemDto>,
    onMovieClick: (Long) -> Unit
) {
    if (comments.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("还没有发表过评论", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        return
    }
    LazyColumn(contentPadding = PaddingValues(vertical = 8.dp)) {
        items(comments, key = { it.id }) { comment ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .clickable { onMovieClick(comment.movieId) }
            ) {
                Column(Modifier.padding(12.dp)) {
                    Text(comment.movieTitle, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.height(6.dp))
                    Text(comment.content)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "${comment.createdAt.take(16)} · 👍 ${comment.likeCount}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun FavoritesTab(
    favorites: List<FavoriteMovieDto>,
    onMovieClick: (Long) -> Unit
) {
    if (favorites.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("还没有收藏电影", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        return
    }
    LazyColumn(contentPadding = PaddingValues(vertical = 8.dp)) {
        items(favorites, key = { it.movie.id ?: it.favoritedAt }) { item ->
            val movie = item.movie.toMovie()
            MovieItem(
                movie = movie,
                onClick = { movie.id.toLongOrNull()?.let(onMovieClick) }
            )
        }
    }
}
