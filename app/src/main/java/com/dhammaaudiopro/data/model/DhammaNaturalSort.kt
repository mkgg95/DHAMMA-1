package com.dhammaaudiopro.data.model

import com.dhammaaudiopro.data.remote.BilingualSearchMap
import java.math.BigInteger

/**
 * Pure, deterministic natural numeric sorting helper for Myanmar and English Dhamma audio titles.
 *
 * Ensures multi-part series such as:
 * - "အပိုင်း (၁)", "အပိုင်း (၂)", ..., "အပိုင်း (၁၀)"
 * - "Part 1", "Part 2", ..., "Part 10"
 * - "01", "02", ..., "10"
 * always appear in true ascending numeric order (1 -> 2 -> ... -> 10) rather than string order
 * (1 -> 10 -> 2), without grouping rows into folders or altering original titles/URLs.
 */
object DhammaTitleNaturalSort {

    private val DATE_EXPR_RE = Regex(
        """\b\d{1,2}\s*[-/.]\s*\d{1,2}\s*[-/.]\s*\d{2,4}\b"""
    )

    // Priority 1: Explicit part/episode markers in Myanmar or English
    private val EXPLICIT_PART_RE = Regex(
        """(?i)(?:\(\s*)?(?:တရားအမှတ်|အပိုင်း|ပိုင်း|အမှတ်စဉ်|အမှတ်|အခန်း|သင်ခန်းစာ|အပုဒ်|ပုဒ်|အကြိမ်|စဉ်|\b(?:part|pt\.?|ep\.?|episode|chapter|track|no\.?|vol\.?|disc))\s*[-:._#(/]*\s*(\d{1,4})(?:\s*[-./]\s*(\d{1,3}))?\s*\)?"""
    )

    // Priority 2a: Trailing parenthesized / bracketed number, e.g. "တရားတော် (10)"
    private val TRAILING_PAREN_NUM_RE = Regex(
        """[\(\[]\s*(\d{1,4})\s*[\)\]]\s*$"""
    )

    // Priority 2b: Trailing separator + number, e.g. "တရားတော် - 10" or "Sutta 2"
    private val TRAILING_SEP_NUM_RE = Regex(
        """(?:[-–—·_:/|]|\s+)\s*(\d{1,3})\s*$"""
    )

    // Priority 2c: Leading numbered list item, e.g. "10. မင်္ဂလသုတ်", "၁။ မင်္ဂလသုတ်", "01_Title", "10-Title", "(2) Title"
    private val LEADING_NUM_RE = Regex(
        """^\s*(?:[\(\[]\s*(\d{1,3})\s*[\)\]]\s*[–—·_.\s-]*|(\d{1,3})\s*[။\.\)\]–—_:-]\s*)"""
    )

    private val EDGE_PUNCT_RE = Regex("""^[\s\-–—·_:.,။/|()\[\]]+|[\s\-–—·_:.,။/|()\[\]]+$""")
    private val MULTI_SPACE_RE = Regex("""\s+""")

    data class NaturalPartKey(
        val seriesKey: String,
        val partNumber: Int?,
        val subPartNumber: Int,
        val normalizedFoldedTitle: String
    )

    /**
     * Converts Myanmar digits (၀-၉) and Fullwidth digits (０-９) to ASCII 0-9
     * while preserving all other characters verbatim for comparison.
     */
    fun foldDigitsToAscii(text: String): String {
        if (text.isEmpty()) return ""
        var needsFold = false
        for (c in text) {
            if (c in '\u1040'..'\u1049' || c in '\uFF10'..'\uFF19') {
                needsFold = true
                break
            }
        }
        if (!needsFold) return text
        val sb = StringBuilder(text.length)
        for (c in text) {
            when (c) {
                in '\u1040'..'\u1049' -> sb.append(('0'.code + (c.code - '\u1040'.code)).toChar())
                in '\uFF10'..'\uFF19' -> sb.append(('0'.code + (c.code - '\uFF10'.code)).toChar())
                else -> sb.append(c)
            }
        }
        return sb.toString()
    }

    private fun cleanSeriesSegment(raw: String): String {
        val norm = BilingualSearchMap.normalizeForSearch(raw)
        val cleaned = EDGE_PUNCT_RE.replace(norm, "")
        return MULTI_SPACE_RE.replace(cleaned, " ").trim()
    }

