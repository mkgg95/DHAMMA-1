package com.dhammaaudiopro.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.AvTimer
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.HourglassBottom
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.OfflinePin
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.Timelapse
import androidx.compose.material.icons.rounded.TimerOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.dhammaaudio.kmpzqx.R
import com.dhammaaudiopro.data.model.DhammaAudio
import com.dhammaaudiopro.data.model.DhammaCatalogConstants
import com.dhammaaudiopro.data.model.DhammaDisplayFormatter
import com.dhammaaudiopro.data.model.DownloadRecord
import com.dhammaaudiopro.data.model.RepeatMode
import com.dhammaaudiopro.data.model.SleepMode
import com.dhammaaudiopro.ui.theme.BannerCoolWhite
import com.dhammaaudiopro.ui.theme.BannerMintSubtitle
import com.dhammaaudiopro.ui.theme.ClayMidnightLip
import com.dhammaaudiopro.ui.theme.ClayMidnightSurface
import com.dhammaaudiopro.ui.theme.ClayMidnightTop
import com.dhammaaudiopro.ui.theme.ClayPinkAccent
import com.dhammaaudiopro.ui.theme.DarkNavyBg
import com.dhammaaudiopro.ui.theme.DarkNavyPrimaryBottom
import com.dhammaaudiopro.ui.theme.DarkNavyPrimaryLip
import com.dhammaaudiopro.ui.theme.DarkNavyPrimaryTop
import com.dhammaaudiopro.ui.theme.DarkPlayerScrimBottom
import com.dhammaaudiopro.ui.theme.DarkPlayerScrimMid
import com.dhammaaudiopro.ui.theme.DarkPlayerScrimTop
import com.dhammaaudiopro.ui.theme.DeepTealPrimary
import com.dhammaaudiopro.ui.theme.EmeraldAccent
import com.dhammaaudiopro.ui.theme.EmeraldDone
import com.dhammaaudiopro.ui.theme.HeroBorderTeal
import com.dhammaaudiopro.ui.theme.PlayerDeepInk
import com.dhammaaudiopro.ui.theme.PlayerEmeraldThumb
import com.dhammaaudiopro.ui.theme.PlayerMintHighlight
import com.dhammaaudiopro.ui.theme.PrimaryBaseShadow
import com.dhammaaudiopro.ui.theme.PrimaryCapHighlight
import com.dhammaaudiopro.ui.theme.SageMintAccent
import com.dhammaaudiopro.ui.theme.ScrimTealBottom
import com.dhammaaudiopro.ui.theme.ScrimTealMid
import com.dhammaaudiopro.ui.theme.ScrimTealTop
import com.dhammaaudiopro.ui.theme.WarmGoldAccent
import com.dhammaaudiopro.ui.theme.WarmGoldShadow
import com.dhammaaudiopro.ui.theme.WarmGoldSoft
import com.dhammaaudiopro.viewmodel.PlayerUiState

