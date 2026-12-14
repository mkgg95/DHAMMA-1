package com.dhammaaudiopro.data.remote

import java.text.Normalizer

data class KeywordAliasGroup(
    val my: List<String>,
    val en: List<String>
)

data class ExpandedQuery(
    val raw: String,
    val normalized: String,
    val tokens: List<String>,
    val expandedTokens: List<String>,
    val tokenGroups: List<List<Pair<String, String>>> = emptyList(),
    val phraseAliases: List<Pair<String, String>> = emptyList()
)

/**
 * Unified Myanmar Unicode & bilingual search normalizer, tokenizer, and relevance scorer.
 */
object BilingualSearchMap {
    private val INVISIBLE_CHARS_RE = Regex("[\\u200B\\u200C\\u200D\\uFEFF\\u00AD\\u2060]")
    private val WHITESPACE_RE = Regex("\\s+")
    private val SPLIT_RE = Regex("[\\s,،။၊/\\\\|_\\-()\\[\\]{}:;·•\"'“”‘’?!]+")
    private val ASCII_WORD_RE = Regex("^[a-z0-9\\-]+$")

    val ALIAS_GROUPS: List<KeywordAliasGroup> = listOf(
        KeywordAliasGroup(listOf("မိုးကုတ်", "မိုးကုတ်ဆရာတော်", "ဦးဝိမလ"), listOf("mogok", "wimala", "mogoksayadaw")),
        KeywordAliasGroup(listOf("သီတဂူ", "သီတဂူဆရာတော်", "ဦးဉာဏိဿရ"), listOf("sitagu", "sidagu", "nyanissara", "unyanissara")),
        KeywordAliasGroup(listOf("နန္ဒမာလာ", "နန္ဒမာလာဘိဝံသ", "ပါမောက္ခချုပ်"), listOf("nandamala", "nandamalabhivamsa")),
        KeywordAliasGroup(listOf("ပိုင်းလော့", "ပိုင်းလော့ဆရာတော်", "ဇေယျပဏ္ဍိတ"), listOf("pilot", "jeyapandita")),
        KeywordAliasGroup(listOf("အောက်စဖို့ဒ်", "ဓမ္မသာမိ"), listOf("oxford", "dhammasami")),
        KeywordAliasGroup(listOf("ချမ်းမြေ့", "ဇနကာဘိဝံသ"), listOf("chanmyay", "janakabhivamsa")),
        KeywordAliasGroup(listOf("ဖားအောက်", "ဖားအောက်ဆရာတော်"), listOf("paauk", "pa-auk", "pa auk")),
        KeywordAliasGroup(listOf("မဟာစည်", "မဟာစည်ဆရာတော်"), listOf("mahasi")),
        KeywordAliasGroup(listOf("ဇောတိက", "ဦးဇောတိက"), listOf("jotika", "ujotika")),
        KeywordAliasGroup(listOf("သီလာနန္ဒ", "ဦးသီလာနန္ဒ"), listOf("silananda")),
        KeywordAliasGroup(listOf("ဆန္ဒာဓိက", "ရွှေပါရမီ"), listOf("sandadika", "shweparami", "shwe parami", "ashin sandadika")),
        KeywordAliasGroup(listOf("တေဇနိယ", "ဦးတေဇနိယ", "ရွှေဥမင်"), listOf("tejaniya", "ashin tejaniya", "shwe oo min")),
        KeywordAliasGroup(listOf("မြောက်ဦး", "ဝါယာမိန္ဒ"), listOf("mrauk", "waryamainda")),
        KeywordAliasGroup(listOf("အောင်ဆန်း", "အောင်ဆန်းဆရာတော်"), listOf("aungsan")),
        KeywordAliasGroup(listOf("သုမင်္ဂလ", "ဒယ်အိုး"), listOf("thumingala")),
        KeywordAliasGroup(listOf("မုံလယ်", "ဦးသံဝရ"), listOf("monelei", "thanwara")),
        KeywordAliasGroup(listOf("မင်းကွန်း", "တိပိဋက"), listOf("mingun", "tipitaka", "tipitakadhara")),
        KeywordAliasGroup(listOf("ဝေဘူ", "ဝေဘူဆရာတော်"), listOf("webu")),
        KeywordAliasGroup(listOf("စွန်းလွန်း", "စွန်းလွန်းဆရာတော်"), listOf("sunlun")),
        KeywordAliasGroup(listOf("လယ်တီ", "လယ်တီဆရာတော်"), listOf("ledi")),
        KeywordAliasGroup(listOf("ဓမ္မစကြာ", "ဓမ္မစက္က"), listOf("dhammacakka", "dhammacakkappavattana", "dhammasyatkyar", "dhammasetkyar")),
        KeywordAliasGroup(listOf("အနတ္တလက္ခဏာ", "အနတ္တလက္ခဏ", "အနတ္တ"), listOf("anatta", "anattalakkhana")),
        KeywordAliasGroup(listOf("သတိပဋ္ဌာန်", "သတိပဌာန်", "မဟာသတိပဋ္ဌာန်", "သတိ"), listOf("satipatthana", "thatipahtan", "mindfulness")),
        KeywordAliasGroup(listOf("ပဋိစ္စသမုပ္ပါဒ်", "ပဋိစ္စသမုပ္ပါဒ"), listOf("paticcasamuppada", "dependent origination")),
        KeywordAliasGroup(listOf("ဝိပဿနာ", "အလုပ်ပေး", "ကမ္မဋ္ဌာန်း", "ကမ္မဌာန်း"), listOf("vipassana", "meditation", "insight", "kammatthana", "alotepay", "aloatpay")),
        KeywordAliasGroup(listOf("အဘိဓမ္မာ", "အဘိဓမ္မ"), listOf("abhidhamma")),
        KeywordAliasGroup(listOf("မေတ္တာ", "မေတ္တာသုတ်", "မေတ္တသုတ်"), listOf("metta", "mettasutta", "loving kindness", "loving-kindness")),
        KeywordAliasGroup(listOf("သီလ", "သီလပေး"), listOf("sila", "precepts", "morality")),
        KeywordAliasGroup(listOf("ဒါန"), listOf("dana", "generosity")),
        KeywordAliasGroup(listOf("ဝတ်ရွတ်စဉ်", "ပရိတ်", "ပရိတ်ကြီး", "ပဋ္ဌာန်း", "ပဌာန်း", "ပဋ္ဌာန်"), listOf("chanting", "paritta", "patthana")),
        KeywordAliasGroup(listOf("နိဗ္ဗာန်", "နိဗ္ဗာန"), listOf("nibbana", "nirvana")),
        KeywordAliasGroup(listOf("မင်္ဂလသုတ်", "မင်္ဂလာသုတ်"), listOf("mangala", "mangalasutta")),
        KeywordAliasGroup(listOf("ရတနသုတ်", "ရတနာသုတ်"), listOf("ratana", "ratanasutta")),
        KeywordAliasGroup(listOf("ဗောဇ္ဈင်္ဂသုတ်", "ဗောဇ္ဈင်သုတ်", "ဗောဇ္ဈင်"), listOf("bojjhanga", "bojjhangasutta")),
        KeywordAliasGroup(listOf("ကမ္မ", "ကံ"), listOf("kamma", "karma"))
    )

