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
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dhammaaudio.kmpzqx.R
import com.dhammaaudiopro.data.model.AppTab
import com.dhammaaudiopro.data.model.DhammaAudio
import com.dhammaaudiopro.data.model.DhammaCatalogConstants
import com.dhammaaudiopro.data.model.DownloadRecord
import com.dhammaaudiopro.data.model.SavedSection
import com.dhammaaudiopro.data.model.Teacher
import androidx.compose.foundation.layout.PaddingValues
import com.dhammaaudiopro.service.DhammaPlaybackService
import com.dhammaaudiopro.ui.components.DhammaAtmosphericBackdrop
import com.dhammaaudiopro.ui.components.DhammaEmbossedSecondaryButton
import com.dhammaaudiopro.ui.components.DhammaRaisedButton
import com.dhammaaudiopro.ui.components.DhammaSplashOverlay
import com.dhammaaudiopro.ui.components.FullAudioPlayerOverlay
import com.dhammaaudiopro.ui.components.MiniAudioPlayerDock
import com.dhammaaudiopro.ui.screens.AdminDashboardScreen
import com.dhammaaudiopro.ui.screens.HomeScreen
import com.dhammaaudiopro.ui.screens.LibraryScreen
import com.dhammaaudiopro.ui.screens.SavedScreen
import com.dhammaaudiopro.ui.screens.SettingsScreen
import com.dhammaaudiopro.ui.screens.TeachersScreen
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.luminance
import com.dhammaaudiopro.ui.theme.ClayMidnightLip
import com.dhammaaudiopro.ui.theme.ClayMidnightSurface
import com.dhammaaudiopro.ui.theme.ClayMidnightTop
import com.dhammaaudiopro.ui.theme.DarkNavyPrimaryBottom
import com.dhammaaudiopro.ui.theme.DarkNavyPrimaryLip
import com.dhammaaudiopro.ui.theme.DarkNavyPrimaryTop
import com.dhammaaudiopro.ui.theme.DeepTealPrimary
import com.dhammaaudiopro.ui.theme.DhammaAudioTheme
import com.dhammaaudiopro.ui.theme.InkCharcoal
import com.dhammaaudiopro.ui.theme.LightDockBorder
import com.dhammaaudiopro.ui.theme.LightDockLip
import com.dhammaaudiopro.ui.theme.LightDockSurface
import com.dhammaaudiopro.ui.theme.LightDockTop
import com.dhammaaudiopro.ui.theme.OfflineBannerTeal
import com.dhammaaudiopro.ui.theme.PrimaryBaseShadow
import com.dhammaaudiopro.ui.theme.PrimaryCapHighlight
import com.dhammaaudiopro.ui.theme.SageMintAccent
import com.dhammaaudiopro.ui.theme.SlateSecondary
import com.dhammaaudiopro.ui.theme.WarmGoldAccent
import com.dhammaaudiopro.ui.theme.WarmGoldSoft
import com.dhammaaudiopro.viewmodel.DhammaViewModel

