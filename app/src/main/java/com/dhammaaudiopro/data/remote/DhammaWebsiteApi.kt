package com.dhammaaudiopro.data.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class WebsiteSayadawDto(
    val id: String,
    val name: String,
    val englishSlug: String,
    val photoUrl: String,
    val sourceId: String,
    val sourceName: String,
    val language: String,
    val featured: Boolean,
    val totalAudioCount: Int,
    val lastSyncedAt: Long
)

data class WebsiteAudioDto(
    val id: String,
    val title: String,
    val teacherId: String,
    val teacherName: String,
    val section: String?,
    val categoryId: String,
    val categoryName: String,
    val audioUrl: String,
    val coverUrl: String,
    val durationSec: Int,
    val format: String,
    val sourceId: String,
    val sourceName: String,
    val createdAt: Long
)

/**
 * HTTP JSON sync client connecting the Android app to the live Website catalog API
 * (`https://dhamma-audio-pro.ai.studio/api/library/...`).
 * Newly published Sayadaws or Dhamma talks on the website automatically sync into Room
 * without needing a new APK release.
 */
object DhammaWebsiteApi {
    const val BASE_URL = "https://dhamma-audio-pro.ai.studio"
    private const val CONNECT_TIMEOUT_MS = 10_000
    private const val READ_TIMEOUT_MS = 15_000
    private const val USER_AGENT = "DhammaAudioPro/1.0 (Android Native Sync)"

    private val PLAYABLE_EXT_RE = Regex("\\.(mp3|m4a|wav|ogg|aac|flac)(?:$|[?#])", RegexOption.IGNORE_CASE)
    private val PLAYABLE_VIDEO_EXT_RE = Regex("\\.(mp4|m4v|webm|mkv)(?:$|[?#])", RegexOption.IGNORE_CASE)
    private val PLAYABLE_PDF_EXT_RE = Regex("\\.(pdf)(?:$|[?#])", RegexOption.IGNORE_CASE)

    fun isPlayableAudioUrl(rawUrl: String): Boolean {
        val clean = rawUrl.trim()
        return clean.startsWith("https://", ignoreCase = true) && PLAYABLE_EXT_RE.containsMatchIn(clean)
    }

    fun isPlayableVideoUrl(rawUrl: String): Boolean {
        val clean = rawUrl.trim()
        return clean.startsWith("https://", ignoreCase = true) && PLAYABLE_VIDEO_EXT_RE.containsMatchIn(clean)
    }

    fun isPlayablePdfUrl(rawUrl: String): Boolean {
        val clean = rawUrl.trim()
        return clean.startsWith("https://", ignoreCase = true) && PLAYABLE_PDF_EXT_RE.containsMatchIn(clean)
    }

    fun resolveWebsiteMediaUrl(rawUrl: String): String {
        val clean = rawUrl.trim()
        if (clean.isEmpty()) return ""
        return when {
            clean.startsWith("https://", ignoreCase = true) -> normalizeAudioStreamUrl(clean)
            clean.startsWith("http://dhammadownload.com/", ignoreCase = true) ||
                clean.startsWith("http://www.dhammadownload.com/", ignoreCase = true) ->
                normalizeAudioStreamUrl(clean)
            clean.startsWith("/") -> "$BASE_URL$clean"
            else -> clean
        }
    }

    fun normalizeAudioStreamUrl(rawUrl: String): String {
        val clean = rawUrl.trim()
        if (clean.isEmpty()) return ""
        val upgraded = if (
            clean.startsWith("http://dhammadownload.com/", ignoreCase = true) ||
            clean.startsWith("http://www.dhammadownload.com/", ignoreCase = true)
        ) {
            "https://" + clean.substringAfter("://")
        } else {
            clean
        }
        val spaceEncoded = upgraded.replace(" ", "%20")
        return try {
            val uri = java.net.URI(spaceEncoded)
            if (uri.scheme != null && uri.host != null) {
                uri.toASCIIString()
            } else {
                spaceEncoded
            }
        } catch (_: Exception) {
            spaceEncoded
        }
    }

    data class PaginatedAudioPage(
        val page: Int,
        val totalPages: Int,
        val total: Int,
        val items: List<WebsiteAudioDto>
    )

