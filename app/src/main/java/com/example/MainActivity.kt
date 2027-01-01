package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.performSignOut
import com.example.data.ArenaMatch
import com.example.data.ArenaPoll
import com.example.data.ArenaRepository
import com.example.data.ChatMessage
import com.example.data.GroupRepository
import com.example.data.PastMatch
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.ui.ArenaViewModel
import com.example.ui.components.ArenaBottomBar
import com.example.ui.components.QuickOnboardingSheet
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.GroupsScreen
import com.example.ui.screens.HangoutScreen
import com.example.ui.screens.LineupsScreen
import com.example.ui.screens.MatchesScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.theme.ArenaBackground
import com.example.ui.theme.ArenaSurface
import com.example.ui.theme.ChampGold
import com.example.ui.theme.MatchDayArenaTheme
import com.example.ui.theme.NeonBlue
import com.example.ui.theme.StatusFull
import com.example.ui.theme.TextPrimary
import com.example.update.UpdatePrompt
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MatchDayArenaTheme {
                AppContent()
            }
        }
    }
}

@Composable
private fun AppContent() {
    UpdatePrompt()
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose {
            Firebase.auth.removeAuthStateListener(listener)
        }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        key(user.uid) {
            ArenaMainShell(
                currentUserId = user.uid,
                displayName = user.displayName.orEmpty(),
                email = user.email.orEmpty()
            )
        }
    }
}

