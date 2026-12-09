package com.dhammaaudiopro.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.OfflinePin
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.dhammaaudiopro.R
import com.dhammaaudiopro.data.model.DhammaAudio
import com.dhammaaudiopro.data.model.DhammaCatalogConstants
import com.dhammaaudiopro.data.model.DownloadRecord
import com.dhammaaudiopro.data.model.RepeatMode
import com.dhammaaudiopro.data.model.SleepMode
import com.dhammaaudiopro.ui.theme.BannerCoolWhite
import com.dhammaaudiopro.ui.theme.BannerMintSubtitle
import com.dhammaaudiopro.ui.theme.EmeraldDone
import com.dhammaaudiopro.ui.theme.HeroBorderTeal
import com.dhammaaudiopro.ui.theme.PlayerDeepInk
import com.dhammaaudiopro.ui.theme.PlayerEmeraldThumb
import com.dhammaaudiopro.ui.theme.PlayerMintHighlight
import com.dhammaaudiopro.ui.theme.ScrimTealBottom
import com.dhammaaudiopro.ui.theme.ScrimTealMid
import com.dhammaaudiopro.ui.theme.ScrimTealTop
import com.dhammaaudiopro.viewmodel.PlayerUiState

@Composable
fun MiniAudioPlayerDock(
    state: PlayerUiState,
    onExpand: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val track = state.currentTrack ?: return
    val progress = if (state.durationSec > 0) {
        (state.positionSec.toFloat() / state.durationSec).coerceIn(0f, 1f)
    } else 0f

    Surface(
        onClick = onExpand,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .testTag("mini_player_dock"),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
        shadowElevation = 8.dp
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                DhammaCoverImage(
                    categoryId = track.categoryId,
                    customUrl = track.coverUrl,
                    contentDescription = track.title,
                    modifier = Modifier.size(44.dp),
                    shape = RoundedCornerShape(11.dp)
                )
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = track.title,
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (state.isOfflineSource) {
                            Spacer(Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.Rounded.OfflinePin,
                                contentDescription = "Offline",
                                tint = EmeraldDone,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                    Text(
                        text = if (state.errorMessage != null) {
                            "ဖွင့်၍ မရပါ — နှိပ်၍ ပြန်ကြိုးစားပါ"
                        } else {
                            "${track.teacherName} · ${formatTimeSec(state.positionSec)}"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (state.errorMessage != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = onTogglePlayPause,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("mini_player_play_pause")
                ) {
                    if (state.isBuffering) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (state.isPlaying) "ခေတ္တရပ်ရန်" else "ဖွင့်ရန်",
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
                IconButton(
                    onClick = onClose,
                    modifier = Modifier
                        .size(48.dp)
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
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.5.dp),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FullAudioPlayerOverlay(
    state: PlayerUiState,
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

    var showSpeedDialog by remember { mutableStateOf(false) }
    var showSleepDialog by remember { mutableStateOf(false) }
    var showQueueSheet by remember { mutableStateOf(false) }
    var customSleepText by remember { mutableStateOf("20") }

    var isScrubbing by remember { mutableStateOf(false) }
    var scrubValue by remember { mutableFloatStateOf(0f) }
    val displayPos = if (isScrubbing) scrubValue.toInt() else state.positionSec
    val sliderMax = state.durationSec.coerceAtLeast(1).toFloat()

    Box(modifier = Modifier.fillMaxSize()) {
        // Authentic Bagan Pagodas sunrise backdrop
        Image(
            painter = painterResource(R.drawable.bg_bagan_pagodas),
            contentDescription = "Bagan pagodas at sunrise",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            ScrimTealTop,
                            ScrimTealMid,
                            ScrimTealBottom
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 12.dp)
                .widthIn(max = 560.dp)
                .align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onCollapse,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("full_player_collapse")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "လျှော့ချရန်",
                        tint = BannerCoolWhite,
                        modifier = Modifier.size(30.dp)
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (state.isOfflineSource) "OFFLINE ဖွင့်နေသည်" else "ယခုဖွင့်နေသော တရားတော်",
                        style = MaterialTheme.typography.labelSmall,
                        color = PlayerMintHighlight
                    )
                    Text(
                        text = track.categoryName,
                        style = MaterialTheme.typography.labelMedium,
                        color = BannerMintSubtitle,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = { onShare(track) },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = "မျှဝေရန်",
                        tint = BannerCoolWhite,
                        modifier = Modifier.size(21.dp)
                    )
                }
            }

            Spacer(Modifier.height(20.dp))

            // Artwork
            Surface(
                shape = RoundedCornerShape(26.dp),
                border = BorderStroke(1.5.dp, HeroBorderTeal),
                shadowElevation = 20.dp,
                modifier = Modifier.size(248.dp)
            ) {
                DhammaCoverImage(
                    categoryId = track.categoryId,
                    customUrl = track.coverUrl,
                    contentDescription = track.title,
                    shape = RoundedCornerShape(26.dp),
                    modifier = Modifier.fillMaxSize()
                )
            }

            Spacer(Modifier.height(26.dp))

            // Track Title & Sayadaw
            Text(
                text = track.title,
                style = MaterialTheme.typography.titleLarge,
                color = BannerCoolWhite,
                textAlign = TextAlign.Center,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = track.teacherName,
                style = MaterialTheme.typography.bodyMedium,
                color = PlayerMintHighlight,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            // Error notice
            if (state.errorMessage != null) {
                Spacer(Modifier.height(12.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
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
                            Spacer(Modifier.width(2.dp))
                            Text("ပြန်ဖွင့်", color = PlayerMintHighlight, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }

            Spacer(Modifier.height(22.dp))

            // Scrubber
            Slider(
                value = displayPos.toFloat().coerceIn(0f, sliderMax),
                onValueChange = {
                    isScrubbing = true
                    scrubValue = it
                },
                onValueChangeFinished = {
                    onSeekTo(scrubValue.toInt())
                    isScrubbing = false
                },
                valueRange = 0f..sliderMax,
                colors = SliderDefaults.colors(
                    thumbColor = PlayerMintHighlight,
                    activeTrackColor = PlayerEmeraldThumb,
                    inactiveTrackColor = BannerCoolWhite.copy(alpha = 0.24f)
                ),
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(formatTimeSec(displayPos), style = MaterialTheme.typography.labelSmall, color = BannerMintSubtitle)
                Text(
                    text = if (state.durationSec > 0) formatTimeSec(state.durationSec) else "--:--",
                    style = MaterialTheme.typography.labelSmall,
                    color = BannerMintSubtitle
                )
            }

            Spacer(Modifier.height(14.dp))

            // Primary transport controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onPrev, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Rounded.SkipPrevious, contentDescription = "အရှေ့တစ်ပုဒ်", tint = BannerCoolWhite, modifier = Modifier.size(30.dp))
                }
                IconButton(onClick = { onSeekDelta(-10) }, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Rounded.Replay10, contentDescription = "၁၀ စက္ကန့် နောက်ပြန်", tint = BannerCoolWhite.copy(alpha = 0.9f), modifier = Modifier.size(28.dp))
                }
                Surface(
                    onClick = onTogglePlayPause,
                    shape = CircleShape,
                    color = PlayerEmeraldThumb,
                    modifier = Modifier
                        .size(68.dp)
                        .testTag("full_player_play_pause")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (state.isBuffering) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(28.dp),
                                strokeWidth = 3.dp,
                                color = PlayerDeepInk
                            )
                        } else {
                            Icon(
                                imageVector = if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (state.isPlaying) "ခေတ္တရပ်ရန်" else "ဖွင့်ရန်",
                                tint = PlayerDeepInk,
                                modifier = Modifier.size(36.dp)
                            )
                        }
                    }
                }
                IconButton(onClick = { onSeekDelta(10) }, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Rounded.Forward10, contentDescription = "၁၀ စက္ကန့် ရှေ့တိုး", tint = BannerCoolWhite.copy(alpha = 0.9f), modifier = Modifier.size(28.dp))
                }
                IconButton(onClick = onNext, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Rounded.SkipNext, contentDescription = "နောက်တစ်ပုဒ်", tint = BannerCoolWhite, modifier = Modifier.size(30.dp))
                }
            }

            Spacer(Modifier.height(22.dp))

            // Secondary actions row (Shuffle, Favorite, Download, Repeat)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onToggleShuffle, modifier = Modifier.size(48.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.Shuffle,
                        contentDescription = "Shuffle",
                        tint = if (state.shuffle) PlayerMintHighlight else BannerCoolWhite.copy(alpha = 0.62f),
                        modifier = Modifier.size(22.dp)
                    )
                }
                IconButton(onClick = { onToggleFavorite(track) }, modifier = Modifier.size(48.dp)) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = "အကြိုက်ဆုံး",
                        tint = if (isFavorite) PlayerMintHighlight else BannerCoolWhite.copy(alpha = 0.62f),
                        modifier = Modifier.size(22.dp)
                    )
                }
                IconButton(
                    onClick = {
                        when (downloadRecord?.status) {
                            "downloading" -> onCancelDownload(track.id)
                            "completed" -> Unit
                            else -> onDownload(track)
                        }
                    },
                    modifier = Modifier.size(48.dp)
                ) {
                    when (downloadRecord?.status) {
                        "completed" -> Icon(Icons.Rounded.Check, contentDescription = "Offline သိမ်းပြီး", tint = PlayerMintHighlight, modifier = Modifier.size(22.dp))
                        "downloading" -> Text("${downloadRecord.progress}%", style = MaterialTheme.typography.labelSmall, color = PlayerMintHighlight)
                        else -> Icon(Icons.Rounded.Download, contentDescription = "Offline Download", tint = BannerCoolWhite.copy(alpha = 0.62f), modifier = Modifier.size(22.dp))
                    }
                }
                IconButton(onClick = onCycleRepeat, modifier = Modifier.size(48.dp)) {
                    Icon(
                        imageVector = if (state.repeatMode == RepeatMode.ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                        contentDescription = "Repeat",
                        tint = if (state.repeatMode != RepeatMode.OFF) PlayerMintHighlight else BannerCoolWhite.copy(alpha = 0.62f),
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            // Utility pills: Speed, Sleep Timer, Queue
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PlayerPillButton(
                    icon = Icons.Rounded.Speed,
                    label = "${state.speed}x",
                    active = state.speed != 1.0f,
                    onClick = { showSpeedDialog = true },
                    modifier = Modifier.weight(1f)
                )
                val sleepLabel = when {
                    state.sleepMode == SleepMode.END_OF_TRACK -> "တစ်ပုဒ်အပြီး"
                    state.sleepRemainingSec != null -> formatTimeSec(state.sleepRemainingSec)
                    else -> "Sleep"
                }
                PlayerPillButton(
                    icon = Icons.Rounded.Bedtime,
                    label = sleepLabel,
                    active = state.sleepMode != SleepMode.OFF,
                    onClick = { showSleepDialog = true },
                    modifier = Modifier.weight(1f)
                )
                PlayerPillButton(
                    icon = Icons.AutoMirrored.Rounded.QueueMusic,
                    label = "Queue (${state.queue.size})",
                    active = false,
                    onClick = { showQueueSheet = true },
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(16.dp))
        }
    }

    // Speed picker dialog
    if (showSpeedDialog) {
        AlertDialog(
            onDismissRequest = { showSpeedDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("အသံဖွင့်နှုန်း (Speed)") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    DhammaCatalogConstants.PLAYBACK_SPEEDS.forEach { spd ->
                        val selected = state.speed == spd
                        Surface(
                            onClick = {
                                onSetSpeed(spd)
                                showSpeedDialog = false
                            },
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (spd == 1.0f) "1.0x (ပုံမှန်)" else "${spd}x",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                )
                                if (selected) Icon(Icons.Rounded.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showSpeedDialog = false }) { Text("ပိတ်ရန်") } }
        )
    }

    // Sleep timer dialog
    if (showSleepDialog) {
        AlertDialog(
            onDismissRequest = { showSleepDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("အိပ်ချိန်သတ်မှတ်ရန် (Sleep Timer)") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    val options = listOf(
                        SleepMode.OFF to "ပိတ်ထားရန် (Off)",
                        SleepMode.MIN_15 to "၁၅ မိနစ်",
                        SleepMode.MIN_30 to "၃၀ မိနစ်",
                        SleepMode.MIN_45 to "၄၅ မိနစ်",
                        SleepMode.MIN_60 to "၆၀ မိနစ် (၁ နာရီ)",
                        SleepMode.END_OF_TRACK to "ဤတရားတော် ပြီးဆုံးချိန်"
                    )
                    options.forEach { (mode, label) ->
                        val selected = state.sleepMode == mode
                        Surface(
                            onClick = {
                                onSetSleep(mode, 20)
                                showSleepDialog = false
                            },
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(label, style = MaterialTheme.typography.titleSmall)
                                if (selected) Icon(Icons.Rounded.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = customSleepText,
                            onValueChange = { customSleepText = it.filter { ch -> ch.isDigit() }.take(3) },
                            label = { Text("စိတ်ကြိုက် (မိနစ်)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                val min = customSleepText.toIntOrNull() ?: 20
                                onSetSleep(SleepMode.CUSTOM, min)
                                showSleepDialog = false
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                        ) { Text("သတ်မှတ်") }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showSleepDialog = false }) { Text("ပိတ်ရန်") } }
        )
    }

    // Queue bottom sheet
    if (showQueueSheet) {
        ModalBottomSheet(
            onDismissRequest = { showQueueSheet = false },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Text(
                    text = "ဖွင့်ရန်စာရင်း · Queue (${state.queue.size})",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(bottom = 12.dp)
                )
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(360.dp)
                ) {
                    itemsIndexed(state.queue, key = { i, a -> "${a.id}_$i" }) { idx, audio ->
                        val active = idx == state.currentIndex
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onSelectQueueIndex(idx)
                                    showQueueSheet = false
                                }
                                .padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${idx + 1}.",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.width(28.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = audio.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = audio.teacherName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                            if (active && state.isPlaying) {
                                EqualizerBars()
                                Spacer(Modifier.width(6.dp))
                            }
                            IconButton(onClick = { onRemoveFromQueue(idx) }) {
                                Icon(Icons.Rounded.Close, contentDescription = "ဖယ်ရှားရန်", modifier = Modifier.size(18.dp))
                            }
                        }
                        if (idx < state.queue.lastIndex) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun PlayerPillButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (active) PlayerEmeraldThumb.copy(alpha = 0.25f) else BannerCoolWhite.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, if (active) PlayerMintHighlight.copy(alpha = 0.65f) else BannerCoolWhite.copy(alpha = 0.20f)),
        modifier = modifier.height(42.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (active) PlayerMintHighlight else BannerCoolWhite,
                modifier = Modifier.size(15.dp)
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = if (active) PlayerMintHighlight else BannerCoolWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
