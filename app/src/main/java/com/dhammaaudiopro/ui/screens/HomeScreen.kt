package com.dhammaaudiopro.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dhammaaudiopro.R
import com.dhammaaudiopro.data.model.DhammaAudio
import com.dhammaaudiopro.data.model.DhammaCatalogConstants
import com.dhammaaudiopro.data.model.DhammaCategory
import com.dhammaaudiopro.data.model.LibraryStats
import com.dhammaaudiopro.data.model.PlaybackProgress
import com.dhammaaudiopro.data.model.Teacher
import com.dhammaaudiopro.ui.components.AnimatedActionIconTile
import com.dhammaaudiopro.ui.components.AudioTrackRow
import com.dhammaaudiopro.ui.components.DhammaCoverImage
import com.dhammaaudiopro.ui.components.GlassCard
import com.dhammaaudiopro.ui.components.SacredIconBadge
import com.dhammaaudiopro.ui.components.TeacherAvatar
import com.dhammaaudiopro.ui.components.categoryIconForKey
import com.dhammaaudiopro.ui.components.formatNumber
import com.dhammaaudiopro.ui.components.formatTimeSec
import com.dhammaaudiopro.ui.theme.BannerCoolWhite
import com.dhammaaudiopro.ui.theme.BannerMintSubtitle
import com.dhammaaudiopro.ui.theme.DeepTealPrimary
import com.dhammaaudiopro.ui.theme.EmeraldDone
import com.dhammaaudiopro.ui.theme.EmeraldDoneBg
import com.dhammaaudiopro.ui.theme.HeroBorderTeal
import com.dhammaaudiopro.ui.theme.PlayerMintHighlight
import com.dhammaaudiopro.ui.theme.ScrimTealBottom
import com.dhammaaudiopro.ui.theme.ScrimTealMid
import com.dhammaaudiopro.ui.theme.ScrimTealTop
import java.util.Calendar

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
                                tint = MaterialTheme.colorScheme.onSurface,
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
                                tint = if (notificationsEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    }
                }

                // Prominent, strictly dynamic total Dhamma talk count separated from Offline downloads
                if (stats.totalAudios > 0 || stats.totalSayadaws > 0) {
                    GlassCard(
                        shape = RoundedCornerShape(16.dp),
                        borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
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
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                SacredIconBadge(
                                    icon = Icons.Rounded.GraphicEq,
                                    highlighted = true,
                                    size = 38.dp,
                                    iconSize = 19.dp
                                )
                                Column {
                                    Text(
                                        text = "တရားတော်ပေါင်း ${formatNumber(stats.totalAudios)} ပုဒ်",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.testTag("home_total_audios_count")
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Groups,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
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
                                    shape = RoundedCornerShape(10.dp),
                                    color = EmeraldDoneBg,
                                    border = BorderStroke(1.dp, EmeraldDone.copy(alpha = 0.3f)),
                                    modifier = Modifier.testTag("home_offline_count_badge")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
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
                                            color = EmeraldDone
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
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(258.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .border(1.dp, HeroBorderTeal, RoundedCornerShape(24.dp))
            ) {
                Image(
                    painter = painterResource(R.drawable.bg_shwedagon_pagoda),
                    contentDescription = "Shwedagon Pagoda in Yangon, Myanmar at sunset",
                    contentScale = ContentScale.Crop,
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
                            Button(
                                onClick = { onPlayAudio(heroAudio, latestAudios) },
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = DeepTealPrimary,
                                    contentColor = BannerCoolWhite
                                ),
                                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("hero_play_button")
                            ) {
                                Icon(
                                    imageVector = if (heroActive) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (heroActive) "ခေတ္တရပ်ရန်" else "နားထောင်ရန်",
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                            Surface(
                                onClick = { onShareAudio(heroAudio) },
                                shape = RoundedCornerShape(14.dp),
                                color = BannerCoolWhite.copy(alpha = 0.18f),
                                border = BorderStroke(1.dp, BannerCoolWhite.copy(alpha = 0.28f)),
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("hero_share_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Share,
                                        contentDescription = "တရားတော် မျှဝေရန်",
                                        tint = BannerCoolWhite,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    } else {
                        Button(
                            onClick = onViewAllAudios,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = DeepTealPrimary,
                                contentColor = BannerCoolWhite
                            ),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("hero_browse_button")
                        ) {
                            Icon(Icons.Rounded.Headphones, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("တရားတော်များ ကြည့်ရန်", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }

        // Sync status / retry banner only if library is completely empty
        if (stats.syncInProgress && stats.totalAudios == 0) {
            item(key = "syncing") {
                GlassCard {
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
                GlassCard {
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
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("ပြန်ကြိုးစား")
                        }
                    }
                }
            }
        }

        // 3. Continue Listening
        if (continueItem != null && !continueItem.completed && continueItem.positionSec > 5) {
            item(key = "continue") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("ဆက်လက်နားထောင်ရန်", style = MaterialTheme.typography.titleLarge)
                    GlassCard(
                        onClick = { onResumeProgress(continueItem) },
                        modifier = Modifier.testTag("continue_listening_card")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            DhammaCoverImage(
                                categoryId = continueItem.categoryId,
                                customUrl = continueItem.coverUrl,
                                contentDescription = continueItem.title,
                                modifier = Modifier.size(56.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = continueItem.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = continueItem.teacherName,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.height(6.dp))
                                val frac = if (continueItem.durationSec > 0) {
                                    (continueItem.positionSec.toFloat() / continueItem.durationSec).coerceIn(0.04f, 1f)
                                } else 0.14f
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    LinearProgressIndicator(
                                        progress = { frac },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(5.dp)
                                            .clip(RoundedCornerShape(99.dp)),
                                        color = MaterialTheme.colorScheme.primary,
                                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = if (continueItem.durationSec > 0) {
                                            "${formatTimeSec(continueItem.positionSec)} / ${formatTimeSec(continueItem.durationSec)}"
                                        } else {
                                            formatTimeSec(continueItem.positionSec)
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            Spacer(Modifier.width(10.dp))
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (currentAudioId == continueItem.audioId && isPlaying) {
                                        Icons.Rounded.Pause
                                    } else {
                                        Icons.Rounded.PlayArrow
                                    },
                                    contentDescription = "ဆက်လက်နားထောင်ရန်",
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // 4. Featured Sayadaws Horizontal Carousel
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
                        contentPadding = PaddingValues(horizontal = 2.dp)
                    ) {
                        items(featuredSayadaws, key = { it.id }) { teacher ->
                            GlassCard(
                                onClick = { onSelectTeacher(teacher) },
                                modifier = Modifier
                                    .width(136.dp)
                                    .testTag("featured_teacher_${teacher.id}")
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    TeacherAvatar(
                                        name = teacher.name,
                                        photoUrl = teacher.photoUrl,
                                        size = 64.dp
                                    )
                                    Text(
                                        text = teacher.name,
                                        style = MaterialTheme.typography.titleSmall.copy(fontSize = 12.5.sp),
                                        textAlign = TextAlign.Center,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.height(38.dp)
                                    )
                                    Text(
                                        text = if (teacher.audioCount > 0) "${formatNumber(teacher.audioCount)} ပုဒ်" else "ဖွင့်ကြည့်ရန်",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 5. Categories Grid (Sutta quick cards + 8 canonical categories with live DB counts)
        item(key = "categories") {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("တရားတော်အမျိုးအစားများ", style = MaterialTheme.typography.titleLarge)

                val allCards = buildList {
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

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    allCards.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            pair.forEach { (id, title, subtitle) ->
                                GlassCard(
                                    onClick = { onSelectCategory(id) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(108.dp)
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
                                                size = 38.dp,
                                                iconSize = 19.dp
                                            )
                                            Icon(
                                                imageVector = Icons.Rounded.ChevronRight,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                        Column {
                                            Text(
                                                text = title,
                                                style = MaterialTheme.typography.titleSmall,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = subtitle,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary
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

        // 6. Latest Dhamma Talks
        if (latestAudios.isNotEmpty()) {
            item(key = "latest_audios") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionHeader(
                        title = "နောက်ဆုံးထည့်သွင်းထားသော တရားတော်များ",
                        actionLabel = "အားလုံး",
                        onAction = onViewAllAudios
                    )
                    GlassCard {
                        Column {
                            val list = latestAudios.take(8)
                            list.forEachIndexed { idx, audio ->
                                AudioTrackRow(
                                    audio = audio,
                                    isActive = currentAudioId == audio.id,
                                    isPlaying = isPlaying,
                                    isFavorite = favoriteAudioIds.contains(audio.id),
                                    onPlay = { onPlayAudio(audio, latestAudios) },
                                    onToggleFavorite = { onToggleFavoriteAudio(audio) }
                                )
                                if (idx < list.lastIndex) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                }
                            }
                        }
                    }
                }
            }
        }

        // 7. Popular Dhamma Talks (numbered)
        if (popularAudios.isNotEmpty()) {
            item(key = "popular_audios") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionHeader(
                        title = "လူကြိုက်များသော တရားတော်များ",
                        actionLabel = "အားလုံး",
                        onAction = onViewAllAudios
                    )
                    GlassCard {
                        Column {
                            popularAudios.forEachIndexed { idx, audio ->
                                AudioTrackRow(
                                    audio = audio,
                                    isActive = currentAudioId == audio.id,
                                    isPlaying = isPlaying,
                                    isFavorite = favoriteAudioIds.contains(audio.id),
                                    indexNumber = idx + 1,
                                    onPlay = { onPlayAudio(audio, popularAudios) },
                                    onToggleFavorite = { onToggleFavoriteAudio(audio) }
                                )
                                if (idx < popularAudios.lastIndex) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                }
                            }
                        }
                    }
                }
            }
        }

        // 8. Popular Sayadaws List
        if (popularSayadaws.isNotEmpty()) {
            item(key = "popular_sayadaws") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionHeader(
                        title = "ဆရာတော်အလိုက် တရားတော်စာရင်း",
                        actionLabel = if (stats.totalSayadaws > 0) "${formatNumber(stats.totalSayadaws)} ပါး" else "အားလုံး",
                        onAction = onViewAllTeachers
                    )
                    GlassCard {
                        Column {
                            val list = popularSayadaws.take(10)
                            list.forEachIndexed { idx, teacher ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onSelectTeacher(teacher) }
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    TeacherAvatar(
                                        name = teacher.name,
                                        photoUrl = teacher.photoUrl,
                                        size = 44.dp
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = teacher.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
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
                                    Icon(
                                        imageVector = Icons.Rounded.ChevronRight,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                if (idx < list.lastIndex) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                }
                            }
                        }
                    }
                }
            }
        }

        // 9. Recently Played
        if (recentItems.isNotEmpty()) {
            item(key = "recent") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SacredIconBadge(icon = Icons.Rounded.History, size = 28.dp, iconSize = 15.dp)
                        Text("မကြာသေးမီက နားထောင်ထားသော တရားတော်များ", style = MaterialTheme.typography.titleMedium)
                    }
                    GlassCard {
                        Column {
                            val list = recentItems.take(6)
                            list.forEachIndexed { idx, item ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onResumeProgress(item) }
                                        .padding(horizontal = 14.dp, vertical = 11.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    DhammaCoverImage(
                                        categoryId = item.categoryId,
                                        customUrl = item.coverUrl,
                                        contentDescription = item.title,
                                        modifier = Modifier.size(44.dp)
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = item.title,
                                            style = MaterialTheme.typography.titleSmall,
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
                                    Icon(
                                        imageVector = Icons.Rounded.PlayArrow,
                                        contentDescription = "ဖွင့်ရန်",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                if (idx < list.lastIndex) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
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
private fun SectionHeader(
    title: String,
    actionLabel: String,
    onAction: () -> Unit
) {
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
        TextButton(
            onClick = onAction,
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
        ) {
            Text(
                text = actionLabel,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.primary
            )
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}
