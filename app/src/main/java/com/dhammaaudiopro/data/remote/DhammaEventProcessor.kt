package com.dhammaaudiopro.data.remote

import com.dhammaaudiopro.data.model.DhammaEvent
import com.dhammaaudiopro.data.model.EventFilterTab
import com.dhammaaudiopro.data.model.EventLifecycleStatus
import com.dhammaaudiopro.data.model.EventVerificationStatus
import java.net.URI
import java.net.URLDecoder
import java.security.MessageDigest
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Pure Kotlin processor handling URL canonicalization, cross-platform deduplication,
 * strict VERIFIED-only filtering, Asia/Yangon lifecycle state computation, and bilingual search.
 */
object DhammaEventProcessor {
    val YANGON_ZONE: ZoneId = ZoneId.of("Asia/Yangon")

    private val TRACKING_PARAMS = setOf(
        "fbclid", "gclid", "mibextid", "sfnsn", "ref", "feature", "si", "app",
        "__cft__", "__tn__", "utm_source", "utm_medium", "utm_campaign", "utm_term", "utm_content"
    )

    private val DISPLAY_FORMATTER: DateTimeFormatter =
        DateTimeFormatter.ofPattern("dd MMM yyyy · hh:mm a", Locale.ENGLISH)

    fun canonicalizeEventUrl(rawUrl: String): String {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) return ""
        return try {
            val normalizedScheme = when {
                trimmed.startsWith("http://", ignoreCase = true) ||
                    trimmed.startsWith("https://", ignoreCase = true) -> trimmed
                else -> "https://$trimmed"
            }
            val uri = URI(normalizedScheme)
            val host = (uri.host ?: "").lowercase(Locale.ROOT).removePrefix("www.").removePrefix("m.")
            val path = (uri.path ?: "").trimEnd('/')
            val queryParams = parseQueryParams(uri.rawQuery)

            // Normalize all YouTube video / live / shorts URLs to youtube.com/watch?v=<id>
            if (host == "youtu.be" && path.length > 1) {
                val videoId = path.trimStart('/').substringBefore('/')
                if (videoId.isNotBlank()) return "youtube.com/watch?v=$videoId"
            }
            if (host.endsWith("youtube.com")) {
                val watchId = queryParams["v"]?.takeIf { it.isNotBlank() }
                if (watchId != null) return "youtube.com/watch?v=$watchId"
                if (path.startsWith("/live/") || path.startsWith("/shorts/") || path.startsWith("/embed/")) {
                    val videoId = path.trimStart('/').substringAfter('/').substringBefore('/')
                    if (videoId.isNotBlank()) return "youtube.com/watch?v=$videoId"
                }
            }

            // Strip tracking query parameters for Facebook/Website links
            val filteredQuery = queryParams.entries
                .filterNot { (k, _) ->
                    val low = k.lowercase(Locale.ROOT)
                    low in TRACKING_PARAMS || low.startsWith("utm_") || low.startsWith("__cft__")
                }
                .sortedBy { it.key }
                .joinToString("&") { (k, v) -> if (v.isEmpty()) k else "$k=$v" }

            buildString {
                append(host)
                if (path.isNotEmpty()) append(path)
                if (filteredQuery.isNotEmpty()) append('?').append(filteredQuery)
            }
        } catch (_: Exception) {
            trimmed.lowercase(Locale.ROOT)
                .removePrefix("https://")
                .removePrefix("http://")
                .removePrefix("www.")
                .trimEnd('/')
        }
    }

    private fun parseQueryParams(rawQuery: String?): Map<String, String> {
        if (rawQuery.isNullOrBlank()) return emptyMap()
        val result = linkedMapOf<String, String>()
        for (pair in rawQuery.split('&')) {
            if (pair.isBlank()) continue
            val idx = pair.indexOf('=')
            val rawKey = if (idx >= 0) pair.substring(0, idx) else pair
            val rawVal = if (idx >= 0) pair.substring(idx + 1) else ""
            val key = decodeUrlSafe(rawKey).trim()
            val value = decodeUrlSafe(rawVal).trim()
            if (key.isNotEmpty()) {
                result[key] = value
            }
        }
        return result
    }

    private fun decodeUrlSafe(value: String): String = try {
        URLDecoder.decode(value, "UTF-8")
    } catch (_: Exception) {
        value
    }

    fun yangonDateKey(startTimeEpochMs: Long, eventDateText: String = ""): String {
        if (startTimeEpochMs > 0L) {
            val zdt = Instant.ofEpochMilli(startTimeEpochMs).atZone(YANGON_ZONE)
            return zdt.toLocalDate().toString()
        }
        return BilingualSearchMap.normalizeForSearch(eventDateText)
    }

    fun semanticSignature(
        title: String,
        sayadawName: String,
        startTimeEpochMs: Long,
        eventDateText: String = ""
    ): String {
        val normTitle = BilingualSearchMap.compactForSearch(BilingualSearchMap.normalizeForSearch(title))
        val normSayadaw = BilingualSearchMap.compactForSearch(BilingualSearchMap.normalizeForSearch(sayadawName))
        val dateKey = yangonDateKey(startTimeEpochMs, eventDateText)
        return "$normSayadaw|$normTitle|$dateKey"
    }

    fun generateDedupKey(
        liveUrl: String,
        sourceUrl: String,
        title: String,
        sayadawName: String,
        startTimeEpochMs: Long,
        eventDateText: String = ""
    ): String {
        val canonicalPrimary = canonicalizeEventUrl(liveUrl).ifBlank { canonicalizeEventUrl(sourceUrl) }
        val basis = if (canonicalPrimary.isNotBlank()) {
            "url:$canonicalPrimary"
        } else {
            "sem:${semanticSignature(title, sayadawName, startTimeEpochMs, eventDateText)}"
        }
        return sha1Hex(basis).take(20)
    }

    private fun sha1Hex(input: String): String {
        val digest = MessageDigest.getInstance("SHA-1").digest(input.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun computeLifecycleStatus(
        event: DhammaEvent,
        nowEpochMs: Long = System.currentTimeMillis()
    ): EventLifecycleStatus {
        if (event.lifecycleStatus == EventLifecycleStatus.POSTPONED ||
            event.lifecycleStatus == EventLifecycleStatus.CANCELLED
        ) {
            return event.lifecycleStatus
        }

        val startMs = event.startTimeEpochMs
        if (startMs <= 0L) {
            return event.lifecycleStatus
        }

        val effectiveEndMs = if (event.endTimeEpochMs > startMs) {
            event.endTimeEpochMs
        } else {
            startMs + 2L * 3_600_000L
        }

        if (nowEpochMs in startMs..effectiveEndMs) {
            return EventLifecycleStatus.LIVE_NOW
        }
        if (nowEpochMs > effectiveEndMs) {
            return EventLifecycleStatus.COMPLETED
        }

        val zone = runCatching { ZoneId.of(event.timezoneId) }.getOrDefault(YANGON_ZONE)
        val todayYangon: LocalDate = Instant.ofEpochMilli(nowEpochMs).atZone(zone).toLocalDate()
        val eventDateYangon: LocalDate = Instant.ofEpochMilli(startMs).atZone(zone).toLocalDate()

        return when {
            eventDateYangon == todayYangon -> EventLifecycleStatus.TODAY
            eventDateYangon.isAfter(todayYangon) -> EventLifecycleStatus.UPCOMING
            else -> EventLifecycleStatus.COMPLETED
        }
    }

    fun filterPublishedForUsers(events: List<DhammaEvent>): List<DhammaEvent> =
        events.filter { it.verificationStatus == EventVerificationStatus.VERIFIED }

    /**
     * Merges duplicate event records sharing the same dedupKey, canonical live/source URL,
     * or same Sayadaw + Title + Asia/Yangon date, retaining the highest-authority fields.
     */
    fun deduplicateEvents(events: List<DhammaEvent>): List<DhammaEvent> {
        if (events.size <= 1) return events
        val merged = mutableListOf<DhammaEvent>()
        for (candidate in events) {
            val candLive = canonicalizeEventUrl(candidate.liveUrl)
            val candSrc = canonicalizeEventUrl(candidate.sourceUrl)
            val candSem = semanticSignature(
                candidate.title,
                candidate.sayadawName,
                candidate.startTimeEpochMs,
                candidate.eventDateText
            )

            val matchIdx = merged.indexOfFirst { existing ->
                val exLive = canonicalizeEventUrl(existing.liveUrl)
                val exSrc = canonicalizeEventUrl(existing.sourceUrl)
                val exSem = semanticSignature(
                    existing.title,
                    existing.sayadawName,
                    existing.startTimeEpochMs,
                    existing.eventDateText
                )
                (candidate.dedupKey.isNotBlank() && candidate.dedupKey == existing.dedupKey) ||
                    (candLive.isNotBlank() && (candLive == exLive || candLive == exSrc)) ||
                    (candSrc.isNotBlank() && (candSrc == exSrc || candSrc == exLive)) ||
                    (candidate.title.isNotBlank() && candidate.sayadawName.isNotBlank() &&
                        (candidate.startTimeEpochMs > 0L || candidate.eventDateText.isNotBlank()) &&
                        candSem == exSem)
            }

            if (matchIdx < 0) {
                merged.add(candidate)
            } else {
                merged[matchIdx] = mergePair(merged[matchIdx], candidate)
            }
        }
        return merged
    }

    private fun statusRank(status: EventVerificationStatus): Int = when (status) {
        EventVerificationStatus.VERIFIED -> 4
        EventVerificationStatus.PENDING -> 3
        EventVerificationStatus.HIDDEN -> 2
        EventVerificationStatus.REJECTED -> 1
    }

    private fun mergePair(a: DhammaEvent, b: DhammaEvent): DhammaEvent {
        val primary = if (statusRank(b.verificationStatus) > statusRank(a.verificationStatus)) b else a
        val secondary = if (primary === a) b else a
        return primary.copy(
            dedupKey = primary.dedupKey.ifBlank { secondary.dedupKey },
            eventDateText = primary.eventDateText.ifBlank { secondary.eventDateText },
            startTimeEpochMs = if (primary.startTimeEpochMs > 0L) primary.startTimeEpochMs else secondary.startTimeEpochMs,
            endTimeEpochMs = if (primary.endTimeEpochMs > 0L) primary.endTimeEpochMs else secondary.endTimeEpochMs,
            location = primary.location.ifBlank { secondary.location },
            organizer = primary.organizer.ifBlank { secondary.organizer },
            description = if (primary.description.length >= secondary.description.length) {
                primary.description
            } else {
                secondary.description
            },
            posterUrl = primary.posterUrl.ifBlank { secondary.posterUrl },
            sourcePageName = primary.sourcePageName.ifBlank { secondary.sourcePageName },
            sourceUrl = primary.sourceUrl.ifBlank { secondary.sourceUrl },
            liveUrl = primary.liveUrl.ifBlank { secondary.liveUrl },
            pinned = primary.pinned || secondary.pinned,
            reminderEnabled = primary.reminderEnabled || secondary.reminderEnabled,
            updatedAt = maxOf(primary.updatedAt, secondary.updatedAt)
        )
    }

    fun filterAndSearchEvents(
        events: List<DhammaEvent>,
        filterTab: EventFilterTab,
        query: String,
        nowEpochMs: Long = System.currentTimeMillis()
    ): List<DhammaEvent> {
        val withComputedLifecycle = events.map { event ->
            event.copy(lifecycleStatus = computeLifecycleStatus(event, nowEpochMs))
        }

        val tabFiltered = when (filterTab) {
            EventFilterTab.ALL -> withComputedLifecycle
            EventFilterTab.LIVE_NOW -> withComputedLifecycle.filter { it.lifecycleStatus == EventLifecycleStatus.LIVE_NOW }
            EventFilterTab.TODAY -> withComputedLifecycle.filter {
                it.lifecycleStatus == EventLifecycleStatus.TODAY || it.lifecycleStatus == EventLifecycleStatus.LIVE_NOW
            }
            EventFilterTab.UPCOMING -> withComputedLifecycle.filter {
                it.lifecycleStatus == EventLifecycleStatus.UPCOMING || it.lifecycleStatus == EventLifecycleStatus.POSTPONED
            }
            EventFilterTab.COMPLETED -> withComputedLifecycle.filter {
                it.lifecycleStatus == EventLifecycleStatus.COMPLETED || it.lifecycleStatus == EventLifecycleStatus.CANCELLED
            }
        }

        val expanded = BilingualSearchMap.expandSearchQuery(query)
        val searched = if (expanded.normalized.isEmpty()) {
            tabFiltered
        } else {
            tabFiltered.filter { event ->
                val hay = BilingualSearchMap.normalizeForSearch(
                    "${event.title} ${event.sayadawName} ${event.location} ${event.organizer} " +
                        "${event.description} ${event.sourcePageName} ${event.eventDateText}"
                )
                BilingualSearchMap.matchesNormalized(
                    expanded = expanded,
                    hayNorm = hay,
                    hayCompact = BilingualSearchMap.compactForSearch(hay)
                )
            }
        }

        return searched.sortedWith(
            compareByDescending<DhammaEvent> { it.pinned }
                .thenBy { lifecycleSortPriority(it.lifecycleStatus) }
                .thenBy { event ->
                    when (event.lifecycleStatus) {
                        EventLifecycleStatus.COMPLETED, EventLifecycleStatus.CANCELLED -> -event.startTimeEpochMs
                        else -> if (event.startTimeEpochMs > 0L) event.startTimeEpochMs else Long.MAX_VALUE
                    }
                }
                .thenByDescending { it.updatedAt }
        )
    }

    private fun lifecycleSortPriority(status: EventLifecycleStatus): Int = when (status) {
        EventLifecycleStatus.LIVE_NOW -> 0
        EventLifecycleStatus.TODAY -> 1
        EventLifecycleStatus.UPCOMING -> 2
        EventLifecycleStatus.POSTPONED -> 3
        EventLifecycleStatus.COMPLETED -> 4
        EventLifecycleStatus.CANCELLED -> 5
    }

    fun formatMyanmarDateTime(
        startTimeEpochMs: Long,
        fallbackText: String = "",
        timezoneId: String = "Asia/Yangon"
    ): String {
        if (startTimeEpochMs <= 0L) {
            return fallbackText.ifBlank { "အချိန်စာရင်း စောင့်ဆိုင်းဆဲ" }
        }
        val zone = runCatching { ZoneId.of(timezoneId) }.getOrDefault(YANGON_ZONE)
        val zdt: ZonedDateTime = Instant.ofEpochMilli(startTimeEpochMs).atZone(zone)
        return "${zdt.format(DISPLAY_FORMATTER)} (MMT)"
    }
}
