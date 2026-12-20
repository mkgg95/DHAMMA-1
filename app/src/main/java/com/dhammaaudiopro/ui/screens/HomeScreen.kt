package com.dhammaaudiopro.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Audiotrack
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.OndemandVideo
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.dhammaaudio.kmpzqx.R
import com.dhammaaudiopro.data.model.AccountUser
import com.dhammaaudiopro.data.model.DhammaAudio
import com.dhammaaudiopro.data.model.DhammaCatalogConstants
import com.dhammaaudiopro.data.model.DhammaCategory
import com.dhammaaudiopro.data.model.DhammaDisplayFormatter
import com.dhammaaudiopro.data.model.HomeQuickMenuDestination
import com.dhammaaudiopro.data.model.LibraryStats
import com.dhammaaudiopro.data.model.PlaybackProgress
import com.dhammaaudiopro.data.model.SyncStateType
import com.dhammaaudiopro.data.model.SyncStatusUiState
import com.dhammaaudiopro.data.model.Teacher
import com.dhammaaudiopro.data.remote.DhammaWebsiteApi
import com.dhammaaudiopro.ui.components.AnimatedActionIconTile
import com.dhammaaudiopro.ui.components.BadgeTone
import com.dhammaaudiopro.ui.components.DhammaCoverImage
import com.dhammaaudiopro.ui.components.DhammaEmbossedCard
import com.dhammaaudiopro.ui.components.DhammaMiniOrbArrow
import com.dhammaaudiopro.ui.components.DhammaPlayOrb
import com.dhammaaudiopro.ui.components.DhammaRaisedButton
import com.dhammaaudiopro.ui.components.DhammaScrollToTopButton
import com.dhammaaudiopro.ui.components.EqualizerBars
import com.dhammaaudiopro.ui.components.SacredIconBadge
import com.dhammaaudiopro.ui.components.TeacherAvatar
import com.dhammaaudiopro.ui.components.categoryIconForKey
import com.dhammaaudiopro.ui.components.coverBannerAlignmentForDrawable
import com.dhammaaudiopro.ui.components.coverDrawableForCategory
import com.dhammaaudiopro.ui.components.dhammaSmoothRowCard
import com.dhammaaudiopro.ui.components.dhammaSmoothScrollCard
import com.dhammaaudiopro.ui.components.formatNumber
import com.dhammaaudiopro.ui.components.formatTimeSec
import com.dhammaaudiopro.ui.components.pagodaDrawableForSayadaw
import com.dhammaaudiopro.ui.theme.BannerCoolWhite
import com.dhammaaudiopro.ui.theme.BannerMintSubtitle
import com.dhammaaudiopro.ui.theme.ClayMidnightLip
import com.dhammaaudiopro.ui.theme.ClayMidnightSurface
import com.dhammaaudiopro.ui.theme.ClayMidnightTop
import com.dhammaaudiopro.ui.theme.DangerCrimson
import com.dhammaaudiopro.ui.theme.DarkNavyBg
import com.dhammaaudiopro.ui.theme.DeepTealPrimary
import com.dhammaaudiopro.ui.theme.EmeraldAccent
import com.dhammaaudiopro.ui.theme.EmeraldDone
import com.dhammaaudiopro.ui.theme.EmeraldDoneBg
import com.dhammaaudiopro.ui.theme.HeroBorderTeal
import com.dhammaaudiopro.ui.theme.InkCharcoal
import com.dhammaaudiopro.ui.theme.PrimaryBaseShadow
import com.dhammaaudiopro.ui.theme.PrimaryCapHighlight
import com.dhammaaudiopro.ui.theme.SageMintAccent
import com.dhammaaudiopro.ui.theme.ScrimTealBottom
import com.dhammaaudiopro.ui.theme.ScrimTealTop
import com.dhammaaudiopro.ui.theme.SecondaryBaseLip
import com.dhammaaudiopro.ui.theme.SecondaryCapBottom
import com.dhammaaudiopro.ui.theme.WarmGoldAccent
import com.dhammaaudiopro.ui.theme.WarmGoldShadow
import com.dhammaaudiopro.ui.theme.WarmGoldSoft
import java.util.Calendar
import java.util.Locale

private data class ShowcaseDeckItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val paletteIndex: Int
)

private data class PastelDeckStyle(
    val topBg: Color,
    val bottomBg: Color,
    val lipColor: Color,
    val orbColor: Color,
    val iconTint: Color,
    val titleColor: Color,
    val subtitleColor: Color,
    val borderColor: Color
)

