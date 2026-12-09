package com.dhammaaudiopro

import android.Manifest
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.dhammaaudiopro.data.local.DhammaAudioEntity
import com.dhammaaudiopro.data.local.DhammaDatabase
import com.dhammaaudiopro.data.local.DownloadEntity
import com.dhammaaudiopro.data.local.SayadawEntity
import com.dhammaaudiopro.data.model.DhammaCatalogConstants
import com.dhammaaudiopro.data.repository.DhammaRepository
import com.dhammaaudiopro.service.DhammaPlaybackService
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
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
    fun firebaseSdkAndAccountComponents_areCompletelyRemoved() {
        val firebasePresent = try {
            Class.forName("com.google.firebase.FirebaseApp")
            true
        } catch (_: ClassNotFoundException) {
            false
        }
        assertTrue("FirebaseApp must not be packaged in APK", !firebasePresent)
    }
}
