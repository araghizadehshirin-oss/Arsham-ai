package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.FirestoreRepository
import com.example.data.authStateFlow
import com.example.data.isVerifiedAdmin
import com.example.data.signOutUser
import com.example.ui.components.CosmicGlassCard
import com.example.ui.components.SpaceBackdrop
import com.example.ui.theme.CosmicCyan
import com.example.ui.theme.CosmicError
import com.example.ui.theme.NebulaViolet
import com.example.ui.theme.SpaceDeep
import com.example.ui.theme.SpaceGlassBorder
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.StarMist
import com.example.ui.theme.StarMuted
import com.example.ui.theme.StarWhite
import com.example.ui.theme.StarlightGold
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

private enum class ArshamTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String
) {
    CHAT("چت", Icons.AutoMirrored.Filled.Chat, Icons.AutoMirrored.Outlined.Chat, "tab_chat"),
    VOICE("صوتی", Icons.Default.Mic, Icons.Outlined.Mic, "tab_voice"),
    IMAGE("تصویر", Icons.Default.Image, Icons.Outlined.Image, "tab_image"),
    STUDIO("استودیو", Icons.Default.AutoAwesome, Icons.Outlined.AutoAwesome, "tab_studio"),
    ADMIN("مدیریت", Icons.Default.AdminPanelSettings, Icons.Outlined.AdminPanelSettings, "tab_admin")
}

@Composable
fun ArshamApp() {
    val auth = remember { Firebase.auth }
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        SpaceBackdrop {
            val user = currentUser
            if (user == null) {
                AuthScreen(onAuthSuccess = {})
            } else {
                key(user.uid) {
                    AuthenticatedArshamRoot(
                        userId = user.uid,
                        userEmail = user.email.orEmpty(),
                        isAdmin = isVerifiedAdmin(user)
                    )
                }
            }
        }
    }
}

