package com.example.ui

import android.app.Application
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.data.model.PreferredWorkspaceMode
import com.example.data.model.UiState
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.AiRepository
import com.example.data.repository.FirestoreRepository
import com.example.data.repository.authStateFlow
import com.example.ui.components.SaaraAnimatedOrb
import com.example.ui.screens.AssistantWorkspaceScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.SettingsProfileScreen
import com.example.ui.screens.StudioScreen
import com.example.ui.theme.DeepNight
import com.example.ui.theme.DeepVioletContainer
import com.example.ui.theme.ObsidianGradientBrush
import com.example.ui.theme.PurpleCard
import com.example.ui.theme.SoftAmethyst
import com.example.ui.theme.TextMuted
import com.example.ui.viewmodel.SaaraViewModel
import com.example.ui.viewmodel.StudioViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

enum class SaaraTab(
    val routeId: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    ASSISTANT("assistant", R.string.nav_assistant, Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome),
    STUDIO("studio", R.string.nav_studio, Icons.Rounded.AutoFixHigh, Icons.Outlined.AutoFixHigh),
    HISTORY("history", R.string.nav_history, Icons.Rounded.History, Icons.Outlined.History),
    PROFILE("profile", R.string.nav_profile, Icons.Rounded.Person, Icons.Outlined.Person)
}

@Composable
fun AppNavigation(auth: FirebaseAuth = Firebase.auth) {
    val currentUser by auth.authStateFlow()
        .collectAsStateWithLifecycle(initialValue = auth.currentUser)

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { })
    } else {
        key(user.uid) {
            AuthenticatedSaaraShell(
                userId = user.uid,
                displayName = user.displayName ?: "SAARA Explorer",
                email = user.email,
                photoUrl = user.photoUrl?.toString()
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthenticatedSaaraShell(
    userId: String,
    displayName: String,
    email: String?,
    photoUrl: String?
) {
    val app = LocalContext.current.applicationContext as Application
    val databaseId = remember(app) { app.getString(R.string.firestore_database_id) }

    val aiRepository = remember { AiRepository() }
    val firestoreRepository = remember(databaseId) {
        FirestoreRepository(FirebaseFirestore.getInstance(databaseId))
    }
    val preferencesRepository = remember(app) { UserPreferencesRepository(app) }

    val saaraViewModel: SaaraViewModel = viewModel(
        key = userId,
        factory = SaaraViewModel.provideFactory(
            currentUserId = userId,
            displayName = displayName,
            email = email,
            photoUrl = photoUrl,
            firestoreRepository = firestoreRepository,
            aiRepository = aiRepository,
            preferencesRepository = preferencesRepository
        )
    )

    val studioViewModel: StudioViewModel = viewModel(
        key = "studio_$userId",
        factory = StudioViewModel.provideFactory(aiRepository)
    )

    var currentTab by rememberSaveable { mutableStateOf(SaaraTab.ASSISTANT) }
    var appliedStartupTab by rememberSaveable { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    val profileState by saaraViewModel.userProfileState.collectAsStateWithLifecycle()

    LaunchedEffect(profileState) {
        if (!appliedStartupTab && profileState is UiState.Success) {
            val pref = (profileState as UiState.Success).data?.preferredMode
            if (pref == PreferredWorkspaceMode.IMAGE.id) {
                currentTab = SaaraTab.STUDIO
            }
            appliedStartupTab = true
        }
    }

    LaunchedEffect(Unit) {
        saaraViewModel.statusMessage.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    if (currentTab != SaaraTab.ASSISTANT) {
        BackHandler {
            currentTab = SaaraTab.ASSISTANT
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianGradientBrush)
    ) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = DeepNight.copy(alpha = 0.85f),
                        titleContentColor = MaterialTheme.colorScheme.onBackground
                    ),
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            SaaraAnimatedOrb(size = 32.dp)
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = stringResource(R.string.app_name),
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = stringResource(R.string.app_tagline),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SoftAmethyst
                                )
                            }
                        }
                    }
                )
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = PurpleCard.copy(alpha = 0.96f),
                        tonalElevation = 6.dp
                    ) {
                        SaaraTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes)
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes)) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = Color.White,
                                    selectedTextColor = SoftAmethyst,
                                    indicatorColor = DeepVioletContainer,
                                    unselectedIconColor = TextMuted,
                                    unselectedTextColor = TextMuted
                                ),
                                modifier = Modifier.testTag("nav_${tab.routeId}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = PurpleCard.copy(alpha = 0.88f),
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        Spacer(modifier = Modifier.size(12.dp))
                        SaaraTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes)
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes)) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = Color.White,
                                    selectedTextColor = SoftAmethyst,
                                    indicatorColor = DeepVioletContainer,
                                    unselectedIconColor = TextMuted,
                                    unselectedTextColor = TextMuted
                                ),
                                modifier = Modifier.testTag("rail_${tab.routeId}")
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    when (currentTab) {
                        SaaraTab.ASSISTANT -> AssistantWorkspaceScreen(viewModel = saaraViewModel)
                        SaaraTab.STUDIO -> StudioScreen(studioViewModel = studioViewModel)
                        SaaraTab.HISTORY -> HistoryScreen(
                            viewModel = saaraViewModel,
                            onOpenConversation = { conversation ->
                                saaraViewModel.openConversation(conversation)
                                currentTab = SaaraTab.ASSISTANT
                            },
                            onStartNewChat = {
                                saaraViewModel.startNewConversation()
                                currentTab = SaaraTab.ASSISTANT
                            }
                        )
                        SaaraTab.PROFILE -> SettingsProfileScreen(
                            viewModel = saaraViewModel,
                            fallbackName = displayName,
                            fallbackEmail = email,
                            fallbackPhotoUrl = photoUrl,
                            userId = userId
                        )
                    }
                }
            }
        }
    }
}
