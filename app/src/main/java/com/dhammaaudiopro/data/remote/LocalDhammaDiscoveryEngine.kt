package com.dhammaaudiopro.data.remote

import androidx.room.withTransaction
import com.dhammaaudiopro.data.local.DhammaDatabase
import com.dhammaaudiopro.data.local.DhammaEventEntity
import com.dhammaaudiopro.data.local.DiscoveryLogEntity
import com.dhammaaudiopro.data.local.EventSourceEntity
import com.dhammaaudiopro.data.model.AdminDiscoveryResult
import com.dhammaaudiopro.data.model.DhammaEvent
import com.dhammaaudiopro.data.model.DiscoveryLogEntry
import com.dhammaaudiopro.data.model.EventLifecycleStatus
import com.dhammaaudiopro.data.model.EventSourcePlatform
import com.dhammaaudiopro.data.model.EventVerificationStatus
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import java.time.Instant
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import org.jsoup.Jsoup
import org.jsoup.parser.Parser

/**
 * On-device Dhamma Live & Event discovery engine running directly inside the Android APK.
 * Fetches configured YouTube Atom feeds, Monastery RSS 2.0 feeds, JSON feeds, and Schema.org
 * JSON-LD website pages, deduplicates multi-layer, quarantines all discoveries as `PENDING`
 * for explicit Admin review, and persists `discovery_logs` + source health in Room.
 *
 * Zero YouTube/Facebook API keys or secrets are embedded in the APK.
 */
class LocalDhammaDiscoveryEngine(private val db: DhammaDatabase) {

    suspend fun discoverAllActiveSources(): AdminDiscoveryResult = withContext(Dispatchers.IO) {
        val activeSources = db.dhammaEventDao().getAllSourcesOnce().filter { it.active }
        discoverSources(activeSources)
    }

    suspend fun discoverSingleSource(sourceId: String): AdminDiscoveryResult = withContext(Dispatchers.IO) {
        val source = db.dhammaEventDao().getSourceById(sourceId)
            ?: return@withContext AdminDiscoveryResult(
                sourcesChecked = 0,
                fetchedTotal = 0,
                insertedTotal = 0,
                dedupedTotal = 0,
                failedSources = 0,
                logs = emptyList()
            )
        discoverSources(listOf(source))
    }