class MainActivity : ComponentActivity() {
    private val viewModel: DhammaViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
        )
        handleSpecialIntents(intent)

        setContent {
            DhammaAudioTheme {
                DhammaAppShell(
                    viewModel = viewModel,
                    onShareApp = { shareText(getString(R.string.share_app_text), getString(R.string.share_app_chooser)) },
                    onShareAudio = { audio -> shareAudio(audio) },
                    onShareTeacher = { teacher -> shareTeacher(teacher) },
                    onOpenExternalUrl = { url -> openExternalUrl(url) },
                    onContactDeveloper = { openExternalUrl(DhammaCatalogConstants.DEVELOPER_FACEBOOK_URL) },
                    onCopySupportEmail = { email -> copySupportEmail(email) },
                    onOpenSupportEmail = { subject, body -> openSupportEmail(subject, body) }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleSpecialIntents(intent)
    }

    private fun handleSpecialIntents(intent: Intent?) {
        if (intent?.getBooleanExtra(DhammaPlaybackService.EXTRA_OPEN_PLAYER, false) == true) {
            viewModel.requestOpenPlayerFromNotification()
        }
        if (intent?.action == ACTION_OPEN_ADMIN_PORTAL &&
            intent.getBooleanExtra(EXTRA_AUTHORIZED_ADMIN, false)
        ) {
            viewModel.openAdminDashboard()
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
        val safeUri = sanitizeExternalLaunchUri(url)
        if (safeUri == null) {
            viewModel.showSnackbar("လုံခြုံသော HTTPS လင့်ခ် မဟုတ်ပါ")
            return
        }
        try {
            val viewIntent = Intent(Intent.ACTION_VIEW, safeUri).apply {
                addCategory(Intent.CATEGORY_BROWSABLE)
            }
            startActivity(viewIntent)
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

    companion object {
        const val ACTION_OPEN_ADMIN_PORTAL = "com.dhammaaudiopro.action.AUTHORIZED_ADMIN_PORTAL"
        const val EXTRA_AUTHORIZED_ADMIN = "com.dhammaaudiopro.EXTRA_AUTHORIZED_ADMIN"

        internal fun sanitizeExternalLaunchUri(rawUrl: String): Uri? {
            val trimmed = rawUrl.trim()
            if (trimmed.isEmpty()) return null
            val parsed = runCatching { Uri.parse(trimmed) }.getOrNull() ?: return null
            val scheme = parsed.scheme?.lowercase() ?: return null
            val host = parsed.host?.trim().orEmpty()
            if (host.isEmpty()) return null
            return when (scheme) {
                "https" -> parsed
                "http" -> parsed.buildUpon().scheme("https").build()
                else -> null
            }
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
    onOpenExternalUrl: (String) -> Unit,
    onContactDeveloper: () -> Unit,
    onCopySupportEmail: (String) -> Unit,
    onOpenSupportEmail: (subject: String, body: String) -> Unit
) {
    val context = LocalContext.current
    val activeTab by viewModel.activeTab.collectAsStateWithLifecycle()
    val savedSection by viewModel.savedSection.collectAsStateWithLifecycle()
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val stats by viewModel.stats.collectAsStateWithLifecycle()
    val categories by viewModel.categories.collectAsStateWithLifecycle()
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
    val currentAudioId by viewModel.currentAudioId.collectAsStateWithLifecycle()
    val isAudioPlaying by viewModel.isAudioPlaying.collectAsStateWithLifecycle()
    val hasMiniPlayer by viewModel.hasMiniPlayer.collectAsStateWithLifecycle()
    val isPlayerExpanded by viewModel.isPlayerExpanded.collectAsStateWithLifecycle()
    val adminState by viewModel.adminState.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()
    val showExitDialog by viewModel.showExitDialog.collectAsStateWithLifecycle()
    var showSplashOverlay by rememberSaveable {
        mutableStateOf(!adminState.isOpen && !isPlayerExpanded)
    }

    LaunchedEffect(adminState.isOpen, isPlayerExpanded) {
        if (adminState.isOpen || isPlayerExpanded) {
            showSplashOverlay = false
        }
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(snackbarMessage) {
        val msg = snackbarMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearSnackbar()
    }

    val coroutineScope = rememberCoroutineScope()
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.updateSettings { it.copy(notificationsEnabled = granted) }
    }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            coroutineScope.launch {
                val json = viewModel.buildAdminBackupJson()
                if (json != null) {
                    val ok = withContext(Dispatchers.IO) {
                        runCatching {
                            context.contentResolver.openOutputStream(uri)?.bufferedWriter(Charsets.UTF_8)?.use {
                                it.write(json)
                            }
                            true
                        }.getOrDefault(false)
                    }
                    viewModel.showSnackbar(
                        if (ok) "Backup ဖိုင် (.json) သိမ်းဆည်းပြီးပါပြီ"
                        else "Backup ဖိုင် ရေးသား၍ မရပါ"
                    )
                }
            }
        }
    }

    val importBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            coroutineScope.launch {
                val raw = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
                            it.readText()
                        }
                    }.getOrNull()
                }
                if (!raw.isNullOrBlank()) {
                    viewModel.validateAdminBackupJson(raw)
                } else {
                    viewModel.showSnackbar("Backup ဖိုင် ဖတ်ရှု၍ မရပါ")
                }
            }
        }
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
    BackHandler(
        enabled = !showSplashOverlay &&
            activeTab != AppTab.HOME &&
            !isPlayerExpanded &&
            !adminState.isOpen &&
            teacherDetail.teacher == null &&
            !showExitDialog
    ) {
        viewModel.selectTab(AppTab.HOME)
    }
    BackHandler(
        enabled = !showSplashOverlay &&
            activeTab == AppTab.HOME &&
            !isPlayerExpanded &&
            !adminState.isOpen &&
            teacherDetail.teacher == null &&
            !showExitDialog
    ) {
        viewModel.requestExitDialog()
    }

    DhammaAtmosphericBackdrop(modifier = Modifier.fillMaxSize()) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 700.dp
            val bottomListExtraDp = if (useRail) {
                if (hasMiniPlayer) 24 else 12
            } else {
                16
            }

            Row(modifier = Modifier.fillMaxSize()) {
                if (useRail) {
                    val isRailDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
                    NavigationRail(
                        containerColor = if (isRailDark) {
                            ClayMidnightSurface.copy(alpha = 0.88f)
                        } else {
                            LightDockTop.copy(alpha = 0.84f)
                        },
                        modifier = Modifier
                            .fillMaxHeight()
                            .border(
                                width = 1.dp,
                                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)
                            )
                            .statusBarsPadding()
                            .navigationBarsPadding()
                    ) {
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
                                    selectedIconColor = if (isRailDark) WarmGoldSoft else Color.White,
                                    selectedTextColor = MaterialTheme.colorScheme.onSurface,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    indicatorColor = if (isRailDark) DarkNavyPrimaryBottom else DeepTealPrimary
                                ),
                                modifier = Modifier.testTag("nav_rail_${item.tab.name.lowercase()}")
                            )
                        }
                    }
                }

                Scaffold(
                    modifier = Modifier.weight(1f),
                    containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                snackbarHost = { SnackbarHost(snackbarHostState) },
                topBar = {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                    ) {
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
                                MiniPlayerDockSlot(
                                    viewModel = viewModel,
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
                            MiniPlayerDockSlot(
                                viewModel = viewModel,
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
                        AnimatedContent(
                            targetState = activeTab,
                            transitionSpec = {
                                val forward = targetState.ordinal >= initialState.ordinal
                                val enter = slideInHorizontally(
                                    animationSpec = tween(durationMillis = 210, easing = FastOutSlowInEasing),
                                    initialOffsetX = { fullWidth ->
                                        if (forward) fullWidth / 12 else -fullWidth / 12
                                    }
                                ) + fadeIn(animationSpec = tween(durationMillis = 190))
                                val exit = slideOutHorizontally(
                                    animationSpec = tween(durationMillis = 170, easing = FastOutSlowInEasing),
                                    targetOffsetX = { fullWidth ->
                                        if (forward) -fullWidth / 16 else fullWidth / 16
                                    }
                                ) + fadeOut(animationSpec = tween(durationMillis = 140))
                                (enter togetherWith exit).using(SizeTransform(clip = false))
                            },
                            label = "mainTabTransition"
                        ) { currentTab ->
                            when (currentTab) {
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
                                currentAudioId = currentAudioId,
                                isPlaying = isAudioPlaying,
                                favoriteAudioIds = favoriteAudioIds,
                                favoriteCount = favoriteAudioIds.size + favoriteTeacherIds.size,
                                notificationsEnabled = settings.notificationsEnabled,
                                bottomPaddingDp = bottomListExtraDp,
                                onToggleNotifications = { handleNotificationToggle(!settings.notificationsEnabled) },
                                onOpenSearch = { viewModel.openSearchFromHome() },
                                onOpenFavorites = { viewModel.openSavedSection(SavedSection.FAVORITES) },
                                onOpenOffline = { viewModel.openSavedSection(SavedSection.DOWNLOADS) },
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

                            AppTab.DHAMMA -> {
                                val allSayadaws by viewModel.allSayadaws.collectAsStateWithLifecycle()
                                LibraryScreen(
                                    state = libraryState,
                                    categories = categories,
                                    searchHistory = searchHistory,
                                    favoriteAudioIds = favoriteAudioIds,
                                    downloadsById = downloadsById,
                                    playlists = playlists,
                                    currentAudioId = currentAudioId,
                                    isPlaying = isAudioPlaying,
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
                                    onBackToHome = if (libraryState.categoryId != "all") ({ viewModel.selectTab(AppTab.HOME) }) else null,
                                    allSayadaws = allSayadaws,
                                    onSelectTeacher = { viewModel.openTeacher(it) }
                                )
                            }

                            AppTab.TEACHERS -> {
                                val allSayadaws by viewModel.allSayadaws.collectAsStateWithLifecycle()
                                TeachersScreen(
                                    allSayadaws = allSayadaws,
                                    categories = categories,
                                    dirQuery = teacherDirQuery,
                                    dirSort = teacherDirSort,
                                    detailState = teacherDetail,
                                    favoriteTeacherIds = favoriteTeacherIds,
                                    favoriteAudioIds = favoriteAudioIds,
                                    downloadsById = downloadsById,
                                    playlists = playlists,
                                    currentAudioId = currentAudioId,
                                    isPlaying = isAudioPlaying,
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
                            }

                            AppTab.SAVED -> {
                                val allSayadaws by viewModel.allSayadaws.collectAsStateWithLifecycle()
                                val availableStorageBytes by viewModel.availableStorageBytes.collectAsStateWithLifecycle()
                                LaunchedEffect(Unit) {
                                    viewModel.refreshAvailableStorage()
                                }
                                SavedScreen(
                                    allSayadaws = allSayadaws,
                                    savedAudioCache = savedAudioCache,
                                    favoriteAudioIds = favoriteAudioIds,
                                    favoriteTeacherIds = favoriteTeacherIds,
                                    playlists = playlists,
                                    downloads = downloads,
                                    downloadsById = downloadsById,
                                    availableStorageBytes = availableStorageBytes,
                                    currentAudioId = currentAudioId,
                                    isPlaying = isAudioPlaying,
                                    selectedSection = savedSection,
                                    onSelectSection = { viewModel.selectSavedSection(it) },
                                    bottomPaddingDp = bottomListExtraDp,
                                    onPlayAudio = { audio, q -> viewModel.playAudio(audio, q) },
                                    onSelectTeacher = { viewModel.openTeacher(it) },
                                    onToggleFavoriteAudio = { viewModel.toggleFavoriteAudio(it) },
                                    onToggleFavoriteTeacher = { viewModel.toggleFavoriteTeacher(it) },
                                    onCreatePlaylist = { name, desc -> viewModel.createPlaylist(name, desc) },
                                    onRenamePlaylist = { plId, name, desc -> viewModel.renamePlaylist(plId, name, desc) },
                                    onDeletePlaylist = { viewModel.deletePlaylist(it) },
                                    onAddToPlaylist = { plId, aId -> viewModel.addAudioToPlaylist(plId, aId) },
                                    onCreatePlaylistWithAudio = { name, aId -> viewModel.createPlaylist(name, "", aId) },
                                    onRemoveFromPlaylist = { plId, aId -> viewModel.removeAudioFromPlaylist(plId, aId) },
                                    onDownload = { viewModel.startDownload(it) },
                                    onCancelDownload = { viewModel.cancelDownload(it) },
                                    onRetryDownload = { viewModel.retryDownload(it) },
                                    onPauseDownload = { viewModel.pauseDownload(it) },
                                    onPauseAllDownloads = { viewModel.pauseAllDownloads() },
                                    onResumeAllDownloads = { viewModel.resumeAllDownloads() },
                                    onDeleteDownload = { viewModel.deleteDownload(it) },
                                    onDeleteAllDownloads = { viewModel.deleteAllDownloads() }
                                )
                            }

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
                                onOpenSupportEmail = onOpenSupportEmail,
                                onManageOfflineStorage = { viewModel.openSavedSection(SavedSection.DOWNLOADS) }
                            )
                        }
                        }
                    }
                }
            }
        }

        // Protected Admin Dashboard Overlay (Hidden Entry + Standalone Local Auth)
        AnimatedVisibility(
            visible = adminState.isOpen,
            enter = slideInVertically { it },
            exit = slideOutVertically { it }
        ) {
            AdminDashboardScreen(
                state = adminState,
                onClose = { viewModel.closeAdminDashboard() },
                onCreatePrimaryAdmin = { user, pass, timeout ->
                    viewModel.createPrimaryAdminAccount(user, pass, timeout)
                },
                onLogin = { user, pass -> viewModel.loginAdmin(user, pass) },
                onRecoverPassword = { user, code, newPass ->
                    viewModel.recoverAdminPassword(user, code, newPass)
                },
                onDismissRecoveryCode = { viewModel.dismissRecoveryCodeBanner() },
                onLogout = { viewModel.logoutAdmin() },
                onSelectTab = { viewModel.selectAdminTab(it) },
                onSearchQueryChange = { viewModel.setAdminSearchQuery(it) },
                onRefresh = { viewModel.refreshAdminDashboard() },
                onDiscover = { viewModel.triggerAdminDiscovery() },
                onDiscoverFiltersChange = { q, sayadaw, platform, dateFilter ->
                    viewModel.setDiscoverFilters(q, sayadaw, platform, dateFilter)
                },
                onSubmitDiscoverQuery = { q -> viewModel.submitDiscoverQuery(q) },
                onVerifyEvent = { id, status, note -> viewModel.verifyAdminEvent(id, status, note) },
                onToggleEventPin = { evt -> viewModel.toggleAdminEventPin(evt) },
                onSaveEvent = { draft -> viewModel.saveAdminEvent(draft) },
                onDeleteEvent = { id -> viewModel.deleteAdminEvent(id) },
                onAddSource = { name, platform, cid, url, kws ->
                    viewModel.addAdminSource(name, platform, cid, url, kws)
                },
                onRetrySource = { id -> viewModel.retryAdminSource(id) },
                onToggleSourceActive = { id, active -> viewModel.toggleAdminSourceActive(id, active) },
                onDeleteSource = { id -> viewModel.deleteAdminSource(id) },
                onSaveSayadaw = { id, name, slug, photo, bio, featured ->
                    viewModel.saveAdminSayadaw(id, name, slug, photo, bio, featured)
                },
                onDeleteSayadaw = { id -> viewModel.deleteAdminSayadaw(id) },
                onSaveAudio = { id, title, sid, cid, url, cover, dur, fmt ->
                    viewModel.saveAdminAudio(id, title, sid, cid, url, cover, dur, fmt)
                },
                onDeleteAudio = { id -> viewModel.deleteAdminAudio(id) },
                onSaveCategory = { id, name, desc, order ->
                    viewModel.saveAdminCategory(id, name, desc, order)
                },
                onDeleteCategory = { id -> viewModel.deleteAdminCategory(id) },
                onExportBackupFile = {
                    val fileName = "dhamma-admin-backup-${System.currentTimeMillis() / 1000}.json"
                    exportBackupLauncher.launch(fileName)
                },
                onImportBackupFile = {
                    importBackupLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                },
                onGenerateBackupPreview = { viewModel.generateAdminBackupPreview() },
                onValidateBackupJson = { raw -> viewModel.validateAdminBackupJson(raw) },
                onRestoreBackupJson = { raw -> viewModel.restoreAdminBackupJson(raw) },
                onChangePassword = { curr, next -> viewModel.changeAdminPassword(curr, next) },
                onUpdatePreferences = { timeout, syncUrl -> viewModel.updateAdminPreferences(timeout, syncUrl) },
                onOpenUrl = onOpenExternalUrl
            )
        }

        // Expanded Full-Screen Audio Player Overlay
        AnimatedVisibility(
            visible = isPlayerExpanded,
            enter = slideInVertically { it },
            exit = slideOutVertically { it }
        ) {
            FullPlayerOverlaySlot(
                viewModel = viewModel,
                favoriteAudioIds = favoriteAudioIds,
                downloadsById = downloadsById,
                onShareAudio = onShareAudio
            )
        }

        if (showExitDialog) {
            AlertDialog(
                onDismissRequest = { viewModel.dismissExitDialog() },
                containerColor = MaterialTheme.colorScheme.surface,
                title = {
                    Text(
                        text = "DHAMMA AUDIO မှ ထွက်ခွာတော့မှာလား?",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                },
                text = {
                    Text(
                        text = if (isAudioPlaying) {
                            "နောက်ခံတွင် တရားတော် ဆက်လက်ဖွင့်နေပါမည်။ App မျက်နှာပြင်မှ ထွက်ခွာလိုပါသလား?"
                        } else {
                            "App ကို ပိတ်၍ ထွက်ခွာရန် သေချာပါသလား?"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                },
                confirmButton = {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        DhammaEmbossedSecondaryButton(
                            text = "ဆက်လက်အသုံးပြုမည်",
                            onClick = { viewModel.dismissExitDialog() },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("cancel_exit_button")
                        )
                        DhammaRaisedButton(
                            text = "App မှ ထွက်မည်",
                            onClick = {
                                viewModel.dismissExitDialog()
                                (context as? android.app.Activity)?.finish()
                            },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("confirm_exit_button")
                        )
                    }
                },
                dismissButton = null
            )
        }

        DhammaSplashOverlay(
            visible = showSplashOverlay,
            onFinished = { showSplashOverlay = false }
        )
    }
    }
}

