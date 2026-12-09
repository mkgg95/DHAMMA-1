package com.dhammaaudiopro

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dhammaaudiopro.data.model.AppTab
import com.dhammaaudiopro.data.model.DhammaAudio
import com.dhammaaudiopro.data.model.DhammaCatalogConstants
import com.dhammaaudiopro.data.model.Teacher
import com.dhammaaudiopro.service.DhammaPlaybackService
import com.dhammaaudiopro.ui.components.DhammaRaisedButton
import com.dhammaaudiopro.ui.components.FullAudioPlayerOverlay
import com.dhammaaudiopro.ui.components.MiniAudioPlayerDock
import com.dhammaaudiopro.ui.screens.HomeScreen
import com.dhammaaudiopro.ui.screens.LibraryScreen
import com.dhammaaudiopro.ui.screens.SavedScreen
import com.dhammaaudiopro.ui.screens.SettingsScreen
import com.dhammaaudiopro.ui.screens.TeachersScreen
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.luminance
import com.dhammaaudiopro.ui.theme.DhammaAudioTheme
import com.dhammaaudiopro.ui.theme.EmeraldAccent
import com.dhammaaudiopro.ui.theme.OfflineBannerTeal
import com.dhammaaudiopro.ui.theme.SageMintAccent
import com.dhammaaudiopro.ui.theme.SecondaryBaseLip
import com.dhammaaudiopro.ui.theme.SecondaryCapBottom
import com.dhammaaudiopro.viewmodel.DhammaViewModel

class MainActivity : ComponentActivity() {
    private val viewModel: DhammaViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        handleNotificationIntent(intent)

