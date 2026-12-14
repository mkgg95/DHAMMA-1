package com.dhammaaudiopro.worker

import android.content.Context
import android.os.StatFs
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.dhammaaudiopro.data.local.DhammaDatabase
import java.io.BufferedInputStream
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit

/**
 * WorkManager worker for persistent, verified offline Dhamma audio downloads inside
 * `filesDir/dhamma_offline` with atomic `.part` HTTP Range resume and Room progress updates.
 */
class AudioDownloadWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val rawAudioId = inputData.getString(KEY_AUDIO_ID)
            ?: return Result.failure(workDataOf(KEY_ERROR to "MISSING_AUDIO_ID"))
        val rawUrl = inputData.getString(KEY_REMOTE_URL)?.trim()
            ?: return Result.failure(workDataOf(KEY_ERROR to "MISSING_URL"))

        val downloadDao = DhammaDatabase.getInstance(applicationContext).downloadDao()

        val upgraded = if (
            rawUrl.startsWith("http://dhammadownload.com/", ignoreCase = true) ||
            rawUrl.startsWith("http://www.dhammadownload.com/", ignoreCase = true)
        ) {
            "https://" + rawUrl.substringAfter("://")
        } else {
            rawUrl
        }
        val remoteUrl = upgraded.replace(" ", "%20")
        if (!remoteUrl.startsWith("https://", ignoreCase = true)) {
            downloadDao.updateState(rawAudioId, "failed", 0, 0L, 0L, "", "HTTPS URL မဟုတ်ပါ")
            return Result.failure(workDataOf(KEY_ERROR to "INVALID_URL_SCHEME"))
        }

        val targetDir = File(applicationContext.filesDir, "dhamma_offline").apply { mkdirs() }
        val stat = StatFs(targetDir.path)
        val availableBytes = stat.availableBlocksLong * stat.blockSizeLong
        if (availableBytes < MIN_FREE_BYTES) {
            downloadDao.updateState(rawAudioId, "failed", 0, 0L, 0L, "", "ဖုန်းသိုလှောင်မှု မလုံလောက်ပါ")
            return Result.failure(workDataOf(KEY_ERROR to "LOW_STORAGE"))
        }

        val safeId = rawAudioId.replace(Regex("[^a-zA-Z0-9_-]"), "")
        if (safeId.isEmpty()) {
            return Result.failure(workDataOf(KEY_ERROR to "INVALID_AUDIO_ID"))
        }

        val ext = detectExtension(remoteUrl)
        val finalFile = File(targetDir, "$safeId.$ext")
        val partFile = File(targetDir, "$safeId.$ext.part")

        if (finalFile.exists() && finalFile.length() >= MIN_VALID_AUDIO_BYTES) {
            val size = finalFile.length()
            downloadDao.updateState(rawAudioId, "completed", 100, size, size, finalFile.absolutePath, null)
            return Result.success(workDataOf(KEY_LOCAL_PATH to finalFile.absolutePath, KEY_BYTES to size))
        }

        val existingBytes = if (partFile.exists()) partFile.length() else 0L

        return downloadSemaphore.withPermit {
            if (isStopped) return@withPermit Result.retry()

            val conn = try {
                openAudioConnection(remoteUrl, existingBytes)
            } catch (_: Exception) {
                return@withPermit if (runAttemptCount >= 2) {
                    downloadDao.updateState(rawAudioId, "failed", 0, partFile.length(), 0L, "", "ကွန်ရက်ချိတ်ဆက်မှု မအောင်မြင်ပါ")
                    Result.failure(workDataOf(KEY_ERROR to "NETWORK_ERROR"))
                } else {
                    Result.retry()
                }
            }

            try {
                val code = conn.responseCode
                if (code == HttpURLConnection.HTTP_NOT_FOUND || code == HttpURLConnection.HTTP_FORBIDDEN) {
                    partFile.delete()
                    downloadDao.updateState(rawAudioId, "failed", 0, 0L, 0L, "", "ဖိုင်မတွေ့ရှိပါ")
                    return@withPermit Result.failure(workDataOf(KEY_ERROR to "HTTP_$code"))
                }
                if (code == 416) {
                    // Range Not Satisfiable (stale .part file larger than remote size or server mismatch):
                    // clear partial file so the retry downloads cleanly from byte 0.
                    partFile.delete()
                    downloadDao.updateState(rawAudioId, "downloading", 0, 0L, 0L, "", null)
                    return@withPermit Result.retry()
                }
                val append = code == HttpURLConnection.HTTP_PARTIAL && existingBytes > 0L
                if (code != HttpURLConnection.HTTP_OK && code != HttpURLConnection.HTTP_PARTIAL) {
                    return@withPermit Result.retry()
                }

                val contentType = (conn.contentType ?: "audio/mpeg").lowercase()
                if (contentType.contains("text/html") ||
                    contentType.contains("application/json") ||
                    contentType.contains("text/plain") ||
                    contentType.contains("application/xml")
                ) {
                    partFile.delete()
                    downloadDao.updateState(rawAudioId, "failed", 0, 0L, 0L, "", "အသံဖိုင်အမျိုးအစား မမှန်ကန်ပါ")
                    return@withPermit Result.failure(workDataOf(KEY_ERROR to "INVALID_AUDIO_TYPE"))
                }

                val contentLength = conn.contentLengthLong
                val expectedTotal = when {
                    append && contentLength > 0L -> existingBytes + contentLength
                    !append && contentLength > 0L -> contentLength
                    else -> -1L
                }

                if (expectedTotal > MAX_AUDIO_DOWNLOAD_BYTES) {
                    partFile.delete()
                    downloadDao.updateState(rawAudioId, "failed", 0, 0L, expectedTotal, "", "ဖိုင်အရွယ်အစား ကြီးမားလွန်းပါသည်")
                    return@withPermit Result.failure(workDataOf(KEY_ERROR to "FILE_TOO_LARGE"))
                }

                if (expectedTotal > 0L) {
                    val needed = (expectedTotal - (if (append) existingBytes else 0L)).coerceAtLeast(0L)
                    if (availableBytes - needed < SAFETY_BUFFER_BYTES) {
                        downloadDao.updateState(rawAudioId, "failed", 0, existingBytes, expectedTotal, "", "ဖုန်းသိုလှောင်မှု မလုံလောက်ပါ")
                        return@withPermit Result.failure(workDataOf(KEY_ERROR to "LOW_STORAGE"))
                    }
                }

                var downloaded = if (append) existingBytes else 0L
                var lastEmitPct = -1
                var lastDbEmitTime = 0L

                BufferedInputStream(conn.inputStream, IO_BUFFER_BYTES).use { input ->
                    FileOutputStream(partFile, append).use { output ->
                        val buffer = ByteArray(IO_BUFFER_BYTES)
                        var read: Int
                        while (input.read(buffer).also { read = it } != -1) {
                            if (isStopped) {
                                val pct = if (expectedTotal > 0L) ((downloaded * 100L) / expectedTotal).toInt().coerceIn(0, 99) else 0
                                downloadDao.updateState(rawAudioId, "paused", pct, downloaded, expectedTotal.coerceAtLeast(0L), "", null)
                                return@withPermit Result.retry()
                            }
                            if (downloaded + read > MAX_AUDIO_DOWNLOAD_BYTES) {
                                throw IOException("Audio file exceeds maximum allowed size")
                            }
                            output.write(buffer, 0, read)
                            downloaded += read
                            val now = System.currentTimeMillis()
                            if (expectedTotal > 0L) {
                                val pct = ((downloaded * 100L) / expectedTotal).toInt().coerceIn(0, 99)
                                if (pct != lastEmitPct && (pct - lastEmitPct >= 3 || now - lastDbEmitTime > 750L)) {
                                    lastEmitPct = pct
                                    lastDbEmitTime = now
                                    downloadDao.updateState(rawAudioId, "downloading", pct, downloaded, expectedTotal, "", null)
                                }
                            } else if (now - lastDbEmitTime > 1000L) {
                                lastDbEmitTime = now
                                downloadDao.updateState(rawAudioId, "downloading", 10, downloaded, 0L, "", null)
                            }
                        }
                        output.fd.sync()
                    }
                }

                val actualSize = partFile.length()
                if (actualSize < MIN_VALID_AUDIO_BYTES) {
                    partFile.delete()
                    downloadDao.updateState(rawAudioId, "failed", 0, 0L, 0L, "", "အသံဖိုင် ပျက်စီးနေပါသည်")
                    return@withPermit Result.failure(workDataOf(KEY_ERROR to "EMPTY_OR_CORRUPT_FILE"))
                }
                if (expectedTotal > 0L && actualSize < expectedTotal) {
                    return@withPermit Result.retry()
                }

                val isExplicitAudioMime = contentType.startsWith("audio/") || contentType.contains("ogg")
                if (!looksLikeValidAudioHeader(partFile) && !isExplicitAudioMime) {
                    partFile.delete()
                    downloadDao.updateState(rawAudioId, "failed", 0, 0L, 0L, "", "အသံဖိုင်အစစ် မဟုတ်ပါ")
                    return@withPermit Result.failure(workDataOf(KEY_ERROR to "INVALID_AUDIO_HEADER"))
                }

                if (finalFile.exists()) finalFile.delete()
                if (!partFile.renameTo(finalFile) || !finalFile.exists() || finalFile.length() != actualSize) {
                    downloadDao.updateState(rawAudioId, "failed", 0, actualSize, actualSize, "", "ဖိုင်သိမ်းဆည်း၍ မရပါ")
                    return@withPermit Result.failure(workDataOf(KEY_ERROR to "FILE_COMMIT_FAILED"))
                }

                downloadDao.updateState(rawAudioId, "completed", 100, actualSize, actualSize, finalFile.absolutePath, null)
                Result.success(workDataOf(KEY_LOCAL_PATH to finalFile.absolutePath, KEY_BYTES to actualSize))
            } catch (e: Exception) {
                if (runAttemptCount >= 2) {
                    downloadDao.updateState(rawAudioId, "failed", 0, partFile.length(), 0L, "", "ကွန်ရက်ချိတ်ဆက်မှု မအောင်မြင်ပါ")
                    Result.failure(workDataOf(KEY_ERROR to (e.message ?: "NETWORK_ERROR")))
                } else {
                    Result.retry()
                }
            } finally {
                conn.disconnect()
            }
        }
    }

    private fun openAudioConnection(initialUrl: String, existingBytes: Long): HttpURLConnection {
        var currentUrl = initialUrl
        repeat(5) {
            val parsedUri = URI(currentUrl)
            if (!parsedUri.scheme.equals("https", ignoreCase = true) || parsedUri.host.isNullOrBlank()) {
                throw IOException("Non-HTTPS audio URL blocked")
            }
            val c = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 15_000
                readTimeout = 30_000
                instanceFollowRedirects = false
                setRequestProperty("User-Agent", "DhammaAudioPro/1.0 (Android Offline Download)")
                if (existingBytes > 0L) {
                    setRequestProperty("Range", "bytes=$existingBytes-")
                }
            }
            val code = c.responseCode
            if (code in listOf(301, 302, 303, 307, 308)) {
                val loc = c.getHeaderField("Location")?.trim()
                c.disconnect()
                if (loc.isNullOrEmpty()) {
                    throw IOException("Empty redirect location")
                }
                val resolved = URL(URL(currentUrl), loc).toString()
                val upgraded = if (
                    resolved.startsWith("http://dhammadownload.com/", ignoreCase = true) ||
                    resolved.startsWith("http://www.dhammadownload.com/", ignoreCase = true)
                ) {
                    "https://" + resolved.substringAfter("://")
                } else resolved
                val nextUri = runCatching { URI(upgraded.replace(" ", "%20")) }.getOrNull()
                if (nextUri == null || !nextUri.scheme.equals("https", ignoreCase = true) || nextUri.host.isNullOrBlank()) {
                    throw IOException("Unsafe redirect URL blocked")
                }
                currentUrl = nextUri.toASCIIString()
                return@repeat
            }
            return c
        }
        throw IOException("Too many redirects")
    }

    private fun detectExtension(url: String): String {
        val clean = url.substringBefore('?').substringBefore('#').lowercase()
        return when {
            clean.endsWith(".m4a") -> "m4a"
            clean.endsWith(".aac") -> "aac"
            clean.endsWith(".wav") -> "wav"
            clean.endsWith(".ogg") -> "ogg"
            clean.endsWith(".flac") -> "flac"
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
        if (b0 == 0x49 && b1 == 0x44 && b2 == 0x33) return true
        if (b0 == 0xFF && (b1 and 0xE0) == 0xE0) return true
        if (b0 == 0x4F && b1 == 0x67 && b2 == 0x67 && b3 == 0x53) return true
        if (b0 == 0x52 && b1 == 0x49 && b2 == 0x46 && b3 == 0x46) return true
        if (b0 == 0x66 && b1 == 0x4C && b2 == 0x61 && b3 == 0x43) return true
        if (count >= 8 && head[4].toInt() == 0x66 && head[5].toInt() == 0x74 && head[6].toInt() == 0x79 && head[7].toInt() == 0x70) {
            return true
        }
        return false
    }

    companion object {
        const val KEY_AUDIO_ID = "audio_id"
        const val KEY_REMOTE_URL = "remote_url"
        const val KEY_BYTES = "bytes_downloaded"
        const val KEY_LOCAL_PATH = "local_path"
        const val KEY_ERROR = "error"
        private const val MIN_FREE_BYTES = 100L * 1024L * 1024L
        private const val SAFETY_BUFFER_BYTES = 32L * 1024L * 1024L
        private const val MAX_AUDIO_DOWNLOAD_BYTES = 512L * 1024L * 1024L
        private const val MIN_VALID_AUDIO_BYTES = 1024L
        private const val IO_BUFFER_BYTES = 32 * 1024
        private val downloadSemaphore = Semaphore(2)
    }
}
