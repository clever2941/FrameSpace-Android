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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.framespace.notification.NotificationNavTarget

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MessagesScreen(
    viewModel: MessagesViewModel,
    friendsViewModel: FriendsViewModel,
    chatViewModel: ChatViewModel,
    navTarget: NotificationNavTarget? = null,
    onNavConsumed: () -> Unit = {},
    onMovieClick: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var tabIndex by rememberSaveable { mutableIntStateOf(1) }
    var chatPeer by remember { mutableStateOf<FriendUserDto?>(null) }
    val uiState by viewModel.uiState.collectAsState()
    val conversationsState by chatViewModel.conversations.collectAsState()
    val friendRequestCount by friendsViewModel.incomingRequestCount.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.load(force = true)
        chatViewModel.loadConversations(force = true)
    }

    LaunchedEffect(navTarget) {
        val target = navTarget ?: return@LaunchedEffect
        tabIndex = when {
            target.openFriendsTab -> 2
            target.chatPeer != null -> 1
            else -> 1
        }
        target.chatPeer?.let { chatPeer = it }
        onNavConsumed()
    }

    if (chatPeer != null) {
        LaunchedEffect(chatPeer) {
            chatViewModel.openChat(chatPeer!!)
        }
        ChatScreen(
            viewModel = chatViewModel,
            onBack = {
                chatPeer = null
                chatViewModel.clearChat()
                chatViewModel.loadConversations(force = true)
                viewModel.refreshUnreadCount()
            },
            onMovieClick = onMovieClick,
            modifier = modifier
        )
        return
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text("消息", fontWeight = FontWeight.Bold) },
                actions = {
                    if (tabIndex == 0 && uiState is MessagesViewModel.UiState.Success &&
                        (uiState as MessagesViewModel.UiState.Success).unreadCount > 0
                    ) {
                        TextButton(onClick = { viewModel.markAllRead() }) { Text("全部已读") }
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(Modifier.fillMaxSize().padding(innerPadding)) {
            TabRow(selectedTabIndex = tabIndex) {
                Tab(selected = tabIndex == 0, onClick = { tabIndex = 0 }, text = { Text("互动") })
                Tab(
                    selected = tabIndex == 1,
                    onClick = { tabIndex = 1 },
                    text = {
                        val unreadDm = (conversationsState as? ChatViewModel.ConversationsState.Success)
                            ?.conversations?.sumOf { it.unreadCount } ?: 0L
                        val label = if (unreadDm > 0) "私信 ($unreadDm)" else "私信"
                        Text(label)
                    }
                )
                Tab(
                    selected = tabIndex == 2,
                    onClick = { tabIndex = 2 },
                    text = {
                        val label = if (friendRequestCount > 0) "好友 ($friendRequestCount)" else "好友"
                        Text(label)
                    }
                )
            }
            when (tabIndex) {
                0 -> NotificationsTab(uiState, onMovieClick, viewModel::markRead)
                1 -> ConversationsTab(conversationsState, onOpenChat = { chatPeer = it })
                2 -> FriendsTabContent(friendsViewModel, onChat = { chatPeer = it })
            }
        }
    }
}

@Composable
private fun NotificationsTab(
    uiState: MessagesViewModel.UiState,
    onMovieClick: (Long) -> Unit,
    onMarkRead: (Long) -> Unit
) {
    Box(Modifier.fillMaxSize()) {
        when (uiState) {
            is MessagesViewModel.UiState.Loading -> {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            }
            is MessagesViewModel.UiState.Error -> {
                Text(uiState.msg, color = MaterialTheme.colorScheme.error, modifier = Modifier.align(Alignment.Center))
            }
            is MessagesViewModel.UiState.Success -> {
                if (uiState.notifications.isEmpty()) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("暂无互动消息", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                } else {
                    LazyColumn(contentPadding = PaddingValues(vertical = 8.dp)) {
                        items(uiState.notifications, key = { it.id }) { notification ->
                            NotificationItem(
                                notification = notification,
                                onClick = {
                                    onMarkRead(notification.id)
                                    notification.movieId?.let(onMovieClick)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ConversationsTab(
    state: ChatViewModel.ConversationsState,
    onOpenChat: (FriendUserDto) -> Unit
) {
    Box(Modifier.fillMaxSize()) {
        when (state) {
            is ChatViewModel.ConversationsState.Loading -> {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            }
            is ChatViewModel.ConversationsState.Error -> {
                Text(state.msg, color = MaterialTheme.colorScheme.error, modifier = Modifier.align(Alignment.Center))
            }
            is ChatViewModel.ConversationsState.Success -> {
                if (state.conversations.isEmpty()) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("暂无私信，先去好友页添加好友吧", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                } else {
                    LazyColumn(contentPadding = PaddingValues(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(state.conversations, key = { it.peer.id }) { conversation ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenChat(conversation.peer) }
                            ) {
                                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    BadgedBox(
                                        badge = {
                                            if (conversation.unreadCount > 0) Badge()
                                        }
                                    ) {
                                        UserAvatar(
                                            name = conversation.peer.displayName,
                                            avatarUrl = conversation.peer.avatarUrl,
                                            size = 44.dp
                                        )
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(conversation.peer.displayName, fontWeight = FontWeight.Medium)
                                        Text(
                                            conversation.lastMessage?.preview.orEmpty().ifBlank { "暂无消息" },
                                            style = MaterialTheme.typography.bodySmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NotificationItem(
    notification: NotificationDto,
    onClick: () -> Unit
) {
    val containerColor = if (notification.read) {
        MaterialTheme.colorScheme.surface
    } else {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
    }
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = containerColor)
    ) {
        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.Top) {
            BadgedBox(badge = { if (!notification.read) Badge() }) {
                UserAvatar(
                    name = notification.actorName,
                    avatarUrl = notification.actorAvatarUrl,
                    size = 40.dp
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(notification.summary, fontWeight = FontWeight.Medium)
                notification.movieTitle?.let { title ->
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "《$title》",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    notification.createdAt.take(16),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