    suspend fun fetchAllSayadaws(pageSize: Int = 100, maxPages: Int = 20): List<WebsiteSayadawDto> =
        withContext(Dispatchers.IO) {
            val collected = mutableListOf<WebsiteSayadawDto>()
            var page = 1
            var totalPages = 1
            while (page <= totalPages && page <= maxPages) {
                val json = getJson("$BASE_URL/api/library/sayadaws?page=$page&pageSize=$pageSize")
                    ?: break
                totalPages = json.optInt("totalPages", 1).coerceAtLeast(1)
                val items = json.optJSONArray("items") ?: break
                for (i in 0 until items.length()) {
                    val obj = items.optJSONObject(i) ?: continue
                    parseSayadaw(obj)?.let { collected.add(it) }
                }
                if (items.length() == 0) break
                page += 1
            }
            collected
        }

    suspend fun fetchOverviewAudios(): List<WebsiteAudioDto> = withContext(Dispatchers.IO) {
        val json = getJson("$BASE_URL/api/library/overview") ?: return@withContext emptyList()
        val list = mutableListOf<WebsiteAudioDto>()
        json.optJSONObject("heroTalk")?.let { obj ->
            parseAudio(obj)?.let { list.add(it) }
        }
        parseAudioArray(json.optJSONArray("latestAudios"), list)
        parseAudioArray(json.optJSONArray("popularAudios"), list)
        list
    }

    suspend fun fetchAudiosPage(page: Int, pageSize: Int = 100): PaginatedAudioPage? =
        withContext(Dispatchers.IO) {
            val safePage = page.coerceAtLeast(1)
            val safeSize = pageSize.coerceIn(1, 100)
            val json = getJson("$BASE_URL/api/library/audios?page=$safePage&pageSize=$safeSize")
                ?: return@withContext null
            val total = json.optInt("total", 0)
            val totalPages = json.optInt("totalPages", 1).coerceAtLeast(1)
            val list = mutableListOf<WebsiteAudioDto>()
            parseAudioArray(json.optJSONArray("items"), list)
            PaginatedAudioPage(
                page = safePage,
                totalPages = totalPages,
                total = maxOf(total, list.size),
                items = list
            )
        }

    suspend fun fetchSayadawAudios(sayadawId: String, maxPages: Int = 40): Pair<WebsiteSayadawDto?, List<WebsiteAudioDto>> =
        withContext(Dispatchers.IO) {
            val encodedId = URLEncoder.encode(sayadawId, "UTF-8")
            var sayadaw: WebsiteSayadawDto? = null
            val audios = mutableListOf<WebsiteAudioDto>()
            var page = 1
            var totalPages = 1
            while (page <= totalPages && page <= maxPages) {
                val json = getJson("$BASE_URL/api/library/sayadaws/$encodedId?page=$page&pageSize=100")
                    ?: break
                if (sayadaw == null) {
                    json.optJSONObject("sayadaw")?.let { sayadaw = parseSayadaw(it) }
                }
                totalPages = json.optInt("totalPages", 1).coerceAtLeast(1)
                val arr = json.optJSONArray("items") ?: break
                parseAudioArray(arr, audios)
                if (arr.length() == 0) break
                page += 1
            }
            sayadaw to audios
        }

    suspend fun queryAudios(
        categoryId: String = "all",
        query: String = "",
        page: Int = 1,
        pageSize: Int = 40
    ): Pair<List<WebsiteAudioDto>, Int> = withContext(Dispatchers.IO) {
        val params = buildString {
            append("page=").append(page.coerceAtLeast(1))
            append("&pageSize=").append(pageSize.coerceIn(1, 100))
            if (categoryId.isNotBlank() && categoryId != "all") {
                append("&category=").append(URLEncoder.encode(categoryId, "UTF-8"))
            }
            if (query.isNotBlank()) {
                append("&q=").append(URLEncoder.encode(query.trim(), "UTF-8"))
            }
        }
        val json = getJson("$BASE_URL/api/library/audios?$params") ?: return@withContext emptyList<WebsiteAudioDto>() to 0
        val total = json.optInt("total", 0)
        val audios = mutableListOf<WebsiteAudioDto>()
        parseAudioArray(json.optJSONArray("items"), audios)
        audios to maxOf(total, audios.size)
    }

