package com.dhammaaudiopro.data.remote

import com.dhammaaudiopro.data.model.DhammaCatalogConstants
import com.dhammaaudiopro.data.model.DhammaCategory
import com.dhammaaudiopro.data.model.DhammaMediaType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jsoup.Jsoup
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import java.net.URLDecoder
import java.security.MessageDigest

data class ParsedDirectoryEntry(
    val id: String,
    val name: String,
    val englishSlug: String,
    val pageUrl: String,
    val sourceId: String,
    val sourceName: String,
    val language: String,
    val priorityScore: Int
)

data class ParsedAudioLink(
    val id: String,
    val canonicalKey: String,
    val title: String,
    val sayadawName: String,
    val section: String?,
    val format: String,
    val audioUrl: String,
    val category: DhammaCategory
)

data class ParsedSayadawPage(
    val pageTitle: String,
    val portraitUrl: String,
    val links: List<ParsedAudioLink>
)

data class ParsedMediaLink(
    val id: String,
    val canonicalKey: String,
    val title: String,
    val sayadawName: String,
    val section: String?,
    val format: String,
    val mediaUrl: String,
    val thumbnailUrl: String,
    val category: DhammaCategory,
    val mediaType: DhammaMediaType,
    val estimatedSizeBytes: Long = 0L,
    val pageCount: Int = 0
)

data class ParsedMediaPage(
    val pageTitle: String,
    val portraitUrl: String,
    val links: List<ParsedMediaLink>
)

data class RemoteMediaProbe(
    val available: Boolean,
    val contentLengthBytes: Long = 0L,
    val contentType: String = ""
)

/**
 * Direct native HTML crawler & parser for dhammadownload.com (Myanmar Audio, Video, and eBook PDF archives).
 */
object DhammaDownloadScraper {
    const val MYANMAR_DIR_URL = "https://www.dhammadownload.com/AudioInMyanmar.htm"
    const val ENGLISH_DIR_URL = "https://www.dhammadownload.com/AudioInEnglish.htm"
    const val ABHIDHAMMA_MM_DIR_URL = "https://www.dhammadownload.com/AbhidhammaInMyanmar.htm"
    const val ABHIDHAMMA_EN_DIR_URL = "https://www.dhammadownload.com/AbhidhammaInEnglish.htm"
    const val VIDEO_IN_MYANMAR_URL = "https://www.dhammadownload.com/VideoInMyanmar.htm"
    const val EBOOK_IN_MYANMAR_URL = "https://www.dhammadownload.com/eBook-Myanmar.htm"

    private const val USER_AGENT = "DhammaAudioPro/1.0 (Android; Native Library Reader)"
    private const val CONNECT_TIMEOUT_MS = 12_000
    private const val READ_TIMEOUT_MS = 18_000

    private val NAV_EXCLUSIONS = setOf(
        "index.htm", "index.html",
        "audioinmyanmar.htm", "audioinenglish.htm",
        "videoinmyanmar.htm", "videoinenglish.htm",
        "ebook-myanmar.htm", "ebook-english.htm",
        "abhidhammainmyanmar.htm", "abhidhammainenglish.htm",
        "dhammadownload-news.htm", "contribute-to-dhammadownload.htm",
        "suggestion-cbox.htm", "contact.htm", "usefullinks.htm",
        "live.htm", "mp3-library.htm"
    )

    private val AUDIO_EXT_RE = Regex("\\.(mp3|m4a|wav|ogg|aac|flac)(?:$|[?#])", RegexOption.IGNORE_CASE)
    private val VIDEO_EXT_RE = Regex("\\.(mp4|m4v|webm|mkv)(?:$|[?#])", RegexOption.IGNORE_CASE)
    private val PDF_EXT_RE = Regex("\\.(pdf)(?:$|[?#])", RegexOption.IGNORE_CASE)
    private val HTML_EXT_RE = Regex("\\.htm[l]?$", RegexOption.IGNORE_CASE)
    private val VIDEO_EBOOK_RE = Regex("(?:video|ebook|vcd|dvd|pdf)", RegexOption.IGNORE_CASE)
    private val AUDIO_HINT_RE = Regex("(?:mp3|audio|wma)", RegexOption.IGNORE_CASE)
    private val GENERIC_ANCHOR_RE = Regex("^(mp3|wma|m4a|mp4|m4v|webm|mkv|video|pdf|ebook|download|play|read|audio|listen|watch|\\d+\\.?)$", RegexOption.IGNORE_CASE)

    private val NON_PORTRAIT_PATH_RE = Regex("(?:ebook/|quantserve|pixel\\.)", RegexOption.IGNORE_CASE)
    private val NON_PORTRAIT_FILE_RE = Regex(
        "(?:top-button|side-button|pixel|bullet|arrow|^new\\.gif$|blank|spacer|logo|counter|banner|head|bar|dot|line|shwetagone|pagoda|relies|relic|book|cd|dvd|icon|button|download|mp3|wma|pdf|flag|home|back|next|email|mail|donate|facebook|youtube|twitter|audio|play|sound|speaker|underconstruction|construction|bd_|bg_|title|header|footer|menu|nav|divider|hr_|star|flower|lotus_icon)",
        RegexOption.IGNORE_CASE
    )
    private val IMG_EXT_RE = Regex("\\.(gif|jpe?g|png|webp)(?:$|[?#])", RegexOption.IGNORE_CASE)
    private val GENERIC_DIR_SLUGS = setOf(
        "chanting",
        "audioinmyanmar for dhammarcariya students",
        "abhidhamma",
        "paritta",
        "pali"
    )