    fun extractPartKey(title: String): NaturalPartKey {
        val folded = MULTI_SPACE_RE.replace(foldDigitsToAscii(title).trim(), " ")
        val normalizedFolded = BilingualSearchMap.normalizeForSearch(title)

        // 1. Explicit part keyword (can match inside title even if followed by subtitle or date)
        val explicitMatches = EXPLICIT_PART_RE.findAll(folded).toList()
        if (explicitMatches.isNotEmpty()) {
            // Prefer the last explicit part marker if multiple exist (e.g. "Vol 1 Part 10")
            val m = explicitMatches.last()
            val part = m.groupValues[1].toIntOrNull()
            val sub = m.groupValues[2].toIntOrNull() ?: 0
            if (part != null) {
                val before = folded.substring(0, m.range.first)
                val after = folded.substring(m.range.last + 1)
                val cleanBefore = cleanSeriesSegment(before)
                val cleanAfter = cleanSeriesSegment(after)
                // If an explicit part keyword divides a series title and a per-episode subtitle
                // (e.g., "ပဋ္ဌာန်း အပိုင်း (၁) ပစ္စယုဒ္ဒေသ"), group by the shared series prefix
                // when prefix is substantial (>= 4 chars). Otherwise strip only the marker.
                val seriesKey = when {
                    cleanBefore.length >= 4 && cleanAfter.isNotEmpty() -> cleanBefore
                    else -> cleanSeriesSegment("$before $after")
                }
                return NaturalPartKey(
                    seriesKey = seriesKey,
                    partNumber = part,
                    subPartNumber = sub,
                    normalizedFoldedTitle = normalizedFolded
                )
            }
        }

        // Mask out calendar dates like 21-09-2013 before checking implicit trailing/leading numbers
        val maskedForImplicit = DATE_EXPR_RE.replace(folded) { mr -> " ".repeat(mr.value.length) }

        // 2a. Trailing parenthesized number (avoid misreading 4-digit calendar years 1300..2100)
        TRAILING_PAREN_NUM_RE.find(maskedForImplicit)?.let { m ->
            val rawDigits = m.groupValues[1]
            val num = rawDigits.toIntOrNull()
            val looksLikeYear = rawDigits.length == 4 && num != null && (num in 1300..1500 || num in 1900..2100)
            if (num != null && !looksLikeYear) {
                val stripped = folded.removeRange(m.range)
                return NaturalPartKey(
                    seriesKey = cleanSeriesSegment(stripped),
                    partNumber = num,
                    subPartNumber = 0,
                    normalizedFoldedTitle = normalizedFolded
                )
            }
        }

        // 2b. Trailing separator + number
        TRAILING_SEP_NUM_RE.find(maskedForImplicit)?.let { m ->
            val rawDigits = m.groupValues[1]
            val num = rawDigits.toIntOrNull()
            val looksLikeYear = rawDigits.length == 4 && num != null && (num in 1300..1500 || num in 1900..2100)
            if (num != null && !looksLikeYear) {
                val stripped = folded.removeRange(m.range)
                val seriesKey = cleanSeriesSegment(stripped)
                if (seriesKey.isNotEmpty()) {
                    return NaturalPartKey(
                        seriesKey = seriesKey,
                        partNumber = num,
                        subPartNumber = 0,
                        normalizedFoldedTitle = normalizedFolded
                    )
                }
            }
        }

        // 2c. Leading list index like "၁။ မဟာသတိပဋ္ဌာနသုတ်", "10. Metta", "01_Title", "10-Title", or "(2) Title"
        LEADING_NUM_RE.find(maskedForImplicit)?.let { m ->
            val rawDigits = m.groupValues[1].ifEmpty { m.groupValues[2] }
            val num = rawDigits.toIntOrNull()
            if (num != null) {
                val stripped = folded.removeRange(m.range)
                val seriesKey = cleanSeriesSegment(stripped)
                if (seriesKey.isNotEmpty()) {
                    return NaturalPartKey(
                        seriesKey = seriesKey,
                        partNumber = num,
                        subPartNumber = 0,
                        normalizedFoldedTitle = normalizedFolded
                    )
                }
            }
        }

        return NaturalPartKey(
            seriesKey = "",
            partNumber = null,
            subPartNumber = 0,
            normalizedFoldedTitle = normalizedFolded
        )
    }

    /**
     * Natural string comparator treating contiguous Myanmar/ASCII digit runs numerically.
     * E.g. "အပိုင်း (၂)" < "အပိုင်း (၁၀)", "Part 2" < "Part 10", "01" < "02" < "10".
     */
    fun compareNaturalStrings(a: String, b: String): Int {
        val na = BilingualSearchMap.normalizeForSearch(a)
        val nb = BilingualSearchMap.normalizeForSearch(b)
        if (na == nb) return a.compareTo(b)

        var ia = 0
        var ib = 0
        val lenA = na.length
        val lenB = nb.length

        while (ia < lenA && ib < lenB) {
            val ca = na[ia]
            val cb = nb[ib]
            val isDigitA = ca in '0'..'9'
            val isDigitB = cb in '0'..'9'

            if (isDigitA && isDigitB) {
                val startA = ia
                while (ia < lenA && na[ia] in '0'..'9') ia++
                val startB = ib
                while (ib < lenB && nb[ib] in '0'..'9') ib++

                val numStrA = na.substring(startA, ia)
                val numStrB = nb.substring(startB, ib)

                val numA = BigInteger(numStrA)
                val numB = BigInteger(numStrB)
                val cmp = numA.compareTo(numB)
                if (cmp != 0) return cmp

                // Numerically equal (e.g. "01" vs "1"): shorter/fewer leading zeros or lexicographic
                if (numStrA.length != numStrB.length) {
                    return numStrA.length.compareTo(numStrB.length)
                }
            } else {
                if (ca != cb) return ca.compareTo(cb)
                ia++
                ib++
            }
        }
        return (lenA - ia).compareTo(lenB - ib)
    }