@Composable
private fun MiniPlayerDockSlot(
    viewModel: DhammaViewModel,
    modifier: Modifier = Modifier
) {
    val playerState by viewModel.playerState.collectAsStateWithLifecycle()
    val activeTeacherPhotoUrl by viewModel.activeTeacherPhotoUrl.collectAsStateWithLifecycle()
    MiniAudioPlayerDock(
        state = playerState,
        teacherPhotoUrl = activeTeacherPhotoUrl,
        onExpand = { viewModel.setPlayerExpanded(true) },
        onPrev = { viewModel.skipPrevious() },
        onTogglePlayPause = { viewModel.togglePlayPause() },
        onNext = { viewModel.skipNext() },
        onClose = { viewModel.closePlayer() },
        modifier = modifier
    )
}

@Composable
private fun FullPlayerOverlaySlot(
    viewModel: DhammaViewModel,
    favoriteAudioIds: Set<String>,
    downloadsById: Map<String, DownloadRecord>,
    onShareAudio: (DhammaAudio) -> Unit
) {
    val playerState by viewModel.playerState.collectAsStateWithLifecycle()
    val activeTeacherPhotoUrl by viewModel.activeTeacherPhotoUrl.collectAsStateWithLifecycle()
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

private fun buildCurvedGlassDockPath(
    width: Float,
    height: Float,
    cornerRadius: Float,
    notchHalfWidth: Float,
    cradleDepth: Float
): Path {
    val cx = width / 2f
    val r = cornerRadius.coerceAtMost(minOf(width * 0.2f, height * 0.48f))
    val nw = notchHalfWidth.coerceAtMost(width * 0.24f)
    val depth = cradleDepth.coerceAtMost(height * 0.72f)

    return Path().apply {
        moveTo(0f, r)
        arcTo(
            rect = Rect(0f, 0f, r * 2f, r * 2f),
            startAngleDegrees = 180f,
            sweepAngleDegrees = 90f,
            forceMoveTo = false
        )
        lineTo(cx - nw, 0f)
        // Smooth concave center cradle
        cubicTo(
            cx - nw * 0.58f, 0f,
            cx - nw * 0.56f, depth,
            cx, depth
        )
        cubicTo(
            cx + nw * 0.56f, depth,
            cx + nw * 0.58f, 0f,
            cx + nw, 0f
        )
        lineTo(width - r, 0f)
        arcTo(
            rect = Rect(width - r * 2f, 0f, width, r * 2f),
            startAngleDegrees = 270f,
            sweepAngleDegrees = 90f,
            forceMoveTo = false
        )
        lineTo(width, height - r)
        arcTo(
            rect = Rect(width - r * 2f, height - r * 2f, width, height),
            startAngleDegrees = 0f,
            sweepAngleDegrees = 90f,
            forceMoveTo = false
        )
        lineTo(r, height)
        arcTo(
            rect = Rect(0f, height - r * 2f, r * 2f, height),
            startAngleDegrees = 90f,
            sweepAngleDegrees = 90f,
            forceMoveTo = false
        )
        close()
    }
}

private class CurvedGlassDockShape(
    private val cornerRadiusPx: Float,
    private val notchHalfWidthPx: Float,
    private val cradleDepthPx: Float
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline = Outline.Generic(
        buildCurvedGlassDockPath(
            width = size.width,
            height = size.height,
            cornerRadius = cornerRadiusPx,
            notchHalfWidth = notchHalfWidthPx,
            cradleDepth = cradleDepthPx
        )
    )
}

@Composable
private fun FloatingBottomNavBar(
    activeTab: AppTab,
    onSelectTab: (AppTab) -> Unit
) {
    val density = LocalDensity.current
    val cornerRadiusPx = with(density) { 26.dp.toPx() }
    val notchHalfWidthPx = with(density) { 46.dp.toPx() }
    val cradleDepthPx = with(density) { 38.dp.toPx() }
    val dockShape = remember(cornerRadiusPx, notchHalfWidthPx, cradleDepthPx) {
        CurvedGlassDockShape(cornerRadiusPx, notchHalfWidthPx, cradleDepthPx)
    }

    val homeTab = remember { NAV_TABS.first { it.tab == AppTab.HOME } }
    val leftTabs = remember { NAV_TABS.filter { it.tab == AppTab.DHAMMA || it.tab == AppTab.TEACHERS } }
    val rightTabs = remember { NAV_TABS.filter { it.tab == AppTab.SAVED || it.tab == AppTab.SETTINGS } }

    val homeSelected = activeTab == AppTab.HOME
    val homeOrbScale by animateFloatAsState(
        targetValue = if (homeSelected) 1.04f else 0.97f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "homeOrbScale"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(88.dp)
            .testTag("floating_bottom_nav"),
        contentAlignment = Alignment.BottomCenter
    ) {
        // Translucent 3D Iridescent Glass Dock Deck (no opaque white background)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(66.dp)
                .shadow(
                    elevation = 14.dp,
                    shape = dockShape,
                    clip = false,
                    ambientColor = Color(0xFF2874C8).copy(alpha = 0.22f),
                    spotColor = Color(0xFF1E849A).copy(alpha = 0.26f)
                )
                .clip(dockShape)
                .drawBehind {
                    val path = buildCurvedGlassDockPath(
                        width = size.width,
                        height = size.height,
                        cornerRadius = cornerRadiusPx,
                        notchHalfWidth = notchHalfWidthPx,
                        cradleDepth = cradleDepthPx
                    )
                    // Translucent cool prism-glass fill (alpha ~0.42–0.56)
                    drawPath(
                        path = path,
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color(0x7898E4FA),
                                Color(0x64C7CEFC),
                                Color(0x5CF2CBE8),
                                Color(0x6EBEEFF9)
                            ),
                            start = Offset.Zero,
                            end = Offset(size.width, size.height)
                        )
                    )
                    // Top glass specular sheen fading smoothly downward
                    drawPath(
                        path = path,
                        brush = Brush.verticalGradient(
                            colorStops = arrayOf(
                                0.00f to Color.White.copy(alpha = 0.36f),
                                0.38f to Color.White.copy(alpha = 0.10f),
                                0.85f to Color(0x143384B8),
                                1.00f to Color(0x361E6B88)
                            )
                        )
                    )
                    // Crisp iridescent crystal bevel rim along the curved contour & notch
                    drawPath(
                        path = path,
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color(0xE09CF2FF),
                                Color(0xF5FFFFFF),
                                Color(0xCCDDB4FF),
                                Color(0xD9FFE1B5),
                                Color(0xE08AE6FA)
                            ),
                            start = Offset(0f, 0f),
                            end = Offset(size.width, size.height)
                        ),
                        style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    leftTabs.forEach { item ->
                        GlassDockTabItem(
                            item = item,
                            selected = activeTab == item.tab,
                            onClick = { onSelectTab(item.tab) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Clear center space beneath the curved notch cradle
                Spacer(modifier = Modifier.width(82.dp))

                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    rightTabs.forEach { item ->
                        GlassDockTabItem(
                            item = item,
                            selected = activeTab == item.tab,
                            onClick = { onSelectTab(item.tab) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Elevated Center Glowing Home Orb sitting inside the curved glass cradle
        val homeInteraction = remember { MutableInteractionSource() }
        val homeLabel = stringResource(homeTab.labelRes)
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 1.dp)
                .size(56.dp)
                .graphicsLayer {
                    scaleX = homeOrbScale
                    scaleY = homeOrbScale
                }
                .drawBehind {
                    val r = size.minDimension * 0.5f
                    // Ambient luminous sapphire-cyan halo under & around the orb
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(if (homeSelected) 0x802E8BFF else 0x523AA8D8),
                                Color(if (homeSelected) 0x45635BFF else 0x265A76E0),
                                Color.Transparent
                            ),
                            center = Offset(center.x, center.y + 4.dp.toPx()),
                            radius = r * 1.48f
                        ),
                        center = Offset(center.x, center.y + 4.dp.toPx()),
                        radius = r * 1.48f
                    )
                }
                .shadow(
                    elevation = if (homeSelected) 12.dp else 7.dp,
                    shape = CircleShape,
                    clip = false,
                    ambientColor = Color(0xFF2874F0),
                    spotColor = Color(0xFF4F46E5)
                )
                .clip(CircleShape)
                .background(
                    brush = Brush.linearGradient(
                        colors = if (homeSelected) {
                            listOf(
                                Color(0xFF39C9F6),
                                Color(0xFF2772F0),
                                Color(0xFF5647E8)
                            )
                        } else {
                            listOf(
                                Color(0xFF66CFE8).copy(alpha = 0.92f),
                                Color(0xFF3B86DA).copy(alpha = 0.92f),
                                Color(0xFF5258C9).copy(alpha = 0.92f)
                            )
                        },
                        start = Offset(0f, 0f),
                        end = Offset(140f, 140f)
                    )
                )
                .drawBehind {
                    // Glossy top crystal sheen inside the sphere
                    drawCircle(
                        brush = Brush.verticalGradient(
                            colorStops = arrayOf(
                                0.00f to Color.White.copy(alpha = 0.44f),
                                0.45f to Color.White.copy(alpha = 0.05f),
                                1.00f to Color.Transparent
                            )
                        )
                    )
                }
                .border(
                    width = 1.4.dp,
                    brush = Brush.linearGradient(
                        listOf(
                            Color.White.copy(alpha = 0.88f),
                            Color(0xFFA2EBFF).copy(alpha = 0.72f),
                            Color(0xFFE7B6FF).copy(alpha = 0.55f)
                        )
                    ),
                    shape = CircleShape
                )
                .semantics { contentDescription = homeLabel }
                .clickable(
                    interactionSource = homeInteraction,
                    indication = null,
                    role = Role.Tab,
                    onClick = { onSelectTab(homeTab.tab) }
                )
                .testTag("nav_tab_${homeTab.tab.name.lowercase()}"),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (homeSelected) homeTab.selectedIcon else homeTab.unselectedIcon,
                contentDescription = homeLabel,
                tint = Color.White,
                modifier = Modifier.size(26.dp)
            )
        }
    }
}

