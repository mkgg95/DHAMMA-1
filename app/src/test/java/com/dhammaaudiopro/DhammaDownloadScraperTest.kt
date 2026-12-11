package com.dhammaaudiopro

import com.dhammaaudiopro.data.model.DhammaCatalogConstants
import com.dhammaaudiopro.data.remote.BilingualSearchMap
import com.dhammaaudiopro.data.remote.DhammaDownloadScraper
import com.dhammaaudiopro.data.remote.DhammaWebsiteApi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DhammaDownloadScraperTest {

    @Test
    fun parseDirectory_filtersNavigationLinksAndMergesSplitAnchors() {
        val html = """
            <html><body>
              <a href="index.htm">Home</a>
              <a href="AbhidhammaInMyanmar.htm">Abhidhamma</a>
              <a href="SayadawVideo.htm">Video</a>
              <a href="Nandamalabhivamsa-mp3.htm">ဒ</a>
              <a href="Nandamalabhivamsa-mp3.htm">ေါက်တာနန္ဒမာလာဘိဝံသ</a>
              <a href="http://dhammadownload.com/AbhidhammaClass-mp3.htm">အဘိဓမ္မာစာဝါ</a>
            </body></html>
        """.trimIndent()

        val entries = DhammaDownloadScraper.parseDirectory(
            html = html,
            directoryUrl = DhammaDownloadScraper.ABHIDHAMMA_MM_DIR_URL,
            sourceId = "dhammadownload-abhidhamma-mm",
            sourceName = "Myanmar Abhidhamma Archive",
            language = "my"
        )

        assertFalse(entries.any { it.pageUrl.endsWith("index.htm") })
        assertFalse(entries.any { it.pageUrl.endsWith("AbhidhammaInMyanmar.htm") })
        assertFalse(entries.any { it.pageUrl.endsWith("SayadawVideo.htm") })
        assertEquals(2, entries.size)

        val nandamala = entries.first { it.pageUrl.contains("Nandamalabhivamsa-mp3.htm") }
        assertEquals("ဒေါက်တာနန္ဒမာလာဘိဝံသ", nandamala.name)
        assertTrue(nandamala.pageUrl.startsWith("https://"))

        val abhiClass = entries.first { it.pageUrl.contains("AbhidhammaClass-mp3.htm") }
        assertTrue(abhiClass.pageUrl.startsWith("https://dhammadownload.com/"))
    }

    @Test
    fun parseSayadawPage_deduplicatesTracksUpgradesHttpsAndRespectsAbhidhammaHint() {
        val html = """
            <html>
              <head><title>Pa-Auk Sayadaw</title></head>
              <body>
                <h3>အခြေခံတရား</h3>
                <p><a href="http://www.dhammadownload.com/MP3/Track One.mp3">တရားတော် (၁)</a></p>
                <p><a href="https://dhammadownload.com/MP3/Track One.mp3">တရားတော် (၁) Duplicate</a></p>
                <p><a href="/MP3/Vipassana_Talk.m4a">အနိစ္စ ဒုက္ခ အနတ္တ ဝိပဿနာတရား</a></p>
              </body>
            </html>
        """.trimIndent()

        val parsed = DhammaDownloadScraper.parseSayadawPage(
            html = html,
            pageUrl = "https://www.dhammadownload.com/TestSayadaw-mp3.htm",
            fallbackSayadaw = "စမ်းသပ်ဆရာတော်",
            englishSlug = "TestSayadaw",
            sourceIdHint = "dhammadownload-abhidhamma-mm"
        )

        assertEquals(2, parsed.links.size)
        val first = parsed.links[0]
        assertEquals("https://www.dhammadownload.com/MP3/Track%20One.mp3", first.audioUrl)
        assertEquals("MP3", first.format)
        assertEquals("အခြေခံတရား", first.section)
        assertEquals("cat-abhidhamma", first.category.id)

        val second = parsed.links[1]
        assertEquals("M4A", second.format)
        assertEquals("cat-vipassana", second.category.id)
    }

    @Test
    fun canonicalizeUrl_unifiesHttpWwwAndMixedCase() {
        val a = DhammaDownloadScraper.canonicalizeUrl("http://www.dhammadownload.com/MP3/Test%20Talk.mp3")
        val b = DhammaDownloadScraper.canonicalizeUrl("https://dhammadownload.com/mp3/Test Talk.mp3")
        assertEquals(a, b)
    }

    @Test
    fun bilingualSearch_expandsRomanizedAndMyanmarQueries() {
        val expanded = BilingualSearchMap.expandSearchQuery("mogok")
        assertTrue(expanded.expandedTokens.contains("မိုးကုတ်"))
        assertTrue(expanded.expandedTokens.contains("mogoksayadaw"))

        val expandedMy = BilingualSearchMap.expandSearchQuery("အဘိဓမ္မာ")
        assertTrue(expandedMy.expandedTokens.contains("abhidhamma"))

        val shweParami = BilingualSearchMap.expandSearchQuery("shweparami")
        assertTrue(shweParami.expandedTokens.contains("ရွှေပါရမီ"))

        val kammatthana = BilingualSearchMap.expandSearchQuery("kammatthana")
        assertTrue(kammatthana.expandedTokens.contains("ကမ္မဋ္ဌာန်း"))

        val tejaniya = BilingualSearchMap.expandSearchQuery("tejaniya")
        assertTrue(tejaniya.expandedTokens.contains("တေဇနိယ"))
    }

    @Test
    fun verifiedBioForSayadaw_returnsKnownBiosAndEmptyForUnknown() {
        assertTrue(DhammaCatalogConstants.verifiedBioForSayadaw("မဟာစည်ဆရာတော်", "mahasi").isNotBlank())
        assertTrue(DhammaCatalogConstants.verifiedBioForSayadaw("သီတဂူဆရာတော်", "sitagu").isNotBlank())
        assertTrue(DhammaCatalogConstants.verifiedBioForSayadaw("ရွှေပါရမီဆရာတော်", "shweparami").isNotBlank())
        assertEquals("", DhammaCatalogConstants.verifiedBioForSayadaw("Unknown Teacher", "unknown"))
    }

    @Test
    fun websiteApiUrlHelpers_resolveRelativeMediaAndUpgradeAudioUrls() {
        assertEquals(
            "https://dhamma-audio-pro.ai.studio/api/media/portrait?id=123",
            DhammaWebsiteApi.resolveWebsiteMediaUrl("/api/media/portrait?id=123")
        )
        assertEquals(
            "https://www.dhammadownload.com/MP3/Talk%2001.mp3",
            DhammaWebsiteApi.normalizeAudioStreamUrl("http://www.dhammadownload.com/MP3/Talk 01.mp3")
        )
    }

    @Test
    fun isPlayableAudioUrl_acceptsSupportedHttpsFormatsAndRejectsInvalidOnes() {
        assertTrue(DhammaWebsiteApi.isPlayableAudioUrl("https://www.dhammadownload.com/MP3/Talk01.mp3"))
        assertTrue(DhammaWebsiteApi.isPlayableAudioUrl("https://cdn.example.org/dhamma/lecture.m4a?dl=1"))
        assertTrue(DhammaWebsiteApi.isPlayableAudioUrl("https://cdn.example.org/dhamma/chant.aac"))
        assertTrue(DhammaWebsiteApi.isPlayableAudioUrl("https://cdn.example.org/dhamma/chant.ogg"))
        assertTrue(DhammaWebsiteApi.isPlayableAudioUrl("https://cdn.example.org/dhamma/chant.wav"))
        assertTrue(DhammaWebsiteApi.isPlayableAudioUrl("https://cdn.example.org/dhamma/chant.flac"))

        assertFalse(DhammaWebsiteApi.isPlayableAudioUrl("http://www.dhammadownload.com/MP3/Talk01.mp3"))
        assertFalse(DhammaWebsiteApi.isPlayableAudioUrl("https://www.dhammadownload.com/WMA/Talk01.wma"))
        assertFalse(DhammaWebsiteApi.isPlayableAudioUrl("https://www.dhammadownload.com/PDF/Book01.pdf"))
        assertFalse(DhammaWebsiteApi.isPlayableAudioUrl(""))
    }

    @Test
    fun myanmarSearchEngine_handlesStartMiddleEndPartialMultiWordAndUnicodeVariants() {
        val sampleTitle = "မဟာစည်ဆရာတော်ကြီး၏ တရားတော်များ"
        val zwspTitle = "မဟာစည်\u200Bဆရာတော်ကြီး၏ တရား\u200Bတော်များ"

        // Beginning, middle, end, partial, multi-word, full title
        val queries = listOf(
            "မဟာစည်",
            "မဟာစည်ဆရာတော်ကြီး၏",
            "ဆရာတော်ကြီး၏",
            "ဆရာတော်",
            "တရားတော်များ",
            "မဟာ",
            "တော်များ",
            "ကြီး၏",
            "မဟာစည် တရားတော်များ",
            "တရားတော်များ မဟာစည်",
            "မဟာစည် ဆရာတော်",
            "မဟာစည်ဆရာတော်ကြီး၏တရားတော်များ",
            sampleTitle
        )
        for (q in queries) {
            val exp = BilingualSearchMap.expandSearchQuery(q)
            assertTrue("Expected query '$q' to match '$sampleTitle'", BilingualSearchMap.matchesText(exp, sampleTitle))
            assertTrue("Expected query '$q' to match ZWSP title", BilingualSearchMap.matchesText(exp, zwspTitle))
        }

        // Myanmar Unicode variant sequences: ဦ vs ဦ, vowel/dot-below order, digits ၁ vs 1
        assertEquals(
            BilingualSearchMap.normalizeForSearch("ဦးဝိမလ တို့ (၁)"),
            BilingualSearchMap.normalizeForSearch("ဦးဝိမလ တုိ့ (1)")
        )
        assertEquals(
            BilingualSearchMap.normalizeForSearch("သို့"),
            BilingualSearchMap.normalizeForSearch("\u101E\u102F\u102D\u1037")
        )
    }
}
