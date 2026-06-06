package com.example.framespace

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.framespace.network.SocialRealtimeManager
import com.example.framespace.network.TokenManager
import com.example.framespace.notification.AppNotificationHelper
import com.example.framespace.notification.NotificationNavState
import com.example.framespace.notification.NotificationNavTarget
import com.example.framespace.ui.AppUpdateDialog
import com.example.framespace.ui.theme.FrameSpaceTheme
import com.example.framespace.update.AppUpdateViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {

    private enum class AppScreen {
        Login,
        Home
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        TokenManager.init(applicationContext)
        handleNotificationIntent(intent)

        setContent {
            FrameSpaceTheme {
                val loginViewModel: LoginViewModel = viewModel()
                val movieHomeViewModel: MovieHomeViewModel = viewModel()
                val movieDetailViewModel: MovieDetailViewModel = viewModel()
                val personFilmographyViewModel: PersonFilmographyViewModel = viewModel()
                val userSpaceViewModel: UserSpaceViewModel = viewModel()
                val messagesViewModel: MessagesViewModel = viewModel()
                val friendsViewModel: FriendsViewModel = viewModel()
                val chatViewModel: ChatViewModel = viewModel()
                val appUpdateViewModel: AppUpdateViewModel = viewModel()
                val updateDialogState by appUpdateViewModel.dialogState.collectAsState()
                val context = LocalContext.current
                val scope = rememberCoroutineScope()
                val movieRepository = remember { MovieRepository() }

                var currentScreen by rememberSaveable { mutableStateOf(AppScreen.Login) }
                var selectedMovieId by rememberSaveable { mutableLongStateOf(-1L) }
                var selectedUserId by rememberSaveable { mutableLongStateOf(-1L) }
                var selectedPersonId by rememberSaveable { mutableIntStateOf(-1) }
                var selectedPersonName by rememberSaveable { mutableStateOf("") }
                var selectedPersonKind by rememberSaveable { mutableStateOf("cast") }
                var lastBackPressTime by rememberSaveable { mutableLongStateOf(0L) }
                var sessionChecked by rememberSaveable { mutableStateOf(false) }

                fun openMovie(localId: Long?, tmdbId: Int?) {
                    scope.launch {
                        try {
                            val id = when {
                                localId != null && localId > 0 -> localId
                                tmdbId != null && tmdbId > 0 -> withContext(Dispatchers.IO) {
                                    movieRepository.ensureMovie(tmdbId)
                                }
                                else -> return@launch
                            }
                            selectedPersonId = -1
                            selectedMovieId = id
                        } catch (e: Exception) {
                            Toast.makeText(
                                context,
                                e.message ?: "打开电影失败",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                }

                LaunchedEffect(Unit) {
                    if (TokenManager.hasToken()) {
                        try {
                            withContext(Dispatchers.IO) {
                                UserRepository().refreshSession()
                            }
                            currentScreen = AppScreen.Home
                            TokenManager.userId?.let { userSpaceViewModel.load(it, force = true) }
                        } catch (_: Exception) {
                            SocialRealtimeManager.disconnect()
                            TokenManager.clear()
                        }
                    }
                    sessionChecked = true
                }

                if (!sessionChecked) {
                    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {}
                    return@FrameSpaceTheme
                }

                LaunchedEffect(currentScreen) {
                    if (currentScreen == AppScreen.Home) {
                        appUpdateViewModel.checkForUpdate()
                    }
                }

                AppUpdateDialog(
                    state = updateDialogState,
                    onDismiss = appUpdateViewModel::dismiss,
                    onConfirmDownload = {
                        when (val dialog = updateDialogState) {
                            is AppUpdateViewModel.DialogState.Available ->
                                appUpdateViewModel.startDownload(dialog.info)
                            is AppUpdateViewModel.DialogState.Failed ->
                                dialog.info?.let { appUpdateViewModel.startDownload(it) }
                            else -> Unit
                        }
                    }
                )

                fun closeUserSpace() {
                    selectedUserId = -1L
                    TokenManager.userId?.let { userSpaceViewModel.load(it, force = true) }
                }

                fun closePerson() {
                    selectedPersonId = -1
                }

                BackHandler(enabled = selectedUserId > 0) {
                    closeUserSpace()
                }

                BackHandler(enabled = selectedUserId <= 0 && selectedPersonId > 0) {
                    closePerson()
                }

                BackHandler(enabled = selectedUserId <= 0 && selectedPersonId <= 0 && currentScreen == AppScreen.Home && selectedMovieId > 0) {
                    selectedMovieId = -1L
                }

                BackHandler(enabled = selectedUserId <= 0 && selectedPersonId <= 0 && currentScreen == AppScreen.Home && selectedMovieId <= 0) {
                    val now = System.currentTimeMillis()
                    if (now - lastBackPressTime < 2000L) {
                        finish()
                    } else {
                        lastBackPressTime = now
                        Toast.makeText(context, "再按一次退出应用", Toast.LENGTH_SHORT).show()
                    }
                }

                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    Crossfade(
                        targetState = currentScreen,
                        label = "App_Screen"
                    ) { screen ->
                        when (screen) {
                            AppScreen.Login -> {
                                LoginScreen(
                                    viewModel = loginViewModel,
                                    onLoginSuccess = {
                                        currentScreen = AppScreen.Home
                                        TokenManager.userId?.let {
                                            userSpaceViewModel.load(it, force = true)
                                        }
                                    }
                                )
                            }
                            AppScreen.Home -> {
                                Box(Modifier.fillMaxSize()) {
                                    if (selectedMovieId > 0) {
                                        MovieDetailScreen(
                                            movieId = selectedMovieId,
                                            viewModel = movieDetailViewModel,
                                            onBack = { selectedMovieId = -1L },
                                            onUserClick = { userId -> selectedUserId = userId },
                                            onPersonClick = { personId, personName, kind ->
                                                selectedPersonId = personId
                                                selectedPersonName = personName
                                                selectedPersonKind = kind
                                            },
                                            onFavoriteChanged = { userSpaceViewModel.refresh() }
                                        )
                                    } else {
                                        AppHomeScreen(
                                            movieHomeViewModel = movieHomeViewModel,
                                            userSpaceViewModel = userSpaceViewModel,
                                            messagesViewModel = messagesViewModel,
                                            friendsViewModel = friendsViewModel,
                                            chatViewModel = chatViewModel,
                                            onMovieClick = ::openMovie
                                        )
                                    }
                                    if (selectedPersonId > 0) {
                                        PersonFilmographyScreen(
                                            personId = selectedPersonId,
                                            personName = selectedPersonName,
                                            kind = selectedPersonKind,
                                            viewModel = personFilmographyViewModel,
                                            onBack = { closePerson() },
                                            onMovieClick = { localId, tmdbId -> openMovie(localId, tmdbId) }
                                        )
                                    }
                                    if (selectedUserId > 0) {
                                        UserSpaceScreen(
                                            userId = selectedUserId,
                                            viewModel = userSpaceViewModel,
                                            showBack = true,
                                            onBack = { closeUserSpace() },
                                            onMovieClick = { movieId -> openMovie(movieId, null) }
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

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleNotificationIntent(intent)
    }

    private fun handleNotificationIntent(intent: Intent?) {
        intent ?: return
        if (!intent.getBooleanExtra(AppNotificationHelper.EXTRA_OPEN_MESSAGES, false)) return
        val peerId = intent.getLongExtra(AppNotificationHelper.EXTRA_OPEN_CHAT_PEER_ID, -1L)
        val peerName = intent.getStringExtra(AppNotificationHelper.EXTRA_OPEN_CHAT_PEER_NAME)
        val openFriendsTab = intent.getBooleanExtra("extra_open_friends_tab", false)
        val chatPeer = if (peerId > 0L) {
            FriendUserDto(
                id = peerId,
                username = peerName.orEmpty().ifBlank { "好友" },
                nickname = peerName,
                avatarUrl = null
            )
        } else {
            null
        }
        NotificationNavState.publish(
            NotificationNavTarget(
                openMessagesTab = true,
                openFriendsTab = openFriendsTab,
                chatPeer = chatPeer
            )
        )
        intent.removeExtra(AppNotificationHelper.EXTRA_OPEN_MESSAGES)
        intent.removeExtra(AppNotificationHelper.EXTRA_OPEN_CHAT_PEER_ID)
        intent.removeExtra(AppNotificationHelper.EXTRA_OPEN_CHAT_PEER_NAME)
        intent.removeExtra("extra_open_friends_tab")
    }
}