    suspend fun discoverSources(sources: List<EventSourceEntity>): AdminDiscoveryResult =
        withContext(Dispatchers.IO) {
            if (sources.isEmpty()) {
                return@withContext AdminDiscoveryResult(
                    sourcesChecked = 0,
                    fetchedTotal = 0,
                    insertedTotal = 0,
                    dedupedTotal = 0,
                    failedSources = 0,
                    logs = emptyList()
                )
            }

            val dao = db.dhammaEventDao()
            val existingRows = dao.getAllOnce()
            val knownDedupKeys = existingRows.mapNotNullTo(HashSet()) { it.dedupKey.takeIf(String::isNotBlank) }
            val knownCanonicalUrls = HashSet<String>().apply {
                existingRows.forEach { row ->
                    DhammaEventProcessor.canonicalizeEventUrl(row.liveUrl).takeIf(String::isNotBlank)?.let(::add)
                    DhammaEventProcessor.canonicalizeEventUrl(row.sourceUrl).takeIf(String::isNotBlank)?.let(::add)
                }
            }
            val knownSignatures = HashSet<String>().apply {
                existingRows.forEach { row ->
                    if (row.title.isNotBlank() && row.sayadawName.isNotBlank() &&
                        (row.startTimeEpochMs > 0L || row.eventDateText.isNotBlank())
                    ) {
                        add(
                            DhammaEventProcessor.semanticSignature(
                                title = row.title,
                                sayadawName = row.sayadawName,
                                startTimeEpochMs = row.startTimeEpochMs,
                                eventDateText = row.eventDateText
                            )
                        )
                    }
                }
            }

            var fetchedTotal = 0
            var insertedTotal = 0
            var dedupedTotal = 0
            var failedSources = 0
            val pendingInsertions = mutableListOf<DhammaEventEntity>()
            val logEntities = mutableListOf<DiscoveryLogEntity>()
            val updatedSources = mutableListOf<EventSourceEntity>()

            for (source in sources) {
                val ranAt = System.currentTimeMillis()
                val resolution = resolveSourceEndpoint(source)
                if (resolution.error != null) {
                    failedSources += 1
                    val errLog = DiscoveryLogEntity(
                        id = "log_${UUID.randomUUID().toString().take(12)}",
                        sourceId = source.id,
                        sourceName = source.name,
                        ranAt = ranAt,
                        fetchedCount = 0,
                        insertedCount = 0,
                        dedupedCount = 0,
                        status = "ERROR",
                        errorMessage = resolution.error
                    )
                    logEntities.add(errLog)
                    updatedSources.add(
                        source.copy(
                            lastPolledAt = ranAt,
                            lastStatus = "ERROR",
                            lastErrorMessage = resolution.error
                        )
                    )
                    continue
                }

                val targetUrl = resolution.url
                val fetchResult = fetchTextWithRetry(targetUrl)
                if (fetchResult.error != null || fetchResult.body == null) {
                    failedSources += 1
                    val msg = fetchResult.error ?: "Feed ရယူ၍ မရပါ"
                    logEntities.add(
                        DiscoveryLogEntity(
                            id = "log_${UUID.randomUUID().toString().take(12)}",
                            sourceId = source.id,
                            sourceName = source.name,
                            ranAt = ranAt,
                            fetchedCount = 0,
                            insertedCount = 0,
                            dedupedCount = 0,
                            status = "ERROR",
                            errorMessage = msg
                        )
                    )
                    updatedSources.add(
                        source.copy(
                            lastPolledAt = ranAt,
                            lastStatus = "ERROR",
                            lastErrorMessage = msg
                        )
                    )
                    continue
                }

                val candidates = parseSourcePayload(
                    body = fetchResult.body,
                    contentType = fetchResult.contentType,
                    source = source,
                    sourceUrl = targetUrl,
                    nowMs = ranAt
                )
                fetchedTotal += candidates.size

                var insertedForSource = 0
                var dedupedForSource = 0

                for (cand in candidates) {
                    val liveCanon = DhammaEventProcessor.canonicalizeEventUrl(cand.liveUrl)
                    val srcCanon = DhammaEventProcessor.canonicalizeEventUrl(cand.sourceUrl)
                    val semSig = DhammaEventProcessor.semanticSignature(
                        title = cand.title,
                        sayadawName = cand.sayadawName,
                        startTimeEpochMs = cand.startTimeEpochMs,
                        eventDateText = cand.eventDateText
                    )
                    val hasDateContext = cand.startTimeEpochMs > 0L || cand.eventDateText.isNotBlank()
                    val isDup = (cand.dedupKey.isNotBlank() && cand.dedupKey in knownDedupKeys) ||
                        (liveCanon.isNotBlank() && liveCanon in knownCanonicalUrls) ||
                        (srcCanon.isNotBlank() && srcCanon in knownCanonicalUrls) ||
                        (hasDateContext && cand.title.isNotBlank() && cand.sayadawName.isNotBlank() && semSig in knownSignatures)

                    if (isDup) {
                        dedupedForSource += 1
                        dedupedTotal += 1
                    } else {
                        knownDedupKeys.add(cand.dedupKey)
                        if (liveCanon.isNotBlank()) knownCanonicalUrls.add(liveCanon)
                        if (srcCanon.isNotBlank()) knownCanonicalUrls.add(srcCanon)
                        if (hasDateContext) knownSignatures.add(semSig)

                        pendingInsertions.add(
                            DhammaEventEntity(
                                id = cand.id,
                                dedupKey = cand.dedupKey,
                                title = cand.title,
                                sayadawName = cand.sayadawName,
                                sayadawPhotoUrl = cand.sayadawPhotoUrl,
                                categoryName = cand.categoryName,
                                eventDateText = cand.eventDateText,
                                startTimeEpochMs = cand.startTimeEpochMs,
                                endTimeEpochMs = cand.endTimeEpochMs,
                                timezoneId = cand.timezoneId,
                                location = cand.location,
                                organizer = cand.organizer,
                                description = cand.description,
                                posterUrl = cand.posterUrl,
                                sourcePlatform = cand.sourcePlatform.name,
                                sourcePageName = cand.sourcePageName,
                                sourceUrl = cand.sourceUrl,
                                liveUrl = cand.liveUrl,
                                verificationStatus = EventVerificationStatus.PENDING.name,
                                lifecycleStatus = cand.lifecycleStatus.name,
                                pinned = false,
                                discoveredAt = ranAt,
                                updatedAt = ranAt
                            )
                        )
                        insertedForSource += 1
                        insertedTotal += 1
                    }
                }

                logEntities.add(
                    DiscoveryLogEntity(
                        id = "log_${UUID.randomUUID().toString().take(12)}",
                        sourceId = source.id,
                        sourceName = source.name,
                        ranAt = ranAt,
                        fetchedCount = candidates.size,
                        insertedCount = insertedForSource,
                        dedupedCount = dedupedForSource,
                        status = "SUCCESS",
                        errorMessage = ""
                    )
                )
                updatedSources.add(
                    source.copy(
                        lastPolledAt = ranAt,
                        lastStatus = "SUCCESS",
                        lastErrorMessage = ""
                    )
                )
            }

            db.withTransaction {
                if (pendingInsertions.isNotEmpty()) dao.upsertEvents(pendingInsertions)
                if (updatedSources.isNotEmpty()) dao.upsertSources(updatedSources)
                if (logEntities.isNotEmpty()) dao.insertDiscoveryLogs(logEntities)
            }

            AdminDiscoveryResult(
                sourcesChecked = sources.size,
                fetchedTotal = fetchedTotal,
                insertedTotal = insertedTotal,
                dedupedTotal = dedupedTotal,
                failedSources = failedSources,
                logs = logEntities.map {
                    DiscoveryLogEntry(
                        id = it.id,
                        sourceId = it.sourceId,
                        sourceName = it.sourceName,
                        ranAt = it.ranAt,
                        fetchedCount = it.fetchedCount,
                        insertedCount = it.insertedCount,
                        dedupedCount = it.dedupedCount,
                        status = it.status,
                        errorMessage = it.errorMessage
                    )
                }
            )
        }

