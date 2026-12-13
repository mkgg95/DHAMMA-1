package com.dhammaaudiopro.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Rect
import android.net.Uri
import android.os.Build
import androidx.annotation.OptIn
import androidx.core.app.NotificationCompat
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.ForwardingPlayer
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.common.util.BitmapLoader
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.CacheBitmapLoader
import androidx.media3.session.CommandButton
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaNotification
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.dhammaaudio.kmpzqx.R
import com.dhammaaudiopro.LowRamProfile
import com.dhammaaudiopro.MainActivity
import com.google.common.collect.ImmutableList
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture

/**
 * Foreground Audio Playback Service using Android Media3 ExoPlayer & MediaSession.
 * Handles background playback when screen is locked or app is in background, Audio Focus (calls/interruptions),
 * headphone/Bluetooth unplug pauses, rich Notification Panel & Lock Screen controls with official DHAMMA AUDIO branding.
 */
class DhammaPlaybackService : MediaSessionService() {

    companion object {
        const val CHANNEL_ID = "dhamma_audio_playback"
        const val NOTIFICATION_ID = 1001
        const val EXTRA_OPEN_PLAYER = "com.dhammaaudiopro.OPEN_PLAYER"
        private const val LOGO_BACKDROP_COLOR = 0xFF58BDFE.toInt()
    }

    private var mediaSession: MediaSession? = null

    @OptIn(UnstableApi::class)
    override fun onCreate() {
        super.onCreate()
        ensureNotificationChannel()

        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_SPEECH)
            .build()

        val lowRam = LowRamProfile.isLowRamDevice(this)
        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(
                if (lowRam) 8_000 else 12_000,
                if (lowRam) 18_000 else 30_000,
                1_500,
                if (lowRam) 3_000 else 3_500
            )
            .setTargetBufferBytes(if (lowRam) 8 * 1024 * 1024 else 16 * 1024 * 1024)
            .setPrioritizeTimeOverSizeThresholds(true)
            .build()

