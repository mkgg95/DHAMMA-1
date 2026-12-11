package com.dhammaaudiopro

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.dhammaaudiopro.data.local.DhammaDatabase
import com.dhammaaudiopro.data.local.DhammaEventEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DhammaUpgradeCompatibilityTest {

    @Test
    fun upgradeFromVersion4ToVersion5_preservesFavoritesPlaylistsDownloadsProgressAndSettings() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "dhamma_upgrade_verify_${System.currentTimeMillis()}.db"
        val dbFile = context.getDatabasePath(dbName)
        dbFile.parentFile?.mkdirs()

        // 1. Seed a genuine SQLite v4 database representing the previously installed app state
        val helper = object : SQLiteOpenHelper(context, dbName, null, 4) {
            override fun onCreate(db: SQLiteDatabase) {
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

                // Insert legacy user data
                db.execSQL(
                    "INSERT INTO favorites VALUES ('fav-1', 'audio', 'aud-99', 'မဟာသတိပဋ္ဌာန်', 'မဟာစည်ဆရာတော်', 1700000000000)"
                )
                db.execSQL(
                    "INSERT INTO playlists VALUES ('pl-1', 'ညနေခင်း တရားစု', 'နေ့စဉ်', 'aud-99,aud-100', 1700000000000, 1700000001000)"
                )
                db.execSQL(
                    "INSERT INTO downloads VALUES ('aud-99', 'say-1', 'မဟာသတိပဋ္ဌာန်', 'မဟာစည်ဆရာတော်', '', 'https://dhammadownload.com/test.mp3', '/data/aud-99.mp3', 'MP3', 1800, 'completed', 100, 123456, 123456, NULL, 1700000002000)"
                )
                db.execSQL(
                    "INSERT INTO playback_progress VALUES ('aud-99', 'မဟာသတိပဋ္ဌာန်', 'say-1', 'မဟာစည်ဆရာတော်', 'cat-vipassana', 'ဝိပဿနာ', 'https://dhammadownload.com/test.mp3', '', 'MP3', 425, 1800, 0, 1700000003000)"
                )
                db.execSQL("INSERT INTO search_history VALUES ('မိုးကုတ်ဆရာတော်', 1700000004000)")
                db.execSQL("INSERT INTO app_settings VALUES (1, 1, 'standard', 1.5, 1, 0, 1700000005000)")
            }

            override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
        }
        helper.writableDatabase.close()

        // 2. Open with updated Room v5 database using MIGRATION_4_5 (in-place upgrade)
        val upgradedDb = Room.databaseBuilder(context, DhammaDatabase::class.java, dbName)
            .allowMainThreadQueries()
            .addMigrations(DhammaDatabase.MIGRATION_4_5)
            .build()

        try {
            val favs = upgradedDb.favoriteDao().getAllOnce()
            assertEquals(1, favs.size)
            assertEquals("မဟာသတိပဋ္ဌာန်", favs.first().title)

            val playlists = upgradedDb.playlistDao().getAllOnce()
            assertEquals(1, playlists.size)
            assertEquals("ညနေခင်း တရားစု", playlists.first().name)
            assertEquals("aud-99,aud-100", playlists.first().audioIdsCsv)

            val downloads = upgradedDb.downloadDao().getAllOnce()
            assertEquals(1, downloads.size)
            assertEquals("completed", downloads.first().status)
            assertEquals("/data/aud-99.mp3", downloads.first().localFilePath)

            val progress = upgradedDb.playbackProgressDao().getAllOnce()
            assertEquals(1, progress.size)
            assertEquals(425, progress.first().positionSec)

            val settings = upgradedDb.appSettingsDao().getOnce()
            assertNotNull(settings)
            assertTrue(settings!!.darkTheme)
            assertEquals("standard", settings.audioQuality)
            assertEquals(1.5f, settings.defaultSpeed, 0.001f)
            assertTrue(settings.wifiOnlyDownload)

            // Verify new v5 table works cleanly alongside retained user data
            upgradedDb.dhammaEventDao().upsertEvents(
                listOf(
                    DhammaEventEntity(
                        id = "evt-after-upgrade",
                        dedupKey = "dup-after-upgrade",
                        title = "တရားပွဲ",
                        sayadawName = "သီတဂူဆရာတော်",
                        verificationStatus = "VERIFIED",
                        lifecycleStatus = "UPCOMING"
                    )
                )
            )
            assertEquals(1, upgradedDb.dhammaEventDao().observeVerifiedEvents().first().size)
        } finally {
            upgradedDb.close()
            dbFile.delete()
        }
    }
}