    private val NORMALIZED_ALIAS_GROUPS: List<List<String>> by lazy {
        ALIAS_GROUPS.map { group ->
            (group.my + group.en).map { normalizeForSearch(it) }.distinct().filter { it.isNotEmpty() }
        }
    }

    private fun myanmarCombiningRank(ch: Char): Int = when (ch) {
        '\u103B' -> 1 // medial ya
        '\u103C' -> 2 // medial ra
        '\u103D' -> 3 // medial wa
        '\u103E' -> 4 // medial ha
        '\u1031' -> 5 // vowel e
        '\u102D', '\u102E', '\u1032' -> 6 // vowel i, ii, ai
        '\u102F', '\u1030' -> 7 // vowel u, uu
        '\u102B', '\u102C' -> 8 // vowel tall aa, aa
        '\u1036' -> 9 // anusvara
        '\u103A' -> 10 // asat
        '\u1037' -> 11 // dot below (aukmyit)
        '\u1038' -> 12 // visarga
        else -> -1
    }

    private fun canonicalizeMyanmarOrder(input: String): String {
        if (input.length < 2) return input
        var hasMyanmar = false
        for (c in input) {
            if (c in '\u1000'..'\u109F') {
                hasMyanmar = true
                break
            }
        }
        if (!hasMyanmar) return input

        // Fold visually identical Myanmar letter decompositions first
        val folded = input
            .replace("\u1025\u102E", "\u1026") // ဦ -> ဦ
            .replace("\u101E\u103C\u1031\u102C\u103A", "\u102A") // သြော် -> ဪ
            .replace("\u101E\u103C", "\u1029") // သြ -> ဩ
            .replace("\u1005\u103B", "\u1008") // စျ -> ဈ

        val chars = folded.toCharArray()
        var i = 0
        while (i < chars.size) {
            if (myanmarCombiningRank(chars[i]) < 0) {
                i++
                continue
            }
            val start = i
            while (i < chars.size && myanmarCombiningRank(chars[i]) >= 0) {
                i++
            }
            val end = i
            if (end - start > 1) {
                // Insertion sort small combining run (typically 2-4 chars) by UTN #11 rank
                for (j in (start + 1) until end) {
                    val key = chars[j]
                    val keyRank = myanmarCombiningRank(key)
                    var k = j - 1
                    while (k >= start && myanmarCombiningRank(chars[k]) > keyRank) {
                        chars[k + 1] = chars[k]
                        k--
                    }
                    chars[k + 1] = key
                }
            }
        }
        return String(chars)
    }

