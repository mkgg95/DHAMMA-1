package com.dhammaaudiopro.worker

import android.content.Context
import android.os.StatFs
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

/**
 * WorkManager worker for persistent, verified offline Dhamma audio downloads inside
 * `filesDir/dhamma_offline` (survives app restarts and device reboots).
 *
 * Writes into an atomic `.part` file with HTTP Range resume, verifies Content-Type,
 * free disk space, and full byte size before promoting to the final audio file so an
 * incomplete or corrupt download is never marked as completed.
 */
class AudioDownloadWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val audioId = inputData.getString(KEY_AUDIO_ID)
            ?: return Result.failure(workDataOf(KEY_ERROR to "MISSING_AUDIO_ID"))
        val rawUrl = inputData.getString(KEY_REMOTE_URL)?.trim()
            ?: return Result.failure(workDataOf(KEY_ERROR to "MISSING_URL"))

        val remoteUrl = if (rawUrl.startsWith("http://dhammadownload.com/") || rawUrl.startsWith("http://www.dhammadownload.com/")) {
            rawUrl.replaceFirst("http://", "https://")
        } else {
            rawUrl
        }
        if (!remoteUrl.startsWith("https://")) {
            return Result.failure(workDataOf(KEY_ERROR to "INVALID_URL_SCHEME"))
        }

        val targetDir = File(applicationContext.filesDir, "dhamma_offline").apply { mkdirs() }
        val stat = StatFs(targetDir.path)
        val availableBytes = stat.availableBlocksLong * stat.blockSizeLong
        if (availableBytes < MIN_FREE_BYTES) {
            return Result.failure(workDataOf(KEY_ERROR to "LOW_STORAGE"))
        }

        val safeId = audioId.replace(Regex("[^a-zA-Z0-9_-]"), "")
        if (safeId.isEmpty()) {
            return Result.failure(workDataOf(KEY_ERROR to "INVALID_AUDIO_ID"))
        }

        val ext = detectExtension(remoteUrl)
        val finalFile = File(targetDir, "$safeId.$ext")
        val partFile = File(targetDir, "$safeId.$ext.part")

        if (finalFile.exists() && finalFile.length() >= MIN_VALID_AUDIO_BYTES) {
            return Result.success(
                workDataOf(
                    KEY_LOCAL_PATH to finalFile.absolutePath,
                    KEY_BYTES to finalFile.length()
                )
            )
        }

        val existingBytes = if (partFile.exists()) partFile.length() else 0L

        val conn = (URL(remoteUrl).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15_000
            readTimeout = 30_000
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "DhammaAudioPro/1.0 (Android Offline Download)")
            if (existingBytes > 0L) {
                setRequestProperty("Range", "bytes=$existingBytes-")
            }
        }

        return try {
            val code = conn.responseCode
            if (code == HttpURLConnection.HTTP_NOT_FOUND || code == HttpURLConnection.HTTP_FORBIDDEN) {
                partFile.delete()
                return Result.failure(workDataOf(KEY_ERROR to "HTTP_$code"))
            }
            val append = code == HttpURLConnection.HTTP_PARTIAL && existingBytes > 0L
            if (code != HttpURLConnection.HTTP_OK && code != HttpURLConnection.HTTP_PARTIAL) {
                return Result.retry()
            }

            val contentType = (conn.contentType ?: "audio/mpeg").lowercase()
            if (contentType.contains("text/html") ||
                contentType.contains("application/json") ||
                contentType.contains("text/plain") ||
                contentType.contains("application/xml")
            ) {
                partFile.delete()
                return Result.failure(workDataOf(KEY_ERROR to "INVALID_AUDIO_TYPE"))
            }

            val contentLength = conn.contentLengthLong
            val expectedTotal = when {
                append && contentLength > 0L -> existingBytes + contentLength
                !append && contentLength > 0L -> contentLength
                else -> -1L
            }

            if (expectedTotal > 0L) {
                val needed = (expectedTotal - (if (append) existingBytes else 0L)).coerceAtLeast(0L)
                if (availableBytes - needed < SAFETY_BUFFER_BYTES) {
                    return Result.failure(workDataOf(KEY_ERROR to "LOW_STORAGE"))
                }
            }

            var downloaded = if (append) existingBytes else 0L
            var lastEmitPct = -1

            conn.inputStream.use { input ->
                FileOutputStream(partFile, append).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    var read: Int
                    while (input.read(buffer).also { read = it } != -1) {
                        if (isStopped) return Result.retry()
                        output.write(buffer, 0, read)
                        downloaded += read
                        if (expectedTotal > 0L) {
                            val pct = ((downloaded * 100L) / expectedTotal).toInt().coerceIn(0, 99)
                            if (pct != lastEmitPct) {
                                lastEmitPct = pct
                                setProgress(
                                    workDataOf(
                                        KEY_PROGRESS to pct,
                                        KEY_BYTES to downloaded,
                                        KEY_TOTAL_BYTES to expectedTotal
                                    )
                                )
                            }
                        }
                    }
                    output.fd.sync()
                }
            }

            val actualSize = partFile.length()
            if (actualSize < MIN_VALID_AUDIO_BYTES) {
                partFile.delete()
                return Result.failure(workDataOf(KEY_ERROR to "EMPTY_OR_CORRUPT_FILE"))
            }
            if (expectedTotal > 0L && actualSize < expectedTotal) {
                return Result.retry()
            }

            val isExplicitAudioMime = contentType.startsWith("audio/") || contentType.contains("ogg")
            if (!looksLikeValidAudioHeader(partFile) && !isExplicitAudioMime) {
                partFile.delete()
                return Result.failure(workDataOf(KEY_ERROR to "INVALID_AUDIO_HEADER"))
            }

            if (finalFile.exists()) finalFile.delete()
            if (!partFile.renameTo(finalFile) || !finalFile.exists() || finalFile.length() != actualSize) {
                return Result.failure(workDataOf(KEY_ERROR to "FILE_COMMIT_FAILED"))
            }

            setProgress(
                workDataOf(
                    KEY_PROGRESS to 100,
                    KEY_BYTES to actualSize,
                    KEY_TOTAL_BYTES to actualSize
                )
            )
            Result.success(
                workDataOf(
                    KEY_LOCAL_PATH to finalFile.absolutePath,
                    KEY_BYTES to actualSize
                )
            )
        } catch (_: Exception) {
            Result.retry()
        } finally {
            conn.disconnect()
        }
    }

    private fun detectExtension(url: String): String {
        val clean = url.substringBefore('?').substringBefore('#').lowercase()
        return when {
            clean.endsWith(".m4a") -> "m4a"
            clean.endsWith(".wav") -> "wav"
            clean.endsWith(".ogg") -> "ogg"
            else -> "mp3"
        }
    }

    private fun looksLikeValidAudioHeader(file: File): Boolean {
        val head = ByteArray(16)
        val count = try {
            file.inputStream().use { it.read(head) }
        } catch (_: Exception) {
            return false
        }
        if (count < 4) return false
        val ascii = String(head, 0, count, Charsets.US_ASCII).trimStart().lowercase()
        if (ascii.startsWith("<!doctype") || ascii.startsWith("<html") || ascii.startsWith("<?xml") || ascii.startsWith("{")) {
            return false
        }
        val b0 = head[0].toInt() and 0xFF
        val b1 = head[1].toInt() and 0xFF
        val b2 = head[2].toInt() and 0xFF
        val b3 = head[3].toInt() and 0xFF
        if (b0 == 0x49 && b1 == 0x44 && b2 == 0x33) return true // ID3 (MP3)
        if (b0 == 0xFF && (b1 and 0xE0) == 0xE0) return true // MPEG / ADTS AAC sync
        if (b0 == 0x4F && b1 == 0x67 && b2 == 0x67 && b3 == 0x53) return true // OggS
        if (b0 == 0x52 && b1 == 0x49 && b2 == 0x46 && b3 == 0x46) return true // RIFF (WAV)
        if (b0 == 0x66 && b1 == 0x4C && b2 == 0x61 && b3 == 0x43) return true // fLaC
        if (count >= 8 && head[4].toInt() == 0x66 && head[5].toInt() == 0x74 && head[6].toInt() == 0x79 && head[7].toInt() == 0x70) {
            return true // MP4 / M4A ftyp
        }
        return false
    }

    companion object {
        const val KEY_AUDIO_ID = "audio_id"
        const val KEY_REMOTE_URL = "remote_url"
        const val KEY_PROGRESS = "progress"
        const val KEY_BYTES = "bytes_downloaded"
        const val KEY_TOTAL_BYTES = "total_bytes"
        const val KEY_LOCAL_PATH = "local_path"
        const val KEY_ERROR = "error"
        private const val MIN_FREE_BYTES = 120L * 1024L * 1024L
        private const val SAFETY_BUFFER_BYTES = 32L * 1024L * 1024L
        private const val MIN_VALID_AUDIO_BYTES = 1024L
    }
}
