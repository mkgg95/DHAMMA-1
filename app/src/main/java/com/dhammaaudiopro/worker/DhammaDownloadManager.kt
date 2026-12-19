package com.dhammaaudiopro.worker

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.StatFs
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.dhammaaudiopro.data.model.DhammaMediaType
import com.dhammaaudiopro.data.model.DownloadRecord
import com.dhammaaudiopro.data.model.StorageUsageSummary
import java.io.File

class DhammaDownloadManager(context: Context) {

    private val appContext: Context = context.applicationContext
    private val workManager: WorkManager? by lazy {
        runCatching { WorkManager.getInstance(appContext) }.getOrNull()
    }
    private val offlineDir: File = File(appContext.filesDir, "dhamma_offline").apply {
        mkdirs()
    }

    fun enqueueSingle(
        audioId: String,
        remoteUrl: String,
        wifiOnly: Boolean = false,
        mediaType: DhammaMediaType = DhammaMediaType.AUDIO
    ) {
        val safeId = sanitizeId(audioId) ?: return
        val wm = workManager ?: return
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(if (wifiOnly) NetworkType.UNMETERED else NetworkType.CONNECTED)
            .setRequiresStorageNotLow(true)
            .build()

        val request = OneTimeWorkRequestBuilder<AudioDownloadWorker>()
            .setConstraints(constraints)
            .setInputData(
                workDataOf(
                    AudioDownloadWorker.KEY_AUDIO_ID to audioId,
                    AudioDownloadWorker.KEY_REMOTE_URL to remoteUrl,
                    AudioDownloadWorker.KEY_MEDIA_TYPE to mediaType.name
                )
            )
            .addTag(TAG_ALL_DOWNLOADS)
            .addTag("dhamma_tag_$safeId")
            .build()

        wm.enqueueUniqueWork(
            uniqueWorkName(safeId),
            ExistingWorkPolicy.KEEP,
            request
        )
    }