@Composable
fun MiniAudioPlayerDock(
    state: PlayerUiState,
    teacherPhotoUrl: String = "",
    onExpand: () -> Unit,
    onPrev: () -> Unit = {},
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit = {},
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val track = state.currentTrack ?: return
    val effectiveCover = track.coverUrl.ifBlank { teacherPhotoUrl }
    val progress = if (state.durationSec > 0) {
        (state.positionSec.toFloat() / state.durationSec).coerceIn(0f, 1f)
    } else 0f
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val dockShape = RoundedCornerShape(20.dp)
    val capShape = RoundedCornerShape(19.dp)
    val lipColor = if (isDark) ClayMidnightLip else PrimaryBaseShadow.copy(alpha = 0.35f)
    val capBrush = remember(isDark) {
        Brush.verticalGradient(
            if (isDark) listOf(ClayMidnightTop, ClayMidnightSurface)
            else listOf(Color(0xFFFFFDF9), Color(0xFFE7F3F5))
        )
    }
    val borderBrush = remember(isDark) {
        Brush.verticalGradient(
            listOf(
                if (isDark) WarmGoldAccent.copy(alpha = 0.28f) else Color.White,
                if (isDark) ClayMidnightLip else HeroBorderTeal.copy(alpha = 0.55f)
            )
        )
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 2.dp)
    ) {
        val compact = maxWidth < 380.dp
        val btnSize = if (compact) 38.dp else 42.dp
        val playOrbSize = if (compact) 36.dp else 40.dp
        val coverSize = if (compact) 40.dp else 44.dp

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(elevation = 10.dp, shape = dockShape, clip = false)
                .clip(dockShape)
                .background(lipColor)
                .testTag("mini_player_dock")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 3.dp)
                    .clip(capShape)
                    .background(capBrush)
                    .border(1.1.dp, borderBrush, capShape)
                    .clickable(onClick = onExpand)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 10.dp, end = 6.dp, top = 8.dp, bottom = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DhammaCoverImage(
                        categoryId = track.categoryId,
                        customUrl = effectiveCover,
                        contentDescription = track.title,
                        modifier = Modifier
                            .size(coverSize)
                            .border(1.dp, HeroBorderTeal.copy(alpha = 0.45f), RoundedCornerShape(11.dp)),
                        shape = RoundedCornerShape(11.dp)
                    )
                    Spacer(Modifier.width(if (compact) 8.dp else 10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = DhammaDisplayFormatter.formatAudioTitle(track.title, track.section, track.categoryName),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (state.isOfflineSource) {
                                Spacer(Modifier.width(4.dp))
                                Icon(
                                    imageVector = Icons.Rounded.OfflinePin,
                                    contentDescription = "အော့ဖ်လိုင်း",
                                    tint = EmeraldDone,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                        val subText = if (state.errorMessage != null) {
                            "ဖွင့်၍ မရပါ — နှိပ်၍ ပြန်ကြိုးစားပါ"
                        } else {
                            buildString {
                                append(track.teacherName)
                                append(" · ")
                                append(formatTimeSec(state.positionSec))
                                if (state.durationSec > 0) {
                                    append(" / ").append(formatTimeSec(state.durationSec))
                                }
                            }
                        }
                        Text(
                            text = subText,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (state.errorMessage != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(if (compact) 0.dp else 2.dp)
                    ) {
                        IconButton(
                            onClick = onPrev,
                            modifier = Modifier
                                .size(btnSize)
                                .testTag("mini_player_prev")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SkipPrevious,
                                contentDescription = "ရှေ့တရားတော်",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(21.dp)
                            )
                        }

                        IconButton(
                            onClick = onTogglePlayPause,
                            modifier = Modifier
                                .size(btnSize)
                                .testTag("mini_player_play_pause")
                        ) {
                            if (state.isBuffering) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            } else {
                                val orbLip = if (isDark) WarmGoldShadow else PrimaryBaseShadow
                                val orbGrad = if (isDark) {
                                    listOf(WarmGoldSoft, WarmGoldAccent)
                                } else {
                                    listOf(PrimaryCapHighlight, DeepTealPrimary)
                                }
                                val orbIconTint = if (isDark) DarkNavyBg else Color.White
                                Box(
                                    modifier = Modifier
                                        .size(playOrbSize)
                                        .shadow(elevation = 4.dp, shape = CircleShape, clip = false)
                                        .clip(CircleShape)
                                        .background(orbLip)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(bottom = 2.dp)
                                            .clip(CircleShape)
                                            .background(Brush.verticalGradient(orbGrad))
                                            .border(1.dp, Color.White.copy(alpha = 0.35f), CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                            contentDescription = if (state.isPlaying) "ခေတ္တရပ်ရန်" else "ဖွင့်ရန်",
                                            tint = orbIconTint,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }

                        IconButton(
                            onClick = onNext,
                            modifier = Modifier
                                .size(btnSize)
                                .testTag("mini_player_next")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SkipNext,
                                contentDescription = "နောက်တရားတော်",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(21.dp)
                            )
                        }

                        IconButton(
                            onClick = onClose,
                            modifier = Modifier
                                .size(if (compact) 34.dp else 38.dp)
                                .testTag("mini_player_close")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "ပိတ်ရန်",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .testTag("mini_player_progress"),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FullAudioPlayerOverlay(
    state: PlayerUiState,
    teacherPhotoUrl: String = "",
    isFavorite: Boolean,
    downloadRecord: DownloadRecord?,
    onCollapse: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onRetry: () -> Unit,
    onSeekTo: (Int) -> Unit,
    onSeekDelta: (Int) -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onSetSpeed: (Float) -> Unit,
    onSetSleep: (SleepMode, Int) -> Unit,
    onToggleFavorite: (DhammaAudio) -> Unit,
    onDownload: (DhammaAudio) -> Unit,
    onCancelDownload: (String) -> Unit,
    onShare: (DhammaAudio) -> Unit,
    onSelectQueueIndex: (Int) -> Unit,
    onRemoveFromQueue: (Int) -> Unit
) {
    val track = state.currentTrack ?: return
    BackHandler { onCollapse() }

    val resolvedTeacherPhoto = teacherPhotoUrl.ifBlank { track.coverUrl }
    val effectiveArtwork = track.coverUrl.ifBlank { teacherPhotoUrl }

    var showSpeedDialog by remember { mutableStateOf(false) }
    var showSleepDialog by remember { mutableStateOf(false) }
    var showQueueSheet by remember { mutableStateOf(false) }
    var customSleepText by remember { mutableStateOf("20") }

    var isScrubbing by remember { mutableStateOf(false) }
    var scrubValue by remember { mutableFloatStateOf(0f) }
    val displayPos = if (isScrubbing) scrubValue.toInt() else state.positionSec
    val sliderMax = state.durationSec.coerceAtLeast(1).toFloat()

    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val accentHighlight = if (isDark) WarmGoldSoft else PlayerMintHighlight
    val accentBorder = if (isDark) WarmGoldAccent.copy(alpha = 0.45f) else HeroBorderTeal
    val playerContext = LocalContext.current
    val playerDensity = LocalDensity.current
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val bgW = with(playerDensity) { maxWidth.roundToPx() }.coerceIn(480, 1440)
        val bgH = with(playerDensity) { maxHeight.roundToPx() }.coerceIn(640, 2400)
        val bgRequest = remember(playerContext, bgW, bgH) {
            ImageRequest.Builder(playerContext)
                .data(R.drawable.bg_bagan_pagodas)
                .size(bgW, bgH)
                .allowRgb565(true)
                .crossfade(false)
                .build()
        }
        // Authentic Bagan Pagodas sunrise backdrop with adaptive Light/Dark sanctuary scrim
        AsyncImage(
            model = bgRequest,
            contentDescription = "Bagan pagodas at sunrise",
            contentScale = ContentScale.Crop,
            alignment = BiasAlignment(0f, 0.05f),
            filterQuality = FilterQuality.High,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        if (isDark) {
                            listOf(DarkPlayerScrimTop, DarkPlayerScrimMid, DarkPlayerScrimBottom)
                        } else {
                            listOf(ScrimTealTop, ScrimTealMid, ScrimTealBottom)
                        }
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .widthIn(max = 560.dp)
                .align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top bar with 3D glass orbs and status pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                PlayerGlassOrbButton(
                    icon = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = "လျှော့ချရန်",
                    iconTint = BannerCoolWhite,
                    iconSize = 26.dp,
                    onClick = onCollapse,
                    modifier = Modifier.testTag("full_player_collapse")
                )

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 8.dp)
                ) {
                    if (state.isOfflineSource) {
                        Surface(
                            shape = RoundedCornerShape(99.dp),
                            color = ClayMidnightSurface.copy(alpha = 0.88f),
                            border = BorderStroke(1.dp, accentBorder)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(accentHighlight)
                                )
                                Text(
                                    text = "အော့ဖ်လိုင်း ဖွင့်နေသည်",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = BannerCoolWhite,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                    Text(
                        text = track.categoryName,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isDark) WarmGoldSoft.copy(alpha = 0.90f) else BannerMintSubtitle,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                PlayerGlassOrbButton(
                    icon = Icons.Rounded.Share,
                    contentDescription = "မျှဝေရန်",
                    iconTint = accentHighlight,
                    iconSize = 20.dp,
                    onClick = { onShare(track) }
                )
            }

            Spacer(Modifier.height(14.dp))

            AnimatedContent(
                targetState = track.id,
                transitionSpec = {
                    fadeIn(tween(240)) togetherWith fadeOut(tween(180))
                },
                label = "playerHeroTrack"
            ) { _ ->
                val currentArtwork = track.coverUrl.ifBlank { teacherPhotoUrl }
                val currentSayadawPhoto = teacherPhotoUrl.ifBlank { track.coverUrl }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Paired Pagoda / Cover Artwork + Prominent Uncropped Sayadaw Portrait Medallion
                    Box(
                        modifier = Modifier
                            .width(264.dp)
                            .height(266.dp),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(222.dp)
                                .shadow(elevation = 20.dp, shape = RoundedCornerShape(26.dp), clip = false)
                                .clip(RoundedCornerShape(26.dp))
                                .background(ClayMidnightLip)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(bottom = 4.dp)
                                    .clip(RoundedCornerShape(25.dp))
                                    .border(
                                        1.5.dp,
                                        Brush.verticalGradient(
                                            listOf(
                                                if (isDark) WarmGoldAccent.copy(alpha = 0.60f) else Color.White.copy(alpha = 0.55f),
                                                accentBorder
                                            )
                                        ),
                                        RoundedCornerShape(25.dp)
                                    )
                            ) {
                                DhammaCoverImage(
                                    categoryId = track.categoryId,
                                    customUrl = currentArtwork,
                                    contentDescription = track.title,
                                    shape = RoundedCornerShape(25.dp),
                                    modifier = Modifier.fillMaxSize()
                                )

                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.verticalGradient(
                                                listOf(
                                                    Color.Transparent,
                                                    DarkNavyBg.copy(alpha = 0.42f)
                                                )
                                            )
                                        )
                                )

                                if (state.queue.size > 1) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = ClayMidnightSurface.copy(alpha = 0.88f),
                                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                                        modifier = Modifier
                                            .align(Alignment.TopStart)
                                            .padding(10.dp)
                                    ) {
                                        Text(
                                            text = "${state.currentIndex + 1} / ${state.queue.size}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = BannerCoolWhite,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }

                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = ClayMidnightSurface.copy(alpha = 0.88f),
                                    border = BorderStroke(1.dp, accentHighlight.copy(alpha = 0.45f)),
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(10.dp)
                                ) {
                                    Text(
                                        text = if (state.isOfflineSource) "${track.format} · အော့ဖ်လိုင်း" else track.format,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = accentHighlight,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }

                        // Large uncropped Sayadaw portrait anchored at the bottom center of artwork
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .size(94.dp)
                                .shadow(elevation = 14.dp, shape = CircleShape, clip = false)
                                .clip(CircleShape)
                                .background(if (isDark) DarkNavyBg else Color.White)
                                .border(
                                    2.dp,
                                    if (isDark) WarmGoldAccent else DeepTealPrimary.copy(alpha = 0.75f),
                                    CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            TeacherAvatar(
                                name = track.teacherName,
                                photoUrl = currentSayadawPhoto,
                                size = 86.dp
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    // Clear Sayadaw Name Pill
                    Surface(
                        shape = RoundedCornerShape(99.dp),
                        color = ClayMidnightSurface.copy(alpha = 0.85f),
                        border = BorderStroke(1.dp, accentBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.RecordVoiceOver,
                                contentDescription = null,
                                tint = accentHighlight,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = track.teacherName,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = accentHighlight,
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    // Track Title (sanitized so raw URLs never appear)
                    val displayTitle = remember(track.title, track.section, track.categoryName) {
                        DhammaDisplayFormatter.formatAudioTitle(track.title, track.section, track.categoryName)
                    }
                    Text(
                        text = displayTitle,
                        style = MaterialTheme.typography.titleLarge.copy(lineHeight = 28.sp),
                        color = BannerCoolWhite,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )

                    val sectionText = remember(track.section, displayTitle) {
                        DhammaDisplayFormatter.formatSectionName(track.section)?.takeIf {
                            it.isNotBlank() && !displayTitle.contains(it, ignoreCase = true)
                        }
                    }
                    if (!sectionText.isNullOrBlank()) {
                        Spacer(Modifier.height(5.dp))
                        Text(
                            text = sectionText,
                            style = MaterialTheme.typography.labelSmall,
                            color = BannerMintSubtitle,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Error notice
            if (state.errorMessage != null) {
                Spacer(Modifier.height(12.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.28f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.55f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                        Text(
                            text = state.errorMessage,
                            style = MaterialTheme.typography.labelSmall,
                            color = BannerCoolWhite,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = onRetry, contentPadding = PaddingValues(horizontal = 6.dp)) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, tint = PlayerMintHighlight, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(3.dp))
                            Text("ပြန်ဖွင့်", color = BannerCoolWhite, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }

            Spacer(Modifier.height(20.dp))

            // Sleek luminous gradient scrubber & clean elapsed/remaining timestamps
            val hasDuration = state.durationSec > 0
            val remaining = if (hasDuration) (state.durationSec - displayPos).coerceAtLeast(0) else 0
            val trackFraction = if (hasDuration) (displayPos.toFloat() / sliderMax).coerceIn(0f, 1f) else 0f

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp)
            ) {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(34.dp)
                        .pointerInput(hasDuration, sliderMax) {
                            if (!hasDuration) return@pointerInput
                            detectTapGestures { offset ->
                                val widthPx = size.width.toFloat().coerceAtLeast(1f)
                                val frac = (offset.x / widthPx).coerceIn(0f, 1f)
                                val targetSec = (frac * sliderMax).toInt()
                                scrubValue = targetSec.toFloat()
                                isScrubbing = false
                                onSeekTo(targetSec)
                            }
                        }
                        .pointerInput(hasDuration, sliderMax) {
                            if (!hasDuration) return@pointerInput
                            detectHorizontalDragGestures(
                                onDragStart = { offset ->
                                    isScrubbing = true
                                    val widthPx = size.width.toFloat().coerceAtLeast(1f)
                                    val frac = (offset.x / widthPx).coerceIn(0f, 1f)
                                    scrubValue = frac * sliderMax
                                },
                                onHorizontalDrag = { change, _ ->
                                    change.consume()
                                    val widthPx = size.width.toFloat().coerceAtLeast(1f)
                                    val frac = (change.position.x / widthPx).coerceIn(0f, 1f)
                                    scrubValue = frac * sliderMax
                                },
                                onDragEnd = {
                                    onSeekTo(scrubValue.toInt())
                                    isScrubbing = false
                                },
                                onDragCancel = {
                                    isScrubbing = false
                                }
                            )
                        },
                    contentAlignment = Alignment.CenterStart
                ) {
                    val trackWidth = maxWidth
                    val activeWidth = (trackWidth * trackFraction).coerceIn(0.dp, trackWidth)
                    val thumbHaloSize = if (isScrubbing) 28.dp else 24.dp
                    val thumbCoreSize = if (isScrubbing) 16.dp else 14.dp
                    val thumbOffsetX = (activeWidth - (thumbHaloSize / 2f))
                        .coerceIn(0.dp, (trackWidth - thumbHaloSize).coerceAtLeast(0.dp))

                    // Inactive luminous mist rail
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.5.dp)
                            .clip(RoundedCornerShape(99.dp))
                            .background(BannerCoolWhite.copy(alpha = 0.22f))
                    )

                    // Soft aura behind active progress
                    if (trackFraction > 0f) {
                        Box(
                            modifier = Modifier
                                .width(activeWidth)
                                .height(10.dp)
                                .clip(RoundedCornerShape(99.dp))
                                .background(
                                    Brush.horizontalGradient(
                                        if (isDark) {
                                            listOf(
                                                DarkNavyPrimaryTop.copy(alpha = 0.42f),
                                                WarmGoldAccent.copy(alpha = 0.48f)
                                            )
                                        } else {
                                            listOf(
                                                DeepTealPrimary.copy(alpha = 0.34f),
                                                ClayPinkAccent.copy(alpha = 0.44f)
                                            )
                                        }
                                    )
                                )
                        )

                        // Active luminous gradient track
                        Box(
                            modifier = Modifier
                                .width(activeWidth)
                                .height(5.dp)
                                .clip(RoundedCornerShape(99.dp))
                                .background(
                                    Brush.horizontalGradient(
                                        if (isDark) {
                                            listOf(
                                                DeepTealPrimary,
                                                WarmGoldAccent,
                                                WarmGoldSoft
                                            )
                                        } else {
                                            listOf(
                                                DeepTealPrimary,
                                                ClayPinkAccent,
                                                PlayerMintHighlight
                                            )
                                        }
                                    )
                                )
                        )
                    }

                    // Glowing circular pearl thumb with soft halo
                    Box(
                        modifier = Modifier
                            .graphicsLayer { translationX = thumbOffsetX.toPx() }
                            .size(thumbHaloSize)
                            .clip(CircleShape)
                            .background(
                                accentHighlight.copy(
                                    alpha = if (isScrubbing || state.isPlaying) 0.34f else 0.22f
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(thumbCoreSize)
                                .shadow(elevation = 6.dp, shape = CircleShape, clip = false)
                                .clip(CircleShape)
                                .background(Color.White)
                                .border(1.5.dp, accentHighlight, CircleShape)
                        )
                    }
                }

                Spacer(Modifier.height(2.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = formatTimeSec(displayPos),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = BannerCoolWhite
                    )
                    if (hasDuration) {
                        Text(
                            text = "-${formatTimeSec(remaining)}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium,
                                fontFeatureSettings = "tnum"
                            ),
                            color = BannerMintSubtitle.copy(alpha = 0.78f)
                        )
                    }
                    Text(
                        text = if (hasDuration) formatTimeSec(state.durationSec) else "--:--",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = if (hasDuration) accentHighlight else BannerMintSubtitle
                    )
                }
            }

            Spacer(Modifier.height(20.dp))

            // Primary transport controls with 3D tactile glass orbs
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                PlayerGlassOrbButton(
                    icon = Icons.Rounded.SkipPrevious,
                    contentDescription = "အရှေ့တစ်ပုဒ်",
                    iconTint = BannerCoolWhite,
                    iconSize = 26.dp,
                    onClick = onPrev
                )
                PlayerSeek15OrbButton(
                    isForward = false,
                    contentDescription = "၁၅ စက္ကန့် နောက်ပြန်",
                    iconTint = accentHighlight,
                    onClick = { onSeekDelta(-15) },
                    modifier = Modifier.testTag("full_player_seek_back_15")
                )

                val orbInteraction = remember { MutableInteractionSource() }
                val orbPressed by orbInteraction.collectIsPressedAsState()
                val orbOffset by animateFloatAsState(
                    targetValue = if (orbPressed) 2f else 0f,
                    animationSpec = spring(stiffness = Spring.StiffnessMedium),
                    label = "fullPlayOrb"
                )
                val mainOrbLip = if (isDark) WarmGoldShadow else PrimaryBaseShadow
                val mainOrbGrad = if (isDark) {
                    listOf(WarmGoldSoft, WarmGoldAccent)
                } else {
                    listOf(PrimaryCapHighlight, DeepTealPrimary)
                }
                val mainOrbIconTint = if (isDark) DarkNavyBg else PlayerDeepInk

                Box(
                    modifier = Modifier
                        .size(74.dp)
                        .shadow(elevation = if (orbPressed) 4.dp else 14.dp, shape = CircleShape, clip = false)
                        .clip(CircleShape)
                        .background(mainOrbLip)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(bottom = 4.dp)
                            .graphicsLayer { translationY = orbOffset.dp.toPx() }
                            .clip(CircleShape)
                            .background(Brush.verticalGradient(mainOrbGrad))
                            .border(
                                1.5.dp,
                                Brush.verticalGradient(
                                    listOf(
                                        Color.White.copy(alpha = 0.55f),
                                        mainOrbLip
                                    )
                                ),
                                CircleShape
                            )
                            .clickable(
                                interactionSource = orbInteraction,
                                indication = null,
                                onClick = onTogglePlayPause
                            )
                            .testTag("full_player_play_pause"),
                        contentAlignment = Alignment.Center
                    ) {
                        if (state.isBuffering) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(28.dp),
                                strokeWidth = 3.dp,
                                color = mainOrbIconTint
                            )
                        } else {
                            Icon(
                                imageVector = if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (state.isPlaying) "ခေတ္တရပ်ရန်" else "ဖွင့်ရန်",
                                tint = mainOrbIconTint,
                                modifier = Modifier.size(38.dp)
                            )
                        }
                    }
                }

                PlayerSeek15OrbButton(
                    isForward = true,
                    contentDescription = "၁၅ စက္ကန့် ရှေ့တိုး",
                    iconTint = accentHighlight,
                    onClick = { onSeekDelta(15) },
                    modifier = Modifier.testTag("full_player_seek_forward_15")
                )
                PlayerGlassOrbButton(
                    icon = Icons.Rounded.SkipNext,
                    contentDescription = "နောက်တစ်ပုဒ်",
                    iconTint = BannerCoolWhite,
                    iconSize = 26.dp,
                    onClick = onNext
                )
            }

            Spacer(Modifier.height(18.dp))

            // Secondary actions row (3D Tactile Mini Tiles with Icon + Label)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PlayerMiniActionTile(
                    icon = Icons.Rounded.Shuffle,
                    label = "ရောမွှေ",
                    active = state.shuffle,
                    onClick = onToggleShuffle,
                    modifier = Modifier.weight(1f)
                )
                PlayerMiniActionTile(
                    icon = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    label = if (isFavorite) "သိမ်းပြီး" else "အကြိုက်ဆုံး",
                    active = isFavorite,
                    onClick = { onToggleFavorite(track) },
                    modifier = Modifier.weight(1f)
                )
                val dlIcon = when (downloadRecord?.status) {
                    "completed" -> Icons.Rounded.OfflinePin
                    "failed" -> Icons.Rounded.Refresh
                    else -> Icons.Rounded.Download
                }
                val dlLabel = when (downloadRecord?.status) {
                    "completed" -> "သိမ်းပြီး"
                    "downloading" -> "${downloadRecord.progress}%"
                    "paused" -> "ဆက်လုပ်"
                    "failed" -> "ထပ်ကြိုးစား"
                    else -> "သိမ်းဆည်း"
                }
                PlayerMiniActionTile(
                    icon = dlIcon,
                    label = dlLabel,
                    active = downloadRecord?.status == "completed" || downloadRecord?.status == "downloading",
                    onClick = {
                        when (downloadRecord?.status) {
                            "downloading" -> onCancelDownload(track.id)
                            "completed" -> Unit
                            else -> onDownload(track)
                        }
                    },
                    modifier = Modifier.weight(1f)
                )
                PlayerMiniActionTile(
                    icon = if (state.repeatMode == RepeatMode.ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                    label = when (state.repeatMode) {
                        RepeatMode.ONE -> "၁ ပုဒ်ထပ်"
                        RepeatMode.ALL -> "အားလုံးထပ်"
                        RepeatMode.OFF -> "ထပ်ဖွင့်"
                    },
                    active = state.repeatMode != RepeatMode.OFF,
                    onClick = onCycleRepeat,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(Modifier.height(12.dp))

            // Utility pills: Speed, Sleep Timer, Queue
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PlayerPillButton(
                    icon = Icons.Rounded.AvTimer,
                    label = "${state.speed}x",
                    active = state.speed != 1.0f,
                    onClick = { showSpeedDialog = true },
                    modifier = Modifier.weight(1f)
                )
                val sleepLabel = when {
                    state.sleepMode == SleepMode.END_OF_TRACK -> "တစ်ပုဒ်အပြီး"
                    state.sleepRemainingSec != null -> formatTimeSec(state.sleepRemainingSec)
                    else -> "အိပ်ချိန်"
                }
                PlayerPillButton(
                    icon = Icons.Rounded.NightsStay,
                    label = sleepLabel,
                    active = state.sleepMode != SleepMode.OFF,
                    onClick = { showSleepDialog = true },
                    modifier = Modifier.weight(1f)
                )
                PlayerPillButton(
                    icon = Icons.AutoMirrored.Rounded.PlaylistPlay,
                    label = "စာရင်း (${state.queue.size})",
                    active = false,
                    onClick = { showQueueSheet = true },
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(16.dp))
        }
    }

    // Compact Speed picker dialog
    if (showSpeedDialog) {
        AlertDialog(
            onDismissRequest = { showSpeedDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SacredIconBadge(
                        icon = Icons.Rounded.AvTimer,
                        tone = BadgeTone.TEAL,
                        size = 34.dp,
                        iconSize = 18.dp
                    )
                    Text("အသံဖွင့်နှုန်း (${state.speed}x)", style = MaterialTheme.typography.titleMedium)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    DhammaCatalogConstants.PLAYBACK_SPEEDS.chunked(3).forEach { rowSpeeds ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowSpeeds.forEach { spd ->
                                val selected = state.speed == spd
                                Surface(
                                    onClick = {
                                        onSetSpeed(spd)
                                        showSpeedDialog = false
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerLow,
                                    border = BorderStroke(
                                        1.dp,
                                        if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 44.dp)
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(vertical = 10.dp)
                                    ) {
                                        Text(
                                            text = "${spd}x",
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                            repeat(3 - rowSpeeds.size) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSpeedDialog = false }) {
                    Text("ပိတ်ရန်", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        )
    }

    // Compact Sleep timer dialog
    if (showSleepDialog) {
        val activeStatusText = when {
            state.sleepMode == SleepMode.END_OF_TRACK -> "တစ်ပုဒ်အပြီး ရပ်မည်"
            state.sleepRemainingSec != null -> "ကျန်ချိန် ${formatTimeSec(state.sleepRemainingSec)}"
            else -> "သတ်မှတ်ချိန်ပြည့်လျှင် ရပ်မည်"
        }

        AlertDialog(
            onDismissRequest = { showSleepDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SacredIconBadge(
                        icon = Icons.Rounded.NightsStay,
                        tone = BadgeTone.MIDNIGHT_TEAL,
                        size = 34.dp,
                        iconSize = 18.dp
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text("အိပ်ချိန်သတ်မှတ်ရန်", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = activeStatusText,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (state.sleepMode != SleepMode.OFF) EmeraldAccent else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            },
            text = {
                val options = listOf(
                    SleepTimerOption(SleepMode.OFF, Icons.Rounded.TimerOff, BadgeTone.CREAM_MINT, "ပိတ်ရန်", ""),
                    SleepTimerOption(SleepMode.MIN_15, Icons.Rounded.Timelapse, BadgeTone.TEAL, "၁၅ မိနစ်", ""),
                    SleepTimerOption(SleepMode.MIN_30, Icons.Rounded.Schedule, BadgeTone.EMERALD, "၃၀ မိနစ်", ""),
                    SleepTimerOption(SleepMode.MIN_45, Icons.Rounded.HourglassBottom, BadgeTone.TEAL, "၄၅ မိနစ်", ""),
                    SleepTimerOption(SleepMode.MIN_60, Icons.Rounded.Bedtime, BadgeTone.MIDNIGHT_TEAL, "၆၀ မိနစ်", ""),
                    SleepTimerOption(SleepMode.END_OF_TRACK, Icons.Rounded.Spa, BadgeTone.EMERALD, "တစ်ပုဒ်အပြီး", "")
                )

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    options.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            pair.forEach { opt ->
                                val selected = state.sleepMode == opt.mode
                                Surface(
                                    onClick = {
                                        onSetSleep(opt.mode, 20)
                                        showSleepDialog = false
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                                    border = BorderStroke(
                                        1.dp,
                                        if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 46.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = opt.icon,
                                            contentDescription = null,
                                            tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(17.dp)
                                        )
                                        Text(
                                            text = opt.title,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = customSleepText,
                            onValueChange = { customSleepText = it.filter { ch -> ch.isDigit() }.take(3) },
                            placeholder = { Text("စိတ်ကြိုက် (မိနစ်)", style = MaterialTheme.typography.bodySmall) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                        DhammaRaisedButton(
                            text = "သတ်မှတ်",
                            onClick = {
                                val min = (customSleepText.toIntOrNull() ?: 20).coerceIn(1, 240)
                                onSetSleep(SleepMode.CUSTOM, min)
                                showSleepDialog = false
                            },
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSleepDialog = false }) {
                    Text("ပိတ်ရန်", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        )
    }

    // Redesigned Modern 3D Embossed Queue Bottom Sheet
    if (showQueueSheet) {
        val queueListState = rememberLazyListState(
            initialFirstVisibleItemIndex = state.currentIndex.coerceIn(0, (state.queue.size - 1).coerceAtLeast(0))
        )
        ModalBottomSheet(
            onDismissRequest = { showQueueSheet = false },
            containerColor = MaterialTheme.colorScheme.background
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SacredIconBadge(
                        icon = Icons.AutoMirrored.Rounded.PlaylistPlay,
                        tone = BadgeTone.TEAL,
                        size = 42.dp,
                        iconSize = 22.dp
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "ဖွင့်ရန်စာရင်း",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        val sub = if (state.queue.isNotEmpty()) {
                            "စုစုပေါင်း ${state.queue.size} ပုဒ် · လက်ရှိ အပုဒ် ${(state.currentIndex + 1).coerceIn(1, state.queue.size)}"
                        } else {
                            "ဖွင့်ရန် တရားတော် မရှိသေးပါ"
                        }
                        Text(
                            text = sub,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = { showQueueSheet = false },
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceContainerLow)
                            .testTag("queue_sheet_close")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "ပိတ်ရန်",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                if (state.queue.isEmpty()) {
                    DhammaEmbossedCard(shapeRadius = 18.dp) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "ဖွင့်ရန်စာရင်း ထဲတွင် တရားတော် မရှိသေးပါ",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        state = queueListState,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 160.dp, max = 440.dp),
                        verticalArrangement = Arrangement.spacedBy(9.dp),
                        contentPadding = PaddingValues(bottom = 20.dp)
                    ) {
                        itemsIndexed(state.queue, key = { i, a -> "${a.id}_$i" }) { idx, audio ->
                            val active = idx == state.currentIndex
                            DhammaEmbossedCard(
                                shapeRadius = 16.dp,
                                highlighted = active,
                                onClick = {
                                    onSelectQueueIndex(idx)
                                    showQueueSheet = false
                                },
                                modifier = Modifier.testTag("queue_item_$idx")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 11.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(46.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .border(
                                                width = if (active) 1.4.dp else 1.dp,
                                                color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                                shape = RoundedCornerShape(12.dp)
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        DhammaCoverImage(
                                            categoryId = audio.categoryId,
                                            customUrl = audio.coverUrl,
                                            contentDescription = audio.title,
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.fillMaxSize()
                                        )
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopStart)
                                                .clip(RoundedCornerShape(bottomEnd = 8.dp))
                                                .background(
                                                    if (active) DeepTealPrimary.copy(alpha = 0.92f)
                                                    else Color(0xCC1A232A)
                                                )
                                                .padding(horizontal = 5.dp, vertical = 1.dp)
                                        ) {
                                            Text(
                                                text = String.format(java.util.Locale.US, "%02d", idx + 1),
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontSize = 9.sp,
                                                    fontWeight = FontWeight.Bold
                                                ),
                                                color = Color.White
                                            )
                                        }
                                    }

                                    Spacer(Modifier.width(11.dp))

                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = DhammaDisplayFormatter.formatAudioTitle(audio.title, audio.section, audio.categoryName),
                                                style = MaterialTheme.typography.titleSmall.copy(
                                                    fontWeight = if (active) FontWeight.Bold else FontWeight.SemiBold
                                                ),
                                                color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            if (active && state.isPlaying) {
                                                Spacer(Modifier.width(6.dp))
                                                EqualizerBars()
                                            }
                                        }
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.RecordVoiceOver,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.tertiary,
                                                modifier = Modifier.size(12.dp)
                                            )
                                            val meta = buildString {
                                                append(audio.teacherName)
                                                if (audio.durationSec > 0) append(" · ").append(formatTimeSec(audio.durationSec))
                                            }
                                            Text(
                                                text = meta,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            if (active) {
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = MaterialTheme.colorScheme.primaryContainer
                                                ) {
                                                    Text(
                                                        text = "ဖွင့်နေသည်",
                                                        style = MaterialTheme.typography.labelSmall.copy(
                                                            fontSize = 9.5.sp,
                                                            fontWeight = FontWeight.SemiBold
                                                        ),
                                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.5.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    IconButton(
                                        onClick = { onRemoveFromQueue(idx) },
                                        modifier = Modifier
                                            .size(44.dp)
                                            .testTag("queue_remove_$idx")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "ဖယ်ရှားရန်",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
            }
        }
    }
}

private data class SleepTimerOption(
    val mode: SleepMode,
    val icon: ImageVector,
    val tone: BadgeTone,
    val title: String,
    val subtitle: String
)

@Composable
private fun PlayerGlassOrbButton(
    icon: ImageVector,
    contentDescription: String,
    iconTint: Color,
    iconSize: Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val pressDp by animateFloatAsState(
        targetValue = if (pressed) 2f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "glassOrbPress"
    )
    Box(
        modifier = modifier
            .size(48.dp)
            .shadow(elevation = if (pressed) 2.dp else 6.dp, shape = CircleShape, clip = false)
            .clip(CircleShape)
            .background(ClayMidnightLip)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = 3.dp)
                .graphicsLayer { translationY = pressDp.dp.toPx() }
                .clip(CircleShape)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            ClayMidnightTop.copy(alpha = 0.90f),
                            ClayMidnightSurface.copy(alpha = 0.94f)
                        )
                    )
                )
                .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape)
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onClick
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = iconTint,
                modifier = Modifier.size(iconSize)
            )
        }
    }
}

@Composable
private fun PlayerSeek15OrbButton(
    isForward: Boolean,
    contentDescription: String,
    iconTint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val pressDp by animateFloatAsState(
        targetValue = if (pressed) 2f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "seek15OrbPress"
    )
    Box(
        modifier = modifier
            .size(48.dp)
            .shadow(elevation = if (pressed) 2.dp else 6.dp, shape = CircleShape, clip = false)
            .clip(CircleShape)
            .background(ClayMidnightLip)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = 3.dp)
                .graphicsLayer { translationY = pressDp.dp.toPx() }
                .clip(CircleShape)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            ClayMidnightTop.copy(alpha = 0.90f),
                            ClayMidnightSurface.copy(alpha = 0.94f)
                        )
                    )
                )
                .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape)
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onClick
                ),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = if (isForward) Icons.Rounded.FastForward else Icons.Rounded.FastRewind,
                    contentDescription = contentDescription,
                    tint = iconTint,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = if (isForward) "+15" else "-15",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        lineHeight = 10.sp,
                        fontFeatureSettings = "tnum"
                    ),
                    color = BannerCoolWhite,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun PlayerMiniActionTile(
    icon: ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val pressDp by animateFloatAsState(
        targetValue = if (pressed) 1.5f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "miniTilePress"
    )
    val lipColor = when {
        active && isDark -> DarkNavyPrimaryLip
        active -> PrimaryBaseShadow
        else -> ClayMidnightLip
    }
    val capGrad = when {
        active && isDark -> listOf(DarkNavyPrimaryTop, DarkNavyPrimaryBottom)
        active -> listOf(PrimaryCapHighlight, DeepTealPrimary)
        else -> listOf(ClayMidnightTop.copy(alpha = 0.88f), ClayMidnightSurface.copy(alpha = 0.94f))
    }

    Box(
        modifier = modifier
            .height(54.dp)
            .shadow(elevation = if (pressed) 2.dp else 5.dp, shape = RoundedCornerShape(14.dp), clip = false)
            .clip(RoundedCornerShape(14.dp))
            .background(lipColor),
        propagateMinConstraints = true
    ) {
        Column(
            modifier = Modifier
                .padding(bottom = 2.5.dp)
                .graphicsLayer { translationY = pressDp.dp.toPx() }
                .clip(RoundedCornerShape(13.dp))
                .background(Brush.verticalGradient(capGrad))
                .border(
                    1.dp,
                    if (active) {
                        if (isDark) WarmGoldAccent.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.40f)
                    } else {
                        Color.White.copy(alpha = 0.16f)
                    },
                    RoundedCornerShape(13.dp)
                )
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onClick
                )
                .padding(horizontal = 4.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = when {
                    active && isDark -> WarmGoldSoft
                    active -> Color.White
                    isDark -> WarmGoldAccent
                    else -> SageMintAccent
                },
                modifier = Modifier.size(19.dp)
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.sp,
                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                ),
                color = if (active) BannerCoolWhite else BannerMintSubtitle,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun PlayerPillButton(
    icon: ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val pressDp by animateFloatAsState(
        targetValue = if (pressed) 1.5f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "pillBtnPress"
    )
    val lipColor = when {
        active && isDark -> DarkNavyPrimaryLip
        active -> PrimaryBaseShadow
        else -> ClayMidnightLip
    }
    val capGrad = when {
        active && isDark -> listOf(DarkNavyPrimaryTop, DarkNavyPrimaryBottom)
        active -> listOf(PrimaryCapHighlight, DeepTealPrimary)
        else -> listOf(ClayMidnightTop.copy(alpha = 0.88f), ClayMidnightSurface.copy(alpha = 0.94f))
    }

    Box(
        modifier = modifier
            .height(48.dp)
            .shadow(elevation = if (pressed) 2.dp else 6.dp, shape = RoundedCornerShape(15.dp), clip = false)
            .clip(RoundedCornerShape(15.dp))
            .background(lipColor),
        propagateMinConstraints = true
    ) {
        Row(
            modifier = Modifier
                .padding(bottom = 3.dp)
                .graphicsLayer { translationY = pressDp.dp.toPx() }
                .clip(RoundedCornerShape(14.dp))
                .background(Brush.verticalGradient(capGrad))
                .border(
                    1.dp,
                    if (active) {
                        if (isDark) WarmGoldAccent.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.42f)
                    } else {
                        BannerCoolWhite.copy(alpha = 0.18f)
                    },
                    RoundedCornerShape(14.dp)
                )
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onClick
                )
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = when {
                    active && isDark -> WarmGoldSoft
                    active -> Color.White
                    isDark -> WarmGoldSoft
                    else -> PlayerMintHighlight
                },
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = BannerCoolWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
