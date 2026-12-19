package com.dhammaaudiopro

import android.app.Application
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.dhammaaudiopro.data.local.DhammaDatabase
import com.dhammaaudiopro.data.model.AppTab
import com.dhammaaudiopro.data.model.DhammaAudio
import com.dhammaaudiopro.data.model.DhammaMediaType
import com.dhammaaudiopro.data.model.DownloadRecord
import com.dhammaaudiopro.data.model.HomeQuickMenuDestination
import com.dhammaaudiopro.data.model.SavedSection
import com.dhammaaudiopro.data.model.Teacher
import com.dhammaaudiopro.data.model.UserAppSettings
import com.dhammaaudiopro.data.repository.DhammaRepository
import com.dhammaaudiopro.viewmodel.DhammaViewModel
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
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DhammaCloudSyncAndV8Test {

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
    fun migration7To8_preservesExistingDataAndCreatesMultiAccountAndBookmarkSchema() = runBlocking {
        val dbName = "dhamma_v7_to_v8_${System.currentTimeMillis()}.db"
        val dbFile = context.getDatabasePath(dbName)
        dbFile.parentFile?.mkdirs()

        val rawDb = SQLiteDatabase.openOrCreateDatabase(dbFile, null)
        try {
            seedAuthenticV7SchemaAndData(rawDb)
            rawDb.version = 7
        } finally {
            rawDb.close()
        }

        val upgraded = Room.databaseBuilder(context, DhammaDatabase::class.java, dbName)
            .allowMainThreadQueries()
            .addMigrations(
                DhammaDatabase.MIGRATION_4_5,
                DhammaDatabase.MIGRATION_5_6,
                DhammaDatabase.MIGRATION_6_7,
                DhammaDatabase.MIGRATION_7_8
            )
            .build()

        try {
            assertEquals(8, upgraded.openHelper.writableDatabase.version)

            val audio = upgraded.catalogDao().getAudioById("aud-v7-1")
            assertNotNull(audio)
            assertEquals("", audio!!.resolution)

            val favs = upgraded.favoriteDao().getAllForOwnerIncludingDeleted("")
            assertEquals(1, favs.size)
            assertEquals("a1", favs.first().itemId)
            assertFalse(favs.first().syncPending)
            assertFalse(favs.first().deleted)

            val pls = upgraded.playlistDao().getAllForOwnerIncludingDeleted("")
            assertEquals(1, pls.size)
            assertEquals("နံနက်ခင်း", pls.first().name)
            assertFalse(pls.first().syncPending)

            val prog = upgraded.playbackProgressDao().getByIdForOwner("aud-v7-1", "")
            assertNotNull(prog)
            assertEquals(300, prog!!.positionSec)
            assertFalse(prog.syncPending)

            val settings = upgraded.appSettingsDao().getOnceForOwner("")
            assertNotNull(settings)
            assertTrue(settings!!.wifiOnlyDownload)
            assertTrue(settings.allowMobileDataDownload)
            assertTrue(settings.pdfContinuousMode)
            assertFalse(settings.autoOfflineSave)

            // Bookmarks table is ready immediately after upgrade
            assertEquals(0, upgraded.bookmarkDao().countActiveForOwner(""))
        } finally {
            upgraded.close()
            dbFile.delete()
        }
    }

    @Test
    fun repository_isolatesPersonalDataAcrossAccountsAndTombstonesSignedInDeletes() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, DhammaDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val repo = DhammaRepository(db, enableRemoteQueryHydration = false)
            val audio = sampleMedia("aud-1", DhammaMediaType.AUDIO, "မေတ္တာသုတ်")
            val video = sampleMedia("vid-1", DhammaMediaType.VIDEO, "ဓမ္မစကြာ ဗီဒီယို")
            val pdf = sampleMedia("pdf-1", DhammaMediaType.PDF, "သတိပဋ္ဌာန် စာအုပ်", pageCount = 120)
            val teacher = Teacher(id = "t-1", name = "သီတဂူဆရာတော်", audioCount = 5)

            // Guest mode data (hard-deletes without syncPending)
            repo.setActiveOwnerUid("")
            repo.toggleFavoriteAudio(audio, currentlyFavorite = false)
            repo.toggleFavoriteTeacher(teacher, currentlyFavorite = false)
            val guestPl = repo.createPlaylist("Guest List", "local")!!
            repo.addBookmark(pdf, positionSec = 0, pageNumber = 15, note = "အဓိကစာမျက်နှာ")
            assertEquals(2, repo.favoritesFlow.first().size)
            assertEquals(1, repo.playlistsFlow.first().size)
            assertEquals(1, repo.bookmarksFlow.first().size)

            repo.deletePlaylist(guestPl.id)
            assertTrue(db.playlistDao().getAllForOwnerIncludingDeleted("").isEmpty())

            // Account A data is isolated from Guest and Account B
            repo.setActiveOwnerUid("uid_alice")
            assertTrue(repo.favoritesFlow.first().isEmpty())
            assertTrue(repo.playlistsFlow.first().isEmpty())
            assertTrue(repo.bookmarksFlow.first().isEmpty())

            repo.toggleFavoriteAudio(audio, currentlyFavorite = false)
            val alicePl = repo.createPlaylist("Alice List", "cloud")!!
            val aliceBm = repo.addBookmark(video, positionSec = 420, pageNumber = 0, note = "အနှစ်ချုပ်")
            repo.savePlaybackProgress(audio, positionSec = 180, durationSec = 900, completed = false)
            repo.savePlaybackProgress(video, positionSec = 420, durationSec = 1800, completed = false)
            repo.savePlaybackProgress(pdf, positionSec = 25, durationSec = 120, completed = false, lastReadPage = 25, totalPages = 120)
            repo.saveSettings(UserAppSettings(darkTheme = false, defaultSpeed = 1.5f, wifiOnlyDownload = true, pdfContinuousMode = false))

            assertEquals(1, repo.favoritesFlow.first().size)
            assertEquals(alicePl.id, repo.playlistsFlow.first().first().id)
            assertEquals(1, repo.bookmarksFlow.first().size)
            assertEquals(180, repo.continueListeningFlow.first()?.positionSec)
            assertEquals(420, repo.continueWatchingFlow.first()?.positionSec)
            assertEquals(25, repo.continueReadingFlow.first()?.lastReadPage)
            assertEquals(1, repo.listeningHistoryFlow.first().size)
            assertEquals(1, repo.watchHistoryFlow.first().size)
            assertEquals(1, repo.readingHistoryFlow.first().size)
            assertEquals(1.5f, repo.settingsFlow.first().defaultSpeed, 0.001f)
            assertFalse(repo.settingsFlow.first().pdfContinuousMode)

            // Signed-in deletes create syncPending tombstones instead of hard deleting
            repo.toggleFavoriteAudio(audio, currentlyFavorite = true)
            repo.deletePlaylist(alicePl.id)
            repo.deleteBookmark(aliceBm.id)
            assertTrue(repo.favoritesFlow.first().isEmpty())
            assertTrue(repo.playlistsFlow.first().isEmpty())
            assertTrue(repo.bookmarksFlow.first().isEmpty())

            val favTombstone = db.favoriteDao().getAllForOwnerIncludingDeleted("uid_alice")
            assertEquals(1, favTombstone.size)
            assertTrue(favTombstone.first().deleted)
            assertTrue(favTombstone.first().syncPending)

            val plTombstone = db.playlistDao().getAllForOwnerIncludingDeleted("uid_alice")
            assertEquals(1, plTombstone.size)
            assertTrue(plTombstone.first().deleted)
            assertTrue(plTombstone.first().syncPending)

            val bmTombstone = db.bookmarkDao().getAllForOwnerIncludingDeleted("uid_alice")
            assertEquals(1, bmTombstone.size)
            assertTrue(bmTombstone.first().deleted)
            assertTrue(bmTombstone.first().syncPending)

            // Switch to Account B: zero bleed from Alice or Guest
            repo.setActiveOwnerUid("uid_bob")
            assertNull(repo.continueListeningFlow.first())
            assertNull(repo.continueWatchingFlow.first())
            assertNull(repo.continueReadingFlow.first())
            assertTrue(repo.bookmarksFlow.first().isEmpty())
            assertEquals(1.0f, repo.settingsFlow.first().defaultSpeed, 0.001f)
        } finally {
            db.close()
        }
    }

    @Test
    fun downloadManager_computesStorageSummaryAndClearsCacheAccurately() {
        val manager = DhammaDownloadManager(context)
        val offlineDir = File(context.filesDir, "dhamma_offline").apply { mkdirs() }
        File(offlineDir, "aud_1.mp3").writeBytes(ByteArray(2048))
        File(offlineDir, "vid_1.mp4").writeBytes(ByteArray(4096))
        File(offlineDir, "pdf_1.pdf").writeBytes(ByteArray(1536))
        File(context.cacheDir, "temp_chunk.bin").writeBytes(ByteArray(3000))

        val records = listOf(
            DownloadRecord(
                audioId = "aud_1", title = "A", teacherName = "T",
                audioUrl = "https://example.com/a.mp3", status = "completed", mediaType = DhammaMediaType.AUDIO
            ),
            DownloadRecord(
                audioId = "vid_1", title = "V", teacherName = "T",
                audioUrl = "https://example.com/v.mp4", status = "completed", mediaType = DhammaMediaType.VIDEO
            ),
            DownloadRecord(
                audioId = "pdf_1", title = "P", teacherName = "T",
                audioUrl = "https://example.com/p.pdf", status = "completed", mediaType = DhammaMediaType.PDF
            )
        )

        val summary = manager.computeStorageSummary(records)
        assertEquals(2048L, summary.audioBytes)
        assertEquals(4096L, summary.videoBytes)
        assertEquals(1536L, summary.pdfBytes)
        assertEquals(7680L, summary.offlineTotalBytes)
        assertTrue(summary.cacheBytes >= 3000L)

        val cleared = manager.clearAppCache()
        assertTrue(cleared >= 3000L)
        assertFalse(File(context.cacheDir, "temp_chunk.bin").exists())
    }

    @Test
    fun viewModel_openQuickDestinationRoutesAllDestinationsCorrectly() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = DhammaViewModel(app)

        vm.openQuickDestination(HomeQuickMenuDestination.VIDEO_LIBRARY)
        assertEquals(AppTab.DHAMMA, vm.activeTab.value)
        assertEquals(DhammaMediaType.VIDEO, vm.libraryState.value.mediaType)

        vm.openQuickDestination(HomeQuickMenuDestination.PDF_LIBRARY)
        assertEquals(AppTab.DHAMMA, vm.activeTab.value)
        assertEquals(DhammaMediaType.PDF, vm.libraryState.value.mediaType)

        vm.openQuickDestination(HomeQuickMenuDestination.DOWNLOADS)
        assertEquals(AppTab.SAVED, vm.activeTab.value)
        assertEquals(SavedSection.DOWNLOADS, vm.savedSection.value)

        vm.openQuickDestination(HomeQuickMenuDestination.FAVORITES)
        assertEquals(AppTab.SAVED, vm.activeTab.value)
        assertEquals(SavedSection.FAVORITES, vm.savedSection.value)

        vm.openQuickDestination(HomeQuickMenuDestination.MY_ACCOUNT)
        assertTrue(vm.showAccountHub.value)
        vm.closeAccountHub()
        assertFalse(vm.showAccountHub.value)
    }

    private fun sampleMedia(
        id: String,
        type: DhammaMediaType,
        title: String,
        pageCount: Int = 0
    ) = DhammaAudio(
        id = id,
        title = title,
        teacherId = "t-1",
        teacherName = "သီတဂူဆရာတော်",
        categoryId = "cat-discourse",
        categoryName = "တရားပွဲအသံဖိုင်များ",
        audioUrl = "https://www.dhammadownload.com/$id",
        format = when (type) {
            DhammaMediaType.VIDEO -> "MP4"
            DhammaMediaType.PDF -> "PDF"
            DhammaMediaType.AUDIO -> "MP3"
        },
        mediaType = type,
        pageCount = pageCount
    )

    private fun seedAuthenticV7SchemaAndData(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE IF NOT EXISTS `categories` (`id` TEXT NOT NULL, `name` TEXT NOT NULL, `slug` TEXT NOT NULL, `description` TEXT NOT NULL, `audioCount` INTEGER NOT NULL, `sortOrder` INTEGER NOT NULL, PRIMARY KEY(`id`))")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_categories_sortOrder` ON `categories` (`sortOrder`)")
        db.execSQL("CREATE TABLE IF NOT EXISTS `sayadaws` (`id` TEXT NOT NULL, `name` TEXT NOT NULL, `englishSlug` TEXT NOT NULL, `pageUrl` TEXT NOT NULL, `photoUrl` TEXT NOT NULL, `biography` TEXT NOT NULL, `verified` INTEGER NOT NULL, `indexed` INTEGER NOT NULL, `featured` INTEGER NOT NULL, `totalAudioCount` INTEGER NOT NULL, `priorityScore` INTEGER NOT NULL, `sourceId` TEXT NOT NULL, `sourceName` TEXT NOT NULL, `language` TEXT NOT NULL, `lastSyncedAt` INTEGER NOT NULL, PRIMARY KEY(`id`))")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_sayadaws_name` ON `sayadaws` (`name`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_sayadaws_totalAudioCount` ON `sayadaws` (`totalAudioCount`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_sayadaws_featured_totalAudioCount` ON `sayadaws` (`featured`, `totalAudioCount`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_sayadaws_sourceId` ON `sayadaws` (`sourceId`)")
        db.execSQL("CREATE TABLE IF NOT EXISTS `dhamma_audios` (`id` TEXT NOT NULL, `canonicalUrl` TEXT NOT NULL, `title` TEXT NOT NULL, `sayadawId` TEXT NOT NULL, `sayadawName` TEXT NOT NULL, `section` TEXT, `audioUrl` TEXT NOT NULL, `durationSec` INTEGER NOT NULL, `categoryId` TEXT NOT NULL, `categoryName` TEXT NOT NULL, `thumbnailUrl` TEXT NOT NULL, `sourceId` TEXT NOT NULL, `sourceName` TEXT NOT NULL, `format` TEXT NOT NULL, `publishedDate` INTEGER NOT NULL, `downloadable` INTEGER NOT NULL, `searchBlob` TEXT NOT NULL, `mediaType` TEXT NOT NULL, `fileSizeBytes` INTEGER NOT NULL, `pageCount` INTEGER NOT NULL, `localFilePath` TEXT NOT NULL, `fileHash` TEXT NOT NULL, `available` INTEGER NOT NULL, PRIMARY KEY(`id`), FOREIGN KEY(`sayadawId`) REFERENCES `sayadaws`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)")
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_dhamma_audios_canonicalUrl` ON `dhamma_audios` (`canonicalUrl`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_dhamma_audios_sayadawId_publishedDate` ON `dhamma_audios` (`sayadawId`, `publishedDate`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_dhamma_audios_categoryId_publishedDate` ON `dhamma_audios` (`categoryId`, `publishedDate`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_dhamma_audios_sourceId` ON `dhamma_audios` (`sourceId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_dhamma_audios_title` ON `dhamma_audios` (`title`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_dhamma_audios_mediaType` ON `dhamma_audios` (`mediaType`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_dhamma_audios_sayadawId_mediaType` ON `dhamma_audios` (`sayadawId`, `mediaType`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_dhamma_audios_fileHash` ON `dhamma_audios` (`fileHash`)")
        db.execSQL("CREATE TABLE IF NOT EXISTS `favorites` (`id` TEXT NOT NULL, `itemType` TEXT NOT NULL, `itemId` TEXT NOT NULL, `title` TEXT NOT NULL, `subtitle` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, PRIMARY KEY(`id`))")
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_favorites_itemType_itemId` ON `favorites` (`itemType`, `itemId`)")
        db.execSQL("CREATE TABLE IF NOT EXISTS `playlists` (`id` TEXT NOT NULL, `name` TEXT NOT NULL, `description` TEXT NOT NULL, `audioIdsCsv` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`id`))")
        db.execSQL("CREATE TABLE IF NOT EXISTS `downloads` (`audioId` TEXT NOT NULL, `sayadawId` TEXT NOT NULL, `title` TEXT NOT NULL, `teacherName` TEXT NOT NULL, `coverUrl` TEXT NOT NULL, `remoteAudioUrl` TEXT NOT NULL, `localFilePath` TEXT NOT NULL, `format` TEXT NOT NULL, `durationSec` INTEGER NOT NULL, `status` TEXT NOT NULL, `progress` INTEGER NOT NULL, `bytesDownloaded` INTEGER NOT NULL, `totalBytes` INTEGER NOT NULL, `errorMessage` TEXT, `downloadedAt` INTEGER NOT NULL, `mediaType` TEXT NOT NULL, `pageCount` INTEGER NOT NULL, `fileHash` TEXT NOT NULL, PRIMARY KEY(`audioId`))")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_downloads_status` ON `downloads` (`status`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_downloads_sayadawId` ON `downloads` (`sayadawId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_downloads_mediaType_status` ON `downloads` (`mediaType`, `status`)")
        db.execSQL("CREATE TABLE IF NOT EXISTS `playback_progress` (`audioId` TEXT NOT NULL, `title` TEXT NOT NULL, `teacherId` TEXT NOT NULL, `teacherName` TEXT NOT NULL, `categoryId` TEXT NOT NULL, `categoryName` TEXT NOT NULL, `audioUrl` TEXT NOT NULL, `coverUrl` TEXT NOT NULL, `format` TEXT NOT NULL, `positionSec` INTEGER NOT NULL, `durationSec` INTEGER NOT NULL, `completed` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, `mediaType` TEXT NOT NULL, `lastReadPage` INTEGER NOT NULL, `totalPages` INTEGER NOT NULL, PRIMARY KEY(`audioId`))")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_playback_progress_updatedAt` ON `playback_progress` (`updatedAt`)")
        db.execSQL("CREATE TABLE IF NOT EXISTS `search_history` (`query` TEXT NOT NULL, `searchedAt` INTEGER NOT NULL, PRIMARY KEY(`query`))")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_search_history_searchedAt` ON `search_history` (`searchedAt`)")
        db.execSQL("CREATE TABLE IF NOT EXISTS `app_settings` (`id` INTEGER NOT NULL, `darkTheme` INTEGER NOT NULL, `audioQuality` TEXT NOT NULL, `defaultSpeed` REAL NOT NULL, `wifiOnlyDownload` INTEGER NOT NULL, `notificationsEnabled` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`id`))")
        db.execSQL("CREATE TABLE IF NOT EXISTS `dhamma_events` (`id` TEXT NOT NULL, `dedupKey` TEXT NOT NULL, `title` TEXT NOT NULL, `sayadawName` TEXT NOT NULL, `sayadawPhotoUrl` TEXT NOT NULL, `categoryName` TEXT NOT NULL, `eventDateText` TEXT NOT NULL, `startTimeEpochMs` INTEGER NOT NULL, `endTimeEpochMs` INTEGER NOT NULL, `timezoneId` TEXT NOT NULL, `location` TEXT NOT NULL, `organizer` TEXT NOT NULL, `description` TEXT NOT NULL, `posterUrl` TEXT NOT NULL, `sourcePlatform` TEXT NOT NULL, `sourcePageName` TEXT NOT NULL, `sourceUrl` TEXT NOT NULL, `liveUrl` TEXT NOT NULL, `verificationStatus` TEXT NOT NULL, `lifecycleStatus` TEXT NOT NULL, `pinned` INTEGER NOT NULL, `discoveredAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`id`))")
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_dhamma_events_dedupKey` ON `dhamma_events` (`dedupKey`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_dhamma_events_verificationStatus_startTimeEpochMs` ON `dhamma_events` (`verificationStatus`, `startTimeEpochMs`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_dhamma_events_lifecycleStatus` ON `dhamma_events` (`lifecycleStatus`)")
        db.execSQL("CREATE TABLE IF NOT EXISTS `event_reminders` (`eventId` TEXT NOT NULL, `scheduledAtMs` INTEGER NOT NULL, `leadMinutes` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL, PRIMARY KEY(`eventId`))")
        db.execSQL("CREATE TABLE IF NOT EXISTS `admin_accounts` (`id` TEXT NOT NULL, `username` TEXT NOT NULL, `passwordHash` TEXT NOT NULL, `recoveryCodeHash` TEXT NOT NULL, `role` TEXT NOT NULL, `failedAttempts` INTEGER NOT NULL, `lockedUntilEpochMs` INTEGER NOT NULL, `sessionTimeoutMinutes` INTEGER NOT NULL, `optionalSyncEndpointUrl` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, `lastLoginAt` INTEGER NOT NULL, PRIMARY KEY(`id`))")
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_admin_accounts_username` ON `admin_accounts` (`username`)")
        db.execSQL("CREATE TABLE IF NOT EXISTS `event_sources` (`id` TEXT NOT NULL, `name` TEXT NOT NULL, `platform` TEXT NOT NULL, `channelOrPageId` TEXT NOT NULL, `feedOrPageUrl` TEXT NOT NULL, `keywordsFilter` TEXT NOT NULL, `active` INTEGER NOT NULL, `lastPolledAt` INTEGER NOT NULL, `lastStatus` TEXT NOT NULL, `lastErrorMessage` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, PRIMARY KEY(`id`))")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_event_sources_active` ON `event_sources` (`active`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_event_sources_platform` ON `event_sources` (`platform`)")
        db.execSQL("CREATE TABLE IF NOT EXISTS `event_verifications` (`id` TEXT NOT NULL, `eventId` TEXT NOT NULL, `actionType` TEXT NOT NULL, `adminActor` TEXT NOT NULL, `previousStatus` TEXT NOT NULL, `newStatus` TEXT NOT NULL, `note` TEXT NOT NULL, `verifiedAt` INTEGER NOT NULL, PRIMARY KEY(`id`))")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_event_verifications_eventId` ON `event_verifications` (`eventId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_event_verifications_verifiedAt` ON `event_verifications` (`verifiedAt`)")
        db.execSQL("CREATE TABLE IF NOT EXISTS `discovery_logs` (`id` TEXT NOT NULL, `sourceId` TEXT NOT NULL, `sourceName` TEXT NOT NULL, `ranAt` INTEGER NOT NULL, `fetchedCount` INTEGER NOT NULL, `insertedCount` INTEGER NOT NULL, `dedupedCount` INTEGER NOT NULL, `status` TEXT NOT NULL, `errorMessage` TEXT NOT NULL, PRIMARY KEY(`id`))")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_discovery_logs_sourceId` ON `discovery_logs` (`sourceId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_discovery_logs_ranAt` ON `discovery_logs` (`ranAt`)")

        db.execSQL("INSERT INTO sayadaws VALUES ('say-1', 'သီတဂူဆရာတော်', 'sitagu', '', '', '', 1, 1, 1, 10, 900, 'dhammadownload-mm', 'MM', 'my', 1000)")
        db.execSQL("INSERT INTO dhamma_audios VALUES ('aud-v7-1', 'https://example.com/1.mp3', 'မေတ္တာသုတ်', 'say-1', 'သီတဂူဆရာတော်', NULL, 'https://example.com/1.mp3', 1200, 'cat-discourse', 'တရားပွဲအသံဖိုင်များ', '', 'dhammadownload-mm', 'MM', 'MP3', 1000, 1, 'မေတ္တာ', 'AUDIO', 0, 0, '', '', 1)")
        db.execSQL("INSERT INTO favorites VALUES ('audio_a1', 'audio', 'a1', 'မေတ္တာသုတ်', 'သီတဂူဆရာတော်', 1700000000000)")
        db.execSQL("INSERT INTO playlists VALUES ('pl-1', 'နံနက်ခင်း', 'နေ့စဉ်', 'a1,a2', 1700000000000, 1700000001000)")
        db.execSQL("INSERT INTO playback_progress VALUES ('aud-v7-1', 'မေတ္တာသုတ်', 'say-1', 'သီတဂူဆရာတော်', 'cat-discourse', 'တရားပွဲ', 'https://example.com/1.mp3', '', 'MP3', 300, 1200, 0, 1700000002000, 'AUDIO', 0, 0)")
        db.execSQL("INSERT INTO app_settings VALUES (1, 0, 'high', 1.25, 1, 1, 1700000003000)")
    }
}
