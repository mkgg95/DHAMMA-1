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
    val expandedTokens: List<String>
)

/**
 * Bilingual alias mapping for Myanmar Unicode <-> Romanized keywords on dhammadownload.com.
 */
object BilingualSearchMap {
    private val MYANMAR_CHAR_RE = Regex("[\\u1000-\\u109F\\uAA60-\\uAA7F]")
    private val SPLIT_RE = Regex("[\\s,،။၊/\\\\|_+-]+")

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
        KeywordAliasGroup(listOf("ဓမ္မစကြာ"), listOf("dhammacakka", "dhammacakkappavattana", "dhammasyatkyar", "dhammasetkyar")),
        KeywordAliasGroup(listOf("အနတ္တလက္ခဏာ", "အနတ္တ"), listOf("anatta", "anattalakkhana")),
        KeywordAliasGroup(listOf("သတိပဋ္ဌာန်", "မဟာသတိပဋ္ဌာန်", "သတိ"), listOf("satipatthana", "thatipahtan", "mindfulness")),
        KeywordAliasGroup(listOf("ပဋိစ္စသမုပ္ပါဒ်"), listOf("paticcasamuppada", "dependent origination")),
        KeywordAliasGroup(listOf("ဝိပဿနာ", "အလုပ်ပေး", "ကမ္မဋ္ဌာန်း"), listOf("vipassana", "meditation", "insight", "kammatthana", "alotepay", "aloatpay")),
        KeywordAliasGroup(listOf("အဘိဓမ္မာ"), listOf("abhidhamma")),
        KeywordAliasGroup(listOf("မေတ္တာ"), listOf("metta", "loving kindness", "loving-kindness")),
        KeywordAliasGroup(listOf("သီလ", "သီလပေး"), listOf("sila", "precepts", "morality")),
        KeywordAliasGroup(listOf("ဒါန"), listOf("dana", "generosity")),
        KeywordAliasGroup(listOf("ဝတ်ရွတ်စဉ်", "ပရိတ်", "ပဋ္ဌာန်း"), listOf("chanting", "paritta", "patthana")),
        KeywordAliasGroup(listOf("နိဗ္ဗာန်"), listOf("nibbana", "nirvana")),
        KeywordAliasGroup(listOf("မင်္ဂလသုတ်"), listOf("mangala", "mangalasutta")),
        KeywordAliasGroup(listOf("ရတနသုတ်"), listOf("ratana", "ratanasutta")),
        KeywordAliasGroup(listOf("ဗောဇ္ဈင်္ဂသုတ်", "ဗောဇ္ဈင်"), listOf("bojjhanga")),
        KeywordAliasGroup(listOf("ကမ္မ", "ကံ"), listOf("kamma", "karma"))
    )

    fun normalizeNfc(text: String): String =
        Normalizer.normalize(text, Normalizer.Form.NFC).lowercase().trim()

    fun expandSearchQuery(rawQuery: String): ExpandedQuery {
        val normalized = normalizeNfc(rawQuery)
        val baseTokens = normalized
            .split(SPLIT_RE)
            .map { it.trim() }
            .filter { it.length >= 2 || MYANMAR_CHAR_RE.containsMatchIn(it) }

        val expanded = linkedSetOf<String>()
        expanded.addAll(baseTokens)
        if (normalized.isNotEmpty()) expanded.add(normalized)

        for (group in ALIAS_GROUPS) {
            val allTerms = (group.my + group.en).map { normalizeNfc(it) }
            val hit = allTerms.any { term ->
                normalized.contains(term) ||
                    baseTokens.any { tok -> tok.length >= 3 && (term.contains(tok) || tok.includes(term)) }
            }
            if (hit) {
                expanded.addAll(allTerms)
            }
        }

        return ExpandedQuery(
            raw = rawQuery,
            normalized = normalized,
            tokens = if (baseTokens.isNotEmpty()) baseTokens else if (normalized.isNotEmpty()) listOf(normalized) else emptyList(),
            expandedTokens = expanded.toList()
        )
    }

    private fun String.includes(other: String): Boolean = this.contains(other)
}
