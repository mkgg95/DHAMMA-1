package com.dhammaaudiopro.data.remote

import com.dhammaaudiopro.data.model.DhammaEvent
import com.dhammaaudiopro.data.model.EventLifecycleStatus
import com.dhammaaudiopro.data.model.EventSourcePlatform
import com.dhammaaudiopro.data.model.EventVerificationStatus
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import java.time.Instant
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import org.jsoup.Jsoup
import org.jsoup.parser.Parser

/**
 * Standalone-ready Dhamma Live & Events feed parser & optional custom sync client.
 *
 * By default (`defaultEventsSyncUrl() == ""`), DHAMMA AUDIO operates 100% standalone
 * using the local Room database inside the APK with zero dependency on any website
 * or external events server. Only if an Admin explicitly configures a custom JSON feed
 * URL in Admin Settings will `fetchVerifiedEventsResult(customUrl)` pull external events.
 */
object DhammaEventsApi {
    private const val CONNECT_TIMEOUT_MS = 10_000
    private const val READ_TIMEOUT_MS = 15_000
    private const val USER_AGENT = "DhammaAudioPro/1.0 (Android Events Sync)"

    fun defaultEventsSyncUrl(): String = ""

    suspend fun fetchVerifiedEvents(baseUrl: String = defaultEventsSyncUrl()): List<DhammaEvent> =
        fetchVerifiedEventsResult(baseUrl).getOrDefault(emptyList())

    suspend fun fetchVerifiedEventsResult(baseUrl: String = defaultEventsSyncUrl()): Result<List<DhammaEvent>> =
        withContext(Dispatchers.IO) {
            val cleanBase = baseUrl.trim().trimEnd('/')
            if (cleanBase.isEmpty()) {
                return@withContext Result.success(emptyList())
            }
            val uri = runCatching { URI(cleanBase) }.getOrNull()
                ?: return@withContext Result.failure(IllegalArgumentException("Sync URL Format မမှန်ကန်ပါ"))
            val scheme = (uri.scheme ?: "").lowercase(Locale.ROOT)
            val host = (uri.host ?: "").lowercase(Locale.ROOT)
            val isLoopback = host == "127.0.0.1" || host == "localhost" || host == "::1"
            if (scheme != "https" && !(scheme == "http" && isLoopback)) {
                return@withContext Result.failure(IllegalArgumentException("Sync URL သည် HTTPS လိပ်စာ ဖြစ်ရပါမည်"))
            }

            val body = getText(cleanBase)
                ?: return@withContext Result.failure(IllegalStateException("Custom Sync Feed unavailable"))
            val parsed = parseEventsPayload(body)
            val verifiedOnly = DhammaEventProcessor.filterPublishedForUsers(parsed)
            Result.success(DhammaEventProcessor.deduplicateEvents(verifiedOnly))
        }

