package com.example.framespace

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import com.example.framespace.image.NetworkImage
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.framespace.network.ImageUrlUtil
import com.example.framespace.network.TokenManager

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MovieDetailScreen(
    movieId: Long,
    viewModel: MovieDetailViewModel,
    onBack: () -> Unit,
    onUserClick: (Long) -> Unit = {},
    onPersonClick: (personId: Int, personName: String, kind: String) -> Unit = { _, _, _ -> },
    onFavoriteChanged: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsState()
    val pushFriends by viewModel.pushFriends.collectAsState()
    val pushResult by viewModel.pushResult.collectAsState()
    var showPushDialog by remember { mutableStateOf(false) }
    var selectedFriendIds by remember { mutableStateOf(setOf<Long>()) }
    var pushNote by remember { mutableStateOf("") }

    LaunchedEffect(movieId) {
        viewModel.loadMovie(movieId)
    }

    LaunchedEffect(pushResult) {
        if (pushResult != null) {
            showPushDialog = false
            selectedFriendIds = emptySet()
            pushNote = ""
        }
    }

    if (showPushDialog) {
        PushMovieDialog(
            friends = pushFriends,
            selectedIds = selectedFriendIds,
            note = pushNote,
            onToggle = { id ->
                selectedFriendIds = if (id in selectedFriendIds) {
                    selectedFriendIds - id
                } else {
                    selectedFriendIds + id
                }
            },
            onNoteChange = { pushNote = it },
            onDismiss = { showPushDialog = false },
            onConfirm = {
                viewModel.pushMovieToFriends(selectedFriendIds.toList(), pushNote.ifBlank { null })
            }
        )
    }

    pushResult?.let { msg ->
        AlertDialog(
            onDismissRequest = { viewModel.clearPushResult() },
            title = { Text("推一推") },
            text = { Text(msg) },
            confirmButton = {
                TextButton(onClick = { viewModel.clearPushResult() }) { Text("好的") }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("电影详情") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "返回")
                    }
                },
                actions = {
                    if (uiState is MovieDetailViewModel.UiState.Success) {
                        val detail = (uiState as MovieDetailViewModel.UiState.Success).detail
                        IconButton(onClick = { viewModel.toggleFavorite(onFavoriteChanged) }) {
                            Icon(
                                if (detail.favoritedByMe) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                contentDescription = "收藏",
                                tint = if (detail.favoritedByMe) Color(0xFFE91E63) else MaterialTheme.colorScheme.onSurface
                            )
                        }
                        IconButton(onClick = { viewModel.toggleMovieLike() }) {
                            Icon(
                                Icons.Rounded.ThumbUp,
                                contentDescription = "点赞",
                                tint = if (detail.likedByMe) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurface
                            )
                        }
                        IconButton(onClick = {
                            viewModel.loadPushFriends()
                            showPushDialog = true
                        }) {
                            Icon(Icons.Rounded.Share, contentDescription = "推一推")
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (val state = uiState) {
                is MovieDetailViewModel.UiState.Loading -> {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                }
                is MovieDetailViewModel.UiState.Error -> {
                    Column(
                        modifier = Modifier.align(Alignment.Center).padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Text(state.msg, color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center)
                        Button(onClick = { viewModel.loadMovie(movieId) }) { Text("重试") }
                    }
                }
                is MovieDetailViewModel.UiState.Success -> {
                    MovieDetailContent(
                        detail = state.detail,
                        onPostComment = viewModel::postComment,
                        onLikeComment = viewModel::likeComment,
                        onDeleteComment = viewModel::deleteComment,
                        onUserClick = onUserClick,
                        onPersonClick = onPersonClick
                    )
                }
            }
        }
    }
}

@Composable
private fun MovieDetailContent(
    detail: MovieDetailDto,
    onPostComment: (String, Long?) -> Unit,
    onLikeComment: (Long) -> Unit,
    onDeleteComment: (Long) -> Unit,
    onRequestDelete: (Long) -> Unit = onDeleteComment,
    onUserClick: (Long) -> Unit,
    onPersonClick: (personId: Int, personName: String, kind: String) -> Unit
) {
    val movie = detail.movie.toMovie()
    val currentUserId = TokenManager.userId
    var topCommentInput by remember { mutableStateOf("") }
    var replyInput by remember { mutableStateOf("") }
    var replyingTo by remember { mutableStateOf<CommentDto?>(null) }
    var pendingDeleteCommentId by remember { mutableStateOf<Long?>(null) }

    pendingDeleteCommentId?.let { commentId ->
        AlertDialog(
            onDismissRequest = { pendingDeleteCommentId = null },
            title = { Text("删除评论") },
            text = { Text("确定要删除这条评论吗？删除后无法恢复。") },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteComment(commentId)
                    pendingDeleteCommentId = null
                }) {
                    Text("删除", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteCommentId = null }) { Text("取消") }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        val screenWidth = LocalConfiguration.current.screenWidthDp.dp
        Box(modifier = Modifier.fillMaxWidth().height(220.dp)) {
            NetworkImage(
                url = movie.backdropUrl.ifBlank { movie.posterUrl },
                contentDescription = null,
                imageType = ImageUrlUtil.ImageType.BACKDROP,
                width = screenWidth,
                height = 220.dp,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier.fillMaxSize().background(
                    Brush.verticalGradient(listOf(Color.Transparent, MaterialTheme.colorScheme.background))
                )
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.Top
        ) {
            NetworkImage(
                url = movie.posterUrl,
                contentDescription = null,
                imageType = ImageUrlUtil.ImageType.POSTER,
                width = 110.dp,
                height = 165.dp,
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(110.dp, 165.dp).clip(RoundedCornerShape(12.dp))
            )
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(movie.title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text(movie.englishName, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Star, null, tint = Color(0xFFFFC107), modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(movie.rating.toString(), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(12.dp))
                    Text("${detail.movieLikeCount} 赞", style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        if (detail.stills.isNotEmpty()) {
            SectionTitle("剧照")
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(detail.stills) { still ->
                    NetworkImage(
                        url = still,
                        contentDescription = null,
                        imageType = ImageUrlUtil.ImageType.STILL,
                        width = 140.dp,
                        height = 90.dp,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(140.dp, 90.dp).clip(RoundedCornerShape(8.dp))
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
        }

        if (detail.directors.isNotEmpty()) {
            SectionTitle("导演")
            PersonRow(
                people = detail.directors,
                onPersonClick = { person -> onPersonClick(person.id, person.name, "director") }
            )
        }

        if (detail.cast.isNotEmpty()) {
            SectionTitle("演员")
            PersonRow(
                people = detail.cast,
                onPersonClick = { person -> onPersonClick(person.id, person.name, "cast") }
            )
        }

        DetailTextSection("剧情简介", movie.intro)

        if (detail.reviews.isNotEmpty()) {
            SectionTitle("精选影评")
            detail.reviews.forEach { review ->
                Card(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)
                ) {
                    Column(Modifier.padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(review.author, fontWeight = FontWeight.Bold)
                            review.rating?.let {
                                Spacer(Modifier.width(8.dp))
                                Text("★ $it", color = MaterialTheme.colorScheme.primary)
                            }
                            Spacer(Modifier.weight(1f))
                            AssistChip(onClick = {}, label = { Text(review.source) })
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(review.content, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        val totalComments = detail.comments.sumOf { 1 + it.replies.size }
        SectionTitle("影迷评论 ($totalComments)")
        TopCommentInput(
            value = topCommentInput,
            onValueChange = { topCommentInput = it },
            onSend = {
                if (topCommentInput.isNotBlank()) {
                    onPostComment(topCommentInput, null)
                    topCommentInput = ""
                }
            }
        )

        detail.comments.forEach { comment ->
            CommentThread(
                root = comment,
                currentUserId = currentUserId,
                replyingTo = replyingTo,
                replyInput = replyInput,
                onReplyInputChange = { replyInput = it },
                onStartReply = { target ->
                    replyingTo = target
                    replyInput = ""
                },
                onCancelReply = {
                    replyingTo = null
                    replyInput = ""
                },
                onSendReply = {
                    if (replyInput.isNotBlank() && replyingTo != null) {
                        onPostComment(replyInput, replyingTo!!.id)
                        replyInput = ""
                        replyingTo = null
                    }
                },
                onUserClick = onUserClick,
                onLikeComment = onLikeComment,
                onRequestDelete = { pendingDeleteCommentId = it }
            )
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun PushMovieDialog(
    friends: List<FriendUserDto>,
    selectedIds: Set<Long>,
    note: String,
    onToggle: (Long) -> Unit,
    onNoteChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("推一推") },
        text = {
            Column {
                Text("选择要分享的好友", style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(8.dp))
                if (friends.isEmpty()) {
                    Text("暂无好友，请先在消息页添加好友", color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    LazyColumn(modifier = Modifier.height(200.dp)) {
                        items(friends, key = { it.id }) { friend ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onToggle(friend.id) }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = friend.id in selectedIds,
                                    onCheckedChange = { onToggle(friend.id) }
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(friend.displayName)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = note,
                    onValueChange = onNoteChange,
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("附言（可选）") },
                    maxLines = 2
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                enabled = selectedIds.isNotEmpty()
            ) { Text("推送") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        }
    )
}

@Composable
private fun TopCommentInput(
    value: String,
    onValueChange: (String) -> Unit,
    onSend: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.weight(1f),
            placeholder = { Text("写下你的评论…") },
            maxLines = 3
        )
        IconButton(onClick = onSend) {
            Icon(Icons.Rounded.Send, contentDescription = "发送")
        }
    }
}

@Composable
private fun InlineReplyInput(
    target: CommentDto,
    value: String,
    onValueChange: (String) -> Unit,
    onSend: () -> Unit,
    onCancel: () -> Unit,
    isReply: Boolean
) {
    val targetName = target.nickname?.takeIf { it.isNotBlank() } ?: target.username
    val horizontalPadding = if (isReply) 40.dp else 16.dp
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = horizontalPadding, end = 16.dp, top = 4.dp, bottom = 8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "回复 $targetName",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = onCancel, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)) {
                Text("取消", style = MaterialTheme.typography.labelSmall)
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = value,
                onValueChange = onValueChange,
                modifier = Modifier.weight(1f),
                placeholder = { Text("写下你的回复…", style = MaterialTheme.typography.bodySmall) },
                textStyle = MaterialTheme.typography.bodySmall,
                maxLines = 3
            )
            IconButton(onClick = onSend, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Rounded.Send, contentDescription = "发送回复", modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun CommentThread(
    root: CommentDto,
    currentUserId: Long?,
    replyingTo: CommentDto?,
    replyInput: String,
    onReplyInputChange: (String) -> Unit,
    onStartReply: (CommentDto) -> Unit,
    onCancelReply: () -> Unit,
    onSendReply: () -> Unit,
    onUserClick: (Long) -> Unit,
    onLikeComment: (Long) -> Unit,
    onRequestDelete: (Long) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
    ) {
        MainCommentCard(
            comment = root,
            currentUserId = currentUserId,
            onUserClick = onUserClick,
            onLikeComment = onLikeComment,
            onReply = { onStartReply(root) },
            onDelete = { onRequestDelete(root.id) }
        )
        if (replyingTo?.id == root.id) {
            InlineReplyInput(
                target = root,
                value = replyInput,
                onValueChange = onReplyInputChange,
                onSend = onSendReply,
                onCancel = onCancelReply,
                isReply = false
            )
        }
        if (root.replies.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .padding(start = 14.dp, top = 4.dp)
                    .border(
                        width = 2.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                        shape = RoundedCornerShape(4.dp)
                    )
                    .padding(start = 10.dp, top = 4.dp, bottom = 4.dp)
            ) {
                root.replies.forEach { reply ->
                    ReplyCommentCard(
                        comment = reply,
                        currentUserId = currentUserId,
                        onUserClick = onUserClick,
                        onLikeComment = onLikeComment,
                        onReply = { onStartReply(reply) },
                        onDelete = { onRequestDelete(reply.id) }
                    )
                    if (replyingTo?.id == reply.id) {
                        InlineReplyInput(
                            target = reply,
                            value = replyInput,
                            onValueChange = onReplyInputChange,
                            onSend = onSendReply,
                            onCancel = onCancelReply,
                            isReply = true
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MainCommentCard(
    comment: CommentDto,
    currentUserId: Long?,
    onUserClick: (Long) -> Unit,
    onLikeComment: (Long) -> Unit,
    onReply: () -> Unit,
    onDelete: () -> Unit
) {
    val displayName = comment.nickname?.takeIf { it.isNotBlank() } ?: comment.username
    val isOwn = currentUserId != null && comment.userId == currentUserId
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(Modifier.padding(14.dp)) {
            CommentHeader(
                displayName = displayName,
                avatarUrl = comment.avatarUrl,
                createdAt = comment.createdAt,
                avatarSize = 40.dp,
                nameStyle = MaterialTheme.typography.titleSmall,
                onUserClick = { onUserClick(comment.userId) }
            )
            Spacer(Modifier.height(10.dp))
            Text(comment.content, style = MaterialTheme.typography.bodyLarge)
            CommentActions(
                likeCount = comment.likeCount,
                isOwn = isOwn,
                onLike = { onLikeComment(comment.id) },
                onReply = onReply,
                onDelete = onDelete
            )
        }
    }
}

@Composable
private fun ReplyCommentCard(
    comment: CommentDto,
    currentUserId: Long?,
    onUserClick: (Long) -> Unit,
    onLikeComment: (Long) -> Unit,
    onReply: () -> Unit,
    onDelete: () -> Unit
) {
    val displayName = comment.nickname?.takeIf { it.isNotBlank() } ?: comment.username
    val isOwn = currentUserId != null && comment.userId == currentUserId
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .background(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                shape = RoundedCornerShape(8.dp)
            )
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        CommentHeader(
            displayName = displayName,
            avatarUrl = comment.avatarUrl,
            createdAt = comment.createdAt,
            avatarSize = 28.dp,
            nameStyle = MaterialTheme.typography.labelLarge,
            onUserClick = { onUserClick(comment.userId) }
        )
        if (!comment.replyToUsername.isNullOrBlank()) {
            Spacer(Modifier.height(4.dp))
            Text(
                "回复 @${comment.replyToUsername}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f)
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            comment.content,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.9f)
        )
        CommentActions(
            likeCount = comment.likeCount,
            isOwn = isOwn,
            compact = true,
            onLike = { onLikeComment(comment.id) },
            onReply = onReply,
            onDelete = onDelete
        )
    }
}

@Composable
private fun CommentHeader(
    displayName: String,
    avatarUrl: String?,
    createdAt: String,
    avatarSize: androidx.compose.ui.unit.Dp,
    nameStyle: androidx.compose.ui.text.TextStyle,
    onUserClick: () -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        UserAvatar(
            name = displayName,
            avatarUrl = avatarUrl,
            size = avatarSize,
            modifier = Modifier.clickable(onClick = onUserClick)
        )
        Spacer(Modifier.width(8.dp))
        Column(Modifier.clickable(onClick = onUserClick)) {
            Text(displayName, style = nameStyle, fontWeight = FontWeight.SemiBold)
            Text(
                createdAt.take(16),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun CommentActions(
    likeCount: Int,
    isOwn: Boolean,
    compact: Boolean = false,
    onLike: () -> Unit,
    onReply: () -> Unit,
    onDelete: () -> Unit
) {
    val actionStyle = if (compact) MaterialTheme.typography.labelSmall else MaterialTheme.typography.labelMedium
    Row(
        modifier = Modifier.padding(top = if (compact) 4.dp else 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TextButton(
            onClick = onLike,
            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
        ) {
            Text("👍 $likeCount", style = actionStyle)
        }
        TextButton(
            onClick = onReply,
            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
        ) {
            Text("回复", style = actionStyle)
        }
        if (isOwn) {
            TextButton(
                onClick = onDelete,
                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
            ) {
                Text(
                    "删除",
                    style = actionStyle,
                    color = MaterialTheme.colorScheme.error.copy(alpha = 0.85f)
                )
            }
        }
    }
}

@Composable
private fun SectionTitle(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
    )
}

@Composable
private fun PersonRow(
    people: List<PersonDto>,
    onPersonClick: (PersonDto) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        people.forEach { person ->
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .width(72.dp)
                    .clickable(enabled = person.id > 0) { onPersonClick(person) }
            ) {
                NetworkImage(
                    url = person.photoUrl,
                    contentDescription = person.name,
                    imageType = ImageUrlUtil.ImageType.PROFILE,
                    width = 64.dp,
                    height = 64.dp,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(64.dp).clip(CircleShape)
                )
                Spacer(Modifier.height(4.dp))
                Text(person.name, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelMedium)
                Text(person.role, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
    Spacer(Modifier.height(8.dp))
}

@Composable
private fun DetailTextSection(title: String, content: String) {
    if (content.isBlank()) return
    SectionTitle(title)
    Text(
        text = content,
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
    )
    Spacer(Modifier.height(8.dp))
}