@Composable
private fun ArenaMainShell(
    currentUserId: String,
    displayName: String,
    email: String
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: ArenaViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                ArenaViewModel(
                    repository = ArenaRepository(db),
                    groupRepository = GroupRepository(db),
                    currentUserId = currentUserId,
                    initialDisplayName = displayName,
                    initialEmail = email
                )
            }
        }
    )

    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val selectedMatchId by viewModel.selectedMatchId.collectAsStateWithLifecycle()
    val isBusy by viewModel.isActionBusy.collectAsStateWithLifecycle()

    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val matchesState by viewModel.matchesState.collectAsStateWithLifecycle()
    val pastMatchesState by viewModel.pastMatchesState.collectAsStateWithLifecycle()
    val messagesState by viewModel.messagesState.collectAsStateWithLifecycle()
    val pollsState by viewModel.pollsState.collectAsStateWithLifecycle()
    val groupsState by viewModel.groupsState.collectAsStateWithLifecycle()
    val groupMessagesState by viewModel.groupMessagesState.collectAsStateWithLifecycle()
    val selectedGroupId by viewModel.selectedGroupId.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(Unit) {
        viewModel.toastMessage.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    var onboardingDismissed by remember { mutableStateOf(false) }

    val profile: UserProfile? = (profileState as? UiState.Success)?.data
    val matches: List<ArenaMatch> = (matchesState as? UiState.Success)?.data.orEmpty()
    val pastMatches: List<PastMatch> = (pastMatchesState as? UiState.Success)?.data.orEmpty()
    val messages: List<ChatMessage> = (messagesState as? UiState.Success)?.data.orEmpty()
    val polls: List<ArenaPoll> = (pollsState as? UiState.Success)?.data.orEmpty()
    val groups = (groupsState as? UiState.Success)?.data.orEmpty()
    val groupMessages = (groupMessagesState as? UiState.Success)?.data.orEmpty()
    val selectedGroup = groups.firstOrNull { it.id == selectedGroupId }
    val activeMatch = matches.firstOrNull { it.id == selectedMatchId } ?: matches.firstOrNull()

    // Back button returns to Home (Matches) tab from secondary tabs
    BackHandler(enabled = selectedTab != 0) {
        viewModel.selectTab(0)
    }

    // Centered mobile app shell on tablets/wide screens, full-bleed on phones
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ArenaBackground),
        contentAlignment = Alignment.TopCenter
    ) {
        // Full-screen background image with a dark overlay so text stays readable
        Image(
            painter = painterResource(R.drawable.img_arena_hero_1798305818537),
            contentDescription = null,
            modifier = Modifier.matchParentSize(),
            contentScale = ContentScale.Crop
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(ArenaBackground.copy(alpha = 0.86f))
        )
        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp),
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = {
                SnackbarHost(hostState = snackbarHostState) { data ->
                    Snackbar(
                        modifier = Modifier.padding(12.dp),
                        shape = RoundedCornerShape(14.dp),
                        containerColor = ArenaSurface,
                        contentColor = TextPrimary
                    ) {
                        Text(data.visuals.message)
                    }
                }
            },
            bottomBar = {
                ArenaBottomBar(
                    selectedTab = selectedTab,
                    onSelectTab = viewModel::selectTab
                )
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                val isInitialLoading = matchesState is UiState.Loading && matches.isEmpty()
                val errorMessage = (matchesState as? UiState.Error)?.message

                when {
                    isInitialLoading -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(bottom = 28.dp)
                        ) {
                            CircularProgressIndicator(
                                color = NeonBlue,
                                modifier = Modifier.align(Alignment.Center)
                            )
                            Text(
                                text = androidx.compose.ui.res.stringResource(R.string.powered_by_author),
                                fontFamily = com.example.ui.theme.BrandFontFamily,
                                fontSize = androidx.compose.ui.unit.TextUnit(11f, androidx.compose.ui.unit.TextUnitType.Sp),
                                color = ChampGold.copy(alpha = 0.65f),
                                modifier = Modifier.align(Alignment.BottomCenter)
                            )
                        }
                    }
                    errorMessage != null && matches.isEmpty() -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = errorMessage,
                                color = StatusFull
                            )
                        }
                    }
                    else -> {
                        Crossfade(targetState = selectedTab, label = "arena_tabs") { tab ->
                            when (tab) {
                                0 -> MatchesScreen(
                                    matches = matches,
                                    selectedMatchId = selectedMatchId,
                                    profile = profile,
                                    isBusy = isBusy,
                                    onSelectMatch = viewModel::selectMatch,
                                    onToggleBooking = { m -> viewModel.toggleBooking(m, profile) },
                                    onRemoveAndPromote = viewModel::removeConfirmedAndPromote,
                                    onSaveMatch = viewModel::saveMatch,
                                    onDeleteMatch = viewModel::deleteMatch,
                                    onSetBookingOpen = viewModel::setMatchBookingOpen
                                )
                                1 -> LineupsScreen(
                                    activeMatch = activeMatch,
                                    pastMatches = pastMatches,
                                    isBusy = isBusy,
                                    onAutoBalance = viewModel::autoBalanceMatchTeams,
                                    onVoteMvp = viewModel::voteMvp
                                )
                                2 -> HangoutScreen(
                                    messages = messages,
                                    polls = polls,
                                    onSendMessage = { text -> viewModel.sendChatMessage(text, profile, messages) },
                                    onReact = viewModel::reactToMessage,
                                    onTogglePin = viewModel::togglePinMessage,
                                    onVotePoll = viewModel::votePoll
                                )
                                3 -> GroupsScreen(
                                    groups = groups,
                                    selectedGroup = selectedGroup,
                                    groupMessages = groupMessages,
                                    currentUid = currentUserId,
                                    isBusy = isBusy,
                                    onCreateGroup = viewModel::createGroup,
                                    onJoinGroup = viewModel::joinGroup,
                                    onSelectGroup = viewModel::selectGroup,
                                    onSendGroupMessage = viewModel::sendGroupMessage,
                                    matches = matches,
                                    onBookForGroup = { matchId, groupId, seats, phone, visibility ->
                                        viewModel.bookForGroup(matchId, groupId, seats, phone, visibility)
                                    },
                                    onRemoveTicket = viewModel::removeGroupTicket
                                )
                                4 -> ProfileScreen(
                                    profile = profile,
                                    isBusy = isBusy,
                                    onSaveProfile = { nick, phone, pos, num ->
                                        viewModel.saveProfile(nick, phone, pos, num)
                                    },
                                    onUpdatePrefs = viewModel::updateNotificationPrefs,
                                    onSignOut = {
                                        performSignOut(credentialManager, scope)
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (profile != null && !profile.onboardingDone && !onboardingDismissed) {
        QuickOnboardingSheet(
            initialNickname = profile.nickname,
            initialPhone = profile.phone,
            isBusy = isBusy,
            onSubmit = { nick, phone, pos, num ->
                viewModel.saveProfile(nick, phone, pos, num) {
                    onboardingDismissed = true
                }
            },
            onDismiss = { onboardingDismissed = true }
        )
    }
}