    fun normalizeNfc(text: String): String {
        if (text.isEmpty()) return ""
        val stripped = INVISIBLE_CHARS_RE.replace(text, "").replace('\u00A0', ' ')
        val nfc = Normalizer.normalize(stripped, Normalizer.Form.NFC)
        val myanmarCanonical = canonicalizeMyanmarOrder(nfc)
        return WHITESPACE_RE.replace(myanmarCanonical, " ").lowercase().trim()
    }

    /**
     * Normalizes text for search matching: NFC + Myanmar canonical combining order +
     * zero-width removal + Myanmar digit folding (၀-၉ -> 0-9).
     */
    fun normalizeForSearch(text: String): String {
        val base = normalizeNfc(text)
        if (base.isEmpty()) return ""
        var hasMyanmarDigit = false
        for (c in base) {
            if (c in '\u1040'..'\u1049') {
                hasMyanmarDigit = true
                break
            }
        }
        if (!hasMyanmarDigit) return base
        val out = StringBuilder(base.length)
        for (c in base) {
            if (c in '\u1040'..'\u1049') {
                out.append(('0'.code + (c.code - '\u1040'.code)).toChar())
            } else {
                out.append(c)
            }
        }
        return out.toString()
    }

    /**
     * Strips whitespace and punctuation separators so compound words written with or without
     * spaces (common in Myanmar script) match symmetrically.
     */
    fun compactForSearch(normalizedText: String): String {
        if (normalizedText.isEmpty()) return ""
        return SPLIT_RE.replace(normalizedText, "")
    }

    fun expandSearchQuery(rawQuery: String): ExpandedQuery {
        val normalized = normalizeForSearch(rawQuery)
        val rawTokens = normalized
            .split(SPLIT_RE)
            .map { it.trim() }
            .filter { it.isNotEmpty() }

        val effectiveTokens = when {
            rawTokens.isNotEmpty() -> rawTokens
            normalized.isNotEmpty() -> listOf(normalized)
            else -> emptyList()
        }

        val expandedSet = linkedSetOf<String>()
        expandedSet.addAll(effectiveTokens)
        if (normalized.isNotEmpty()) expandedSet.add(normalized)

        val tokenGroups = ArrayList<List<Pair<String, String>>>(effectiveTokens.size)
        for (tok in effectiveTokens) {
            val groupTerms = linkedSetOf(tok)
            val tokAscii = ASCII_WORD_RE.matches(tok)
            for (allTerms in NORMALIZED_ALIAS_GROUPS) {
                val hit = allTerms.any { term ->
                    term == tok ||
                        (tokAscii && tok.length >= 3 && term.startsWith(tok)) ||
                        (tok.length >= 4 && term.length >= 4 && tok.startsWith(term))
                }
                if (hit) {
                    groupTerms.addAll(allTerms)
                }
            }
            expandedSet.addAll(groupTerms)
            tokenGroups.add(groupTerms.map { it to compactForSearch(it) })
        }

        val phraseAliasSet = linkedSetOf<String>()
        if (normalized.isNotEmpty()) {
            val normAscii = ASCII_WORD_RE.matches(normalized)
            for (allTerms in NORMALIZED_ALIAS_GROUPS) {
                val hit = allTerms.any { term ->
                    term == normalized ||
                        (normAscii && normalized.length >= 4 && term.startsWith(normalized)) ||
                        (normalized.length >= 4 && term.length >= 4 && normalized.contains(term) && effectiveTokens.size == 1)
                }
                if (hit) {
                    phraseAliasSet.addAll(allTerms)
                }
            }
            expandedSet.addAll(phraseAliasSet)
        }

        val phraseAliases = phraseAliasSet.map { it to compactForSearch(it) }

        return ExpandedQuery(
            raw = rawQuery,
            normalized = normalized,
            tokens = effectiveTokens,
            expandedTokens = expandedSet.toList(),
            tokenGroups = tokenGroups,
            phraseAliases = phraseAliases
        )
    }

