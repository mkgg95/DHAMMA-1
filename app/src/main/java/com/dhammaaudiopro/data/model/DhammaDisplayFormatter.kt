package com.dhammaaudiopro.data.model

import java.net.URLDecoder

/**
 * Formats raw scraped audio titles, section headings, and Sayadaw names into clean,
 * human-readable display strings without altering original audio URLs, filenames,
 * or Room entity search keys, and without inventing or machine-translating unverified names.
 */
object DhammaDisplayFormatter {

    private val INVISIBLE_CHARS_RE = Regex("[\\u200B\\u200C\\u200D\\uFEFF\\u00AD\\u2060]")
    private val MULTI_SPACE_RE = Regex("\\s+")
    private val MYANMAR_CHAR_RE = Regex("[\\u1000-\\u109F]")
    private val AUDIO_EXT_RE = Regex("(?:\\.(?:mp3|m4a|wav|ogg|aac|flac|wma))+(?:\\?.*)?$", RegexOption.IGNORE_CASE)
    private val HTML_EXT_RE = Regex("(?:-(?:mp3|audio|wma))?\\.htm[l]?$", RegexOption.IGNORE_CASE)

    // Filename-style prefix patterns such as "01d Introduction", "07) Lecture 4-1", "Track 01 - ..."
    private val TRACK_ALPHA_PREFIX_RE = Regex("^0*\\d{1,3}[A-Za-z]{1,2}\\s*[)._:-]?\\s+(?=[A-Za-z\\u1000-\\u109F])")
    private val TRACK_PAREN_PREFIX_RE = Regex("^[\\[(]?0*\\d{1,3}[\\])]\\s*[-._:]?\\s*(?=[A-Za-z\\u1000-\\u109F])")
    private val TRACK_WORD_PREFIX_RE = Regex(
        "^(?:Track|Audio|Disc|Disk|CD)\\s*0*\\d{1,3}\\s*[-–—:.)]+\\s*(?=[A-Za-z\\u1000-\\u109F])",
        RegexOption.IGNORE_CASE
    )
    private val LEADING_ZERO_CODE_RE = Regex("^(?:0\\d{1,2}|\\d{2,3}\\s*[-_.])\\s*(?=[A-Za-z])")

    private val GENERIC_TRACK_TITLE_RE = Regex(
        "^(?:intro(?:duction)?|lecture|talk|session|lesson|chapter|day|part|track|discourse|q\\s*&\\s*a|questions?\\s*&?\\s*answers?|အပိုင်း|ပိုင်း|နိဒါန်း)(?:\\s*[-–—:#().\\d\\u1040-\\u1049]*)?$",
        RegexOption.IGNORE_CASE
    )
    private val GENERIC_SECTION_RE = Regex(
        "^(?:mp3|audio|tracks?|playlist|downloads?|all)$",
        RegexOption.IGNORE_CASE
    )
    private val NON_ALNUM_RE = Regex("[^a-z0-9]+")

    private data class VerifiedSayadawName(
        val keywords: List<String>,
        val myanmarName: String
    )

