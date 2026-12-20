package com.dhammaaudiopro.ui.components

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.net.Uri
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AvTimer
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.BrightnessHigh
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.OfflinePin
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.dhammaaudiopro.data.model.DhammaAudio
import com.dhammaaudiopro.data.model.DhammaBookmark
import com.dhammaaudiopro.data.model.DhammaDisplayFormatter
import com.dhammaaudiopro.data.model.DownloadRecord
import com.dhammaaudiopro.data.remote.DhammaWebsiteApi
import com.dhammaaudiopro.ui.theme.BannerCoolWhite
import com.dhammaaudiopro.ui.theme.BannerMintSubtitle
import com.dhammaaudiopro.ui.theme.ClayMidnightLip
import com.dhammaaudiopro.ui.theme.ClayMidnightSurface
import com.dhammaaudiopro.ui.theme.ClayMidnightTop
import com.dhammaaudiopro.ui.theme.ClayPinkAccent
import com.dhammaaudiopro.ui.theme.DarkBackdropBottom
import com.dhammaaudiopro.ui.theme.DarkNavyBg
import com.dhammaaudiopro.ui.theme.DarkNavyPrimaryBottom
import com.dhammaaudiopro.ui.theme.DarkNavyPrimaryLip
import com.dhammaaudiopro.ui.theme.DarkNavyPrimaryTop
import com.dhammaaudiopro.ui.theme.DeepTealPrimary
import com.dhammaaudiopro.ui.theme.HeroBorderTeal
import com.dhammaaudiopro.ui.theme.PlayerDeepInk
import com.dhammaaudiopro.ui.theme.PlayerMintHighlight
import com.dhammaaudiopro.ui.theme.PrimaryBaseShadow
import com.dhammaaudiopro.ui.theme.PrimaryCapHighlight
import com.dhammaaudiopro.ui.theme.WarmGoldAccent
import com.dhammaaudiopro.ui.theme.WarmGoldShadow
import com.dhammaaudiopro.ui.theme.WarmGoldSoft
import java.io.File
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

private data class VideoTrackOption(
    val label: String,
    val group: Tracks.Group?,
    val trackIndex: Int,
    val selected: Boolean
)

