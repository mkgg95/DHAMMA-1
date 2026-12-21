package com.dhammaaudiopro

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.dhammaaudiopro.data.local.BookmarkEntity
import com.dhammaaudiopro.data.local.CategoryEntity
import com.dhammaaudiopro.data.local.DhammaAudioEntity
import com.dhammaaudiopro.data.local.DhammaDatabase
import com.dhammaaudiopro.data.local.DownloadEntity
import com.dhammaaudiopro.data.local.FavoriteEntity
import com.dhammaaudiopro.data.local.PlaybackProgressEntity
import com.dhammaaudiopro.data.local.PlaylistEntity
import com.dhammaaudiopro.data.local.SayadawEntity
import com.dhammaaudiopro.data.model.DhammaAudio
import com.dhammaaudiopro.data.model.DhammaMediaType
import com.dhammaaudiopro.data.model.DhammaTitleNaturalSort
import com.dhammaaudiopro.data.remote.DhammaDownloadScraper
import com.dhammaaudiopro.data.repository.DhammaRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.text.Normalizer

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DhammaDedupAndNaturalSortTest {

    private lateinit var context: Context
    private lateinit var db: DhammaDatabase
    private lateinit var repo: DhammaRepository

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, DhammaDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repo = DhammaRepository(db, enableRemoteQueryHydration = false)
    }

    @After
    fun teardown() {
        db.close()
    }

    @Test
    fun naturalSort_ordersNumberedSeriesAndPartsNumericallyWithoutInventingNumbers() {
        val titles = listOf(
            "Dhamma Talk Part 10",
            "Dhamma Talk Part 2",
            "Dhamma Talk Part 1",
            "Dhamma Talk Part 11",
            "Dhamma Talk Part 3",
            "Dhamma Talk Part 5",
            "Dhamma Talk Part 4"
        )
        val audios = titles.mapIndexed { idx, t ->
            DhammaAudio(
                id = "a$idx",
                title = t,
                teacherId = "s1",
                teacherName = "ဆရာတော်",
                categoryId = "cat-discourse",
                categoryName = "တရားတော်",
                audioUrl = "https://dhammadownload.com/mp3/talk_$idx.mp3",
                mediaType = DhammaMediaType.AUDIO
            )
        }
        val sorted = DhammaTitleNaturalSort.sortAudiosPreservingBaseOrder(audios)
        assertEquals(
            listOf(
                "Dhamma Talk Part 1",
                "Dhamma Talk Part 2",
                "Dhamma Talk Part 3",
                "Dhamma Talk Part 4",
                "Dhamma Talk Part 5",
                "Dhamma Talk Part 10",
                "Dhamma Talk Part 11"
            ),
            sorted.map { it.title }
        )

        // Myanmar digits & တရားအမှတ် & tight leading prefixes
        val mmTitles = listOf("ပဋ္ဌာန်း အပိုင်း (၁၀)", "ပဋ္ဌာန်း အပိုင်း (၂)", "ပဋ္ဌာန်း အပိုင်း (၁)", "ပဋ္ဌာန်း အပိုင်း (၁၁)")
        val mmSorted = mmTitles.sortedWith { a, b ->
            DhammaTitleNaturalSort.compareByTitleAndParts(
                a, DhammaTitleNaturalSort.extractPartKey(a),
                b, DhammaTitleNaturalSort.extractPartKey(b)
            )
        }
        assertEquals(
            listOf("ပဋ္ဌာန်း အပိုင်း (၁)", "ပဋ္ဌာန်း အပိုင်း (၂)", "ပဋ္ဌာန်း အပိုင်း (၁၀)", "ပဋ္ဌာန်း အပိုင်း (၁၁)"),
            mmSorted
        )

        val prefixed = listOf("10-Metta", "02_Ratana", "(1) Mangala", "11-Karaniya")
        val prefixedSorted = prefixed.sortedWith { a, b ->
            DhammaTitleNaturalSort.compareByTitleAndParts(
                a, DhammaTitleNaturalSort.extractPartKey(a),
                b, DhammaTitleNaturalSort.extractPartKey(b)
            )
        }
        assertEquals(listOf("(1) Mangala", "02_Ratana", "10-Metta", "11-Karaniya"), prefixedSorted)

        // Pt. and တရားအမှတ် recognized
        assertEquals(2, DhammaTitleNaturalSort.extractPartKey("Vipassana Pt. 2").partNumber)
        assertEquals(10, DhammaTitleNaturalSort.extractPartKey("Vipassana Pt.10").partNumber)
        assertEquals(12, DhammaTitleNaturalSort.extractPartKey("တရားအမှတ် ၁၂").partNumber)

        // Word-boundary safety: English words ending with ep/pt do NOT falsely trigger EXPLICIT_PART_RE
        assertNull(DhammaTitleNaturalSort.extractPartKey("Accept 2 Talk").partNumber)
        assertNull(DhammaTitleNaturalSort.extractPartKey("Dept 1 Lecture").partNumber)

        // Unnumbered talks have null partNumber (never guessed/invented)
        assertNull(DhammaTitleNaturalSort.extractPartKey("မေတ္တာသုတ် တရားတော်").partNumber)
    }

    @Test
    fun canonicalizeUrl_normalizesSchemeWwwSlashesEncodingAndUnicodeNfc() {
        val base = "https://dhammadownload.com/MP3Library/Test%20Talk.mp3"
        val variantHttpWww = "http://www.dhammadownload.com//MP3Library//Test%20Talk.mp3/"
        val nfdPath = Normalizer.normalize("https://dhammadownload.com/MP3Library/တရား.mp3", Normalizer.Form.NFD)
        val nfcPath = Normalizer.normalize("https://dhammadownload.com/MP3Library/တရား.mp3", Normalizer.Form.NFC)

        assertEquals(
            DhammaDownloadScraper.canonicalizeUrl(base),
            DhammaDownloadScraper.canonicalizeUrl(variantHttpWww)
        )
        assertEquals(
            DhammaDownloadScraper.canonicalizeUrl(nfcPath),
            DhammaDownloadScraper.canonicalizeUrl(nfdPath)
        )
    }

    @Test
    fun deduplicateExistingCatalogSafely_removesOnlyTrueDuplicatesRemapsRefsAndSeparatesMediaTypes() = runBlocking {
        val dao = db.catalogDao()
        dao.insertCategoriesIgnore(
            listOf(CategoryEntity(id = "cat-discourse", name = "တရားတော်", slug = "discourse", sortOrder = 1))
        )
        dao.insertSayadawsIgnore(
            listOf(
                SayadawEntity(id = "s1", name = "ဆရာတော် ၁", language = "my", indexed = true),
                SayadawEntity(id = "s2", name = "ဆရာတော် ၂", language = "my", indexed = true)
            )
        )

        // Insert exact URL variants (bypassing unique canonicalUrl column by simulating legacy stale canonicalUrl values)
        val audioKeep = DhammaAudioEntity(
            id = "aud_keep",
            canonicalUrl = "legacy-canon-1",
            title = "မင်္ဂလသုတ် အပိုင်း (၁)",
            sayadawId = "s1",
            sayadawName = "ဆရာတော် ၁",
            audioUrl = "https://dhammadownload.com/mp3/mangala_01.mp3",
            durationSec = 0,
            categoryId = "cat-discourse",
            categoryName = "တရားတော်",
            mediaType = "AUDIO",
            localFilePath = "/data/user/0/app/files/mangala_01.mp3",
            publishedDate = 1000L
        )
        val audioDup = DhammaAudioEntity(
            id = "aud_dup",
            canonicalUrl = "legacy-canon-2",
            title = "မင်္ဂလသုတ် အပိုင်း (၁)",
            sayadawId = "s1",
            sayadawName = "ဆရာတော် ၁",
            audioUrl = "http://www.dhammadownload.com//mp3/mangala_01.mp3/",
            durationSec = 1800,
            thumbnailUrl = "https://dhammadownload.com/img/s1.jpg",
            categoryId = "cat-discourse",
            categoryName = "တရားတော်",
            mediaType = "AUDIO",
            publishedDate = 2000L
        )
        // Same title, DIFFERENT audio URL -> MUST BE PRESERVED!
        val audioSameTitleDiffUrl = DhammaAudioEntity(
            id = "aud_diff_url",
            canonicalUrl = "dhammadownload.com/mp3/mangala_01_b.mp3",
            title = "မင်္ဂလသုတ် အပိုင်း (၁)",
            sayadawId = "s1",
            sayadawName = "ဆရာတော် ၁",
            audioUrl = "https://dhammadownload.com/mp3/mangala_01_b.mp3",
            categoryId = "cat-discourse",
            categoryName = "တရားတော်",
            mediaType = "AUDIO",
            publishedDate = 3000L
        )
        // Same title, DIFFERENT Sayadaw -> MUST BE PRESERVED!
        val audioDiffSayadaw = DhammaAudioEntity(
            id = "aud_diff_s2",
            canonicalUrl = "dhammadownload.com/mp3/mangala_01_s2.mp3",
            title = "မင်္ဂလသုတ် အပိုင်း (၁)",
            sayadawId = "s2",
            sayadawName = "ဆရာတော် ၂",
            audioUrl = "https://dhammadownload.com/mp3/mangala_01_s2.mp3",
            categoryId = "cat-discourse",
            categoryName = "တရားတော်",
            mediaType = "AUDIO",
            publishedDate = 4000L
        )
        // VIDEO duplicate by localFilePath under same sayadaw
        val vidKeep = DhammaAudioEntity(
            id = "vid_1",
            canonicalUrl = "dhammadownload.com/video/v1_a.mp4",
            title = "ဝိပဿနာ ဗီဒီယို အပိုင်း (၁)",
            sayadawId = "s1",
            sayadawName = "ဆရာတော် ၁",
            audioUrl = "https://dhammadownload.com/video/v1_a.mp4",
            categoryId = "cat-discourse",
            categoryName = "တရားတော်",
            mediaType = "VIDEO",
            localFilePath = "/offline/v1.mp4",
            publishedDate = 5000L
        )
        val vidDupByPath = DhammaAudioEntity(
            id = "vid_2",
            canonicalUrl = "dhammadownload.com/video/v1_b.mp4",
            title = "ဝိပဿနာ ဗီဒီယို အပိုင်း (၁)",
            sayadawId = "s1",
            sayadawName = "ဆရာတော် ၁",
            audioUrl = "https://dhammadownload.com/video/v1_b.mp4",
            categoryId = "cat-discourse",
            categoryName = "တရားတော်",
            mediaType = "VIDEO",
            localFilePath = "/offline/v1.mp4",
            fileSizeBytes = 123456L,
            publishedDate = 6000L
        )
        // PDF unique record
        val pdfUnique = DhammaAudioEntity(
            id = "pdf_1",
            canonicalUrl = "dhammadownload.com/ebook/book_01.pdf",
            title = "တရားစာပေ အပိုင်း (၁)",
            sayadawId = "s1",
            sayadawName = "ဆရာတော် ၁",
            audioUrl = "https://dhammadownload.com/ebook/book_01.pdf",
            categoryId = "cat-discourse",
            categoryName = "တရားတော်",
            mediaType = "PDF",
            pageCount = 42,
            publishedDate = 7000L
        )
        dao.insertAudiosIgnoreDuplicates(
            listOf(audioKeep, audioDup, audioSameTitleDiffUrl, audioDiffSayadaw, vidKeep, vidDupByPath, pdfUnique)
        )

        // Attach user references to the duplicate row `aud_dup` to verify safe remapping
        db.favoriteDao().upsert(
            FavoriteEntity(id = "fav_1", itemType = "audio", itemId = "aud_dup", title = "မင်္ဂလသုတ်", subtitle = "", createdAt = 1L)
        )
        db.playlistDao().upsert(
            PlaylistEntity(id = "pl_1", name = "My List", description = "", audioIdsCsv = "aud_dup,aud_keep,aud_diff_url", createdAt = 1L, updatedAt = 1L)
        )
        db.playbackProgressDao().upsert(
            PlaybackProgressEntity(
                audioId = "aud_dup",
                title = "မင်္ဂလသုတ် အပိုင်း (၁)",
                teacherId = "s1",
                teacherName = "ဆရာတော် ၁",
                categoryId = "cat-discourse",
                categoryName = "တရားတော်",
                audioUrl = audioDup.audioUrl,
                coverUrl = "",
                positionSec = 420,
                durationSec = 1800,
                updatedAt = 999L
            )
        )
        db.bookmarkDao().upsert(
            BookmarkEntity(id = "bm_1", mediaId = "aud_dup", mediaType = "AUDIO", positionSec = 120, note = "Good point", createdAt = 1L, updatedAt = 1L)
        )
        db.downloadDao().upsert(
            DownloadEntity(
                audioId = "aud_dup",
                title = "မင်္ဂလသုတ် အပိုင်း (၁)",
                teacherName = "ဆရာတော် ၁",
                remoteAudioUrl = audioDup.audioUrl,
                localFilePath = "/data/user/0/app/files/mangala_01.mp3",
                status = "completed",
                progress = 100,
                bytesDownloaded = 1000L,
                totalBytes = 1000L
            )
        )

        // Verify queryAudios total BEFORE cleanup already reports deduplicated count (3 unique AUDIO, not 4)
        val (pageItems, totalAudioBeforeCleanup) = repo.queryAudios("all", "", "title", 30, 0, DhammaMediaType.AUDIO)
        assertEquals(3, totalAudioBeforeCleanup)
        assertEquals(3, pageItems.size)

        val report = repo.deduplicateExistingCatalogSafely()
        assertEquals(4, report.beforeCountByType[DhammaMediaType.AUDIO])
        assertEquals(3, report.afterCountByType[DhammaMediaType.AUDIO])
        assertEquals(1, report.removedCountByType[DhammaMediaType.AUDIO])
        assertEquals(2, report.beforeCountByType[DhammaMediaType.VIDEO])
        assertEquals(1, report.afterCountByType[DhammaMediaType.VIDEO])
        assertEquals(1, report.removedCountByType[DhammaMediaType.VIDEO])
        assertEquals(1, report.beforeCountByType[DhammaMediaType.PDF])
        assertEquals(1, report.afterCountByType[DhammaMediaType.PDF])
        assertEquals(0, report.removedCountByType[DhammaMediaType.PDF])
        assertTrue(report.preservedSameTitleDistinctCount >= 1)

        // Keeper enriched with duplicate's metadata without losing offline path or title
        val keptAudio = dao.getAudioById("aud_keep")
        assertNotNull(keptAudio)
        assertEquals(1800, keptAudio!!.durationSec)
        assertEquals("https://dhammadownload.com/img/s1.jpg", keptAudio.thumbnailUrl)
        assertEquals("/data/user/0/app/files/mangala_01.mp3", keptAudio.localFilePath)
        assertNull(dao.getAudioById("aud_dup"))
        assertNotNull(dao.getAudioById("aud_diff_url"))
        assertNotNull(dao.getAudioById("aud_diff_s2"))

        // Video keeper chooses richer metadata record (`vid_2` has fileSizeBytes = 123456L) and preserves offline path
        val keptVid = dao.getAudioById("vid_2")
        assertNotNull(keptVid)
        assertEquals(123456L, keptVid!!.fileSizeBytes)
        assertEquals("/offline/v1.mp4", keptVid.localFilePath)
        assertNull(dao.getAudioById("vid_1"))

        // All user references remapped cleanly to keeper ID
        assertEquals("aud_keep", db.favoriteDao().getAllOnce().single().itemId)
        assertEquals("aud_keep,aud_diff_url", db.playlistDao().getById("pl_1")!!.audioIdsCsv)
        assertEquals("aud_keep", db.playbackProgressDao().getById("aud_keep")!!.audioId)
        assertEquals(420, db.playbackProgressDao().getById("aud_keep")!!.positionSec)
        assertEquals("aud_keep", db.bookmarkDao().getById("bm_1")!!.mediaId)
        assertEquals("aud_keep", db.downloadDao().getById("aud_keep")!!.audioId)

        // Simulated restart + repeat dedup produces zero further changes
        val reopenedRepo = DhammaRepository(db, enableRemoteQueryHydration = false)
        val secondReport = reopenedRepo.deduplicateExistingCatalogSafely()
        assertEquals(0, secondReport.totalRemoved)
        assertEquals(3, reopenedRepo.audioCountFlow.first())
        assertEquals(1, reopenedRepo.videoCountFlow.first())
        assertEquals(1, reopenedRepo.pdfCountFlow.first())
    }
}
