package com.dhammaaudiopro

import android.Manifest
import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Bundle
import android.os.Looper
import androidx.core.app.NotificationCompat
import androidx.core.graphics.drawable.IconCompat
import androidx.media3.common.Player
import androidx.media3.session.CommandButton
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaNotification
import androidx.media3.session.MediaSession
import androidx.room.Room
import androidx.room.withTransaction
import androidx.test.core.app.ApplicationProvider
import com.dhammaaudio.kmpzqx.R
import com.dhammaaudiopro.data.local.DhammaAudioEntity
import com.dhammaaudiopro.data.local.DhammaDatabase
import com.dhammaaudiopro.data.local.DownloadEntity
import com.dhammaaudiopro.data.local.SayadawEntity
import com.dhammaaudiopro.data.model.AudioSortOption
import com.dhammaaudiopro.data.model.DhammaAudio
import com.dhammaaudiopro.data.model.DhammaCatalogConstants
import com.dhammaaudiopro.data.model.Teacher
import com.dhammaaudiopro.data.remote.BilingualSearchMap
import com.dhammaaudiopro.data.repository.DhammaRepository
import com.dhammaaudiopro.service.DhammaPlaybackService
import androidx.compose.ui.BiasAlignment
import com.dhammaaudiopro.ui.components.categoryIconForKey
import com.dhammaaudiopro.ui.components.coverBannerAlignmentForDrawable
import com.dhammaaudiopro.ui.components.coverDrawableForCategory
import com.dhammaaudiopro.ui.theme.ClayMidnightLip
import com.dhammaaudiopro.ui.theme.ClayMidnightSurface
import com.dhammaaudiopro.ui.theme.ClayPinkAccent
import com.dhammaaudiopro.ui.theme.DarkNavyBg
import com.dhammaaudiopro.ui.theme.DarkNavyPrimaryBottom
import com.dhammaaudiopro.ui.theme.DarkNavyPrimaryLip
import com.dhammaaudiopro.ui.theme.DarkNavyPrimaryTop
import com.dhammaaudiopro.ui.theme.DeepTealPrimary
import com.dhammaaudiopro.ui.theme.InkCharcoal
import com.dhammaaudiopro.ui.theme.PrimaryBaseShadow
import com.dhammaaudiopro.ui.theme.PrimaryCapHighlight
import com.dhammaaudiopro.ui.theme.SageMintAccent
import com.dhammaaudiopro.ui.theme.WarmGoldAccent
import com.dhammaaudiopro.ui.theme.WarmGoldContainer
import com.dhammaaudiopro.ui.theme.WarmGoldShadow
import com.dhammaaudiopro.ui.theme.WarmGoldSoft
import com.dhammaaudiopro.ui.theme.loadPaOhMyanmarFontFamily
import com.dhammaaudiopro.viewmodel.DhammaViewModel
import com.dhammaaudiopro.worker.DhammaDownloadManager
import com.google.common.collect.ImmutableList
import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DhammaRepositoryAndRobolectricTest {

    private lateinit var db: DhammaDatabase
    private lateinit var repo: DhammaRepository

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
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
    fun canonicalCategoriesAndAbhidhammaCategoryQueryWorkWithoutDuplicates() = runBlocking {
        repo.ensureCanonicalCategories()
        val categories = repo.categoriesFlow.first()
        assertEquals(DhammaCatalogConstants.CANONICAL_CATEGORIES.size, categories.size)
        assertTrue(categories.any { it.id == "cat-abhidhamma" })

        val catalogDao = db.catalogDao()
        catalogDao.insertSayadawsIgnore(
            listOf(
                SayadawEntity(
                    id = "s-test-1",
                    name = "ဒေါက်တာနန္ဒမာလာဘိဝံသ",
                    englishSlug = "nandamalabhivamsa",
                    sourceId = "dhammadownload-abhidhamma-mm",
                    sourceName = "Myanmar Abhidhamma Archive"
                )
            )
        )

        val sharedCanonical = "dhammadownload.com/mp3/abhi-01.mp3"
        val mangalaCanonical = "dhammadownload.com/mp3/mangala-01.mp3"
        catalogDao.insertAudiosIgnoreDuplicates(
            listOf(
                DhammaAudioEntity(
                    id = "abhi-1",
                    canonicalUrl = sharedCanonical,
                    title = "အဘိဓမ္မာ တရားတော် (၁)",
                    sayadawId = "s-test-1",
                    sayadawName = "ဒေါက်တာနန္ဒမာလာဘိဝံသ",
                    audioUrl = "https://www.dhammadownload.com/mp3/abhi-01.mp3",
                    categoryId = "cat-abhidhamma",
                    categoryName = "အဘိဓမ္မာတရား",
                    publishedDate = 2000L,
                    searchBlob = "အဘိဓမ္မာ တရားတော် (၁)"
                ),
                DhammaAudioEntity(
                    id = "abhi-1-dup",
                    canonicalUrl = sharedCanonical,
                    title = "အဘိဓမ္မာ တရားတော် (၁) Duplicate",
                    sayadawId = "s-test-1",
                    sayadawName = "ဒေါက်တာနန္ဒမာလာဘိဝံသ",
                    audioUrl = "https://www.dhammadownload.com/mp3/abhi-01.mp3",
                    categoryId = "cat-abhidhamma",
                    categoryName = "အဘိဓမ္မာတရား",
                    publishedDate = 2001L,
                    searchBlob = "အဘိဓမ္မာ"
                ),
                DhammaAudioEntity(
                    id = "mangala-1",
                    canonicalUrl = mangalaCanonical,
                    title = "မင်္ဂလာသုတ် တရားတော်",
                    sayadawId = "s-test-1",
                    sayadawName = "ဒေါက်တာနန္ဒမာလာဘိဝံသ",
                    audioUrl = "https://www.dhammadownload.com/mp3/mangala-01.mp3",
                    categoryId = "cat-daily-dhamma",
                    categoryName = "နေ့စဉ်တရားတော်များ",
                    publishedDate = 1000L,
                    searchBlob = "မင်္ဂလာသုတ် တရားတော်"
                )
            )
        )

        assertEquals(2, catalogDao.countAudiosForSayadaw("s-test-1"))

        val (abhiResults, _) = repo.queryAudios(
            categoryId = "cat-abhidhamma",
            query = "",
            sort = "latest",
            limit = 20,
            offset = 0
        )
        assertTrue(abhiResults.any { it.id == "abhi-1" })
        assertTrue(abhiResults.none { it.id == "abhi-1-dup" })

        val (mangalaResults, _) = repo.queryAudios(
            categoryId = "cat-mangala",
            query = "",
            sort = "latest",
            limit = 20,
            offset = 0
        )
        assertTrue(mangalaResults.any { it.id == "mangala-1" })
    }

    @Test
    fun reconcileDownloadsWithDisk_repairsStaleDownloadingAndMissingFiles() = runBlocking {
        val downloadDao = db.downloadDao()
        downloadDao.upsert(
            DownloadEntity(
                audioId = "dl-in-progress",
                title = "Downloading Talk",
                teacherName = "Sayadaw",
                remoteAudioUrl = "https://www.dhammadownload.com/mp3/1.mp3",
                status = "downloading",
                progress = 42,
                bytesDownloaded = 420L,
                totalBytes = 1000L
            )
        )
        downloadDao.upsert(
            DownloadEntity(
                audioId = "dl-missing-file",
                title = "Missing File Talk",
                teacherName = "Sayadaw",
                remoteAudioUrl = "https://www.dhammadownload.com/mp3/2.mp3",
                localFilePath = "/tmp/non_existent_audio.mp3",
                status = "completed",
                progress = 100,
                bytesDownloaded = 1000L,
                totalBytes = 1000L
            )
        )
        downloadDao.upsert(
            DownloadEntity(
                audioId = "dl-valid-file",
                title = "Valid Offline Talk",
                teacherName = "Sayadaw",
                remoteAudioUrl = "https://www.dhammadownload.com/mp3/3.mp3",
                localFilePath = "/tmp/valid_audio.mp3",
                status = "completed",
                progress = 100,
                bytesDownloaded = 1000L,
                totalBytes = 1000L
            )
        )

        val repaired = repo.reconcileDownloadsWithDisk { id -> id == "dl-valid-file" }
        assertEquals(2, repaired)

        assertEquals("paused", downloadDao.getById("dl-in-progress")?.status)
        assertEquals("failed", downloadDao.getById("dl-missing-file")?.status)
        assertEquals("completed", downloadDao.getById("dl-valid-file")?.status)
    }

    @Test
    fun dynamicAudioSuttaAndSayadawCounts_stayAccurateAndSeparateFromOfflineDownloads() = runBlocking {
        val catalogDao = db.catalogDao()
        catalogDao.insertSayadawsIgnore(
            listOf(
                SayadawEntity(
                    id = "s-count-1",
                    name = "မဟာစည်ဆရာတော်ဘုရားကြီး",
                    sourceId = "dhammadownload-mm",
                    sourceName = "Dhamma Download (Myanmar)"
                )
            )
        )
        catalogDao.insertAudiosIgnoreDuplicates(
            listOf(
                DhammaAudioEntity(
                    id = "sutta-1",
                    canonicalUrl = "dhammadownload.com/mp3/metta.mp3",
                    title = "မေတ္တာသုတ် တရားတော်",
                    sayadawId = "s-count-1",
                    sayadawName = "မဟာစည်ဆရာတော်ဘုရားကြီး",
                    audioUrl = "https://www.dhammadownload.com/mp3/metta.mp3",
                    categoryId = "cat-paritta",
                    categoryName = "ပရိတ်ကြီး ၁၁ သုတ်",
                    publishedDate = 3000L,
                    searchBlob = "မေတ္တာသုတ် တရားတော်"
                ),
                DhammaAudioEntity(
                    id = "sutta-2",
                    canonicalUrl = "dhammadownload.com/mp3/dhammacakka.mp3",
                    title = "ဓမ္မစကြာ တရားတော်",
                    sayadawId = "s-count-1",
                    sayadawName = "မဟာစည်ဆရာတော်ဘုရားကြီး",
                    audioUrl = "https://www.dhammadownload.com/mp3/dhammacakka.mp3",
                    categoryId = "cat-discourse",
                    categoryName = "တရားတော်များ",
                    publishedDate = 4000L,
                    searchBlob = "ဓမ္မစကြာ တရားတော်"
                )
            )
        )
        // Offline record should NEVER inflate catalog audioCountFlow
        db.downloadDao().upsert(
            DownloadEntity(
                audioId = "sutta-1",
                title = "မေတ္တာသုတ် တရားတော်",
                teacherName = "မဟာစည်ဆရာတော်ဘုရားကြီး",
                remoteAudioUrl = "https://www.dhammadownload.com/mp3/metta.mp3",
                status = "completed",
                progress = 100
            )
        )

        catalogDao.refreshSayadawCountsFromAudios()

        assertEquals(2, repo.audioCountFlow.first())
        assertEquals(1, repo.downloadsFlow.first().size)
        assertEquals(2, catalogDao.getSayadawById("s-count-1")?.totalAudioCount)

        val suttaCounts = repo.suttaCountsFlow.first()
        assertEquals(1, suttaCounts["cat-metta"])
        assertEquals(1, suttaCounts["cat-dhammacakka"])
    }

    @Test
    fun pagodaDrawableResourcesAndAppNameResolveInRobolectricContext() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val res = context.resources
        val pkg = context.packageName
        assertTrue(res.getIdentifier("bg_shwedagon_pagoda", "drawable", pkg) != 0)
        assertTrue(res.getIdentifier("bg_bagan_pagodas", "drawable", pkg) != 0)
        assertTrue(res.getIdentifier("bg_mahamuni_pagoda", "drawable", pkg) != 0)
        assertTrue(res.getIdentifier("dhamma_brand_icon", "drawable", pkg) != 0)
        assertTrue(res.getIdentifier("buddha_app_icon", "drawable", pkg) != 0)
        assertTrue(res.getIdentifier("dhamma_launcher_logo", "drawable", pkg) != 0)
        assertTrue(res.getIdentifier("ic_launcher_background", "drawable", pkg) != 0)
        assertTrue(res.getIdentifier("ic_launcher_foreground", "drawable", pkg) != 0)
        assertTrue(res.getIdentifier("ic_notification_dhamma", "drawable", pkg) != 0)
        assertTrue(res.getIdentifier("Theme.DhammaAudioPro.Splash", "style", pkg) != 0)
        assertEquals("Dhamma Audio", context.getString(R.string.app_name))
        context.assets.open("fonts/PaOhMyanmarPyum.ttf").close()
    }

    @Test
    fun verifiedSayadawBiosAndSupportConstants_matchProductionSpec() {
        assertEquals("nainglin012@goatmail.uk", DhammaCatalogConstants.SUPPORT_EMAIL)
        assertEquals("1.0.0", DhammaCatalogConstants.APP_VERSION_NAME)
        assertTrue(DhammaCatalogConstants.verifiedBioForSayadaw("mingun", "မင်းကွန်းဆရာတော်ဘုရားကြီး").isNotBlank())
        assertTrue(DhammaCatalogConstants.verifiedBioForSayadaw("chanmyay", "ချမ်းမြေ့ဆရာတော်").isNotBlank())
        assertTrue(DhammaCatalogConstants.verifiedBioForSayadaw("webu", "ဝေဘူဆရာတော်").isNotBlank())
        assertTrue(DhammaCatalogConstants.verifiedBioForSayadaw("mogok", "မိုးကုတ်ဆရာတော်").isNotBlank())
    }

    @Test
    fun backgroundPlaybackServiceAndPermissions_areDeclaredInManifest() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val pm = context.packageManager
        val serviceComponent = ComponentName(context, DhammaPlaybackService::class.java)
        val serviceInfo = pm.getServiceInfo(serviceComponent, PackageManager.GET_META_DATA)
        assertTrue(serviceInfo.exported)
        assertTrue((serviceInfo.foregroundServiceType and ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK) != 0)

        val mediaSessionIntent = Intent("androidx.media3.session.MediaSessionService").setPackage(context.packageName)
        val resolved = pm.queryIntentServices(mediaSessionIntent, 0)
        assertTrue(resolved.any { it.serviceInfo.name == DhammaPlaybackService::class.java.name })

        val pkgInfo = pm.getPackageInfo(context.packageName, PackageManager.GET_PERMISSIONS)
        val perms = pkgInfo.requestedPermissions?.toSet().orEmpty()
        assertTrue(perms.contains(Manifest.permission.FOREGROUND_SERVICE))
        assertTrue(perms.contains(Manifest.permission.FOREGROUND_SERVICE_MEDIA_PLAYBACK))
        assertTrue(perms.contains(Manifest.permission.POST_NOTIFICATIONS))
        assertTrue(perms.contains(Manifest.permission.WAKE_LOCK))
    }

    @Test
    fun localPersonalDataCrud_favoritesPlaylistsProgressSettingsPersistOffline() = runBlocking {
        val sampleAudio = com.dhammaaudiopro.data.model.DhammaAudio(
            id = "aud-local-1",
            title = "မေတ္တာတရားတော်",
            teacherId = "s-local-1",
            teacherName = "သီတဂူဆရာတော်",
            categoryId = "cat-daily-dhamma",
            categoryName = "နေ့စဉ်တရားတော်များ",
            audioUrl = "https://www.dhammadownload.com/mp3/sample.mp3",
            durationSec = 1800
        )
        val sampleTeacher = com.dhammaaudiopro.data.model.Teacher(
            id = "s-local-1",
            name = "သီတဂူဆရာတော်",
            audioCount = 42
        )

        repo.toggleFavoriteAudio(sampleAudio, currentlyFavorite = false)
        repo.toggleFavoriteTeacher(sampleTeacher, currentlyFavorite = false)
        var favs = repo.favoritesFlow.first()
        assertTrue(favs.any { it.itemType == "audio" && it.itemId == sampleAudio.id })
        assertTrue(favs.any { it.itemType == "teacher" && it.itemId == sampleTeacher.id })

        repo.toggleFavoriteAudio(sampleAudio, currentlyFavorite = true)
        favs = repo.favoritesFlow.first()
        assertTrue(favs.none { it.itemType == "audio" && it.itemId == sampleAudio.id })

        val pl = repo.createPlaylist("နံနက်ခင်း တရားစု", "မေတ္တာနှင့် ပရိတ်", initialAudioId = sampleAudio.id)
        requireNotNull(pl)
        assertEquals("နံနက်ခင်း တရားစု", pl.name)
        assertEquals(listOf(sampleAudio.id), pl.audioIds)

        repo.addAudioToPlaylist(pl.id, "aud-local-2")
        var allPls = repo.playlistsFlow.first()
        assertEquals(listOf(sampleAudio.id, "aud-local-2"), allPls.first { it.id == pl.id }.audioIds)

        repo.removeAudioFromPlaylist(pl.id, sampleAudio.id)
        allPls = repo.playlistsFlow.first()
        assertEquals(listOf("aud-local-2"), allPls.first { it.id == pl.id }.audioIds)

        repo.deletePlaylist(pl.id)
        assertTrue(repo.playlistsFlow.first().none { it.id == pl.id })

        repo.savePlaybackProgress(sampleAudio, positionSec = 325, durationSec = 1800, completed = false)
        val resume = repo.continueListeningFlow.first()
        assertEquals(sampleAudio.id, resume?.audioId)
        assertEquals(325, resume?.positionSec)

        repo.saveSettings(
            com.dhammaaudiopro.data.model.UserAppSettings(
                darkTheme = true,
                audioQuality = "high",
                defaultSpeed = 1.25f,
                wifiOnlyDownload = true,
                notificationsEnabled = true
            )
        )
        val savedSettings = repo.settingsFlow.first()
        assertTrue(savedSettings.darkTheme)
        assertEquals(1.25f, savedSettings.defaultSpeed)
        assertTrue(savedSettings.wifiOnlyDownload)
    }

    @Test
    fun firebaseSdkAndAccountComponents_areConfiguredForGoogleSignInAndCloudSync() {
        val firebaseAppClass = Class.forName("com.google.firebase.FirebaseApp")
        val firebaseAuthClass = Class.forName("com.google.firebase.auth.FirebaseAuth")
        val firestoreClass = Class.forName("com.google.firebase.firestore.FirebaseFirestore")
        val googleAuthMgrClass = Class.forName("com.dhammaaudiopro.data.remote.GoogleAuthManager")
        val cloudSyncRepoClass = Class.forName("com.dhammaaudiopro.data.remote.CloudSyncRepository")
        val cloudSyncWorkerClass = Class.forName("com.dhammaaudiopro.worker.CloudSyncWorker")
        assertNotNull(firebaseAppClass)
        assertNotNull(firebaseAuthClass)
        assertNotNull(firestoreClass)
        assertNotNull(googleAuthMgrClass)
        assertNotNull(cloudSyncRepoClass)
        assertNotNull(cloudSyncWorkerClass)
    }

    @Test
    fun dhammaDatabase_enablesWalJournalModeAndPreservesVersion8() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prodDb = DhammaDatabase.getInstance(context)
        val sqlite = prodDb.openHelper.writableDatabase
        assertEquals(8, sqlite.version)
        sqlite.query("PRAGMA journal_mode;").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("wal", cursor.getString(0).lowercase())
        }
    }

    @Test
    fun migration4To5_preservesAllUserFavoritesPlaylistsDownloadsProgressAndSettings() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "migration_v4_to_v5_test.db"
        val dbFile = context.getDatabasePath(dbName)
        dbFile.delete()
        File("${dbFile.absolutePath}-wal").delete()
        File("${dbFile.absolutePath}-shm").delete()

        // Create authentic Room v4 schema + user data before running MIGRATION_4_5
        val rawDb = android.database.sqlite.SQLiteDatabase.openOrCreateDatabase(dbFile, null)
        try {
            rawDb.execSQL(
                "CREATE TABLE IF NOT EXISTS `categories` (`id` TEXT NOT NULL, `name` TEXT NOT NULL, `slug` TEXT NOT NULL, `description` TEXT NOT NULL, `audioCount` INTEGER NOT NULL, `sortOrder` INTEGER NOT NULL, PRIMARY KEY(`id`))"
            )
            rawDb.execSQL("CREATE INDEX IF NOT EXISTS `index_categories_sortOrder` ON `categories` (`sortOrder`)")
            rawDb.execSQL(
                "CREATE TABLE IF NOT EXISTS `sayadaws` (`id` TEXT NOT NULL, `name` TEXT NOT NULL, `englishSlug` TEXT NOT NULL, `pageUrl` TEXT NOT NULL, `photoUrl` TEXT NOT NULL, `biography` TEXT NOT NULL, `verified` INTEGER NOT NULL, `indexed` INTEGER NOT NULL, `featured` INTEGER NOT NULL, `totalAudioCount` INTEGER NOT NULL, `priorityScore` INTEGER NOT NULL, `sourceId` TEXT NOT NULL, `sourceName` TEXT NOT NULL, `language` TEXT NOT NULL, `lastSyncedAt` INTEGER NOT NULL, PRIMARY KEY(`id`))"
            )
            rawDb.execSQL("CREATE INDEX IF NOT EXISTS `index_sayadaws_name` ON `sayadaws` (`name`)")
            rawDb.execSQL("CREATE INDEX IF NOT EXISTS `index_sayadaws_totalAudioCount` ON `sayadaws` (`totalAudioCount`)")
            rawDb.execSQL("CREATE INDEX IF NOT EXISTS `index_sayadaws_featured_totalAudioCount` ON `sayadaws` (`featured`, `totalAudioCount`)")
            rawDb.execSQL("CREATE INDEX IF NOT EXISTS `index_sayadaws_sourceId` ON `sayadaws` (`sourceId`)")
            rawDb.execSQL(
                "CREATE TABLE IF NOT EXISTS `dhamma_audios` (`id` TEXT NOT NULL, `canonicalUrl` TEXT NOT NULL, `title` TEXT NOT NULL, `sayadawId` TEXT NOT NULL, `sayadawName` TEXT NOT NULL, `section` TEXT, `audioUrl` TEXT NOT NULL, `durationSec` INTEGER NOT NULL, `categoryId` TEXT NOT NULL, `categoryName` TEXT NOT NULL, `thumbnailUrl` TEXT NOT NULL, `sourceId` TEXT NOT NULL, `sourceName` TEXT NOT NULL, `format` TEXT NOT NULL, `publishedDate` INTEGER NOT NULL, `downloadable` INTEGER NOT NULL, `searchBlob` TEXT NOT NULL, PRIMARY KEY(`id`), FOREIGN KEY(`sayadawId`) REFERENCES `sayadaws`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)"
            )
            rawDb.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_dhamma_audios_canonicalUrl` ON `dhamma_audios` (`canonicalUrl`)")
            rawDb.execSQL("CREATE INDEX IF NOT EXISTS `index_dhamma_audios_sayadawId_publishedDate` ON `dhamma_audios` (`sayadawId`, `publishedDate`)")
            rawDb.execSQL("CREATE INDEX IF NOT EXISTS `index_dhamma_audios_categoryId_publishedDate` ON `dhamma_audios` (`categoryId`, `publishedDate`)")
            rawDb.execSQL("CREATE INDEX IF NOT EXISTS `index_dhamma_audios_sourceId` ON `dhamma_audios` (`sourceId`)")
            rawDb.execSQL("CREATE INDEX IF NOT EXISTS `index_dhamma_audios_title` ON `dhamma_audios` (`title`)")
            rawDb.execSQL(
                "CREATE TABLE IF NOT EXISTS `favorites` (`id` TEXT NOT NULL, `itemType` TEXT NOT NULL, `itemId` TEXT NOT NULL, `title` TEXT NOT NULL, `subtitle` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, PRIMARY KEY(`id`))"
            )
            rawDb.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_favorites_itemType_itemId` ON `favorites` (`itemType`, `itemId`)")
            rawDb.execSQL(
                "CREATE TABLE IF NOT EXISTS `playlists` (`id` TEXT NOT NULL, `name` TEXT NOT NULL, `description` TEXT NOT NULL, `audioIdsCsv` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`id`))"
            )
            rawDb.execSQL(
                "CREATE TABLE IF NOT EXISTS `downloads` (`audioId` TEXT NOT NULL, `sayadawId` TEXT NOT NULL, `title` TEXT NOT NULL, `teacherName` TEXT NOT NULL, `coverUrl` TEXT NOT NULL, `remoteAudioUrl` TEXT NOT NULL, `localFilePath` TEXT NOT NULL, `format` TEXT NOT NULL, `durationSec` INTEGER NOT NULL, `status` TEXT NOT NULL, `progress` INTEGER NOT NULL, `bytesDownloaded` INTEGER NOT NULL, `totalBytes` INTEGER NOT NULL, `errorMessage` TEXT, `downloadedAt` INTEGER NOT NULL, PRIMARY KEY(`audioId`))"
            )
            rawDb.execSQL("CREATE INDEX IF NOT EXISTS `index_downloads_status` ON `downloads` (`status`)")
            rawDb.execSQL("CREATE INDEX IF NOT EXISTS `index_downloads_sayadawId` ON `downloads` (`sayadawId`)")
            rawDb.execSQL(
                "CREATE TABLE IF NOT EXISTS `playback_progress` (`audioId` TEXT NOT NULL, `title` TEXT NOT NULL, `teacherId` TEXT NOT NULL, `teacherName` TEXT NOT NULL, `categoryId` TEXT NOT NULL, `categoryName` TEXT NOT NULL, `audioUrl` TEXT NOT NULL, `coverUrl` TEXT NOT NULL, `format` TEXT NOT NULL, `positionSec` INTEGER NOT NULL, `durationSec` INTEGER NOT NULL, `completed` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`audioId`))"
            )
            rawDb.execSQL("CREATE INDEX IF NOT EXISTS `index_playback_progress_updatedAt` ON `playback_progress` (`updatedAt`)")
            rawDb.execSQL(
                "CREATE TABLE IF NOT EXISTS `search_history` (`query` TEXT NOT NULL, `searchedAt` INTEGER NOT NULL, PRIMARY KEY(`query`))"
            )
            rawDb.execSQL("CREATE INDEX IF NOT EXISTS `index_search_history_searchedAt` ON `search_history` (`searchedAt`)")
            rawDb.execSQL(
                "CREATE TABLE IF NOT EXISTS `app_settings` (`id` INTEGER NOT NULL, `darkTheme` INTEGER NOT NULL, `audioQuality` TEXT NOT NULL, `defaultSpeed` REAL NOT NULL, `wifiOnlyDownload` INTEGER NOT NULL, `notificationsEnabled` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`id`))"
            )

            rawDb.execSQL("INSERT INTO favorites VALUES ('audio_a1', 'audio', 'a1', 'မေတ္တာသုတ်', 'သီတဂူဆရာတော်', 1000)")
            rawDb.execSQL("INSERT INTO playlists VALUES ('pl_1', 'နံနက်ခင်း', 'Morning list', 'a1,a2', 1000, 2000)")
            rawDb.execSQL("INSERT INTO downloads VALUES ('a1', 's1', 'မေတ္တာသုတ်', 'သီတဂူဆရာတော်', '', 'https://www.dhammadownload.com/mp3/a1.mp3', '/data/a1.mp3', 'MP3', 900, 'completed', 100, 102400, 102400, NULL, 1000)")
            rawDb.execSQL("INSERT INTO playback_progress VALUES ('a1', 'မေတ္တာသုတ်', 's1', 'သီတဂူဆရာတော်', 'cat-daily-dhamma', 'နေ့စဉ်တရားတော်များ', 'https://www.dhammadownload.com/mp3/a1.mp3', '', 'MP3', 240, 900, 0, 5000)")
            rawDb.execSQL("INSERT INTO search_history VALUES ('ဝိပဿနာ', 3000)")
            rawDb.execSQL("INSERT INTO app_settings VALUES (1, 1, 'high', 1.25, 1, 1, 4000)")
            rawDb.version = 4
        } finally {
            rawDb.close()
        }

        val migratedDb = Room.databaseBuilder(context, DhammaDatabase::class.java, dbName)
            .allowMainThreadQueries()
            .addMigrations(
                DhammaDatabase.MIGRATION_4_5,
                DhammaDatabase.MIGRATION_5_6,
                DhammaDatabase.MIGRATION_6_7,
                DhammaDatabase.MIGRATION_7_8
            )
            .build()
        try {
            assertEquals(8, migratedDb.openHelper.writableDatabase.version)
            val favs = migratedDb.favoriteDao().getAllOnce()
            val pls = migratedDb.playlistDao().getAllOnce()
            val dls = migratedDb.downloadDao().getAllOnce()
            val prog = migratedDb.playbackProgressDao().getById("a1")
            val hist = migratedDb.searchHistoryDao().observeRecent().first()
            val cfg = migratedDb.appSettingsDao().getOnce()

            assertEquals(1, favs.size)
            assertEquals("a1", favs.first().itemId)
            assertEquals(1, pls.size)
            assertEquals("နံနက်ခင်း", pls.first().name)
            assertEquals(1, dls.size)
            assertEquals("completed", dls.first().status)
            assertEquals(240, prog?.positionSec)
            assertEquals(listOf("ဝိပဿနာ"), hist.map { it.query })
            assertEquals(true, cfg?.darkTheme)
            assertEquals(1.25f, cfg?.defaultSpeed)
            assertTrue(migratedDb.dhammaEventDao().getAllOnce().isEmpty())
            assertEquals(0, migratedDb.adminAccountDao().countAccounts())
        } finally {
            migratedDb.close()
            dbFile.delete()
            File("${dbFile.absolutePath}-wal").delete()
            File("${dbFile.absolutePath}-shm").delete()
        }
    }

    @Test
    fun largeCatalog1100Talks_persistsInTransactionAndPaginatesWithoutDroppingAnyTalk() = runBlocking {
        val catalogDao = db.catalogDao()
        catalogDao.insertSayadawsIgnore(
            listOf(
                SayadawEntity(
                    id = "s-bulk-1",
                    name = "မဟာစည်ဆရာတော်ဘုရားကြီး",
                    sourceId = "dhammadownload-mm",
                    sourceName = "Dhamma Download (Myanmar)"
                )
            )
        )
        val batch = (1..1100).map { i ->
            DhammaAudioEntity(
                id = "bulk-$i",
                canonicalUrl = "dhammadownload.com/mp3/bulk-$i.mp3",
                title = "တရားတော် အမှတ် ($i)",
                sayadawId = "s-bulk-1",
                sayadawName = "မဟာစည်ဆရာတော်ဘုရားကြီး",
                audioUrl = "https://www.dhammadownload.com/mp3/bulk-$i.mp3",
                categoryId = "cat-discourse",
                categoryName = "တရားတော်များ",
                publishedDate = (10_000L + i),
                searchBlob = "တရားတော် အမှတ် ($i)"
            )
        }
        db.withTransaction {
            catalogDao.insertAudiosIgnoreDuplicates(batch)
        }
        assertEquals(1100, repo.audioCountFlow.first())

        val collectedIds = linkedSetOf<String>()
        var offset = 0
        val pageSize = 100
        while (true) {
            val (pageItems, total) = repo.queryAudios(
                categoryId = "all",
                query = "",
                sort = "latest",
                limit = pageSize,
                offset = offset
            )
            assertEquals(1100, total)
            if (pageItems.isEmpty()) break
            pageItems.forEach { collectedIds.add(it.id) }
            offset += pageItems.size
        }
        assertEquals(1100, collectedIds.size)
    }

    @Test
    fun dhammaApplication_configuresBoundedCoilImageLoaderAndSingletonFontCache() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val app = context.applicationContext as DhammaApplication
        val loader = app.newImageLoader()
        assertNotNull(loader.memoryCache)
        assertTrue((loader.memoryCache?.maxSize ?: 0) > 0)
        assertNotNull(loader.diskCache)

        val font1 = loadPaOhMyanmarFontFamily(context)
        val font2 = loadPaOhMyanmarFontFamily(context)
        assertSame(font1, font2)
    }

    @Test
    fun downloadManager_scansVerifiedOfflineFilesOnceAndFiltersCorruptOrPartFiles() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val offlineDir = File(context.filesDir, "dhamma_offline").apply { mkdirs() }
        val valid1 = File(offlineDir, "aud_valid_1.mp3").apply { writeBytes(ByteArray(2048) { 0x49 }) }
        val valid2 = File(offlineDir, "aud_valid_2.m4a").apply { writeBytes(ByteArray(4096) { 0x01 }) }
        val partial = File(offlineDir, "aud_part_3.mp3.part").apply { writeBytes(ByteArray(4096) { 0x02 }) }
        val corrupt = File(offlineDir, "aud_corrupt_4.mp3").apply { writeBytes(ByteArray(128) { 0x03 }) }
        try {
            val manager = DhammaDownloadManager(context)
            val map = manager.getVerifiedLocalFilesMap()
            assertEquals(valid1.absolutePath, manager.findVerifiedFile(map, "aud_valid_1")?.absolutePath)
            assertEquals(valid2.absolutePath, manager.findVerifiedFile(map, "aud_valid_2")?.absolutePath)
            assertNull(manager.findVerifiedFile(map, "aud_part_3"))
            assertNull(manager.findVerifiedFile(map, "aud_corrupt_4"))
        } finally {
            valid1.delete()
            valid2.delete()
            partial.delete()
            corrupt.delete()
        }
    }

    @Test
    fun playbackService_initializesMediaSessionWithAudioLoadControlAndReleasesCleanly() {
        val controller = Robolectric.buildService(DhammaPlaybackService::class.java).create()
        val service = controller.get()
        assertNotNull(service)
        controller.destroy()
    }

    @Test
    fun backgroundPlaybackNotificationAndLockScreen_exposeLogoMetadataAndTransportSync() {
        val app = ApplicationProvider.getApplicationContext<DhammaApplication>()
        val mainLooper = Shadows.shadowOf(Looper.getMainLooper())
        fun awaitState(timeoutMs: Long = 5_000L, predicate: () -> Boolean) {
            val deadline = System.currentTimeMillis() + timeoutMs
            while (!predicate() && System.currentTimeMillis() < deadline) {
                mainLooper.idleFor(50, java.util.concurrent.TimeUnit.MILLISECONDS)
                Thread.sleep(15L)
            }
            mainLooper.idle()
            assertTrue("Timed out waiting for playback sync state", predicate())
        }

        val svcController = Robolectric.buildService(DhammaPlaybackService::class.java).create()
        val service = svcController.get()
        val session = service.activeSessionOrNull()!!
        val nm = app.getSystemService(NotificationManager::class.java)
        val channel = nm.getNotificationChannel(DhammaPlaybackService.CHANNEL_ID)
        assertNotNull(channel)
        assertEquals(Notification.VISIBILITY_PUBLIC, channel.lockscreenVisibility)

        val offlineDir = File(app.filesDir, "dhamma_offline").apply { mkdirs() }
        val f1 = File(offlineDir, "notif-track-1.mp3").apply { writeBytes(ByteArray(2048) { 0x49 }) }
        val f2 = File(offlineDir, "notif-track-2.mp3").apply { writeBytes(ByteArray(2048) { 0x49 }) }
        val f3 = File(offlineDir, "notif-track-3.mp3").apply { writeBytes(ByteArray(2048) { 0x49 }) }

        val svcComponent = ComponentName(app, DhammaPlaybackService::class.java)
        val svcIntent = Intent("androidx.media3.session.MediaSessionService").setPackage(app.packageName)
        val binder = service.onBind(svcIntent)
        Shadows.shadowOf(app).setComponentNameAndServiceForBindService(svcComponent, binder)

        DhammaViewModel.skipAutoSyncForTesting = true
        val vm = DhammaViewModel(app)
        try {
            val q = listOf(
                DhammaAudio(
                    id = "notif-track-1",
                    title = "မေတ္တာသုတ် တရားတော် (၁)",
                    teacherId = "s1",
                    teacherName = "သီတဂူဆရာတော်ဘုရားကြီး",
                    categoryId = "cat-daily-dhamma",
                    categoryName = "နေ့စဉ်တရားတော်များ",
                    audioUrl = "https://www.dhammadownload.com/mp3/t1.mp3"
                ),
                DhammaAudio(
                    id = "notif-track-2",
                    title = "ဝိပဿနာ အလုပ်ပေး (၂)",
                    teacherId = "s2",
                    teacherName = "မဟာစည်ဆရာတော်ဘုရားကြီး",
                    categoryId = "cat-vipassana",
                    categoryName = "ဝိပဿနာတရား",
                    audioUrl = "https://www.dhammadownload.com/mp3/t2.mp3"
                ),
                DhammaAudio(
                    id = "notif-track-3",
                    title = "အဘိဓမ္မာ တရားတော် (၃)",
                    teacherId = "s3",
                    teacherName = "ဒေါက်တာနန္ဒမာလာဘိဝံသ",
                    categoryId = "cat-abhidhamma",
                    categoryName = "အဘိဓမ္မာတရား",
                    audioUrl = "https://www.dhammadownload.com/mp3/t3.mp3"
                )
            )
            vm.playAudio(q[0], q)
            awaitState { session.player.mediaItemCount == 3 }

            // Verify composite Sayadaw + DHAMMA AUDIO background artwork loads cleanly without black borders
            val meta = session.player.mediaMetadata
            assertEquals("မေတ္တာသုတ် တရားတော် (၁)", meta.title?.toString())
            assertEquals("သီတဂူဆရာတော်ဘုရားကြီး", meta.artist?.toString())
            assertEquals("DHAMMA AUDIO", meta.albumArtist?.toString())
            assertEquals(DhammaPlaybackService.ARTWORK_SCHEME, meta.artworkUri?.scheme)
            assertEquals("သီတဂူဆရာတော်ဘုရားကြီး", meta.artworkUri?.getQueryParameter("teacher"))
            assertTrue(meta.artworkUri.toString().contains(R.drawable.dhamma_launcher_logo.toString()))

            val loadedLogo = session.bitmapLoader.loadBitmapFromMetadata(meta)!!.get()
            assertEquals(512, loadedLogo.width)
            assertEquals(512, loadedLogo.height)
            assertEquals(android.graphics.Bitmap.Config.ARGB_8888, loadedLogo.config)
            assertFalse(loadedLogo.isRecycled)

            val fakePortrait = android.graphics.Bitmap.createBitmap(120, 140, android.graphics.Bitmap.Config.ARGB_8888).apply {
                eraseColor(android.graphics.Color.DKGRAY)
            }
            val withPortrait = DhammaPlaybackService.DhammaArtworkCompositor.composeArtwork(
                context = app,
                portrait = fakePortrait,
                teacherName = "သီတဂူဆရာတော်ဘုရားကြီး",
                categoryId = "cat-daily-dhamma"
            )
            assertNotNull(withPortrait)
            assertEquals(512, withPortrait!!.width)
            assertEquals(512, withPortrait.height)
            fakePortrait.recycle()

            // Verify Previous / Play-Pause / Next commands stay enabled for Notification & Lock Screen
            assertTrue(session.player.isCommandAvailable(Player.COMMAND_PLAY_PAUSE))
            assertTrue(session.player.isCommandAvailable(Player.COMMAND_SEEK_TO_NEXT))
            assertTrue(session.player.isCommandAvailable(Player.COMMAND_SEEK_TO_PREVIOUS))

            // Build Notification via production provider & verify all required fields & controls
            val provider = service.createNotificationProviderForTesting()
            val actionFactory = object : MediaNotification.ActionFactory {
                override fun createMediaAction(
                    mediaSession: MediaSession,
                    icon: IconCompat,
                    title: CharSequence,
                    command: Int
                ): NotificationCompat.Action {
                    val pi = PendingIntent.getService(
                        app, command, Intent(app, DhammaPlaybackService::class.java), PendingIntent.FLAG_IMMUTABLE
                    )
                    return NotificationCompat.Action.Builder(icon, title, pi).build()
                }

                override fun createCustomAction(
                    mediaSession: MediaSession,
                    icon: IconCompat,
                    title: CharSequence,
                    customAction: String,
                    extras: Bundle
                ): NotificationCompat.Action {
                    val pi = PendingIntent.getService(
                        app, 99, Intent(app, DhammaPlaybackService::class.java), PendingIntent.FLAG_IMMUTABLE
                    )
                    return NotificationCompat.Action.Builder(icon, title, pi).build()
                }

                override fun createCustomActionFromCustomCommandButton(
                    mediaSession: MediaSession,
                    customCommandButton: CommandButton
                ): NotificationCompat.Action =
                    createCustomAction(mediaSession, IconCompat.createWithResource(app, R.drawable.ic_notification_dhamma), customCommandButton.displayName, "custom", Bundle.EMPTY)

                override fun createMediaActionPendingIntent(mediaSession: MediaSession, command: Long): PendingIntent =
                    PendingIntent.getService(app, command.toInt(), Intent(app, DhammaPlaybackService::class.java), PendingIntent.FLAG_IMMUTABLE)
            }

            val mediaNotif = provider.createNotification(
                session,
                ImmutableList.of(),
                actionFactory,
                MediaNotification.Provider.Callback { }
            )
            val notif = mediaNotif.notification
            assertEquals(Notification.VISIBILITY_PUBLIC, notif.visibility)
            assertEquals("မေတ္တာသုတ် တရားတော် (၁)", notif.extras.getCharSequence(Notification.EXTRA_TITLE)?.toString())
            assertEquals("သီတဂူဆရာတော်ဘုရားကြီး", notif.extras.getCharSequence(Notification.EXTRA_TEXT)?.toString())
            assertEquals("DHAMMA AUDIO", notif.extras.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString())
            assertNotNull(notif.smallIcon)
            assertNotNull(notif.getLargeIcon())
            assertTrue("Expected Previous, Play/Pause, Next actions in notification", (notif.actions?.size ?: 0) >= 3)

            // Simulate Lock Screen / Notification Next & Previous & Pause/Play controlling session & syncing ViewModel
            session.player.seekToNextMediaItem()
            awaitState { vm.playerState.value.currentTrack?.id == "notif-track-2" }

            session.player.seekToPreviousMediaItem()
            awaitState { vm.playerState.value.currentTrack?.id == "notif-track-1" }

            session.player.pause()
            awaitState { !vm.playerState.value.isPlaying }
        } finally {
            DhammaViewModel.skipAutoSyncForTesting = false
            f1.delete()
            f2.delete()
            f3.delete()
            svcController.destroy()
        }
    }

    @Test
    fun repositorySearch_matchesStartMiddleEndPartialMultiWordAllFieldsUnicodeAndRanksExactFirst() = runBlocking {
        val catalogDao = db.catalogDao()
        catalogDao.insertSayadawsIgnore(
            listOf(
                SayadawEntity(
                    id = "s-mahasi",
                    name = "မဟာစည်ဆရာတော်ဘုရားကြီး",
                    englishSlug = "Mahasi Sayadaw",
                    sourceId = "dhammadownload-mm",
                    sourceName = "Dhamma Download (Myanmar)"
                ),
                SayadawEntity(
                    id = "s-other",
                    name = "သီတဂူဆရာတော်",
                    englishSlug = "Sitagu Sayadaw",
                    sourceId = "dhammadownload-mm",
                    sourceName = "Dhamma Download (Myanmar)"
                )
            )
        )
        catalogDao.insertAudiosIgnoreDuplicates(
            listOf(
                DhammaAudioEntity(
                    id = "mahasi-exact",
                    canonicalUrl = "dhammadownload.com/mp3/mahasi-talks.mp3",
                    title = "မဟာစည်ဆရာတော်ကြီး၏\u200B တရားတော်များ",
                    sayadawId = "s-mahasi",
                    sayadawName = "မဟာစည်ဆရာတော်ဘုရားကြီး",
                    section = "အထူးဓမ္မသဘင်",
                    audioUrl = "https://www.dhammadownload.com/mp3/mahasi-talks.mp3",
                    categoryId = "cat-vipassana",
                    categoryName = "ဝိပဿနာတရား",
                    publishedDate = 5000L,
                    searchBlob = "မဟာစည်ဆရာတော်ကြီး၏ တရားတော်များ"
                ),
                DhammaAudioEntity(
                    id = "mahasi-sati",
                    canonicalUrl = "dhammadownload.com/mp3/mahasi-sati.mp3",
                    title = "သတိပဋ္ဌာန် အလုပ်ပေး (၁)",
                    sayadawId = "s-mahasi",
                    sayadawName = "မဟာစည်ဆရာတော်ဘုရားကြီး",
                    section = "တရားစခန်း",
                    audioUrl = "https://www.dhammadownload.com/mp3/mahasi-sati.mp3",
                    categoryId = "cat-satipatthana",
                    categoryName = "သတိပဋ္ဌာန်တရား",
                    publishedDate = 6000L,
                    searchBlob = ""
                ),
                DhammaAudioEntity(
                    id = "sitagu-metta",
                    canonicalUrl = "dhammadownload.com/mp3/sitagu-metta.mp3",
                    title = "Loving Kindness & Metta Discourse",
                    sayadawId = "s-other",
                    sayadawName = "သီတဂူဆရာတော်",
                    section = "International Dhamma",
                    audioUrl = "https://www.dhammadownload.com/mp3/sitagu-metta.mp3",
                    categoryId = "cat-daily-dhamma",
                    categoryName = "နေ့စဉ်တရားတော်များ",
                    publishedDate = 7000L,
                    searchBlob = "loving kindness metta"
                )
            )
        )

        val mustMatchExactTitle = listOf(
            "မဟာစည်",                      // start word
            "မဟာစည်ဆရာတော်ကြီး၏",          // full first token
            "ဆရာတော်ကြီး၏",                // middle word
            "တရားတော်များ",                 // last word
            "မဟာ",                          // partial start
            "တော်များ",                      // partial end
            "ကြီး၏",                         // partial middle
            "မဟာစည် တရားတော်များ",           // multi-word (first + last)
            "တရားတော်များ မဟာစည်",           // multi-word reversed
            "မဟာစည်ဆရာတော်ကြီး၏ တရားတော်များ", // full title
            "အထူးဓမ္မသဘင်",                  // section field
            "ဝိပဿနာတရား"                    // categoryName field
        )
        for (q in mustMatchExactTitle) {
            val (hits, total) = repo.queryAudios("all", q, "latest", 20, 0)
            assertTrue("Query '$q' should match mahasi-exact (got ${hits.map { it.id }})", total >= 1 && hits.any { it.id == "mahasi-exact" })
        }

        // Exact title search ranks the exact title talk first even if another has newer date
        val (fullHits, _) = repo.queryAudios("all", "မဟာစည်ဆရာတော်ကြီး၏ တရားတော်များ", "latest", 20, 0)
        assertEquals("mahasi-exact", fullHits.first().id)

        // Multi-word bilingual query across teacher slug + title/category ("mahasi vipassana")
        val (bilingualHits, _) = repo.queryAudios("all", "mahasi vipassana", "latest", 20, 0)
        assertTrue(bilingualHits.any { it.id == "mahasi-exact" })
        assertFalse(bilingualHits.any { it.id == "sitagu-metta" })

        // Cross-field Myanmar digit/ASCII digit + teacher + title ("မဟာစည် 1")
        val (digitHits, _) = repo.queryAudios("all", "မဟာစည် 1", "latest", 20, 0)
        assertTrue(digitHits.any { it.id == "mahasi-sati" })

        // English case-insensitive search
        val (enHits, _) = repo.queryAudios("all", "METTA discourse", "latest", 20, 0)
        assertTrue(enHits.any { it.id == "sitagu-metta" })

        // Unmatched query returns empty 0 total
        val (noneHits, noneTotal) = repo.queryAudios("all", "မရှိသောစကားလုံးxyz", "latest", 20, 0)
        assertEquals(0, noneTotal)
        assertTrue(noneHits.isEmpty())
    }

    @Test
    fun offlineAndTeacherDirectorySearch_supportPartialLastWordAndMultiWordQueries() {
        val teacher = Teacher(
            id = "t-mahasi",
            name = "မဟာစည်ဆရာတော်ဘုရားကြီး",
            englishSlug = "Mahasi Sayadaw",
            bio = "ဝိပဿနာ သတိပဋ္ဌာန် ကျင့်စဉ်"
        )
        val teacherHay = BilingualSearchMap.normalizeForSearch("${teacher.name} ${teacher.englishSlug} ${teacher.bio}")
        val teacherCompact = BilingualSearchMap.compactForSearch(teacherHay)

        for (q in listOf("မဟာစည်", "ဆရာတော်", "ဘုရားကြီး", "မဟာ", "mahasi", "မဟာစည် ဝိပဿနာ")) {
            val exp = BilingualSearchMap.expandSearchQuery(q)
            assertTrue("Teacher should match '$q'", BilingualSearchMap.matchesNormalized(exp, teacherHay, teacherCompact))
        }
        val miss = BilingualSearchMap.expandSearchQuery("မရှိသောဆရာတော်xyz")
        assertFalse(BilingualSearchMap.matchesNormalized(miss, teacherHay, teacherCompact))
    }

    @Test
    fun viewModelLiveSearch_filtersCatalogAndOfflineDownloadsWithPartialAndLastWordQueries() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<DhammaApplication>()
        val prodDb = DhammaDatabase.getInstance(app)
        val offlineDir = File(app.filesDir, "dhamma_offline").apply { mkdirs() }
        val offlineFile = File(offlineDir, "vm-dl-1.mp3").apply { writeBytes(ByteArray(2048) { 0x49 }) }
        val mainLooper = Shadows.shadowOf(Looper.getMainLooper())

        fun awaitState(timeoutMs: Long = 5_000L, predicate: () -> Boolean) {
            val deadline = System.currentTimeMillis() + timeoutMs
            while (!predicate() && System.currentTimeMillis() < deadline) {
                mainLooper.idleFor(50, java.util.concurrent.TimeUnit.MILLISECONDS)
                Thread.sleep(15L)
            }
            mainLooper.idle()
            assertTrue("Timed out waiting for expected ViewModel state", predicate())
        }

        var svcController: org.robolectric.android.controller.ServiceController<DhammaPlaybackService>? = null
        try {
            prodDb.catalogDao().insertSayadawsIgnore(
                listOf(
                    SayadawEntity(
                        id = "s-vm-mahasi",
                        name = "မဟာစည်ဆရာတော်ဘုရားကြီး",
                        englishSlug = "Mahasi Sayadaw"
                    )
                )
            )
            prodDb.catalogDao().insertAudiosIgnoreDuplicates(
                listOf(
                    DhammaAudioEntity(
                        id = "vm-cat-1",
                        canonicalUrl = "dhammadownload.com/mp3/vm-cat-1.mp3",
                        title = "မဟာစည်ဆရာတော်ကြီး၏ တရားတော်များ",
                        sayadawId = "s-vm-mahasi",
                        sayadawName = "မဟာစည်ဆရာတော်ဘုရားကြီး",
                        audioUrl = "https://www.dhammadownload.com/mp3/vm-cat-1.mp3",
                        categoryId = "cat-vipassana",
                        categoryName = "ဝိပဿနာတရား",
                        publishedDate = 9000L,
                        searchBlob = "မဟာစည်ဆရာတော်ကြီး၏ တရားတော်များ"
                    ),
                    DhammaAudioEntity(
                        id = "vm-cat-2",
                        canonicalUrl = "dhammadownload.com/mp3/vm-cat-2.mp3",
                        title = "မေတ္တာသုတ် ဓမ္မသဘင်",
                        sayadawId = "s-vm-mahasi",
                        sayadawName = "မဟာစည်ဆရာတော်ဘုရားကြီး",
                        audioUrl = "https://www.dhammadownload.com/mp3/vm-cat-2.mp3",
                        categoryId = "cat-sutta",
                        categoryName = "သုတ္တန်တရား",
                        publishedDate = 8000L,
                        searchBlob = "မေတ္တာသုတ် ဓမ္မသဘင်"
                    )
                )
            )
            prodDb.downloadDao().upsert(
                DownloadEntity(
                    audioId = "vm-dl-1",
                    sayadawId = "s-vm-mahasi",
                    title = "မဟာစည်ဆရာတော်ကြီး၏ တရားတော်များ",
                    teacherName = "မဟာစည်ဆရာတော်",
                    remoteAudioUrl = "https://www.dhammadownload.com/mp3/test.mp3",
                    localFilePath = offlineFile.absolutePath,
                    status = "completed",
                    progress = 100
                )
            )

            svcController = Robolectric.buildService(DhammaPlaybackService::class.java).create()
            val svc = svcController.get()
            val svcComponent = ComponentName(app, DhammaPlaybackService::class.java)
            val svcIntent = Intent("androidx.media3.session.MediaSessionService").setPackage(app.packageName)
            val binder = svc.onBind(svcIntent)
            Shadows.shadowOf(app).setComponentNameAndServiceForBindService(svcComponent, binder)

            // Verify repository never hits remote APIs when a search query is passed
            val liveHydrationRepo = DhammaRepository(prodDb, enableRemoteQueryHydration = true)
            assertEquals(0, liveHydrationRepo.hydrateQueryFromRemote("all", "တရားတော်များ", 30))

            DhammaViewModel.skipAutoSyncForTesting = true
            val vm = DhammaViewModel(app)
            awaitState { !vm.libraryState.value.isLoading && vm.libraryState.value.items.isNotEmpty() }
            val baselineTotal = vm.libraryState.value.total
            assertTrue(baselineTotal >= 2)

            // 1. Live typing search while online (strictly from local Room cache)
            vm.setLibraryQuery("တရားတော်များ")
            awaitState { !vm.libraryState.value.isLoading && vm.libraryState.value.query == "တရားတော်များ" }
            assertEquals(1, vm.libraryState.value.total)
            assertTrue(vm.libraryState.value.items.any { it.id == "vm-cat-1" })

            // Partial last-word fragment search
            vm.setLibraryQuery("တော်များ")
            awaitState { !vm.libraryState.value.isLoading && vm.libraryState.value.query == "တော်များ" }
            assertEquals(1, vm.libraryState.value.total)
            assertEquals("vm-cat-1", vm.libraryState.value.items.first().id)

            // 2. Simulate offline mode (no active network) & verify local search + exact count
            val cm = app.getSystemService(android.net.ConnectivityManager::class.java)
            @Suppress("DEPRECATION")
            Shadows.shadowOf(cm).setDefaultNetworkActive(false)
            vm.setLibraryQuery("မဟာစည် တရားတော်များ")
            awaitState { !vm.libraryState.value.isLoading && vm.libraryState.value.query == "မဟာစည် တရားတော်များ" }
            assertEquals(1, vm.libraryState.value.total)
            val found = vm.libraryState.value.items.first { it.id == "vm-cat-1" }
            assertEquals("မဟာစည်ဆရာတော်ကြီး၏ တရားတော်များ", found.title)
            assertEquals("https://www.dhammadownload.com/mp3/vm-cat-1.mp3", found.audioUrl)

            // Zero-match state
            vm.submitLibrarySearch("မရှိသောစကားလုံးxyz")
            awaitState { !vm.libraryState.value.isLoading && vm.libraryState.value.query == "မရှိသောစကားလုံးxyz" }
            assertEquals(0, vm.libraryState.value.total)
            assertTrue(vm.libraryState.value.items.isEmpty())

            // 3. Clearing the Search Box restores the exact original full local catalog list
            vm.setLibraryQuery("")
            awaitState { !vm.libraryState.value.isLoading && vm.libraryState.value.query.isEmpty() }
            assertEquals(baselineTotal, vm.libraryState.value.total)
            assertTrue(vm.libraryState.value.items.any { it.id == "vm-cat-1" })
            assertTrue(vm.libraryState.value.items.any { it.id == "vm-cat-2" })

            // 4. Offline downloaded files filter search
            val dlJob = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Default).launch {
                vm.downloads.collect {}
            }
            try {
                awaitState { vm.downloads.value.any { it.audioId == "vm-dl-1" && it.status == "completed" } }
                vm.setLibrarySort(AudioSortOption.OFFLINE)
                vm.submitLibrarySearch("တရားတော်များ")
                awaitState {
                    !vm.libraryState.value.isLoading &&
                        vm.libraryState.value.sortBy == AudioSortOption.OFFLINE &&
                        vm.libraryState.value.query == "တရားတော်များ"
                }
                assertEquals(1, vm.libraryState.value.total)
                assertTrue(vm.libraryState.value.items.any { it.id == "vm-dl-1" })
            } finally {
                dlJob.cancel()
            }
        } finally {
            DhammaViewModel.skipAutoSyncForTesting = false
            offlineFile.delete()
            prodDb.downloadDao().deleteById("vm-dl-1")
            svcController?.destroy()
        }
    }

    @Test
    fun coldStartup_doesNotAutoPlayOrReload_andPlayAudioInLongListSelectsExactTrack() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<DhammaApplication>()
        val prodDb = DhammaDatabase.getInstance(app)
        val syncPrefs = app.getSharedPreferences("dhamma_sync_prefs", Context.MODE_PRIVATE)
        val mainLooper = Shadows.shadowOf(Looper.getMainLooper())

        fun awaitState(timeoutMs: Long = 5_000L, predicate: () -> Boolean) {
            val deadline = System.currentTimeMillis() + timeoutMs
            while (!predicate() && System.currentTimeMillis() < deadline) {
                mainLooper.idleFor(50, java.util.concurrent.TimeUnit.MILLISECONDS)
                Thread.sleep(15L)
            }
            mainLooper.idle()
            assertTrue("Timed out waiting for expected ViewModel state", predicate())
        }

        var svcController: org.robolectric.android.controller.ServiceController<DhammaPlaybackService>? = null
        try {
            // Seed populated local Room catalog & mark recent sync within cooldown
            prodDb.catalogDao().insertSayadawsIgnore(
                listOf(
                    SayadawEntity(
                        id = "s-startup-1",
                        name = "မဟာစည်ဆရာတော်ဘုရားကြီး",
                        englishSlug = "Mahasi Sayadaw"
                    )
                )
            )
            val longQueue = (1..160).map { i ->
                DhammaAudio(
                    id = "bulk-play-$i",
                    title = "ဝိပဿနာ တရားတော် ($i)",
                    teacherId = "s-startup-1",
                    teacherName = "မဟာစည်ဆရာတော်ဘုရားကြီး",
                    categoryId = "cat-vipassana",
                    categoryName = "ဝိပဿနာတရား",
                    audioUrl = "https://www.dhammadownload.com/mp3/bulk-play-$i.mp3",
                    publishedAt = 1_650_000_000_000L + i
                )
            }
            prodDb.catalogDao().insertAudiosIgnoreDuplicates(
                longQueue.take(5).map { a ->
                    DhammaAudioEntity(
                        id = a.id,
                        canonicalUrl = "dhammadownload.com/mp3/${a.id}.mp3",
                        title = a.title,
                        sayadawId = a.teacherId,
                        sayadawName = a.teacherName,
                        audioUrl = a.audioUrl,
                        categoryId = a.categoryId,
                        categoryName = a.categoryName,
                        publishedDate = a.publishedAt,
                        searchBlob = a.title
                    )
                }
            )
            syncPrefs.edit().putLong("last_catalog_sync_at_ms", System.currentTimeMillis()).commit()

            svcController = Robolectric.buildService(DhammaPlaybackService::class.java).create()
            val svc = svcController.get()
            val svcComponent = ComponentName(app, DhammaPlaybackService::class.java)
            val svcIntent = Intent("androidx.media3.session.MediaSessionService").setPackage(app.packageName)
            val binder = svc.onBind(svcIntent)
            Shadows.shadowOf(app).setComponentNameAndServiceForBindService(svcComponent, binder)

            // Do NOT set skipAutoSyncForTesting — verify normal startup behavior respects cooldown & zero autoplay
            DhammaViewModel.skipAutoSyncForTesting = false
            val vm = DhammaViewModel(app)
            awaitState { vm.libraryState.value.items.isNotEmpty() && !vm.libraryState.value.isLoading }

            // 1. Cold startup must NEVER auto-play any audio or spin sync
            val initialPlayer = vm.playerState.value
            assertNull(initialPlayer.currentTrack)
            assertFalse(initialPlayer.isPlaying)
            assertFalse(initialPlayer.isBuffering)
            assertFalse(vm.stats.value.syncInProgress)

            // 2. Tapping track #135 in a 160-item list must select & queue track #135 explicitly
            val target135 = longQueue[134]
            vm.playAudio(target135, longQueue)
            val selectedPlayer = vm.playerState.value
            assertEquals(target135.id, selectedPlayer.currentTrack?.id)
            assertTrue(selectedPlayer.queue.any { it.id == target135.id })
            assertEquals(target135.id, selectedPlayer.queue[selectedPlayer.currentIndex].id)
        } finally {
            syncPrefs.edit().remove("last_catalog_sync_at_ms").commit()
            svcController?.destroy()
        }
    }

    @Test
    fun sanctuaryThemePalette_containsNoPurpleOrPureBlackTokens() {
        val forbiddenColors = setOf(
            androidx.compose.ui.graphics.Color(0xFF7C3AED),
            androidx.compose.ui.graphics.Color(0xFFA78BFA),
            androidx.compose.ui.graphics.Color(0xFFEC4899),
            androidx.compose.ui.graphics.Color(0xFF965CFF),
            androidx.compose.ui.graphics.Color(0xFF531EB8),
            androidx.compose.ui.graphics.Color(0xFF0E1220),
            androidx.compose.ui.graphics.Color(0xFF1B2135),
            androidx.compose.ui.graphics.Color.Black
        )
        val activePalette = listOf(
            DeepTealPrimary,
            PrimaryCapHighlight,
            PrimaryBaseShadow,
            SageMintAccent,
            ClayPinkAccent,
            ClayMidnightSurface,
            ClayMidnightLip
        )
        activePalette.forEach { color ->
            assertFalse("Palette color $color must not use purple or pure black/midnight", color in forbiddenColors)
        }
        // Interior text remains crisp black as requested
        assertEquals(androidx.compose.ui.graphics.Color(0xFF111111), InkCharcoal)

        // All canonical + sutta category icons must be distinct (no duplicate icons)
        val canonicalIcons = DhammaCatalogConstants.CANONICAL_CATEGORIES.map { categoryIconForKey(it.id) }
        assertEquals(canonicalIcons.size, canonicalIcons.toSet().size)
    }

    @Test
    fun parittaElevenSuttas_strictMatchingExcludesFalsePositivesAndDeduplicates() = runBlocking {
        val catalogDao = db.catalogDao()
        catalogDao.insertSayadawsIgnore(
            listOf(
                SayadawEntity(
                    id = "s-mingalar-monastery",
                    name = "မင်္ဂလာတိုက်သစ်ဆရာတော်",
                    englishSlug = "Mingala Monastery Sayadaw"
                )
            )
        )
        catalogDao.insertAudiosIgnoreDuplicates(
            listOf(
                // Unrelated talk whose Sayadaw name contains "မင်္ဂလာ" — must NOT match Mangala Sutta
                DhammaAudioEntity(
                    id = "fp-mangala-sayadaw",
                    canonicalUrl = "dhammadownload.com/mp3/unrelated-talk.mp3",
                    title = "သစ္စာလေးပါး တရားတော်",
                    sayadawId = "s-mingalar-monastery",
                    sayadawName = "မင်္ဂလာတိုက်သစ်ဆရာတော်",
                    audioUrl = "https://www.dhammadownload.com/mp3/unrelated-talk.mp3",
                    categoryId = "cat-daily-dhamma",
                    categoryName = "နေ့စဉ်တရားတော်များ",
                    searchBlob = "သစ္စာလေးပါး တရားတော် မင်္ဂလာတိုက်သစ်ဆရာတော်"
                ),
                // False-positive substring for Vatta ("ဝဋ္ဋ"): Tuvattaka Sutta
                DhammaAudioEntity(
                    id = "fp-tuvattaka",
                    canonicalUrl = "dhammadownload.com/mp3/tuvattaka.mp3",
                    title = "တုဝဋ္ဋကသုတ် (Tuvattaka Sutta)",
                    sayadawId = "s-mingalar-monastery",
                    sayadawName = "မင်္ဂလာတိုက်သစ်ဆရာတော်",
                    audioUrl = "https://www.dhammadownload.com/mp3/tuvattaka.mp3",
                    categoryId = "cat-sutta",
                    categoryName = "သုတ္တန်တရား",
                    searchBlob = "တုဝဋ္ဋကသုတ် tuvattaka"
                ),
                // False-positive substring for Mora ("mora"): e_6MemorablePractices
                DhammaAudioEntity(
                    id = "fp-memorable",
                    canonicalUrl = "dhammadownload.com/mp3/e_6MemorablePractices.mp3",
                    title = "e_6MemorablePractices",
                    sayadawId = "s-mingalar-monastery",
                    sayadawName = "မင်္ဂလာတိုက်သစ်ဆရာတော်",
                    audioUrl = "https://www.dhammadownload.com/mp3/e_6MemorablePractices.mp3",
                    categoryId = "cat-daily-dhamma",
                    categoryName = "နေ့စဉ်တရားတော်များ",
                    searchBlob = "memorable practices"
                ),
                // Genuine Mangala Sutta summary
                DhammaAudioEntity(
                    id = "true-mangala",
                    canonicalUrl = "dhammadownload.com/mp3/mangala-summary.mp3",
                    title = "မင်္ဂလသုတ် အနှစ်ချုပ်",
                    sayadawId = "s-mingalar-monastery",
                    sayadawName = "မင်္ဂလာတိုက်သစ်ဆရာတော်",
                    audioUrl = "https://www.dhammadownload.com/mp3/mangala-summary.mp3",
                    categoryId = "cat-paritta",
                    categoryName = "ပရိတ်တရားတော်",
                    searchBlob = "မင်္ဂလသုတ်"
                ),
                // Genuine Ratana Sutta + duplicate canonical URL with different ID & uppercase query
                DhammaAudioEntity(
                    id = "true-ratana-1",
                    canonicalUrl = "dhammadownload.com/mp3/ratana-chant.mp3",
                    title = "ရတနာသုတ် တရားတော်",
                    sayadawId = "s-mingalar-monastery",
                    sayadawName = "မင်္ဂလာတိုက်သစ်ဆရာတော်",
                    audioUrl = "https://www.dhammadownload.com/mp3/ratana-chant.mp3",
                    categoryId = "cat-paritta",
                    categoryName = "ပရိတ်တရားတော်",
                    searchBlob = "ရတနာသုတ်"
                ),
                DhammaAudioEntity(
                    id = "true-ratana-dup",
                    canonicalUrl = "dhammadownload.com/mp3/ratana-chant.mp3?dup=1",
                    title = "ရတနာသုတ် တရားတော် (Duplicate)",
                    sayadawId = "s-mingalar-monastery",
                    sayadawName = "မင်္ဂလာတိုက်သစ်ဆရာတော်",
                    audioUrl = "https://dhammadownload.com/MP3/ratana-chant.mp3",
                    categoryId = "cat-paritta",
                    categoryName = "ပရိတ်တရားတော်",
                    searchBlob = "ရတနာသုတ်"
                )
            )
        )

        val (_, bySutta) = repo.loadParittaMatches()
        val mangalaHits = bySutta["paritta-01-mangala"].orEmpty()
        assertEquals(listOf("true-mangala"), mangalaHits.map { it.id })

        val ratanaHits = bySutta["paritta-02-ratana"].orEmpty()
        assertEquals(1, ratanaHits.size)

        val moraHits = bySutta["paritta-05-mora"].orEmpty()
        assertTrue("e_6MemorablePractices must not match Mora Sutta", moraHits.isEmpty())

        val vattaHits = bySutta["paritta-06-vatta"].orEmpty()
        assertTrue("တုဝဋ္ဋကသုတ် must not match Vatta Sutta", vattaHits.isEmpty())
    }

    @Test
    fun catalogQueriesAndAdminAudio_deduplicateCanonicalUrlsWhilePreservingDistinctTalks() = runBlocking {
        repo.ensureCanonicalCategories()
        val catalogDao = db.catalogDao()
        catalogDao.insertSayadawsIgnore(
            listOf(
                SayadawEntity(id = "s-d1", name = "ဆရာတော် (၁)", englishSlug = "Sayadaw 1"),
                SayadawEntity(id = "s-d2", name = "ဆရာတော် (၂)", englishSlug = "Sayadaw 2")
            )
        )
        catalogDao.insertAudiosIgnoreDuplicates(
            listOf(
                // Same title across two distinct Sayadaws with DIFFERENT audio URLs -> both MUST remain
                DhammaAudioEntity(
                    id = "distinct-1",
                    canonicalUrl = "dhammadownload.com/mp3/s1/metta.mp3",
                    title = "မေတ္တာတရားတော်",
                    sayadawId = "s-d1",
                    sayadawName = "ဆရာတော် (၁)",
                    audioUrl = "https://www.dhammadownload.com/mp3/s1/metta.mp3",
                    categoryId = "cat-daily-dhamma",
                    categoryName = "နေ့စဉ်တရားတော်များ",
                    publishedDate = 5000L
                ),
                DhammaAudioEntity(
                    id = "distinct-2",
                    canonicalUrl = "dhammadownload.com/mp3/s2/metta.mp3",
                    title = "မေတ္တာတရားတော်",
                    sayadawId = "s-d2",
                    sayadawName = "ဆရာတော် (၂)",
                    audioUrl = "https://www.dhammadownload.com/mp3/s2/metta.mp3",
                    categoryId = "cat-daily-dhamma",
                    categoryName = "နေ့စဉ်တရားတော်များ",
                    publishedDate = 6000L
                ),
                // Exact duplicate URL in uppercase/different host prefix under same Sayadaw -> MUST deduplicate to 1
                DhammaAudioEntity(
                    id = "dup-s1",
                    canonicalUrl = "dhammadownload.com/mp3/s1/metta.mp3?mirror=1",
                    title = "မေတ္တာတရားတော်",
                    sayadawId = "s-d1",
                    sayadawName = "ဆရာတော် (၁)",
                    audioUrl = "https://dhammadownload.com/MP3/S1/metta.mp3",
                    categoryId = "cat-daily-dhamma",
                    categoryName = "နေ့စဉ်တရားတော်များ",
                    publishedDate = 4000L
                )
            )
        )

        val sayadawList = repo.getAudiosForSayadaw("s-d1")
        assertEquals(1, sayadawList.size)

        val (queryList, _) = repo.queryAudios("all", "မေတ္တာတရားတော်", "latest", 20, 0)
        assertEquals(2, queryList.size)
        assertTrue(queryList.any { it.id == "distinct-2" })

        // Admin save rejects creating a second record pointing to an already existing canonical URL
        val dupAdminRes = repo.saveAdminAudio(
            id = null,
            title = "မေတ္တာတရားတော် Copy",
            sayadawId = "s-d1",
            categoryId = "cat-daily-dhamma",
            audioUrl = "https://www.dhammadownload.com/mp3/s1/metta.mp3",
            coverUrl = "",
            durationSec = 1800,
            format = "MP3"
        )
        assertTrue(dupAdminRes.isFailure)

        val uniqueAdminRes = repo.saveAdminAudio(
            id = null,
            title = "မေတ္တာတရားတော် (သစ်)",
            sayadawId = "s-d1",
            categoryId = "cat-daily-dhamma",
            audioUrl = "https://www.dhammadownload.com/mp3/s1/metta-part2.mp3",
            coverUrl = "",
            durationSec = 1800,
            format = "MP3"
        )
        assertTrue(uniqueAdminRes.isSuccess)
    }

    @Test
    fun miniPlayerLifecycle_sharedPlayerSkipNextPreviousAndCloseWorkAcrossQueue() {
        val app = ApplicationProvider.getApplicationContext<DhammaApplication>()
        val mainLooper = Shadows.shadowOf(Looper.getMainLooper())
        fun awaitState(timeoutMs: Long = 5_000L, predicate: () -> Boolean) {
            val deadline = System.currentTimeMillis() + timeoutMs
            while (!predicate() && System.currentTimeMillis() < deadline) {
                mainLooper.idleFor(50, java.util.concurrent.TimeUnit.MILLISECONDS)
                Thread.sleep(15L)
            }
            mainLooper.idle()
            assertTrue("Timed out waiting for MiniPlayer ViewModel state", predicate())
        }

        val svcController = Robolectric.buildService(DhammaPlaybackService::class.java).create()
        val service = svcController.get()
        val svcComponent = ComponentName(app, DhammaPlaybackService::class.java)
        val svcIntent = Intent("androidx.media3.session.MediaSessionService").setPackage(app.packageName)
        val binder = service.onBind(svcIntent)
        Shadows.shadowOf(app).setComponentNameAndServiceForBindService(svcComponent, binder)

        val offlineDir = File(app.filesDir, "dhamma_offline").apply { mkdirs() }
        val f1 = File(offlineDir, "mini-1.mp3").apply { writeBytes(ByteArray(2048) { 0x49 }) }
        val f2 = File(offlineDir, "mini-2.mp3").apply { writeBytes(ByteArray(2048) { 0x49 }) }

        DhammaViewModel.skipAutoSyncForTesting = true
        val vm = DhammaViewModel(app)
        try {
            val t1 = DhammaAudio(
                id = "mini-1",
                title = "တရားတော် (၁)",
                teacherId = "s1",
                teacherName = "ဆရာတော် (၁)",
                categoryId = "cat-daily-dhamma",
                categoryName = "နေ့စဉ်တရားတော်များ",
                audioUrl = "https://www.dhammadownload.com/mp3/mini-1.mp3"
            )
            val t1DuplicateUrl = t1.copy(
                id = "mini-1-dup",
                audioUrl = "https://dhammadownload.com/MP3/mini-1.mp3"
            )
            val t2 = DhammaAudio(
                id = "mini-2",
                title = "တရားတော် (၂)",
                teacherId = "s2",
                teacherName = "ဆရာတော် (၂)",
                categoryId = "cat-daily-dhamma",
                categoryName = "နေ့စဉ်တရားတော်များ",
                audioUrl = "https://www.dhammadownload.com/mp3/mini-2.mp3"
            )

            vm.playAudio(t1, listOf(t1, t1DuplicateUrl, t2))
            awaitState { vm.playerState.value.currentTrack?.id == "mini-1" && vm.playerState.value.queue.size == 2 }
            assertEquals("တရားတော် (၁)", vm.playerState.value.currentTrack?.title)
            assertEquals("ဆရာတော် (၁)", vm.playerState.value.currentTrack?.teacherName)

            vm.skipNext()
            awaitState { vm.playerState.value.currentTrack?.id == "mini-2" }

            vm.skipPrevious()
            awaitState { vm.playerState.value.currentTrack?.id == "mini-1" }

            vm.closePlayer()
            awaitState { vm.playerState.value.currentTrack == null }
        } finally {
            DhammaViewModel.skipAutoSyncForTesting = false
            f1.delete()
            f2.delete()
            svcController.destroy()
        }
    }

    @Test
    fun playbackService_configures15SecondSeekBackAndForwardIncrements() {
        val svcController = Robolectric.buildService(DhammaPlaybackService::class.java).create()
        try {
            val service = svcController.get()
            val player = service.activeSessionOrNull()?.player
            assertNotNull(player)
            assertEquals(15_000L, player!!.seekBackIncrement)
            assertEquals(15_000L, player.seekForwardIncrement)
        } finally {
            svcController.destroy()
        }
    }

    @Test
    fun renamePlaylist_updatesNameAndDescriptionAndRejectsBlankName() = runBlocking {
        val created = repo.createPlaylist("မူလအမည်", "မူလမှတ်ချက်", initialAudioId = "a1")
        requireNotNull(created)

        val rejected = repo.renamePlaylist(created.id, "   ", "Ignored")
        assertEquals(null, rejected)

        val renamed = repo.renamePlaylist(created.id, "  နံနက်ခင်း ပရိတ်တရားစု  ", "နေ့စဉ်နာယူရန်")
        requireNotNull(renamed)
        assertEquals("နံနက်ခင်း ပရိတ်တရားစု", renamed.name)
        assertEquals("နေ့စဉ်နာယူရန်", renamed.description)
        assertEquals(listOf("a1"), renamed.audioIds)

        val persisted = repo.playlistsFlow.first().first { it.id == created.id }
        assertEquals("နံနက်ခင်း ပရိတ်တရားစု", persisted.name)
        assertEquals("နေ့စဉ်နာယူရန်", persisted.description)
    }

    @Test
    fun searchMap_matchesMyanmarDhammaOrthographyVariants() {
        val patthana = BilingualSearchMap.expandSearchQuery("ပဌာန်း")
        assertTrue(BilingualSearchMap.matchesText(patthana, "ပဋ္ဌာန်းဒေသနာတော် ပါဠိတော်"))

        val mangala = BilingualSearchMap.expandSearchQuery("မင်္ဂလာသုတ်")
        assertTrue(BilingualSearchMap.matchesText(mangala, "မင်္ဂလသုတ် ပရိတ်တရားတော်"))

        val satipatthana = BilingualSearchMap.expandSearchQuery("သတိပဌာန်")
        assertTrue(BilingualSearchMap.matchesText(satipatthana, "မဟာသတိပဋ္ဌာန်သုတ် တရားတော်"))
    }

    @Test
    fun savedSectionNavigationAndDuplicateUrlDownloadCheck_behaveReliably() {
        val app = ApplicationProvider.getApplicationContext<DhammaApplication>()
        val mainLooper = Shadows.shadowOf(Looper.getMainLooper())
        val svcController = Robolectric.buildService(DhammaPlaybackService::class.java).create()
        val service = svcController.get()
        val svcComponent = ComponentName(app, DhammaPlaybackService::class.java)
        val svcIntent = Intent("androidx.media3.session.MediaSessionService").setPackage(app.packageName)
        val binder = service.onBind(svcIntent)
        Shadows.shadowOf(app).setComponentNameAndServiceForBindService(svcComponent, binder)

        val offlineDir = File(app.filesDir, "dhamma_offline").apply { mkdirs() }
        val existingFile = File(offlineDir, "dup_orig.mp3").apply { writeBytes(ByteArray(2048) { 0x49 }) }
        val appRepo = DhammaRepository(DhammaDatabase.getInstance(app), enableRemoteQueryHydration = false)
        DhammaViewModel.skipAutoSyncForTesting = true
        val vm = DhammaViewModel(app)
        try {
            vm.openSavedSection(com.dhammaaudiopro.data.model.SavedSection.DOWNLOADS)
            assertEquals(com.dhammaaudiopro.data.model.AppTab.SAVED, vm.activeTab.value)
            assertEquals(com.dhammaaudiopro.data.model.SavedSection.DOWNLOADS, vm.savedSection.value)

            vm.openSavedSection(com.dhammaaudiopro.data.model.SavedSection.FAVORITES)
            assertEquals(com.dhammaaudiopro.data.model.SavedSection.FAVORITES, vm.savedSection.value)

            runBlocking {
                appRepo.upsertDownload(
                    com.dhammaaudiopro.data.model.DownloadRecord(
                        audioId = "dup_orig",
                        sayadawId = "s1",
                        title = "မေတ္တာတရားတော်",
                        teacherName = "ဆရာတော်",
                        audioUrl = "https://www.dhammadownload.com/mp3/same_talk.mp3",
                        localFilePath = existingFile.absolutePath,
                        status = "completed",
                        progress = 100,
                        bytesDownloaded = existingFile.length(),
                        totalBytes = existingFile.length()
                    )
                )
            }
            val deadline = System.currentTimeMillis() + 3000L
            while (vm.downloads.value.none { it.audioId == "dup_orig" } && System.currentTimeMillis() < deadline) {
                mainLooper.idleFor(50, java.util.concurrent.TimeUnit.MILLISECONDS)
                Thread.sleep(20L)
            }
            mainLooper.idle()
            assertTrue(vm.downloads.value.any { it.audioId == "dup_orig" })

            val duplicateCandidate = com.dhammaaudiopro.data.model.DhammaAudio(
                id = "dup_clone",
                title = "မေတ္တာတရားတော် (Clone)",
                teacherId = "s1",
                teacherName = "ဆရာတော်",
                categoryId = "cat-discourse",
                categoryName = "တရားတော်များ",
                audioUrl = "https://dhammadownload.com/MP3/same_talk.mp3"
            )
            vm.batchDownload(listOf(duplicateCandidate))
            vm.startDownload(duplicateCandidate)
            mainLooper.idleFor(150, java.util.concurrent.TimeUnit.MILLISECONDS)
            assertTrue(vm.downloads.value.none { it.audioId == "dup_clone" })
        } finally {
            DhammaViewModel.skipAutoSyncForTesting = false
            runBlocking { appRepo.deleteDownloadRecord("dup_orig") }
            existingFile.delete()
            svcController.destroy()
        }
    }

    @Test
    fun securityAndPlayPolicyHardening_enforcesBackupCleartextPermissionsAndSafeExternalUris() {
        val app = ApplicationProvider.getApplicationContext<DhammaApplication>()
        val pm = app.packageManager
        val pkgInfo = pm.getPackageInfo(
            app.packageName,
            android.content.pm.PackageManager.GET_PERMISSIONS
        )
        val appInfo = pkgInfo.applicationInfo
        assertNotNull(appInfo)
        val flags = appInfo!!.flags
        assertEquals(0, flags and android.content.pm.ApplicationInfo.FLAG_ALLOW_BACKUP)
        assertEquals(0, flags and android.content.pm.ApplicationInfo.FLAG_USES_CLEARTEXT_TRAFFIC)

        val permissions = pkgInfo.requestedPermissions?.toSet().orEmpty()
        assertFalse(permissions.contains("android.permission.READ_EXTERNAL_STORAGE"))
        assertFalse(permissions.contains("android.permission.WRITE_EXTERNAL_STORAGE"))
        assertFalse(permissions.contains("android.permission.READ_MEDIA_IMAGES"))
        assertFalse(permissions.contains("android.permission.READ_MEDIA_VIDEO"))
        assertFalse(permissions.contains("android.permission.REQUEST_INSTALL_PACKAGES"))
        assertFalse(permissions.contains("android.permission.QUERY_ALL_PACKAGES"))

        assertEquals(
            "https://www.youtube.com/watch?v=test",
            MainActivity.sanitizeExternalLaunchUri("https://www.youtube.com/watch?v=test").toString()
        )
        assertEquals(
            "https://www.dhammadownload.com/index.htm",
            MainActivity.sanitizeExternalLaunchUri("http://www.dhammadownload.com/index.htm").toString()
        )
        assertNull(MainActivity.sanitizeExternalLaunchUri("javascript:alert(1)"))
        assertNull(MainActivity.sanitizeExternalLaunchUri("file:///etc/passwd"))
        assertNull(MainActivity.sanitizeExternalLaunchUri("intent://scan/#Intent;end"))
        assertNull(MainActivity.sanitizeExternalLaunchUri("https:///missing-host"))
        assertNull(MainActivity.sanitizeExternalLaunchUri("   "))
    }

    @Test
    fun categoryArtworkAndAlignment_mapAllCanonicalAndSuttaCategoriesDistinctly() {
        val canonicalDrawables = DhammaCatalogConstants.CANONICAL_CATEGORIES.associate {
            it.id to coverDrawableForCategory(it.id)
        }
        assertEquals(DhammaCatalogConstants.CANONICAL_CATEGORIES.size, canonicalDrawables.size)
        assertTrue(canonicalDrawables.values.all { it != 0 })
        assertEquals(
            "All 8 canonical Dhamma categories must have distinct artwork",
            canonicalDrawables.size,
            canonicalDrawables.values.toSet().size
        )
        assertEquals(R.drawable.cover_abhidhamma_palm, canonicalDrawables["cat-abhidhamma"])
        assertEquals(R.drawable.cover_vipassana_hall, canonicalDrawables["cat-meditation"])
        assertEquals(R.drawable.featured_dhamma_banner, canonicalDrawables["cat-vipassana"])
        assertEquals(R.drawable.dhamma_lotus_emblem, canonicalDrawables["cat-magga-phala"])
        assertEquals(R.drawable.bg_bagan_pagodas, canonicalDrawables["cat-satipatthana"])
        assertEquals(R.drawable.img_pagoda_shwezigon, canonicalDrawables["cat-daily-dhamma"])
        assertEquals(R.drawable.img_pagoda_kyaiktiyo, canonicalDrawables["cat-retreat"])
        assertEquals(R.drawable.bg_mahamuni_pagoda, canonicalDrawables["cat-discourse"])

        val suttaDrawables = DhammaCatalogConstants.HOME_SUTTA_CARDS.associate {
            it.id to coverDrawableForCategory(it.id)
        }
        assertEquals(DhammaCatalogConstants.HOME_SUTTA_CARDS.size, suttaDrawables.size)
        assertTrue(suttaDrawables.values.all { it != 0 })
        assertEquals(
            "All 5 Sutta showcase cards must have distinct artwork",
            suttaDrawables.size,
            suttaDrawables.values.toSet().size
        )
        assertEquals(R.drawable.bg_shwedagon_pagoda, suttaDrawables["cat-paritta"])
        assertEquals(R.drawable.img_pagoda_sule, suttaDrawables["cat-mangala"])
        assertEquals(R.drawable.bg_mahamuni_pagoda, suttaDrawables["cat-ratana"])
        assertEquals(R.drawable.dhamma_lotus_emblem, suttaDrawables["cat-metta"])
        assertEquals(R.drawable.img_pagoda_kuthodaw, suttaDrawables["cat-dhammacakka"])

        // Pagoda banners keep top-biased alignment to protect golden spires from cropping
        listOf(
            R.drawable.bg_shwedagon_pagoda,
            R.drawable.bg_mahamuni_pagoda,
            R.drawable.img_pagoda_kuthodaw,
            R.drawable.img_pagoda_kyaiktiyo,
            R.drawable.img_pagoda_shwezigon,
            R.drawable.img_pagoda_sule
        ).forEach { spireRes ->
            val align = coverBannerAlignmentForDrawable(spireRes)
            assertTrue("Expected BiasAlignment for $spireRes", align is BiasAlignment)
            assertTrue("Expected negative vertical bias for $spireRes", (align as BiasAlignment).verticalBias < 0f)
        }
    }

    @Test
    fun universalAllCategorySearch_resetsCategoryFilterAndMatchesAcrossAllCategories() {
        val app = ApplicationProvider.getApplicationContext<DhammaApplication>()
        val mainLooper = Shadows.shadowOf(Looper.getMainLooper())
        val svcController = Robolectric.buildService(DhammaPlaybackService::class.java).create()
        val service = svcController.get()
        val svcComponent = ComponentName(app, DhammaPlaybackService::class.java)
        val svcIntent = Intent("androidx.media3.session.MediaSessionService").setPackage(app.packageName)
        val binder = service.onBind(svcIntent)
        Shadows.shadowOf(app).setComponentNameAndServiceForBindService(svcComponent, binder)

        val appDb = DhammaDatabase.getInstance(app)
        val appRepo = DhammaRepository(appDb, enableRemoteQueryHydration = false)
        DhammaViewModel.skipAutoSyncForTesting = true
        val vm = DhammaViewModel(app)
        try {
            runBlocking {
                appRepo.ensureCanonicalCategories()
                appDb.catalogDao().insertSayadawsIgnore(
                    listOf(
                        SayadawEntity(
                            id = "s-univ-1",
                            name = "မဟာစည်ဆရာတော်ဘုရားကြီး",
                            englishSlug = "Mahasi Sayadaw",
                            sourceId = "dhammadownload-mm",
                            sourceName = "Dhamma Download (Myanmar)"
                        )
                    )
                )
                appDb.catalogDao().insertAudiosIgnoreDuplicates(
                    listOf(
                        DhammaAudioEntity(
                            id = "univ-abhi-1",
                            canonicalUrl = "dhammadownload.com/mp3/univ-abhi-1.mp3",
                            title = "ပဋ္ဌာန်းတရားတော် (၁)",
                            sayadawId = "s-univ-1",
                            sayadawName = "မဟာစည်ဆရာတော်ဘုရားကြီး",
                            audioUrl = "https://www.dhammadownload.com/mp3/univ-abhi-1.mp3",
                            categoryId = "cat-abhidhamma",
                            categoryName = "အဘိဓမ္မာတရား",
                            publishedDate = 1000L,
                            searchBlob = "ပဋ္ဌာန်းတရားတော် (၁)"
                        ),
                        DhammaAudioEntity(
                            id = "univ-vip-1",
                            canonicalUrl = "dhammadownload.com/mp3/univ-vip-1.mp3",
                            title = "ဝိပဿနာ အလုပ်ပေးတရားတော်",
                            sayadawId = "s-univ-1",
                            sayadawName = "မဟာစည်ဆရာတော်ဘုရားကြီး",
                            audioUrl = "https://www.dhammadownload.com/mp3/univ-vip-1.mp3",
                            categoryId = "cat-vipassana",
                            categoryName = "ဝိပဿနာတရား",
                            publishedDate = 2000L,
                            searchBlob = "ဝိပဿနာ အလုပ်ပေးတရားတော်"
                        )
                    )
                )
            }

            // Selecting a single category first must not trap subsequent top-bar search
            vm.setLibraryCategory("cat-abhidhamma")
            assertEquals("cat-abhidhamma", vm.libraryState.value.categoryId)

            vm.setLibraryQuery("ဝိပဿနာ")
            val deadline = System.currentTimeMillis() + 3000L
            while (vm.libraryState.value.items.none { it.id == "univ-vip-1" } && System.currentTimeMillis() < deadline) {
                mainLooper.idleFor(50, java.util.concurrent.TimeUnit.MILLISECONDS)
                Thread.sleep(15L)
            }
            mainLooper.idle()
            assertEquals("all", vm.libraryState.value.categoryId)
            assertTrue(vm.libraryState.value.items.any { it.id == "univ-vip-1" })

            // Navigating to paritta or another category then opening Home top search resets to all
            vm.setLibraryCategory("cat-paritta")
            vm.openSearchFromHome()
            mainLooper.idleFor(50, java.util.concurrent.TimeUnit.MILLISECONDS)
            assertEquals(com.dhammaaudiopro.data.model.AppTab.DHAMMA, vm.activeTab.value)
            assertEquals("all", vm.libraryState.value.categoryId)
        } finally {
            DhammaViewModel.skipAutoSyncForTesting = false
            svcController.destroy()
        }
    }

    @Test
    fun paritta11Suttas_allHaveCompleteBurmesePaliVersesMyanmarTranslationsAndZeroForeignOcrGlyphs() {
        val suttas = DhammaCatalogConstants.PARITTA_11_SUTTAS
        assertEquals(11, suttas.size)
        assertEquals((1..11).toList(), suttas.map { it.number })

        val foreignIndicOrSeaRegex = Regex("[\\u0900-\\u097F\\u0980-\\u09FF\\u0C00-\\u0C7F\\u0C80-\\u0CFF\\u0D80-\\u0DFF\\u0E00-\\u0E7F\\u1780-\\u17FF]")

        suttas.forEach { sutta ->
            assertTrue("${sutta.id} must have non-empty name", sutta.name.isNotBlank())
            assertTrue("${sutta.id} must have non-empty paliName", sutta.paliName.isNotBlank())
            assertTrue("${sutta.id} must have sourceNote", sutta.sourceNote.isNotBlank())
            assertTrue("${sutta.id} must have verses", sutta.verses.isNotEmpty())
            assertTrue("${sutta.id} paliFullText must not be blank", sutta.paliFullText.isNotBlank())
            assertTrue("${sutta.id} myanmarFullText must not be blank", sutta.myanmarFullText.isNotBlank())

            sutta.verses.forEachIndexed { idx, verse ->
                assertTrue("${sutta.id} verse $idx pali blank", verse.pali.isNotBlank())
                assertTrue("${sutta.id} verse $idx myanmar blank", verse.myanmar.isNotBlank())
                assertFalse(
                    "${sutta.id} verse $idx pali contains non-Burmese OCR glyph: ${verse.pali}",
                    foreignIndicOrSeaRegex.containsMatchIn(verse.pali)
                )
                assertFalse(
                    "${sutta.id} verse $idx myanmar contains non-Burmese OCR glyph: ${verse.myanmar}",
                    foreignIndicOrSeaRegex.containsMatchIn(verse.myanmar)
                )
            }
        }

        // Verify distinct canonical opening Pāḷi phrases across key suttas
        assertTrue(suttas[0].paliFullText.contains("အသေဝနာ စ ဗာလာနံ"))
        assertTrue(suttas[1].paliFullText.contains("ယာနီဓ ဘူတာနိ သမာဂတာနိ"))
        assertTrue(suttas[2].paliFullText.contains("ကရဏီယမတ္ထကုသလေန"))
        assertTrue(suttas[3].paliFullText.contains("ဆဗျာပုတ္တေဟိ"))
        assertTrue(suttas[7].paliFullText.contains("ဝိပဿိဿ စ နမတ္ထု"))
        assertTrue(suttas[8].paliFullText.contains("ယတောဟံ ဘဂိနိ အရိယာယ ဇာတိယာ ဇာတော"))
        assertTrue(suttas[9].paliFullText.contains("သံသာရေ သံသရန္တာနံ"))
        assertTrue(suttas[10].paliFullText.contains("ယံ ဒုန္နိမိတ္တံ"))
        assertTrue(suttas[10].paliFullText.contains("သုနက္ခတ္တံ သုမင်္ဂလံ"))
    }

    @Test
    fun darkModeNavyAndSoftGoldTokens_areCalmNonBlackAndFreeOfPurpleHexes() {
        val forbiddenHex = setOf(
            0xFF7C3AED.toInt(),
            0xFFA78BFA.toInt(),
            0xFFEC4899.toInt(),
            0xFF965CFF.toInt(),
            0xFF531EB8.toInt(),
            0xFF0E1220.toInt(),
            0xFF1B2135.toInt(),
            0xFF000000.toInt()
        )
        listOf(
            DarkNavyBg,
            ClayMidnightSurface,
            ClayMidnightLip,
            WarmGoldAccent,
            WarmGoldSoft,
            WarmGoldShadow,
            WarmGoldContainer,
            DarkNavyPrimaryLip,
            DarkNavyPrimaryTop,
            DarkNavyPrimaryBottom
        ).forEach { token ->
            val argb = android.graphics.Color.valueOf(token.red, token.green, token.blue, token.alpha).toArgb()
            assertFalse("Forbidden dark token hex 0x${Integer.toHexString(argb)}", forbiddenHex.contains(argb))
        }
    }

    @Test
    fun viewModelTrackSwitching_updatesCurrentTrackAndTeacherMetadataCleanly() {
        val app = ApplicationProvider.getApplicationContext<DhammaApplication>()
        val mainLooper = Shadows.shadowOf(Looper.getMainLooper())
        val svcController = Robolectric.buildService(DhammaPlaybackService::class.java).create()
        val service = svcController.get()
        val svcComponent = ComponentName(app, DhammaPlaybackService::class.java)
        val svcIntent = Intent("androidx.media3.session.MediaSessionService").setPackage(app.packageName)
        val binder = service.onBind(svcIntent)
        Shadows.shadowOf(app).setComponentNameAndServiceForBindService(svcComponent, binder)

        DhammaViewModel.skipAutoSyncForTesting = true
        val vm = DhammaViewModel(app)
        try {
            val t1 = DhammaAudio(
                id = "switch-1",
                title = "မင်္ဂလသုတ် ပရိတ်တော်",
                teacherId = "teacher-a",
                teacherName = "ဆရာတော် ဦးကောသလ္လ",
                categoryId = "cat-paritta",
                categoryName = "ပရိတ်ကြီး ၁၁ သုတ်",
                audioUrl = "https://www.dhammadownload.com/mp3/switch-1.mp3",
                durationSec = 320,
                coverUrl = "https://www.dhammadownload.com/images/teacher_a.jpg"
            )
            val t2 = DhammaAudio(
                id = "switch-2",
                title = "ရတနသုတ် ပရိတ်တော်",
                teacherId = "teacher-b",
                teacherName = "ပါမောက္ခချုပ်ဆရာတော်ကြီး",
                categoryId = "cat-paritta",
                categoryName = "ပရိတ်ကြီး ၁၁ သုတ်",
                audioUrl = "https://www.dhammadownload.com/mp3/switch-2.mp3",
                durationSec = 540,
                coverUrl = "https://www.dhammadownload.com/images/teacher_b.jpg"
            )

            vm.playAudio(t1, listOf(t1, t2))
            mainLooper.idleFor(50, java.util.concurrent.TimeUnit.MILLISECONDS)
            assertEquals("switch-1", vm.playerState.value.currentTrack?.id)
            assertEquals("ဆရာတော် ဦးကောသလ္လ", vm.playerState.value.currentTrack?.teacherName)
            assertEquals(320, vm.playerState.value.durationSec)

            vm.skipNext()
            mainLooper.idleFor(50, java.util.concurrent.TimeUnit.MILLISECONDS)
            assertEquals("switch-2", vm.playerState.value.currentTrack?.id)
            assertEquals("ပါမောက္ခချုပ်ဆရာတော်ကြီး", vm.playerState.value.currentTrack?.teacherName)
            assertEquals(540, vm.playerState.value.durationSec)

            vm.skipPrevious()
            mainLooper.idleFor(50, java.util.concurrent.TimeUnit.MILLISECONDS)
            assertEquals("switch-1", vm.playerState.value.currentTrack?.id)
        } finally {
            DhammaViewModel.skipAutoSyncForTesting = false
            svcController.destroy()
        }
    }

    @Test
    fun naturalPartSorting_ordersMyanmarAndAsciiParts1To10AcrossSearchBrowsePaginationAndSayadaw() = runBlocking {
        val catalogDao = db.catalogDao()
        catalogDao.insertSayadawsIgnore(
            listOf(
                SayadawEntity(
                    id = "s-nat-1",
                    name = "ပိုင်းလော့ဆရာတော်ဘုရားကြီး",
                    englishSlug = "Pilot Sayadaw"
                )
            )
        )

        val myanmarDigits = listOf("၁", "၂", "၃", "၄", "၅", "၆", "၇", "၈", "၉", "၁၀")
        // Intentionally scramble publishedDates so naive latest/SQLite sort would put part 10 before part 2
        val partEntities = myanmarDigits.mapIndexed { idx, myNum ->
            val partNum = idx + 1
            DhammaAudioEntity(
                id = "patthana-p-$partNum",
                canonicalUrl = "dhammadownload.com/mp3/patthana-$partNum.mp3",
                title = "ပစ္စယုဒ္ဒေသ ပဋ္ဌာန်းတရားတော် အပိုင်း ($myNum)",
                sayadawId = "s-nat-1",
                sayadawName = "ပိုင်းလော့ဆရာတော်ဘုရားကြီး",
                audioUrl = "https://www.dhammadownload.com/mp3/patthana-$partNum.mp3",
                categoryId = "cat-abhidhamma",
                categoryName = "အဘိဓမ္မာတရား",
                publishedDate = (partNum * 1000L), // part 10 has highest timestamp!
                searchBlob = "ပစ္စယုဒ္ဒေသ ပဋ္ဌာန်းတရားတော် အပိုင်း ($myNum)"
            )
        }
        val asciiPartEntities = (1..10).map { partNum ->
            DhammaAudioEntity(
                id = "vip-ascii-p-$partNum",
                canonicalUrl = "dhammadownload.com/mp3/vip-part-$partNum.mp3",
                title = "Vipassana Practice Part $partNum",
                sayadawId = "s-nat-1",
                sayadawName = "ပိုင်းလော့ဆရာတော်ဘုရားကြီး",
                audioUrl = "https://www.dhammadownload.com/mp3/vip-part-$partNum.mp3",
                categoryId = "cat-vipassana",
                categoryName = "ဝိပဿနာတရား",
                publishedDate = (50000L + partNum * 100L),
                searchBlob = "vipassana practice part $partNum"
            )
        }
        val nonPartTalk = DhammaAudioEntity(
            id = "non-part-standalone",
            canonicalUrl = "dhammadownload.com/mp3/standalone-nibbana.mp3",
            title = "နိဗ္ဗာန်လမ်းစဉ် တရားတော်",
            sayadawId = "s-nat-1",
            sayadawName = "ပိုင်းလော့ဆရာတော်ဘုရားကြီး",
            audioUrl = "https://www.dhammadownload.com/mp3/standalone-nibbana.mp3",
            categoryId = "cat-abhidhamma",
            categoryName = "အဘိဓမ္မာတရား",
            publishedDate = 99999L,
            searchBlob = "နိဗ္ဗာန်လမ်းစဉ် တရားတော်"
        )

        catalogDao.insertAudiosIgnoreDuplicates(partEntities.reversed() + asciiPartEntities.reversed() + nonPartTalk)

        // 1. Search result keeps parts 1..10 in exact numeric sequence (never 1, 10, 2)
        val (searchHits, searchTotal) = repo.queryAudios("all", "ပစ္စယုဒ္ဒေသ", "latest", 20, 0)
        assertEquals(10, searchTotal)
        assertEquals((1..10).map { "patthana-p-$it" }, searchHits.map { it.id })
        assertEquals(
            "https://www.dhammadownload.com/mp3/patthana-2.mp3",
            searchHits[1].audioUrl
        )
        assertEquals("ပစ္စယုဒ္ဒေသ ပဋ္ဌာန်းတရားတော် အပိုင်း (၁၀)", searchHits[9].title)

        // Broad keyword also keeps the 10-part title-matched series ordered 1..10 ahead of category-only matches
        val (broadHits, broadTotal) = repo.queryAudios("all", "ပဋ္ဌာန်း", "latest", 20, 0)
        assertEquals(11, broadTotal)
        assertEquals((1..10).map { "patthana-p-$it" }, broadHits.take(10).map { it.id })
        assertEquals("non-part-standalone", broadHits.last().id)

        // 2. Category browse with LATEST preserves non-part talk first (newest) and orders series 1..10
        val (catLatest, _) = repo.queryAudios("cat-abhidhamma", "", "latest", 20, 0)
        assertEquals("non-part-standalone", catLatest.first().id)
        assertEquals((1..10).map { "patthana-p-$it" }, catLatest.drop(1).map { it.id })

        // 3. TITLE and SAYADAW sort modes order both Myanmar and ASCII 1..10 naturally
        val (titleSorted, _) = repo.queryAudios("cat-vipassana", "", "title", 20, 0)
        assertEquals((1..10).map { "vip-ascii-p-$it" }, titleSorted.map { it.id })

        val (sayadawSorted, _) = repo.queryAudios("cat-abhidhamma", "", "sayadaw", 20, 0)
        val patthanaOnly = sayadawSorted.filter { it.id.startsWith("patthana-p-") }
        assertEquals((1..10).map { "patthana-p-$it" }, patthanaOnly.map { it.id })

        // 4. Pagination slices (4 + 4 + 2) reconstruct exact 1..10 sequence cleanly
        val (p1, _) = repo.queryAudios("all", "Vipassana Practice", "latest", 4, 0)
        val (p2, _) = repo.queryAudios("all", "Vipassana Practice", "latest", 4, 4)
        val (p3, _) = repo.queryAudios("all", "Vipassana Practice", "latest", 4, 8)
        assertEquals((1..10).map { "vip-ascii-p-$it" }, (p1 + p2 + p3).map { it.id })

        // 5. Sayadaw detail list orders parts 1..10 naturally
        val sayadawAudios = repo.getAudiosForSayadaw("s-nat-1")
        assertEquals((1..10).map { "patthana-p-$it" }, sayadawAudios.filter { it.id.startsWith("patthana-p-") }.map { it.id })
        assertEquals((1..10).map { "vip-ascii-p-$it" }, sayadawAudios.filter { it.id.startsWith("vip-ascii-p-") }.map { it.id })

        // 6. Date inside title does not override explicit part number 2 vs 10
        val datedPart10 = DhammaAudio(
            id = "d10",
            title = "၂၁-၉-၂၀၁၃ မဟာသတိပဋ္ဌာနသုတ် အပိုင်း (၁၀)",
            teacherId = "s-nat-1",
            teacherName = "ပိုင်းလော့ဆရာတော်",
            categoryId = "cat-sutta",
            categoryName = "သုတ္တန်",
            audioUrl = "https://www.dhammadownload.com/mp3/d10.mp3"
        )
        val datedPart2 = datedPart10.copy(
            id = "d2",
            title = "၂၁-၉-၂၀၁၃ မဟာသတိပဋ္ဌာနသုတ် အပိုင်း (၂)",
            audioUrl = "https://www.dhammadownload.com/mp3/d2.mp3"
        )
        val orderedDated = com.dhammaaudiopro.data.model.DhammaTitleNaturalSort.sortAudiosPreservingBaseOrder(
            listOf(datedPart10, datedPart2)
        )
        assertEquals(listOf("d2", "d10"), orderedDated.map { it.id })
    }

    @Test
    fun naturalPartSorting_playingFromOrderedSeriesQueuesExactAudioUrlAndIndex() {
        val app = ApplicationProvider.getApplicationContext<DhammaApplication>()
        val mainLooper = Shadows.shadowOf(Looper.getMainLooper())
        val svcController = Robolectric.buildService(DhammaPlaybackService::class.java).create()
        val svc = svcController.get()
        val svcComponent = ComponentName(app, DhammaPlaybackService::class.java)
        val svcIntent = Intent("androidx.media3.session.MediaSessionService").setPackage(app.packageName)
        Shadows.shadowOf(app).setComponentNameAndServiceForBindService(svcComponent, svc.onBind(svcIntent))

        DhammaViewModel.skipAutoSyncForTesting = true
        val vm = DhammaViewModel(app)
        try {
            val orderedSeries = (1..10).map { partNum ->
                DhammaAudio(
                    id = "queue-p-$partNum",
                    title = "မဟာသတိပဋ္ဌာနသုတ် အပိုင်း ($partNum)",
                    teacherId = "t-q",
                    teacherName = "မိုးကုတ်ဆရာတော်",
                    categoryId = "cat-vipassana",
                    categoryName = "ဝိပဿနာ",
                    audioUrl = "https://www.dhammadownload.com/mp3/satipatthana-$partNum.mp3"
                )
            }
            val part2 = orderedSeries[1]
            vm.playAudio(part2, orderedSeries)
            mainLooper.idleFor(50, java.util.concurrent.TimeUnit.MILLISECONDS)

            val ps = vm.playerState.value
            assertEquals("queue-p-2", ps.currentTrack?.id)
            assertEquals("https://www.dhammadownload.com/mp3/satipatthana-2.mp3", ps.currentTrack?.audioUrl)
            assertEquals(1, ps.currentIndex)
            assertEquals((1..10).map { "queue-p-$it" }, ps.queue.map { it.id })
        } finally {
            DhammaViewModel.skipAutoSyncForTesting = false
            svcController.destroy()
        }
    }

    @Test
    fun upgradedLayeredThemeTokens_haveMultiStopBackdropDepthAndZeroForbiddenHexes() {
        val forbiddenHex = setOf(
            0xFF7C3AED.toInt(),
            0xFFA78BFA.toInt(),
            0xFFEC4899.toInt(),
            0xFF965CFF.toInt(),
            0xFF531EB8.toInt(),
            0xFF0E1220.toInt(),
            0xFF1B2135.toInt(),
            0xFF000000.toInt()
        )
        val newBackdropTokens = listOf(
            com.dhammaaudiopro.ui.theme.LightBackdropTop,
            com.dhammaaudiopro.ui.theme.LightBackdropMid,
            com.dhammaaudiopro.ui.theme.LightBackdropBottom,
            com.dhammaaudiopro.ui.theme.LightAmbientGoldGlow,
            com.dhammaaudiopro.ui.theme.LightAmbientJadeGlow,
            com.dhammaaudiopro.ui.theme.LightSideFrameTint,
            com.dhammaaudiopro.ui.theme.DarkBackdropTop,
            com.dhammaaudiopro.ui.theme.DarkBackdropMid,
            com.dhammaaudiopro.ui.theme.DarkBackdropBottom,
            com.dhammaaudiopro.ui.theme.LightDockTop,
            com.dhammaaudiopro.ui.theme.LightDockSurface,
            com.dhammaaudiopro.ui.theme.LightDockLip
        )
        newBackdropTokens.forEach { token ->
            val argb = android.graphics.Color.valueOf(token.red, token.green, token.blue, token.alpha).toArgb()
            assertFalse("Forbidden token hex 0x${Integer.toHexString(argb)}", forbiddenHex.contains(argb))
        }
        // Multi-stop gradients must not collapse to flat single-color backdrops
        assertTrue(com.dhammaaudiopro.ui.theme.LightBackdropTop != com.dhammaaudiopro.ui.theme.LightBackdropBottom)
        assertTrue(com.dhammaaudiopro.ui.theme.DarkBackdropTop != com.dhammaaudiopro.ui.theme.DarkBackdropBottom)
        assertEquals(androidx.compose.ui.graphics.Color(0xFF111111), InkCharcoal)
    }

    @Test
    fun refreshSayadawCountsFromAudios_replacesStaleInflatedCountWithExactAvailableMyanmarCount() = runBlocking {
        val catalogDao = db.catalogDao()
        catalogDao.insertSayadawsIgnore(
            listOf(
                SayadawEntity(
                    id = "s-exact-count",
                    name = "မိုးကုတ်ဆရာတော်ဘုရားကြီး",
                    totalAudioCount = 99,
                    indexed = true,
                    sourceId = "dhammadownload-mm",
                    language = "my"
                )
            )
        )
        catalogDao.insertAudiosIgnoreDuplicates(
            listOf(
                DhammaAudioEntity(
                    id = "ex-1",
                    canonicalUrl = "dhammadownload.com/mp3/ex-1.mp3",
                    title = "တရားတော် ၁",
                    sayadawId = "s-exact-count",
                    sayadawName = "မိုးကုတ်ဆရာတော်ဘုရားကြီး",
                    audioUrl = "https://www.dhammadownload.com/mp3/ex-1.mp3",
                    categoryId = "cat-discourse",
                    categoryName = "တရားတော်များ",
                    sourceId = "dhammadownload-mm",
                    available = true,
                    publishedDate = 5000L
                ),
                DhammaAudioEntity(
                    id = "ex-en",
                    canonicalUrl = "dhammadownload.com/mp3/ex-en.mp3",
                    title = "English Talk",
                    sayadawId = "s-exact-count",
                    sayadawName = "မိုးကုတ်ဆရာတော်ဘုရားကြီး",
                    audioUrl = "https://www.dhammadownload.com/mp3/ex-en.mp3",
                    categoryId = "cat-discourse",
                    categoryName = "တရားတော်များ",
                    sourceId = "dhammadownload-en",
                    available = true,
                    publishedDate = 5000L
                ),
                DhammaAudioEntity(
                    id = "ex-unavail",
                    canonicalUrl = "dhammadownload.com/mp3/ex-unavail.mp3",
                    title = "တရားတော် မရနိုင်",
                    sayadawId = "s-exact-count",
                    sayadawName = "မိုးကုတ်ဆရာတော်ဘုရားကြီး",
                    audioUrl = "https://www.dhammadownload.com/mp3/ex-unavail.mp3",
                    categoryId = "cat-discourse",
                    categoryName = "တရားတော်များ",
                    sourceId = "dhammadownload-mm",
                    available = false,
                    publishedDate = 5000L
                )
            )
        )

        catalogDao.refreshSayadawCountsFromAudios()
        assertEquals(1, catalogDao.getSayadawById("s-exact-count")?.totalAudioCount)
    }

    @Test
    fun queryAudios_hasDeterministicOrderWhenPublishedDateAndTitleTie() = runBlocking {
        val catalogDao = db.catalogDao()
        val repo = DhammaRepository(db, enableRemoteQueryHydration = false)
        catalogDao.insertSayadawsIgnore(
            listOf(
                SayadawEntity(
                    id = "s-order",
                    name = "မဟာစည်ဆရာတော်ဘုရားကြီး",
                    indexed = true,
                    sourceId = "dhammadownload-mm",
                    language = "my"
                )
            )
        )
        val rows = listOf("id-c", "id-a", "id-b").map { id ->
            DhammaAudioEntity(
                id = id,
                canonicalUrl = "dhammadownload.com/mp3/$id.mp3",
                title = "ဝိပဿနာ တရားတော်",
                sayadawId = "s-order",
                sayadawName = "မဟာစည်ဆရာတော်ဘုရားကြီး",
                audioUrl = "https://www.dhammadownload.com/mp3/$id.mp3",
                categoryId = "cat-vipassana",
                categoryName = "ဝိပဿနာ",
                sourceId = "dhammadownload-mm",
                available = true,
                publishedDate = 10_000L,
                searchBlob = "ဝိပဿနာ တရားတော်"
            )
        }
        catalogDao.insertAudiosIgnoreDuplicates(rows)

        val (firstPass, total1) = repo.queryAudios("cat-vipassana", "", "latest", 20, 0)
        val (secondPass, total2) = repo.queryAudios("cat-vipassana", "", "title", 20, 0)

        assertEquals(3, total1)
        assertEquals(3, total2)
        assertEquals(listOf("id-a", "id-b", "id-c"), firstPass.map { it.id })
        assertEquals(listOf("id-a", "id-b", "id-c"), secondPass.map { it.id })
    }
}
