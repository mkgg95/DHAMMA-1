package com.dhammaaudiopro.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Audiotrack
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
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
import com.dhammaaudiopro.data.model.DhammaAudio
import com.dhammaaudiopro.data.model.DhammaCatalogConstants
import com.dhammaaudiopro.data.model.DhammaCategory
import com.dhammaaudiopro.data.model.LibraryStats
import com.dhammaaudiopro.data.model.PlaybackProgress
import com.dhammaaudiopro.data.model.Teacher
import com.dhammaaudiopro.data.remote.DhammaWebsiteApi
import com.dhammaaudiopro.ui.components.AnimatedActionIconTile
import com.dhammaaudiopro.ui.components.BadgeTone
import com.dhammaaudiopro.ui.components.DhammaCoverImage
import com.dhammaaudiopro.ui.components.DhammaEmbossedCard
import com.dhammaaudiopro.ui.components.DhammaMiniOrbArrow
import com.dhammaaudiopro.ui.components.DhammaPlayOrb
import com.dhammaaudiopro.ui.components.DhammaRaisedButton
import com.dhammaaudiopro.ui.components.EqualizerBars
import com.dhammaaudiopro.ui.components.SacredIconBadge
import com.dhammaaudiopro.ui.components.TeacherAvatar
import com.dhammaaudiopro.ui.components.categoryIconForKey
import com.dhammaaudiopro.ui.components.formatNumber
import com.dhammaaudiopro.ui.components.formatTimeSec
import com.dhammaaudiopro.ui.components.pagodaDrawableForSayadaw
import com.dhammaaudiopro.ui.theme.BannerCoolWhite
import com.dhammaaudiopro.ui.theme.ClayMidnightLip
import com.dhammaaudiopro.ui.theme.ClayMidnightSurface
import com.dhammaaudiopro.ui.theme.ClayMidnightTop
import com.dhammaaudiopro.ui.theme.DangerCrimson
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

/**
 * Draw-phase scroll depth effect on LazyColumn items (zero extra recompositions per frame).
 * Gives vertical stacked cards a gentle scale, alpha, and lift curve as they enter/leave viewport edges.
 */
private fun Modifier.dhammaSmoothScrollCard(
    listState: LazyListState,
    itemKey: Any
): Modifier = this.graphicsLayer {
    val layoutInfo = listState.layoutInfo
    val itemInfo = layoutInfo.visibleItemsInfo.firstOrNull { it.key == itemKey }
        ?: return@graphicsLayer
    val itemSize = itemInfo.size.coerceAtLeast(1)
    val start = layoutInfo.viewportStartOffset
    val end = layoutInfo.viewportEndOffset
    val itemEnd = itemInfo.offset + itemSize

    val edgeVisibility = when {
        itemInfo.offset <= start && itemEnd >= end -> 1f
        itemInfo.offset < start -> (itemEnd - start).toFloat() / itemSize.toFloat()
        itemEnd > end -> (end - itemInfo.offset).toFloat() / itemSize.toFloat()
        else -> 1f
    }.coerceIn(0f, 1f)

    val eased = 1f - (1f - edgeVisibility) * (1f - edgeVisibility)
    val scale = 0.945f + 0.055f * eased
    scaleX = scale
    scaleY = scale
    alpha = 0.80f + 0.20f * eased
    val viewportCenter = (start + end) * 0.5f
    val itemCenter = itemInfo.offset + itemSize * 0.5f
    translationY = if (itemCenter >= viewportCenter) {
        (1f - eased) * 14f
    } else {
        -(1f - eased) * 8f
    }
}

/**
 * Draw-phase horizontal scroll ease on LazyRow cards for fluid swipe feel.
 */