@Composable
private fun GlassDockTabItem(
    item: NavTabItem,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val iconScale by animateFloatAsState(
        targetValue = if (selected) 1.10f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "navIconScale"
    )
    val pillShape = RoundedCornerShape(16.dp)
    val interactionSource = remember { MutableInteractionSource() }
    val labelText = stringResource(item.labelRes)

    Column(
        modifier = modifier
            .height(54.dp)
            .padding(horizontal = 2.dp)
            .clip(pillShape)
            .then(
                if (selected) {
                    Modifier
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color(0x8CE3FCFF),
                                    Color(0x706FD8E5)
                                )
                            )
                        )
                        .border(
                            width = 1.dp,
                            brush = Brush.verticalGradient(
                                listOf(
                                    Color.White.copy(alpha = 0.85f),
                                    Color(0x8835B0C4)
                                )
                            ),
                            shape = pillShape
                        )
                } else {
                    Modifier
                }
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Tab,
                onClick = onClick
            )
            .padding(horizontal = 3.dp, vertical = 4.dp)
            .testTag("nav_tab_${item.tab.name.lowercase()}"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
            contentDescription = labelText,
            tint = if (selected) Color(0xFF0A394A) else InkCharcoal,
            modifier = Modifier
                .size(21.dp)
                .graphicsLayer {
                    scaleX = iconScale
                    scaleY = iconScale
                }
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = labelText,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                fontSize = 10.sp
            ),
            color = if (selected) Color(0xFF0A394A) else InkCharcoal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
