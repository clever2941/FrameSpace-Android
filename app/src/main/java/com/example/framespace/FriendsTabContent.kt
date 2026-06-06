package com.example.framespace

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
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun FriendsTabContent(
    viewModel: FriendsViewModel,
    onChat: (FriendUserDto) -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.load(force = true)
    }

    Box(modifier.fillMaxSize()) {
        when (val state = uiState) {
            is FriendsViewModel.UiState.Loading -> {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            }
            is FriendsViewModel.UiState.Error -> {
                Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(state.msg, color = MaterialTheme.colorScheme.error)
                    Button(onClick = { viewModel.load(force = true) }) { Text("重试") }
                }
            }
            is FriendsViewModel.UiState.Success -> {
                LazyColumn(contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        OutlinedTextField(
                            value = state.searchQuery,
                            onValueChange = viewModel::search,
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = { Text("搜索用户名或昵称添加好友") },
                            singleLine = true
                        )
                    }
                    if (state.searchResults.isNotEmpty()) {
                        item {
                            Text("搜索结果", fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp))
                        }
                        items(state.searchResults, key = { "search-${it.id}" }) { user ->
                            FriendUserRow(
                                user = user,
                                action = {
                                    TextButton(onClick = { viewModel.sendRequest(user.id) }) {
                                        Text("加好友")
                                    }
                                }
                            )
                        }
                    }
                    if (state.requests.isNotEmpty()) {
                        item {
                            Text("好友申请", fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp))
                        }
                        items(state.requests, key = { it.id }) { request ->
                            Card(Modifier.fillMaxWidth()) {
                                Row(
                                    Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    UserAvatar(name = request.fromUser.displayName, avatarUrl = request.fromUser.avatarUrl, size = 40.dp)
                                    Spacer(Modifier.width(10.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(request.fromUser.displayName, fontWeight = FontWeight.Medium)
                                        Text("请求添加你为好友", style = MaterialTheme.typography.bodySmall)
                                    }
                                    TextButton(onClick = { viewModel.acceptRequest(request.id) }) { Text("同意") }
                                    TextButton(onClick = { viewModel.rejectRequest(request.id) }) { Text("拒绝") }
                                }
                            }
                        }
                    }
                    item {
                        Text(
                            "我的好友 (${state.friends.size})",
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                    if (state.friends.isEmpty()) {
                        item {
                            Text("还没有好友，搜索用户名添加吧", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    items(state.friends, key = { it.id }) { friend ->
                        FriendUserRow(
                            user = friend,
                            action = {
                                TextButton(onClick = { onChat(friend) }) { Text("私信") }
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FriendUserRow(
    user: FriendUserDto,
    action: @Composable () -> Unit
) {
    Card(Modifier.fillMaxWidth()) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            UserAvatar(name = user.displayName, avatarUrl = user.avatarUrl, size = 40.dp)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(user.displayName, fontWeight = FontWeight.Medium)
                Text("@${user.username}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            action()
        }
    }
}
