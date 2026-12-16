package com.dhammaaudiopro.ui.components

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.net.Uri
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.dhammaaudiopro.data.model.DhammaAudio
import com.dhammaaudiopro.data.model.DhammaDisplayFormatter
import com.dhammaaudiopro.data.model.DownloadRecord
import com.dhammaaudiopro.data.remote.DhammaWebsiteApi
import com.dhammaaudiopro.ui.theme.CardCoolWhite
import com.dhammaaudiopro.ui.theme.DeepTealPrimary
import com.dhammaaudiopro.ui.theme.EmeraldAccent
import com.dhammaaudiopro.ui.theme.PlayerMintHighlight
import com.dhammaaudiopro.ui.theme.WarmGoldAccent
import java.io.File
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

@OptIn(UnstableApi::class)
@Composable
fun VideoPlayerOverlay(
    item: DhammaAudio,
    initialPositionSec: Int,
    offlineFilePath: String?,
    downloadRecord: DownloadRecord?,
    isFavorite: Boolean,
    onSaveProgress: (positionSec: Int, durationSec: Int, completed: Boolean) -> Unit,
    onToggleFavorite: () -> Unit,
    onStartDownload: () -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    val activity = remember(context) { context.findActivity() }
    val latestSaveProgress by rememberUpdatedState(onSaveProgress)
    val latestOnClose by rememberUpdatedState(onClose)

    val verifiedLocalFile = remember(offlineFilePath) {
        offlineFilePath?.takeIf { it.isNotBlank() }?.let { File(it) }
            ?.takeIf { it.exists() && it.length() > 0L }
    }
    val isOffline = verifiedLocalFile != null

    var retryNonce by remember(item.id) { mutableIntStateOf(0) }
    var isFullscreen by remember(item.id) { mutableStateOf(false) }
    var controlsVisible by remember(item.id) { mutableStateOf(true) }
    var isPlaying by remember(item.id) { mutableStateOf(false) }
    var isBuffering by remember(item.id) { mutableStateOf(!isOffline) }
    var positionSec by remember(item.id) { mutableIntStateOf(initialPositionSec.coerceAtLeast(0)) }
    var durationSec by remember(item.id) { mutableIntStateOf(item.durationSec.coerceAtLeast(0)) }
    var volumeLevel by remember(item.id) { mutableFloatStateOf(1f) }
    var isMuted by remember(item.id) { mutableStateOf(false) }
    var isScrubbing by remember(item.id) { mutableStateOf(false) }
    var scrubPositionSec by remember(item.id) { mutableFloatStateOf(initialPositionSec.toFloat()) }
    var errorMessage by remember(item.id, retryNonce) { mutableStateOf<String?>(null) }

    val exoPlayer = remember(item.id, offlineFilePath, retryNonce) {
        ExoPlayer.Builder(context).build().apply {
            val mediaUri = if (verifiedLocalFile != null) {
                Uri.fromFile(verifiedLocalFile)
            } else {
                Uri.parse(DhammaWebsiteApi.normalizeAudioStreamUrl(item.audioUrl))
            }
            setMediaItem(MediaItem.fromUri(mediaUri))
            playWhenReady = true
            prepare()
        }
    }

    // Apply fullscreen system bar visibility and orientation cleanly
    DisposableEffect(isFullscreen, activity) {
        val window = activity?.window
        if (window != null) {
            val controller = WindowCompat.getInsetsController(window, view)
            controller.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            if (isFullscreen) {
                controller.hide(WindowInsetsCompat.Type.systemBars())
                activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            } else {
                controller.show(WindowInsetsCompat.Type.systemBars())
                activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            }
        }
        onDispose { }
    }

    // Guaranteed cleanup on overlay exit
    DisposableEffect(Unit) {
        onDispose {
            activity?.let { act ->
                act.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                val window = act.window
                if (window != null) {
                    WindowCompat.getInsetsController(window, view)
                        .show(WindowInsetsCompat.Type.systemBars())
                }
            }
        }
    }

    DisposableEffect(exoPlayer) {
        var didRestoreInitialSeek = false
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
                if (!playing) {
                    val cur = (exoPlayer.currentPosition / 1000L).toInt().coerceAtLeast(0)
                    val dur = if (exoPlayer.duration > 0L) (exoPlayer.duration / 1000L).toInt() else durationSec
                    if (cur > 2) {
                        latestSaveProgress(cur, dur, dur > 0 && cur >= dur - 8)
                    }
                }
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                when (playbackState) {
                    Player.STATE_BUFFERING -> isBuffering = true
                    Player.STATE_READY -> {
                        isBuffering = false
                        errorMessage = null
                        val durMs = exoPlayer.duration
                        if (durMs > 0L) {
                            durationSec = (durMs / 1000L).toInt()
                        }
                        if (!didRestoreInitialSeek && initialPositionSec > 2) {
                            didRestoreInitialSeek = true
                            val targetMs = initialPositionSec * 1000L
                            if (durMs <= 0L || targetMs < durMs - 3000L) {
                                exoPlayer.seekTo(targetMs)
                            }
                        }
                    }
                    Player.STATE_ENDED -> {
                        isBuffering = false
                        isPlaying = false
                        val dur = if (exoPlayer.duration > 0L) (exoPlayer.duration / 1000L).toInt() else durationSec
                        latestSaveProgress(dur, dur, true)
                    }
                    else -> isBuffering = false
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                isBuffering = false
                isPlaying = false
                errorMessage = when {
                    isOffline ->
                        "Offline ဗီဒီယိုဖိုင် ဖွင့်၍ မရပါ — ဖိုင်ပျက်စီးနေပါက ဖျက်ပြီး ထပ်မံ Download လုပ်ပါ"
                    error.errorCode == PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED ||
                        error.errorCode == PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT ->
                        "အင်တာနက်ချိတ်ဆက်မှု မအောင်မြင်ပါ — ကွန်ရက်စစ်ဆေးပြီး ပြန်ကြိုးစားပါ"
                    error.errorCode == PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS ||
                        error.errorCode == PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND ->
                        "ဗီဒီယိုဖိုင်လင့်ခ်ကို ဆာဗာတွင် မတွေ့ရှိပါ"
                    else ->
                        "ဗီဒီယို ဖွင့်၍ မရပါ — ကွန်ရက်စစ်ဆေးပြီး ပြန်ကြိုးစားပါ"
                }
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            val cur = (exoPlayer.currentPosition / 1000L).toInt().coerceAtLeast(0)
            val dur = if (exoPlayer.duration > 0L) (exoPlayer.duration / 1000L).toInt() else durationSec
            if (cur > 2) {
                latestSaveProgress(cur, dur, dur > 0 && cur >= dur - 8)
            }
            exoPlayer.removeListener(listener)
            exoPlayer.release()
        }
    }

    // Periodic UI position + progress persistence ticker
    LaunchedEffect(exoPlayer) {
        var lastSavedAtMs = 0L
        while (isActive) {
            delay(500L)
            val pos = (exoPlayer.currentPosition / 1000L).toInt().coerceAtLeast(0)
            val durMs = exoPlayer.duration
            val dur = if (durMs > 0L) (durMs / 1000L).toInt() else durationSec
            if (!isScrubbing) {
                positionSec = pos
            }
            if (dur > 0) {
                durationSec = dur
            }
            val now = System.currentTimeMillis()
            if (exoPlayer.isPlaying && pos > 2 && now - lastSavedAtMs >= 5_000L) {
                lastSavedAtMs = now
                latestSaveProgress(pos, dur, dur > 0 && pos >= dur - 8)
            }
        }
    }

    // Auto-hide controls while playing
    LaunchedEffect(controlsVisible, isPlaying) {
        if (controlsVisible && isPlaying) {
            delay(4_000L)
            controlsVisible = false
        }
    }

    BackHandler {
        if (isFullscreen) {
            isFullscreen = false
        } else {
            val cur = (exoPlayer.currentPosition / 1000L).toInt().coerceAtLeast(0)
            val dur = if (exoPlayer.duration > 0L) (exoPlayer.duration / 1000L).toInt() else durationSec
            if (cur > 2) {
                latestSaveProgress(cur, dur, dur > 0 && cur >= dur - 8)
            }
            latestOnClose()
        }
    }

    val displayTitle = remember(item.title, item.section, item.categoryName) {
        DhammaDisplayFormatter.formatAudioTitle(item.title, item.section, item.categoryName)
    }
    val displayTeacher = remember(item.teacherName) {
        DhammaDisplayFormatter.formatSayadawName(item.teacherName)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0A111A))
            .testTag("video_player_overlay")
    ) {
        // Native Media3 PlayerView surface
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    useController = false
                    resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                    layoutParams = FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    player = exoPlayer
                }
            },
            update = { pv ->
                if (pv.player !== exoPlayer) {
                    pv.player = exoPlayer
                }
            },
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {
                    controlsVisible = !controlsVisible
                }
        )

        // Buffering indicator
        if (isBuffering && errorMessage == null) {
            CircularProgressIndicator(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(48.dp)
                    .testTag("video_buffering_indicator"),
                color = PlayerMintHighlight,
                strokeWidth = 3.5.dp
            )
        }

        // Playback error panel
        if (errorMessage != null) {
            Surface(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(24.dp)
                    .testTag("video_error_card"),
                shape = RoundedCornerShape(22.dp),
                color = Color(0xEE132030)
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ErrorOutline,
                        contentDescription = null,
                        tint = WarmGoldAccent,
                        modifier = Modifier.size(38.dp)
                    )
                    Text(
                        text = errorMessage.orEmpty(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = CardCoolWhite
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = {
                                errorMessage = null
                                isBuffering = !isOffline
                                retryNonce += 1
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = DeepTealPrimary),
                            modifier = Modifier.testTag("video_retry_button")
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("ပြန်ကြိုးစားမည်")
                        }
                        Button(
                            onClick = { latestOnClose() },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF283A4E))
                        ) {
                            Text("ပိတ်မည်")
                        }
                    }
                }
            }
        }

        // Translucent Player HUD Controls
        AnimatedVisibility(
            visible = controlsVisible && errorMessage == null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                // Top Gradient Bar
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0xD80A111A), Color(0x700A111A), Color.Transparent)
                            )
                        )
                        .statusBarsPadding()
                        .padding(horizontal = 8.dp, vertical = 10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = {
                                if (isFullscreen) {
                                    isFullscreen = false
                                } else {
                                    latestOnClose()
                                }
                            },
                            modifier = Modifier.testTag("video_close_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "ပြန်ထွက်မည်",
                                tint = CardCoolWhite
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = displayTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = CardCoolWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = displayTeacher,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFFD5E6EB),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (isOffline) EmeraldAccent.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.16f)
                                ) {
                                    Text(
                                        text = if (isOffline) "Offline" else "ဗီဒီယို",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isOffline) PlayerMintHighlight else CardCoolWhite,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }

                        IconButton(
                            onClick = onToggleFavorite,
                            modifier = Modifier.testTag("video_favorite_button")
                        ) {
                            Icon(
                                imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                contentDescription = "နှစ်သက်ရာ",
                                tint = if (isFavorite) WarmGoldAccent else CardCoolWhite
                            )
                        }

                        IconButton(
                            onClick = onStartDownload,
                            modifier = Modifier.testTag("video_download_button")
                        ) {
                            val isSaved = isOffline || downloadRecord?.status == "completed"
                            val isDownloading = downloadRecord?.status == "downloading"
                            when {
                                isSaved -> Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = "Offline သိမ်းဆည်းပြီး",
                                    tint = PlayerMintHighlight
                                )
                                isDownloading -> Text(
                                    text = "${downloadRecord?.progress ?: 0}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PlayerMintHighlight
                                )
                                else -> Icon(
                                    imageVector = Icons.Rounded.Download,
                                    contentDescription = "Offline သိမ်းမည်",
                                    tint = CardCoolWhite
                                )
                            }
                        }

                        IconButton(
                            onClick = { isFullscreen = !isFullscreen },
                            modifier = Modifier.testTag("video_fullscreen_button")
                        ) {
                            Icon(
                                imageVector = if (isFullscreen) Icons.Rounded.FullscreenExit else Icons.Rounded.ScreenRotation,
                                contentDescription = "မျက်နှာပြင်အပြည့် / လှည့်မည်",
                                tint = CardCoolWhite
                            )
                        }
                    }
                }

                // Center Play / Pause / Skip +/- 10s
                Row(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(28.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color(0x880B1522),
                        modifier = Modifier
                            .size(54.dp)
                            .clickable {
                                val nextMs = (exoPlayer.currentPosition - 10_000L).coerceAtLeast(0L)
                                exoPlayer.seekTo(nextMs)
                                positionSec = (nextMs / 1000L).toInt()
                            }
                            .testTag("video_replay10_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Replay10,
                                contentDescription = "၁၀ စက္ကန့် နောက်ဆုတ်",
                                tint = CardCoolWhite,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = DeepTealPrimary.copy(alpha = 0.92f),
                        modifier = Modifier
                            .size(68.dp)
                            .clickable {
                                if (exoPlayer.isPlaying) {
                                    exoPlayer.pause()
                                } else {
                                    if (exoPlayer.playbackState == Player.STATE_ENDED) {
                                        exoPlayer.seekTo(0L)
                                    }
                                    exoPlayer.play()
                                }
                            }
                            .testTag("video_play_pause_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (isPlaying) "ခေတ္တရပ်မည်" else "ဖွင့်မည်",
                                tint = CardCoolWhite,
                                modifier = Modifier.size(38.dp)
                            )
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = Color(0x880B1522),
                        modifier = Modifier
                            .size(54.dp)
                            .clickable {
                                val maxMs = if (exoPlayer.duration > 0L) exoPlayer.duration else Long.MAX_VALUE
                                val nextMs = (exoPlayer.currentPosition + 10_000L).coerceAtMost(maxMs)
                                exoPlayer.seekTo(nextMs)
                                positionSec = (nextMs / 1000L).toInt()
                            }
                            .testTag("video_forward10_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Forward10,
                                contentDescription = "၁၀ စက္ကန့် ရှေ့တိုး",
                                tint = CardCoolWhite,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }
                }

                // Bottom Scrubbing & Volume Bar
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color(0x900A111A), Color(0xE00A111A))
                            )
                        )
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    val activePos = if (isScrubbing) scrubPositionSec.toInt() else positionSec
                    val maxSlider = durationSec.coerceAtLeast(1).toFloat()
                    Slider(
                        value = activePos.toFloat().coerceIn(0f, maxSlider),
                        onValueChange = { next ->
                            isScrubbing = true
                            scrubPositionSec = next
                        },
                        onValueChangeFinished = {
                            val target = scrubPositionSec.toInt().coerceAtLeast(0)
                            exoPlayer.seekTo(target * 1000L)
                            positionSec = target
                            isScrubbing = false
                        },
                        valueRange = 0f..maxSlider,
                        colors = SliderDefaults.colors(
                            thumbColor = PlayerMintHighlight,
                            activeTrackColor = PlayerMintHighlight,
                            inactiveTrackColor = Color.White.copy(alpha = 0.28f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("video_seek_slider")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${formatVideoDuration(activePos)} / ${formatVideoDuration(durationSec)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = CardCoolWhite
                        )

                        Spacer(Modifier.weight(1f))

                        IconButton(
                            onClick = {
                                isMuted = !isMuted
                                exoPlayer.volume = if (isMuted) 0f else volumeLevel
                            },
                            modifier = Modifier.testTag("video_mute_button")
                        ) {
                            Icon(
                                imageVector = if (isMuted || volumeLevel == 0f) {
                                    Icons.AutoMirrored.Rounded.VolumeOff
                                } else {
                                    Icons.AutoMirrored.Rounded.VolumeUp
                                },
                                contentDescription = "အသံအတိုးအကျယ်",
                                tint = CardCoolWhite
                            )
                        }

                        Slider(
                            value = if (isMuted) 0f else volumeLevel,
                            onValueChange = { v ->
                                isMuted = v <= 0.01f
                                volumeLevel = v.coerceIn(0f, 1f)
                                exoPlayer.volume = if (isMuted) 0f else volumeLevel
                            },
                            valueRange = 0f..1f,
                            colors = SliderDefaults.colors(
                                thumbColor = CardCoolWhite,
                                activeTrackColor = WarmGoldAccent,
                                inactiveTrackColor = Color.White.copy(alpha = 0.25f)
                            ),
                            modifier = Modifier
                                .width(108.dp)
                                .testTag("video_volume_slider")
                        )

                        IconButton(
                            onClick = { isFullscreen = !isFullscreen },
                            modifier = Modifier.testTag("video_bottom_fullscreen_button")
                        ) {
                            Icon(
                                imageVector = if (isFullscreen) Icons.Rounded.FullscreenExit else Icons.Rounded.Fullscreen,
                                contentDescription = if (isFullscreen) "မျက်နှာပြင်ပုံမှန်" else "မျက်နှာပြင်အပြည့်",
                                tint = CardCoolWhite
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun formatVideoDuration(totalSec: Int): String {
    if (totalSec <= 0) return "00:00"
    val h = totalSec / 3600
    val m = (totalSec % 3600) / 60
    val s = totalSec % 60
    return if (h > 0) {
        String.format("%d:%02d:%02d", h, m, s)
    } else {
        String.format("%02d:%02d", m, s)
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
