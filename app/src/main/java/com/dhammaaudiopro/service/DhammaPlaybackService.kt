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
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.drawable.BitmapDrawable
import android.net.Uri
import android.os.Build
import android.util.LruCache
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
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.session.CacheBitmapLoader
import androidx.media3.session.CommandButton
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaNotification
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import com.dhammaaudio.kmpzqx.R
import com.dhammaaudiopro.LowRamProfile
import com.dhammaaudiopro.MainActivity
import com.dhammaaudiopro.data.remote.DhammaWebsiteApi
import com.google.common.collect.ImmutableList
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.SettableFuture
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Foreground Audio Playback Service using Android Media3 ExoPlayer & MediaSession.
 * Handles background playback when screen is locked or app is in background, Audio Focus (calls/interruptions),
 * headphone/Bluetooth unplug pauses, and rich Notification Panel & Lock Screen controls with
 * Sayadaw portrait + DHAMMA AUDIO background composite Media Artwork.
 */
class DhammaPlaybackService : MediaSessionService() {

    companion object {
        const val CHANNEL_ID = "dhamma_audio_playback"
        const val NOTIFICATION_ID = 1001
        const val EXTRA_OPEN_PLAYER = "com.dhammaaudiopro.OPEN_PLAYER"
        const val ARTWORK_SCHEME = "dhamma-artwork"
        const val ARTWORK_HOST = "composite"
        internal const val SEEK_INCREMENT_MS = 15_000L
        private const val ARTWORK_SIZE_PX = 512
        private const val LOGO_BACKDROP_COLOR = 0xFF58BDFE.toInt()
    }

    private var mediaSession: MediaSession? = null
    private val artworkScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @OptIn(UnstableApi::class)
    override fun onCreate() {
        super.onCreate()
        ensureNotificationChannel()

        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_SPEECH)
            .build()

        val lowRam = LowRamProfile.isLowRamDevice(this)
        DhammaArtworkCompositor.configureForDevice(lowRam)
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

        val httpDataSourceFactory = DefaultHttpDataSource.Factory()
            .setUserAgent("DhammaAudio/1.0")
            .setAllowCrossProtocolRedirects(true)
            .setConnectTimeoutMs(15_000)
            .setReadTimeoutMs(20_000)
        val dataSourceFactory = DefaultDataSource.Factory(this, httpDataSourceFactory)
        val mediaSourceFactory = DefaultMediaSourceFactory(dataSourceFactory)