@Composable
private fun AuthenticatedArshamRoot(
    userId: String,
    userEmail: String,
    isAdmin: Boolean
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    val repository = remember(userId) { FirestoreRepository(context) }
    val viewModel: ArshamViewModel = viewModel(
        key = userId,
        factory = ArshamViewModel.provideFactory(repository, userId, isAdmin)
    )

    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val regBusy by viewModel.registrationBusy.collectAsStateWithLifecycle()
    val regError by viewModel.registrationError.collectAsStateWithLifecycle()

    val performSignOut: () -> Unit = {
        signOutUser(credentialManager, scope)
    }

    // Verified admin enters immediately; regular users must complete mandatory registration first
    if (!isAdmin) {
        when (val state = profileState) {
            is ProfileState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = CosmicCyan)
                        Spacer(modifier = Modifier.padding(6.dp))
                        Text("در حال بررسی حساب کاربری...", color = StarMist)
                    }
                }
                return
            }
            is ProfileState.Missing -> {
                MandatoryRegistrationScreen(
                    userEmail = userEmail,
                    isBusy = regBusy,
                    serverError = regError,
                    onSubmit = { f, l, nid, ph, ok -> viewModel.submitRegistration(f, l, nid, ph, ok) },
                    onSignOut = performSignOut,
                    onClearError = { viewModel.clearRegistrationError() }
                )
                return
            }
            is ProfileState.Error -> {
                Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    CosmicGlassCard(borderColor = CosmicError.copy(alpha = 0.5f)) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("خطا در بارگذاری پروفایل", style = MaterialTheme.typography.titleMedium, color = CosmicError)
                            Spacer(modifier = Modifier.padding(4.dp))
                            Text(state.message, color = StarWhite)
                            Spacer(modifier = Modifier.padding(8.dp))
                            IconButton(onClick = performSignOut) {
                                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "خروج", tint = StarWhite)
                            }
                        }
                    }
                }
                return
            }
            is ProfileState.Ready -> Unit
        }
    }

    val tabs = remember(isAdmin) {
        if (isAdmin) ArshamTab.entries else ArshamTab.entries.filter { it != ArshamTab.ADMIN }
    }
    var currentTab by remember { mutableStateOf(ArshamTab.CHAT) }

    val chatMessages by viewModel.chatMessages.collectAsStateWithLifecycle()
    val chatGenState by viewModel.chatGenState.collectAsStateWithLifecycle()
    val imageGenState by viewModel.imageGenState.collectAsStateWithLifecycle()
    val videoGenState by viewModel.videoGenState.collectAsStateWithLifecycle()
    val musicGenState by viewModel.musicGenState.collectAsStateWithLifecycle()
    val voiceGenState by viewModel.voiceGenState.collectAsStateWithLifecycle()
    val adminUsersState by viewModel.adminUsersState.collectAsStateWithLifecycle()
    val inspectedMessages by viewModel.inspectedUserMessages.collectAsStateWithLifecycle()
    val inspectedLoading by viewModel.inspectedLoading.collectAsStateWithLifecycle()

    val displayName = when {
        isAdmin -> "مدیر سامانه"
        profileState is ProfileState.Ready -> (profileState as ProfileState.Ready).profile.let { "${it.firstName} ${it.lastName}" }
        else -> userEmail
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                Surface(
                    color = SpaceDeep.copy(alpha = 0.72f),
                    border = androidx.compose.foundation.BorderStroke(0.5.dp, SpaceGlassBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            AsyncImage(
                                model = R.drawable.img_arsham_logo,
                                contentDescription = "لوگوی Arsham AI",
                                placeholder = if (androidx.compose.ui.platform.LocalInspectionMode.current) {
                                    painterResource(R.drawable.img_arsham_logo)
                                } else null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "ARSHAM AI",
                                    fontFamily = SpaceGroteskFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 18.sp,
                                    color = CosmicCyan,
                                    letterSpacing = 1.5.sp
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = displayName,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isAdmin) StarlightGold else StarMist
                                    )
                                    if (isAdmin) {
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = StarlightGold.copy(alpha = 0.16f)
                                        ) {
                                            Text(
                                                text = "ادمین",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = StarlightGold,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        IconButton(
                            onClick = performSignOut,
                            modifier = Modifier.testTag("sign_out_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Logout,
                                contentDescription = "خروج از حساب",
                                tint = StarMist
                            )
                        }
                    }
                }
            },
            bottomBar = {
                if (!useRail) {
                    Surface(
                        color = SpaceDeep.copy(alpha = 0.88f),
                        border = androidx.compose.foundation.BorderStroke(0.5.dp, SpaceGlassBorder)
                    ) {
                        NavigationBar(
                            containerColor = Color.Transparent,
                            tonalElevation = 0.dp,
                            modifier = Modifier.navigationBarsPadding()
                        ) {
                            tabs.forEach { tab ->
                                val selected = currentTab == tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { currentTab = tab },
                                    icon = {
                                        Icon(
                                            if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    },
                                    label = {
                                        Text(tab.label, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = if (tab == ArshamTab.ADMIN) StarlightGold else CosmicCyan,
                                        selectedTextColor = if (tab == ArshamTab.ADMIN) StarlightGold else CosmicCyan,
                                        unselectedIconColor = StarMuted,
                                        unselectedTextColor = StarMuted,
                                        indicatorColor = if (tab == ArshamTab.ADMIN) {
                                            StarlightGold.copy(alpha = 0.16f)
                                        } else {
                                            NebulaViolet.copy(alpha = 0.25f)
                                        }
                                    ),
                                    modifier = Modifier.testTag(tab.tag)
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .imePadding()
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = SpaceDeep.copy(alpha = 0.78f),
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        tabs.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = if (tab == ArshamTab.ADMIN) StarlightGold else CosmicCyan,
                                    selectedTextColor = if (tab == ArshamTab.ADMIN) StarlightGold else CosmicCyan,
                                    unselectedIconColor = StarMuted,
                                    unselectedTextColor = StarMuted,
                                    indicatorColor = NebulaViolet.copy(alpha = 0.25f)
                                ),
                                modifier = Modifier.testTag(tab.tag)
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    when (currentTab) {
                        ArshamTab.CHAT -> ChatScreen(
                            messages = chatMessages,
                            genState = chatGenState,
                            onSend = viewModel::sendChatMessage,
                            onDismissError = viewModel::clearChatError
                        )
                        ArshamTab.VOICE -> VoiceChatScreen(
                            genState = voiceGenState,
                            onSendVoiceTurn = viewModel::sendVoiceTurn,
                            onResetVoiceState = viewModel::resetVoiceState
                        )
                        ArshamTab.IMAGE -> ImageStudioScreen(
                            state = imageGenState,
                            onGenerate = viewModel::generateImage
                        )
                        ArshamTab.STUDIO -> CreativeStudioScreen(
                            videoState = videoGenState,
                            musicState = musicGenState,
                            onGenerateVideoScript = viewModel::generateVideoScript,
                            onGenerateMusicLyrics = viewModel::generateMusicLyrics
                        )
                        ArshamTab.ADMIN -> if (isAdmin) {
                            AdminPanelScreen(
                                usersState = adminUsersState,
                                inspectedMessages = inspectedMessages,
                                inspectedLoading = inspectedLoading,
                                onInspectUser = { u -> viewModel.inspectUserMessages(u.userId) },
                                onClearInspection = viewModel::clearInspection,
                                onDeleteMessage = viewModel::deleteAdminMessage,
                                onDeleteUser = viewModel::deleteAdminUser
                            )
                        }
                    }
                }
            }
        }
    }
}