    private data class EndpointResolution(val url: String = "", val error: String? = null)

    private fun resolveSourceEndpoint(source: EventSourceEntity): EndpointResolution {
        val platform = runCatching { EventSourcePlatform.valueOf(source.platform) }
            .getOrDefault(EventSourcePlatform.WEBSITE)
        val rawUrl = source.feedOrPageUrl.trim()
        val cid = source.channelOrPageId.trim()

        val candidateUrl = when {
            rawUrl.isNotBlank() -> rawUrl
            platform == EventSourcePlatform.YOUTUBE && cid.startsWith("UC", ignoreCase = true) ->
                "https://www.youtube.com/feeds/videos.xml?channel_id=$cid"
            else -> return EndpointResolution(error = "Source Feed URL သို့မဟုတ် YouTube Channel ID (UC...) ဖြည့်သွင်းပါ")
        }

        val parsed = runCatching { URI(candidateUrl) }.getOrNull()
            ?: return EndpointResolution(error = "URL Format မမှန်ကန်ပါ: $candidateUrl")
        val scheme = (parsed.scheme ?: "").lowercase(Locale.ROOT)
        val host = (parsed.host ?: "").lowercase(Locale.ROOT)
        val isLoopback = host == "127.0.0.1" || host == "localhost" || host == "::1"

        if (scheme != "https" && !(scheme == "http" && isLoopback)) {
            return EndpointResolution(error = "လုံခြုံရေးအရ HTTPS လိပ်စာသာ အသုံးပြုခွင့်ရှိပါသည်")
        }

        if (platform == EventSourcePlatform.FACEBOOK &&
            (host.endsWith("facebook.com") || host.endsWith("fb.watch") || host.endsWith("fb.com"))
        ) {
            return EndpointResolution(
                error = "Facebook direct page HTML scraping ကို Meta က ပိတ်ထားသဖြင့် Public RSS Bridge Feed URL သို့မဟုတ် YouTube/Website Source ကို အသုံးပြုပါ"
            )
        }

        return EndpointResolution(url = candidateUrl)
    }

