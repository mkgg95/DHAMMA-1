package com.dhammaaudiopro.data.remote

import com.dhammaaudiopro.data.model.DhammaCatalogConstants
import com.dhammaaudiopro.data.model.DhammaCategory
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

/**
 * Direct native HTML crawler & parser for dhammadownload.com (Myanmar & English directories).
 * Faithfully ports server/sources/DhammaDownloadParser.ts and server/libraryIndex.ts.
 */
object DhammaDownloadScraper {
    const val MYANMAR_DIR_URL = "https://www.dhammadownload.com/AudioInMyanmar.htm"
    const val ENGLISH_DIR_URL = "https://www.dhammadownload.com/AudioInEnglish.htm"
    const val ABHIDHAMMA_MM_DIR_URL = "https://www.dhammadownload.com/AbhidhammaInMyanmar.htm"
    const val ABHIDHAMMA_EN_DIR_URL = "https://www.dhammadownload.com/AbhidhammaInEnglish.htm"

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
    private val HTML_EXT_RE = Regex("\\.htm[l]?$", RegexOption.IGNORE_CASE)
    private val VIDEO_EBOOK_RE = Regex("(?:video|ebook|vcd|dvd|pdf)", RegexOption.IGNORE_CASE)
    private val AUDIO_HINT_RE = Regex("(?:mp3|audio|wma)", RegexOption.IGNORE_CASE)
    private val GENERIC_ANCHOR_RE = Regex("^(mp3|wma|m4a|download|play|audio|listen|\\d+\\.?)$", RegexOption.IGNORE_CASE)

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

    private fun resolveUrl(href: String, baseUrl: String): String? {
        return try {
            val resolved = URL(URL(baseUrl), href.trim().replace(" ", "%20")).toString()
            normalizeHttps(resolved)
        } catch (_: Exception) {
            null
        }
    }

    fun canonicalizeUrl(url: String): String {
        return try {
            val parsed = URL(url)
            val host = parsed.host.lowercase().removePrefix("www.")
            val decodedPath = try {
                URLDecoder.decode(parsed.path, "UTF-8")
            } catch (_: Exception) {
                parsed.path
            }
            "$host${decodedPath.lowercase().replace(Regex("/+"), "/")}"
        } catch (_: Exception) {
            url.lowercase().trim()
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
        val noExt = filename.replace(Regex("\\.(htm|html|mp3|m4a|wma|wav|ogg)$", RegexOption.IGNORE_CASE), "")
        val decoded = try {
            URLDecoder.decode(noExt, "UTF-8")
        } catch (_: Exception) {
            noExt
        }
        return sanitizeText(
            decoded
                .replace(Regex("[-_]+"), " ")
                .replace(Regex("\\b(mp3|inmyanmar|myanmar|english|audio|wma)\\b", RegexOption.IGNORE_CASE), "")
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