private fun Modifier.dhammaSmoothRowCard(
    rowState: LazyListState,
    itemKey: Any
): Modifier = this.graphicsLayer {
    val layoutInfo = rowState.layoutInfo
    val itemInfo = layoutInfo.visibleItemsInfo.firstOrNull { it.key == itemKey }
        ?: return@graphicsLayer
    val itemSize = itemInfo.size.coerceAtLeast(1)
    val start = layoutInfo.viewportStartOffset
    val end = layoutInfo.viewportEndOffset
    val itemEnd = itemInfo.offset + itemSize

    val edgeVisibility = when {
        itemInfo.offset < start -> (itemEnd - start).toFloat() / itemSize.toFloat()
        itemEnd > end -> (end - itemInfo.offset).toFloat() / itemSize.toFloat()
        else -> 1f
    }.coerceIn(0f, 1f)

    val eased = 1f - (1f - edgeVisibility) * (1f - edgeVisibility)
    val scale = 0.94f + 0.06f * eased
    scaleX = scale
    scaleY = scale
    alpha = 0.85f + 0.15f * eased
}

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
    notificationsEnabled: Boolean,
    bottomPaddingDp: Int,
    onToggleNotifications: () -> Unit,
    onOpenSearch: () -> Unit,
    onSelectCategory: (String) -> Unit,
    onSelectTeacher: (Teacher) -> Unit,
    onViewAllTeachers: () -> Unit,
    onViewAllAudios: () -> Unit,
    onPlayAudio: (DhammaAudio, List<DhammaAudio>) -> Unit,
    onResumeProgress: (PlaybackProgress) -> Unit,
    onToggleFavoriteAudio: (DhammaAudio) -> Unit,
    onShareAudio: (DhammaAudio) -> Unit,
    onSyncRetry: () -> Unit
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

    val mainListState = rememberLazyListState()
    val showcaseRowState = rememberLazyListState()
    val sayadawRowState = rememberLazyListState()
    val latestRowState = rememberLazyListState()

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
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AnimatedActionIconTile(
                            onClick = onOpenSearch,
                            modifier = Modifier.testTag("home_search_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = "တရားတော် ရှာဖွေရန်",
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(21.dp)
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
                                tint = if (notificationsEnabled) SageMintAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(21.dp)
                            )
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
                                            contentDescription = null,
                                            tint = EmeraldDone,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = "Offline ${formatNumber(downloadCount)}",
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
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(horizontal = 2.dp, vertical = 2.dp)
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
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(horizontal = 2.dp, vertical = 2.dp)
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
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(horizontal = 2.dp, vertical = 2.dp)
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
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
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
                                text = item.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val sub = buildString {
                                append(item.teacherName)
                                if (item.completed) append(" · နားထောင်ပြီး")
                                else if (item.positionSec > 0) append(" · ${formatTimeSec(item.positionSec)}")
                            }
                            Text(
                                text = sub,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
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
}

@Composable
private fun HomeShowcasePastelCard(
    item: ShowcaseDeckItem,
    isDark: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val style = remember(item.paletteIndex, isDark) {
        val slot = item.paletteIndex % 4
        if (isDark) {
            when (slot) {
                0 -> PastelDeckStyle(
                    topBg = Color(0xFF1F3C48),
                    bottomBg = Color(0xFF172D36),
                    lipColor = Color(0xFF0E1D24),
                    orbColor = Color(0xFF5DCBE8).copy(alpha = 0.14f),
                    iconTint = Color(0xFF6CD6F2),
                    titleColor = Color(0xFFEAF5F9),
                    subtitleColor = Color(0xFFA8C9D6),
                    borderColor = Color(0xFF39697C)
                )
                1 -> PastelDeckStyle(
                    topBg = Color(0xFF3A2B20),
                    bottomBg = Color(0xFF2B2017),
                    lipColor = Color(0xFF1A130D),
                    orbColor = Color(0xFFFDBA74).copy(alpha = 0.14f),
                    iconTint = Color(0xFFFDBA74),
                    titleColor = Color(0xFFFAF2EB),
                    subtitleColor = Color(0xFFD6BCA6),
                    borderColor = Color(0xFF6B4D36)
                )
                2 -> PastelDeckStyle(
                    topBg = Color(0xFF1B3A36),
                    bottomBg = Color(0xFF142C29),
                    lipColor = Color(0xFF0B1A18),
                    orbColor = Color(0xFF7CE7DC).copy(alpha = 0.14f),
                    iconTint = Color(0xFF7CE7DC),
                    titleColor = Color(0xFFE9F8F5),
                    subtitleColor = Color(0xFFA6CEC7),
                    borderColor = Color(0xFF336860)
                )
                else -> PastelDeckStyle(
                    topBg = Color(0xFF1F334A),
                    bottomBg = Color(0xFF17273A),
                    lipColor = Color(0xFF0D1724),
                    orbColor = Color(0xFF7CC8F8).copy(alpha = 0.14f),
                    iconTint = Color(0xFF82CCFB),
                    titleColor = Color(0xFFEBF3FC),
                    subtitleColor = Color(0xFFA9C2DF),
                    borderColor = Color(0xFF35597E)
                )
            }
        } else {
            when (slot) {
                0 -> PastelDeckStyle(
                    topBg = Color(0xFFEAF9FD),
                    bottomBg = Color(0xFFC5EEF9),
                    lipColor = Color(0xFF93D8EC),
                    orbColor = Color(0xFF2AA7CA).copy(alpha = 0.12f),
                    iconTint = Color(0xFF0E88AC),
                    titleColor = InkCharcoal,
                    subtitleColor = Color(0xFF1E5366),
                    borderColor = Color.White.copy(alpha = 0.92f)
                )
                1 -> PastelDeckStyle(
                    topBg = Color(0xFFFFF6EB),
                    bottomBg = Color(0xFFFEE1BE),
                    lipColor = Color(0xFFF3BC80),
                    orbColor = Color(0xFFFB923C).copy(alpha = 0.14f),
                    iconTint = Color(0xFFD96F1A),
                    titleColor = InkCharcoal,
                    subtitleColor = Color(0xFF6E431E),
                    borderColor = Color.White.copy(alpha = 0.92f)
                )
                2 -> PastelDeckStyle(
                    topBg = Color(0xFFE8FCF8),
                    bottomBg = Color(0xFFC0F4EA),
                    lipColor = Color(0xFF88DFD0),
                    orbColor = Color(0xFF4CC9BC).copy(alpha = 0.15f),
                    iconTint = Color(0xFF138D80),
                    titleColor = InkCharcoal,
                    subtitleColor = Color(0xFF19564F),
                    borderColor = Color.White.copy(alpha = 0.92f)
                )
                else -> PastelDeckStyle(
                    topBg = Color(0xFFEDF5FF),
                    bottomBg = Color(0xFFCCE3FE),
                    lipColor = Color(0xFF98C3F8),
                    orbColor = Color(0xFF60A5FA).copy(alpha = 0.15f),
                    iconTint = Color(0xFF2370CB),
                    titleColor = InkCharcoal,
                    subtitleColor = Color(0xFF214A7A),
                    borderColor = Color.White.copy(alpha = 0.92f)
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
                .padding(bottom = 3.dp)
                .offset(y = pressDp.dp)
                .clip(capShape)
                .background(Brush.verticalGradient(listOf(style.topBg, style.bottomBg)))
                .border(1.dp, style.borderColor, capShape)
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onClick
                )
        ) {
            // Subtle decorative ambient orb
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 22.dp, y = (-22).dp)
                    .size(92.dp)
                    .clip(CircleShape)
                    .background(style.orbColor)
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(14.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                if (isDark) Color.White.copy(alpha = 0.10f)
                                else Color.White.copy(alpha = 0.88f)
                            )
                            .border(
                                1.dp,
                                if (isDark) Color.White.copy(alpha = 0.14f) else Color.White,
                                RoundedCornerShape(14.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = categoryIconForKey("${item.id} ${item.title}"),
                            contentDescription = null,
                            tint = style.iconTint,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(
                                if (isDark) Color.White.copy(alpha = 0.10f)
                                else Color.White.copy(alpha = 0.70f)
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

                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = item.title,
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
    val cardBaseStart = if (isDark) ClayMidnightTop else Color(0xFFFFFFFF)
    val cardBaseEnd = if (isDark) ClayMidnightSurface else Color(0xFFEAF7FC)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 166.dp)
            .shadow(elevation = 8.dp, shape = outerShape, clip = false)
            .clip(outerShape)
            .background(lipColor)
    ) {
        val heroW = with(density) { (maxWidth * 0.52f).roundToPx() }.coerceIn(280, 640)
        val heroH = with(density) { 184.dp.roundToPx() }.coerceIn(200, 480)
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
                .padding(bottom = 3.dp)
                .clip(capShape)
                .background(Brush.horizontalGradient(listOf(cardBaseStart, cardBaseEnd)))
                .border(
                    1.dp,
                    if (isDark) HeroBorderTeal.copy(alpha = 0.45f) else Color.White,
                    capShape
                )
        ) {
            // Right-side luminous Shwedagon Pagoda artwork fading softly into the clean editorial card
            Box(
                modifier = Modifier
                    .matchParentSize()
            ) {
                AsyncImage(
                    model = heroRequest,
                    contentDescription = "Shwedagon Pagoda in Yangon, Myanmar at sunset",
                    contentScale = ContentScale.Crop,
                    filterQuality = FilterQuality.Medium,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .fillMaxWidth(0.54f)
                        .fillMaxHeight()
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.horizontalGradient(
                                colorStops = arrayOf(
                                    0.00f to cardBaseStart,
                                    0.46f to cardBaseStart.copy(alpha = 0.96f),
                                    0.68f to cardBaseEnd.copy(alpha = if (isDark) 0.70f else 0.58f),
                                    1.00f to cardBaseEnd.copy(alpha = if (isDark) 0.35f else 0.18f)
                                )
                            )
                        )
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth(0.84f)
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isDark) Color(0xFF1F424F) else Color(0xFFDDF4FB),
                    border = BorderStroke(
                        1.dp,
                        if (isDark) SageMintAccent.copy(alpha = 0.35f) else DeepTealPrimary.copy(alpha = 0.25f)
                    )
                ) {
                    Text(
                        text = if (heroAudio != null) {
                            "အထူးရွေးချယ် · ${heroAudio.categoryName}"
                        } else {
                            "ရွှေတိဂုံစေတီတော်မြတ်ကြီး · DHAMMA"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = if (isDark) SageMintAccent else DeepTealPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }

                Text(
                    text = heroAudio?.title ?: "မြန်မာဗုဒ္ဓဘာသာ တရားတော် အသံစုစည်းမှု",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        lineHeight = 23.sp
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = if (heroAudio != null) {
                        buildString {
                            append(heroAudio.teacherName)
                            if (heroAudio.durationSec > 0) append(" · ").append(formatTimeSec(heroAudio.durationSec))
                        }
                    } else {
                        "ဆရာတော်ကြီးများ၏ တရားတော်များကို တိုက်ရိုက်နာယူနိုင်ပါသည်။"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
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
                                        tint = if (isDark) SageMintAccent else DeepTealPrimary,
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
                        text = audio.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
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
                            tint = if (isDark) SageMintAccent else EmeraldAccent,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = audio.teacherName,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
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
                                tint = if (isDark) SageMintAccent else EmeraldAccent,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = formatTimeSec(audio.durationSec),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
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
    val rankLip = if (topThree) PrimaryBaseShadow else if (isDark) ClayMidnightLip else SecondaryBaseLip
    val rankCap = if (topThree) {
        listOf(PrimaryCapHighlight, DeepTealPrimary)
    } else if (isDark) {
        listOf(ClayMidnightTop, ClayMidnightSurface)
    } else {
        listOf(Color.White, SecondaryCapBottom)
    }
    val rankTextColor = if (topThree) Color.White else MaterialTheme.colorScheme.onSurface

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
                        text = audio.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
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
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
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
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.width(3.dp))
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = if (isDark) SageMintAccent else DeepTealPrimary,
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
                        lineHeight = 18.sp
                    ),
                    textAlign = TextAlign.Start,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.height(38.dp)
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
                                tint = if (isDark) SageMintAccent else DeepTealPrimary,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = if (teacher.audioCount > 0) "${formatNumber(teacher.audioCount)} ပုဒ်" else "ဖွင့်ကြည့်ရန်",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface,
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