@Composable
fun HomeScreen(
    stats: LibraryStats,
    suttaCounts: Map<String, Int>,
    downloadCount: Int,
    featuredSayadaws: List<Teacher>,
    popularSayadaws: List<Teacher>,
    categories: List<DhammaCategory>,
    latestAudios: List<DhammaAudio>,
    continueItem: PlaybackProgress?,
    recentItems: List<PlaybackProgress>,
    currentAudioId: String?,
    isPlaying: Boolean,
    favoriteAudioIds: Set<String>,
    favoriteCount: Int = favoriteAudioIds.size,
    notificationsEnabled: Boolean,
    bottomPaddingDp: Int,
    onToggleNotifications: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenFavorites: () -> Unit = {},
    onOpenOffline: () -> Unit = {},
    onSelectCategory: (String) -> Unit,
    onSelectTeacher: (Teacher) -> Unit,
    onViewAllTeachers: () -> Unit,
    onViewAllAudios: () -> Unit,
    onPlayAudio: (DhammaAudio, List<DhammaAudio>) -> Unit,
    onResumeProgress: (PlaybackProgress) -> Unit,
    onToggleFavoriteAudio: (DhammaAudio) -> Unit,
    onShareAudio: (DhammaAudio) -> Unit,
    onSyncRetry: () -> Unit,
    accountUser: AccountUser = AccountUser(),
    syncStatus: SyncStatusUiState = SyncStatusUiState(),
    continueWatching: PlaybackProgress? = null,
    continueReading: PlaybackProgress? = null,
    onOpenAccount: () -> Unit = {},
    onQuickDestination: (HomeQuickMenuDestination) -> Unit = {},
    mainListState: androidx.compose.foundation.lazy.LazyListState = rememberLazyListState()
) {
    val greeting = remember {
        val h = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        when {
            h < 12 -> "မင်္ဂလာနံနက်ခင်းပါ"
            h < 17 -> "မင်္ဂလာနေ့လယ်ခင်းပါ"
            else -> "မင်္ဂလာညနေခင်းပါ"
        }
    }
    val heroAudio = latestAudios.firstOrNull()
    val popularAudios = remember(latestAudios) { latestAudios.asReversed().take(8) }
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f

    val showcaseRowState = rememberLazyListState()
    val sayadawRowState = rememberLazyListState()
    val latestRowState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val showScrollToTop by remember {
        derivedStateOf { mainListState.firstVisibleItemIndex >= 3 }
    }

    var entered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { entered = true }
    val introProgress by animateFloatAsState(
        targetValue = if (entered) 1f else 0f,
        animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
        label = "homeIntro"
    )

    val showcaseItems = remember(suttaCounts, categories) {
        buildList {
            var idx = 0
            DhammaCatalogConstants.HOME_SUTTA_CARDS.forEach { s ->
                val matchedCount = suttaCounts[s.id] ?: 0
                val sub = when {
                    s.id == "cat-paritta" && matchedCount > 0 -> "၁၁ သုတ် · ${formatNumber(matchedCount)} ပုဒ်"
                    s.id == "cat-paritta" -> "၁၁ သုတ်"
                    else -> "${formatNumber(matchedCount)} ပုဒ်"
                }
                add(ShowcaseDeckItem(id = s.id, title = s.name, subtitle = sub, paletteIndex = idx++))
            }
            categories.forEach { c ->
                add(
                    ShowcaseDeckItem(
                        id = c.id,
                        title = c.name,
                        subtitle = "${formatNumber(c.audioCount)} ပုဒ်",
                        paletteIndex = idx++
                    )
                )
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
    LazyColumn(
        state = mainListState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 12.dp,
            bottom = (bottomPaddingDp + 26).dp
        ),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // 1. Clean Airy Top Header + Compact Stat Pill
        item(key = "greeting") {
            Column(
                modifier = Modifier.graphicsLayer {
                    val eased = introProgress
                    alpha = 0.85f + 0.15f * eased
                    translationY = (1f - eased) * 10f
                },
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = greeting,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "တရားတော်များ ငြိမ်းချမ်းစွာ နာယူပါ",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        AnimatedActionIconTile(
                            onClick = onOpenSearch,
                            modifier = Modifier.testTag("home_search_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = "တရားတော် ရှာဖွေရန်",
                                tint = if (isDark) MaterialTheme.colorScheme.tertiary else InkCharcoal,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        AnimatedActionIconTile(
                            onClick = onOpenFavorites,
                            highlighted = favoriteCount > 0,
                            modifier = Modifier.testTag("home_favorites_button")
                        ) {
                            Icon(
                                imageVector = if (favoriteCount > 0) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                contentDescription = "အကြိုက်ဆုံး တရားတော်များ (${formatNumber(favoriteCount)})",
                                tint = if (favoriteCount > 0) DangerCrimson else if (isDark) MaterialTheme.colorScheme.onSurfaceVariant else InkCharcoal,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        AnimatedActionIconTile(
                            onClick = onToggleNotifications,
                            highlighted = notificationsEnabled,
                            modifier = Modifier.testTag("home_notification_button")
                        ) {
                            Icon(
                                imageVector = if (notificationsEnabled) Icons.Rounded.Notifications else Icons.Rounded.NotificationsOff,
                                contentDescription = if (notificationsEnabled) "အသိပေးချက် ပိတ်ရန်" else "အသိပေးချက် ဖွင့်ရန်",
                                tint = if (notificationsEnabled) {
                                    if (isDark) WarmGoldSoft else InkCharcoal
                                } else {
                                    if (isDark) MaterialTheme.colorScheme.onSurfaceVariant else InkCharcoal
                                },
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        AnimatedActionIconTile(
                            onClick = onOpenAccount,
                            highlighted = accountUser.isSignedIn,
                            modifier = Modifier.testTag("home_account_button")
                        ) {
                            if (accountUser.isSignedIn && accountUser.photoUrl.isNotBlank()) {
                                AsyncImage(
                                    model = ImageRequest.Builder(LocalContext.current)
                                        .data(accountUser.photoUrl)
                                        .crossfade(true)
                                        .build(),
                                    contentDescription = "ကျွန်ုပ်၏အကောင့်",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(26.dp)
                                        .clip(CircleShape)
                                )
                            } else {
                                Icon(
                                    imageVector = if (accountUser.isSignedIn) Icons.Rounded.Person else Icons.Rounded.AccountCircle,
                                    contentDescription = "ကျွန်ုပ်၏အကောင့် (${syncStatus.state.label})",
                                    tint = if (accountUser.isSignedIn) EmeraldDone else InkCharcoal,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                        }
                    }
                }

                // Compact Sleek Library Stat Capsule (keeps top opening airy)
                if (stats.totalAudios > 0 || stats.totalSayadaws > 0) {
                    DhammaEmbossedCard(shapeRadius = 18.dp) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 13.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                SacredIconBadge(
                                    icon = Icons.Rounded.LibraryMusic,
                                    tone = BadgeTone.TEAL,
                                    size = 36.dp,
                                    iconSize = 18.dp
                                )
                                Column {
                                    Text(
                                        text = "တရားတော်ပေါင်း ${formatNumber(stats.totalAudios)} ပုဒ်",
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.testTag("home_total_audios_count")
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Groups,
                                            contentDescription = null,
                                            tint = if (isDark) SageMintAccent else EmeraldAccent,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = "ဆရာတော် ${formatNumber(stats.totalSayadaws)} ပါး ဟောကြားထားသည်",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                            if (downloadCount > 0) {
                                Surface(
                                    onClick = onOpenOffline,
                                    shape = RoundedCornerShape(12.dp),
                                    color = EmeraldDoneBg,
                                    border = BorderStroke(1.dp, EmeraldDone.copy(alpha = 0.35f)),
                                    modifier = Modifier.testTag("home_offline_count_badge")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DownloadDone,
                                            contentDescription = "အော့ဖ်လိုင်း တရားတော်များ စီမံရန်",
                                            tint = EmeraldDone,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = "ဒေါင်းလုဒ် ${formatNumber(downloadCount)}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 1b. Home Quick Menu Grid (Direct access to Audio, Video, PDF, Continue sections, Downloads, Favorites, Account)
        item(key = "quick_menu") {
            HomeQuickMenuGrid(
                accountSignedIn = accountUser.isSignedIn,
                syncState = syncStatus.state,
                onQuickDestination = onQuickDestination,
                modifier = Modifier.dhammaSmoothScrollCard(mainListState, "quick_menu")
            )
        }

        // 2. Opening Horizontal Pastel Showcase Cards (Sleek color-blocked deck immediately visible)
        item(key = "opening_showcase") {
            Column(
                modifier = Modifier
                    .dhammaSmoothScrollCard(mainListState, "opening_showcase")
                    .graphicsLayer {
                        val eased = introProgress
                        val scale = 0.96f + 0.04f * eased
                        scaleX = scale
                        scaleY = scale
                        alpha = 0.88f + 0.12f * eased
                    },
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SectionHeader(
                    title = "တရားတော်အမျိုးအစားများ",
                    actionLabel = "အားလုံး",
                    onAction = onViewAllAudios
                )
                LazyRow(
                    state = showcaseRowState,
                    flingBehavior = rememberSnapFlingBehavior(lazyListState = showcaseRowState),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(horizontal = 2.dp, vertical = 4.dp)
                ) {
                    items(
                        items = showcaseItems,
                        key = { it.id },
                        contentType = { "showcase_card" }
                    ) { deck ->
                        HomeShowcasePastelCard(
                            item = deck,
                            isDark = isDark,
                            onClick = { onSelectCategory(deck.id) },
                            modifier = Modifier
                                .dhammaSmoothRowCard(showcaseRowState, deck.id)
                                .testTag("home_cat_${deck.id}")
                        )
                    }
                }
            }
        }

        // 3. Sleek Luminous Spotlight Card (Clean split-editorial design replacing bulky dark banner)
        item(key = "hero") {
            HomeSpotlightCard(
                heroAudio = heroAudio,
                isActive = heroAudio != null && currentAudioId == heroAudio.id && isPlaying,
                isDark = isDark,
                onPlay = {
                    if (heroAudio != null) {
                        onPlayAudio(heroAudio, latestAudios)
                    }
                },
                onShare = {
                    if (heroAudio != null) {
                        onShareAudio(heroAudio)
                    }
                },
                onBrowseAll = onViewAllAudios,
                modifier = Modifier.dhammaSmoothScrollCard(mainListState, "hero")
            )
        }

        // 3b. Continue Listening Resume Card (renders whenever user has unfinished playback progress)
        if (continueItem != null && !continueItem.completed && continueItem.positionSec > 0) {
            item(key = "continue_listening") {
                val active = currentAudioId == continueItem.audioId && isPlaying
                val progFraction = if (continueItem.durationSec > 0) {
                    (continueItem.positionSec.toFloat() / continueItem.durationSec).coerceIn(0f, 1f)
                } else 0f
                DhammaEmbossedCard(
                    shapeRadius = 20.dp,
                    highlighted = active,
                    onClick = { onResumeProgress(continueItem) },
                    modifier = Modifier
                        .dhammaSmoothScrollCard(mainListState, "continue_listening")
                        .testTag("home_continue_listening_card")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                SacredIconBadge(
                                    icon = Icons.Rounded.Headphones,
                                    tone = BadgeTone.EMERALD,
                                    size = 30.dp,
                                    iconSize = 16.dp
                                )
                                Text(
                                    text = "ဆက်လက်နားထောင်ရန်",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Text(
                                text = buildString {
                                    append(formatTimeSec(continueItem.positionSec))
                                    if (continueItem.durationSec > 0) {
                                        append(" / ").append(formatTimeSec(continueItem.durationSec))
                                    }
                                },
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            DhammaCoverImage(
                                categoryId = continueItem.categoryId,
                                customUrl = continueItem.coverUrl,
                                contentDescription = continueItem.title,
                                modifier = Modifier
                                    .size(50.dp)
                                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(13.dp))
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = continueItem.title,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = continueItem.teacherName,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            DhammaPlayOrb(
                                onClick = { onResumeProgress(continueItem) },
                                icon = if (active) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = "ဆက်လက်နားထောင်ရန်",
                                size = 42.dp,
                                iconSize = 21.dp,
                                useEmeraldHighlight = true
                            )
                        }

                        if (continueItem.durationSec > 0) {
                            LinearProgressIndicator(
                                progress = { progFraction },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(99.dp)),
                                color = MaterialTheme.colorScheme.primary,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // 3c. Continue Watching (Video) Resume Card
        if (continueWatching != null && !continueWatching.completed && continueWatching.positionSec > 0) {
            item(key = "continue_watching") {
                val progFraction = if (continueWatching.durationSec > 0) {
                    (continueWatching.positionSec.toFloat() / continueWatching.durationSec).coerceIn(0f, 1f)
                } else 0f
                DhammaEmbossedCard(
                    shapeRadius = 20.dp,
                    onClick = { onResumeProgress(continueWatching) },
                    modifier = Modifier
                        .dhammaSmoothScrollCard(mainListState, "continue_watching")
                        .testTag("home_continue_watching_card")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                SacredIconBadge(
                                    icon = Icons.Rounded.OndemandVideo,
                                    tone = BadgeTone.TEAL,
                                    size = 30.dp,
                                    iconSize = 16.dp
                                )
                                Text(
                                    text = "ဆက်လက်ကြည့်ရှုရန် (ဗီဒီယို)",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = DeepTealPrimary
                                )
                            }
                            Text(
                                text = buildString {
                                    append(formatTimeSec(continueWatching.positionSec))
                                    if (continueWatching.durationSec > 0) {
                                        append(" / ").append(formatTimeSec(continueWatching.durationSec))
                                    }
                                },
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            DhammaCoverImage(
                                categoryId = continueWatching.categoryId,
                                customUrl = continueWatching.coverUrl,
                                contentDescription = continueWatching.title,
                                modifier = Modifier
                                    .size(50.dp)
                                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(13.dp))
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = continueWatching.title,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = continueWatching.teacherName,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            DhammaPlayOrb(
                                onClick = { onResumeProgress(continueWatching) },
                                icon = Icons.Rounded.PlayArrow,
                                contentDescription = "ဆက်လက်ကြည့်ရှုရန်",
                                size = 42.dp,
                                iconSize = 21.dp,
                                useEmeraldHighlight = true
                            )
                        }

                        if (continueWatching.durationSec > 0) {
                            LinearProgressIndicator(
                                progress = { progFraction },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(99.dp)),
                                color = DeepTealPrimary,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // 3d. Continue Reading (PDF) Resume Card
        if (continueReading != null && continueReading.lastReadPage > 0) {
            item(key = "continue_reading") {
                val totalPgs = continueReading.totalPages.coerceAtLeast(1)
                val readFrac = (continueReading.lastReadPage.toFloat() / totalPgs).coerceIn(0f, 1f)
                val percent = (readFrac * 100f).toInt().coerceIn(0, 100)
                DhammaEmbossedCard(
                    shapeRadius = 20.dp,
                    onClick = { onResumeProgress(continueReading) },
                    modifier = Modifier
                        .dhammaSmoothScrollCard(mainListState, "continue_reading")
                        .testTag("home_continue_reading_card")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                SacredIconBadge(
                                    icon = Icons.AutoMirrored.Rounded.MenuBook,
                                    tone = BadgeTone.SUNSET_GRADIENT,
                                    size = 30.dp,
                                    iconSize = 16.dp
                                )
                                Text(
                                    text = "ဆက်လက်ဖတ်ရှုရန် · တရားစာပေ",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = DeepTealPrimary
                                )
                            }
                            Text(
                                text = if (continueReading.totalPages > 0) {
                                    "စာမျက်နှာ ${formatNumber(continueReading.lastReadPage)} / ${formatNumber(continueReading.totalPages)} ($percent%)"
                                } else {
                                    "စာမျက်နှာ ${formatNumber(continueReading.lastReadPage)}"
                                },
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            DhammaCoverImage(
                                categoryId = continueReading.categoryId,
                                customUrl = continueReading.coverUrl,
                                contentDescription = continueReading.title,
                                modifier = Modifier
                                    .size(50.dp)
                                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(13.dp))
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = DhammaDisplayFormatter.formatAudioTitle(continueReading.title),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = continueReading.teacherName,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            DhammaPlayOrb(
                                onClick = { onResumeProgress(continueReading) },
                                icon = Icons.AutoMirrored.Rounded.MenuBook,
                                contentDescription = "ဆက်လက်ဖတ်ရှုရန်",
                                size = 42.dp,
                                iconSize = 19.dp,
                                useEmeraldHighlight = false
                            )
                        }

                        if (continueReading.totalPages > 0) {
                            LinearProgressIndicator(
                                progress = { readFrac },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(99.dp)),
                                color = WarmGoldAccent,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Sync status / retry banner only if library is completely empty
        if (stats.syncInProgress && stats.totalAudios == 0) {
            item(key = "syncing") {
                DhammaEmbossedCard(
                    modifier = Modifier.dhammaSmoothScrollCard(mainListState, "syncing")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            strokeWidth = 2.5.dp,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "ဆရာတော်ကြီးများနှင့် တရားတော်စာရင်းကို ချိတ်ဆက်ရယူနေပါသည်...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else if (stats.syncError != null && stats.totalAudios == 0) {
            item(key = "sync_error") {
                DhammaEmbossedCard(
                    modifier = Modifier.dhammaSmoothScrollCard(mainListState, "sync_error")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "တရားတော်စာရင်း ချိတ်ဆက်၍ မရပါ။",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = onSyncRetry) {
                            Icon(
                                Icons.Rounded.Refresh,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text("ပြန်ကြိုးစား", color = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
            }
        }

        // 4. Featured Sayadaws Horizontal Carousel (Clear uncropped portraits preserved)
        if (featuredSayadaws.isNotEmpty()) {
            item(key = "featured_sayadaws") {
                Column(
                    modifier = Modifier.dhammaSmoothScrollCard(mainListState, "featured_sayadaws"),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SectionHeader(
                        title = "အထူးရွေးချယ် ဆရာတော်ကြီးများ",
                        actionLabel = "အားလုံးကြည့်ရန်",
                        onAction = onViewAllTeachers
                    )
                    LazyRow(
                        state = sayadawRowState,
                        flingBehavior = rememberSnapFlingBehavior(lazyListState = sayadawRowState),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(horizontal = 2.dp, vertical = 4.dp)
                    ) {
                        items(
                            items = featuredSayadaws,
                            key = { it.id },
                            contentType = { "featured_teacher" }
                        ) { teacher ->
                            FeaturedSayadawCard(
                                teacher = teacher,
                                isDark = isDark,
                                onClick = { onSelectTeacher(teacher) },
                                modifier = Modifier.dhammaSmoothRowCard(sayadawRowState, teacher.id)
                            )
                        }
                    }
                }
            }
        }

        // 5. Latest Dhamma Talks (Horizontal Swipeable Sleek Cards)
        if (latestAudios.isNotEmpty()) {
            item(key = "latest_audios") {
                Column(
                    modifier = Modifier.dhammaSmoothScrollCard(mainListState, "latest_audios"),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SectionHeader(
                        title = "နောက်ဆုံးထည့်သွင်းထားသော တရားတော်များ",
                        actionLabel = "အားလုံး",
                        onAction = onViewAllAudios
                    )
                    LazyRow(
                        state = latestRowState,
                        flingBehavior = rememberSnapFlingBehavior(lazyListState = latestRowState),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(horizontal = 2.dp, vertical = 4.dp)
                    ) {
                        items(
                            items = latestAudios.take(10),
                            key = { it.id },
                            contentType = { "latest_audio" }
                        ) { audio ->
                            val active = currentAudioId == audio.id
                            val isFav = favoriteAudioIds.contains(audio.id)
                            HomeLatestTalkCard(
                                audio = audio,
                                isActive = active,
                                isPlaying = isPlaying && active,
                                isFavorite = isFav,
                                isDark = isDark,
                                onPlay = { onPlayAudio(audio, latestAudios) },
                                onToggleFavorite = { onToggleFavoriteAudio(audio) },
                                modifier = Modifier.dhammaSmoothRowCard(latestRowState, audio.id)
                            )
                        }
                    }
                }
            }
        }

        // 6. Popular Dhamma Talks (Individual Elevated Wide Cards with Smooth Scroll Depth)
        if (popularAudios.isNotEmpty()) {
            item(key = "popular_header") {
                SectionHeader(
                    title = "လူကြိုက်များသော တရားတော်များ",
                    actionLabel = "အားလုံး",
                    onAction = onViewAllAudios,
                    modifier = Modifier.dhammaSmoothScrollCard(mainListState, "popular_header")
                )
            }
            itemsIndexed(
                items = popularAudios,
                key = { _, audio -> "pop_${audio.id}" },
                contentType = { _, _ -> "popular_talk_card" }
            ) { idx, audio ->
                val itemKey = "pop_${audio.id}"
                val active = currentAudioId == audio.id
                val isFav = favoriteAudioIds.contains(audio.id)
                HomeRankedTalkCard(
                    rank = idx + 1,
                    audio = audio,
                    isActive = active,
                    isPlaying = isPlaying && active,
                    isFavorite = isFav,
                    isDark = isDark,
                    onPlay = { onPlayAudio(audio, popularAudios) },
                    onToggleFavorite = { onToggleFavoriteAudio(audio) },
                    modifier = Modifier.dhammaSmoothScrollCard(mainListState, itemKey)
                )
            }
        }

        // 7. Popular Sayadaws List (Individual Cards with Smooth Scroll Depth)
        if (popularSayadaws.isNotEmpty()) {
            item(key = "sayadaw_list_header") {
                SectionHeader(
                    title = "ဆရာတော်အလိုက် တရားတော်စာရင်း",
                    actionLabel = if (stats.totalSayadaws > 0) "${formatNumber(stats.totalSayadaws)} ပါး" else "အားလုံး",
                    onAction = onViewAllTeachers,
                    modifier = Modifier.dhammaSmoothScrollCard(mainListState, "sayadaw_list_header")
                )
            }
            items(
                items = popularSayadaws.take(10),
                key = { "pop_teacher_${it.id}" },
                contentType = { "popular_teacher_card" }
            ) { teacher ->
                val itemKey = "pop_teacher_${teacher.id}"
                DhammaEmbossedCard(
                    shapeRadius = 22.dp,
                    onClick = { onSelectTeacher(teacher) },
                    modifier = Modifier.dhammaSmoothScrollCard(mainListState, itemKey)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TeacherAvatar(
                            name = teacher.name,
                            photoUrl = teacher.photoUrl,
                            size = 60.dp
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = teacher.name,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(Modifier.height(3.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Headphones,
                                    contentDescription = null,
                                    tint = if (isDark) SageMintAccent else EmeraldAccent,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = if (teacher.audioCount > 0) {
                                        "တရားတော် ${formatNumber(teacher.audioCount)} ပုဒ်"
                                    } else {
                                        "နှိပ်၍ တရားတော်များ ဖွင့်ကြည့်ပါ"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Spacer(Modifier.width(8.dp))
                        DhammaMiniOrbArrow(
                            icon = Icons.Rounded.ChevronRight,
                            size = 34.dp,
                            iconSize = 18.dp
                        )
                    }
                }
            }
        }

        // 8. Recently Played (Individual Smooth Cards)
        if (recentItems.isNotEmpty()) {
            item(key = "recent_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .dhammaSmoothScrollCard(mainListState, "recent_header"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SacredIconBadge(
                        icon = Icons.Rounded.History,
                        tone = BadgeTone.CREAM_MINT,
                        size = 34.dp,
                        iconSize = 17.dp
                    )
                    Text("မကြာသေးမီက နားထောင်ထားသော တရားတော်များ", style = MaterialTheme.typography.titleMedium)
                }
            }
            items(
                items = recentItems.take(6),
                key = { "recent_${it.audioId}" },
                contentType = { "recent_card" }
            ) { item ->
                val itemKey = "recent_${item.audioId}"
                val active = currentAudioId == item.audioId && isPlaying
                DhammaEmbossedCard(
                    shapeRadius = 20.dp,
                    highlighted = active,
                    onClick = { onResumeProgress(item) },
                    modifier = Modifier.dhammaSmoothScrollCard(mainListState, itemKey)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 13.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        DhammaCoverImage(
                            categoryId = item.categoryId,
                            customUrl = item.coverUrl,
                            contentDescription = item.title,
                            modifier = Modifier
                                .size(48.dp)
                                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(13.dp))
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = DhammaDisplayFormatter.formatAudioTitle(item.title),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            val sub = buildString {
                                append(item.teacherName)
                                if (item.completed) append(" · နားထောင်ပြီး")
                                else if (item.positionSec > 0) append(" · ${formatTimeSec(item.positionSec)}")
                            }
                            Text(
                                text = sub,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        DhammaPlayOrb(
                            onClick = { onResumeProgress(item) },
                            icon = if (active) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = "ဖွင့်ရန်",
                            size = 40.dp,
                            iconSize = 20.dp,
                            useEmeraldHighlight = active
                        )
                    }
                }
            }
        }
    }

    DhammaScrollToTopButton(
        visible = showScrollToTop,
        onClick = {
            scope.launch {
                if (mainListState.firstVisibleItemIndex > 12) {
                    mainListState.scrollToItem(0)
                } else {
                    mainListState.animateScrollToItem(0)
                }
            }
        },
        testTag = "home_scroll_to_top",
        modifier = Modifier
            .align(Alignment.BottomEnd)
            .padding(end = 16.dp, bottom = (bottomPaddingDp + 16).dp)
    )
    }
}

@Composable
private fun HomeShowcasePastelCard(
    item: ShowcaseDeckItem,
    isDark: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val style = remember(item.paletteIndex, isDark) {
        val slot = item.paletteIndex % 6
        if (isDark) {
            when (slot) {
                0 -> PastelDeckStyle(
                    topBg = Color(0xFF1A3447),
                    bottomBg = Color(0xFF122534),
                    lipColor = Color(0xFF0B1823),
                    orbColor = WarmGoldAccent.copy(alpha = 0.16f),
                    iconTint = Color(0xFF7BE4EC),
                    titleColor = Color(0xFFEDF5FA),
                    subtitleColor = Color(0xFFA9CADB),
                    borderColor = Color(0xFF315A73)
                )
                1 -> PastelDeckStyle(
                    topBg = Color(0xFF28261C),
                    bottomBg = Color(0xFF1D1B14),
                    lipColor = Color(0xFF12100B),
                    orbColor = WarmGoldAccent.copy(alpha = 0.18f),
                    iconTint = WarmGoldSoft,
                    titleColor = Color(0xFFFAF5E8),
                    subtitleColor = Color(0xFFD6C59C),
                    borderColor = Color(0xFF5D5031)
                )
                2 -> PastelDeckStyle(
                    topBg = Color(0xFF1E2D45),
                    bottomBg = Color(0xFF152033),
                    lipColor = Color(0xFF0C1420),
                    orbColor = Color(0xFF7FA6DA).copy(alpha = 0.16f),
                    iconTint = WarmGoldSoft,
                    titleColor = Color(0xFFEEF3FA),
                    subtitleColor = Color(0xFFB1C4DC),
                    borderColor = Color(0xFF385075)
                )
                3 -> PastelDeckStyle(
                    topBg = Color(0xFF1C343A),
                    bottomBg = Color(0xFF13262B),
                    lipColor = Color(0xFF0B171B),
                    orbColor = Color(0xFF6CDAD3).copy(alpha = 0.16f),
                    iconTint = Color(0xFF88ECE5),
                    titleColor = Color(0xFFEAF7F7),
                    subtitleColor = Color(0xFFA6CECC),
                    borderColor = Color(0xFF2F5E66)
                )
                4 -> PastelDeckStyle(
                    topBg = Color(0xFF222D3D),
                    bottomBg = Color(0xFF17202D),
                    lipColor = Color(0xFF0D141D),
                    orbColor = WarmGoldAccent.copy(alpha = 0.16f),
                    iconTint = WarmGoldAccent,
                    titleColor = Color(0xFFF0F4FA),
                    subtitleColor = Color(0xFFB3C2D6),
                    borderColor = Color(0xFF3E516B)
                )
                else -> PastelDeckStyle(
                    topBg = Color(0xFF1B303E),
                    bottomBg = Color(0xFF13222D),
                    lipColor = Color(0xFF0A141C),
                    orbColor = Color(0xFF7CD4E6).copy(alpha = 0.16f),
                    iconTint = WarmGoldSoft,
                    titleColor = Color(0xFFEFF5FA),
                    subtitleColor = Color(0xFFAEC5D6),
                    borderColor = Color(0xFF33546B)
                )
            }
        } else {
            when (slot) {
                0 -> PastelDeckStyle(
                    topBg = Color(0xFFC3F7F4),
                    bottomBg = Color(0xFF7AD7DE),
                    lipColor = Color(0xFF42A8B5),
                    orbColor = Color(0xFF1E849A).copy(alpha = 0.14f),
                    iconTint = Color(0xFF0E6476),
                    titleColor = InkCharcoal,
                    subtitleColor = Color(0xFF124652),
                    borderColor = Color.White.copy(alpha = 0.94f)
                )
                1 -> PastelDeckStyle(
                    topBg = Color(0xFFFFF2C9),
                    bottomBg = Color(0xFFF7CA7A),
                    lipColor = Color(0xFFD69F45),
                    orbColor = Color(0xFFC58A28).copy(alpha = 0.16f),
                    iconTint = Color(0xFF7B4E0C),
                    titleColor = InkCharcoal,
                    subtitleColor = Color(0xFF5C3A0B),
                    borderColor = Color.White.copy(alpha = 0.94f)
                )
                2 -> PastelDeckStyle(
                    topBg = Color(0xFFD5EBF7),
                    bottomBg = Color(0xFF93CCE6),
                    lipColor = Color(0xFF5D9FC0),
                    orbColor = Color(0xFF3E7CB1).copy(alpha = 0.16f),
                    iconTint = Color(0xFF1A5883),
                    titleColor = InkCharcoal,
                    subtitleColor = Color(0xFF17415F),
                    borderColor = Color.White.copy(alpha = 0.94f)
                )
                3 -> PastelDeckStyle(
                    topBg = Color(0xFFFFE5DA),
                    bottomBg = Color(0xFFF6B7A9),
                    lipColor = Color(0xFFD28779),
                    orbColor = Color(0xFFEB5E6C).copy(alpha = 0.14f),
                    iconTint = Color(0xFF92392F),
                    titleColor = InkCharcoal,
                    subtitleColor = Color(0xFF63261F),
                    borderColor = Color.White.copy(alpha = 0.94f)
                )
                4 -> PastelDeckStyle(
                    topBg = Color(0xFFD4F5EC),
                    bottomBg = Color(0xFF8CD9C7),
                    lipColor = Color(0xFF53AD9A),
                    orbColor = Color(0xFF2CB5AC).copy(alpha = 0.16f),
                    iconTint = Color(0xFF0F6B5D),
                    titleColor = InkCharcoal,
                    subtitleColor = Color(0xFF134B42),
                    borderColor = Color.White.copy(alpha = 0.94f)
                )
                else -> PastelDeckStyle(
                    topBg = Color(0xFFFFFDF9),
                    bottomBg = Color(0xFFE6EFEF),
                    lipColor = Color(0xFFBED1D6),
                    orbColor = Color(0xFF1E849A).copy(alpha = 0.14f),
                    iconTint = Color(0xFF1E6D7F),
                    titleColor = InkCharcoal,
                    subtitleColor = Color(0xFF264952),
                    borderColor = Color.White.copy(alpha = 0.96f)
                )
            }
        }
    }

    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val pressDp by animateFloatAsState(
        targetValue = if (pressed) 2.5f else 0f,
        label = "deckPress"
    )
    val outerShape = RoundedCornerShape(24.dp)
    val capShape = RoundedCornerShape(23.dp)

    val categoryDrawable = remember(item.id) { coverDrawableForCategory(item.id) }
    val categoryAlignment = remember(categoryDrawable) { coverBannerAlignmentForDrawable(categoryDrawable) }
    val cardPx = with(density) { 164.dp.roundToPx() }.coerceIn(320, 640)
    val coverRequest = remember(context, categoryDrawable, cardPx) {
        ImageRequest.Builder(context)
            .data(categoryDrawable)
            .size(cardPx, cardPx)
            .allowRgb565(true)
            .crossfade(false)
            .build()
    }

    Box(
        modifier = modifier
            .width(156.dp)
            .height(156.dp)
            .shadow(
                elevation = if (pressed) 2.dp else 7.dp,
                shape = outerShape,
                clip = false
            )
            .clip(outerShape)
            .background(style.lipColor)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = 3.5.dp)
                .graphicsLayer { translationY = pressDp.dp.toPx() }
                .clip(capShape)
                .background(Brush.verticalGradient(listOf(style.topBg, style.bottomBg)))
                .border(1.2.dp, style.borderColor, capShape)
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onClick
                )
        ) {
            // Full-bleed category artwork filling the entire card instead of a small corner thumbnail
            AsyncImage(
                model = coverRequest,
                contentDescription = item.title,
                contentScale = ContentScale.Crop,
                alignment = categoryAlignment,
                filterQuality = FilterQuality.High,
                modifier = Modifier.fillMaxSize()
            )
            // Soft pastel clay gradient veil keeping the upper artwork vivid and bottom text crisp
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colorStops = arrayOf(
                                0.00f to style.topBg.copy(alpha = 0.06f),
                                0.36f to Color.Transparent,
                                0.56f to style.topBg.copy(alpha = 0.72f),
                                0.78f to style.bottomBg.copy(alpha = 0.92f),
                                1.00f to style.bottomBg.copy(alpha = 0.97f)
                            )
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(
                                if (isDark) ClayMidnightSurface.copy(alpha = 0.86f)
                                else Color.White.copy(alpha = 0.88f)
                            )
                            .border(
                                1.dp,
                                Color.White.copy(alpha = if (isDark) 0.20f else 0.95f),
                                CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = categoryIconForKey("${item.id} ${item.title}"),
                            contentDescription = null,
                            tint = style.iconTint,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(
                                if (isDark) ClayMidnightSurface.copy(alpha = 0.84f)
                                else Color.White.copy(alpha = 0.86f)
                            )
                            .border(
                                1.dp,
                                Color.White.copy(alpha = if (isDark) 0.18f else 0.95f),
                                CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = style.iconTint,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = DhammaDisplayFormatter.formatAudioTitle(item.title),
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            lineHeight = 19.sp
                        ),
                        color = style.titleColor,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = item.subtitle,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = style.subtitleColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeSpotlightCard(
    heroAudio: DhammaAudio?,
    isActive: Boolean,
    isDark: Boolean,
    onPlay: () -> Unit,
    onShare: () -> Unit,
    onBrowseAll: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val outerShape = RoundedCornerShape(24.dp)
    val capShape = RoundedCornerShape(23.dp)

    val lipColor = if (isDark) ClayMidnightLip else SecondaryBaseLip

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 176.dp)
            .shadow(elevation = 8.dp, shape = outerShape, clip = false)
            .clip(outerShape)
            .background(lipColor)
    ) {
        val heroW = with(density) { maxWidth.roundToPx() }.coerceIn(480, 1440)
        val heroH = with(density) { maxOf(minHeight, 196.dp).roundToPx() }.coerceIn(280, 760)
        val heroRequest = remember(context, heroW, heroH) {
            ImageRequest.Builder(context)
                .data(R.drawable.bg_shwedagon_pagoda)
                .size(heroW, heroH)
                .allowRgb565(true)
                .crossfade(false)
                .build()
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 3.5.dp)
                .clip(capShape)
                .border(
                    1.2.dp,
                    if (isDark) HeroBorderTeal.copy(alpha = 0.50f) else Color.White.copy(alpha = 0.90f),
                    capShape
                )
        ) {
            // Full edge-to-edge Shwedagon Pagoda backdrop covering 100% of the spotlight card
            AsyncImage(
                model = heroRequest,
                contentDescription = "Shwedagon Pagoda in Yangon, Myanmar at sunset",
                contentScale = ContentScale.Crop,
                alignment = BiasAlignment(0f, -0.35f),
                filterQuality = FilterQuality.High,
                modifier = Modifier.matchParentSize()
            )
            // Protective translucent gradient scrim preserving full background visibility & crisp text contrast
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.horizontalGradient(
                            colorStops = arrayOf(
                                0.00f to Color(0xAD123850),
                                0.56f to Color(0x72194966),
                                1.00f to Color(0x30215D7D)
                            )
                        )
                    )
                    .background(
                        Brush.verticalGradient(
                            colorStops = arrayOf(
                                0.00f to Color(0x14123850),
                                0.55f to Color(0x46123850),
                                1.00f to Color(0x900E2E42)
                            )
                        )
                    )
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isDark) ClayMidnightSurface.copy(alpha = 0.88f) else DeepTealPrimary.copy(alpha = 0.82f),
                    border = BorderStroke(
                        1.dp,
                        if (isDark) WarmGoldAccent.copy(alpha = 0.55f) else SageMintAccent.copy(alpha = 0.60f)
                    )
                ) {
                    Text(
                        text = if (heroAudio != null) {
                            "အထူးရွေးချယ် · ${heroAudio.categoryName}"
                        } else {
                            "ရွှေတိဂုံစေတီတော်မြတ်ကြီး · DHAMMA"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = BannerCoolWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }

                Text(
                    text = heroAudio?.let {
                        DhammaDisplayFormatter.formatAudioTitle(it.title, it.section, it.categoryName)
                    } ?: "မြန်မာဗုဒ္ဓဘာသာ တရားတော် အသံစုစည်းမှု",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        lineHeight = 23.sp
                    ),
                    color = BannerCoolWhite,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = if (heroAudio != null) {
                        buildString {
                            append(heroAudio.teacherName)
                            if (heroAudio.durationSec > 0) append(" · ").append(formatTimeSec(heroAudio.durationSec))
                        }
                    } else {
                        "ဆရာတော်ကြီးများ၏ တရားတော်များကို နာယူနိုင်ပါသည်။"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = BannerMintSubtitle,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(Modifier.height(4.dp))

                if (heroAudio != null) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        DhammaRaisedButton(
                            text = if (isActive) "ခေတ္တရပ်ရန်" else "နားထောင်ရန်",
                            icon = if (isActive) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            onClick = onPlay,
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                            modifier = Modifier.testTag("hero_play_button")
                        )
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(lipColor)
                        ) {
                            Surface(
                                onClick = onShare,
                                shape = RoundedCornerShape(13.dp),
                                color = if (isDark) ClayMidnightTop else Color.White,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                shadowElevation = 3.dp,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(bottom = 2.5.dp)
                                    .testTag("hero_share_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Share,
                                        contentDescription = "တရားတော် မျှဝေရန်",
                                        tint = if (isDark) WarmGoldSoft else InkCharcoal,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                } else {
                    DhammaRaisedButton(
                        text = "တရားတော်များ ကြည့်ရန်",
                        icon = Icons.Rounded.Headphones,
                        onClick = onBrowseAll,
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                        modifier = Modifier.testTag("hero_browse_button")
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeLatestTalkCard(
    audio: DhammaAudio,
    isActive: Boolean,
    isPlaying: Boolean,
    isFavorite: Boolean,
    isDark: Boolean,
    onPlay: () -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier
) {
    DhammaEmbossedCard(
        shapeRadius = 22.dp,
        highlighted = isActive,
        onClick = onPlay,
        modifier = modifier.width(248.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(106.dp)
            ) {
                DhammaCoverImage(
                    categoryId = audio.categoryId,
                    customUrl = audio.coverUrl,
                    contentDescription = audio.title,
                    shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    ScrimTealTop,
                                    ScrimTealBottom
                                )
                            )
                        )
                )
                if (audio.categoryName.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = DeepTealPrimary.copy(alpha = 0.88f),
                        border = BorderStroke(1.dp, SageMintAccent.copy(alpha = 0.50f)),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(10.dp)
                            .widthIn(max = 160.dp)
                    ) {
                        Text(
                            text = audio.categoryName,
                            style = MaterialTheme.typography.labelSmall,
                            color = BannerCoolWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(48.dp)
                        .testTag("fav_${audio.id}")
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(DeepTealPrimary.copy(alpha = 0.85f))
                            .border(1.dp, Color.White.copy(alpha = 0.35f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = "အကြိုက်ဆုံး",
                            tint = if (isFavorite) SageMintAccent else BannerCoolWhite,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                DhammaPlayOrb(
                    onClick = onPlay,
                    icon = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (isPlaying) "ခေတ္တရပ်ရန်" else "ဖွင့်ရန်",
                    size = 42.dp,
                    iconSize = 20.dp,
                    useEmeraldHighlight = isActive,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(10.dp)
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 13.dp, vertical = 11.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = DhammaDisplayFormatter.formatAudioTitle(audio.title, audio.section, audio.categoryName),
                        style = MaterialTheme.typography.titleSmall.copy(lineHeight = 20.sp),
                        color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        minLines = 2,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (isPlaying) {
                        Spacer(Modifier.width(6.dp))
                        EqualizerBars()
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.RecordVoiceOver,
                            contentDescription = null,
                            tint = if (isDark) WarmGoldAccent else EmeraldAccent,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = audio.teacherName,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                    }
                    if (audio.durationSec > 0) {
                        Spacer(Modifier.width(6.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Schedule,
                                contentDescription = null,
                                tint = if (isDark) WarmGoldAccent else EmeraldAccent,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = formatTimeSec(audio.durationSec),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeRankedTalkCard(
    rank: Int,
    audio: DhammaAudio,
    isActive: Boolean,
    isPlaying: Boolean,
    isFavorite: Boolean,
    isDark: Boolean,
    onPlay: () -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier
) {
    val topThree = rank <= 3
    val rankLip = when {
        topThree && isDark -> WarmGoldShadow
        topThree -> Color(0xFF218499)
        isDark -> ClayMidnightLip
        else -> SecondaryBaseLip
    }
    val rankCap = when {
        topThree && isDark -> listOf(WarmGoldSoft, WarmGoldAccent)
        topThree -> listOf(Color(0xFFC3F7F4), Color(0xFF3AC0CE))
        isDark -> listOf(ClayMidnightTop, ClayMidnightSurface)
        else -> listOf(Color(0xFFFFFDF9), SecondaryCapBottom)
    }
    val rankTextColor = when {
        topThree && isDark -> DarkNavyBg
        topThree -> InkCharcoal
        else -> MaterialTheme.colorScheme.onSurface
    }

    DhammaEmbossedCard(
        shapeRadius = 22.dp,
        highlighted = isActive,
        onClick = onPlay,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 13.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .shadow(elevation = 3.dp, shape = RoundedCornerShape(10.dp), clip = false)
                    .clip(RoundedCornerShape(10.dp))
                    .background(rankLip)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = 2.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(Brush.verticalGradient(rankCap))
                        .border(
                            1.dp,
                            Color.White.copy(alpha = if (topThree) 0.3f else if (isDark) 0.12f else 0.85f),
                            RoundedCornerShape(9.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = String.format(Locale.US, "%02d", rank),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = rankTextColor
                    )
                }
            }
            Spacer(Modifier.width(10.dp))
            DhammaCoverImage(
                categoryId = audio.categoryId,
                customUrl = audio.coverUrl,
                contentDescription = audio.teacherName,
                modifier = Modifier
                    .size(50.dp)
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(13.dp))
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = DhammaDisplayFormatter.formatAudioTitle(audio.title, audio.section, audio.categoryName),
                        style = MaterialTheme.typography.titleSmall,
                        color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (isPlaying) {
                        Spacer(Modifier.width(6.dp))
                        EqualizerBars()
                    }
                }
                Spacer(Modifier.height(2.dp))
                val meta = buildString {
                    append(audio.teacherName)
                    if (audio.durationSec > 0) append(" · ").append(formatTimeSec(audio.durationSec))
                }
                Text(
                    text = meta,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(
                onClick = onToggleFavorite,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("fav_${audio.id}")
            ) {
                Icon(
                    imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = "အကြိုက်ဆုံး",
                    tint = if (isFavorite) DangerCrimson else if (isDark) SageMintAccent.copy(alpha = 0.72f) else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(19.dp)
                )
            }
            DhammaPlayOrb(
                onClick = onPlay,
                icon = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = if (isPlaying) "ခေတ္တရပ်ရန်" else "ဖွင့်ရန်",
                size = 40.dp,
                iconSize = 20.dp,
                useEmeraldHighlight = isActive
            )
        }
    }
}

@Composable
private fun SectionHeader(
    title: String,
    actionLabel: String,
    onAction: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val lipColor = if (isDark) ClayMidnightLip else SecondaryBaseLip
    val capGrad = if (isDark) {
        listOf(ClayMidnightTop, ClayMidnightSurface)
    } else {
        listOf(Color.White, SecondaryCapBottom.copy(alpha = 0.85f))
    }

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.weight(1f),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.width(8.dp))
        Box(
            modifier = Modifier.heightIn(min = 48.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .shadow(elevation = 4.dp, shape = RoundedCornerShape(13.dp), clip = false)
                    .clip(RoundedCornerShape(13.dp))
                    .background(lipColor)
            ) {
                Row(
                    modifier = Modifier
                        .padding(bottom = 2.5.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Brush.verticalGradient(capGrad))
                        .border(
                            1.dp,
                            Brush.verticalGradient(
                                listOf(
                                    Color.White.copy(alpha = if (isDark) 0.08f else 0.95f),
                                    MaterialTheme.colorScheme.outline
                                )
                            ),
                            RoundedCornerShape(12.dp)
                        )
                        .clickable(onClick = onAction)
                        .padding(horizontal = 11.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = actionLabel,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (isDark) MaterialTheme.colorScheme.onSurface else InkCharcoal
                    )
                    Spacer(Modifier.width(3.dp))
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = if (isDark) SageMintAccent else InkCharcoal,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun FeaturedSayadawCard(
    teacher: Teacher,
    isDark: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val normalizedUrl = remember(teacher.photoUrl) { DhammaWebsiteApi.resolveWebsiteMediaUrl(teacher.photoUrl) }
    var loadFailed by remember(normalizedUrl) { mutableStateOf(false) }
    var loadSucceeded by remember(normalizedUrl) { mutableStateOf(false) }
    val hasPhoto = normalizedUrl.startsWith("https://") && !loadFailed

    val frameShape = RoundedCornerShape(16.dp)
    val frameBorder = Brush.verticalGradient(
        listOf(
            Color.White.copy(alpha = if (isDark) 0.14f else 0.92f),
            HeroBorderTeal.copy(alpha = 0.45f)
        )
    )

    DhammaEmbossedCard(
        shapeRadius = 22.dp,
        onClick = onClick,
        modifier = modifier
            .width(166.dp)
            .testTag("featured_teacher_${teacher.id}")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 8.dp, end = 8.dp, top = 8.dp)
                    .height(144.dp)
                    .clip(frameShape)
                    .background(Color.White)
                    .border(1.dp, frameBorder, frameShape),
                contentAlignment = Alignment.Center
            ) {
                val reqW = with(density) { maxWidth.roundToPx() }.coerceIn(220, 540)
                val reqH = with(density) { maxHeight.roundToPx() }.coerceIn(200, 540)
                val pagodaRes = remember(teacher.name) { pagodaDrawableForSayadaw(teacher.name) }

                if (!hasPhoto || !loadSucceeded) {
                    val pagodaRequest = remember(context, pagodaRes, reqW, reqH) {
                        ImageRequest.Builder(context)
                            .data(pagodaRes)
                            .size(reqW, reqH)
                            .allowRgb565(true)
                            .crossfade(false)
                            .build()
                    }
                    AsyncImage(
                        model = pagodaRequest,
                        contentDescription = teacher.name,
                        contentScale = ContentScale.Crop,
                        filterQuality = FilterQuality.Medium,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                if (hasPhoto) {
                    val request = remember(context, normalizedUrl, reqW, reqH) {
                        ImageRequest.Builder(context)
                            .data(normalizedUrl)
                            .size(reqW, reqH)
                            .allowRgb565(false)
                            .crossfade(false)
                            .build()
                    }
                    AsyncImage(
                        model = request,
                        contentDescription = teacher.name,
                        contentScale = ContentScale.Fit,
                        alignment = Alignment.Center,
                        filterQuality = FilterQuality.High,
                        onSuccess = { loadSucceeded = true },
                        onError = { loadFailed = true },
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 11.dp, end = 11.dp, top = 9.dp, bottom = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = teacher.name,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        lineHeight = 19.sp
                    ),
                    textAlign = TextAlign.Start,
                    color = MaterialTheme.colorScheme.onSurface,
                    minLines = 2,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(11.dp))
                        .background(if (isDark) ClayMidnightLip else SecondaryBaseLip)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 2.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                if (isDark) ClayMidnightTop else SecondaryCapBottom.copy(alpha = 0.72f)
                            )
                            .padding(start = 8.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Audiotrack,
                                contentDescription = null,
                                tint = if (isDark) SageMintAccent else InkCharcoal,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = if (teacher.audioCount > 0) "${formatNumber(teacher.audioCount)} ပုဒ်" else "ဖွင့်ကြည့်ရန်",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (isDark) MaterialTheme.colorScheme.onSurface else InkCharcoal,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        DhammaMiniOrbArrow(
                            icon = Icons.Rounded.ChevronRight,
                            size = 22.dp,
                            iconSize = 13.dp
                        )
                    }
                }
            }
        }
    }
}

private data class QuickMenuSpec(
    val destination: HomeQuickMenuDestination,
    val label: String,
    val icon: ImageVector,
    val tone: BadgeTone,
    val badgeText: String = ""
)

@Composable
private fun HomeQuickMenuGrid(
    accountSignedIn: Boolean,
    syncState: SyncStateType,
    onQuickDestination: (HomeQuickMenuDestination) -> Unit,
    modifier: Modifier = Modifier
) {
    val menuItems = remember(accountSignedIn, syncState) {
        listOf(
            QuickMenuSpec(HomeQuickMenuDestination.AUDIO_LIBRARY, "အသံတရား", Icons.Rounded.GraphicEq, BadgeTone.TEAL),
            QuickMenuSpec(HomeQuickMenuDestination.VIDEO_LIBRARY, "ဗီဒီယိုတရား", Icons.Rounded.OndemandVideo, BadgeTone.EMERALD),
            QuickMenuSpec(HomeQuickMenuDestination.PDF_LIBRARY, "တရားစာပေ", Icons.AutoMirrored.Rounded.MenuBook, BadgeTone.SUNSET_GRADIENT),
            QuickMenuSpec(HomeQuickMenuDestination.CONTINUE_LISTENING, "ဆက်နားထောင်ရန်", Icons.Rounded.Headphones, BadgeTone.TEAL),
            QuickMenuSpec(HomeQuickMenuDestination.CONTINUE_WATCHING, "ဆက်ကြည့်ရန်", Icons.Rounded.PlayCircle, BadgeTone.EMERALD),
            QuickMenuSpec(HomeQuickMenuDestination.CONTINUE_READING, "ဆက်ဖတ်ရန်", Icons.AutoMirrored.Rounded.MenuBook, BadgeTone.SUNSET_GRADIENT),
            QuickMenuSpec(HomeQuickMenuDestination.DOWNLOADS, "ဒေါင်းလုဒ်များ", Icons.Rounded.DownloadDone, BadgeTone.EMERALD),
            QuickMenuSpec(HomeQuickMenuDestination.FAVORITES, "အကြိုက်ဆုံး", Icons.Rounded.Favorite, BadgeTone.WARM_CRIMSON),
            QuickMenuSpec(
                destination = HomeQuickMenuDestination.MY_ACCOUNT,
                label = "ကျွန်ုပ်၏အကောင့်",
                icon = if (accountSignedIn) Icons.Rounded.Person else Icons.Rounded.AccountCircle,
                tone = if (accountSignedIn) BadgeTone.EMERALD else BadgeTone.TEAL,
                badgeText = if (accountSignedIn && syncState == SyncStateType.SYNCED) "Synced" else ""
            )
        )
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "အမြန်ဝင်ရောက်ရန်",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onBackground
        )
        val rows = remember(menuItems) { menuItems.chunked(3) }
        rows.forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                rowItems.forEach { spec ->
                    DhammaEmbossedCard(
                        shapeRadius = 16.dp,
                        onClick = { onQuickDestination(spec.destination) },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 82.dp)
                            .testTag("home_quick_${spec.destination.name.lowercase()}")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            SacredIconBadge(
                                icon = spec.icon,
                                tone = spec.tone,
                                size = 34.dp,
                                iconSize = 18.dp
                            )
                            Text(
                                text = spec.label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    lineHeight = 14.sp
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