    private data class HttpFetchOutcome(
        val body: String? = null,
        val contentType: String = "",
        val error: String? = null
    )

    private fun isAllowedEndpointUri(uri: URI?): Boolean {
        if (uri == null) return false
        val scheme = (uri.scheme ?: "").lowercase(Locale.ROOT)
        val host = (uri.host ?: "").lowercase(Locale.ROOT)
        if (host.isEmpty()) return false
        val isLoopback = host == "127.0.0.1" || host == "localhost" || host == "::1"
        return scheme == "https" || (scheme == "http" && isLoopback)
    }

    private fun fetchTextWithRetry(urlStr: String): HttpFetchOutcome {
        var lastError: String? = null
        repeat(2) { attempt ->
            var conn: HttpURLConnection? = null
            try {
                var currentUrl = urlStr.trim()
                var hop = 0
                while (true) {
                    conn?.disconnect()
                    val parsed = runCatching { URI(currentUrl) }.getOrNull()
                    if (!isAllowedEndpointUri(parsed)) {
                        return HttpFetchOutcome(error = "Unsafe redirect URL blocked")
                    }
                    conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                        connectTimeout = CONNECT_TIMEOUT_MS
                        readTimeout = READ_TIMEOUT_MS
                        instanceFollowRedirects = false
                        setRequestProperty("User-Agent", USER_AGENT)
                        setRequestProperty(
                            "Accept",
                            "application/atom+xml, application/rss+xml, application/xml, application/json, text/html, */*"
                        )
                    }
                    val code = conn.responseCode
                    if (code in listOf(301, 302, 303, 307, 308)) {
                        if (hop >= 5) {
                            return HttpFetchOutcome(error = "Too many redirects")
                        }
                        val loc = conn.getHeaderField("Location")?.trim()
                            ?: return HttpFetchOutcome(error = "Empty redirect location")
                        val resolved = URL(URL(currentUrl), loc).toString()
                        val nextUri = runCatching { URI(resolved) }.getOrNull()
                        if (!isAllowedEndpointUri(nextUri)) {
                            return HttpFetchOutcome(error = "Unsafe redirect target blocked")
                        }
                        currentUrl = resolved
                        hop++
                        continue
                    }
                    if (code in 200..299) {
                        val maxBytes = 8 * 1024 * 1024
                        if (conn.contentLengthLong > maxBytes) {
                            return HttpFetchOutcome(error = "Feed response too large")
                        }
                        val bytes = conn.inputStream.buffered(16 * 1024).use { input ->
                            val out = java.io.ByteArrayOutputStream(16 * 1024)
                            val buf = ByteArray(16 * 1024)
                            var total = 0
                            while (true) {
                                val read = input.read(buf)
                                if (read <= 0) break
                                total += read
                                if (total > maxBytes) {
                                    return HttpFetchOutcome(error = "Feed response exceeded size cap")
                                }
                                out.write(buf, 0, read)
                            }
                            out.toByteArray()
                        }
                        return HttpFetchOutcome(
                            body = String(bytes, Charsets.UTF_8),
                            contentType = conn.contentType.orEmpty()
                        )
                    }
                    lastError = "HTTP $code (${conn.responseMessage ?: "Error"})"
                    if (code in 400..499 && code != 429) {
                        return HttpFetchOutcome(error = lastError)
                    }
                    break
                }
            } catch (ex: Exception) {
                lastError = ex.message ?: ex.javaClass.simpleName
            } finally {
                conn?.disconnect()
            }
            if (attempt == 0) {
                runCatching { Thread.sleep(250L) }
            }
        }
        return HttpFetchOutcome(error = lastError ?: "Network error")
    }

    private fun parseSourcePayload(
        body: String,
        contentType: String,
        source: EventSourceEntity,
        sourceUrl: String,
        nowMs: Long
    ): List<DhammaEvent> {
        val trimmed = body.trim()
        if (trimmed.isEmpty()) return emptyList()

        val platform = runCatching { EventSourcePlatform.valueOf(source.platform) }
            .getOrDefault(EventSourcePlatform.WEBSITE)
        val filterTokens = parseFilterKeywords(source.keywordsFilter)

        // 1. JSON payload
        if (trimmed.startsWith("{") || trimmed.startsWith("[") || contentType.contains("json", ignoreCase = true)) {
            val parsedJson = DhammaEventsApi.parseEventsPayload(trimmed).map { e ->
                e.copy(
                    sourcePlatform = platform,
                    sourcePageName = e.sourcePageName.ifBlank { source.name },
                    sourceUrl = e.sourceUrl.ifBlank { sourceUrl },
                    verificationStatus = EventVerificationStatus.PENDING,
                    pinned = false,
                    discoveredAt = nowMs,
                    updatedAt = nowMs
                )
            }
            return parsedJson.filter { matchesKeywordRules(it.title, it.description, it.sayadawName, filterTokens, platform) }
        }

        // 2. Atom feed (<feed><entry>...) e.g. YouTube XML
        if (trimmed.contains("<entry", ignoreCase = true) && trimmed.contains("<feed", ignoreCase = true)) {
            return parseAtomEntries(trimmed, source, platform, filterTokens, nowMs)
        }

        // 3. RSS 2.0 feed (<rss><channel><item>...)
        if (trimmed.contains("<rss", ignoreCase = true) || trimmed.contains("<item", ignoreCase = true)) {
            val rssItems = parseRssItems(trimmed, source, platform, filterTokens, nowMs)
            if (rssItems.isNotEmpty()) return rssItems
        }

        // 4. HTML page -> Schema.org JSON-LD Event blocks
        return parseSchemaOrgHtmlEvents(trimmed, source, platform, sourceUrl, filterTokens, nowMs)
    }

    private fun parseAtomEntries(
        xml: String,
        source: EventSourceEntity,
        platform: EventSourcePlatform,
        filterTokens: List<String>,
        nowMs: Long
    ): List<DhammaEvent> {
        val doc = Jsoup.parse(xml, "", Parser.xmlParser())
        val feedTitle = doc.selectFirst("feed > title")?.text()?.trim().orEmpty().ifBlank { source.name }
        val entries = doc.select("entry")
        val out = mutableListOf<DhammaEvent>()
        for (entry in entries) {
            val title = entry.selectFirst("title")?.text()?.trim().orEmpty()
            val link = entry.selectFirst("link[href]")?.attr("href")?.trim().orEmpty()
            val published = entry.selectFirst("published")?.text()?.trim()
                ?: entry.selectFirst("updated")?.text()?.trim().orEmpty()
            val author = entry.selectFirst("author > name")?.text()?.trim().orEmpty()
            val thumb = entry.selectFirst("media|thumbnail, thumbnail")?.attr("url")?.trim().orEmpty()
            val desc = entry.selectFirst("media|description, summary, content, description")?.text()?.trim().orEmpty()
            if (title.isEmpty() || link.isEmpty()) continue

            val sayadaw = author.ifBlank { feedTitle }.ifBlank { source.name }
            if (!matchesKeywordRules(title, desc, sayadaw, filterTokens, platform)) continue

            val publishedMs = parseFlexibleDateEpoch(published)
            val safeLink = sanitizeUrlAllowLoopback(link)
            val dedupKey = DhammaEventProcessor.generateDedupKey(
                liveUrl = safeLink,
                sourceUrl = safeLink,
                title = title,
                sayadawName = sayadaw,
                startTimeEpochMs = publishedMs,
                eventDateText = published
            )
            out.add(
                DhammaEvent(
                    id = "disc_$dedupKey",
                    dedupKey = dedupKey,
                    title = title,
                    sayadawName = sayadaw,
                    eventDateText = published,
                    startTimeEpochMs = publishedMs,
                    posterUrl = sanitizeUrlAllowLoopback(thumb),
                    sourcePlatform = platform,
                    sourcePageName = feedTitle,
                    sourceUrl = safeLink,
                    liveUrl = safeLink,
                    description = desc.take(600),
                    verificationStatus = EventVerificationStatus.PENDING,
                    lifecycleStatus = DhammaEventProcessor.computeLifecycleStatus(
                        DhammaEvent(
                            id = "tmp",
                            dedupKey = "",
                            title = title,
                            sayadawName = sayadaw,
                            startTimeEpochMs = publishedMs
                        ),
                        nowMs
                    ),
                    discoveredAt = nowMs,
                    updatedAt = nowMs
                )
            )
        }
        return out
    }

    private fun parseRssItems(
        xml: String,
        source: EventSourceEntity,
        platform: EventSourcePlatform,
        filterTokens: List<String>,
        nowMs: Long
    ): List<DhammaEvent> {
        val doc = Jsoup.parse(xml, "", Parser.xmlParser())
        val channelTitle = doc.selectFirst("channel > title")?.text()?.trim().orEmpty().ifBlank { source.name }
        val items = doc.select("item")
        val out = mutableListOf<DhammaEvent>()
        for (item in items) {
            val title = item.selectFirst("title")?.text()?.trim().orEmpty()
            val link = item.selectFirst("link")?.text()?.trim().orEmpty()
            val pubDate = item.selectFirst("pubDate")?.text()?.trim().orEmpty()
            val desc = item.selectFirst("description")?.text()?.trim().orEmpty()
            if (title.isEmpty() || link.isEmpty()) continue
            if (!matchesKeywordRules(title, desc, channelTitle, filterTokens, platform)) continue

            val epoch = parseFlexibleDateEpoch(pubDate)
            val safeLink = sanitizeUrlAllowLoopback(link)
            val dedupKey = DhammaEventProcessor.generateDedupKey(
                liveUrl = safeLink,
                sourceUrl = safeLink,
                title = title,
                sayadawName = channelTitle,
                startTimeEpochMs = epoch,
                eventDateText = pubDate
            )
            out.add(
                DhammaEvent(
                    id = "rss_$dedupKey",
                    dedupKey = dedupKey,
                    title = title,
                    sayadawName = channelTitle,
                    eventDateText = pubDate,
                    startTimeEpochMs = epoch,
                    sourcePlatform = platform,
                    sourcePageName = channelTitle,
                    sourceUrl = safeLink,
                    liveUrl = safeLink,
                    description = desc.take(600),
                    verificationStatus = EventVerificationStatus.PENDING,
                    lifecycleStatus = EventLifecycleStatus.UPCOMING,
                    discoveredAt = nowMs,
                    updatedAt = nowMs
                )
            )
        }
        return out
    }

    private fun parseSchemaOrgHtmlEvents(
        html: String,
        source: EventSourceEntity,
        platform: EventSourcePlatform,
        pageUrl: String,
        filterTokens: List<String>,
        nowMs: Long
    ): List<DhammaEvent> {
        val doc = Jsoup.parse(html, pageUrl)
        val scripts = doc.select("script[type=application/ld+json]")
        val eventObjects = mutableListOf<JSONObject>()
        for (script in scripts) {
            val raw = script.data().trim().ifBlank { script.html().trim() }
            if (raw.isEmpty()) continue
            collectSchemaEvents(raw, eventObjects)
        }

        val out = mutableListOf<DhammaEvent>()
        for (obj in eventObjects) {
            val title = obj.optString("name").ifBlank { obj.optString("headline") }.trim()
            if (title.isEmpty()) continue

            val performer = obj.optJSONObject("performer")?.optString("name").orEmpty()
                .ifBlank { obj.optString("organizer") }
                .ifBlank { source.name }
            val desc = obj.optString("description").trim()
            if (!matchesKeywordRules(title, desc, performer, filterTokens, platform)) continue

            val startText = obj.optString("startDate").trim()
            val endText = obj.optString("endDate").trim()
            val startMs = parseFlexibleDateEpoch(startText)
            val endMs = parseFlexibleDateEpoch(endText)
            val loc = obj.optJSONObject("location")?.optString("name").orEmpty()
                .ifBlank { obj.optString("location") }
                .trim()
            val rawLink = obj.optString("url").ifBlank { pageUrl }
            val safeLink = sanitizeUrlAllowLoopback(rawLink)
            val poster = sanitizeUrlAllowLoopback(obj.optString("image"))

            val dedupKey = DhammaEventProcessor.generateDedupKey(
                liveUrl = safeLink,
                sourceUrl = safeLink,
                title = title,
                sayadawName = performer,
                startTimeEpochMs = startMs,
                eventDateText = startText
            )
            out.add(
                DhammaEvent(
                    id = "web_$dedupKey",
                    dedupKey = dedupKey,
                    title = title,
                    sayadawName = performer,
                    eventDateText = startText,
                    startTimeEpochMs = startMs,
                    endTimeEpochMs = endMs,
                    location = loc,
                    description = desc.take(600),
                    posterUrl = poster,
                    sourcePlatform = platform,
                    sourcePageName = source.name,
                    sourceUrl = safeLink,
                    liveUrl = safeLink,
                    verificationStatus = EventVerificationStatus.PENDING,
                    lifecycleStatus = EventLifecycleStatus.UPCOMING,
                    discoveredAt = nowMs,
                    updatedAt = nowMs
                )
            )
        }
        return out
    }

    private fun collectSchemaEvents(rawJson: String, out: MutableList<JSONObject>) {
        runCatching {
            val clean = rawJson.trim()
            if (clean.startsWith("[")) {
                val arr = JSONArray(clean)
                for (i in 0 until arr.length()) {
                    arr.optJSONObject(i)?.let { inspectJsonLdNode(it, out) }
                }
            } else if (clean.startsWith("{")) {
                inspectJsonLdNode(JSONObject(clean), out)
            }
        }
    }

    private fun inspectJsonLdNode(obj: JSONObject, out: MutableList<JSONObject>) {
        val graph = obj.optJSONArray("@graph")
        if (graph != null) {
            for (i in 0 until graph.length()) {
                graph.optJSONObject(i)?.let { inspectJsonLdNode(it, out) }
            }
            return
        }
        val type = obj.optString("@type").lowercase(Locale.ROOT)
        if (type == "event" || type.endsWith("event")) {
            out.add(obj)
        }
    }

    private fun parseFilterKeywords(raw: String): List<String> =
        raw.split(',', ';', '\n')
            .map { it.trim().lowercase(Locale.ROOT) }
            .filter { it.isNotEmpty() }

    private fun matchesKeywordRules(
        title: String,
        description: String,
        sayadawName: String,
        sourceKeywords: List<String>,
        platform: EventSourcePlatform
    ): Boolean {
        val hay = "$title $description $sayadawName".lowercase(Locale.ROOT)
        if (sourceKeywords.isNotEmpty()) {
            return sourceKeywords.any { hay.contains(it) }
        }
        if (platform == EventSourcePlatform.YOUTUBE) {
            return DEFAULT_DHAMMA_KEYWORDS.any { hay.contains(it) }
        }
        return true
    }

    private fun parseFlexibleDateEpoch(raw: String): Long {
        val clean = raw.trim()
        if (clean.isEmpty()) return 0L
        runCatching { return Instant.parse(clean).toEpochMilli() }
        runCatching { return ZonedDateTime.parse(clean, DateTimeFormatter.ISO_OFFSET_DATE_TIME).toInstant().toEpochMilli() }
        runCatching { return ZonedDateTime.parse(clean, DateTimeFormatter.RFC_1123_DATE_TIME).toInstant().toEpochMilli() }
        return 0L
    }

    private fun sanitizeUrlAllowLoopback(raw: String): String {
        val clean = raw.trim()
        if (clean.isEmpty()) return ""
        val lower = clean.lowercase(Locale.ROOT)
        return when {
            lower.startsWith("https://") -> clean
            lower.startsWith("http://127.0.0.1") || lower.startsWith("http://localhost") -> clean
            lower.startsWith("http://") -> "https://" + clean.substringAfter("://")
            else -> ""
        }
    }

    companion object {
        private const val CONNECT_TIMEOUT_MS = 10_000
        private const val READ_TIMEOUT_MS = 15_000
        private const val USER_AGENT = "DhammaAudioPro/1.0 (Standalone Android Discovery)"
        private val DEFAULT_DHAMMA_KEYWORDS = listOf(
            "တရား", "ဓမ္မ", "live", "dhamma", "sayadaw", "ဆရာတော်", "ပရိတ်", "ဝိပဿနာ", "ပဋ္ဌာန်း", "သတိပဋ္ဌာန်"
        )
    }
}