    // Verified Myanmar Sayadaw names sourced strictly from DhammaCatalogConstants and BilingualSearchMap.
    private val VERIFIED_SAYADAW_NAMES = listOf(
        VerifiedSayadawName(
            keywords = listOf("silananda", "u silananda"),
            myanmarName = "ဆရာတော်ကြီး ဦးသီလာနန္ဒာဘိဝံသ"
        ),
        VerifiedSayadawName(
            keywords = listOf("nyanissara", "unyanissara", "sitagu", "sidagu"),
            myanmarName = "သီတဂူဆရာတော် ဒေါက်တာအရှင်ဉာဏိဿရ"
        ),
        VerifiedSayadawName(
            keywords = listOf("nandamala", "nandamalabhivamsa"),
            myanmarName = "ပါမောက္ခချုပ်ဆရာတော် ဒေါက်တာဘဒ္ဒန္တနန္ဒမာလာဘိဝံသ"
        ),
        VerifiedSayadawName(
            keywords = listOf("mahasi"),
            myanmarName = "မဟာစည်ဆရာတော်ဘုရားကြီး"
        ),
        VerifiedSayadawName(
            keywords = listOf("mogok", "mogoksayadaw"),
            myanmarName = "မိုးကုတ်ဆရာတော်ဘုရားကြီး"
        ),
        VerifiedSayadawName(
            keywords = listOf("paauk", "pa auk"),
            myanmarName = "ဖားအောက်တောရဆရာတော်ဘုရားကြီး"
        ),
        VerifiedSayadawName(
            keywords = listOf("sandadika", "shweparami", "shwe parami"),
            myanmarName = "ရွှေပါရမီတောရဆရာတော် အရှင်ဆန္ဒာဓိက"
        ),
        VerifiedSayadawName(
            keywords = listOf("chanmyay", "janakabhivamsa"),
            myanmarName = "ချမ်းမြေ့ဆရာတော် အရှင်ဇနကာဘိဝံသ"
        ),
        VerifiedSayadawName(
            keywords = listOf("jotika", "ujotika"),
            myanmarName = "မဟာမြိုင်တောရ ဆရာတော် ဦးဇောတိက"
        ),
        VerifiedSayadawName(
            keywords = listOf("tejaniya", "shwe oo min", "shweoomin"),
            myanmarName = "ရွှေဥမင်ဆရာတော် အရှင်တေဇနိယ"
        ),
        VerifiedSayadawName(
            keywords = listOf("oxford", "dhammasami"),
            myanmarName = "အောက်စဖို့ဒ်ဆရာတော် ဒေါက်တာအရှင်ဓမ္မသာမိ"
        ),
        VerifiedSayadawName(
            keywords = listOf("pilot", "pilote", "jeyapandita"),
            myanmarName = "ပိုင်းလော့ဆရာတော် အရှင်ဇေယျပဏ္ဍိတ"
        ),
        VerifiedSayadawName(
            keywords = listOf("mingun", "vicittasarabhivamsa"),
            myanmarName = "မင်းကွန်းဆရာတော်ဘုရားကြီး ဦးဝိစိတ္တသာရာဘိဝံသ"
        ),
        VerifiedSayadawName(
            keywords = listOf("webu"),
            myanmarName = "ဝေဘူဆရာတော်ဘုရားကြီး"
        ),
        VerifiedSayadawName(
            keywords = listOf("sunlun"),
            myanmarName = "စွန်းလွန်းဆရာတော်ဘုရားကြီး"
        ),
        VerifiedSayadawName(
            keywords = listOf("ledi"),
            myanmarName = "လယ်တီဆရာတော်ဘုရားကြီး"
        ),
        VerifiedSayadawName(
            keywords = listOf("mrauk", "waryamainda"),
            myanmarName = "မြောက်ဦးဆရာတော် အရှင်ဝါယာမိန္ဒ"
        ),
        VerifiedSayadawName(
            keywords = listOf("aungsan", "aung san"),
            myanmarName = "အောင်ဆန်းဆရာတော်"
        ),
        VerifiedSayadawName(
            keywords = listOf("thumingala"),
            myanmarName = "ဒယ်အိုးဆရာတော် ဦးသုမင်္ဂလ"
        ),
        VerifiedSayadawName(
            keywords = listOf("monelei", "thanwara"),
            myanmarName = "မုံလယ်ဆရာတော် ဦးသံဝရ"
        ),
        VerifiedSayadawName(
            keywords = listOf("chanting"),
            myanmarName = "ဝတ်ရွတ်စဉ်တရားတော်များ"
        )
    )

    private val TRAILING_ASCII_PARENS_RE = Regex("\\s*[(\\[][A-Za-z][A-Za-z0-9\\s.,'&:/-]*[)\\]]\\s*$")
    private val TRAILING_ASCII_TECH_TAG_RE = Regex("\\s*\\((?:MP3|M4A|WMA|WAV|OGG|AAC|FLAC|AUDIO|ENGLISH|ENG)\\)\\s*$", RegexOption.IGNORE_CASE)