        val exoPlayer = ExoPlayer.Builder(this)
            .setMediaSourceFactory(mediaSourceFactory)
            .setLoadControl(loadControl)
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_NETWORK)
            .setSeekBackIncrementMs(SEEK_INCREMENT_MS)
            .setSeekForwardIncrementMs(SEEK_INCREMENT_MS)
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
            .setBitmapLoader(CacheBitmapLoader(DhammaCompositeArtworkLoader(applicationContext, artworkScope)))
            .setPeriodicPositionUpdateEnabled(true)
            .build()

        setMediaNotificationProvider(DhammaMediaNotificationProvider(applicationContext, artworkScope))
        // Pre-warm default fallback notification artwork off the main thread
        DhammaArtworkCompositor.warmFallbackAsync(applicationContext, artworkScope, null)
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
        DhammaMediaNotificationProvider(applicationContext, artworkScope)

    @OptIn(UnstableApi::class)
    override fun onTaskRemoved(rootIntent: Intent?) {
        runCatching {
            val player = mediaSession?.player
            if (player != null &&
                !player.playWhenReady &&
                player.playbackSuppressionReason == Player.PLAYBACK_SUPPRESSION_REASON_NONE
            ) {
                pauseAllPlayersAndStopSelf()
            }
        }
    }

    override fun onDestroy() {
        artworkScope.cancel()
        DhammaArtworkCompositor.clearWarmingState()
        runCatching {
            mediaSession?.run {
                runCatching { player.release() }
                runCatching { release() }
                mediaSession = null
            }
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
            if (exo.mediaItemCount <= 0) return
            runCatching {
                if (super.hasNextMediaItem()) {
                    super.seekToNext()
                } else if (exo.mediaItemCount > 1) {
                    exo.seekTo(0, 0L)
                    exo.prepare()
                    exo.play()
                }
            }
        }

        override fun seekToNextMediaItem() {
            if (exo.mediaItemCount <= 0) return
            runCatching {
                if (super.hasNextMediaItem()) {
                    super.seekToNextMediaItem()
                } else if (exo.mediaItemCount > 1) {
                    exo.seekTo(0, 0L)
                    exo.prepare()
                    exo.play()
                }
            }
        }

        override fun seekToPrevious() {
            if (exo.mediaItemCount <= 0) return
            runCatching {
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
        }

        override fun seekToPreviousMediaItem() {
            if (exo.mediaItemCount <= 0) return
            runCatching {
                if (super.hasPreviousMediaItem()) {
                    super.seekToPreviousMediaItem()
                } else if (exo.mediaItemCount > 1) {
                    exo.seekTo(exo.mediaItemCount - 1, 0L)
                    exo.prepare()
                    exo.play()
                }
            }
        }

        override fun seekBack() {
            if (exo.mediaItemCount <= 0) return
            runCatching { super.seekBack() }
        }

        override fun seekForward() {
            if (exo.mediaItemCount <= 0) return
            runCatching { super.seekForward() }
        }

        private fun isSkipCommand(command: Int): Boolean {
            return command == COMMAND_SEEK_TO_NEXT ||
                command == COMMAND_SEEK_TO_NEXT_MEDIA_ITEM ||
                command == COMMAND_SEEK_TO_PREVIOUS ||
                command == COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM
        }
    }

    /**
     * Custom Media3 Notification Provider preserving monochrome small icon, composite Sayadaw +
     * DHAMMA AUDIO background artwork, DHAMMA AUDIO subtext, public Lock Screen visibility,
     * and Previous / Play-Pause / Next controls.
     */
    @UnstableApi
    private class DhammaMediaNotificationProvider(
        private val appContext: Context,
        private val artworkScope: CoroutineScope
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
            val artworkUri = mediaSession.player.mediaMetadata.artworkUri
            // Strict main-thread safety: memory lookup only; never decode/draw bitmaps here.
            val largeArtwork = DhammaArtworkCompositor.getCachedOrFallback(artworkUri)
            if (largeArtwork != null) {
                builder.setLargeIcon(largeArtwork)
            } else {
                DhammaArtworkCompositor.warmFallbackAsync(appContext, artworkScope, artworkUri)
            }
            return compactIndices
        }
    }

    /**
     * Loads Sayadaw portrait artwork via Coil's shared disk/memory cache and composites it cleanly
     * onto DHAMMA AUDIO's original pagoda & pastel-aqua background design for Lock Screen and Notification Panel.
     */
    @UnstableApi
    private class DhammaCompositeArtworkLoader(
        private val appContext: Context,
        private val scope: CoroutineScope
    ) : BitmapLoader {
        private companion object {
            const val MAX_EMBEDDED_BYTES = 8 * 1024 * 1024
        }

        override fun supportsMimeType(mimeType: String): Boolean {
            return mimeType.startsWith("image/")
        }

        override fun decodeBitmap(data: ByteArray): ListenableFuture<Bitmap> {
            val future = SettableFuture.create<Bitmap>()
            scope.launch {
                try {
                    val decoded = if (data.isNotEmpty() && data.size <= MAX_EMBEDDED_BYTES) {
                        DhammaArtworkCompositor.decodeSampledBytes(data, ARTWORK_SIZE_PX, ARTWORK_SIZE_PX)
                    } else {
                        null
                    } ?: DhammaArtworkCompositor.getOrCreateFallback(appContext, teacherName = "", categoryId = "")
                    if (decoded != null && !decoded.isRecycled) {
                        future.set(decoded)
                    } else {
                        future.setException(IllegalStateException("Unable to decode artwork"))
                    }
                } catch (t: Throwable) {
                    future.setException(t)
                }
            }
            return future
        }

        override fun loadBitmap(uri: Uri): ListenableFuture<Bitmap> {
            val cached = DhammaArtworkCompositor.getCachedBitmap(uri)
            if (cached != null) {
                return Futures.immediateFuture(cached)
            }

            val photoParam = if (uri.scheme == ARTWORK_SCHEME) uri.getQueryParameter("photo").orEmpty() else ""
            val teacherName = if (uri.scheme == ARTWORK_SCHEME) uri.getQueryParameter("teacher").orEmpty() else ""
            val categoryId = if (uri.scheme == ARTWORK_SCHEME) uri.getQueryParameter("category").orEmpty() else ""
            val resolvedPhoto = DhammaWebsiteApi.resolveWebsiteMediaUrl(photoParam)
            val cacheKey = uri.toString()

            if (!resolvedPhoto.startsWith("https://")) {
                DhammaArtworkCompositor.getCachedFallback(teacherName, categoryId)?.let { fb ->
                    return Futures.immediateFuture(fb)
                }
                val future = SettableFuture.create<Bitmap>()
                scope.launch {
                    try {
                        val fallback = DhammaArtworkCompositor.getOrCreateFallback(appContext, teacherName, categoryId)
                        if (fallback != null && !fallback.isRecycled) {
                            DhammaArtworkCompositor.putComposite(cacheKey, fallback)
                            future.set(fallback)
                        } else {
                            future.setException(IllegalStateException("Missing composite artwork fallback"))
                        }
                    } catch (t: Throwable) {
                        future.setException(t)
                    }
                }
                return future
            }

            val future = SettableFuture.create<Bitmap>()
            scope.launch {
                try {
                    val loadedPortrait = try {
                        val request = ImageRequest.Builder(appContext)
                            .data(resolvedPhoto)
                            .size(360, 360)
                            .allowHardware(false)
                            .build()
                        val result = appContext.imageLoader.execute(request)
                        val drawable = (result as? SuccessResult)?.drawable
                        when (drawable) {
                            is BitmapDrawable -> drawable.bitmap?.takeIf { !it.isRecycled }
                            null -> null
                            else -> {
                                val w = drawable.intrinsicWidth.takeIf { it > 0 }?.coerceAtMost(360) ?: 360
                                val h = drawable.intrinsicHeight.takeIf { it > 0 }?.coerceAtMost(360) ?: 360
                                Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).also { bmp ->
                                    val c = Canvas(bmp)
                                    drawable.setBounds(0, 0, w, h)
                                    drawable.draw(c)
                                }
                            }
                        }
                    } catch (_: Throwable) {
                        null
                    }

                    val composite = if (loadedPortrait != null) {
                        DhammaArtworkCompositor.composeAndCache(
                            context = appContext,
                            cacheKey = cacheKey,
                            portrait = loadedPortrait,
                            teacherName = teacherName,
                            categoryId = categoryId
                        )
                    } else {
                        DhammaArtworkCompositor.getOrCreateFallback(appContext, teacherName, categoryId)?.also { fb ->
                            DhammaArtworkCompositor.putComposite(cacheKey, fb)
                        }
                    }
                    if (composite != null && !composite.isRecycled) {
                        future.set(composite)
                    } else {
                        future.setException(IllegalStateException("Failed to compose artwork"))
                    }
                } catch (t: Throwable) {
                    future.setException(t)
                }
            }
            return future
        }
    }

    internal object DhammaArtworkCompositor {
        private const val NORMAL_COMPOSITE_KB = 12 * 1024
        private const val LOW_RAM_COMPOSITE_KB = 6 * 1024
        private const val NORMAL_FALLBACK_KB = 4 * 1024
        private const val LOW_RAM_FALLBACK_KB = 2 * 1024

        @Volatile
        private var compositeCache: LruCache<String, Bitmap> = createBitmapCache(NORMAL_COMPOSITE_KB)

        @Volatile
        private var fallbackCache: LruCache<String, Bitmap> = createBitmapCache(NORMAL_FALLBACK_KB)

        private val warmingKeys = ConcurrentHashMap.newKeySet<String>()
        private val fallbackLock = Any()

        private fun createBitmapCache(maxSizeKb: Int): LruCache<String, Bitmap> =
            object : LruCache<String, Bitmap>(maxSizeKb) {
                override fun sizeOf(key: String, value: Bitmap): Int {
                    return (value.allocationByteCount / 1024).coerceAtLeast(1)
                }
            }

        fun configureForDevice(lowRam: Boolean) {
            synchronized(fallbackLock) {
                val targetCompositeKb = if (lowRam) LOW_RAM_COMPOSITE_KB else NORMAL_COMPOSITE_KB
                if (compositeCache.maxSize() != targetCompositeKb) {
                    compositeCache = createBitmapCache(targetCompositeKb)
                }
                val targetFallbackKb = if (lowRam) LOW_RAM_FALLBACK_KB else NORMAL_FALLBACK_KB
                if (fallbackCache.maxSize() != targetFallbackKb) {
                    fallbackCache = createBitmapCache(targetFallbackKb)
                }
            }
        }

        fun clearWarmingState() {
            warmingKeys.clear()
        }

        fun getCachedBitmap(uri: Uri?): Bitmap? {
            val key = uri?.toString() ?: return null
            return synchronized(fallbackLock) {
                compositeCache.get(key)?.takeIf { !it.isRecycled }
            }
        }

        fun fallbackKeyFor(teacherName: String, categoryId: String): String {
            return "${pickBackgroundDrawable(categoryId)}|${pagodaFallbackDrawable(teacherName)}"
        }

        fun getCachedFallback(teacherName: String, categoryId: String): Bitmap? {
            val fbKey = fallbackKeyFor(teacherName, categoryId)
            return synchronized(fallbackLock) {
                fallbackCache.get(fbKey)?.takeIf { !it.isRecycled }
            }
        }

        /**
         * Pure O(1) memory lookup safe for the Main Thread (zero disk I/O, decoding, or Canvas drawing).
         */
        fun getCachedOrFallback(uri: Uri?): Bitmap? {
            getCachedBitmap(uri)?.let { return it }
            val teacherName = if (uri?.scheme == ARTWORK_SCHEME) uri.getQueryParameter("teacher").orEmpty() else ""
            val categoryId = if (uri?.scheme == ARTWORK_SCHEME) uri.getQueryParameter("category").orEmpty() else ""
            getCachedFallback(teacherName, categoryId)?.let { return it }
            // Fall back to default pre-warmed emblem artwork if available
            return getCachedFallback("", "")
        }

        fun warmFallbackAsync(context: Context, scope: CoroutineScope, uri: Uri?) {
            val teacherName = if (uri?.scheme == ARTWORK_SCHEME) uri.getQueryParameter("teacher").orEmpty() else ""
            val categoryId = if (uri?.scheme == ARTWORK_SCHEME) uri.getQueryParameter("category").orEmpty() else ""
            val fbKey = fallbackKeyFor(teacherName, categoryId)
            if (getCachedFallback(teacherName, categoryId) != null) return
            if (!warmingKeys.add(fbKey)) return
            val appCtx = context.applicationContext
            scope.launch {
                try {
                    getOrCreateFallback(appCtx, teacherName, categoryId)
                } finally {
                    warmingKeys.remove(fbKey)
                }
            }
        }

        fun getOrCreateFallback(context: Context, teacherName: String, categoryId: String): Bitmap? {
            val fbKey = fallbackKeyFor(teacherName, categoryId)
            synchronized(fallbackLock) {
                fallbackCache.get(fbKey)?.takeIf { !it.isRecycled }?.let { return it }
            }
            val created = composeArtwork(context, portrait = null, teacherName = teacherName, categoryId = categoryId)
                ?: return null
            synchronized(fallbackLock) {
                fallbackCache.put(fbKey, created)
            }
            return created
        }

        fun putComposite(cacheKey: String, bitmap: Bitmap) {
            if (bitmap.isRecycled) return
            synchronized(fallbackLock) {
                compositeCache.put(cacheKey, bitmap)
            }
        }

        fun composeAndCache(
            context: Context,
            cacheKey: String,
            portrait: Bitmap?,
            teacherName: String,
            categoryId: String
        ): Bitmap? {
            val composed = composeArtwork(context, portrait, teacherName, categoryId) ?: return null
            putComposite(cacheKey, composed)
            return composed
        }

        fun decodeSampledBytes(data: ByteArray, reqW: Int, reqH: Int): Bitmap? = try {
            if (data.isEmpty()) {
                null
            } else {
                val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeByteArray(data, 0, data.size, opts)
                if (opts.outWidth <= 0 || opts.outHeight <= 0) {
                    null
                } else {
                    var sampleSize = 1
                    val halfH = opts.outHeight / 2
                    val halfW = opts.outWidth / 2
                    while ((halfH / sampleSize) >= reqH && (halfW / sampleSize) >= reqW) {
                        sampleSize *= 2
                    }
                    val decodeOpts = BitmapFactory.Options().apply {
                        inSampleSize = sampleSize
                        inPreferredConfig = Bitmap.Config.ARGB_8888
                    }
                    BitmapFactory.decodeByteArray(data, 0, data.size, decodeOpts)
                }
            }
        } catch (_: Throwable) {
            null
        }

        fun composeArtwork(
            context: Context,
            portrait: Bitmap?,
            teacherName: String,
            categoryId: String
        ): Bitmap? = try {
            val size = ARTWORK_SIZE_PX
            val out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(out)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

            // 1. Original DHAMMA AUDIO Background Design & Theme Palette
            val bgRes = pickBackgroundDrawable(categoryId)
            val bgRaw = decodeSampledResource(context, bgRes, size, size)
            if (bgRaw != null) {
                drawCenterCropped(canvas, bgRaw, size, size, verticalBias = -0.15f, paint = paint)
                if (!bgRaw.isRecycled) bgRaw.recycle()
            } else {
                canvas.drawColor(0xFF1F6C8C.toInt())
            }

            // DHAMMA AUDIO Aqua-Teal / Pastel Sanctuary Gradient Wash matching app theme
            val themeWashPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, 0f, 0f, size.toFloat(),
                    intArrayOf(
                        0x4266DFEC,
                        0x662894B7,
                        0x9C133D54.toInt()
                    ),
                    floatArrayOf(0f, 0.50f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, 0f, size.toFloat(), size.toFloat(), themeWashPaint)

            val center = size * 0.5f
            val portraitCy = size * 0.48f
            val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    center, portraitCy, size * 0.45f,
                    intArrayOf(0x66BDF7FD, 0x2684EEF1, Color.TRANSPARENT),
                    floatArrayOf(0f, 0.55f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawCircle(center, portraitCy, size * 0.45f, glowPaint)

            // Subtle inner glossy border frame matching app cards
            val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 6f
                color = 0x70FFFFFF
            }
            canvas.drawRoundRect(RectF(8f, 8f, size - 8f, size - 8f), 40f, 40f, framePaint)

            // 2. Centered Uncropped Sayadaw Portrait Medallion (fallback to pagoda portrait if unavailable)
            val radius = size * 0.31f // ~159px radius (318px diameter)
            val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0x550C2535
            }
            canvas.drawCircle(center, portraitCy + 10f, radius + 10f, shadowPaint)

            val pearlBackdropPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    center, portraitCy - radius, center, portraitCy + radius,
                    intArrayOf(0xFFFFFFFF.toInt(), 0xFFE3F4FB.toInt()),
                    null,
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawCircle(center, portraitCy, radius, pearlBackdropPaint)

            val effectivePortrait: Bitmap?
            var ownsPortrait = false
            if (portrait != null && !portrait.isRecycled && portrait.width > 0 && portrait.height > 0) {
                effectivePortrait = portrait
            } else {
                val pagodaRes = pagodaFallbackDrawable(teacherName)
                effectivePortrait = decodeSampledResource(context, pagodaRes, 360, 360)
                ownsPortrait = true
            }

            if (effectivePortrait != null) {
                val innerR = radius - 6f
                val clipPath = Path().apply {
                    addCircle(center, portraitCy, innerR, Path.Direction.CW)
                }
                canvas.save()
                canvas.clipPath(clipPath)
                if (ownsPortrait) {
                    drawCenterCropped(
                        canvas = canvas,
                        src = effectivePortrait,
                        destLeft = center - innerR,
                        destTop = portraitCy - innerR,
                        destWidth = innerR * 2f,
                        destHeight = innerR * 2f,
                        verticalBias = -0.25f,
                        paint = paint
                    )
                } else {
                    // Uncropped FIT_CENTER inside luminous pearl circle so Sayadaw face/head is never cut off
                    drawFitInside(
                        canvas = canvas,
                        src = effectivePortrait,
                        cx = center,
                        cy = portraitCy,
                        diameter = innerR * 2f,
                        paint = paint
                    )
                }
                canvas.restore()
                if (ownsPortrait && !effectivePortrait.isRecycled) {
                    effectivePortrait.recycle()
                }
            }

            // Glossy 3D Ring Border around Portrait Medallion
            val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 9f
                shader = LinearGradient(
                    center, portraitCy - radius, center, portraitCy + radius,
                    intArrayOf(0xFFFFFFFF.toInt(), 0xFF84EEF1.toInt(), 0xFF2894B7.toInt()),
                    floatArrayOf(0f, 0.55f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawCircle(center, portraitCy, radius - 2f, ringPaint)

            // 3. Official DHAMMA AUDIO App Emblem Badge in bottom-right of medallion
            val badgeRaw = decodeSampledResource(context, R.drawable.dhamma_launcher_logo, 128, 128)
            if (badgeRaw != null) {
                val badgeR = 46f
                val bx = center + radius * 0.72f
                val by = portraitCy + radius * 0.72f
                canvas.drawCircle(bx, by + 4f, badgeR + 5f, shadowPaint)
                val badgeBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = LOGO_BACKDROP_COLOR }
                canvas.drawCircle(bx, by, badgeR, badgeBgPaint)
                val badgeClip = Path().apply { addCircle(bx, by, badgeR - 3f, Path.Direction.CW) }
                canvas.save()
                canvas.clipPath(badgeClip)
                val badgeDest = RectF(bx - badgeR + 3f, by - badgeR + 3f, bx + badgeR - 3f, by + badgeR - 3f)
                canvas.drawBitmap(badgeRaw, null, badgeDest, paint)
                canvas.restore()
                val badgeBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = 4.5f
                    color = 0xFFFFFFFF.toInt()
                }
                canvas.drawCircle(bx, by, badgeR - 1f, badgeBorder)
                if (!badgeRaw.isRecycled) badgeRaw.recycle()
            }

            out
        } catch (_: Throwable) {
            null
        }

        private fun pickBackgroundDrawable(categoryId: String): Int {
            val key = categoryId.lowercase()
            return when {
                key.contains("paritta") || key.contains("mangala") -> R.drawable.bg_shwedagon_pagoda
                key.contains("ratana") || key.contains("discourse") -> R.drawable.bg_mahamuni_pagoda
                else -> R.drawable.bg_bagan_pagodas
            }
        }

        private fun pagodaFallbackDrawable(seed: String): Int {
            val drawables = intArrayOf(
                R.drawable.bg_shwedagon_pagoda,
                R.drawable.img_pagoda_kyaiktiyo,
                R.drawable.bg_bagan_pagodas,
                R.drawable.img_pagoda_kuthodaw,
                R.drawable.bg_mahamuni_pagoda,
                R.drawable.img_pagoda_sule,
                R.drawable.img_pagoda_shwezigon
            )
            val clean = seed.trim()
            if (clean.isEmpty()) return drawables[0]
            val idx = (clean.hashCode() and 0x7FFFFFFF) % drawables.size
            return drawables[idx]
        }

        private fun decodeSampledResource(context: Context, resId: Int, reqW: Int, reqH: Int): Bitmap? = try {
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeResource(context.resources, resId, opts)
            var sampleSize = 1
            if (opts.outHeight > reqH || opts.outWidth > reqW) {
                val halfH = opts.outHeight / 2
                val halfW = opts.outWidth / 2
                while ((halfH / sampleSize) >= reqH && (halfW / sampleSize) >= reqW) {
                    sampleSize *= 2
                }
            }
            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            BitmapFactory.decodeResource(context.resources, resId, decodeOpts)
        } catch (_: Throwable) {
            null
        }

        private fun drawCenterCropped(
            canvas: Canvas,
            src: Bitmap,
            destWidth: Int,
            destHeight: Int,
            verticalBias: Float,
            paint: Paint
        ) {
            drawCenterCropped(canvas, src, 0f, 0f, destWidth.toFloat(), destHeight.toFloat(), verticalBias, paint)
        }

        private fun drawCenterCropped(
            canvas: Canvas,
            src: Bitmap,
            destLeft: Float,
            destTop: Float,
            destWidth: Float,
            destHeight: Float,
            verticalBias: Float,
            paint: Paint
        ) {
            val sw = src.width.toFloat().coerceAtLeast(1f)
            val sh = src.height.toFloat().coerceAtLeast(1f)
            val scale = maxOf(destWidth / sw, destHeight / sh)
            val scaledW = sw * scale
            val scaledH = sh * scale
            val left = destLeft + (destWidth - scaledW) * 0.5f
            val biasFactor = ((verticalBias + 1f) * 0.5f).coerceIn(0f, 1f)
            val top = destTop + (destHeight - scaledH) * biasFactor
            val dest = RectF(left, top, left + scaledW, top + scaledH)
            canvas.drawBitmap(src, null, dest, paint)
        }

        private fun drawFitInside(
            canvas: Canvas,
            src: Bitmap,
            cx: Float,
            cy: Float,
            diameter: Float,
            paint: Paint
        ) {
            val sw = src.width.toFloat().coerceAtLeast(1f)
            val sh = src.height.toFloat().coerceAtLeast(1f)
            val scale = minOf(diameter / sw, diameter / sh)
            val drawW = sw * scale
            val drawH = sh * scale
            val dest = RectF(cx - drawW * 0.5f, cy - drawH * 0.5f, cx + drawW * 0.5f, cy + drawH * 0.5f)
            canvas.drawBitmap(src, null, dest, paint)
        }
    }
}
