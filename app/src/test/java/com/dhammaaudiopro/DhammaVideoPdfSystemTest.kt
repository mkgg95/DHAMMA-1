package com.dhammaaudiopro

import android.app.Application
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.os.Looper
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import com.dhammaaudiopro.data.local.DhammaDatabase
import com.dhammaaudiopro.data.local.SayadawEntity
import com.dhammaaudiopro.data.model.AudioSortOption
import com.dhammaaudiopro.data.model.DhammaMediaType
import com.dhammaaudiopro.data.remote.DhammaDownloadScraper
import com.dhammaaudiopro.data.remote.DhammaWebsiteApi
import com.dhammaaudiopro.data.repository.DhammaRepository
import com.dhammaaudiopro.viewmodel.DhammaViewModel
import com.dhammaaudiopro.worker.AudioDownloadWorker
import com.dhammaaudiopro.worker.DhammaDownloadManager
import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DhammaVideoPdfSystemTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        DhammaViewModel.skipAutoSyncForTesting = true
        DhammaViewModel.skipMediaControllerForTesting = true
    }

    @After
    fun tearDown() {
        DhammaViewModel.skipAutoSyncForTesting = false
        DhammaViewModel.skipMediaControllerForTesting = false
        File(context.filesDir, "dhamma_offline").deleteRecursively()
    }

    @Test
    fun migration6To7_preservesExistingAudioDataAndAddsVideoPdfColumns() = runBlocking {
        val dbName = "dhamma_upgrade_v6_v7_${System.currentTimeMillis()}.db"
        val dbFile = context.getDatabasePath(dbName)
        dbFile.parentFile?.mkdirs()

        val rawDb = SQLiteDatabase.openOrCreateDatabase(dbFile, null)
        try {
            seedAuthenticV6SchemaAndData(rawDb)
            rawDb.version = 6
        } finally {
            rawDb.close()
        }

        val upgradedDb = Room.databaseBuilder(context, DhammaDatabase::class.java, dbName)
            .allowMainThreadQueries()
            .addMigrations(
                DhammaDatabase.MIGRATION_4_5,
                DhammaDatabase.MIGRATION_5_6,
                DhammaDatabase.MIGRATION_6_7,
                DhammaDatabase.MIGRATION_7_8
            )
            .build()

        try {
            assertEquals(8, upgradedDb.openHelper.writableDatabase.version)
            val audio = upgradedDb.catalogDao().getAudioById("aud-v6-1")
            assertNotNull(audio)
            assertEquals("AUDIO", audio!!.mediaType)
            assertTrue(audio.available)
            assertEquals(0, audio.pageCount)

            val downloads = upgradedDb.downloadDao().getAllOnce()
            assertEquals(1, downloads.size)
            assertEquals("AUDIO", downloads.first().mediaType)
            assertEquals(0, downloads.first().pageCount)

            val progress = upgradedDb.playbackProgressDao().getAllOnce()
            assertEquals(1, progress.size)
            assertEquals("AUDIO", progress.first().mediaType)
            assertEquals(0, progress.first().lastReadPage)
            assertEquals(425, progress.first().positionSec)
        } finally {
            upgradedDb.close()
            dbFile.delete()
        }
    }

    @Test
    fun strictMediaTypeIsolation_keepsAudioVideoPdfSeparateAcrossBrowseAndSearch() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, DhammaDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val repo = DhammaRepository(db, enableRemoteQueryHydration = false)
            repo.ensureCanonicalCategories()
            db.catalogDao().insertSayadawsIgnore(
                listOf(
                    SayadawEntity(
                        id = "say-iso-1",
                        name = "သီတဂူဆရာတော်",
                        englishSlug = "sitagu",
                        sourceId = "test",
                        sourceName = "Test"
                    )
                )
            )

            val savedAudio = repo.saveAdminAudio(
                id = null,
                title = "သတိပဋ္ဌာန် တရားတော်",
                sayadawId = "say-iso-1",
                categoryId = "cat-vipassana",
                audioUrl = "https://www.dhammadownload.com/mp3/satipatthana-01.mp3",
                coverUrl = "",
                durationSec = 1800,
                format = "MP3",
                mediaType = DhammaMediaType.AUDIO,
                pageCount = 0
            ).getOrThrow()

            val savedVideo = repo.saveAdminAudio(
                id = null,
                title = "သတိပဋ္ဌာန် ဗီဒီယိုတရားတော်",
                sayadawId = "say-iso-1",
                categoryId = "cat-vipassana",
                audioUrl = "https://www.dhammadownload.com/video/satipatthana-01.mp4",
                coverUrl = "",
                durationSec = 2400,
                format = "MP4",
                mediaType = DhammaMediaType.VIDEO,
                pageCount = 0
            ).getOrThrow()

            val savedPdf = repo.saveAdminAudio(
                id = null,
                title = "သတိပဋ္ဌာန် တရားစာအုပ်",
                sayadawId = "say-iso-1",
                categoryId = "cat-vipassana",
                audioUrl = "https://www.dhammadownload.com/eBook/satipatthana.pdf",
                coverUrl = "",
                durationSec = 0,
                format = "PDF",
                mediaType = DhammaMediaType.PDF,
                pageCount = 128
            ).getOrThrow()

            val (audioRows, audioTotal) = repo.queryAudios(
                categoryId = "all",
                query = "သတိပဋ္ဌာန်",
                sort = "latest",
                limit = 20,
                offset = 0,
                mediaType = DhammaMediaType.AUDIO
            )
            assertEquals(1, audioTotal)
            assertEquals(listOf(savedAudio.id), audioRows.map { it.id })

            val (videoRows, videoTotal) = repo.queryAudios(
                categoryId = "all",
                query = "သတိပဋ္ဌာန်",
                sort = "latest",
                limit = 20,
                offset = 0,
                mediaType = DhammaMediaType.VIDEO
            )
            assertEquals(1, videoTotal)
            assertEquals(listOf(savedVideo.id), videoRows.map { it.id })
            assertEquals(DhammaMediaType.VIDEO, videoRows.first().mediaType)

            val (pdfRows, pdfTotal) = repo.queryAudios(
                categoryId = "all",
                query = "သတိပဋ္ဌာန်",
                sort = "latest",
                limit = 20,
                offset = 0,
                mediaType = DhammaMediaType.PDF
            )
            assertEquals(1, pdfTotal)
            assertEquals(listOf(savedPdf.id), pdfRows.map { it.id })
            assertEquals(128, pdfRows.first().pageCount)

            assertEquals(1, repo.videoCountFlow.first())
            assertEquals(1, repo.pdfCountFlow.first())
        } finally {
            db.close()
        }
    }

    @Test
    fun duplicateRejection_rejectsDuplicateCanonicalUrlAndFileHash() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, DhammaDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val repo = DhammaRepository(db, enableRemoteQueryHydration = false)
            repo.ensureCanonicalCategories()
            db.catalogDao().insertSayadawsIgnore(
                listOf(
                    SayadawEntity(
                        id = "say-dup-1",
                        name = "မိုးကုတ်ဆရာတော်",
                        englishSlug = "mogok",
                        sourceId = "test",
                        sourceName = "Test"
                    )
                )
            )

            val savedOrig = repo.saveAdminAudio(
                id = null,
                title = "ပဋိစ္စသမုပ္ပါဒ် ဗီဒီယို",
                sayadawId = "say-dup-1",
                categoryId = "cat-vipassana",
                audioUrl = "https://www.dhammadownload.com/video/mogok-01.mp4",
                coverUrl = "",
                durationSec = 1000,
                format = "MP4",
                mediaType = DhammaMediaType.VIDEO,
                pageCount = 0
            ).getOrThrow()

            val dupUrlResult = repo.saveAdminAudio(
                id = null,
                title = "ပဋိစ္စသမုပ္ပါဒ် Duplicate",
                sayadawId = "say-dup-1",
                categoryId = "cat-vipassana",
                audioUrl = "https://dhammadownload.com/video/mogok-01.mp4",
                coverUrl = "",
                durationSec = 1000,
                format = "MP4",
                mediaType = DhammaMediaType.VIDEO,
                pageCount = 0
            )
            assertTrue(dupUrlResult.isFailure)

            repo.updateMediaOfflineMetadata(
                mediaId = savedOrig.id,
                localFilePath = "/tmp/vid-orig.mp4",
                fileSizeBytes = 2048L,
                fileHash = "abc123sha256hash"
            )
            val dupHashResult = repo.saveAdminAudio(
                id = null,
                title = "ပဋိစ္စသမုပ္ပါဒ် Hash Dup",
                sayadawId = "say-dup-1",
                categoryId = "cat-vipassana",
                audioUrl = "https://www.dhammadownload.com/video/mogok-01-copy.mp4",
                coverUrl = "",
                durationSec = 1000,
                format = "MP4",
                mediaType = DhammaMediaType.VIDEO,
                pageCount = 0,
                fileHash = "abc123sha256hash"
            )
            assertTrue(dupHashResult.isFailure)
        } finally {
            db.close()
        }
    }

    @Test
    fun scraperAndUrlEncoding_parsesVideoAndPdfPagesWithMyanmarUtf8Urls() {
        val dirHtml = """
            <html><body>
              <a href="DrNandamalabhivamsa-videoInMyanmar.htm">Dr. Nandamalabhivamsa</a>
              <a href="AshinJotika-eBookInMyanmar.htm">Ashin Jotika eBooks</a>
            </body></html>
        """.trimIndent()

        val (videoEntries, _) = DhammaDownloadScraper.parseVideoOrPdfDirectory(
            html = dirHtml,
            directoryUrl = "https://www.dhammadownload.com/VideoInMyanmar.htm",
            sourceId = "dd-video-mm",
            sourceName = "DhammaDownload Video",
            targetMediaType = DhammaMediaType.VIDEO
        )
        assertEquals(1, videoEntries.size)
        assertTrue(videoEntries.first().pageUrl.contains("DrNandamalabhivamsa-videoInMyanmar.htm"))

        val (pdfEntries, _) = DhammaDownloadScraper.parseVideoOrPdfDirectory(
            html = dirHtml,
            directoryUrl = "https://www.dhammadownload.com/eBook-Myanmar.htm",
            sourceId = "dd-ebook-mm",
            sourceName = "DhammaDownload eBook",
            targetMediaType = DhammaMediaType.PDF
        )
        assertEquals(1, pdfEntries.size)
        assertTrue(pdfEntries.first().pageUrl.contains("AshinJotika-eBookInMyanmar.htm"))

        val sayadawMediaHtml = """
            <html><body>
              <a href="/MP4Library/တရားတော် (၁).mp4">၀၁။ သတိပဋ္ဌာန် ဗီဒီယို (၁၂၀ MB)</a>
              <a href="/eBook/သတိပဋ္ဌာန်_စာအုပ်.pdf">၀၂။ သတိပဋ္ဌာန် စာအုပ် ၂၅၀ မျက်နှာ (12.5 MB)</a>
            </body></html>
        """.trimIndent()

        val parsedVideos = DhammaDownloadScraper.parseMediaSayadawPage(
            html = sayadawMediaHtml,
            pageUrl = "https://www.dhammadownload.com/DrNandamalabhivamsa-videoInMyanmar.htm",
            fallbackSayadaw = "ဒေါက်တာနန္ဒမာလာဘိဝံသ",
            englishSlug = "nandamalabhivamsa",
            targetMediaType = DhammaMediaType.VIDEO
        ).links
        assertEquals(1, parsedVideos.size)
        assertTrue(parsedVideos.first().mediaUrl.startsWith("https://www.dhammadownload.com/MP4Library/"))
        assertFalse(parsedVideos.first().mediaUrl.contains(" "))
        assertTrue(parsedVideos.first().mediaUrl.all { it.code < 128 })

        val parsedPdfs = DhammaDownloadScraper.parseMediaSayadawPage(
            html = sayadawMediaHtml,
            pageUrl = "https://www.dhammadownload.com/AshinJotika-eBookInMyanmar.htm",
            fallbackSayadaw = "အရှင်ဇောတိက",
            englishSlug = "jotika",
            targetMediaType = DhammaMediaType.PDF
        ).links
        assertEquals(1, parsedPdfs.size)
        assertTrue(parsedPdfs.first().mediaUrl.endsWith(".pdf"))
        assertEquals(250, parsedPdfs.first().pageCount)
        assertTrue(parsedPdfs.first().estimatedSizeBytes > 0L)

        val encoded = DhammaWebsiteApi.normalizeAudioStreamUrl(
            "https://www.dhammadownload.com/eBook/မင်္ဂလာသုတ် ၁.pdf"
        )
        assertTrue(encoded.all { it.code < 128 })
        assertTrue(encoded.contains("%"))
    }

    @Test
    fun downloadHeaderValidation_acceptsValidVideoAndPdfAndRejectsHtml() {
        val mp4Header = byteArrayOf(
            0x00, 0x00, 0x00, 0x20,
            'f'.code.toByte(), 't'.code.toByte(), 'y'.code.toByte(), 'p'.code.toByte(),
            'i'.code.toByte(), 's'.code.toByte(), 'o'.code.toByte(), 'm'.code.toByte()
        )
        val pdfHeader = "%PDF-1.7\n%âãÏÓ\n".toByteArray(Charsets.US_ASCII)
        val htmlHeader = "<!DOCTYPE html><html><body>404</body></html>".toByteArray(Charsets.UTF_8)

        val tmpDir = File(context.cacheDir, "hdr_check_${System.currentTimeMillis()}").apply { mkdirs() }
        try {
            val mp4Temp = File(tmpDir, "ok.mp4").apply { writeBytes(mp4Header) }
            val pdfTemp = File(tmpDir, "ok.pdf").apply { writeBytes(pdfHeader) }
            val htmlTemp = File(tmpDir, "bad.html").apply { writeBytes(htmlHeader) }

            assertTrue(AudioDownloadWorker.looksLikeValidVideoHeader(mp4Temp))
            assertFalse(AudioDownloadWorker.looksLikeValidVideoHeader(htmlTemp))

            assertTrue(AudioDownloadWorker.looksLikeValidPdfHeader(pdfTemp))
            assertFalse(AudioDownloadWorker.looksLikeValidPdfHeader(htmlTemp))

            val manager = DhammaDownloadManager(context)
            val offlineDir = File(context.filesDir, "dhamma_offline").apply { mkdirs() }
            val videoFile = File(offlineDir, "vid-check-1.mp4").apply {
                writeBytes(ByteArray(4096).apply {
                    mp4Header.copyInto(this, destinationOffset = 0)
                })
            }
            val pdfFile = File(offlineDir, "pdf-check-1.pdf").apply {
                writeBytes(ByteArray(2048).apply {
                    pdfHeader.copyInto(this, destinationOffset = 0)
                })
            }

            assertEquals(videoFile.absolutePath, manager.getVerifiedLocalFile("vid-check-1")?.absolutePath)
            assertEquals(pdfFile.absolutePath, manager.getVerifiedLocalFile("pdf-check-1")?.absolutePath)
        } finally {
            tmpDir.deleteRecursively()
        }
    }

    @Test
    fun viewModelMediaDispatcher_routesAudioVideoPdfAndPersistsProgress() = runBlocking {
        val db = DhammaDatabase.getInstance(context)
        val repo = DhammaRepository(db, enableRemoteQueryHydration = false)
        repo.ensureCanonicalCategories()
        db.catalogDao().insertSayadawsIgnore(
            listOf(
                SayadawEntity(
                    id = "say-vm-1",
                    name = "ချမ်းမြေ့ဆရာတော်",
                    englishSlug = "chanmyay",
                    sourceId = "test",
                    sourceName = "Test"
                )
            )
        )
        val videoItem = repo.saveAdminAudio(
            id = null,
            title = "ချမ်းမြေ့ ဗီဒီယို",
            sayadawId = "say-vm-1",
            categoryId = "cat-vipassana",
            audioUrl = "https://www.dhammadownload.com/video/chanmyay-01.mp4",
            coverUrl = "",
            durationSec = 600,
            format = "MP4",
            mediaType = DhammaMediaType.VIDEO,
            pageCount = 0
        ).getOrThrow()

        val pdfItem = repo.saveAdminAudio(
            id = null,
            title = "ချမ်းမြေ့ စာအုပ်",
            sayadawId = "say-vm-1",
            categoryId = "cat-vipassana",
            audioUrl = "https://www.dhammadownload.com/eBook/chanmyay-01.pdf",
            coverUrl = "",
            durationSec = 0,
            format = "PDF",
            mediaType = DhammaMediaType.PDF,
            pageCount = 45
        ).getOrThrow()

        // Create verified local offline files matching generated IDs so openMediaItem works offline cleanly
        val offlineDir = File(context.filesDir, "dhamma_offline").apply { mkdirs() }
        val mp4Header = byteArrayOf(0, 0, 0, 20, 'f'.code.toByte(), 't'.code.toByte(), 'y'.code.toByte(), 'p'.code.toByte())
        val pdfHeader = "%PDF-1.6\n".toByteArray(Charsets.US_ASCII)
        val localVideo = File(offlineDir, "${videoItem.id}.mp4").apply {
            writeBytes(ByteArray(4096).apply { mp4Header.copyInto(this) })
        }
        val localPdf = File(offlineDir, "${pdfItem.id}.pdf").apply {
            writeBytes(ByteArray(4096).apply { pdfHeader.copyInto(this) })
        }

        val vm = DhammaViewModel(context as Application)
        try {
            vm.setLibraryMediaType(DhammaMediaType.VIDEO)
            assertEquals(DhammaMediaType.VIDEO, vm.libraryState.value.mediaType)
            assertEquals(AudioSortOption.LATEST, vm.libraryState.value.sortBy)

            vm.saveVideoWatchProgress(videoItem, positionSec = 145, durationSec = 600, completed = false)
            vm.savePdfReadProgress(pdfItem, page1Based = 12, totalPages = 45)
            repeat(30) {
                Shadows.shadowOf(Looper.getMainLooper()).idle()
                val vp = repo.getPlaybackProgress(videoItem.id)?.positionSec ?: 0
                val pp = repo.getPlaybackProgress(pdfItem.id)?.lastReadPage ?: 0
                if (vp == 145 && pp == 12) return@repeat
                kotlinx.coroutines.delay(50)
            }
            assertEquals(145, repo.getPlaybackProgress(videoItem.id)?.positionSec)
            assertEquals(12, repo.getPlaybackProgress(pdfItem.id)?.lastReadPage)

            vm.openMediaItem(videoItem)
            repeat(30) {
                Shadows.shadowOf(Looper.getMainLooper()).idle()
                if (vm.videoPlayerState.value.item != null) return@repeat
                kotlinx.coroutines.delay(50)
            }
            assertEquals(videoItem.id, vm.videoPlayerState.value.item?.id)
            assertEquals(145, vm.videoPlayerState.value.initialPositionSec)
            assertEquals(localVideo.absolutePath, vm.videoPlayerState.value.offlineFilePath)

            vm.openMediaItem(pdfItem)
            repeat(30) {
                Shadows.shadowOf(Looper.getMainLooper()).idle()
                if (vm.pdfReaderState.value.item != null) return@repeat
                kotlinx.coroutines.delay(50)
            }
            assertNull(vm.videoPlayerState.value.item)
            assertEquals(pdfItem.id, vm.pdfReaderState.value.item?.id)
            assertEquals(12, vm.pdfReaderState.value.initialPage)
            assertEquals(localPdf.absolutePath, vm.pdfReaderState.value.offlineFilePath)

            vm.closePdfReader()
            assertNull(vm.pdfReaderState.value.item)
            Shadows.shadowOf(Looper.getMainLooper()).idle()
        } finally {
            repo.deleteAdminAudio(videoItem.id)
            repo.deleteAdminAudio(pdfItem.id)
            db.catalogDao().deleteSayadawById("say-vm-1")
        }
    }

    private fun seedAuthenticV6SchemaAndData(db: SQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `categories` (`id` TEXT NOT NULL, `name` TEXT NOT NULL, `slug` TEXT NOT NULL, `description` TEXT NOT NULL, `audioCount` INTEGER NOT NULL, `sortOrder` INTEGER NOT NULL, PRIMARY KEY(`id`))"
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_categories_sortOrder` ON `categories` (`sortOrder`)")
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `sayadaws` (`id` TEXT NOT NULL, `name` TEXT NOT NULL, `englishSlug` TEXT NOT NULL, `pageUrl` TEXT NOT NULL, `photoUrl` TEXT NOT NULL, `biography` TEXT NOT NULL, `verified` INTEGER NOT NULL, `indexed` INTEGER NOT NULL, `featured` INTEGER NOT NULL, `totalAudioCount` INTEGER NOT NULL, `priorityScore` INTEGER NOT NULL, `sourceId` TEXT NOT NULL, `sourceName` TEXT NOT NULL, `language` TEXT NOT NULL, `lastSyncedAt` INTEGER NOT NULL, PRIMARY KEY(`id`))"
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_sayadaws_name` ON `sayadaws` (`name`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_sayadaws_totalAudioCount` ON `sayadaws` (`totalAudioCount`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_sayadaws_featured_totalAudioCount` ON `sayadaws` (`featured`, `totalAudioCount`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_sayadaws_sourceId` ON `sayadaws` (`sourceId`)")

        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `dhamma_audios` (`id` TEXT NOT NULL, `canonicalUrl` TEXT NOT NULL, `title` TEXT NOT NULL, `sayadawId` TEXT NOT NULL, `sayadawName` TEXT NOT NULL, `section` TEXT, `audioUrl` TEXT NOT NULL, `durationSec` INTEGER NOT NULL, `categoryId` TEXT NOT NULL, `categoryName` TEXT NOT NULL, `thumbnailUrl` TEXT NOT NULL, `sourceId` TEXT NOT NULL, `sourceName` TEXT NOT NULL, `format` TEXT NOT NULL, `publishedDate` INTEGER NOT NULL, `downloadable` INTEGER NOT NULL, `searchBlob` TEXT NOT NULL, PRIMARY KEY(`id`), FOREIGN KEY(`sayadawId`) REFERENCES `sayadaws`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )"
        )
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_dhamma_audios_canonicalUrl` ON `dhamma_audios` (`canonicalUrl`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_dhamma_audios_sayadawId_publishedDate` ON `dhamma_audios` (`sayadawId`, `publishedDate`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_dhamma_audios_categoryId_publishedDate` ON `dhamma_audios` (`categoryId`, `publishedDate`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_dhamma_audios_sourceId` ON `dhamma_audios` (`sourceId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_dhamma_audios_title` ON `dhamma_audios` (`title`)")

        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `favorites` (`id` TEXT NOT NULL, `itemType` TEXT NOT NULL, `itemId` TEXT NOT NULL, `title` TEXT NOT NULL, `subtitle` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, PRIMARY KEY(`id`))"
        )
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_favorites_itemType_itemId` ON `favorites` (`itemType`, `itemId`)")

        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `playlists` (`id` TEXT NOT NULL, `name` TEXT NOT NULL, `description` TEXT NOT NULL, `audioIdsCsv` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`id`))"
        )

        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `downloads` (`audioId` TEXT NOT NULL, `sayadawId` TEXT NOT NULL, `title` TEXT NOT NULL, `teacherName` TEXT NOT NULL, `coverUrl` TEXT NOT NULL, `remoteAudioUrl` TEXT NOT NULL, `localFilePath` TEXT NOT NULL, `format` TEXT NOT NULL, `durationSec` INTEGER NOT NULL, `status` TEXT NOT NULL, `progress` INTEGER NOT NULL, `bytesDownloaded` INTEGER NOT NULL, `totalBytes` INTEGER NOT NULL, `errorMessage` TEXT, `downloadedAt` INTEGER NOT NULL, PRIMARY KEY(`audioId`))"
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_downloads_status` ON `downloads` (`status`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_downloads_sayadawId` ON `downloads` (`sayadawId`)")

        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `playback_progress` (`audioId` TEXT NOT NULL, `title` TEXT NOT NULL, `teacherId` TEXT NOT NULL, `teacherName` TEXT NOT NULL, `categoryId` TEXT NOT NULL, `categoryName` TEXT NOT NULL, `audioUrl` TEXT NOT NULL, `coverUrl` TEXT NOT NULL, `format` TEXT NOT NULL, `positionSec` INTEGER NOT NULL, `durationSec` INTEGER NOT NULL, `completed` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`audioId`))"
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_playback_progress_updatedAt` ON `playback_progress` (`updatedAt`)")

        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `search_history` (`query` TEXT NOT NULL, `searchedAt` INTEGER NOT NULL, PRIMARY KEY(`query`))"
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_search_history_searchedAt` ON `search_history` (`searchedAt`)")

        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `app_settings` (`id` INTEGER NOT NULL, `darkTheme` INTEGER NOT NULL, `audioQuality` TEXT NOT NULL, `defaultSpeed` REAL NOT NULL, `wifiOnlyDownload` INTEGER NOT NULL, `notificationsEnabled` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`id`))"
        )

        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `dhamma_events` (`id` TEXT NOT NULL, `dedupKey` TEXT NOT NULL, `title` TEXT NOT NULL, `sayadawName` TEXT NOT NULL, `sayadawPhotoUrl` TEXT NOT NULL DEFAULT '', `categoryName` TEXT NOT NULL DEFAULT 'ဓမ္မသဘင်', `eventDateText` TEXT NOT NULL, `startTimeEpochMs` INTEGER NOT NULL, `endTimeEpochMs` INTEGER NOT NULL, `timezoneId` TEXT NOT NULL, `location` TEXT NOT NULL, `organizer` TEXT NOT NULL, `description` TEXT NOT NULL, `posterUrl` TEXT NOT NULL, `sourcePlatform` TEXT NOT NULL, `sourcePageName` TEXT NOT NULL, `sourceUrl` TEXT NOT NULL, `liveUrl` TEXT NOT NULL, `verificationStatus` TEXT NOT NULL, `lifecycleStatus` TEXT NOT NULL, `pinned` INTEGER NOT NULL, `discoveredAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`id`))"
        )
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_dhamma_events_dedupKey` ON `dhamma_events` (`dedupKey`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_dhamma_events_verificationStatus_startTimeEpochMs` ON `dhamma_events` (`verificationStatus`, `startTimeEpochMs`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_dhamma_events_lifecycleStatus` ON `dhamma_events` (`lifecycleStatus`)")

        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `event_sources` (`id` TEXT NOT NULL, `name` TEXT NOT NULL, `platform` TEXT NOT NULL, `channelOrPageId` TEXT NOT NULL, `feedOrPageUrl` TEXT NOT NULL, `keywordsFilter` TEXT NOT NULL, `active` INTEGER NOT NULL, `lastPolledAt` INTEGER NOT NULL, `lastStatus` TEXT NOT NULL, `lastErrorMessage` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, PRIMARY KEY(`id`))"
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_event_sources_active` ON `event_sources` (`active`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_event_sources_platform` ON `event_sources` (`platform`)")

        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `discovery_logs` (`id` TEXT NOT NULL, `sourceId` TEXT NOT NULL, `sourceName` TEXT NOT NULL, `ranAt` INTEGER NOT NULL, `fetchedCount` INTEGER NOT NULL, `insertedCount` INTEGER NOT NULL, `dedupedCount` INTEGER NOT NULL, `status` TEXT NOT NULL, `errorMessage` TEXT NOT NULL, PRIMARY KEY(`id`))"
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_discovery_logs_sourceId` ON `discovery_logs` (`sourceId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_discovery_logs_ranAt` ON `discovery_logs` (`ranAt`)")

        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `event_reminders` (`eventId` TEXT NOT NULL, `scheduledAtMs` INTEGER NOT NULL, `leadMinutes` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL, PRIMARY KEY(`eventId`))"
        )
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `admin_accounts` (`id` TEXT NOT NULL, `username` TEXT NOT NULL, `passwordHash` TEXT NOT NULL, `recoveryCodeHash` TEXT NOT NULL, `role` TEXT NOT NULL, `failedAttempts` INTEGER NOT NULL, `lockedUntilEpochMs` INTEGER NOT NULL, `sessionTimeoutMinutes` INTEGER NOT NULL, `optionalSyncEndpointUrl` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, `lastLoginAt` INTEGER NOT NULL, PRIMARY KEY(`id`))"
        )
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_admin_accounts_username` ON `admin_accounts` (`username`)")
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `event_verifications` (`id` TEXT NOT NULL, `eventId` TEXT NOT NULL, `actionType` TEXT NOT NULL, `adminActor` TEXT NOT NULL, `previousStatus` TEXT NOT NULL, `newStatus` TEXT NOT NULL, `note` TEXT NOT NULL, `verifiedAt` INTEGER NOT NULL, PRIMARY KEY(`id`))"
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_event_verifications_eventId` ON `event_verifications` (`eventId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_event_verifications_verifiedAt` ON `event_verifications` (`verifiedAt`)")

        db.execSQL(
            "INSERT INTO sayadaws VALUES ('say-1', 'မဟာစည်ဆရာတော်', 'mahasi', 'https://dhammadownload.com', '', '', 1, 1, 1, 1, 100, 'src', 'Source', 'my', 1700000000000)"
        )
        db.execSQL(
            "INSERT INTO dhamma_audios VALUES ('aud-v6-1', 'dhammadownload.com/mp3/test-v6.mp3', 'မဟာသတိပဋ္ဌာန်', 'say-1', 'မဟာစည်ဆရာတော်', NULL, 'https://dhammadownload.com/mp3/test-v6.mp3', 1800, 'cat-vipassana', 'ဝိပဿနာ', '', 'src', 'Source', 'MP3', 1700000000000, 1, 'မဟာသတိပဋ္ဌာန်')"
        )
        db.execSQL(
            "INSERT INTO downloads VALUES ('aud-v6-1', 'say-1', 'မဟာသတိပဋ္ဌာန်', 'မဟာစည်ဆရာတော်', '', 'https://dhammadownload.com/mp3/test-v6.mp3', '/data/aud-v6-1.mp3', 'MP3', 1800, 'completed', 100, 123456, 123456, NULL, 1700000002000)"
        )
        db.execSQL(
            "INSERT INTO playback_progress VALUES ('aud-v6-1', 'မဟာသတိပဋ္ဌာန်', 'say-1', 'မဟာစည်ဆရာတော်', 'cat-vipassana', 'ဝိပဿနာ', 'https://dhammadownload.com/mp3/test-v6.mp3', '', 'MP3', 425, 1800, 0, 1700000003000)"
        )
    }
}
