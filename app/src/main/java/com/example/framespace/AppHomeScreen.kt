package com.example.framespace

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LocalMovies
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.example.framespace.network.SocialRealtimeManager
import com.example.framespace.network.TokenManager
import com.example.framespace.notification.NotificationNavState
import com.example.framespace.notification.NotificationNavTarget
import com.example.framespace.notification.NotificationPermissionEffect
import kotlinx.coroutines.delay

enum class MainTab { MOVIES, MESSAGES, SPACE }

@Composable
fun AppHomeScreen(
    movieHomeViewModel: MovieHomeViewModel,
    userSpaceViewModel: UserSpaceViewModel,
    messagesViewModel: MessagesViewModel,
    friendsViewModel: FriendsViewModel,
    chatViewModel: ChatViewModel,
    onMovieClick: (localId: Long?, tmdbId: Int?) -> Unit
) {
    var tab by rememberSaveable { mutableStateOf(MainTab.MOVIES) }
    val unreadBadge by messagesViewModel.unreadBadge.collectAsState()
    val pendingNav by NotificationNavState.pending.collectAsState()
    var messagesNavTarget by remember { mutableStateOf<NotificationNavTarget?>(null) }

    NotificationPermissionEffect()

    LaunchedEffect(pendingNav) {
        pendingNav?.let { target ->
            tab = MainTab.MESSAGES
            messagesNavTarget = target
            NotificationNavState.consume()
        }
    }

    LaunchedEffect(Unit) {
        SocialRealtimeManager.connect()
        messagesViewModel.refreshUnreadCount()
        while (true) {
            delay(5_000)
            messagesViewModel.refreshUnreadCount()
        }
    }

    LaunchedEffect(tab) {
        when (tab) {
            MainTab.SPACE -> {
                friendsViewModel.stopPolling()
                TokenManager.userId?.let { userSpaceViewModel.load(it) }
            }
            MainTab.MESSAGES -> {
                messagesViewModel.load(force = true)
                chatViewModel.refreshConversations()
                friendsViewModel.load(force = true)
                friendsViewModel.startPolling()
                while (true) {
                    delay(5_000)
                    chatViewModel.refreshConversations()
                }
            }
            MainTab.MOVIES -> {
                friendsViewModel.stopPolling()
            }
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = tab == MainTab.MOVIES,
                    onClick = { tab = MainTab.MOVIES },
                    icon = { Icon(Icons.Rounded.LocalMovies, null) },
                    label = { Text("电影") }
                )
                NavigationBarItem(
                    selected = tab == MainTab.MESSAGES,
                    onClick = { tab = MainTab.MESSAGES },
                    icon = {
                        BadgedBox(
                            badge = {
                                if (unreadBadge > 0) {
                                    Badge { Text(if (unreadBadge > 99) "99+" else unreadBadge.toString()) }
                                }
                            }
                        ) {
                            Icon(Icons.Rounded.Notifications, null)
                        }
                    },
                    label = { Text("消息") }
                )
                NavigationBarItem(
                    selected = tab == MainTab.SPACE,
                    onClick = { tab = MainTab.SPACE },
                    icon = { Icon(Icons.Rounded.Person, null) },
                    label = { Text("空间") }
                )
            }
        }
    ) { innerPadding ->
        when (tab) {
            MainTab.MOVIES -> MovieHomeScreen(
                viewModel = movieHomeViewModel,
                onMovieClick = onMovieClick,
                modifier = Modifier.padding(innerPadding)
            )
            MainTab.MESSAGES -> {
                MessagesScreen(
                    viewModel = messagesViewModel,
                    friendsViewModel = friendsViewModel,
                    chatViewModel = chatViewModel,
                    navTarget = messagesNavTarget,
                    onNavConsumed = { messagesNavTarget = null },
                    onMovieClick = { movieId -> onMovieClick(movieId, null) },
                    modifier = Modifier.padding(innerPadding)
                )
            }
            MainTab.SPACE -> {
                val userId = TokenManager.userId
                if (userId == null) {
                    Text(
                        text = "请先登录",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(innerPadding).padding(32.dp)
                    )
                } else {
                    UserSpaceScreen(
                        userId = userId,
                        viewModel = userSpaceViewModel,
                        onMovieClick = { movieId -> onMovieClick(movieId, null) },
                        modifier = Modifier.padding(innerPadding),
                        showBack = false
                    )
                }
            }
        }
    }
}