    fun parseEventsPayload(rawJson: String): List<DhammaEvent> {
        val trimmed = rawJson.trim()
        if (trimmed.isEmpty()) return emptyList()
        return try {
            val array = if (trimmed.startsWith("[")) {
                JSONArray(trimmed)
            } else {
                val root = JSONObject(trimmed)
                root.optJSONArray("items")
                    ?: root.optJSONArray("events")
                    ?: root.optJSONArray("data")
                    ?: return emptyList()
            }
            val result = mutableListOf<DhammaEvent>()
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                parseEventJson(obj)?.let { result.add(it) }
            }
            result
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun parseEventJson(obj: JSONObject): DhammaEvent? {
        val id = obj.optString("id").trim()
        val title = obj.optString("title").trim()
        if (title.isEmpty()) return null

        val sayadawName = obj.optString("sayadawName")
            .ifBlank { obj.optString("teacherName") }
            .ifBlank { obj.optString("speaker") }
            .trim()
            .ifBlank { "ဆရာတော်" }

        val startMs = parseTimestamp(obj, "startTimeEpochMs", "startTime", "startsAt", "eventDateIso")
        val endMs = parseTimestamp(obj, "endTimeEpochMs", "endTime", "endsAt")
        val eventDateText = obj.optString("eventDateText").ifBlank { obj.optString("dateText") }.trim()

        val sourceUrl = sanitizeHttpsUrl(obj.optString("sourceUrl"))
        val liveUrl = sanitizeHttpsUrl(obj.optString("liveUrl").ifBlank { obj.optString("watchUrl") })
        val posterUrl = sanitizeHttpsUrl(
            DhammaWebsiteApi.resolveWebsiteMediaUrl(
                obj.optString("posterUrl").ifBlank { obj.optString("imageUrl") }
            )
        )
        val sayadawPhotoUrl = sanitizeHttpsUrl(
            DhammaWebsiteApi.resolveWebsiteMediaUrl(obj.optString("sayadawPhotoUrl"))
        )
        val categoryName = obj.optString("categoryName").trim().ifBlank { "ဓမ္မသဘင်" }

        val dedupKey = obj.optString("dedupKey").trim().ifBlank {
            DhammaEventProcessor.generateDedupKey(
                liveUrl = liveUrl,
                sourceUrl = sourceUrl,
                title = title,
                sayadawName = sayadawName,
                startTimeEpochMs = startMs,
                eventDateText = eventDateText
            )
        }

        val resolvedId = id.ifBlank { "evt_$dedupKey" }
        val verification = parseVerificationStatus(obj.optString("verificationStatus", obj.optString("status", "")))
        val lifecycle = parseLifecycleStatus(obj.optString("lifecycleStatus", ""))
        val platform = parsePlatform(obj.optString("sourcePlatform", obj.optString("platform", "")))

        return DhammaEvent(
            id = resolvedId,
            dedupKey = dedupKey,
            title = title,
            sayadawName = sayadawName,
            sayadawPhotoUrl = sayadawPhotoUrl,
            categoryName = categoryName,
            eventDateText = eventDateText,
            startTimeEpochMs = startMs,
            endTimeEpochMs = endMs,
            timezoneId = obj.optString("timezoneId", "Asia/Yangon").ifBlank { "Asia/Yangon" },
            location = obj.optString("location").trim(),
            organizer = obj.optString("organizer").trim(),
            description = obj.optString("description").trim(),
            posterUrl = posterUrl,
            sourcePlatform = platform,
            sourcePageName = obj.optString("sourcePageName").trim(),
            sourceUrl = sourceUrl,
            liveUrl = liveUrl,
            verificationStatus = verification,
            lifecycleStatus = lifecycle,
            pinned = obj.optBoolean("pinned", false),
            discoveredAt = parseTimestamp(obj, "discoveredAt"),
            updatedAt = parseTimestamp(obj, "updatedAt").let { if (it > 0L) it else System.currentTimeMillis() }
        )
    }

    /**
     * Parses a public YouTube Atom/RSS feed returned by a configured channel source.
     * Results always default to VerificationStatus = PENDING until Admin approves.
     */
    fun parsePublicYouTubeFeedXml(xml: String, channelTitle: String): List<DhammaEvent> {
        if (xml.isBlank()) return emptyList()
        return try {
            val doc = Jsoup.parse(xml, "", Parser.xmlParser())
            val entries = doc.select("entry")
            val dhammaKeywords = listOf("တရား", "ဓမ္မ", "live", "dhamma", "sayadaw", "ဆရာတော်", "ပရိတ်", "ဝိပဿနာ")
            val out = mutableListOf<DhammaEvent>()
            for (entry in entries) {
                val title = entry.selectFirst("title")?.text()?.trim().orEmpty()
                val link = entry.selectFirst("link[href]")?.attr("href")?.trim().orEmpty()
                val published = entry.selectFirst("published")?.text()?.trim().orEmpty()
                val thumb = entry.selectFirst("media|thumbnail, thumbnail")?.attr("url")?.trim().orEmpty()
                val desc = entry.selectFirst("media|description, description")?.text()?.trim().orEmpty()
                if (title.isEmpty() || link.isEmpty()) continue
                val hay = "$title $desc".lowercase()
                if (dhammaKeywords.none { hay.contains(it) }) continue

                val publishedMs = runCatching { Instant.parse(published).toEpochMilli() }.getOrDefault(0L)
                val safeLink = sanitizeHttpsUrl(link)
                val dedupKey = DhammaEventProcessor.generateDedupKey(
                    liveUrl = safeLink,
                    sourceUrl = safeLink,
                    title = title,
                    sayadawName = channelTitle,
                    startTimeEpochMs = publishedMs,
                    eventDateText = published
                )
                out.add(
                    DhammaEvent(
                        id = "yt_$dedupKey",
                        dedupKey = dedupKey,
                        title = title,
                        sayadawName = channelTitle.ifBlank { "YouTube Dhamma Channel" },
                        eventDateText = published,
                        startTimeEpochMs = publishedMs,
                        posterUrl = sanitizeHttpsUrl(thumb),
                        sourcePlatform = EventSourcePlatform.YOUTUBE,
                        sourcePageName = channelTitle,
                        sourceUrl = safeLink,
                        liveUrl = safeLink,
                        description = desc.take(500),
                        verificationStatus = EventVerificationStatus.PENDING,
                        lifecycleStatus = EventLifecycleStatus.UPCOMING,
                        discoveredAt = System.currentTimeMillis(),
                        updatedAt = System.currentTimeMillis()
                    )
                )
            }
            out
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun parseTimestamp(obj: JSONObject, vararg keys: String): Long {
        for (key in keys) {
            if (!obj.has(key) || obj.isNull(key)) continue
            val numeric = obj.optLong(key, -1L)
            if (numeric > 0L) return numeric
            val text = obj.optString(key, "").trim()
            if (text.isNotEmpty()) {
                val parsed = runCatching { Instant.parse(text).toEpochMilli() }.getOrNull()
                if (parsed != null && parsed > 0L) return parsed
            }
        }
        return 0L
    }

    private fun parseVerificationStatus(raw: String): EventVerificationStatus =
        when (raw.trim().uppercase()) {
            "VERIFIED", "APPROVED", "PUBLISHED" -> EventVerificationStatus.VERIFIED
            "REJECTED" -> EventVerificationStatus.REJECTED
            "HIDDEN", "ARCHIVED" -> EventVerificationStatus.HIDDEN
            else -> EventVerificationStatus.PENDING
        }

    private fun parseLifecycleStatus(raw: String): EventLifecycleStatus =
        when (raw.trim().uppercase()) {
            "LIVE", "LIVE_NOW" -> EventLifecycleStatus.LIVE_NOW
            "TODAY" -> EventLifecycleStatus.TODAY
            "COMPLETED", "ENDED" -> EventLifecycleStatus.COMPLETED
            "POSTPONED" -> EventLifecycleStatus.POSTPONED
            "CANCELLED", "CANCELED" -> EventLifecycleStatus.CANCELLED
            else -> EventLifecycleStatus.UPCOMING
        }

    private fun parsePlatform(raw: String): EventSourcePlatform =
        when (raw.trim().uppercase()) {
            "YOUTUBE", "YT" -> EventSourcePlatform.YOUTUBE
            "FACEBOOK", "FB" -> EventSourcePlatform.FACEBOOK
            else -> EventSourcePlatform.WEBSITE
        }

    private fun sanitizeHttpsUrl(raw: String): String {
        val clean = raw.trim()
        if (clean.isEmpty()) return ""
        return when {
            clean.startsWith("https://", ignoreCase = true) -> clean
            clean.startsWith("http://127.0.0.1", ignoreCase = true) ||
                clean.startsWith("http://localhost", ignoreCase = true) -> clean
            clean.startsWith("http://", ignoreCase = true) -> "https://" + clean.substringAfter("://")
            else -> ""
        }
    }

    private fun isAllowedEndpointUri(uri: URI?): Boolean {
        if (uri == null) return false
        val scheme = (uri.scheme ?: "").lowercase(Locale.ROOT)
        val host = (uri.host ?: "").lowercase(Locale.ROOT)
        if (host.isEmpty()) return false
        val isLoopback = host == "127.0.0.1" || host == "localhost" || host == "::1"
        return scheme == "https" || (scheme == "http" && isLoopback)
    }

    private fun getText(urlStr: String): String? {
        var currentUrl = urlStr.trim()
        var conn: HttpURLConnection? = null
        return try {
            var hop = 0
            while (true) {
                conn?.disconnect()
                val parsed = runCatching { URI(currentUrl) }.getOrNull()
                if (!isAllowedEndpointUri(parsed)) return null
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
                    val nextUri = runCatching { URI(resolved) }.getOrNull()
                    if (!isAllowedEndpointUri(nextUri)) return null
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
            String(bytes, Charsets.UTF_8)
        } catch (_: Exception) {
            null
        } finally {
            conn?.disconnect()
        }
    }
}