    fun hasMyanmarScript(text: String): Boolean = MYANMAR_CHAR_RE.containsMatchIn(text)

    private val URL_PREFIX_RE = Regex("^(?:https?://|www\\.)", RegexOption.IGNORE_CASE)
    private val DOMAIN_PATH_RE = Regex("^[a-z0-9-]+\\.(?:com|org|net|mm|info|io|edu)/", RegexOption.IGNORE_CASE)
    private val MEDIA_EXT_RE = Regex("(?:\\.(?:mp3|mp4|m4a|wav|ogg|aac|flac|wma|mkv|webm|avi|mov|pdf))+(?:\\?.*)?$", RegexOption.IGNORE_CASE)
    private val QUERY_OR_FRAGMENT_RE = Regex("[?#].*$")

    fun isUrlLike(raw: String): Boolean {
        val trimmed = INVISIBLE_CHARS_RE.replace(raw, "").trim()
        if (trimmed.isEmpty()) return false
        return URL_PREFIX_RE.containsMatchIn(trimmed) ||
            DOMAIN_PATH_RE.containsMatchIn(trimmed) ||
            trimmed.contains("dhammadownload.com", ignoreCase = true)
    }

    private fun extractReadableFromUrl(raw: String): String {
        var text = INVISIBLE_CHARS_RE.replace(raw, "").trim()
        text = QUERY_OR_FRAGMENT_RE.replace(text, "").trim()
        text = runCatching { URLDecoder.decode(text, "UTF-8") }.getOrDefault(text)
        text = URL_PREFIX_RE.replace(text, "")
        text = text.trimEnd('/')
        val segments = text.split('/').filter { it.isNotBlank() }
        // Prefer the last path segment; if it's purely numeric/generic, fall back to previous segment
        val candidate = segments.lastOrNull()?.let { last ->
            val cleanLast = MEDIA_EXT_RE.replace(HTML_EXT_RE.replace(last, ""), "").trim()
            if (cleanLast.length <= 2 && segments.size >= 2) {
                segments[segments.lastIndex - 1]
            } else {
                last
            }
        } ?: text
        var cleaned = MEDIA_EXT_RE.replace(candidate, "").trim()
        cleaned = HTML_EXT_RE.replace(cleaned, "").trim()
        cleaned = cleaned.replace('_', ' ').replace('-', ' ')
        return MULTI_SPACE_RE.replace(cleaned, " ").trim()
    }

    private fun cleanRawLabel(raw: String, stripAudioExt: Boolean = true): String {
        var text = INVISIBLE_CHARS_RE.replace(raw, "").trim()
        if (text.isEmpty()) return ""
        if (isUrlLike(text)) {
            return extractReadableFromUrl(text)
        }
        if (text.contains("%20", ignoreCase = true) || text.contains("%28") || text.contains("%29")) {
            text = runCatching { URLDecoder.decode(text, "UTF-8") }.getOrDefault(text)
        }
        if (stripAudioExt) {
            text = AUDIO_EXT_RE.replace(text, "").trim()
        }
        text = HTML_EXT_RE.replace(text, "").trim()
        if (!text.contains(' ') && text.contains('_')) {
            text = text.replace('_', ' ')
        }
        return MULTI_SPACE_RE.replace(text, " ").trim()
    }

    private fun stripRedundantEnglishSuffix(text: String): String {
        var current = TRAILING_ASCII_TECH_TAG_RE.replace(text, "").trim()
        if (hasMyanmarScript(current)) {
            val stripped = TRAILING_ASCII_PARENS_RE.replace(current, "").trim()
            if (stripped.isNotEmpty() && hasMyanmarScript(stripped)) {
                current = stripped
            }
        }
        return current
    }

    fun formatSectionName(rawSection: String?): String? {
        if (rawSection.isNullOrBlank()) return null
        if (isUrlLike(rawSection)) return null
        val cleaned = stripRedundantEnglishSuffix(
            cleanRawLabel(rawSection, stripAudioExt = true)
                .trim(' ', '-', '–', '—', ':', '|', '·')
        )
        if (cleaned.isEmpty() || GENERIC_SECTION_RE.matches(cleaned)) return null
        return cleaned
    }

