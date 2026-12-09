package com.dhammaaudiopro.worker

import android.content.Context
import android.os.StatFs
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import java.io.File

class DhammaDownloadManager(context: Context) {

    private val workManager: WorkManager = WorkManager.getInstance(context.applicationContext)
    private val offlineDir: File = File(context.applicationContext.filesDir, "dhamma_offline").apply {
        mkdirs()
    }

    fun enqueueSingle(audioId: String, remoteUrl: String, wifiOnly: Boolean = false) {
        val safeId = sanitizeId(audioId) ?: return
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(if (wifiOnly) NetworkType.UNMETERED else NetworkType.CONNECTED)
            .setRequiresStorageNotLow(true)
            .build()

        val request = OneTimeWorkRequestBuilder<AudioDownloadWorker>()
            .setConstraints(constraints)
            .setInputData(
                workDataOf(
                    AudioDownloadWorker.KEY_AUDIO_ID to audioId,
                    AudioDownloadWorker.KEY_REMOTE_URL to remoteUrl
                )
            )
            .addTag(TAG_ALL_DOWNLOADS)
            .addTag("dhamma_tag_$safeId")
            .build()

        workManager.enqueueUniqueWork(
            uniqueWorkName(safeId),
            ExistingWorkPolicy.KEEP,
            request
        )
    }

    fun pause(audioId: String) {
        val safeId = sanitizeId(audioId) ?: return
        workManager.cancelUniqueWork(uniqueWorkName(safeId))
    }

    fun pauseAll() {
        workManager.cancelAllWorkByTag(TAG_ALL_DOWNLOADS)
    }

    fun cancel(audioId: String) {
        val safeId = sanitizeId(audioId) ?: return
        workManager.cancelUniqueWork(uniqueWorkName(safeId))
        for (ext in SUPPORTED_EXTS) {
            File(offlineDir, "$safeId.$ext.part").delete()
        }
    }

    fun deleteOfflineFile(audioId: String) {
        val safeId = sanitizeId(audioId) ?: return
        workManager.cancelUniqueWork(uniqueWorkName(safeId))
        for (ext in SUPPORTED_EXTS) {
            File(offlineDir, "$safeId.$ext").delete()
            File(offlineDir, "$safeId.$ext.part").delete()
        }
    }

    fun deleteAllOfflineFiles() {
        workManager.cancelAllWorkByTag(TAG_ALL_DOWNLOADS)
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

    fun getAvailableBytes(): Long {
        return try {
            val stat = StatFs(offlineDir.path)
            stat.availableBlocksLong * stat.blockSizeLong
        } catch (_: Exception) {
            0L
        }
    }

    private fun sanitizeId(raw: String): String? =
        raw.replace(Regex("[^a-zA-Z0-9_-]"), "").takeIf { it.isNotEmpty() }

    private fun uniqueWorkName(safeId: String): String = "dhamma_dl_$safeId"

    companion object {
        const val TAG_ALL_DOWNLOADS = "dhamma_offline_downloads"
        private const val MIN_VALID_AUDIO_BYTES = 1024L
        private val SUPPORTED_EXTS = listOf("mp3", "m4a", "aac", "wav", "ogg", "flac")
    }
}