@OptIn(UnstableApi::class)
@Composable
fun VideoPlayerOverlay(
    item: DhammaAudio,
    initialPositionSec: Int,
    offlineFilePath: String?,
    downloadRecord: DownloadRecord?,
    isFavorite: Boolean,
    bookmarks: List<DhammaBookmark> = emptyList(),
    onSaveProgress: (positionSec: Int, durationSec: Int, completed: Boolean) -> Unit,
    onToggleFavorite: () -> Unit,
    onStartDownload: () -> Unit,
    onPauseDownload: () -> Unit = {},
    onAddBookmark: (positionSec: Int, note: String) -> Unit = { _, _ -> },
    onDeleteBookmark: (String) -> Unit = {},
    onContinueInBackgroundAudio: (positionSec: Int) -> Unit = {},
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    val activity = remember(context) { context.findActivity() }
    val latestSaveProgress by rememberUpdatedState(onSaveProgress)
    val latestOnClose by rememberUpdatedState(onClose)

    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val accentHighlight = if (isDark) WarmGoldSoft else PlayerMintHighlight
    val accentBorder = if (isDark) WarmGoldAccent.copy(alpha = 0.45f) else HeroBorderTeal

    val verifiedLocalFile = remember(offlineFilePath) {
        offlineFilePath?.takeIf { it.isNotBlank() }?.let { File(it) }
            ?.takeIf { it.exists() && it.length() > 0L }
    }
    val isOffline = verifiedLocalFile != null

    var retryNonce by remember(item.id) { mutableIntStateOf(0) }
    var isFullscreen by remember(item.id) { mutableStateOf(false) }
    var controlsVisible by remember(item.id) { mutableStateOf(true) }
    var isControlsLocked by remember(item.id) { mutableStateOf(false) }
    var isPlaying by remember(item.id) { mutableStateOf(false) }
    var isBuffering by remember(item.id) { mutableStateOf(!isOffline) }
    var positionSec by remember(item.id) { mutableIntStateOf(initialPositionSec.coerceAtLeast(0)) }
    var durationSec by remember(item.id) { mutableIntStateOf(item.durationSec.coerceAtLeast(0)) }
    var playbackSpeed by remember(item.id) { mutableFloatStateOf(1.0f) }
    var volumeLevel by remember(item.id) { mutableFloatStateOf(1f) }
    var isMuted by remember(item.id) { mutableStateOf(false) }
    var brightnessFrac by remember(item.id) { mutableFloatStateOf(-1f) }
    var showBrightnessBadge by remember(item.id) { mutableStateOf(false) }
    var isScrubbing by remember(item.id) { mutableStateOf(false) }
    var scrubPositionSec by remember(item.id) { mutableFloatStateOf(initialPositionSec.toFloat()) }
    var errorMessage by remember(item.id, retryNonce) { mutableStateOf<String?>(null) }

    var showSpeedDialog by remember(item.id) { mutableStateOf(false) }
    var showTracksDialog by remember(item.id) { mutableStateOf(false) }
    var showBookmarksDialog by remember(item.id) { mutableStateOf(false) }
    var bookmarkNoteInput by remember { mutableStateOf("") }
    var tracksSnapshot by remember(item.id) { mutableStateOf(Tracks.EMPTY) }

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

    // Apply brightness adjustment to window while open
    LaunchedEffect(brightnessFrac, activity) {
        val window = activity?.window ?: return@LaunchedEffect
        if (brightnessFrac in 0.05f..1.0f) {
            val lp = window.attributes
            lp.screenBrightness = brightnessFrac
            window.attributes = lp
        }
    }

    LaunchedEffect(showBrightnessBadge) {
        if (showBrightnessBadge) {
            delay(1600L)
            showBrightnessBadge = false
        }
    }

    // Guard against endless buffering spinner on stalled streams
    LaunchedEffect(isBuffering, errorMessage, retryNonce) {
        if (isBuffering && errorMessage == null) {
            delay(20_000L)
            if (isBuffering && errorMessage == null && !exoPlayer.isPlaying) {
                isBuffering = false
                errorMessage = if (isOffline) {
                    "အော့ဖ်လိုင်း ဗီဒီယိုဖိုင် ဖွင့်ရန် ကြာမြင့်နေပါသည်။ ပြန်ကြိုးစားပါ။"
                } else {
                    "ဗီဒီယို ချိတ်ဆက်မှု ကြာမြင့်နေပါသည်။ ကွန်ရက်စစ်ဆေးပြီး ပြန်ကြိုးစားပါ။"
                }
            }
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
                    val lp = window.attributes
                    lp.screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
                    window.attributes = lp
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

            override fun onTracksChanged(tracks: Tracks) {
                tracksSnapshot = tracks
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
                        "အော့ဖ်လိုင်း ဗီဒီယိုဖိုင် ဖွင့်၍ မရပါ — ဖိုင်ပျက်စီးနေပါက ဖျက်ပြီး ပြန်လည် သိမ်းဆည်းပါ"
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
    LaunchedEffect(controlsVisible, isPlaying, isControlsLocked) {
        if (controlsVisible && isPlaying && !isControlsLocked) {
            delay(4_500L)
            controlsVisible = false
        }
    }

    BackHandler {
        if (isControlsLocked) {
            isControlsLocked = false
            controlsVisible = true
        } else if (isFullscreen) {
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
    val displayCategory = remember(item.categoryName) {
        DhammaDisplayFormatter.formatSectionName(item.categoryName)?.ifBlank { "ဗီဒီယိုတရားတော်" }
            ?: "ဗီဒီယိုတရားတော်"
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBackdropBottom)
            .testTag("video_player_overlay")
    ) {
        // Native Media3 PlayerView surface + left-half brightness drag gesture
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(isControlsLocked) {
                    if (isControlsLocked) return@pointerInput
                    detectVerticalDragGestures { change, dragAmount ->
                        if (change.position.x < size.width * 0.45f) {
                            change.consume()
                            val current = if (brightnessFrac < 0f) 0.55f else brightnessFrac
                            val next = (current - dragAmount / 600f).coerceIn(0.08f, 1.0f)
                            brightnessFrac = next
                            showBrightnessBadge = true
                        }
                    }
                }
        ) {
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
        }

        // Floating Brightness HUD Indicator (claymorphic glass pill)
        AnimatedVisibility(
            visible = showBrightnessBadge && brightnessFrac > 0f,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 74.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(99.dp),
                color = ClayMidnightSurface.copy(alpha = 0.90f),
                border = BorderStroke(1.dp, accentBorder),
                shadowElevation = 8.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.BrightnessHigh,
                        contentDescription = null,
                        tint = WarmGoldAccent,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "အလင်း ${(brightnessFrac * 100).roundToInt()}%",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = BannerCoolWhite
                    )
                }
            }
        }

        // Standalone buffering pill only when HUD controls are hidden
        if (isBuffering && errorMessage == null && !controlsVisible) {
            Surface(
                shape = CircleShape,
                color = ClayMidnightSurface.copy(alpha = 0.85f),
                border = BorderStroke(1.dp, accentBorder),
                shadowElevation = 10.dp,
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(64.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(
                        modifier = Modifier
                            .size(34.dp)
                            .testTag("video_buffering_indicator"),
                        color = accentHighlight,
                        strokeWidth = 3.dp
                    )
                }
            }
        }

        // Playback error panel styled to match MP3 Player claymorphic midnight surface
        if (errorMessage != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(24.dp)
                    .widthIn(max = 400.dp)
                    .shadow(elevation = 18.dp, shape = RoundedCornerShape(24.dp), clip = false)
                    .clip(RoundedCornerShape(24.dp))
                    .background(ClayMidnightLip)
                    .testTag("video_error_card")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 4.dp)
                        .clip(RoundedCornerShape(23.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    ClayMidnightTop.copy(alpha = 0.96f),
                                    ClayMidnightSurface.copy(alpha = 0.98f)
                                )
                            )
                        )
                        .border(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.50f), RoundedCornerShape(23.dp))
                        .padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.error.copy(alpha = 0.16f))
                            .border(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ErrorOutline,
                            contentDescription = null,
                            tint = WarmGoldAccent,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                    Text(
                        text = errorMessage.orEmpty(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = BannerCoolWhite,
                        textAlign = TextAlign.Center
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
                            Text("ပြန်ကြိုးစားမည်", color = BannerCoolWhite)
                        }
                        Button(
                            onClick = { latestOnClose() },
                            colors = ButtonDefaults.buttonColors(containerColor = ClayMidnightTop)
                        ) {
                            Text("ပိတ်မည်", color = BannerMintSubtitle)
                        }
                    }
                }
            }
        }

        // Screen Lock Floating Pill when controls are locked
        if (isControlsLocked && controlsVisible && errorMessage == null) {
            Surface(
                shape = RoundedCornerShape(99.dp),
                color = ClayMidnightSurface.copy(alpha = 0.92f),
                border = BorderStroke(1.dp, WarmGoldAccent.copy(alpha = 0.65f)),
                shadowElevation = 10.dp,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 26.dp)
                    .minimumInteractiveComponentSize()
                    .clickable {
                        isControlsLocked = false
                        controlsVisible = true
                    }
                    .testTag("video_unlock_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LockOpen,
                        contentDescription = "လော့ခ် ဖွင့်မည်",
                        tint = WarmGoldAccent,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "မျက်နှာပြင် လော့ခ်ဖွင့်ရန် နှိပ်ပါ",
                        style = MaterialTheme.typography.labelLarge,
                        color = BannerCoolWhite
                    )
                }
            }
        }

        // Translucent 3D Claymorphic Player HUD Controls (matching AudioPlayerSheet)
        AnimatedVisibility(
            visible = controlsVisible && !isControlsLocked && errorMessage == null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                // Top Header Bar with midnight-teal gradient scrim & 3D glass orbs
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    DarkBackdropBottom.copy(alpha = 0.92f),
                                    DarkNavyBg.copy(alpha = 0.56f),
                                    Color.Transparent
                                )
                            )
                        )
                        .statusBarsPadding()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        VideoGlassOrbButton(
                            icon = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "ပြန်ထွက်မည်",
                            iconTint = BannerCoolWhite,
                            iconSize = 22.dp,
                            onClick = {
                                if (isFullscreen) {
                                    isFullscreen = false
                                } else {
                                    latestOnClose()
                                }
                            },
                            modifier = Modifier.testTag("video_close_button")
                        )

                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            // Live/Offline badge + Category
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (isOffline || item.resolution.isNotBlank()) {
                                    Surface(
                                        shape = RoundedCornerShape(99.dp),
                                        color = ClayMidnightSurface.copy(alpha = 0.88f),
                                        border = BorderStroke(1.dp, accentBorder)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(6.dp)
                                                    .clip(CircleShape)
                                                    .background(accentHighlight)
                                            )
                                            Text(
                                                text = if (isOffline) "အော့ဖ်လိုင်း" else item.resolution,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.SemiBold
                                                ),
                                                color = BannerCoolWhite,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = displayCategory,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isDark) WarmGoldSoft.copy(alpha = 0.90f) else BannerMintSubtitle,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Text(
                                text = displayTitle,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    lineHeight = 20.sp
                                ),
                                color = BannerCoolWhite,
                                textAlign = TextAlign.Center,
                                maxLines = if (isFullscreen) 1 else 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            VideoGlassOrbButton(
                                icon = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                contentDescription = "နှစ်သက်ရာ",
                                iconTint = if (isFavorite) WarmGoldAccent else BannerCoolWhite,
                                iconSize = 20.dp,
                                active = isFavorite,
                                onClick = onToggleFavorite,
                                modifier = Modifier.testTag("video_favorite_button")
                            )

                            val isSaved = isOffline || downloadRecord?.status == "completed"
                            val isDownloading = downloadRecord?.status == "downloading"
                            VideoDownloadOrbButton(
                                isSaved = isSaved,
                                isDownloading = isDownloading,
                                progress = downloadRecord?.progress ?: 0,
                                accentHighlight = accentHighlight,
                                onClick = {
                                    when (downloadRecord?.status) {
                                        "downloading" -> onPauseDownload()
                                        "completed" -> Unit
                                        else -> onStartDownload()
                                    }
                                },
                                modifier = Modifier.testTag("video_download_button")
                            )
                        }
                    }

                    // Sayadaw Name Pill matching AudioPlayerSheet
                    if (displayTeacher.isNotBlank()) {
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            Surface(
                                shape = RoundedCornerShape(99.dp),
                                color = ClayMidnightSurface.copy(alpha = 0.85f),
                                border = BorderStroke(1.dp, accentBorder)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.RecordVoiceOver,
                                        contentDescription = null,
                                        tint = accentHighlight,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = displayTeacher,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        color = accentHighlight,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                // Center Play / Pause / Skip +/- 10s (3D tactile glass orbs matching AudioPlayerSheet)
                Row(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(26.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    VideoSeek10OrbButton(
                        isForward = false,
                        contentDescription = "၁၀ စက္ကန့် နောက်ဆုတ်",
                        iconTint = accentHighlight,
                        onClick = {
                            val nextMs = (exoPlayer.currentPosition - 10_000L).coerceAtLeast(0L)
                            exoPlayer.seekTo(nextMs)
                            positionSec = (nextMs / 1000L).toInt()
                        },
                        modifier = Modifier.testTag("video_replay10_button")
                    )

                    VideoPlayPauseOrbButton(
                        isPlaying = isPlaying,
                        isBuffering = isBuffering,
                        isDark = isDark,
                        onClick = {
                            if (exoPlayer.isPlaying) {
                                exoPlayer.pause()
                            } else {
                                if (exoPlayer.playbackState == Player.STATE_ENDED) {
                                    exoPlayer.seekTo(0L)
                                }
                                exoPlayer.play()
                            }
                        },
                        modifier = Modifier.testTag("video_play_pause_button")
                    )

                    VideoSeek10OrbButton(
                        isForward = true,
                        contentDescription = "၁၀ စက္ကန့် ရှေ့တိုး",
                        iconTint = accentHighlight,
                        onClick = {
                            val maxMs = if (exoPlayer.duration > 0L) exoPlayer.duration else Long.MAX_VALUE
                            val nextMs = (exoPlayer.currentPosition + 10_000L).coerceAtMost(maxMs)
                            exoPlayer.seekTo(nextMs)
                            positionSec = (nextMs / 1000L).toInt()
                        },
                        modifier = Modifier.testTag("video_forward10_button")
                    )
                }

                // Bottom HUD Panel: Luminous Scrubber, Tabular Timestamps, 3D Claymorphic Pills & Responsive Controls
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.Transparent,
                                    DarkNavyBg.copy(alpha = 0.72f),
                                    DarkBackdropBottom.copy(alpha = 0.94f)
                                )
                            )
                        )
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val activePos = if (isScrubbing) scrubPositionSec.toInt() else positionSec
                    val hasDuration = durationSec > 0
                    val maxSlider = durationSec.coerceAtLeast(1).toFloat()
                    val remaining = if (hasDuration) (durationSec - activePos).coerceAtLeast(0) else 0
                    val trackFraction = if (hasDuration) (activePos.toFloat() / maxSlider).coerceIn(0f, 1f) else 0f

                    // Luminous gradient scrubber matching AudioPlayerSheet
                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(32.dp)
                            .pointerInput(hasDuration, maxSlider) {
                                if (!hasDuration) return@pointerInput
                                detectTapGestures { offset ->
                                    val widthPx = size.width.toFloat().coerceAtLeast(1f)
                                    val frac = (offset.x / widthPx).coerceIn(0f, 1f)
                                    val targetSec = (frac * maxSlider).toInt().coerceAtLeast(0)
                                    scrubPositionSec = targetSec.toFloat()
                                    positionSec = targetSec
                                    isScrubbing = false
                                    exoPlayer.seekTo(targetSec * 1000L)
                                }
                            }
                            .pointerInput(hasDuration, maxSlider) {
                                if (!hasDuration) return@pointerInput
                                detectHorizontalDragGestures(
                                    onDragStart = { offset ->
                                        isScrubbing = true
                                        val widthPx = size.width.toFloat().coerceAtLeast(1f)
                                        val frac = (offset.x / widthPx).coerceIn(0f, 1f)
                                        scrubPositionSec = frac * maxSlider
                                    },
                                    onHorizontalDrag = { change, _ ->
                                        change.consume()
                                        val widthPx = size.width.toFloat().coerceAtLeast(1f)
                                        val frac = (change.position.x / widthPx).coerceIn(0f, 1f)
                                        scrubPositionSec = frac * maxSlider
                                    },
                                    onDragEnd = {
                                        val target = scrubPositionSec.toInt().coerceAtLeast(0)
                                        exoPlayer.seekTo(target * 1000L)
                                        positionSec = target
                                        isScrubbing = false
                                    },
                                    onDragCancel = {
                                        isScrubbing = false
                                    }
                                )
                            }
                            .testTag("video_seek_slider"),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        val trackWidth = maxWidth
                        val activeWidth = (trackWidth * trackFraction).coerceIn(0.dp, trackWidth)
                        val thumbHaloSize = if (isScrubbing) 28.dp else 24.dp
                        val thumbCoreSize = if (isScrubbing) 16.dp else 14.dp
                        val thumbOffsetX = (activeWidth - (thumbHaloSize / 2f))
                            .coerceIn(0.dp, (trackWidth - thumbHaloSize).coerceAtLeast(0.dp))

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.5.dp)
                                .clip(RoundedCornerShape(99.dp))
                                .background(BannerCoolWhite.copy(alpha = 0.24f))
                        )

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
                                                    DarkNavyPrimaryTop.copy(alpha = 0.44f),
                                                    WarmGoldAccent.copy(alpha = 0.48f)
                                                )
                                            } else {
                                                listOf(
                                                    DeepTealPrimary.copy(alpha = 0.36f),
                                                    ClayPinkAccent.copy(alpha = 0.44f)
                                                )
                                            }
                                        )
                                    )
                            )

                            Box(
                                modifier = Modifier
                                    .width(activeWidth)
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(99.dp))
                                    .background(
                                        Brush.horizontalGradient(
                                            if (isDark) {
                                                listOf(DeepTealPrimary, WarmGoldAccent, WarmGoldSoft)
                                            } else {
                                                listOf(DeepTealPrimary, ClayPinkAccent, PlayerMintHighlight)
                                            }
                                        )
                                    )
                            )
                        }

                        Box(
                            modifier = Modifier
                                .graphicsLayer { translationX = thumbOffsetX.toPx() }
                                .size(thumbHaloSize)
                                .clip(CircleShape)
                                .background(
                                    accentHighlight.copy(
                                        alpha = if (isScrubbing || isPlaying) 0.34f else 0.22f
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

                    // Elapsed / Remaining / Total tabular timestamps matching AudioPlayerSheet
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = formatVideoDuration(activePos),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = BannerCoolWhite,
                            maxLines = 1,
                            softWrap = false
                        )
                        if (hasDuration) {
                            Text(
                                text = "-${formatVideoDuration(remaining)}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = BannerMintSubtitle.copy(alpha = 0.78f),
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                        Text(
                            text = if (hasDuration) formatVideoDuration(durationSec) else "--:--",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = if (hasDuration) accentHighlight else BannerMintSubtitle,
                            maxLines = 1,
                            softWrap = false
                        )
                    }

                    // Single-purpose 3D tactile action tiles (one button per feature, matching AudioPlayerSheet)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        VideoMiniActionTile(
                            icon = Icons.Rounded.Tune,
                            label = "အရည်အသွေး",
                            active = false,
                            isDark = isDark,
                            onClick = { showTracksDialog = true },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("video_quality_tracks_button")
                        )

                        VideoMiniActionTile(
                            icon = Icons.Rounded.Bookmarks,
                            label = if (bookmarks.isNotEmpty()) "မှတ်သား (${bookmarks.size})" else "မှတ်သား",
                            active = bookmarks.isNotEmpty(),
                            isDark = isDark,
                            onClick = { showBookmarksDialog = true },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("video_bookmarks_button")
                        )

                        VideoMiniActionTile(
                            icon = Icons.Rounded.Headphones,
                            label = "နောက်ခံအသံ",
                            active = false,
                            isDark = isDark,
                            onClick = {
                                val cur = (exoPlayer.currentPosition / 1000L).toInt().coerceAtLeast(0)
                                val dur = if (exoPlayer.duration > 0L) (exoPlayer.duration / 1000L).toInt() else durationSec
                                if (cur > 2) latestSaveProgress(cur, dur, false)
                                onContinueInBackgroundAudio(cur)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("video_background_audio_button")
                        )

                        VideoMiniActionTile(
                            icon = Icons.Rounded.Lock,
                            label = "လော့ခ်",
                            active = false,
                            isDark = isDark,
                            onClick = { isControlsLocked = true },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("video_lock_button")
                        )
                    }

                    // Bottom utility row: ONE Speed button, ONE Volume/Mute control, ONE Fullscreen button
                    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                        val showVolumeSlider = maxWidth >= 400.dp
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            VideoClayPillButton(
                                icon = Icons.Rounded.AvTimer,
                                iconTint = accentHighlight,
                                label = if (abs(playbackSpeed - 1.0f) < 0.05f) "1.0x" else "${playbackSpeed}x",
                                active = abs(playbackSpeed - 1.0f) >= 0.05f,
                                isDark = isDark,
                                onClick = { showSpeedDialog = true },
                                modifier = Modifier.testTag("video_speed_button")
                            )

                            Spacer(Modifier.weight(1f))

                            VideoGlassOrbButton(
                                icon = if (isMuted || volumeLevel == 0f) {
                                    Icons.AutoMirrored.Rounded.VolumeOff
                                } else {
                                    Icons.AutoMirrored.Rounded.VolumeUp
                                },
                                contentDescription = "အသံအတိုးအကျယ်",
                                iconTint = if (isMuted) WarmGoldAccent else BannerCoolWhite,
                                iconSize = 20.dp,
                                onClick = {
                                    isMuted = !isMuted
                                    exoPlayer.volume = if (isMuted) 0f else volumeLevel
                                },
                                modifier = Modifier.testTag("video_mute_button")
                            )

                            if (showVolumeSlider) {
                                Slider(
                                    value = if (isMuted) 0f else volumeLevel,
                                    onValueChange = { v ->
                                        isMuted = v <= 0.01f
                                        volumeLevel = v.coerceIn(0f, 1f)
                                        exoPlayer.volume = if (isMuted) 0f else volumeLevel
                                    },
                                    valueRange = 0f..1f,
                                    colors = SliderDefaults.colors(
                                        thumbColor = Color.White,
                                        activeTrackColor = accentHighlight,
                                        inactiveTrackColor = BannerCoolWhite.copy(alpha = 0.25f)
                                    ),
                                    modifier = Modifier
                                        .width(96.dp)
                                        .testTag("video_volume_slider")
                                )
                            }

                            VideoClayPillButton(
                                icon = if (isFullscreen) Icons.Rounded.FullscreenExit else Icons.Rounded.Fullscreen,
                                iconTint = accentHighlight,
                                label = if (isFullscreen) "ပုံမှန်" else "အပြည့်",
                                active = isFullscreen,
                                isDark = isDark,
                                onClick = { isFullscreen = !isFullscreen },
                                modifier = Modifier.testTag("video_fullscreen_button")
                            )
                        }
                    }
                }
            }
        }
    }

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
                    Text("ဖွင့်နှုန်း (${playbackSpeed}x)", style = MaterialTheme.typography.titleMedium)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f).chunked(3).forEach { rowSpeeds ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowSpeeds.forEach { spd ->
                                val selected = abs(playbackSpeed - spd) < 0.05f
                                Surface(
                                    onClick = {
                                        playbackSpeed = spd
                                        exoPlayer.setPlaybackSpeed(spd)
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
                                        .heightIn(min = 48.dp)
                                        .testTag("video_speed_${spd}")
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(vertical = 10.dp)
                                    ) {
                                        Text(
                                            text = "${spd}x",
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontWeight = FontWeight.Bold,
                                                fontFeatureSettings = "tnum"
                                            ),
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

    if (showTracksDialog) {
        val videoOptions = remember(tracksSnapshot) {
            buildList {
                add(VideoTrackOption("အလိုအလျောက်", null, -1, false))
                tracksSnapshot.groups
                    .filter { it.type == C.TRACK_TYPE_VIDEO }
                    .forEach { group ->
                        for (i in 0 until group.length) {
                            val fmt = group.getTrackFormat(i)
                            val label = if (fmt.height > 0) "${fmt.height}p (${fmt.width}x${fmt.height})" else "Track ${i + 1}"
                            add(VideoTrackOption(label, group, i, group.isTrackSelected(i)))
                        }
                    }
            }
        }
        val textOptions = remember(tracksSnapshot) {
            buildList {
                tracksSnapshot.groups
                    .filter { it.type == C.TRACK_TYPE_TEXT }
                    .forEach { group ->
                        for (i in 0 until group.length) {
                            val fmt = group.getTrackFormat(i)
                            val label = fmt.label ?: fmt.language ?: "စာတန်းထိုး ${i + 1}"
                            add(VideoTrackOption(label, group, i, group.isTrackSelected(i)))
                        }
                    }
            }
        }
        AlertDialog(
            onDismissRequest = { showTracksDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SacredIconBadge(
                        icon = Icons.Rounded.Tune,
                        tone = BadgeTone.TEAL,
                        size = 34.dp,
                        iconSize = 18.dp
                    )
                    Text("ဗီဒီယို အရည်အသွေးနှင့် စာတန်းထိုး", style = MaterialTheme.typography.titleMedium)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "အရည်အသွေး",
                        style = MaterialTheme.typography.labelLarge,
                        color = DeepTealPrimary
                    )
                    videoOptions.forEach { opt ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .clickable {
                                    val builder = exoPlayer.trackSelectionParameters.buildUpon()
                                    if (opt.group == null) {
                                        builder.clearOverridesOfType(C.TRACK_TYPE_VIDEO)
                                    } else {
                                        builder.setOverrideForType(
                                            TrackSelectionOverride(opt.group.mediaTrackGroup, opt.trackIndex)
                                        )
                                    }
                                    exoPlayer.trackSelectionParameters = builder.build()
                                    showTracksDialog = false
                                }
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(opt.label, style = MaterialTheme.typography.bodyMedium)
                            if (opt.selected) {
                                Icon(Icons.Rounded.Check, contentDescription = null, tint = DeepTealPrimary)
                            }
                        }
                    }
                    if (textOptions.isNotEmpty()) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "စာတန်းထိုး",
                            style = MaterialTheme.typography.labelLarge,
                            color = DeepTealPrimary
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .clickable {
                                    exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                                        .buildUpon()
                                        .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                                        .build()
                                    showTracksDialog = false
                                }
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("စာတန်းထိုး ပိတ်မည်", style = MaterialTheme.typography.bodyMedium)
                        }
                        textOptions.forEach { opt ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .clickable {
                                        opt.group?.let { grp ->
                                            exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                                                .buildUpon()
                                                .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                                                .setOverrideForType(
                                                    TrackSelectionOverride(grp.mediaTrackGroup, opt.trackIndex)
                                                )
                                                .build()
                                        }
                                        showTracksDialog = false
                                    }
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(opt.label, style = MaterialTheme.typography.bodyMedium)
                                if (opt.selected) {
                                    Icon(Icons.Rounded.Check, contentDescription = null, tint = DeepTealPrimary)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showTracksDialog = false }) {
                    Text("ပိတ်မည်")
                }
            }
        )
    }

    if (showBookmarksDialog) {
        val currentSec = (exoPlayer.currentPosition / 1000L).toInt().coerceAtLeast(0)
        AlertDialog(
            onDismissRequest = { showBookmarksDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SacredIconBadge(
                        icon = Icons.Rounded.Bookmarks,
                        tone = BadgeTone.EMERALD,
                        size = 34.dp,
                        iconSize = 18.dp
                    )
                    Text("ဗီဒီယို မှတ်သားချက်များ (${bookmarks.size})", style = MaterialTheme.typography.titleMedium)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = bookmarkNoteInput,
                        onValueChange = { bookmarkNoteInput = it },
                        label = { Text("မှတ်ချက် (မထည့်လည်းရပါသည်)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("video_bookmark_note_input")
                    )
                    Button(
                        onClick = {
                            onAddBookmark(currentSec, bookmarkNoteInput.trim())
                            bookmarkNoteInput = ""
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = DeepTealPrimary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("video_save_bookmark_button")
                    ) {
                        Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("လက်ရှိအချိန် (${formatVideoDuration(currentSec)}) မှတ်သားမည်")
                    }
                    if (bookmarks.isEmpty()) {
                        Text(
                            text = "သိမ်းဆည်းထားသော မှတ်သားချက် မရှိသေးပါ",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 240.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            items(bookmarks, key = { it.id }) { bm ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            exoPlayer.seekTo(bm.positionSec * 1000L)
                                            positionSec = bm.positionSec
                                            showBookmarksDialog = false
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = formatVideoDuration(bm.positionSec),
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = DeepTealPrimary
                                            )
                                            if (bm.note.isNotBlank()) {
                                                Text(
                                                    text = bm.note,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                        IconButton(onClick = { onDeleteBookmark(bm.id) }) {
                                            Icon(
                                                imageVector = Icons.Rounded.Delete,
                                                contentDescription = "မှတ်သားချက် ဖျက်မည်",
                                                tint = MaterialTheme.colorScheme.error
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showBookmarksDialog = false }) {
                    Text("ပြီးပြီ")
                }
            }
        )
    }
}

@Composable
private fun VideoGlassOrbButton(
    icon: ImageVector,
    contentDescription: String,
    iconTint: Color,
    iconSize: Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    active: Boolean = false
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val pressDp by animateFloatAsState(
        targetValue = if (pressed) 2f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "videoGlassOrbPress"
    )
    val lip = if (active) PrimaryBaseShadow else ClayMidnightLip
    val capGrad = if (active) {
        listOf(PrimaryCapHighlight.copy(alpha = 0.85f), DeepTealPrimary.copy(alpha = 0.92f))
    } else {
        listOf(ClayMidnightTop.copy(alpha = 0.90f), ClayMidnightSurface.copy(alpha = 0.94f))
    }
    Box(
        modifier = modifier
            .size(48.dp)
            .shadow(elevation = if (pressed) 2.dp else 6.dp, shape = CircleShape, clip = false)
            .clip(CircleShape)
            .background(lip)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = 3.dp)
                .graphicsLayer { translationY = pressDp.dp.toPx() }
                .clip(CircleShape)
                .background(Brush.verticalGradient(capGrad))
                .border(1.dp, Color.White.copy(alpha = if (active) 0.42f else 0.25f), CircleShape)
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
private fun VideoDownloadOrbButton(
    isSaved: Boolean,
    isDownloading: Boolean,
    progress: Int,
    accentHighlight: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val pressDp by animateFloatAsState(
        targetValue = if (pressed) 2f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "videoDownloadOrbPress"
    )
    val lip = if (isSaved || isDownloading) PrimaryBaseShadow else ClayMidnightLip
    val capGrad = if (isSaved || isDownloading) {
        listOf(ClayMidnightTop.copy(alpha = 0.92f), DeepTealPrimary.copy(alpha = 0.72f))
    } else {
        listOf(ClayMidnightTop.copy(alpha = 0.90f), ClayMidnightSurface.copy(alpha = 0.94f))
    }
    Box(
        modifier = modifier
            .size(48.dp)
            .shadow(elevation = if (pressed) 2.dp else 6.dp, shape = CircleShape, clip = false)
            .clip(CircleShape)
            .background(lip)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = 3.dp)
                .graphicsLayer { translationY = pressDp.dp.toPx() }
                .clip(CircleShape)
                .background(Brush.verticalGradient(capGrad))
                .border(1.dp, if (isSaved || isDownloading) accentHighlight.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.25f), CircleShape)
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onClick
                ),
            contentAlignment = Alignment.Center
        ) {
            when {
                isSaved -> Icon(
                    imageVector = Icons.Rounded.OfflinePin,
                    contentDescription = "အော့ဖ်လိုင်း သိမ်းဆည်းပြီး",
                    tint = accentHighlight,
                    modifier = Modifier.size(21.dp)
                )
                isDownloading -> Text(
                    text = "$progress%",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = accentHighlight,
                    maxLines = 1
                )
                else -> Icon(
                    imageVector = Icons.Rounded.Download,
                    contentDescription = "အော့ဖ်လိုင်း သိမ်းမည်",
                    tint = BannerCoolWhite,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun VideoSeek10OrbButton(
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
        label = "videoSeek10OrbPress"
    )
    Box(
        modifier = modifier
            .size(52.dp)
            .shadow(elevation = if (pressed) 2.dp else 8.dp, shape = CircleShape, clip = false)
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
                .border(1.dp, Color.White.copy(alpha = 0.26f), CircleShape)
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
                    modifier = Modifier.size(19.dp)
                )
                Text(
                    text = if (isForward) "+10" else "-10",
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
private fun VideoPlayPauseOrbButton(
    isPlaying: Boolean,
    isBuffering: Boolean,
    isDark: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val orbInteraction = remember { MutableInteractionSource() }
    val orbPressed by orbInteraction.collectIsPressedAsState()
    val orbOffset by animateFloatAsState(
        targetValue = if (orbPressed) 2f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "videoPlayOrb"
    )
    val mainOrbLip = if (isDark) WarmGoldShadow else PrimaryBaseShadow
    val mainOrbGrad = if (isDark) {
        listOf(WarmGoldSoft, WarmGoldAccent)
    } else {
        listOf(PrimaryCapHighlight, DeepTealPrimary)
    }
    val mainOrbIconTint = if (isDark) DarkNavyBg else PlayerDeepInk

    Box(
        modifier = modifier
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
                    onClick = onClick
                ),
            contentAlignment = Alignment.Center
        ) {
            if (isBuffering) {
                CircularProgressIndicator(
                    modifier = Modifier
                        .size(28.dp)
                        .testTag("video_buffering_indicator"),
                    strokeWidth = 3.dp,
                    color = mainOrbIconTint
                )
            } else {
                Icon(
                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (isPlaying) "ခေတ္တရပ်မည်" else "ဖွင့်မည်",
                    tint = mainOrbIconTint,
                    modifier = Modifier.size(38.dp)
                )
            }
        }
    }
}

@Composable
private fun VideoClayPillButton(
    label: String,
    active: Boolean,
    isDark: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    iconTint: Color = BannerCoolWhite
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val pressDp by animateFloatAsState(
        targetValue = if (pressed) 1.5f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "videoPillPress"
    )
    val lipColor = when {
        active && isDark -> DarkNavyPrimaryLip
        active -> PrimaryBaseShadow
        else -> ClayMidnightLip
    }
    val capGrad = when {
        active && isDark -> listOf(DarkNavyPrimaryTop, DarkNavyPrimaryBottom)
        active -> listOf(PrimaryCapHighlight.copy(alpha = 0.90f), DeepTealPrimary)
        else -> listOf(ClayMidnightTop.copy(alpha = 0.88f), ClayMidnightSurface.copy(alpha = 0.94f))
    }

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .height(40.dp)
            .shadow(elevation = if (pressed) 2.dp else 5.dp, shape = RoundedCornerShape(13.dp), clip = false)
            .clip(RoundedCornerShape(13.dp))
            .background(lipColor)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .padding(bottom = 2.5.dp)
                .graphicsLayer { translationY = pressDp.dp.toPx() }
                .height(37.5.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Brush.verticalGradient(capGrad))
                .border(
                    1.dp,
                    if (active) {
                        if (isDark) WarmGoldAccent.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.42f)
                    } else {
                        BannerCoolWhite.copy(alpha = 0.18f)
                    },
                    RoundedCornerShape(12.dp)
                )
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (active && isDark) WarmGoldSoft else if (active) Color.White else iconTint,
                    modifier = Modifier.size(15.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = if (active) FontWeight.Bold else FontWeight.SemiBold,
                    fontFeatureSettings = "tnum"
                ),
                color = BannerCoolWhite,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
private fun VideoMiniActionTile(
    icon: ImageVector,
    label: String,
    active: Boolean,
    isDark: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val pressDp by animateFloatAsState(
        targetValue = if (pressed) 1.5f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "videoMiniTilePress"
    )
    val lipColor = when {
        active && isDark -> DarkNavyPrimaryLip
        active -> PrimaryBaseShadow
        else -> ClayMidnightLip
    }
    val capGrad = when {
        active && isDark -> listOf(DarkNavyPrimaryTop, DarkNavyPrimaryBottom)
        active -> listOf(PrimaryCapHighlight.copy(alpha = 0.90f), DeepTealPrimary)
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
                    else -> PlayerMintHighlight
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