    private fun containsTerm(
        hayNorm: String,
        hayCompact: String,
        term: String,
        termCompact: String
    ): Boolean {
        if (term.isEmpty()) return false
        if (hayNorm.contains(term)) return true
        return termCompact.length >= 2 && hayCompact.contains(termCompact)
    }

    /**
     * Checks whether all query token groups (or a full-phrase bilingual alias) match the given
     * already-normalized haystack + compact haystack.
     */
    fun matchesNormalized(
        expanded: ExpandedQuery,
        hayNorm: String,
        hayCompact: String
    ): Boolean {
        if (expanded.normalized.isEmpty()) return true
        if (hayNorm.isEmpty()) return false

        val queryCompact = compactForSearch(expanded.normalized)
        if (containsTerm(hayNorm, hayCompact, expanded.normalized, queryCompact)) {
            return true
        }

        if (expanded.tokenGroups.isNotEmpty()) {
            val allTokensMatched = expanded.tokenGroups.all { group ->
                group.any { (term, termCompact) ->
                    containsTerm(hayNorm, hayCompact, term, termCompact)
                }
            }
            if (allTokensMatched) return true
        }

        if (expanded.phraseAliases.isNotEmpty()) {
            return expanded.phraseAliases.any { (term, termCompact) ->
                containsTerm(hayNorm, hayCompact, term, termCompact)
            }
        }
        return false
    }

    fun matchesText(expanded: ExpandedQuery, rawText: String): Boolean {
        if (expanded.normalized.isEmpty()) return true
        val norm = normalizeForSearch(rawText)
        return matchesNormalized(expanded, norm, compactForSearch(norm))
    }

    /**
     * Scores an audio entry against [expanded]; returns 0 when the entry does not match,
     * or a positive relevance score (> 0) for ranking exact/title/teacher/multi-field hits.
     */
    fun scoreAudioMatch(
        expanded: ExpandedQuery,
        titleNorm: String,
        titleCompact: String,
        teacherNorm: String,
        teacherCompact: String,
        allNorm: String,
        allCompact: String
    ): Int {
        val normQ = expanded.normalized
        if (normQ.isEmpty()) return 1

        if (!matchesNormalized(expanded, allNorm, allCompact)) {
            return 0
        }

        var score = 10
        val compactQ = compactForSearch(normQ)

        when {
            titleNorm == normQ || (compactQ.length >= 2 && titleCompact == compactQ) -> score += 1000
            titleNorm.startsWith(normQ) -> score += 520
            titleNorm.contains(normQ) -> score += 340
            compactQ.length >= 2 && titleCompact.contains(compactQ) -> score += 290
        }

        when {
            teacherNorm == normQ -> score += 260
            teacherNorm.contains(normQ) -> score += 200
            compactQ.length >= 2 && teacherCompact.contains(compactQ) -> score += 170
        }

        var directTokensInTitle = 0
        var directTokensInTeacher = 0
        for (tok in expanded.tokens) {
            val tokCompact = compactForSearch(tok)
            if (containsTerm(titleNorm, titleCompact, tok, tokCompact)) {
                directTokensInTitle++
                score += 65
            } else if (containsTerm(teacherNorm, teacherCompact, tok, tokCompact)) {
                directTokensInTeacher++
                score += 45
            } else if (containsTerm(allNorm, allCompact, tok, tokCompact)) {
                score += 25
            }
        }

        if (expanded.tokens.isNotEmpty() && directTokensInTitle == expanded.tokens.size) {
            score += 180
        } else if (expanded.tokens.isNotEmpty() && (directTokensInTitle + directTokensInTeacher) >= expanded.tokens.size) {
            score += 90
        }

        return score
    }
}