        setContent {
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            LaunchedEffect(settings.darkTheme) {
                val barStyle = if (settings.darkTheme) {
                    SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
                }
                enableEdgeToEdge(statusBarStyle = barStyle, navigationBarStyle = barStyle)
            }
            DhammaAudioTheme(darkTheme = settings.darkTheme) {
                DhammaAppShell(
                    viewModel = viewModel,
                    onShareApp = { shareText(getString(R.string.share_app_text), getString(R.string.share_app_chooser)) },
                    onShareAudio = { audio -> shareAudio(audio) },
                    onShareTeacher = { teacher -> shareTeacher(teacher) },
                    onContactDeveloper = { openExternalUrl(DhammaCatalogConstants.DEVELOPER_FACEBOOK_URL) },
                    onCopySupportEmail = { email -> copySupportEmail(email) },
                    onOpenSupportEmail = { subject, body -> openSupportEmail(subject, body) }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleNotificationIntent(intent)
    }

    private fun handleNotificationIntent(intent: Intent?) {
        if (intent?.getBooleanExtra(DhammaPlaybackService.EXTRA_OPEN_PLAYER, false) == true) {
            if (viewModel.playerState.value.currentTrack != null) {
                viewModel.setPlayerExpanded(true)
            }
        }
    }

    private fun shareText(text: String, chooserTitle: String) {
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        try {
            startActivity(Intent.createChooser(send, chooserTitle))
        } catch (_: Exception) {
        }
    }

    private fun shareAudio(audio: DhammaAudio) {
        val body = "${audio.title}\nဆရာတော်: ${audio.teacherName}\n\nDHAMMA AUDIO တွင် နာယူနိုင်ပါသည်။"
        shareText(body, getString(R.string.share_audio_chooser))
    }

    private fun shareTeacher(teacher: Teacher) {
        val body = "${teacher.name} — တရားတော် ${teacher.audioCount} ပုဒ်\nDHAMMA AUDIO တွင် နာယူနိုင်ပါသည်။"
        shareText(body, getString(R.string.share_audio_chooser))
    }

    private fun openExternalUrl(url: String) {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (_: Exception) {
            viewModel.showSnackbar("လင့်ခ်ကို ဖွင့်၍ မရပါ")
        }
    }

    private fun copySupportEmail(email: String) {
        val clipboard = getSystemService(ClipboardManager::class.java)
        clipboard?.setPrimaryClip(ClipData.newPlainText("DHAMMA AUDIO Support Email", email))
        viewModel.showSnackbar("$email ကို ကူးယူပြီးပါပြီ")
    }

    private fun openSupportEmail(subject: String, body: String) {
        val emailIntent = Intent(Intent.ACTION_SENDTO).apply {
            data = Uri.parse("mailto:")
            putExtra(Intent.EXTRA_EMAIL, arrayOf(DhammaCatalogConstants.SUPPORT_EMAIL))
            putExtra(Intent.EXTRA_SUBJECT, subject)
            if (body.isNotBlank()) {
                putExtra(Intent.EXTRA_TEXT, body)
            }
        }
        try {
            startActivity(Intent.createChooser(emailIntent, "Email ဖြင့် ဆက်သွယ်ရန်"))
        } catch (_: Exception) {
            copySupportEmail(DhammaCatalogConstants.SUPPORT_EMAIL)
            viewModel.showSnackbar("Email App မတွေ့သဖြင့် ${DhammaCatalogConstants.SUPPORT_EMAIL} ကို ကူးယူပေးထားပါသည်")
        }
    }
}

private data class NavTabItem(
    val tab: AppTab,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val NAV_TABS = listOf(
    NavTabItem(AppTab.HOME, R.string.tab_home, Icons.Rounded.Home, Icons.Outlined.Home),
    NavTabItem(AppTab.DHAMMA, R.string.tab_dhamma, Icons.Rounded.GraphicEq, Icons.Outlined.GraphicEq),
    NavTabItem(AppTab.TEACHERS, R.string.tab_teachers, Icons.Rounded.Groups, Icons.Outlined.Groups),
    NavTabItem(AppTab.SAVED, R.string.tab_saved, Icons.Rounded.Bookmark, Icons.Outlined.BookmarkBorder),
    NavTabItem(AppTab.SETTINGS, R.string.tab_settings, Icons.Rounded.Settings, Icons.Outlined.Settings)
)

@Composable
private fun DhammaAppShell(
    viewModel: DhammaViewModel,
    onShareApp: () -> Unit,
    onShareAudio: (DhammaAudio) -> Unit,
    onShareTeacher: (Teacher) -> Unit,
    onContactDeveloper: () -> Unit,
    onCopySupportEmail: (String) -> Unit,
    onOpenSupportEmail: (subject: String, body: String) -> Unit
) {
    val context = LocalContext.current
    val activeTab by viewModel.activeTab.collectAsStateWithLifecycle()
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val stats by viewModel.stats.collectAsStateWithLifecycle()
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    val allSayadaws by viewModel.allSayadaws.collectAsStateWithLifecycle()
    val featuredSayadaws by viewModel.featuredSayadaws.collectAsStateWithLifecycle()
    val popularSayadaws by viewModel.popularSayadaws.collectAsStateWithLifecycle()
    val latestAudios by viewModel.latestAudios.collectAsStateWithLifecycle()
    val suttaCounts by viewModel.suttaCounts.collectAsStateWithLifecycle()
    val continueItem by viewModel.continueListening.collectAsStateWithLifecycle()
    val recentItems by viewModel.recentlyPlayed.collectAsStateWithLifecycle()
    val favoriteAudioIds by viewModel.favoriteAudioIds.collectAsStateWithLifecycle()
    val favoriteTeacherIds by viewModel.favoriteTeacherIds.collectAsStateWithLifecycle()
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val downloads by viewModel.downloads.collectAsStateWithLifecycle()
    val savedAudioCache by viewModel.savedAudioCache.collectAsStateWithLifecycle()
    val searchHistory by viewModel.searchHistory.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val libraryState by viewModel.libraryState.collectAsStateWithLifecycle()
    val teacherDirQuery by viewModel.teacherDirQuery.collectAsStateWithLifecycle()
    val teacherDirSort by viewModel.teacherDirSort.collectAsStateWithLifecycle()
    val teacherDetail by viewModel.teacherDetail.collectAsStateWithLifecycle()
    val playerState by viewModel.playerState.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()
    val showExitDialog by viewModel.showExitDialog.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(snackbarMessage) {
        val msg = snackbarMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearSnackbar()
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.updateSettings { it.copy(notificationsEnabled = granted) }
    }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val hasPerm = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!hasPerm) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    val handleNotificationToggle: (Boolean) -> Unit = { enable ->
        if (enable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val hasPerm = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (hasPerm) {
                viewModel.updateSettings { it.copy(notificationsEnabled = true) }
            } else {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        } else {
            viewModel.updateSettings { it.copy(notificationsEnabled = enable) }
        }
    }

    val downloadsById = remember(downloads) { downloads.associateBy { it.audioId } }
    val completedDownloads = remember(downloads) { downloads.filter { it.status == "completed" } }
    val completedBytes = remember(completedDownloads) {
        completedDownloads.sumOf { if (it.bytesDownloaded > 0) it.bytesDownloaded else it.totalBytes }
    }

    // Back returns to Home tab from secondary tabs; on Home tab, confirms before exiting
    BackHandler(enabled = activeTab != AppTab.HOME && !playerState.expanded && teacherDetail.teacher == null && !showExitDialog) {
        viewModel.selectTab(AppTab.HOME)
    }
    BackHandler(enabled = activeTab == AppTab.HOME && !playerState.expanded && teacherDetail.teacher == null && !showExitDialog) {
        viewModel.requestExitDialog()
    }

    val hasMiniPlayer = playerState.currentTrack != null && !playerState.expanded
    val activeTeacherPhotoUrl = remember(playerState.currentTrack, allSayadaws) {
        val current = playerState.currentTrack ?: return@remember ""
        allSayadaws.firstOrNull {
            (current.teacherId.isNotBlank() && it.id == current.teacherId) ||
                it.name.equals(current.teacherName, ignoreCase = true)
        }?.photoUrl.orEmpty()
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 700.dp
        val bottomListExtraDp = if (useRail) {
            if (hasMiniPlayer) 24 else 12
        } else {
            16
        }

        Row(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            if (useRail) {
                NavigationRail(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier
                        .fillMaxHeight()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                ) {
                    Spacer(Modifier.height(12.dp))
                    Image(
                        painter = painterResource(R.drawable.buddha_app_icon),
                        contentDescription = stringResource(R.string.app_name),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(10.dp))
                    )
                    Spacer(Modifier.height(16.dp))
                    NAV_TABS.forEach { item ->
                        val selected = activeTab == item.tab
                        NavigationRailItem(
                            selected = selected,
                            onClick = { viewModel.selectTab(item.tab) },
                            icon = {
                                Icon(
                                    imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                    contentDescription = stringResource(item.labelRes)
                                )
                            },
                            label = { Text(stringResource(item.labelRes), maxLines = 1) },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.tertiary,
                                selectedTextColor = MaterialTheme.colorScheme.onSurface,
                                unselectedIconColor = MaterialTheme.colorScheme.primary,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer
                            ),
                            modifier = Modifier.testTag("nav_rail_${item.tab.name.lowercase()}")
                        )
                    }
                }
            }

            Scaffold(
                modifier = Modifier.weight(1f),
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                snackbarHost = { SnackbarHost(snackbarHostState) },
                topBar = {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surfaceContainerLow)
                            .statusBarsPadding()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp)
                                .padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Image(
                                        painter = painterResource(R.drawable.buddha_app_icon),
                                        contentDescription = stringResource(R.string.app_name),
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                                Text(
                                    text = stringResource(R.string.app_name),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onBackground,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(
                                onClick = onShareApp,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("topbar_share_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Share,
                                    contentDescription = stringResource(R.string.action_share),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        if (!isOnline) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(OfflineBannerTeal)
                                    .padding(horizontal = 16.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.WifiOff, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                                Text(
                                    text = stringResource(R.string.offline_banner),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    maxLines = 2
                                )
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                },
                bottomBar = {
                    if (!useRail) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .navigationBarsPadding()
                                .padding(horizontal = 12.dp)
                                .padding(bottom = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (hasMiniPlayer) {
                                MiniAudioPlayerDock(
                                    state = playerState,
                                    teacherPhotoUrl = activeTeacherPhotoUrl,
                                    onExpand = { viewModel.setPlayerExpanded(true) },
                                    onTogglePlayPause = { viewModel.togglePlayPause() },
                                    onClose = { viewModel.closePlayer() },
                                    modifier = Modifier.padding(horizontal = 2.dp)
                                )
                            }
                            FloatingBottomNavBar(
                                activeTab = activeTab,
                                onSelectTab = { viewModel.selectTab(it) }
                            )
                        }
                    } else if (hasMiniPlayer) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .navigationBarsPadding()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            MiniAudioPlayerDock(
                                state = playerState,
                                teacherPhotoUrl = activeTeacherPhotoUrl,
                                onExpand = { viewModel.setPlayerExpanded(true) },
                                onTogglePlayPause = { viewModel.togglePlayPause() },
                                onClose = { viewModel.closePlayer() },
                                modifier = Modifier.widthIn(max = 720.dp)
                            )
                        }
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 840.dp)
                    ) {
                        when (activeTab) {
                            AppTab.HOME -> HomeScreen(
                                stats = stats,
                                suttaCounts = suttaCounts,
                                downloadCount = completedDownloads.size,
                                featuredSayadaws = featuredSayadaws,
                                popularSayadaws = popularSayadaws,
                                categories = categories,
                                latestAudios = latestAudios,
                                continueItem = continueItem,
                                recentItems = recentItems,
                                currentAudioId = playerState.currentTrack?.id,
                                isPlaying = playerState.isPlaying,
                                favoriteAudioIds = favoriteAudioIds,
                                notificationsEnabled = settings.notificationsEnabled,
                                bottomPaddingDp = bottomListExtraDp,
                                onToggleNotifications = { handleNotificationToggle(!settings.notificationsEnabled) },
                                onOpenSearch = { viewModel.openSearchFromHome() },
                                onSelectCategory = { viewModel.openCategoryFromHome(it) },
                                onSelectTeacher = { viewModel.openTeacher(it) },
                                onViewAllTeachers = { viewModel.selectTab(AppTab.TEACHERS) },
                                onViewAllAudios = { viewModel.selectTab(AppTab.DHAMMA) },
                                onPlayAudio = { audio, q -> viewModel.playAudio(audio, q) },
                                onResumeProgress = { viewModel.resumeProgress(it) },
                                onToggleFavoriteAudio = { viewModel.toggleFavoriteAudio(it) },
                                onShareAudio = onShareAudio,
                                onSyncRetry = { viewModel.syncLibrary(10) }
                            )

                            AppTab.DHAMMA -> LibraryScreen(
                                state = libraryState,
                                categories = categories,
                                searchHistory = searchHistory,
                                favoriteAudioIds = favoriteAudioIds,
                                downloadsById = downloadsById,
                                playlists = playlists,
                                currentAudioId = playerState.currentTrack?.id,
                                isPlaying = playerState.isPlaying,
                                bottomPaddingDp = bottomListExtraDp,
                                onQueryChange = { viewModel.setLibraryQuery(it) },
                                onSubmitSearch = { viewModel.submitLibrarySearch(it) },
                                onClearSearchHistory = { viewModel.clearSearchHistory() },
                                onCategoryChange = { viewModel.setLibraryCategory(it) },
                                onSortChange = { viewModel.setLibrarySort(it) },
                                onToggleViewMode = { viewModel.toggleLibraryViewMode() },
                                onLoadMore = { viewModel.loadMoreLibraryAudios() },
                                onIndexMore = { viewModel.indexMoreSayadaws() },
                                onPlayAudio = { audio, q -> viewModel.playAudio(audio, q) },
                                onToggleFavorite = { viewModel.toggleFavoriteAudio(it) },
                                onDownload = { viewModel.startDownload(it) },
                                onCancelDownload = { viewModel.cancelDownload(it) },
                                onAddToPlaylist = { plId, aId -> viewModel.addAudioToPlaylist(plId, aId) },
                                onCreatePlaylistWithAudio = { name, aId -> viewModel.createPlaylist(name, "", aId) },
                                onBackToHome = if (libraryState.categoryId != "all") ({ viewModel.selectTab(AppTab.HOME) }) else null
                            )

                            AppTab.TEACHERS -> TeachersScreen(
                                allSayadaws = allSayadaws,
                                categories = categories,
                                dirQuery = teacherDirQuery,
                                dirSort = teacherDirSort,
                                detailState = teacherDetail,
                                favoriteTeacherIds = favoriteTeacherIds,
                                favoriteAudioIds = favoriteAudioIds,
                                downloadsById = downloadsById,
                                playlists = playlists,
                                currentAudioId = playerState.currentTrack?.id,
                                isPlaying = playerState.isPlaying,
                                isSyncing = stats.syncInProgress,
                                bottomPaddingDp = bottomListExtraDp,
                                onDirQueryChange = { viewModel.setTeacherDirQuery(it) },
                                onDirSortChange = { viewModel.setTeacherDirSort(it) },
                                onSelectTeacher = { viewModel.openTeacher(it) },
                                onCloseDetail = { viewModel.closeTeacherDetail() },
                                onRefreshDetail = { viewModel.refreshSelectedTeacher() },
                                onDetailQueryChange = { viewModel.setTeacherDetailQuery(it) },
                                onDetailCategoryChange = { viewModel.setTeacherDetailCategory(it) },
                                onToggleFavoriteTeacher = { viewModel.toggleFavoriteTeacher(it) },
                                onToggleFavoriteAudio = { viewModel.toggleFavoriteAudio(it) },
                                onPlayAudio = { audio, q -> viewModel.playAudio(audio, q) },
                                onDownload = { viewModel.startDownload(it) },
                                onCancelDownload = { viewModel.cancelDownload(it) },
                                onBatchDownload = { viewModel.batchDownload(it) },
                                onShareTeacher = onShareTeacher,
                                onAddToPlaylist = { plId, aId -> viewModel.addAudioToPlaylist(plId, aId) },
                                onCreatePlaylistWithAudio = { name, aId -> viewModel.createPlaylist(name, "", aId) }
                            )

                            AppTab.SAVED -> SavedScreen(
                                allSayadaws = allSayadaws,
                                savedAudioCache = savedAudioCache,
                                favoriteAudioIds = favoriteAudioIds,
                                favoriteTeacherIds = favoriteTeacherIds,
                                playlists = playlists,
                                downloads = downloads,
                                availableStorageBytes = viewModel.getAvailableStorageBytes(),
                                currentAudioId = playerState.currentTrack?.id,
                                isPlaying = playerState.isPlaying,
                                bottomPaddingDp = bottomListExtraDp,
                                onPlayAudio = { audio, q -> viewModel.playAudio(audio, q) },
                                onSelectTeacher = { viewModel.openTeacher(it) },
                                onToggleFavoriteAudio = { viewModel.toggleFavoriteAudio(it) },
                                onToggleFavoriteTeacher = { viewModel.toggleFavoriteTeacher(it) },
                                onCreatePlaylist = { name, desc -> viewModel.createPlaylist(name, desc) },
                                onDeletePlaylist = { viewModel.deletePlaylist(it) },
                                onRemoveFromPlaylist = { plId, aId -> viewModel.removeAudioFromPlaylist(plId, aId) },
                                onRetryDownload = { viewModel.retryDownload(it) },
                                onPauseDownload = { viewModel.pauseDownload(it) },
                                onPauseAllDownloads = { viewModel.pauseAllDownloads() },
                                onDeleteDownload = { viewModel.deleteDownload(it) },
                                onDeleteAllDownloads = { viewModel.deleteAllDownloads() }
                            )

                            AppTab.SETTINGS -> SettingsScreen(
                                settings = settings,
                                stats = stats,
                                categoryCount = categories.size,
                                downloadCount = completedDownloads.size,
                                downloadedBytes = completedBytes,
                                searchHistoryCount = searchHistory.size,
                                bottomPaddingDp = bottomListExtraDp,
                                onUpdateSettings = { viewModel.updateSettings(it) },
                                onToggleNotifications = handleNotificationToggle,
                                onClearCache = { viewModel.clearCacheAndHistory() },
                                onShareApp = onShareApp,
                                onContactDeveloper = onContactDeveloper,
                                onCopySupportEmail = onCopySupportEmail,
                                onOpenSupportEmail = onOpenSupportEmail
                            )
                        }
                    }
                }
            }
        }

        // Expanded Full-Screen Audio Player Overlay
        AnimatedVisibility(
            visible = playerState.expanded && playerState.currentTrack != null,
            enter = slideInVertically { it },
            exit = slideOutVertically { it }
        ) {
            val activeId = playerState.currentTrack?.id.orEmpty()
            FullAudioPlayerOverlay(
                state = playerState,
                teacherPhotoUrl = activeTeacherPhotoUrl,
                isFavorite = favoriteAudioIds.contains(activeId),
                downloadRecord = downloadsById[activeId],
                onCollapse = { viewModel.setPlayerExpanded(false) },
                onTogglePlayPause = { viewModel.togglePlayPause() },
                onRetry = { viewModel.retryCurrentTrack() },
                onSeekTo = { viewModel.seekToSec(it) },
                onSeekDelta = { viewModel.seekByDeltaSec(it) },
                onPrev = { viewModel.skipPrevious() },
                onNext = { viewModel.skipNext() },
                onToggleShuffle = { viewModel.toggleShuffle() },
                onCycleRepeat = { viewModel.cycleRepeatMode() },
                onSetSpeed = { viewModel.setPlaybackSpeed(it) },
                onSetSleep = { mode, min -> viewModel.setSleepMode(mode, min) },
                onToggleFavorite = { viewModel.toggleFavoriteAudio(it) },
                onDownload = { viewModel.startDownload(it) },
                onCancelDownload = { viewModel.cancelDownload(it) },
                onShare = onShareAudio,
                onSelectQueueIndex = { viewModel.selectQueueIndex(it) },
                onRemoveFromQueue = { viewModel.removeFromQueue(it) }
            )
        }

        if (showExitDialog) {
            AlertDialog(
                onDismissRequest = { viewModel.dismissExitDialog() },
                containerColor = MaterialTheme.colorScheme.surface,
                title = {
                    Text(
                        text = "DHAMMA AUDIO မှ ထွက်ခွာတော့မှာလား?",
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                text = {
                    Text(
                        text = if (playerState.isPlaying) {
                            "နောက်ခံတွင် တရားတော် ဆက်လက်ဖွင့်နေပါမည်။ App မျက်နှာပြင်မှ ထွက်ခွာလိုပါသလား?"
                        } else {
                            "DHAMMA AUDIO မှ ထွက်ခွာလိုပါသလား?"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                confirmButton = {
                    DhammaRaisedButton(
                        text = "App မှ ထွက်မည်",
                        onClick = {
                            viewModel.dismissExitDialog()
                            (context as? android.app.Activity)?.finish()
                        },
                        modifier = Modifier.testTag("confirm_exit_button")
                    )
                },
                dismissButton = {
                    TextButton(
                        onClick = { viewModel.dismissExitDialog() },
                        modifier = Modifier.testTag("cancel_exit_button")
                    ) {
                        Text("ဆက်လက်အသုံးပြုမည်", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            )
        }
    }
}

@Composable
private fun FloatingBottomNavBar(
    activeTab: AppTab,
    onSelectTab: (AppTab) -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val dockShape = RoundedCornerShape(28.dp)
    val dockCapShape = RoundedCornerShape(27.dp)
    val dockLip = if (isDark) Color(0xFF061115) else SecondaryBaseLip
    val dockGrad = if (isDark) {
        listOf(Color(0xFF172F38), Color(0xFF102229))
    } else {
        listOf(Color.White, SecondaryCapBottom.copy(alpha = 0.65f))
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(elevation = 14.dp, shape = dockShape, clip = false)
            .clip(dockShape)
            .background(dockLip)
            .testTag("floating_bottom_nav")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 3.dp)
                .clip(dockCapShape)
                .background(Brush.verticalGradient(dockGrad))
                .border(
                    1.dp,
                    Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = if (isDark) 0.22f else 0.92f),
                            MaterialTheme.colorScheme.outline
                        )
                    ),
                    dockCapShape
                )
                .padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            NAV_TABS.forEach { item ->
                val selected = activeTab == item.tab
                val iconScale by animateFloatAsState(
                    targetValue = if (selected) 1.12f else 1f,
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "navIconScale"
                )
                val pillElevation = if (selected) 4.dp else 0.dp
                val pillLip = if (selected) (if (isDark) Color(0xFF0A242D) else Color(0xFFA8D8B4)) else Color.Transparent
                val pillGrad = if (selected) {
                    if (isDark) listOf(Color(0xFF195E75), Color(0xFF114B5F))
                    else listOf(Color(0xFFEBF9EE), Color(0xFFC8EBD1))
                } else {
                    listOf(Color.Transparent, Color.Transparent)
                }
                // Strictly distinct Icon tint vs Label ink (never same color)
                val iconTint = when {
                    selected && isDark -> SageMintAccent
                    selected -> EmeraldAccent
                    isDark -> SageMintAccent.copy(alpha = 0.72f)
                    else -> MaterialTheme.colorScheme.primary
                }
                val labelColor = when {
                    selected -> MaterialTheme.colorScheme.onSurface
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                }

                val interactionSource = remember { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(60.dp)
                        .padding(horizontal = 2.dp)
                        .shadow(elevation = pillElevation, shape = RoundedCornerShape(19.dp), clip = false)
                        .clip(RoundedCornerShape(19.dp))
                        .background(pillLip)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(bottom = if (selected) 2.5.dp else 0.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(Brush.verticalGradient(pillGrad))
                            .then(
                                if (selected) {
                                    Modifier.border(
                                        1.dp,
                                        Color.White.copy(alpha = if (isDark) 0.25f else 0.85f),
                                        RoundedCornerShape(18.dp)
                                    )
                                } else {
                                    Modifier
                                }
                            )
                            .clickable(
                                interactionSource = interactionSource,
                                indication = null,
                                onClick = { onSelectTab(item.tab) }
                            )
                            .padding(horizontal = 4.dp, vertical = 5.dp)
                            .testTag("nav_tab_${item.tab.name.lowercase()}"),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                            contentDescription = stringResource(item.labelRes),
                            tint = iconTint,
                            modifier = Modifier
                                .size(22.dp)
                                .graphicsLayer {
                                    scaleX = iconScale
                                    scaleY = iconScale
                                }
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = stringResource(item.labelRes),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = labelColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
