package com.dhammaaudiopro.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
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
import androidx.compose.material.icons.rounded.LiveTv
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
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.luminance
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
import com.dhammaaudiopro.ui.theme.ClayPinkAccent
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
import com.dhammaaudiopro.ui.theme.BannerMintSubtitle
import com.dhammaaudiopro.ui.theme.ClayMidnightLip
import com.dhammaaudiopro.ui.theme.ClayMidnightSurface
import com.dhammaaudiopro.ui.theme.ClayMidnightTop
import com.dhammaaudiopro.ui.theme.DangerCrimson
import com.dhammaaudiopro.ui.theme.DeepTealPrimary
import com.dhammaaudiopro.ui.theme.EmeraldAccent
import com.dhammaaudiopro.ui.theme.EmeraldDone
import com.dhammaaudiopro.ui.theme.EmeraldDoneBg
import com.dhammaaudiopro.ui.theme.ForestGreenDeep
import com.dhammaaudiopro.ui.theme.HeroBorderTeal
import com.dhammaaudiopro.ui.theme.PlayerMintHighlight
import com.dhammaaudiopro.ui.theme.PrimaryBaseShadow
import com.dhammaaudiopro.ui.theme.PrimaryCapHighlight
import com.dhammaaudiopro.ui.theme.SageMintAccent
import com.dhammaaudiopro.ui.theme.ScrimTealBottom
import com.dhammaaudiopro.ui.theme.ScrimTealMid
import com.dhammaaudiopro.ui.theme.ScrimTealTop
import com.dhammaaudiopro.ui.theme.SecondaryBaseLip
import com.dhammaaudiopro.ui.theme.SecondaryCapBottom
import java.util.Calendar
import java.util.Locale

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
    verifiedEventsCount: Int = 0,
    liveEventsCount: Int = 0,
    bottomPaddingDp: Int,
    onToggleNotifications: () -> Unit,
    onOpenEvents: () -> Unit = {},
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

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 12.dp,
            bottom = (bottomPaddingDp + 24).dp
        ),
        verticalArrangement = Arrangement.spacedBy(22.dp)
    ) {
        // 1. Greeting Header & Quick Action Icons
        item(key = "greeting") {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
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

                // Prominent 3D Embossed Total Dhamma Count Summary Card
                if (stats.totalAudios > 0 || stats.totalSayadaws > 0) {
                    DhammaEmbossedCard(shapeRadius = 18.dp) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                SacredIconBadge(
                                    icon = Icons.Rounded.LibraryMusic,
                                    tone = BadgeTone.TEAL,
                                    size = 42.dp,
                                    iconSize = 20.dp
                                )
                                Column {
                                    Text(
                                        text = "တရားတော်ပေါင်း ${formatNumber(stats.totalAudios)} ပုဒ်",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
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
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = "ဆရာတော် ${formatNumber(stats.totalSayadaws)} ပါး ဟောကြားထားသည်",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                            if (downloadCount > 0) {
                                Surface(
                                    shape = RoundedCornerShape(11.dp),
                                    color = EmeraldDoneBg,
                                    border = BorderStroke(1.dp, EmeraldDone.copy(alpha = 0.35f)),
                                    modifier = Modifier.testTag("home_offline_count_badge")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DownloadDone,
                                            contentDescription = null,
                                            tint = EmeraldDone,
                                            modifier = Modifier.size(14.dp)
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

        // 2. Hero Featured Banner with Authentic Shwedagon Pagoda Photograph
        item(key = "hero") {
            val heroContext = LocalContext.current
            val heroDensity = LocalDensity.current
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(258.dp)
                    .shadow(elevation = 10.dp, shape = RoundedCornerShape(24.dp), clip = false)
                    .clip(RoundedCornerShape(24.dp))
                    .border(1.dp, HeroBorderTeal, RoundedCornerShape(24.dp))
            ) {
                val heroW = with(heroDensity) { maxWidth.roundToPx() }.coerceIn(480, 960)
                val heroH = with(heroDensity) { maxHeight.roundToPx() }.coerceIn(240, 560)
                val heroRequest = remember(heroContext, heroW, heroH) {
                    ImageRequest.Builder(heroContext)
                        .data(R.drawable.bg_shwedagon_pagoda)
                        .size(heroW, heroH)
                        .allowRgb565(true)
                        .crossfade(false)
                        .build()
                }
                AsyncImage(
                    model = heroRequest,
                    contentDescription = "Shwedagon Pagoda in Yangon, Myanmar at sunset",
                    contentScale = ContentScale.Crop,
                    filterQuality = FilterQuality.Medium,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    ScrimTealTop,
                                    ScrimTealMid,
                                    ScrimTealBottom
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = if (heroAudio != null) {
                            "အထူးရွေးချယ်ထားသော တရားတော် · ${heroAudio.categoryName}"
                        } else {
                            "ရွှေတိဂုံစေတီတော်မြတ်ကြီး · DHAMMA AUDIO"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = PlayerMintHighlight,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = heroAudio?.title ?: "မြန်မာဗုဒ္ဓဘာသာ တရားတော် အသံစုစည်းမှု",
                        style = MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp, lineHeight = 28.sp),
                        color = BannerCoolWhite,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (heroAudio != null) {
                            buildString {
                                append(heroAudio.teacherName)
                                if (heroAudio.durationSec > 0) append(" · ").append(formatTimeSec(heroAudio.durationSec))
                                append(" · ").append(heroAudio.format)
                            }
                        } else {
                            "ဆရာတော်ကြီးများ၏ တရားတော်အသံဖိုင်များကို App အတွင်း၌သာ တိုက်ရိုက်နာယူနိုင်ပါသည်။"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = BannerMintSubtitle,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(6.dp))
                    if (heroAudio != null) {
                        val heroActive = currentAudioId == heroAudio.id && isPlaying
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            DhammaRaisedButton(
                                text = if (heroActive) "ခေတ္တရပ်ရန်" else "နားထောင်ရန်",
                                icon = if (heroActive) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                onClick = { onPlayAudio(heroAudio, latestAudios) },
                                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                                modifier = Modifier.testTag("hero_play_button")
                            )
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(PrimaryBaseShadow)
                            ) {
                                Surface(
                                    onClick = { onShareAudio(heroAudio) },
                                    shape = RoundedCornerShape(15.dp),
                                    color = DeepTealPrimary.copy(alpha = 0.90f),
                                    border = BorderStroke(1.dp, HeroBorderTeal),
                                    shadowElevation = 6.dp,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(bottom = 3.dp)
                                        .testTag("hero_share_button")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.Share,
                                            contentDescription = "တရားတော် မျှဝေရန်",
                                            tint = Color.White,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        DhammaRaisedButton(
                            text = "တရားတော်များ ကြည့်ရန်",
                            icon = Icons.Rounded.Headphones,
                            onClick = onViewAllAudios,
                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                            modifier = Modifier.testTag("hero_browse_button")
                        )
                    }
                }
            }
        }

        // 2b. Compact Dhamma Live & Events Entry Card
        item(key = "dhamma_events_entry") {
            DhammaEmbossedCard(
                shapeRadius = 18.dp,
                onClick = onOpenEvents,
                modifier = Modifier.testTag("home_events_card")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        SacredIconBadge(
                            icon = Icons.Rounded.LiveTv,
                            tone = if (liveEventsCount > 0) BadgeTone.SUNSET_GRADIENT else BadgeTone.TEAL,
                            size = 42.dp,
                            iconSize = 20.dp
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "တရားပွဲနှင့် တရားတော်အစီအစဉ်",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (liveEventsCount > 0) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = ClayPinkAccent
                                    ) {
                                        Text(
                                            text = "LIVE $liveEventsCount",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = Color.White,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = when {
                                    liveEventsCount > 0 -> "တိုက်ရိုက်တရားပွဲ $liveEventsCount ခု ဖွင့်လှစ်နေပါသည်"
                                    verifiedEventsCount > 0 -> "အတည်ပြုပြီး အစီအစဉ် ${formatNumber(verifiedEventsCount)} ခု ကြည့်ရှုနိုင်သည်"
                                    else -> "YouTube / Facebook / Website တရားပွဲအချိန်စာရင်းများ ကြည့်ရန်"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    DhammaMiniOrbArrow(
                        icon = Icons.Rounded.ChevronRight,
                        size = 32.dp,
                        iconSize = 17.dp,
                        highlighted = liveEventsCount > 0
                    )
                }
            }
        }

        // Sync status / retry banner only if library is completely empty
        if (stats.syncInProgress && stats.totalAudios == 0) {
            item(key = "syncing") {
                DhammaEmbossedCard {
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
                DhammaEmbossedCard {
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
                            Icon(Icons.Rounded.Refresh, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("ပြန်ကြိုးစား", color = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
            }
        }


        // 4. Featured Sayadaws Horizontal Carousel (Editorial Framed Portrait Cards)
        if (featuredSayadaws.isNotEmpty()) {
            item(key = "featured_sayadaws") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SectionHeader(
                        title = "အထူးရွေးချယ် ဆရာတော်ကြီးများ",
                        actionLabel = "အားလုံးကြည့်ရန်",
                        onAction = onViewAllTeachers
                    )
                    LazyRow(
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
                                onClick = { onSelectTeacher(teacher) }
                            )
                        }
                    }
                }
            }
        }

        // 5. Categories Grid (3D Embossed Category Tiles)
        item(key = "categories") {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("တရားတော်အမျိုးအစားများ", style = MaterialTheme.typography.titleLarge)

                val allCards = remember(suttaCounts, categories) {
                    buildList {
                        DhammaCatalogConstants.HOME_SUTTA_CARDS.forEach { s ->
                            val matchedCount = suttaCounts[s.id] ?: 0
                            val sub = when {
                                s.id == "cat-paritta" && matchedCount > 0 -> "၁၁ သုတ် · ${formatNumber(matchedCount)} ပုဒ်"
                                s.id == "cat-paritta" -> "၁၁ သုတ်"
                                else -> "${formatNumber(matchedCount)} ပုဒ်"
                            }
                            add(Triple(s.id, s.name, sub))
                        }
                        categories.forEach { c ->
                            add(Triple(c.id, c.name, "${formatNumber(c.audioCount)} ပုဒ်"))
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    val paletteTones = listOf(
                        BadgeTone.TEAL,
                        BadgeTone.SUNSET_GRADIENT,
                        BadgeTone.EMERALD,
                        BadgeTone.CREAM_MINT
                    )
                    allCards.chunked(2).forEachIndexed { rowIdx, pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            pair.forEachIndexed { idx, (id, title, subtitle) ->
                                val tone = paletteTones[(rowIdx * 2 + idx) % paletteTones.size]
                                DhammaEmbossedCard(
                                    shapeRadius = 18.dp,
                                    onClick = { onSelectCategory(id) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(114.dp)
                                        .testTag("home_cat_$id")
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(13.dp),
                                        verticalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            SacredIconBadge(
                                                icon = categoryIconForKey("$id $title"),
                                                tone = tone,
                                                size = 40.dp,
                                                iconSize = 19.dp
                                            )
                                            DhammaMiniOrbArrow(
                                                icon = Icons.Rounded.ChevronRight,
                                                size = 28.dp,
                                                iconSize = 16.dp
                                            )
                                        }
                                        Column {
                                            Text(
                                                text = title,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = subtitle,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        // 6. Latest Dhamma Talks (Horizontal Swipeable 3D Embossed Showcase Cards)
        if (latestAudios.isNotEmpty()) {
            item(key = "latest_audios") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SectionHeader(
                        title = "နောက်ဆုံးထည့်သွင်းထားသော တရားတော်များ",
                        actionLabel = "အားလုံး",
                        onAction = onViewAllAudios
                    )
                    LazyRow(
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
                                onToggleFavorite = { onToggleFavoriteAudio(audio) }
                            )
                        }
                    }
                }
            }
        }

        // 7. Popular Dhamma Talks (Separated 3D Embossed Ranked Talk Cards)
        if (popularAudios.isNotEmpty()) {
            item(key = "popular_audios") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionHeader(
                        title = "လူကြိုက်များသော တရားတော်များ",
                        actionLabel = "အားလုံး",
                        onAction = onViewAllAudios
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                        popularAudios.forEachIndexed { idx, audio ->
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
                                onToggleFavorite = { onToggleFavoriteAudio(audio) }
                            )
                        }
                    }
                }
            }
        }

        // 8. Popular Sayadaws List (Separated 3D Embossed Sayadaw Cards)
        if (popularSayadaws.isNotEmpty()) {
            item(key = "popular_sayadaws") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionHeader(
                        title = "ဆရာတော်အလိုက် တရားတော်စာရင်း",
                        actionLabel = if (stats.totalSayadaws > 0) "${formatNumber(stats.totalSayadaws)} ပါး" else "အားလုံး",
                        onAction = onViewAllTeachers
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                        popularSayadaws.take(10).forEach { teacher ->
                            DhammaEmbossedCard(
                                shapeRadius = 17.dp,
                                onClick = { onSelectTeacher(teacher) }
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
                                        size = 56.dp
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
                }
            }
        }

        // 9. Recently Played (Separated 3D Embossed Cards)
        if (recentItems.isNotEmpty()) {
            item(key = "recent") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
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
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        recentItems.take(6).forEach { item ->
                            val active = currentAudioId == item.audioId && isPlaying
                            DhammaEmbossedCard(
                                shapeRadius = 16.dp,
                                onClick = { onResumeProgress(item) }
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
                                            .size(46.dp)
                                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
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
    onToggleFavorite: () -> Unit
) {
    DhammaEmbossedCard(
        shapeRadius = 20.dp,
        onClick = onPlay,
        modifier = Modifier.width(248.dp)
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
                    shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp),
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
                // Category chip (top-left)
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
                // Favorite icon button (top-right, 48dp touch area)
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
                // 3D Play orb (bottom-right)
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
    onToggleFavorite: () -> Unit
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
        shapeRadius = 17.dp,
        onClick = onPlay
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // 3D Embossed Rank Medallion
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
                        .border(1.dp, Color.White.copy(alpha = if (topThree) 0.3f else 0.85f), RoundedCornerShape(9.dp)),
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
                    .size(46.dp)
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
            )
            Spacer(Modifier.width(11.dp))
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
    onAction: () -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val lipColor = if (isDark) ClayMidnightLip else SecondaryBaseLip
    val capGrad = if (isDark) {
        listOf(ClayMidnightTop, ClayMidnightSurface)
    } else {
        listOf(Color.White, SecondaryCapBottom.copy(alpha = 0.85f))
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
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
            modifier = Modifier
                .heightIn(min = 48.dp),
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
                                    Color.White.copy(alpha = if (isDark) 0.16f else 0.95f),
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
    onClick: () -> Unit
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val normalizedUrl = remember(teacher.photoUrl) { DhammaWebsiteApi.resolveWebsiteMediaUrl(teacher.photoUrl) }
    var loadFailed by remember(normalizedUrl) { mutableStateOf(false) }
    var loadSucceeded by remember(normalizedUrl) { mutableStateOf(false) }
    val hasPhoto = normalizedUrl.startsWith("https://") && !loadFailed

    val frameShape = RoundedCornerShape(14.dp)
    val frameBorder = Brush.verticalGradient(
        listOf(
            Color.White.copy(alpha = if (isDark) 0.24f else 0.92f),
            HeroBorderTeal.copy(alpha = if (isDark) 0.55f else 0.38f)
        )
    )

    DhammaEmbossedCard(
        shapeRadius = 20.dp,
        onClick = onClick,
        modifier = Modifier
            .width(166.dp)
            .testTag("featured_teacher_${teacher.id}")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Framed rectangular sanctuary portrait on pure white background
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 8.dp, end = 8.dp, top = 8.dp)
                    .height(126.dp)
                    .clip(frameShape)
                    .background(Color.White)
                    .border(1.dp, frameBorder, frameShape),
                contentAlignment = Alignment.Center
            ) {
                val reqW = with(density) { maxWidth.roundToPx() }.coerceIn(180, 480)
                val reqH = with(density) { maxHeight.roundToPx() }.coerceIn(160, 420)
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
                            .allowRgb565(true)
                            .crossfade(false)
                            .build()
                    }
                    AsyncImage(
                        model = request,
                        contentDescription = teacher.name,
                        contentScale = ContentScale.Fit,
                        alignment = Alignment.Center,
                        filterQuality = FilterQuality.Medium,
                        onSuccess = { loadSucceeded = true },
                        onError = { loadFailed = true },
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(4.dp)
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

                // Tactile embossed footer bar with distinct icon vs text color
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