    private fun parseSayadaw(obj: JSONObject): WebsiteSayadawDto? {
        val id = obj.optString("id").trim()
        val name = obj.optString("name").trim()
        if (id.isEmpty() || name.isEmpty()) return null
        return WebsiteSayadawDto(
            id = id,
            name = name,
            englishSlug = obj.optString("englishSlug", "").trim(),
            photoUrl = resolveWebsiteMediaUrl(obj.optString("photoUrl", "")),
            sourceId = obj.optString("sourceId", "dhammadownload-mm").ifBlank { "dhammadownload-mm" },
            sourceName = obj.optString("sourceName", "Dhamma Download").ifBlank { "Dhamma Download" },
            language = obj.optString("language", "my").ifBlank { "my" },
            featured = obj.optBoolean("featured", false),
            totalAudioCount = obj.optInt("totalAudioCount", 0),
            lastSyncedAt = obj.optLong("lastSyncedAt", 0L)
        )
    }

    private fun parseAudioArray(arr: JSONArray?, dest: MutableList<WebsiteAudioDto>) {
        if (arr == null) return
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            parseAudio(obj)?.let { dest.add(it) }
        }
    }

    private fun parseAudio(obj: JSONObject): WebsiteAudioDto? {
        val id = obj.optString("id").trim()
        val title = obj.optString("title").trim()
        val audioUrl = normalizeAudioStreamUrl(obj.optString("audioUrl", ""))
        if (id.isEmpty() || title.isEmpty() || !isPlayableAudioUrl(audioUrl)) {
            return null
        }
        val sectionRaw = obj.optString("section", "").trim()
        return WebsiteAudioDto(
            id = id,
            title = title,
            teacherId = obj.optString("teacherId", "").ifBlank { "unknown" },
            teacherName = obj.optString("teacherName", "").ifBlank { "ဆရာတော်" },
            section = sectionRaw.ifEmpty { null },
            categoryId = obj.optString("categoryId", "cat-discourse").ifBlank { "cat-discourse" },
            categoryName = obj.optString("categoryName", "တရားပွဲအသံဖိုင်များ").ifBlank { "တရားပွဲအသံဖိုင်များ" },
            audioUrl = audioUrl,
            coverUrl = resolveWebsiteMediaUrl(obj.optString("coverUrl", "")),
            durationSec = obj.optInt("durationSec", 0).coerceAtLeast(0),
            format = obj.optString("format", "MP3").ifBlank { "MP3" },
            sourceId = obj.optString("sourceId", "dhammadownload-mm").ifBlank { "dhammadownload-mm" },
            sourceName = obj.optString("sourceName", "Dhamma Download").ifBlank { "Dhamma Download" },
            createdAt = obj.optLong("createdAt", 0L).coerceAtLeast(0L)
        )
    }

    private fun getJson(urlStr: String): JSONObject? {
        var currentUrl = urlStr.trim()
        if (!currentUrl.startsWith("https://", ignoreCase = true)) return null
        var conn: HttpURLConnection? = null
        return try {
            var hop = 0
            while (true) {
                conn?.disconnect()
                val parsed = java.net.URI(currentUrl)
                if (!parsed.scheme.equals("https", ignoreCase = true) || parsed.host.isNullOrBlank()) {
                    return null
                }
                conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                    connectTimeout = CONNECT_TIMEOUT_MS
                    readTimeout = READ_TIMEOUT_MS
                    instanceFollowRedirects = false
                    setRequestProperty("User-Agent", USER_AGENT)
                    setRequestProperty("Accept", "application/json")
                }
                val code = conn.responseCode
                if (code in listOf(301, 302, 303, 307, 308)) {
                    if (hop >= 5) return null
                    val loc = conn.getHeaderField("Location")?.trim() ?: return null
                    val resolved = URL(URL(currentUrl), loc).toString()
                    if (!resolved.startsWith("https://", ignoreCase = true)) return null
                    currentUrl = resolved
                    hop++
                    continue
                }
                if (code !in 200..299) return null
                break
            }
            val activeConn = conn ?: return null
            val maxBytes = 8 * 1024 * 1024
            if (activeConn.contentLengthLong > maxBytes) return null
            val bytes = activeConn.inputStream.buffered(16 * 1024).use { input ->
                val out = java.io.ByteArrayOutputStream(16 * 1024)
                val buf = ByteArray(16 * 1024)
                var total = 0
                while (true) {
                    val read = input.read(buf)
                    if (read <= 0) break
                    total += read
                    if (total > maxBytes) return null
                    out.write(buf, 0, read)
                }
                out.toByteArray()
            }
            JSONObject(String(bytes, Charsets.UTF_8))
        } catch (_: Exception) {
            null
        } finally {
            conn?.disconnect()
        }
    }
}
