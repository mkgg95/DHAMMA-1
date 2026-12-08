package com.dhammaaudiopro.worker

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import java.io.File

/**
 * Native Android Offline Download Manager backed by WorkManager + app-private persistent storage
 * (`filesDir/dhamma_offline`).
 *
 * - `pause()` stops the active worker while preserving the `.part` file so `resume()` continues
 *   via HTTP Range without losing downloaded bytes.
 * - `cancel()` stops the worker and deletes the incomplete `.part` file.
 * - `getVerifiedLocalFile()` only returns completed, non-empty final files (never `.part` files).
 */
class DhammaDownloadManager(private val context: Context) {

    private val workManager: WorkManager = WorkManager.getInstance(context.applicationContext)
    private val offlineDir: File = File(context.applicationContext.filesDir, "dhamma_offline").apply {
        mkdirs()
    }

    fun enqueueSingle(audioId: String, remoteUrl: String, wifiOnly: Boolean = false) {
        val safeId = sanitizeId(audioId) ?: return
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(
                if (wifiOnly) NetworkType.UNMETERED else NetworkType.CONNECTED
            )
            .setRequiresStorageNotLow(true)
            .build()

        val request = OneTimeWorkRequestBuilder<AudioDownloadWorker>()
            .setConstraints(constraints)
            .setInputData(
                workDataOf(
                    AudioDownloadWorker.KEY_AUDIO_ID to safeId,
                    AudioDownloadWorker.KEY_REMOTE_URL to remoteUrl
                )
            )
            .addTag(TAG_ALL_DOWNLOADS)
            .addTag(workTagFor(safeId))
            .build()

        workManager.enqueueUniqueWork(
            uniqueWorkName(safeId),
            ExistingWorkPolicy.KEEP,
            request
        )
    }

    fun enqueueAll(items: List<Pair<String, String>>, wifiOnly: Boolean = false) {
        for ((audioId, remoteUrl) in items) {
            if (getVerifiedLocalFile(audioId) == null) {
                enqueueSingle(audioId, remoteUrl, wifiOnly)
            }
        }
    }

    /** Pause download while keeping `.part` file intact for HTTP Range resume. */
    fun pause(audioId: String) {
        val safeId = sanitizeId(audioId) ?: return
        workManager.cancelUniqueWork(uniqueWorkName(safeId))
    }

    /** Resume a paused download from its saved `.part` byte offset. */
    fun resume(audioId: String, remoteUrl: String, wifiOnly: Boolean = false) {
        enqueueSingle(audioId, remoteUrl, wifiOnly)
    }

    /** Pause all queued & active downloads while keeping `.part` files intact. */
    fun pauseAll() {
        workManager.cancelAllWorkByTag(TAG_ALL_DOWNLOADS)
    }

    /** Cancel download and delete any incomplete `.part` file. */
    fun cancel(audioId: String) {
        val safeId = sanitizeId(audioId) ?: return
        workManager.cancelUniqueWork(uniqueWorkName(safeId))
        for (ext in SUPPORTED_EXTS) {
            File(offlineDir, "$safeId.$ext.part").delete()
        }
    }

    /** Delete both completed audio file and any partial file for this track. */
    fun deleteOfflineFile(audioId: String) {
        val safeId = sanitizeId(audioId) ?: return
        workManager.cancelUniqueWork(uniqueWorkName(safeId))
        for (ext in SUPPORTED_EXTS) {
            File(offlineDir, "$safeId.$ext").delete()
            File(offlineDir, "$safeId.$ext.part").delete()
        }
    }

    /** Delete all downloaded and partial audio files. */
    fun deleteAllOfflineFiles() {
        workManager.cancelAllWorkByTag(TAG_ALL_DOWNLOADS)
        offlineDir.listFiles()?.forEach { it.delete() }
    }

    /** Returns the verified complete local File if downloaded, or null if incomplete/missing. */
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

    private fun sanitizeId(raw: String): String? =
        raw.replace(Regex("[^a-zA-Z0-9_-]"), "").takeIf { it.isNotEmpty() }

    private fun uniqueWorkName(safeId: String): String = "dhamma_dl_$safeId"
    private fun workTagFor(safeId: String): String = "dhamma_tag_$safeId"

    companion object {
        const val TAG_ALL_DOWNLOADS = "dhamma_offline_downloads"
        private const val MIN_VALID_AUDIO_BYTES = 1024L
        private val SUPPORTED_EXTS = listOf("mp3", "m4a", "wav", "ogg")
    }
}