    fun formatSayadawName(rawName: String, englishSlug: String = ""): String {
        val cleanedName = cleanRawLabel(rawName, stripAudioExt = true)
        if (cleanedName.isEmpty()) {
            val cleanedSlug = cleanRawLabel(englishSlug, stripAudioExt = true)
            return if (cleanedSlug.isEmpty()) "" else resolveEnglishSayadawName(cleanedSlug, "") ?: cleanedSlug
        }
        if (MYANMAR_CHAR_RE.containsMatchIn(cleanedName)) {
            return stripRedundantEnglishSuffix(cleanedName)
        }
        return resolveEnglishSayadawName(cleanedName, cleanRawLabel(englishSlug, stripAudioExt = true))
            ?: cleanedName
    }

    private fun resolveEnglishSayadawName(name: String, slug: String): String? {
        val combined = "$name $slug".lowercase()
        val spaced = MULTI_SPACE_RE.replace(NON_ALNUM_RE.replace(combined, " "), " ").trim()
        if (spaced.isEmpty()) return null
        val padded = " $spaced "
        val compact = spaced.replace(" ", "")

        for (entry in VERIFIED_SAYADAW_NAMES) {
            val matched = entry.keywords.any { kw ->
                val cleanKw = MULTI_SPACE_RE.replace(NON_ALNUM_RE.replace(kw.lowercase(), " "), " ").trim()
                val compactKw = cleanKw.replace(" ", "")
                padded.contains(" $cleanKw ") || (compactKw.length >= 6 && compact.contains(compactKw))
            }
            if (matched) return entry.myanmarName
        }
        return null
    }

    fun formatAudioTitle(
        rawTitle: String,
        section: String? = null,
        categoryName: String = ""
    ): String {
        val baseCleaned = cleanRawLabel(rawTitle, stripAudioExt = true)
        if (baseCleaned.isEmpty()) return if (isUrlLike(rawTitle)) "တရားတော်" else rawTitle.trim()

        var title = baseCleaned
        var changed = true
        var guard = 0
        while (changed && guard < 3) {
            changed = false
            guard++
            val afterWord = TRACK_WORD_PREFIX_RE.replace(title, "").trim()
            if (afterWord.isNotEmpty() && afterWord != title) {
                title = afterWord
                changed = true
            }
            val afterAlpha = TRACK_ALPHA_PREFIX_RE.replace(title, "").trim()
            if (afterAlpha.isNotEmpty() && afterAlpha != title) {
                title = afterAlpha
                changed = true
            }
            val afterParen = TRACK_PAREN_PREFIX_RE.replace(title, "").trim()
            if (afterParen.isNotEmpty() && afterParen != title) {
                title = afterParen
                changed = true
            }
            val afterLeadingCode = LEADING_ZERO_CODE_RE.replace(title, "").trim()
            if (afterLeadingCode.isNotEmpty() && afterLeadingCode != title) {
                title = afterLeadingCode
                changed = true
            }
        }
        title = stripRedundantEnglishSuffix(
            title.trimStart('-', '–', '—', ':', '|', '.', ' ').ifEmpty { baseCleaned }
        )

        val cleanSection = formatSectionName(section)
        if (!cleanSection.isNullOrBlank() &&
            hasMyanmarScript(cleanSection) &&
            GENERIC_TRACK_TITLE_RE.matches(title)
        ) {
            val normTitle = title.lowercase()
            val normSection = cleanSection.lowercase()
            val normCategory = categoryName.trim().lowercase()
            val sectionAlreadyPresent = normTitle.contains(normSection) || normSection.contains(normTitle)
            val sectionRepeatsCategory = normCategory.isNotEmpty() && normSection == normCategory
            if (!sectionAlreadyPresent && !sectionRepeatsCategory) {
                return "$cleanSection — $title"
            }
        }
        return title
    }
}