    fun isNetworkConnected(): Boolean {
        val cm = appContext.getSystemService(ConnectivityManager::class.java) ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    fun isUnmeteredWifiConnected(): Boolean {
        val cm = appContext.getSystemService(ConnectivityManager::class.java) ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        if (!caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)) return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED) ||
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
    }

    fun canStartDownloadNow(wifiOnly: Boolean, allowMobileDataDownload: Boolean): Boolean {
        if (!isNetworkConnected()) return false
        return if (wifiOnly || !allowMobileDataDownload) {
            isUnmeteredWifiConnected()
        } else {
            true
        }
    }

    fun pause(audioId: String) {
        val safeId = sanitizeId(audioId) ?: return
        workManager?.cancelUniqueWork(uniqueWorkName(safeId))
    }

    fun pauseAll() {
        workManager?.cancelAllWorkByTag(TAG_ALL_DOWNLOADS)
    }

    fun cancel(audioId: String) {
        val safeId = sanitizeId(audioId) ?: return
        workManager?.cancelUniqueWork(uniqueWorkName(safeId))
        for (ext in SUPPORTED_EXTS) {
            File(offlineDir, "$safeId.$ext.part").delete()
        }
    }

    fun deleteOfflineFile(audioId: String) {
        val safeId = sanitizeId(audioId) ?: return
        workManager?.cancelUniqueWork(uniqueWorkName(safeId))
        for (ext in SUPPORTED_EXTS) {
            File(offlineDir, "$safeId.$ext").delete()
            File(offlineDir, "$safeId.$ext.part").delete()
        }
    }

    fun deleteAllOfflineFiles() {
        workManager?.cancelAllWorkByTag(TAG_ALL_DOWNLOADS)
        offlineDir.listFiles()?.forEach { it.delete() }
    }

    fun getVerifiedLocalFile(audioId: String): File? {
        val safeId = sanitizeId(audioId) ?: return null
        for (ext in SUPPORTED_EXTS) {
            val f = File(offlineDir, "$safeId.$ext")
            if (f.exists() && f.isFile && f.length() >= MIN_VALID_AUDIO_BYTES) {
                return f
            }
        }
        return null
    }

    fun getVerifiedLocalFilesMap(): Map<String, File> {
        val files = offlineDir.listFiles() ?: return emptyMap()
        val result = HashMap<String, File>(files.size)
        for (f in files) {
            if (!f.isFile || f.length() < MIN_VALID_AUDIO_BYTES) continue
            val name = f.name
            if (name.endsWith(".part")) continue
            val dot = name.lastIndexOf('.')
            if (dot <= 0) continue
            val ext = name.substring(dot + 1).lowercase()
            if (ext in SUPPORTED_EXTS) {
                result[name.substring(0, dot)] = f
            }
        }
        return result
    }

    fun findVerifiedFile(filesById: Map<String, File>, audioId: String): File? {
        val safeId = sanitizeId(audioId) ?: return null
        return filesById[safeId]
    }

    fun getAvailableBytes(): Long {
        return try {
            val stat = StatFs(offlineDir.path)
            stat.availableBlocksLong * stat.blockSizeLong
        } catch (_: Exception) {
            0L
        }
    }

    fun clearAppCache(): Long {
        var cleared = 0L
        cleared += clearChildrenAndMeasure(appContext.cacheDir)
        appContext.externalCacheDir?.let { cleared += clearChildrenAndMeasure(it) }
        return cleared
    }

    fun computeStorageSummary(downloads: List<DownloadRecord>): StorageUsageSummary {
        val localFiles = getVerifiedLocalFilesMap()
        val bySafeId = downloads.associateBy { sanitizeId(it.audioId) ?: it.audioId }

        var audioBytes = 0L
        var videoBytes = 0L
        var pdfBytes = 0L

        for ((safeId, file) in localFiles) {
            val len = file.length().coerceAtLeast(0L)
            val ext = file.extension.lowercase()
            val resolvedType = bySafeId[safeId]?.mediaType ?: when {
                ext == "pdf" -> DhammaMediaType.PDF
                ext in VIDEO_EXTS -> DhammaMediaType.VIDEO
                else -> DhammaMediaType.AUDIO
            }
            when (resolvedType) {
                DhammaMediaType.AUDIO -> audioBytes += len
                DhammaMediaType.VIDEO -> videoBytes += len
                DhammaMediaType.PDF -> pdfBytes += len
            }
        }

        val cacheBytes = dirSize(appContext.cacheDir) +
            (appContext.externalCacheDir?.let { dirSize(it) } ?: 0L)

        return StorageUsageSummary(
            audioBytes = audioBytes,
            videoBytes = videoBytes,
            pdfBytes = pdfBytes,
            offlineTotalBytes = audioBytes + videoBytes + pdfBytes,
            cacheBytes = cacheBytes,
            availableDeviceBytes = getAvailableBytes()
        )
    }

    private fun dirSize(dir: File?): Long {
        if (dir == null || !dir.exists()) return 0L
        if (dir.isFile) return dir.length().coerceAtLeast(0L)
        var total = 0L
        dir.listFiles()?.forEach { child ->
            total += dirSize(child)
        }
        return total
    }

    private fun clearChildrenAndMeasure(dir: File?): Long {
        if (dir == null || !dir.exists() || !dir.isDirectory) return 0L
        var freed = 0L
        dir.listFiles()?.forEach { child ->
            val childSize = dirSize(child)
            val deleted = runCatching { child.deleteRecursively() }.getOrDefault(false)
            if (deleted) freed += childSize
        }
        return freed
    }

    private fun sanitizeId(raw: String): String? =
        raw.replace(Regex("[^a-zA-Z0-9_-]"), "").takeIf { it.isNotEmpty() }

    private fun uniqueWorkName(safeId: String): String = "dhamma_dl_$safeId"

    companion object {
        const val TAG_ALL_DOWNLOADS = "dhamma_offline_downloads"
        private const val MIN_VALID_AUDIO_BYTES = 1024L
        private val VIDEO_EXTS = setOf("mp4", "m4v", "webm", "mkv")
        private val SUPPORTED_EXTS = listOf(
            "mp3", "m4a", "aac", "wav", "ogg", "flac",
            "mp4", "m4v", "webm", "mkv", "pdf"
        )
    }
}