    private val PRIORITY_SLUGS = listOf(
        "nandamalabhivamsa", "nyanissara", "mogok", "chanting", "mahasi",
        "paauk", "pa-auk", "oxfordsayadaw", "dhammasami", "chanmyay",
        "mingun", "ledi", "sunlun", "webu", "ashinsandadika", "sandadika",
        "pilot", "pilote", "aungsan", "mrauk", "thumingala", "monelei",
        "sayadawujotika", "jotika", "silananda", "zawana", "pandita",
        "masoyein", "bamaw", "tejaniya"
    )

    private val CATEGORY_MAP = DhammaCatalogConstants.CANONICAL_CATEGORIES.associateBy { it.id }

    suspend fun fetchHtml(rawUrl: String): Pair<String, String>? = withContext(Dispatchers.IO) {
        var currentUrl = normalizeHttps(rawUrl) ?: return@withContext null
        var conn: HttpURLConnection? = null
        try {
            var hop = 0
            while (true) {
                conn?.disconnect()
                conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                    connectTimeout = CONNECT_TIMEOUT_MS
                    readTimeout = READ_TIMEOUT_MS
                    instanceFollowRedirects = false
                    setRequestProperty("User-Agent", USER_AGENT)
                    setRequestProperty("Accept", "text/html,application/xhtml+xml;q=0.9,*/*;q=0.8")
                }
                val code = conn.responseCode
                if (code in listOf(301, 302, 303, 307, 308)) {
                    if (hop >= 5) return@withContext null
                    val loc = conn.getHeaderField("Location")?.trim() ?: return@withContext null
                    val resolved = URL(URL(currentUrl), loc).toString()
                    currentUrl = normalizeHttps(resolved) ?: return@withContext null
                    hop++
                    continue
                }
                if (code !in 200..299) return@withContext null
                break
            }
            val activeConn = conn ?: return@withContext null
            val maxBytes = 8 * 1024 * 1024
            if (activeConn.contentLengthLong > maxBytes) return@withContext null
            val bytes = activeConn.inputStream.buffered(16 * 1024).use { input ->
                val out = java.io.ByteArrayOutputStream(32 * 1024)
                val buf = ByteArray(16 * 1024)
                var total = 0
                while (true) {
                    val read = input.read(buf)
                    if (read <= 0) break
                    total += read
                    if (total > maxBytes) return@withContext null
                    out.write(buf, 0, read)
                }
                out.toByteArray()
            }
            val charset = detectCharset(activeConn.contentType)
            val html = String(bytes, charset)
            val finalUrl = normalizeHttps(activeConn.url.toString()) ?: currentUrl
            html to finalUrl
        } catch (_: Exception) {
            null
        } finally {
            conn?.disconnect()
        }
    }

    private fun detectCharset(contentType: String?): java.nio.charset.Charset {
        if (!contentType.isNullOrBlank()) {
            val match = Regex("charset=([A-Za-z0-9_-]+)", RegexOption.IGNORE_CASE).find(contentType)
            val name = match?.groupValues?.getOrNull(1)
            if (!name.isNullOrBlank()) {
                try {
                    return charset(name)
                } catch (_: Exception) {
                }
            }
        }
        return Charsets.UTF_8
    }

    fun encodeAnyHttpsUrl(rawUrl: String): String? {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) return null
        val upgraded = when {
            trimmed.startsWith("http://dhammadownload.com/", ignoreCase = true) ||
                trimmed.startsWith("http://www.dhammadownload.com/", ignoreCase = true) ->
                "https://" + trimmed.substringAfter("://")
            trimmed.startsWith("https://", ignoreCase = true) -> trimmed
            else -> return null
        }
        return try {
            val uri = URI(upgraded.replace(" ", "%20"))
            val host = uri.host?.lowercase() ?: return null
            if (host.isBlank()) return null
            uri.toASCIIString()
        } catch (_: Exception) {
            null
        }
    }

    fun normalizeHttps(rawUrl: String): String? {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) return null
        val upgraded = if (
            trimmed.startsWith("http://dhammadownload.com/", ignoreCase = true) ||
            trimmed.startsWith("http://www.dhammadownload.com/", ignoreCase = true)
        ) {
            "https://" + trimmed.removePrefix("http://").removePrefix("HTTP://")
        } else {
            trimmed
        }
        if (!upgraded.startsWith("https://", ignoreCase = true)) return null
        return try {
            val uri = URI(upgraded.replace(" ", "%20"))
            val host = uri.host?.lowercase() ?: return null
            if (host == "dhammadownload.com" || host == "www.dhammadownload.com") {
                uri.toASCIIString()
            } else {
                null
            }
        } catch (_: Exception) {
            null
        }
    }

    suspend fun probeRemoteMedia(rawUrl: String): RemoteMediaProbe = withContext(Dispatchers.IO) {
        val safeUrl = encodeAnyHttpsUrl(rawUrl) ?: return@withContext RemoteMediaProbe(available = false)
        var conn: HttpURLConnection? = null
        try {
            var current = safeUrl
            repeat(4) {
                conn?.disconnect()
                conn = (URL(current).openConnection() as HttpURLConnection).apply {
                    requestMethod = "HEAD"
                    connectTimeout = 7_000
                    readTimeout = 7_000
                    instanceFollowRedirects = false
                    setRequestProperty("User-Agent", USER_AGENT)
                }
                val code = conn!!.responseCode
                if (code in listOf(301, 302, 303, 307, 308)) {
                    val loc = conn!!.getHeaderField("Location")?.trim() ?: return@withContext RemoteMediaProbe(false)
                    current = encodeAnyHttpsUrl(URL(URL(current), loc).toString())
                        ?: return@withContext RemoteMediaProbe(false)
                    return@repeat
                }
                if (code == HttpURLConnection.HTTP_BAD_METHOD) {
                    conn?.disconnect()
                    conn = (URL(current).openConnection() as HttpURLConnection).apply {
                        requestMethod = "GET"
                        connectTimeout = 7_000
                        readTimeout = 7_000
                        setRequestProperty("User-Agent", USER_AGENT)
                        setRequestProperty("Range", "bytes=0-15")
                    }
                    val rangeCode = conn!!.responseCode
                    val ok = rangeCode in listOf(200, 206)
                    val len = parseContentRangeTotal(conn!!.getHeaderField("Content-Range"))
                        .takeIf { it > 0L } ?: conn!!.contentLengthLong.coerceAtLeast(0L)
                    return@withContext RemoteMediaProbe(ok, len, conn!!.contentType.orEmpty())
                }
                val ok = code in 200..299
                return@withContext RemoteMediaProbe(
                    available = ok,
                    contentLengthBytes = conn!!.contentLengthLong.coerceAtLeast(0L),
                    contentType = conn!!.contentType.orEmpty()
                )
            }
            RemoteMediaProbe(false)
        } catch (_: Exception) {
            RemoteMediaProbe(false)
        } finally {
            conn?.disconnect()
        }
    }

    private fun parseContentRangeTotal(header: String?): Long {
        val totalStr = header?.substringAfterLast('/')?.trim() ?: return 0L
        return totalStr.toLongOrNull() ?: 0L
    }

    private fun resolveUrl(href: String, baseUrl: String): String? {
        return try {
            val resolved = URL(URL(baseUrl), href.trim().replace(" ", "%20")).toString()
            normalizeHttps(resolved)
        } catch (_: Exception) {
            null
        }
    }

    fun canonicalizeUrl(url: String): String {
        val trimmed = url.trim()
        if (trimmed.isEmpty()) return ""
        return try {
            val parsed = URL(trimmed)
            val host = parsed.host.lowercase().removePrefix("www.")
            val decodedPath = try {
                URLDecoder.decode(parsed.path, "UTF-8")
            } catch (_: Exception) {
                parsed.path
            }
            val nfcPath = java.text.Normalizer.normalize(decodedPath, java.text.Normalizer.Form.NFC)
            var cleanPath = nfcPath.lowercase().replace(Regex("/+"), "/")
            if (cleanPath.length > 1 && cleanPath.endsWith('/')) {
                cleanPath = cleanPath.trimEnd('/')
            }
            "$host$cleanPath"
        } catch (_: Exception) {
            java.text.Normalizer.normalize(trimmed, java.text.Normalizer.Form.NFC).lowercase()
        }
    }

    fun makeStableId(input: String): String {
        val digest = MessageDigest.getInstance("SHA-1").digest(input.toByteArray(Charsets.UTF_8))
        return digest.take(8).joinToString("") { "%02x".format(it) }
    }

    private fun sanitizeText(raw: String): String =
        raw.replace(Regex("[\\u200B\\u200C\\u200D\\uFEFF\\u00AD\\u2060]"), "")
            .replace('\u00A0', ' ')
            .replace(Regex("\\s+"), " ")
            .trim()

    private fun humanizeSlug(filename: String): String {
        val noExt = filename.replace(Regex("\\.(htm|html|mp3|m4a|wma|wav|ogg|mp4|m4v|webm|mkv|pdf)$", RegexOption.IGNORE_CASE), "")
        val decoded = try {
            URLDecoder.decode(noExt, "UTF-8")
        } catch (_: Exception) {
            noExt
        }
        return sanitizeText(
            decoded
                .replace(Regex("[-_]+"), " ")
                .replace(Regex("\\b(mp3|mp4|pdf|inmyanmar|myanmar|english|audio|video|ebook|wma)\\b", RegexOption.IGNORE_CASE), "")
        )
    }

    private fun computePriorityScore(englishSlug: String, pageUrl: String, language: String): Int {
        val s = "$englishSlug $pageUrl".lowercase()
        if (language == "my") {
            PRIORITY_SLUGS.forEachIndexed { idx, slug ->
                if (s.contains(slug)) return 1000 - idx * 10
            }
            return if (s.contains("mp3")) 200 else 100
        }
        return 50
    }

    fun parseDirectory(
        html: String,
        directoryUrl: String,
        sourceId: String,
        sourceName: String,
        language: String
    ): List<ParsedDirectoryEntry> {
        val doc = Jsoup.parse(html, directoryUrl)
        val byUrl = linkedMapOf<String, ParsedDirectoryEntry>()

        for (el in doc.select("a[href]")) {
            val rawHref = el.attr("href").trim()
            if (rawHref.isEmpty() || rawHref.startsWith("#") || rawHref.startsWith("mailto:")) continue
            val pathPart = rawHref.substringBefore('?').substringBefore('#')
            if (!HTML_EXT_RE.containsMatchIn(pathPart)) continue

            val resolved = resolveUrl(rawHref, directoryUrl) ?: continue
            val fileName = resolved.substringAfterLast('/').substringBefore('?').substringBefore('#')
            val lowerFile = fileName.lowercase()
            if (fileName.isEmpty() || NAV_EXCLUSIONS.contains(lowerFile)) continue
            if (VIDEO_EBOOK_RE.containsMatchIn(lowerFile) && !AUDIO_HINT_RE.containsMatchIn(lowerFile)) continue

            val anchorText = sanitizeText(el.text())
            val englishSlug = humanizeSlug(fileName)
            val key = canonicalizeUrl(resolved)

            val existing = byUrl[key]
            if (existing != null) {
                if (anchorText.isNotEmpty() && !existing.name.contains(anchorText)) {
                    val merged = when {
                        existing.name.length <= 2 -> sanitizeText("${existing.name}$anchorText")
                        anchorText.length > existing.name.length -> anchorText
                        else -> existing.name
                    }
                    byUrl[key] = existing.copy(name = merged)
                }
                continue
            }

            val displayName = if (anchorText.isNotEmpty()) anchorText else englishSlug
            if (displayName.isEmpty()) continue
            if (displayName.lowercase() in setOf("home", "back", "top", "next", "more", "here", "click here", "news")) {
                continue
            }

            byUrl[key] = ParsedDirectoryEntry(
                id = makeStableId(key),
                name = displayName,
                englishSlug = englishSlug.ifEmpty { fileName },
                pageUrl = resolved,
                sourceId = sourceId,
                sourceName = sourceName,
                language = language,
                priorityScore = computePriorityScore(englishSlug, resolved, language)
            )
        }

        if (sourceId == "dhammadownload-mm") {
            val hasMogok = byUrl.values.any { it.pageUrl.lowercase().contains("mogoksayadaw-mp3.htm") }
            if (!hasMogok) {
                val url = "https://www.dhammadownload.com/MogokSayadaw-mp3.htm"
                val key = canonicalizeUrl(url)
                byUrl[key] = ParsedDirectoryEntry(
                    id = makeStableId(key),
                    name = "မိုးကုတ်ဆရာတော်ဘုရားကြီး",
                    englishSlug = "Mogok Sayadaw",
                    pageUrl = url,
                    sourceId = sourceId,
                    sourceName = sourceName,
                    language = "my",
                    priorityScore = 980
                )
            }
        }

        return byUrl.values.toList()
    }

    fun parseSayadawPage(
        html: String,
        pageUrl: String,
        fallbackSayadaw: String,
        englishSlug: String,
        sourceIdHint: String = ""
    ): ParsedSayadawPage {
        val doc = Jsoup.parse(html, pageUrl)
        val rawTitle = sanitizeText(doc.title())
        val sayadawName = fallbackSayadaw.ifBlank { rawTitle.ifBlank { humanizeSlug(pageUrl.substringAfterLast('/')) } }

        val portraitUrl = extractPortraitUrl(doc, pageUrl, englishSlug)

        val links = mutableListOf<ParsedAudioLink>()
        val seenKeys = hashSetOf<String>()
        var currentSection: String? = null

        for (block in doc.select("h1, h2, h3, h4, p, td, li")) {
            val tag = block.tagName().lowercase()
            if (tag == "td") {
                val hasNested = block.getElementsByTag("table").any { it !== block } ||
                    block.getElementsByTag("p").any { it !== block }
                if (hasNested) continue
            }
            val blockAnchors = block.getElementsByTag("a")
            val audioAnchors = blockAnchors.filter { a ->
                a.hasAttr("href") && AUDIO_EXT_RE.containsMatchIn(a.attr("href").trim())
            }
            if (audioAnchors.isEmpty()) {
                val hasAnyHref = blockAnchors.any { it.hasAttr("href") }
                if (!hasAnyHref) {
                    val heading = sanitizeText(block.text())
                    val low = heading.lowercase()
                    if (heading.length in 4..140 &&
                        !low.contains("right click") &&
                        !low.contains("copyright") &&
                        !low.contains("adobe")
                    ) {
                        val isBoldOrHeader = tag in setOf("h1", "h2", "h3", "h4") ||
                            block.getElementsByTag("b").isNotEmpty() ||
                            block.getElementsByTag("strong").isNotEmpty() ||
                            block.getElementsByTag("font").any { f ->
                                val sz = f.attr("size")
                                sz == "4" || sz == "5" || sz == "6"
                            }
                        if (isBoldOrHeader) currentSection = heading
                    }
                }
                continue
            }

            for (anchor in audioAnchors) {
                val resolved = resolveUrl(anchor.attr("href"), pageUrl) ?: continue
                val extMatch = AUDIO_EXT_RE.find(resolved) ?: continue
                val format = extMatch.groupValues[1].uppercase()
                val canonical = canonicalizeUrl(resolved)
                if (!seenKeys.add(canonical)) continue

                var anchorText = sanitizeText(anchor.text())
                if (anchorText.isEmpty() || GENERIC_ANCHOR_RE.matches(anchorText)) {
                    val rowText = sanitizeText(block.text())
                        .replace(Regex("\\b(mp3|wma|m4a|download|right click.*)\\b", RegexOption.IGNORE_CASE), "")
                        .trim()
                    if (rowText.length in 3..220) {
                        anchorText = rowText
                    }
                }

                val rawFile = resolved.substringAfterLast('/').substringBefore('?').substringBefore('#')
                val fileHuman = humanizeSlug(rawFile)
                val finalTitle = if (anchorText.length >= 2) anchorText else fileHuman.ifEmpty { rawFile }
                val cat = classifyCategory(finalTitle, currentSection, sayadawName, sourceIdHint)

                links.add(
                    ParsedAudioLink(
                        id = makeStableId(canonical),
                        canonicalKey = canonical,
                        title = finalTitle,
                        sayadawName = sayadawName,
                        section = currentSection,
                        format = format,
                        audioUrl = resolved,
                        category = cat
                    )
                )
            }
        }

        // Fallback sweep for loose <a> tags directly under body/div
        for (anchor in doc.select("a[href]")) {
            val rawHref = anchor.attr("href").trim()
            if (!AUDIO_EXT_RE.containsMatchIn(rawHref)) continue
            val resolved = resolveUrl(rawHref, pageUrl) ?: continue
            val canonical = canonicalizeUrl(resolved)
            if (!seenKeys.add(canonical)) continue
            val format = AUDIO_EXT_RE.find(resolved)?.groupValues?.get(1)?.uppercase() ?: continue

            val anchorText = sanitizeText(anchor.text())
            val rawFile = resolved.substringAfterLast('/').substringBefore('?').substringBefore('#')
            val fileHuman = humanizeSlug(rawFile)
            val finalTitle = if (anchorText.length >= 2) anchorText else fileHuman.ifEmpty { rawFile }

            links.add(
                ParsedAudioLink(
                    id = makeStableId(canonical),
                    canonicalKey = canonical,
                    title = finalTitle,
                    sayadawName = sayadawName,
                    section = null,
                    format = format,
                    audioUrl = resolved,
                    category = classifyCategory(finalTitle, null, sayadawName, sourceIdHint)
                )
            )
        }

        return ParsedSayadawPage(
            pageTitle = rawTitle.ifEmpty { sayadawName },
            portraitUrl = portraitUrl,
            links = links
        )
    }

    fun parseVideoOrPdfDirectory(
        html: String,
        directoryUrl: String,
        sourceId: String,
        sourceName: String,
        targetMediaType: DhammaMediaType
    ): Pair<List<ParsedDirectoryEntry>, List<ParsedMediaLink>> {
        val doc = Jsoup.parse(html, directoryUrl)
        val byPageUrl = linkedMapOf<String, ParsedDirectoryEntry>()
        val directLinks = mutableListOf<ParsedMediaLink>()
        val seenDirectKeys = hashSetOf<String>()
        val targetRegex = when (targetMediaType) {
            DhammaMediaType.VIDEO -> VIDEO_EXT_RE
            DhammaMediaType.PDF -> PDF_EXT_RE
            DhammaMediaType.AUDIO -> AUDIO_EXT_RE
        }

        for (el in doc.select("a[href]")) {
            val rawHref = el.attr("href").trim()
            if (rawHref.isEmpty() || rawHref.startsWith("#") || rawHref.startsWith("mailto:")) continue
            val pathPart = rawHref.substringBefore('?').substringBefore('#')

            if (targetRegex.containsMatchIn(pathPart)) {
                val resolved = resolveUrl(rawHref, directoryUrl) ?: continue
                val canonical = canonicalizeUrl(resolved)
                if (!seenDirectKeys.add(canonical)) continue
                val format = targetRegex.find(resolved)?.groupValues?.get(1)?.uppercase() ?: targetMediaType.badge
                val rawFile = resolved.substringAfterLast('/').substringBefore('?').substringBefore('#')
                val anchorText = sanitizeText(el.text())
                val title = if (anchorText.length >= 2 && !GENERIC_ANCHOR_RE.matches(anchorText)) {
                    anchorText
                } else {
                    humanizeSlug(rawFile).ifEmpty { rawFile }
                }
                val rowText = sanitizeText(el.parent()?.text().orEmpty())
                val sayadawGuess = extractDirectorySayadawName(rowText, title)
                val cat = classifyCategory(title, null, sayadawGuess, sourceId)
                directLinks.add(
                    ParsedMediaLink(
                        id = makeStableId("${targetMediaType.name}:$canonical"),
                        canonicalKey = canonical,
                        title = title,
                        sayadawName = sayadawGuess,
                        section = null,
                        format = format,
                        mediaUrl = resolved,
                        thumbnailUrl = extractRowThumbnail(el, directoryUrl),
                        category = cat,
                        mediaType = targetMediaType,
                        estimatedSizeBytes = parseEstimatedBytes(rowText),
                        pageCount = parseEstimatedPageCount(rowText)
                    )
                )
                continue
            }

            if (!HTML_EXT_RE.containsMatchIn(pathPart)) continue
            val resolved = resolveUrl(rawHref, directoryUrl) ?: continue
            val fileName = resolved.substringAfterLast('/').substringBefore('?').substringBefore('#')
            val lowerFile = fileName.lowercase()
            if (fileName.isEmpty() || NAV_EXCLUSIONS.contains(lowerFile)) continue
            if (lowerFile.contains("english")) continue
            if (targetMediaType == DhammaMediaType.VIDEO && lowerFile.contains("ebook")) continue
            if (targetMediaType == DhammaMediaType.PDF && lowerFile.contains("video")) continue

            val anchorText = sanitizeText(el.text())
            val englishSlug = humanizeSlug(fileName)
            val key = canonicalizeUrl(resolved)

            val existing = byPageUrl[key]
            if (existing != null) {
                if (anchorText.isNotEmpty() && !existing.name.contains(anchorText)) {
                    val merged = when {
                        existing.name.length <= 2 -> sanitizeText("${existing.name}$anchorText")
                        anchorText.length > existing.name.length -> anchorText
                        else -> existing.name
                    }
                    byPageUrl[key] = existing.copy(name = merged)
                }
                continue
            }

            val displayName = if (anchorText.isNotEmpty()) anchorText else englishSlug
            if (displayName.isEmpty()) continue
            if (displayName.lowercase() in setOf("home", "back", "top", "next", "more", "here", "click here", "news")) {
                continue
            }

            byPageUrl[key] = ParsedDirectoryEntry(
                id = makeStableId(key),
                name = displayName,
                englishSlug = englishSlug.ifEmpty { fileName },
                pageUrl = resolved,
                sourceId = sourceId,
                sourceName = sourceName,
                language = "my",
                priorityScore = computePriorityScore(englishSlug, resolved, "my")
            )
        }
        return byPageUrl.values.toList() to directLinks
    }

    fun parseMediaSayadawPage(
        html: String,
        pageUrl: String,
        fallbackSayadaw: String,
        englishSlug: String,
        targetMediaType: DhammaMediaType,
        sourceIdHint: String = ""
    ): ParsedMediaPage {
        val doc = Jsoup.parse(html, pageUrl)
        val rawTitle = sanitizeText(doc.title())
        val sayadawName = fallbackSayadaw.ifBlank { rawTitle.ifBlank { humanizeSlug(pageUrl.substringAfterLast('/')) } }
        val portraitUrl = extractPortraitUrl(doc, pageUrl, englishSlug)

        val targetRegex = when (targetMediaType) {
            DhammaMediaType.VIDEO -> VIDEO_EXT_RE
            DhammaMediaType.PDF -> PDF_EXT_RE
            DhammaMediaType.AUDIO -> AUDIO_EXT_RE
        }

        val links = mutableListOf<ParsedMediaLink>()
        val seenKeys = hashSetOf<String>()
        var currentSection: String? = null

        for (block in doc.select("h1, h2, h3, h4, p, td, li")) {
            val tag = block.tagName().lowercase()
            if (tag == "td") {
                val hasNested = block.getElementsByTag("table").any { it !== block } ||
                    block.getElementsByTag("p").any { it !== block }
                if (hasNested) continue
            }
            val blockAnchors = block.getElementsByTag("a")
            val mediaAnchors = blockAnchors.filter { a ->
                a.hasAttr("href") && targetRegex.containsMatchIn(a.attr("href").trim())
            }
            if (mediaAnchors.isEmpty()) {
                val hasAnyHref = blockAnchors.any { it.hasAttr("href") }
                if (!hasAnyHref) {
                    val heading = sanitizeText(block.text())
                    val low = heading.lowercase()
                    if (heading.length in 4..140 &&
                        !low.contains("right click") &&
                        !low.contains("copyright") &&
                        !low.contains("adobe")
                    ) {
                        val isBoldOrHeader = tag in setOf("h1", "h2", "h3", "h4") ||
                            block.getElementsByTag("b").isNotEmpty() ||
                            block.getElementsByTag("strong").isNotEmpty() ||
                            block.getElementsByTag("font").any { f ->
                                val sz = f.attr("size")
                                sz == "4" || sz == "5" || sz == "6"
                            }
                        if (isBoldOrHeader) currentSection = heading
                    }
                }
                continue
            }

            val rowText = sanitizeText(block.text())
            val rowThumb = extractRowThumbnail(block, pageUrl).ifBlank { portraitUrl }
            val estSize = parseEstimatedBytes(rowText)
            val estPages = parseEstimatedPageCount(rowText)

            for (anchor in mediaAnchors) {
                val resolved = resolveUrl(anchor.attr("href"), pageUrl) ?: continue
                val extMatch = targetRegex.find(resolved) ?: continue
                val format = extMatch.groupValues[1].uppercase()
                val canonical = canonicalizeUrl(resolved)
                if (!seenKeys.add(canonical)) continue

                var anchorText = sanitizeText(anchor.text())
                if (anchorText.isEmpty() || GENERIC_ANCHOR_RE.matches(anchorText)) {
                    val cleanedRow = rowText
                        .replace(Regex("\\b(mp4|m4v|webm|mkv|pdf|ebook|video|download|right click.*)\\b", RegexOption.IGNORE_CASE), "")
                        .replace(Regex("\\(\\s*\\d+(?:\\.\\d+)?\\s*(?:MB|KB|GB)\\s*\\)", RegexOption.IGNORE_CASE), "")
                        .trim()
                    if (cleanedRow.length in 3..220) {
                        anchorText = cleanedRow
                    }
                }

                val rawFile = resolved.substringAfterLast('/').substringBefore('?').substringBefore('#')
                val fileHuman = humanizeSlug(rawFile)
                val finalTitle = if (anchorText.length >= 2) anchorText else fileHuman.ifEmpty { rawFile }
                val cat = classifyCategory(finalTitle, currentSection, sayadawName, sourceIdHint)
                val itemId = if (targetMediaType == DhammaMediaType.AUDIO) {
                    makeStableId(canonical)
                } else {
                    makeStableId("${targetMediaType.name}:$canonical")
                }

                links.add(
                    ParsedMediaLink(
                        id = itemId,
                        canonicalKey = canonical,
                        title = finalTitle,
                        sayadawName = sayadawName,
                        section = currentSection,
                        format = format,
                        mediaUrl = resolved,
                        thumbnailUrl = rowThumb,
                        category = cat,
                        mediaType = targetMediaType,
                        estimatedSizeBytes = estSize,
                        pageCount = estPages
                    )
                )
            }
        }

        for (anchor in doc.select("a[href]")) {
            val rawHref = anchor.attr("href").trim()
            if (!targetRegex.containsMatchIn(rawHref)) continue
            val resolved = resolveUrl(rawHref, pageUrl) ?: continue
            val canonical = canonicalizeUrl(resolved)
            if (!seenKeys.add(canonical)) continue
            val format = targetRegex.find(resolved)?.groupValues?.get(1)?.uppercase() ?: continue

            val anchorText = sanitizeText(anchor.text())
            val rowText = sanitizeText(anchor.parent()?.text().orEmpty()).ifBlank { anchorText }
            val rawFile = resolved.substringAfterLast('/').substringBefore('?').substringBefore('#')
            val fileHuman = humanizeSlug(rawFile)
            val finalTitle = if (anchorText.length >= 2 && !GENERIC_ANCHOR_RE.matches(anchorText)) {
                anchorText
            } else {
                fileHuman.ifEmpty { rawFile }
            }
            val itemId = if (targetMediaType == DhammaMediaType.AUDIO) {
                makeStableId(canonical)
            } else {
                makeStableId("${targetMediaType.name}:$canonical")
            }

            links.add(
                ParsedMediaLink(
                    id = itemId,
                    canonicalKey = canonical,
                    title = finalTitle,
                    sayadawName = sayadawName,
                    section = null,
                    format = format,
                    mediaUrl = resolved,
                    thumbnailUrl = extractRowThumbnail(anchor, pageUrl).ifBlank { portraitUrl },
                    category = classifyCategory(finalTitle, null, sayadawName, sourceIdHint),
                    mediaType = targetMediaType,
                    estimatedSizeBytes = parseEstimatedBytes(rowText),
                    pageCount = parseEstimatedPageCount(rowText)
                )
            )
        }

        return ParsedMediaPage(
            pageTitle = rawTitle.ifEmpty { sayadawName },
            portraitUrl = portraitUrl,
            links = links
        )
    }

    private fun extractRowThumbnail(el: org.jsoup.nodes.Element, pageUrl: String): String {
        val container = el.closest("tr") ?: el
        for (img in container.select("img[src]")) {
            val rawSrc = img.attr("src").trim()
            if (rawSrc.isEmpty() || rawSrc.startsWith("data:")) continue
            val rawFile = rawSrc.substringAfterLast('/').substringBefore('?').substringBefore('#')
            if (rawFile.isEmpty() || NON_PORTRAIT_FILE_RE.containsMatchIn(rawFile)) continue
            if (!IMG_EXT_RE.containsMatchIn(rawSrc)) continue
            val resolved = resolveUrl(rawSrc, pageUrl)
            if (!resolved.isNullOrBlank()) return resolved
        }
        return ""
    }

    private fun extractDirectorySayadawName(rowText: String, title: String): String {
        val cleaned = rowText.replace(title, "").trim()
        val myanmarSegment = cleaned.split('-', '|', '/', ':')
            .map { it.trim() }
            .firstOrNull { seg -> seg.length >= 3 && seg.any { it in '\u1000'..'\u109F' } }
        return myanmarSegment ?: "ဆရာတော်ဘုရားကြီး"
    }

    private fun toAsciiDigits(text: String): String = buildString(text.length) {
        for (ch in text) {
            if (ch in '၀'..'၉') append(('0'.code + (ch.code - '၀'.code)).toChar())
            else append(ch)
        }
    }

    private fun parseEstimatedBytes(text: String): Long {
        val ascii = toAsciiDigits(text)
        val match = Regex("(\\d+(?:\\.\\d+)?)\\s*(GB|MB|KB)", RegexOption.IGNORE_CASE).find(ascii) ?: return 0L
        val num = match.groupValues[1].toDoubleOrNull() ?: return 0L
        return when (match.groupValues[2].uppercase()) {
            "GB" -> (num * 1024 * 1024 * 1024).toLong()
            "MB" -> (num * 1024 * 1024).toLong()
            "KB" -> (num * 1024).toLong()
            else -> 0L
        }
    }

    private fun parseEstimatedPageCount(text: String): Int {
        val ascii = toAsciiDigits(text)
        val match = Regex("(\\d{1,4})\\s*(?:pages?|pp|မျက်နှာ|စာမျက်နှာ)", RegexOption.IGNORE_CASE).find(ascii)
        return match?.groupValues?.get(1)?.toIntOrNull()?.coerceAtLeast(0) ?: 0
    }

    private fun extractPortraitUrl(doc: org.jsoup.nodes.Document, pageUrl: String, englishSlug: String): String {
        val slugLow = englishSlug.lowercase().trim()
        if (GENERIC_DIR_SLUGS.contains(slugLow)) return ""
        val slugTokens = slugLow.split(Regex("[^a-z0-9]+"))
            .filter {
                it.length >= 4 && it !in setOf(
                    "sayadaw", "bhaddanta", "ashin", "shin", "mp3in", "myanmar", "english", "audio", "class"
                )
            }

        val candidates = mutableListOf<Pair<String, Int>>()
        val seen = hashSetOf<String>()
        val imgs = doc.select("img[src]")
        for (idx in 0 until minOf(imgs.size, 60)) {
            val el = imgs[idx]
            val rawSrc = el.attr("src").trim()
            if (rawSrc.isEmpty() || rawSrc.startsWith("data:")) continue
            if (NON_PORTRAIT_PATH_RE.containsMatchIn(rawSrc)) continue
            val rawFile = rawSrc.substringAfterLast('/').substringBefore('?').substringBefore('#')
            if (rawFile.isEmpty() || NON_PORTRAIT_FILE_RE.containsMatchIn(rawFile)) continue
            if (!IMG_EXT_RE.containsMatchIn(rawSrc)) continue

            val w = el.attr("width").toIntOrNull()
            val h = el.attr("height").toIntOrNull()
            if ((w != null && w in 1..47) || (h != null && h in 1..47)) continue

            val resolved = resolveUrl(rawSrc, pageUrl) ?: continue
            if (!seen.add(resolved)) continue

            val fileName = resolved.substringAfterLast('/').lowercase()
            val alt = el.attr("alt").lowercase()
            var score = 10 - minOf(idx, 10)
            if (Regex("images/[^/]+\\.(gif|jpe?g|png|webp)$", RegexOption.IGNORE_CASE).containsMatchIn(resolved)) score += 6
            if (Regex("\\.(jpe?g|png|webp)$", RegexOption.IGNORE_CASE).containsMatchIn(fileName) && !fileName.contains("small")) score += 3
            if (fileName.contains("small") || fileName.contains("thumb")) score -= 4
            for (tok in slugTokens) {
                if (fileName.contains(tok) || alt.contains(tok)) score += 18
            }
            if (Regex("(sayadaw|bhaddanta|ashin|dr-|ven|monk|u[-_])", RegexOption.IGNORE_CASE).containsMatchIn(fileName)) {
                score += 8
            }
            candidates.add(resolved to score)
        }
        return candidates.maxByOrNull { it.second }?.first ?: ""
    }

    fun classifyCategory(
        title: String,
        section: String?,
        sayadawName: String,
        sourceIdHint: String = ""
    ): DhammaCategory {
        val text = BilingualSearchMap.normalizeNfc("$title ${section.orEmpty()} $sayadawName")
        return when {
            Regex("အဘိဓမ္မာ|ပဋ္ဌာန်း|စာဝါ|စေတသိက်|ဓမ္မာစရိယ|ဝိသုဒ္ဓိမဂ်|abhidhamma|patthana|dhammacariya|cetasika|visuddhimagga|pali")
                .containsMatchIn(text) -> CATEGORY_MAP.getValue("cat-abhidhamma")
            Regex("သတိပဋ္ဌာန်|ကာယာနုပဿနာ|ဝေဒနာနုပဿနာ|စိတ္တာနုပဿနာ|ဓမ္မာနုပဿနာ|satipatthana|mindfulness")
                .containsMatchIn(text) -> CATEGORY_MAP.getValue("cat-satipatthana")
            Regex("တရားစခန်း|ရက်စခန်း|ဝါတွင်း|retreat|camp|day\\s*\\d|စခန်းပွဲ")
                .containsMatchIn(text) -> CATEGORY_MAP.getValue("cat-retreat")
            Regex("အလုပ်ပေး|တရားထိုင်|အာနာပါန|သမထ|ရှုမှတ်|ကမ္မဋ္ဌာန်း|alote|aloat|anapana|meditation|samatha|guided")
                .containsMatchIn(text) -> CATEGORY_MAP.getValue("cat-meditation")
            Regex("မဂ်ဖိုလ်|နိဗ္ဗာန်|သစ္စာလေးပါး|ပဋိစ္စသမုပ္ပါဒ်|သောတာပန်|အရိယာ|မဂ္ဂင်|magga|nibbana|nirvana|paticca|sacca|sotapanna|noble truth")
                .containsMatchIn(text) -> CATEGORY_MAP.getValue("cat-magga-phala")
            Regex("ဝိပဿနာ|အနိစ္စ|ဒုက္ခ|အနတ္တ|ခန္ဓာ|ဉာဏ်စဉ်|vipassana|anicca|dukkha|anatta|insight|khandha")
                .containsMatchIn(text) -> CATEGORY_MAP.getValue("cat-vipassana")
            Regex("ပရိတ်|ဝတ်ရွတ်|မေတ္တာ|သီလ|ဒါန|မင်္ဂလာ|ဓမ္မစကြာ|ဘုရားရှိခိုး|ဂါထာ|နေ့စဉ်|chanting|paritta|metta|sila|dana|mangala|dhammacakka|daily")
                .containsMatchIn(text) -> CATEGORY_MAP.getValue("cat-daily-dhamma")
            sourceIdHint.contains("abhidhamma", ignoreCase = true) -> CATEGORY_MAP.getValue("cat-abhidhamma")
            else -> CATEGORY_MAP.getValue("cat-discourse")
        }
    }
}