    fun compareByTitleAndParts(
        titleA: String,
        keyA: NaturalPartKey,
        titleB: String,
        keyB: NaturalPartKey
    ): Int {
        if (keyA.partNumber != null && keyB.partNumber != null &&
            keyA.seriesKey.isNotEmpty() && keyA.seriesKey == keyB.seriesKey
        ) {
            val pCmp = keyA.partNumber.compareTo(keyB.partNumber)
            if (pCmp != 0) return pCmp
            val sCmp = keyA.subPartNumber.compareTo(keyB.subPartNumber)
            if (sCmp != 0) return sCmp
        }
        return compareNaturalStrings(titleA, titleB)
    }

    /**
     * Reorders an already-ranked/sorted list so that any episodes belonging to the same series
     * `(teacherKey, seriesKey)` with explicit/implicit numeric part numbers stay together at the
     * series' highest-ranked (first-seen) position in strict ascending part order (1, 2, ..., 10),
     * while single/non-part talks preserve their exact original order.
     */
    fun <T> orderSeriesNaturallyPreservingBaseOrder(
        items: List<T>,
        teacherKeySelector: (T) -> String,
        partKeySelector: (T) -> NaturalPartKey,
        titleSelector: (T) -> String
    ): List<T> {
        if (items.size <= 1) return items

        val groupBuckets = HashMap<String, MutableList<Pair<Int, T>>>()
        val itemKeys = arrayOfNulls<String>(items.size)

        for (idx in items.indices) {
            val item = items[idx]
            val pk = partKeySelector(item)
            if (pk.partNumber != null) {
                val tKey = BilingualSearchMap.normalizeForSearch(teacherKeySelector(item))
                val sKey = pk.seriesKey.ifEmpty { "__bare_series__" }
                val clusterId = "$tKey\u0000$sKey"
                itemKeys[idx] = clusterId
                groupBuckets.getOrPut(clusterId) { ArrayList(4) }.add(idx to item)
            }
        }

        if (groupBuckets.isEmpty()) return items

        // Sort each multi-item series cluster strictly by partNumber ASC, subPart ASC, natural title
        val sortedClusters = HashMap<String, List<T>>(groupBuckets.size)
        for ((clusterId, entries) in groupBuckets) {
            if (entries.size > 1) {
                val sorted = entries.map { it.second }.sortedWith { a, b ->
                    val ka = partKeySelector(a)
                    val kb = partKeySelector(b)
                    val pCmp = (ka.partNumber ?: Int.MAX_VALUE).compareTo(kb.partNumber ?: Int.MAX_VALUE)
                    if (pCmp != 0) return@sortedWith pCmp
                    val sCmp = ka.subPartNumber.compareTo(kb.subPartNumber)
                    if (sCmp != 0) return@sortedWith sCmp
                    compareNaturalStrings(titleSelector(a), titleSelector(b))
                }
                sortedClusters[clusterId] = sorted
            }
        }

        if (sortedClusters.isEmpty()) return items

        val emittedClusters = HashSet<String>(sortedClusters.size)
        val result = ArrayList<T>(items.size)
        for (idx in items.indices) {
            val clusterId = itemKeys[idx]
            val cluster = if (clusterId != null) sortedClusters[clusterId] else null
            if (cluster == null || clusterId == null) {
                result.add(items[idx])
            } else if (emittedClusters.add(clusterId)) {
                result.addAll(cluster)
            }
        }
        return result
    }

    fun sortAudiosPreservingBaseOrder(audios: List<DhammaAudio>): List<DhammaAudio> {
        if (audios.size <= 1) return audios
        val cachedKeys = HashMap<String, NaturalPartKey>(audios.size)
        for (a in audios) {
            cachedKeys[a.id] = extractPartKey(a.title)
        }
        return orderSeriesNaturallyPreservingBaseOrder(
            items = audios,
            teacherKeySelector = { it.teacherId.ifBlank { it.teacherName } },
            partKeySelector = { cachedKeys[it.id] ?: extractPartKey(it.title) },
            titleSelector = { it.title }
        )
    }
}