        val exoPlayer = ExoPlayer.Builder(this)
            .setLoadControl(loadControl)
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_NETWORK)
            .setSeekBackIncrementMs(10_000L)
            .setSeekForwardIncrementMs(10_000L)
            .build()

        val sessionPlayer = DhammaSessionPlayer(exoPlayer)

        val openPlayerIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_PLAYER, true)
        }
        val sessionActivityPendingIntent = PendingIntent.getActivity(
            this,
            NOTIFICATION_ID,
            openPlayerIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val callback = object : MediaSession.Callback {
            override fun onAddMediaItems(
                mediaSession: MediaSession,
                controller: MediaSession.ControllerInfo,
                mediaItems: MutableList<MediaItem>
            ): ListenableFuture<MutableList<MediaItem>> {
                val updated = mediaItems.map { item ->
                    val resolvedUri = item.localConfiguration?.uri ?: item.requestMetadata.mediaUri
                    if (resolvedUri != null && item.localConfiguration?.uri == null) {
                        item.buildUpon().setUri(resolvedUri).build()
                    } else {
                        item
                    }
                }.toMutableList()
                return Futures.immediateFuture(updated)
            }
        }

        mediaSession = MediaSession.Builder(this, sessionPlayer)
            .setSessionActivity(sessionActivityPendingIntent)
            .setCallback(callback)
            .setBitmapLoader(CacheBitmapLoader(DhammaLogoBitmapLoader(applicationContext)))
            .setPeriodicPositionUpdateEnabled(true)
            .build()

        setMediaNotificationProvider(DhammaMediaNotificationProvider(applicationContext))
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java) ?: return
            if (manager.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    getString(R.string.playback_channel_name),
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = getString(R.string.playback_channel_description)
                    setShowBadge(false)
                    lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? {
        return mediaSession
    }

    internal fun activeSessionOrNull(): MediaSession? = mediaSession

    @OptIn(UnstableApi::class)
    internal fun createNotificationProviderForTesting(): MediaNotification.Provider =
        DhammaMediaNotificationProvider(applicationContext)

    @OptIn(UnstableApi::class)
    override fun onTaskRemoved(rootIntent: Intent?) {
        val player = mediaSession?.player
        if (player != null &&
            !player.playWhenReady &&
            player.playbackSuppressionReason == Player.PLAYBACK_SUPPRESSION_REASON_NONE
        ) {
            pauseAllPlayersAndStopSelf()
        }
    }

    override fun onDestroy() {
        mediaSession?.run {
            player.release()
            release()
            mediaSession = null
        }
        super.onDestroy()
    }

    /**
     * Ensures Previous & Next transport actions remain available across the whole queue
     * in Notification Panel & Lock Screen controls without altering natural track completion.
     */
    @UnstableApi
    private class DhammaSessionPlayer(
        private val exo: ExoPlayer
    ) : ForwardingPlayer(exo) {

        override fun isCommandAvailable(command: Int): Boolean {
            if (exo.mediaItemCount > 1 && isSkipCommand(command)) {
                return true
            }
            return super.isCommandAvailable(command)
        }

        override fun getAvailableCommands(): Player.Commands {
            val base = super.getAvailableCommands()
            if (exo.mediaItemCount <= 1) return base
            return base.buildUpon()
                .addAll(
                    COMMAND_SEEK_TO_PREVIOUS,
                    COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM,
                    COMMAND_SEEK_TO_NEXT,
                    COMMAND_SEEK_TO_NEXT_MEDIA_ITEM
                )
                .build()
        }

        override fun hasNextMediaItem(): Boolean {
            return if (exo.mediaItemCount > 1) true else super.hasNextMediaItem()
        }

        override fun hasPreviousMediaItem(): Boolean {
            return if (exo.mediaItemCount > 1) true else super.hasPreviousMediaItem()
        }

        override fun seekToNext() {
            if (super.hasNextMediaItem()) {
                super.seekToNext()
            } else if (exo.mediaItemCount > 1) {
                exo.seekTo(0, 0L)
                exo.prepare()
                exo.play()
            }
        }

        override fun seekToNextMediaItem() {
            if (super.hasNextMediaItem()) {
                super.seekToNextMediaItem()
            } else if (exo.mediaItemCount > 1) {
                exo.seekTo(0, 0L)
                exo.prepare()
                exo.play()
            }
        }

        override fun seekToPrevious() {
            if (exo.currentPosition > maxSeekToPreviousPosition) {
                exo.seekTo(0L)
            } else if (super.hasPreviousMediaItem()) {
                super.seekToPrevious()
            } else if (exo.mediaItemCount > 1) {
                exo.seekTo(exo.mediaItemCount - 1, 0L)
                exo.prepare()
                exo.play()
            }
        }

        override fun seekToPreviousMediaItem() {
            if (super.hasPreviousMediaItem()) {
                super.seekToPreviousMediaItem()
            } else if (exo.mediaItemCount > 1) {
                exo.seekTo(exo.mediaItemCount - 1, 0L)
                exo.prepare()
                exo.play()
            }
        }

        private fun isSkipCommand(command: Int): Boolean {
            return command == COMMAND_SEEK_TO_NEXT ||
                command == COMMAND_SEEK_TO_NEXT_MEDIA_ITEM ||
                command == COMMAND_SEEK_TO_PREVIOUS ||
                command == COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM
        }
    }

    /**
     * Custom Media3 Notification Provider preserving monochrome small icon, official DHAMMA AUDIO
     * large icon artwork, DHAMMA AUDIO subtext, public Lock Screen visibility, and Previous/Play-Pause/Next controls.
     */
    @UnstableApi
    private class DhammaMediaNotificationProvider(
        private val appContext: Context
    ) : DefaultMediaNotificationProvider(
        appContext,
        NotificationIdProvider { NOTIFICATION_ID },
        CHANNEL_ID,
        R.string.playback_channel_name
    ) {
        init {
            setSmallIcon(R.drawable.ic_notification_dhamma)
        }

        override fun getNotificationContentTitle(mediaMetadata: MediaMetadata): CharSequence {
            return mediaMetadata.title
                ?: mediaMetadata.displayTitle
                ?: appContext.getString(R.string.app_name)
        }

        override fun getNotificationContentText(mediaMetadata: MediaMetadata): CharSequence {
            return mediaMetadata.artist
                ?: mediaMetadata.subtitle
                ?: ""
        }

        override fun addNotificationActions(
            mediaSession: MediaSession,
            mediaButtons: ImmutableList<CommandButton>,
            builder: NotificationCompat.Builder,
            actionFactory: MediaNotification.ActionFactory
        ): IntArray {
            val compactIndices = super.addNotificationActions(mediaSession, mediaButtons, builder, actionFactory)
            builder.setSubText("DHAMMA AUDIO")
            builder.setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            builder.setCategory(NotificationCompat.CATEGORY_TRANSPORT)
            builder.setShowWhen(false)
            DhammaLogoArtworkHelper.getOfficialLogoBitmap(appContext)?.let { logo ->
                builder.setLargeIcon(logo)
            }
            return compactIndices
        }
    }

    /**
     * Loads the official DHAMMA AUDIO launcher logo composited onto a clean sky-blue #58BDFE backdrop
     * so Notification Panel & Lock Screen artwork never show black corners or distorted scaling.
     */
    @UnstableApi
    private class DhammaLogoBitmapLoader(
        private val appContext: Context
    ) : BitmapLoader {
        override fun supportsMimeType(mimeType: String): Boolean {
            return mimeType.startsWith("image/")
        }

        override fun decodeBitmap(data: ByteArray): ListenableFuture<Bitmap> {
            val decoded = runCatching {
                BitmapFactory.decodeByteArray(data, 0, data.size)
            }.getOrNull() ?: DhammaLogoArtworkHelper.getOfficialLogoBitmap(appContext)
            return if (decoded != null) {
                Futures.immediateFuture(decoded)
            } else {
                Futures.immediateFailedFuture(IllegalStateException("Unable to decode artwork"))
            }
        }

        override fun loadBitmap(uri: Uri): ListenableFuture<Bitmap> {
            val logo = DhammaLogoArtworkHelper.getOfficialLogoBitmap(appContext)
            return if (logo != null) {
                Futures.immediateFuture(logo)
            } else {
                Futures.immediateFailedFuture(IllegalStateException("Missing official app logo"))
            }
        }
    }

    private object DhammaLogoArtworkHelper {
        @Volatile
        private var cachedBitmap: Bitmap? = null

        fun getOfficialLogoBitmap(context: Context): Bitmap? {
            cachedBitmap?.let { if (!it.isRecycled) return it }
            synchronized(this) {
                cachedBitmap?.let { if (!it.isRecycled) return it }
                val raw = BitmapFactory.decodeResource(context.resources, R.drawable.dhamma_launcher_logo)
                    ?: return null
                val size = 256
                val out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888).apply {
                    eraseColor(LOGO_BACKDROP_COLOR)
                }
                val canvas = Canvas(out)
                canvas.drawColor(LOGO_BACKDROP_COLOR)
                val destRect = Rect(0, 0, size, size)
                canvas.drawBitmap(raw, null, destRect, null)
                if (raw != out && !raw.isRecycled) {
                    raw.recycle()
                }
                cachedBitmap = out
                return out
            }
        }
    }
}

