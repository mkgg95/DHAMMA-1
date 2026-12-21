package com.dhammaaudiopro.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

@Entity(
    tableName = "categories",
    indices = [Index(value = ["sortOrder"])]
)
data class CategoryEntity(
    @PrimaryKey val id: String,
    val name: String,
    val slug: String,
    val description: String = "",
    val audioCount: Int = 0,
    val sortOrder: Int = 0
)

@Entity(
    tableName = "sayadaws",
    indices = [
        Index(value = ["name"]),
        Index(value = ["totalAudioCount"]),
        Index(value = ["featured", "totalAudioCount"]),
        Index(value = ["sourceId"])
    ]
)
data class SayadawEntity(
    @PrimaryKey val id: String,
    val name: String,
    val englishSlug: String = "",
    val pageUrl: String = "",
    val photoUrl: String = "",
    val biography: String = "",
    val verified: Boolean = true,
    val indexed: Boolean = false,
    val featured: Boolean = false,
    val totalAudioCount: Int = 0,
    val priorityScore: Int = 0,
    val sourceId: String = "dhammadownload-mm",
    val sourceName: String = "Dhamma Download (Myanmar)",
    val language: String = "my",
    val lastSyncedAt: Long = 0L
)

@Entity(
    tableName = "dhamma_audios",
    foreignKeys = [
        ForeignKey(
            entity = SayadawEntity::class,
            parentColumns = ["id"],
            childColumns = ["sayadawId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["canonicalUrl"], unique = true),
        Index(value = ["sayadawId", "publishedDate"]),
        Index(value = ["categoryId", "publishedDate"]),
        Index(value = ["sourceId"]),
        Index(value = ["title"]),
        Index(value = ["mediaType"]),
        Index(value = ["sayadawId", "mediaType"]),
        Index(value = ["fileHash"])
    ]
)
data class DhammaAudioEntity(
    @PrimaryKey val id: String,
    val canonicalUrl: String,
    val title: String,
    val sayadawId: String,
    val sayadawName: String,
    val section: String? = null,
    val audioUrl: String,
    val durationSec: Int = 0,
    val categoryId: String,
    val categoryName: String,
    val thumbnailUrl: String = "",
    val sourceId: String = "dhammadownload-mm",
    val sourceName: String = "Dhamma Download (Myanmar)",
    val format: String = "MP3",
    val publishedDate: Long = 0L,
    val downloadable: Boolean = true,
    val searchBlob: String = "",
    val mediaType: String = "AUDIO",
    val fileSizeBytes: Long = 0L,
    val pageCount: Int = 0,
    val localFilePath: String = "",
    val fileHash: String = "",
    val resolution: String = "",
    val available: Boolean = true
)

@Entity(
    tableName = "favorites",
    indices = [
        Index(value = ["ownerUid", "itemType", "itemId"], unique = true),
        Index(value = ["ownerUid", "deleted"])
    ]
)
data class FavoriteEntity(
    @PrimaryKey val id: String,
    val itemType: String, // "audio" | "teacher"
    val itemId: String,
    val title: String,
    val subtitle: String,
    val createdAt: Long = System.currentTimeMillis(),
    val ownerUid: String = "",
    val syncPending: Boolean = false,
    val deleted: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "playlists",
    indices = [Index(value = ["ownerUid", "deleted"])]
)
data class PlaylistEntity(
    @PrimaryKey val id: String,
    val name: String,
    val description: String = "",
    val audioIdsCsv: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val ownerUid: String = "",
    val syncPending: Boolean = false,
    val deleted: Boolean = false
)

@Entity(
    tableName = "downloads",
    indices = [
        Index(value = ["status"]),
        Index(value = ["sayadawId"]),
        Index(value = ["mediaType", "status"])
    ]
)
data class DownloadEntity(
    @PrimaryKey val audioId: String,
    val sayadawId: String = "",
    val title: String,
    val teacherName: String,
    val coverUrl: String = "",
    val remoteAudioUrl: String,
    val localFilePath: String = "",
    val format: String = "MP3",
    val durationSec: Int = 0,
    val status: String, // "downloading" | "paused" | "completed" | "failed"
    val progress: Int = 0,
    val bytesDownloaded: Long = 0L,
    val totalBytes: Long = 0L,
    val errorMessage: String? = null,
    val downloadedAt: Long = System.currentTimeMillis(),
    val mediaType: String = "AUDIO",
    val pageCount: Int = 0,
    val fileHash: String = "",
    val resolution: String = ""
)

@Entity(
    tableName = "playback_progress",
    primaryKeys = ["audioId", "ownerUid"],
    indices = [
        Index(value = ["updatedAt"]),
        Index(value = ["ownerUid", "mediaType", "deleted"])
    ]
)
data class PlaybackProgressEntity(
    val audioId: String,
    val title: String,
    val teacherId: String = "",
    val teacherName: String,
    val categoryId: String = "cat-discourse",
    val categoryName: String = "",
    val audioUrl: String = "",
    val coverUrl: String = "",
    val format: String = "MP3",
    val positionSec: Int = 0,
    val durationSec: Int = 0,
    val completed: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis(),
    val mediaType: String = "AUDIO",
    val lastReadPage: Int = 0,
    val totalPages: Int = 0,
    val ownerUid: String = "",
    val syncPending: Boolean = false,
    val deleted: Boolean = false
)

@Entity(
    tableName = "bookmarks",
    indices = [
        Index(value = ["ownerUid", "mediaId", "deleted"]),
        Index(value = ["ownerUid", "updatedAt"])
    ]
)
data class BookmarkEntity(
    @PrimaryKey val id: String,
    val mediaId: String,
    val mediaType: String = "VIDEO",
    val positionSec: Int = 0,
    val pageNumber: Int = 0,
    val note: String = "",
    val ownerUid: String = "",
    val syncPending: Boolean = false,
    val deleted: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "search_history",
    indices = [Index(value = ["searchedAt"])]
)
data class SearchHistoryEntity(
    @PrimaryKey val query: String,
    val searchedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "app_settings")
data class AppSettingsEntity(
    @PrimaryKey val ownerUid: String = "",
    val darkTheme: Boolean = false,
    val audioQuality: String = "high",
    val defaultSpeed: Float = 1.0f,
    val wifiOnlyDownload: Boolean = false,
    val autoOfflineSave: Boolean = false,
    val allowMobileDataDownload: Boolean = true,
    val pdfContinuousMode: Boolean = true,
    val notificationsEnabled: Boolean = true,
    val updatedAt: Long = System.currentTimeMillis(),
    val syncPending: Boolean = false
)

@Entity(
    tableName = "dhamma_events",
    indices = [
        Index(value = ["dedupKey"], unique = true),
        Index(value = ["verificationStatus", "startTimeEpochMs"]),
        Index(value = ["lifecycleStatus"])
    ]
)
data class DhammaEventEntity(
    @PrimaryKey val id: String,
    val dedupKey: String,
    val title: String,
    val sayadawName: String,
    val sayadawPhotoUrl: String = "",
    val categoryName: String = "ဓမ္မသဘင်",
    val eventDateText: String = "",
    val startTimeEpochMs: Long = 0L,
    val endTimeEpochMs: Long = 0L,
    val timezoneId: String = "Asia/Yangon",
    val location: String = "",
    val organizer: String = "",
    val description: String = "",
    val posterUrl: String = "",
    val sourcePlatform: String = "WEBSITE",
    val sourcePageName: String = "",
    val sourceUrl: String = "",
    val liveUrl: String = "",
    val verificationStatus: String = "PENDING",
    val lifecycleStatus: String = "UPCOMING",
    val pinned: Boolean = false,
    val discoveredAt: Long = 0L,
    val updatedAt: Long = 0L
)

@Entity(tableName = "event_reminders")
data class EventReminderEntity(
    @PrimaryKey val eventId: String,
    val scheduledAtMs: Long,
    val leadMinutes: Int = 30,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "admin_accounts",
    indices = [Index(value = ["username"], unique = true)]
)
data class AdminAccountEntity(
    @PrimaryKey val id: String = "primary_admin",
    val username: String,
    val passwordHash: String,
    val recoveryCodeHash: String,
    val role: String = "ADMIN",
    val failedAttempts: Int = 0,
    val lockedUntilEpochMs: Long = 0L,
    val sessionTimeoutMinutes: Int = 30,
    val optionalSyncEndpointUrl: String = "",
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L,
    val lastLoginAt: Long = 0L
)

@Entity(
    tableName = "event_sources",
    indices = [Index(value = ["active"]), Index(value = ["platform"])]
)
data class EventSourceEntity(
    @PrimaryKey val id: String,
    val name: String,
    val platform: String = "YOUTUBE",
    val channelOrPageId: String = "",
    val feedOrPageUrl: String = "",
    val keywordsFilter: String = "",
    val active: Boolean = true,
    val lastPolledAt: Long = 0L,
    val lastStatus: String = "READY",
    val lastErrorMessage: String = "",
    val createdAt: Long = 0L
)

@Entity(
    tableName = "event_verifications",
    indices = [Index(value = ["eventId"]), Index(value = ["verifiedAt"])]
)
data class EventVerificationEntity(
    @PrimaryKey val id: String,
    val eventId: String,
    val actionType: String,
    val adminActor: String,
    val previousStatus: String,
    val newStatus: String,
    val note: String = "",
    val verifiedAt: Long = 0L
)

@Entity(
    tableName = "discovery_logs",
    indices = [Index(value = ["sourceId"]), Index(value = ["ranAt"])]
)
data class DiscoveryLogEntity(
    @PrimaryKey val id: String,
    val sourceId: String,
    val sourceName: String = "",
    val ranAt: Long = 0L,
    val fetchedCount: Int = 0,
    val insertedCount: Int = 0,
    val dedupedCount: Int = 0,
    val status: String = "SUCCESS",
    val errorMessage: String = ""
)

data class CategoryCountRow(
    val categoryId: String,
    val count: Int
)

data class SuttaCountsRow(
    val parittaCount: Int,
    val mangalaCount: Int,
    val ratanaCount: Int,
    val mettaCount: Int,
    val dhammacakkaCount: Int
)

data class AudioSearchIndexRow(
    val id: String,
    val canonicalUrl: String,
    val audioUrl: String,
    val localFilePath: String,
    val title: String,
    val sayadawId: String,
    val sayadawName: String,
    val section: String?,
    val categoryId: String,
    val categoryName: String,
    val sourceName: String,
    val searchBlob: String,
    val publishedDate: Long,
    val mediaType: String
)

data class SayadawSlugRow(
    val id: String,
    val englishSlug: String
)

@Dao
interface CatalogDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCategories(categories: List<CategoryEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCategoriesIgnore(categories: List<CategoryEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCategory(category: CategoryEntity)

    @Query("DELETE FROM categories WHERE id = :id")
    suspend fun deleteCategoryById(id: String)

    @Query("SELECT * FROM categories ORDER BY sortOrder ASC, id ASC")
    fun observeCategories(): Flow<List<CategoryEntity>>

    @Query("SELECT categoryId, COUNT(*) as count FROM dhamma_audios WHERE sourceId NOT LIKE '%-en' AND mediaType = 'AUDIO' AND available = 1 GROUP BY categoryId")
    fun observeCategoryCounts(): Flow<List<CategoryCountRow>>

    @Query("SELECT categoryId, COUNT(*) as count FROM dhamma_audios WHERE sourceId NOT LIKE '%-en' AND mediaType = :mediaType AND available = 1 GROUP BY categoryId")
    fun observeCategoryCountsByType(mediaType: String): Flow<List<CategoryCountRow>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertSayadawsIgnore(sayadaws: List<SayadawEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSayadaw(sayadaw: SayadawEntity)

    @Query("DELETE FROM sayadaws WHERE id = :id")
    suspend fun deleteSayadawById(id: String)

    @Query("DELETE FROM dhamma_audios WHERE sourceId LIKE '%-en'")
    suspend fun pruneEnglishAudios()

    @Query("DELETE FROM sayadaws WHERE language = 'en' OR sourceId LIKE '%-en'")
    suspend fun pruneEnglishSayadaws()

    @Query("SELECT * FROM sayadaws WHERE id = :id LIMIT 1")
    suspend fun getSayadawById(id: String): SayadawEntity?

    @Query("SELECT * FROM sayadaws WHERE language != 'en' AND sourceId NOT LIKE '%-en' ORDER BY priorityScore DESC, totalAudioCount DESC, name ASC, id ASC")
    fun observeAllSayadaws(): Flow<List<SayadawEntity>>

    @Query("SELECT * FROM sayadaws WHERE (indexed = 1 OR featured = 1) AND language != 'en' AND sourceId NOT LIKE '%-en' ORDER BY priorityScore DESC, totalAudioCount DESC, name ASC, id ASC LIMIT :limit")
    fun observeFeaturedSayadaws(limit: Int = 14): Flow<List<SayadawEntity>>

    @Query("SELECT * FROM sayadaws WHERE language != 'en' AND sourceId NOT LIKE '%-en' ORDER BY totalAudioCount DESC, priorityScore DESC, name ASC, id ASC LIMIT :limit")
    fun observePopularSayadaws(limit: Int = 16): Flow<List<SayadawEntity>>

    @Query("SELECT * FROM sayadaws WHERE indexed = 0 AND language != 'en' AND sourceId NOT LIKE '%-en' ORDER BY priorityScore DESC, name ASC, id ASC LIMIT :limit")
    suspend fun getTopUnindexedSayadaws(limit: Int): List<SayadawEntity>

    @Query("SELECT COUNT(*) FROM sayadaws WHERE language != 'en' AND sourceId NOT LIKE '%-en'")
    fun observeSayadawCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM sayadaws WHERE indexed = 1 AND language != 'en' AND sourceId NOT LIKE '%-en'")
    fun observeIndexedSayadawCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM sayadaws WHERE photoUrl != '' AND language != 'en' AND sourceId NOT LIKE '%-en'")
    fun observeSayadawsWithPhotosCount(): Flow<Int>

    @Query(
        "UPDATE sayadaws SET photoUrl = CASE WHEN :photoUrl != '' THEN :photoUrl ELSE photoUrl END, " +
            "indexed = 1, totalAudioCount = :audioCount, featured = :featured, lastSyncedAt = :syncedAt " +
            "WHERE id = :id"
    )
    suspend fun markSayadawIndexed(
        id: String,
        photoUrl: String,
        audioCount: Int,
        featured: Boolean,
        syncedAt: Long
    )

    @Query("UPDATE sayadaws SET pageUrl = :pageUrl WHERE id = :id AND pageUrl = ''")
    suspend fun updateSayadawPageUrlIfBlank(id: String, pageUrl: String)

    @Query("UPDATE sayadaws SET photoUrl = :photoUrl WHERE id = :id AND photoUrl = ''")
    suspend fun updateSayadawPhotoIfBlank(id: String, photoUrl: String)

    @Query(
        "UPDATE sayadaws SET " +
            "totalAudioCount = (SELECT COUNT(*) FROM dhamma_audios WHERE sayadawId = sayadaws.id AND sourceId NOT LIKE '%-en' AND available = 1), " +
            "indexed = CASE WHEN (SELECT COUNT(*) FROM dhamma_audios WHERE sayadawId = sayadaws.id AND sourceId NOT LIKE '%-en' AND available = 1) > 0 THEN 1 ELSE indexed END"
    )
    suspend fun refreshSayadawCountsFromAudios()

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAudiosIgnoreDuplicates(audios: List<DhammaAudioEntity>): List<Long>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAudio(audio: DhammaAudioEntity)

    @Query("DELETE FROM dhamma_audios WHERE id = :id")
    suspend fun deleteAudioById(id: String)

    @Query("SELECT COUNT(*) FROM dhamma_audios WHERE sourceId NOT LIKE '%-en' AND mediaType = 'AUDIO' AND available = 1")
    fun observeAudioCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM dhamma_audios WHERE sourceId NOT LIKE '%-en' AND mediaType = :mediaType AND available = 1")
    fun observeMediaCount(mediaType: String): Flow<Int>

    @Query("SELECT COUNT(*) FROM dhamma_audios WHERE sayadawId = :sayadawId AND sourceId NOT LIKE '%-en' AND available = 1")
    suspend fun countAudiosForSayadaw(sayadawId: String): Int

    @Query("SELECT * FROM dhamma_audios WHERE sourceId NOT LIKE '%-en' AND mediaType = 'AUDIO' AND available = 1 ORDER BY publishedDate DESC, id ASC LIMIT :limit")
    fun observeLatestAudios(limit: Int = 12): Flow<List<DhammaAudioEntity>>

    @Query("SELECT * FROM dhamma_audios ORDER BY publishedDate DESC, id ASC LIMIT :limit")
    fun observeAllAudiosAdmin(limit: Int = 500): Flow<List<DhammaAudioEntity>>

    @Query("SELECT * FROM dhamma_audios WHERE sayadawId = :sayadawId AND sourceId NOT LIKE '%-en' AND mediaType = 'AUDIO' AND available = 1 ORDER BY publishedDate DESC, title ASC, id ASC")
    suspend fun getAudiosBySayadaw(sayadawId: String): List<DhammaAudioEntity>

    @Query("SELECT * FROM dhamma_audios WHERE sayadawId = :sayadawId AND sourceId NOT LIKE '%-en' AND mediaType = :mediaType AND available = 1 ORDER BY publishedDate DESC, title ASC, id ASC")
    suspend fun getMediaBySayadawAndType(sayadawId: String, mediaType: String): List<DhammaAudioEntity>

    @Query("SELECT * FROM dhamma_audios WHERE id IN (:ids)")
    suspend fun getAudiosByIds(ids: List<String>): List<DhammaAudioEntity>

    @Query("SELECT * FROM dhamma_audios WHERE id = :id LIMIT 1")
    suspend fun getAudioById(id: String): DhammaAudioEntity?

    @Query("SELECT * FROM dhamma_audios WHERE canonicalUrl = :canonicalUrl LIMIT 1")
    suspend fun getAudioByCanonicalUrl(canonicalUrl: String): DhammaAudioEntity?

    @Query("SELECT * FROM dhamma_audios WHERE fileHash != '' AND fileHash = :fileHash LIMIT 1")
    suspend fun getAudioByFileHash(fileHash: String): DhammaAudioEntity?

    @Query("SELECT * FROM dhamma_audios WHERE sourceId NOT LIKE '%-en' ORDER BY id ASC")
    suspend fun getAllAudiosForDedup(): List<DhammaAudioEntity>

    @Query(
        "UPDATE dhamma_audios SET " +
            "durationSec = CASE WHEN durationSec = 0 AND :durationSec > 0 THEN :durationSec ELSE durationSec END, " +
            "thumbnailUrl = CASE WHEN thumbnailUrl = '' AND :thumbnailUrl != '' THEN :thumbnailUrl ELSE thumbnailUrl END, " +
            "fileSizeBytes = CASE WHEN fileSizeBytes = 0 AND :fileSizeBytes > 0 THEN :fileSizeBytes ELSE fileSizeBytes END, " +
            "pageCount = CASE WHEN pageCount = 0 AND :pageCount > 0 THEN :pageCount ELSE pageCount END, " +
            "localFilePath = CASE WHEN localFilePath = '' AND :localFilePath != '' THEN :localFilePath ELSE localFilePath END, " +
            "fileHash = CASE WHEN fileHash = '' AND :fileHash != '' THEN :fileHash ELSE fileHash END " +
            "WHERE id = :id"
    )
    suspend fun enrichAudioMetadataIfBlank(
        id: String,
        durationSec: Int,
        thumbnailUrl: String,
        fileSizeBytes: Long,
        pageCount: Int,
        localFilePath: String,
        fileHash: String
    )

    @Query("UPDATE dhamma_audios SET durationSec = :durationSec WHERE id = :audioId AND durationSec = 0")
    suspend fun updateDurationIfUnknown(audioId: String, durationSec: Int)

    @Query(
        "UPDATE dhamma_audios SET localFilePath = :localFilePath, " +
            "fileSizeBytes = CASE WHEN :fileSizeBytes > 0 THEN :fileSizeBytes ELSE fileSizeBytes END, " +
            "fileHash = CASE WHEN :fileHash != '' THEN :fileHash ELSE fileHash END " +
            "WHERE id = :id"
    )
    suspend fun updateMediaOfflineMetadata(id: String, localFilePath: String, fileSizeBytes: Long, fileHash: String)

    @Query("UPDATE dhamma_audios SET pageCount = :pageCount WHERE id = :id AND :pageCount > 0")
    suspend fun updatePdfPageCount(id: String, pageCount: Int)

    @Query(
        "UPDATE dhamma_audios SET available = :available, " +
            "fileSizeBytes = CASE WHEN :fileSizeBytes > 0 THEN :fileSizeBytes ELSE fileSizeBytes END " +
            "WHERE id = :id"
    )
    suspend fun updateMediaAvailability(id: String, available: Boolean, fileSizeBytes: Long)

    @Query(
        "SELECT * FROM dhamma_audios " +
            "WHERE sourceId NOT LIKE '%-en' " +
            "AND mediaType = :mediaType " +
            "AND available = 1 " +
            "AND (:categoryId = 'all' OR categoryId = :categoryId) " +
            "AND (:q = '' OR searchBlob LIKE '%' || :q || '%' OR title LIKE '%' || :q || '%' OR sayadawName LIKE '%' || :q || '%') " +
            "ORDER BY " +
            "CASE WHEN :sort = 'title' THEN title END ASC, " +
            "CASE WHEN :sort = 'sayadaw' THEN sayadawName END ASC, " +
            "publishedDate DESC, id ASC " +
            "LIMIT :limit OFFSET :offset"
    )
    suspend fun queryAudios(
        categoryId: String,
        q: String,
        sort: String,
        limit: Int,
        offset: Int,
        mediaType: String = "AUDIO"
    ): List<DhammaAudioEntity>

    @Query(
        "SELECT COUNT(*) FROM dhamma_audios " +
            "WHERE sourceId NOT LIKE '%-en' " +
            "AND mediaType = :mediaType " +
            "AND available = 1 " +
            "AND (:categoryId = 'all' OR categoryId = :categoryId) " +
            "AND (:q = '' OR searchBlob LIKE '%' || :q || '%' OR title LIKE '%' || :q || '%' OR sayadawName LIKE '%' || :q || '%')"
    )
    suspend fun countQueryAudios(categoryId: String, q: String, mediaType: String = "AUDIO"): Int

    @Query(
        "SELECT COUNT(*) FROM dhamma_audios " +
            "WHERE sourceId NOT LIKE '%-en' AND mediaType = 'AUDIO' AND available = 1 AND (searchBlob LIKE '%' || :keyword || '%' OR title LIKE '%' || :keyword || '%')"
    )
    suspend fun countKeywordMatches(keyword: String): Int

    @Query(
        "SELECT " +
            "COALESCE(SUM(CASE WHEN searchBlob LIKE '%' || :paritta || '%' OR title LIKE '%' || :paritta || '%' THEN 1 ELSE 0 END), 0) AS parittaCount, " +
            "COALESCE(SUM(CASE WHEN searchBlob LIKE '%' || :mangala || '%' OR title LIKE '%' || :mangala || '%' THEN 1 ELSE 0 END), 0) AS mangalaCount, " +
            "COALESCE(SUM(CASE WHEN searchBlob LIKE '%' || :ratana || '%' OR title LIKE '%' || :ratana || '%' THEN 1 ELSE 0 END), 0) AS ratanaCount, " +
            "COALESCE(SUM(CASE WHEN searchBlob LIKE '%' || :metta || '%' OR title LIKE '%' || :metta || '%' THEN 1 ELSE 0 END), 0) AS mettaCount, " +
            "COALESCE(SUM(CASE WHEN searchBlob LIKE '%' || :dhammacakka || '%' OR title LIKE '%' || :dhammacakka || '%' THEN 1 ELSE 0 END), 0) AS dhammacakkaCount " +
            "FROM dhamma_audios WHERE sourceId NOT LIKE '%-en' AND mediaType = 'AUDIO' AND available = 1"
    )
    suspend fun countHomeSuttasSinglePass(
        paritta: String,
        mangala: String,
        ratana: String,
        metta: String,
        dhammacakka: String
    ): SuttaCountsRow

    @Query(
        "SELECT * FROM dhamma_audios " +
            "WHERE sourceId NOT LIKE '%-en' AND mediaType = 'AUDIO' AND available = 1 AND (searchBlob LIKE '%' || :keyword || '%' OR title LIKE '%' || :keyword || '%') " +
            "ORDER BY publishedDate DESC, id ASC LIMIT :limit"
    )
    suspend fun searchByKeyword(keyword: String, limit: Int = 20): List<DhammaAudioEntity>

    @Query(
        "SELECT COUNT(*) || ':' || COALESCE(MAX(publishedDate), 0) || ':' || COALESCE(SUM(LENGTH(title)), 0) || ':' || COALESCE(SUM(LENGTH(mediaType)), 0) " +
            "FROM dhamma_audios WHERE sourceId NOT LIKE '%-en' AND available = 1"
    )
    suspend fun getAudioIndexSignature(): String?

    @Query(
        "SELECT COUNT(*) || ':' || COALESCE(SUM(LENGTH(englishSlug)), 0) FROM sayadaws WHERE language != 'en' AND sourceId NOT LIKE '%-en'"
    )
    suspend fun getSayadawIndexSignature(): String?

    @Query(
        "SELECT COUNT(*) || ':' || COALESCE(MAX(publishedDate), 0) || ':' || COALESCE(SUM(LENGTH(title)), 0) " +
            "FROM dhamma_audios WHERE sourceId NOT LIKE '%-en' AND mediaType = :mediaType AND available = 1"
    )
    suspend fun getMediaIndexSignature(mediaType: String): String?

    @Query(
        "SELECT id, canonicalUrl, audioUrl, localFilePath, title, sayadawId, sayadawName, section, categoryId, categoryName, sourceName, searchBlob, publishedDate, mediaType " +
            "FROM dhamma_audios WHERE sourceId NOT LIKE '%-en' AND available = 1 ORDER BY publishedDate DESC, id ASC"
    )
    suspend fun loadAudioSearchIndexRows(): List<AudioSearchIndexRow>

    @Query(
        "SELECT id, canonicalUrl, audioUrl, localFilePath, title, sayadawId, sayadawName, section, categoryId, categoryName, sourceName, searchBlob, publishedDate, mediaType " +
            "FROM dhamma_audios WHERE sourceId NOT LIKE '%-en' AND mediaType = :mediaType AND available = 1 ORDER BY publishedDate DESC, id ASC"
    )
    suspend fun loadAudioSearchIndexRowsByType(mediaType: String): List<AudioSearchIndexRow>

    @Query("SELECT id, englishSlug FROM sayadaws WHERE englishSlug != ''")
    suspend fun loadSayadawSlugs(): List<SayadawSlugRow>
}

@Dao
interface FavoriteDao {
    @Query("SELECT * FROM favorites WHERE deleted = 0 ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<FavoriteEntity>>

    @Query("SELECT * FROM favorites WHERE ownerUid = :ownerUid AND deleted = 0 ORDER BY createdAt DESC")
    fun observeAllForOwner(ownerUid: String): Flow<List<FavoriteEntity>>

    @Query("SELECT * FROM favorites WHERE deleted = 0")
    suspend fun getAllOnce(): List<FavoriteEntity>

    @Query("SELECT * FROM favorites WHERE ownerUid = :ownerUid")
    suspend fun getAllForOwnerIncludingDeleted(ownerUid: String): List<FavoriteEntity>

    @Query("SELECT COUNT(*) FROM favorites WHERE ownerUid = :ownerUid AND syncPending = 1")
    suspend fun countPendingForOwner(ownerUid: String): Int

    @Query("SELECT COUNT(*) FROM favorites WHERE ownerUid = :ownerUid AND deleted = 0")
    suspend fun countActiveForOwner(ownerUid: String): Int

    @Query("SELECT * FROM favorites WHERE ownerUid = :ownerUid AND itemType = :itemType AND itemId = :itemId LIMIT 1")
    suspend fun getByOwnerAndItem(ownerUid: String, itemType: String, itemId: String): FavoriteEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: FavoriteEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: FavoriteEntity)

    @Query("UPDATE favorites SET syncPending = 0 WHERE id IN (:ids)")
    suspend fun markSynced(ids: List<String>)

    @Query("UPDATE favorites SET deleted = 1, syncPending = :syncPending, updatedAt = :updatedAt WHERE id = :id")
    suspend fun softDeleteById(id: String, updatedAt: Long, syncPending: Boolean)

    @Query("SELECT * FROM favorites")
    suspend fun getAllIncludingDeleted(): List<FavoriteEntity>

    @Query("UPDATE favorites SET itemId = :newItemId, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateItemId(id: String, newItemId: String, updatedAt: Long)

    @Query("DELETE FROM favorites WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM favorites WHERE ownerUid = :ownerUid")
    suspend fun deleteAllForOwner(ownerUid: String)
}

@Dao
interface PlaylistDao {
    @Query("SELECT * FROM playlists WHERE deleted = 0 ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<PlaylistEntity>>

    @Query("SELECT * FROM playlists WHERE ownerUid = :ownerUid AND deleted = 0 ORDER BY updatedAt DESC")
    fun observeAllForOwner(ownerUid: String): Flow<List<PlaylistEntity>>

    @Query("SELECT * FROM playlists WHERE deleted = 0")
    suspend fun getAllOnce(): List<PlaylistEntity>

    @Query("SELECT * FROM playlists WHERE ownerUid = :ownerUid")
    suspend fun getAllForOwnerIncludingDeleted(ownerUid: String): List<PlaylistEntity>

    @Query("SELECT COUNT(*) FROM playlists WHERE ownerUid = :ownerUid AND syncPending = 1")
    suspend fun countPendingForOwner(ownerUid: String): Int

    @Query("SELECT COUNT(*) FROM playlists WHERE ownerUid = :ownerUid AND deleted = 0")
    suspend fun countActiveForOwner(ownerUid: String): Int

    @Query("SELECT * FROM playlists WHERE id = :id AND deleted = 0 LIMIT 1")
    suspend fun getById(id: String): PlaylistEntity?

    @Query("SELECT * FROM playlists WHERE id = :id LIMIT 1")
    suspend fun getByIdIncludingDeleted(id: String): PlaylistEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(playlist: PlaylistEntity)

    @Query("UPDATE playlists SET syncPending = 0 WHERE id IN (:ids)")
    suspend fun markSynced(ids: List<String>)

    @Query("UPDATE playlists SET deleted = 1, syncPending = :syncPending, updatedAt = :updatedAt WHERE id = :id")
    suspend fun softDeleteById(id: String, updatedAt: Long, syncPending: Boolean)

    @Query("SELECT * FROM playlists")
    suspend fun getAllIncludingDeleted(): List<PlaylistEntity>

    @Query("DELETE FROM playlists WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM playlists WHERE ownerUid = :ownerUid")
    suspend fun deleteAllForOwner(ownerUid: String)
}

@Dao
interface DownloadDao {
    @Query("SELECT * FROM downloads ORDER BY downloadedAt DESC")
    fun observeAll(): Flow<List<DownloadEntity>>

    @Query("SELECT * FROM downloads")
    suspend fun getAllOnce(): List<DownloadEntity>

    @Query("SELECT * FROM downloads WHERE audioId = :audioId LIMIT 1")
    suspend fun getById(audioId: String): DownloadEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(record: DownloadEntity)

    @Query(
        "UPDATE downloads SET status = :status, progress = :progress, bytesDownloaded = :bytes, " +
            "totalBytes = CASE WHEN :total > 0 THEN :total ELSE totalBytes END, " +
            "localFilePath = CASE WHEN :localPath != '' THEN :localPath ELSE localFilePath END, " +
            "errorMessage = :error WHERE audioId = :audioId"
    )
    suspend fun updateState(
        audioId: String,
        status: String,
        progress: Int,
        bytes: Long,
        total: Long,
        localPath: String,
        error: String?
    )

    @Query(
        "UPDATE downloads SET status = 'completed', progress = 100, bytesDownloaded = :size, totalBytes = :size, " +
            "localFilePath = :localPath, " +
            "fileHash = CASE WHEN :fileHash != '' THEN :fileHash ELSE fileHash END, " +
            "pageCount = CASE WHEN :pageCount > 0 THEN :pageCount ELSE pageCount END, " +
            "errorMessage = NULL WHERE audioId = :audioId"
    )
    suspend fun updateCompletedMetadata(
        audioId: String,
        localPath: String,
        size: Long,
        fileHash: String,
        pageCount: Int
    )

    @Query("UPDATE downloads SET status = 'paused' WHERE status = 'downloading'")
    suspend fun pauseAllActive()

    @Query("DELETE FROM downloads WHERE audioId = :audioId")
    suspend fun deleteById(audioId: String)

    @Query("DELETE FROM downloads")
    suspend fun deleteAll()
}

@Dao
interface PlaybackProgressDao {
    @Query("SELECT * FROM playback_progress WHERE ownerUid = '' AND mediaType = 'AUDIO' AND deleted = 0 AND completed = 0 AND positionSec > 5 ORDER BY updatedAt DESC LIMIT 1")
    fun observeContinueListening(): Flow<PlaybackProgressEntity?>

    @Query("SELECT * FROM playback_progress WHERE ownerUid = :ownerUid AND mediaType = 'AUDIO' AND deleted = 0 AND completed = 0 AND positionSec > 5 ORDER BY updatedAt DESC LIMIT 1")
    fun observeContinueListeningForOwner(ownerUid: String): Flow<PlaybackProgressEntity?>

    @Query("SELECT * FROM playback_progress WHERE ownerUid = :ownerUid AND mediaType = 'VIDEO' AND deleted = 0 AND completed = 0 AND positionSec > 0 ORDER BY updatedAt DESC LIMIT 1")
    fun observeContinueWatchingForOwner(ownerUid: String): Flow<PlaybackProgressEntity?>

    @Query("SELECT * FROM playback_progress WHERE ownerUid = :ownerUid AND mediaType = 'PDF' AND deleted = 0 AND completed = 0 AND lastReadPage > 0 ORDER BY updatedAt DESC LIMIT 1")
    fun observeContinueReadingForOwner(ownerUid: String): Flow<PlaybackProgressEntity?>

    @Query("SELECT * FROM playback_progress WHERE ownerUid = '' AND deleted = 0 ORDER BY updatedAt DESC LIMIT 20")
    fun observeRecentlyPlayed(): Flow<List<PlaybackProgressEntity>>

    @Query("SELECT * FROM playback_progress WHERE ownerUid = :ownerUid AND deleted = 0 ORDER BY updatedAt DESC LIMIT 30")
    fun observeRecentlyPlayedForOwner(ownerUid: String): Flow<List<PlaybackProgressEntity>>

    @Query("SELECT * FROM playback_progress WHERE ownerUid = :ownerUid AND mediaType = :mediaType AND deleted = 0 ORDER BY updatedAt DESC LIMIT 30")
    fun observeHistoryForOwnerAndType(ownerUid: String, mediaType: String): Flow<List<PlaybackProgressEntity>>

    @Query("SELECT * FROM playback_progress WHERE deleted = 0 ORDER BY updatedAt DESC LIMIT 50")
    suspend fun getAllOnce(): List<PlaybackProgressEntity>

    @Query("SELECT * FROM playback_progress WHERE ownerUid = :ownerUid")
    suspend fun getAllForOwnerIncludingDeleted(ownerUid: String): List<PlaybackProgressEntity>

    @Query("SELECT COUNT(*) FROM playback_progress WHERE ownerUid = :ownerUid AND syncPending = 1")
    suspend fun countPendingForOwner(ownerUid: String): Int

    @Query("SELECT COUNT(*) FROM playback_progress WHERE ownerUid = :ownerUid AND deleted = 0")
    suspend fun countActiveForOwner(ownerUid: String): Int

    @Query("SELECT * FROM playback_progress WHERE audioId = :audioId AND ownerUid = '' AND deleted = 0 LIMIT 1")
    suspend fun getById(audioId: String): PlaybackProgressEntity?

    @Query("SELECT * FROM playback_progress WHERE audioId = :audioId AND ownerUid = :ownerUid AND deleted = 0 LIMIT 1")
    suspend fun getByIdForOwner(audioId: String, ownerUid: String): PlaybackProgressEntity?

    @Query("SELECT * FROM playback_progress WHERE audioId = :audioId AND ownerUid = :ownerUid LIMIT 1")
    suspend fun getByIdIncludingDeleted(audioId: String, ownerUid: String): PlaybackProgressEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(progress: PlaybackProgressEntity)

    @Query("UPDATE playback_progress SET syncPending = 0 WHERE ownerUid = :ownerUid AND audioId IN (:audioIds)")
    suspend fun markSyncedForOwner(ownerUid: String, audioIds: List<String>)

    @Query("SELECT * FROM playback_progress")
    suspend fun getAllIncludingDeleted(): List<PlaybackProgressEntity>

    @Query("DELETE FROM playback_progress WHERE audioId = :audioId AND ownerUid = :ownerUid")
    suspend fun deleteByAudioIdAndOwner(audioId: String, ownerUid: String)

    @Query("DELETE FROM playback_progress WHERE ownerUid = :ownerUid")
    suspend fun deleteAllForOwner(ownerUid: String)
}

@Dao
interface BookmarkDao {
    @Query("SELECT * FROM bookmarks WHERE ownerUid = :ownerUid AND deleted = 0 ORDER BY createdAt DESC")
    fun observeAllForOwner(ownerUid: String): Flow<List<BookmarkEntity>>

    @Query("SELECT * FROM bookmarks WHERE ownerUid = :ownerUid AND mediaId = :mediaId AND deleted = 0 ORDER BY positionSec ASC, pageNumber ASC, createdAt DESC")
    fun observeForMediaAndOwner(ownerUid: String, mediaId: String): Flow<List<BookmarkEntity>>

    @Query("SELECT * FROM bookmarks WHERE ownerUid = :ownerUid")
    suspend fun getAllForOwnerIncludingDeleted(ownerUid: String): List<BookmarkEntity>

    @Query("SELECT * FROM bookmarks WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): BookmarkEntity?

    @Query("SELECT COUNT(*) FROM bookmarks WHERE ownerUid = :ownerUid AND syncPending = 1")
    suspend fun countPendingForOwner(ownerUid: String): Int

    @Query("SELECT COUNT(*) FROM bookmarks WHERE ownerUid = :ownerUid AND deleted = 0")
    suspend fun countActiveForOwner(ownerUid: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: BookmarkEntity)

    @Query("UPDATE bookmarks SET deleted = 1, syncPending = :syncPending, updatedAt = :updatedAt WHERE id = :id")
    suspend fun softDeleteById(id: String, updatedAt: Long, syncPending: Boolean)

    @Query("UPDATE bookmarks SET syncPending = 0 WHERE id IN (:ids)")
    suspend fun markSynced(ids: List<String>)

    @Query("SELECT * FROM bookmarks")
    suspend fun getAllIncludingDeleted(): List<BookmarkEntity>

    @Query("UPDATE bookmarks SET mediaId = :newMediaId, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateMediaId(id: String, newMediaId: String, updatedAt: Long)

    @Query("DELETE FROM bookmarks WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM bookmarks WHERE ownerUid = :ownerUid")
    suspend fun deleteAllForOwner(ownerUid: String)
}

@Dao
interface SearchHistoryDao {
    @Query("SELECT * FROM search_history ORDER BY searchedAt DESC LIMIT 16")
    fun observeRecent(): Flow<List<SearchHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: SearchHistoryEntity)

    @Query("DELETE FROM search_history")
    suspend fun clearAll()
}

@Dao
interface AppSettingsDao {
    @Query("SELECT * FROM app_settings WHERE ownerUid = '' LIMIT 1")
    fun observeSettings(): Flow<AppSettingsEntity?>

    @Query("SELECT * FROM app_settings WHERE ownerUid = :ownerUid LIMIT 1")
    fun observeSettingsForOwner(ownerUid: String): Flow<AppSettingsEntity?>

    @Query("SELECT * FROM app_settings WHERE ownerUid = '' LIMIT 1")
    suspend fun getOnce(): AppSettingsEntity?

    @Query("SELECT * FROM app_settings WHERE ownerUid = :ownerUid LIMIT 1")
    suspend fun getOnceForOwner(ownerUid: String): AppSettingsEntity?

    @Query("SELECT COUNT(*) FROM app_settings WHERE ownerUid = :ownerUid AND syncPending = 1")
    suspend fun countPendingForOwner(ownerUid: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(settings: AppSettingsEntity)

    @Query("UPDATE app_settings SET syncPending = 0 WHERE ownerUid = :ownerUid")
    suspend fun markSyncedForOwner(ownerUid: String)

    @Query("DELETE FROM app_settings WHERE ownerUid = :ownerUid")
    suspend fun deleteForOwner(ownerUid: String)
}

@Dao
interface DhammaEventDao {
    @Query(
        "SELECT * FROM dhamma_events " +
            "WHERE verificationStatus = 'VERIFIED' " +
            "ORDER BY pinned DESC, startTimeEpochMs ASC, updatedAt DESC"
    )
    fun observeVerifiedEvents(): Flow<List<DhammaEventEntity>>

    @Query("SELECT * FROM dhamma_events ORDER BY pinned DESC, updatedAt DESC")
    fun observeAllEvents(): Flow<List<DhammaEventEntity>>

    @Query("SELECT * FROM dhamma_events ORDER BY updatedAt DESC")
    suspend fun getAllOnce(): List<DhammaEventEntity>

    @Query("SELECT * FROM dhamma_events WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): DhammaEventEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEvent(event: DhammaEventEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEvents(events: List<DhammaEventEntity>)

    @Query("DELETE FROM dhamma_events WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM dhamma_events WHERE id NOT IN (:keepIds) AND verificationStatus = 'VERIFIED'")
    suspend fun deleteVerifiedNotIn(keepIds: List<String>)

    @Query("DELETE FROM dhamma_events WHERE verificationStatus != 'VERIFIED' AND updatedAt < :olderThanMs")
    suspend fun pruneUnverifiedOlderThan(olderThanMs: Long)

    @Query("SELECT * FROM event_reminders")
    fun observeReminders(): Flow<List<EventReminderEntity>>

    @Query("SELECT * FROM event_reminders WHERE eventId = :eventId LIMIT 1")
    suspend fun getReminder(eventId: String): EventReminderEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertReminder(reminder: EventReminderEntity)

    @Query("DELETE FROM event_reminders WHERE eventId = :eventId")
    suspend fun deleteReminder(eventId: String)

    @Query("SELECT * FROM event_sources ORDER BY createdAt DESC, name ASC")
    fun observeSources(): Flow<List<EventSourceEntity>>

    @Query("SELECT * FROM event_sources ORDER BY createdAt DESC, name ASC")
    suspend fun getAllSourcesOnce(): List<EventSourceEntity>

    @Query("SELECT * FROM event_sources WHERE id = :id LIMIT 1")
    suspend fun getSourceById(id: String): EventSourceEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSource(source: EventSourceEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSources(sources: List<EventSourceEntity>)

    @Query("UPDATE event_sources SET active = :active WHERE id = :id")
    suspend fun setSourceActive(id: String, active: Boolean)

    @Query("DELETE FROM event_sources WHERE id = :id")
    suspend fun deleteSourceById(id: String)

    @Query("SELECT * FROM discovery_logs ORDER BY ranAt DESC LIMIT :limit")
    fun observeDiscoveryLogs(limit: Int = 200): Flow<List<DiscoveryLogEntity>>

    @Query("SELECT * FROM discovery_logs ORDER BY ranAt DESC")
    suspend fun getDiscoveryLogsOnce(): List<DiscoveryLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDiscoveryLog(log: DiscoveryLogEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDiscoveryLogs(logs: List<DiscoveryLogEntity>)

    @Query("SELECT * FROM event_verifications ORDER BY verifiedAt DESC LIMIT :limit")
    fun observeVerifications(limit: Int = 200): Flow<List<EventVerificationEntity>>

    @Query("SELECT * FROM event_verifications ORDER BY verifiedAt DESC")
    suspend fun getVerificationsOnce(): List<EventVerificationEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVerification(entry: EventVerificationEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVerifications(entries: List<EventVerificationEntity>)
}

@Dao
interface AdminAccountDao {
    @Query("SELECT COUNT(*) FROM admin_accounts")
    fun observeAccountCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM admin_accounts")
    suspend fun countAccounts(): Int

    @Query("SELECT * FROM admin_accounts WHERE id = 'primary_admin' LIMIT 1")
    suspend fun getPrimaryAccount(): AdminAccountEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAccount(account: AdminAccountEntity)

    @Query(
        "UPDATE admin_accounts SET failedAttempts = :failedAttempts, lockedUntilEpochMs = :lockedUntilEpochMs, " +
            "updatedAt = :updatedAt WHERE id = :id"
    )
    suspend fun updateRateLimit(id: String, failedAttempts: Int, lockedUntilEpochMs: Long, updatedAt: Long)

    @Query(
        "UPDATE admin_accounts SET failedAttempts = 0, lockedUntilEpochMs = 0, lastLoginAt = :lastLoginAt, " +
            "updatedAt = :updatedAt WHERE id = :id"
    )
    suspend fun markLoginSuccess(id: String, lastLoginAt: Long, updatedAt: Long)

    @Query(
        "UPDATE admin_accounts SET passwordHash = :passwordHash, recoveryCodeHash = :recoveryCodeHash, " +
            "failedAttempts = 0, lockedUntilEpochMs = 0, updatedAt = :updatedAt WHERE id = :id"
    )
    suspend fun updateCredentials(id: String, passwordHash: String, recoveryCodeHash: String, updatedAt: Long)

    @Query(
        "UPDATE admin_accounts SET sessionTimeoutMinutes = :timeoutMinutes, " +
            "optionalSyncEndpointUrl = :optionalSyncEndpointUrl, updatedAt = :updatedAt WHERE id = :id"
    )
    suspend fun updatePreferences(
        id: String,
        timeoutMinutes: Int,
        optionalSyncEndpointUrl: String,
        updatedAt: Long
    )

    @Query("DELETE FROM admin_accounts")
    suspend fun deleteAllAccountsForTest()
}

@Database(
    entities = [
        CategoryEntity::class,
        SayadawEntity::class,
        DhammaAudioEntity::class,
        FavoriteEntity::class,
        PlaylistEntity::class,
        DownloadEntity::class,
        PlaybackProgressEntity::class,
        BookmarkEntity::class,
        SearchHistoryEntity::class,
        AppSettingsEntity::class,
        DhammaEventEntity::class,
        EventReminderEntity::class,
        AdminAccountEntity::class,
        EventSourceEntity::class,
        EventVerificationEntity::class,
        DiscoveryLogEntity::class
    ],
    version = 8,
    exportSchema = false
)
abstract class DhammaDatabase : RoomDatabase() {
    abstract fun catalogDao(): CatalogDao
    abstract fun favoriteDao(): FavoriteDao
    abstract fun playlistDao(): PlaylistDao
    abstract fun downloadDao(): DownloadDao
    abstract fun playbackProgressDao(): PlaybackProgressDao
    abstract fun bookmarkDao(): BookmarkDao
    abstract fun searchHistoryDao(): SearchHistoryDao
    abstract fun appSettingsDao(): AppSettingsDao
    abstract fun dhammaEventDao(): DhammaEventDao
    abstract fun adminAccountDao(): AdminAccountDao

    companion object {
        @Volatile
        private var INSTANCE: DhammaDatabase? = null

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `dhamma_events` (
                        `id` TEXT NOT NULL,
                        `dedupKey` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `sayadawName` TEXT NOT NULL,
                        `eventDateText` TEXT NOT NULL,
                        `startTimeEpochMs` INTEGER NOT NULL,
                        `endTimeEpochMs` INTEGER NOT NULL,
                        `timezoneId` TEXT NOT NULL,
                        `location` TEXT NOT NULL,
                        `organizer` TEXT NOT NULL,
                        `description` TEXT NOT NULL,
                        `posterUrl` TEXT NOT NULL,
                        `sourcePlatform` TEXT NOT NULL,
                        `sourcePageName` TEXT NOT NULL,
                        `sourceUrl` TEXT NOT NULL,
                        `liveUrl` TEXT NOT NULL,
                        `verificationStatus` TEXT NOT NULL,
                        `lifecycleStatus` TEXT NOT NULL,
                        `pinned` INTEGER NOT NULL,
                        `discoveredAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS `index_dhamma_events_dedupKey` ON `dhamma_events` (`dedupKey`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_dhamma_events_verificationStatus_startTimeEpochMs` ON `dhamma_events` (`verificationStatus`, `startTimeEpochMs`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_dhamma_events_lifecycleStatus` ON `dhamma_events` (`lifecycleStatus`)"
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `event_reminders` (
                        `eventId` TEXT NOT NULL,
                        `scheduledAtMs` INTEGER NOT NULL,
                        `leadMinutes` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        PRIMARY KEY(`eventId`)
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                runCatching {
                    db.execSQL(
                        "ALTER TABLE `dhamma_events` ADD COLUMN `sayadawPhotoUrl` TEXT NOT NULL DEFAULT ''"
                    )
                }
                runCatching {
                    db.execSQL(
                        "ALTER TABLE `dhamma_events` ADD COLUMN `categoryName` TEXT NOT NULL DEFAULT 'ဓမ္မသဘင်'"
                    )
                }
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_dhamma_events_lifecycleStatus` ON `dhamma_events` (`lifecycleStatus`)"
                )
                val reminderCols = mutableSetOf<String>()
                db.query("PRAGMA table_info(`event_reminders`)").use { cursor ->
                    val nameIdx = cursor.getColumnIndex("name")
                    while (cursor.moveToNext()) {
                        if (nameIdx >= 0) reminderCols.add(cursor.getString(nameIdx))
                    }
                }
                if (reminderCols.isEmpty() || "createdAt" !in reminderCols || "enabled" in reminderCols) {
                    db.execSQL(
                        """
                        CREATE TABLE IF NOT EXISTS `event_reminders_new` (
                            `eventId` TEXT NOT NULL,
                            `scheduledAtMs` INTEGER NOT NULL,
                            `leadMinutes` INTEGER NOT NULL,
                            `createdAt` INTEGER NOT NULL,
                            PRIMARY KEY(`eventId`)
                        )
                        """.trimIndent()
                    )
                    if (reminderCols.isNotEmpty()) {
                        val whereClause = if ("enabled" in reminderCols) " WHERE `enabled` = 1" else ""
                        val createdExpr = if ("createdAt" in reminderCols) "`createdAt`" else "0"
                        db.execSQL(
                            "INSERT OR REPLACE INTO `event_reminders_new` (`eventId`, `scheduledAtMs`, `leadMinutes`, `createdAt`) " +
                                "SELECT `eventId`, `scheduledAtMs`, `leadMinutes`, $createdExpr FROM `event_reminders`$whereClause"
                        )
                    }
                    db.execSQL("DROP TABLE IF EXISTS `event_reminders`")
                    db.execSQL("ALTER TABLE `event_reminders_new` RENAME TO `event_reminders`")
                }
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `admin_accounts` (
                        `id` TEXT NOT NULL,
                        `username` TEXT NOT NULL,
                        `passwordHash` TEXT NOT NULL,
                        `recoveryCodeHash` TEXT NOT NULL,
                        `role` TEXT NOT NULL,
                        `failedAttempts` INTEGER NOT NULL,
                        `lockedUntilEpochMs` INTEGER NOT NULL,
                        `sessionTimeoutMinutes` INTEGER NOT NULL,
                        `optionalSyncEndpointUrl` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        `lastLoginAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS `index_admin_accounts_username` ON `admin_accounts` (`username`)"
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `event_sources` (
                        `id` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `platform` TEXT NOT NULL,
                        `channelOrPageId` TEXT NOT NULL,
                        `feedOrPageUrl` TEXT NOT NULL,
                        `keywordsFilter` TEXT NOT NULL,
                        `active` INTEGER NOT NULL,
                        `lastPolledAt` INTEGER NOT NULL,
                        `lastStatus` TEXT NOT NULL,
                        `lastErrorMessage` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_event_sources_active` ON `event_sources` (`active`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_event_sources_platform` ON `event_sources` (`platform`)"
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `event_verifications` (
                        `id` TEXT NOT NULL,
                        `eventId` TEXT NOT NULL,
                        `actionType` TEXT NOT NULL,
                        `adminActor` TEXT NOT NULL,
                        `previousStatus` TEXT NOT NULL,
                        `newStatus` TEXT NOT NULL,
                        `note` TEXT NOT NULL,
                        `verifiedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_event_verifications_eventId` ON `event_verifications` (`eventId`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_event_verifications_verifiedAt` ON `event_verifications` (`verifiedAt`)"
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `discovery_logs` (
                        `id` TEXT NOT NULL,
                        `sourceId` TEXT NOT NULL,
                        `sourceName` TEXT NOT NULL,
                        `ranAt` INTEGER NOT NULL,
                        `fetchedCount` INTEGER NOT NULL,
                        `insertedCount` INTEGER NOT NULL,
                        `dedupedCount` INTEGER NOT NULL,
                        `status` TEXT NOT NULL,
                        `errorMessage` TEXT NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_discovery_logs_sourceId` ON `discovery_logs` (`sourceId`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_discovery_logs_ranAt` ON `discovery_logs` (`ranAt`)"
                )
            }
        }

        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                fun existingColumns(table: String): Set<String> {
                    val cols = HashSet<String>()
                    db.query("PRAGMA table_info(`$table`)").use { cursor ->
                        val nameIdx = cursor.getColumnIndex("name")
                        while (cursor.moveToNext()) {
                            if (nameIdx >= 0) cols.add(cursor.getString(nameIdx))
                        }
                    }
                    return cols
                }

                val audioCols = existingColumns("dhamma_audios")
                if ("mediaType" !in audioCols) {
                    db.execSQL("ALTER TABLE `dhamma_audios` ADD COLUMN `mediaType` TEXT NOT NULL DEFAULT 'AUDIO'")
                }
                if ("fileSizeBytes" !in audioCols) {
                    db.execSQL("ALTER TABLE `dhamma_audios` ADD COLUMN `fileSizeBytes` INTEGER NOT NULL DEFAULT 0")
                }
                if ("pageCount" !in audioCols) {
                    db.execSQL("ALTER TABLE `dhamma_audios` ADD COLUMN `pageCount` INTEGER NOT NULL DEFAULT 0")
                }
                if ("localFilePath" !in audioCols) {
                    db.execSQL("ALTER TABLE `dhamma_audios` ADD COLUMN `localFilePath` TEXT NOT NULL DEFAULT ''")
                }
                if ("fileHash" !in audioCols) {
                    db.execSQL("ALTER TABLE `dhamma_audios` ADD COLUMN `fileHash` TEXT NOT NULL DEFAULT ''")
                }
                if ("available" !in audioCols) {
                    db.execSQL("ALTER TABLE `dhamma_audios` ADD COLUMN `available` INTEGER NOT NULL DEFAULT 1")
                }
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_dhamma_audios_mediaType` ON `dhamma_audios` (`mediaType`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_dhamma_audios_sayadawId_mediaType` ON `dhamma_audios` (`sayadawId`, `mediaType`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_dhamma_audios_fileHash` ON `dhamma_audios` (`fileHash`)")

                val downloadCols = existingColumns("downloads")
                if ("mediaType" !in downloadCols) {
                    db.execSQL("ALTER TABLE `downloads` ADD COLUMN `mediaType` TEXT NOT NULL DEFAULT 'AUDIO'")
                }
                if ("pageCount" !in downloadCols) {
                    db.execSQL("ALTER TABLE `downloads` ADD COLUMN `pageCount` INTEGER NOT NULL DEFAULT 0")
                }
                if ("fileHash" !in downloadCols) {
                    db.execSQL("ALTER TABLE `downloads` ADD COLUMN `fileHash` TEXT NOT NULL DEFAULT ''")
                }
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_downloads_mediaType_status` ON `downloads` (`mediaType`, `status`)")

                val progressCols = existingColumns("playback_progress")
                if ("mediaType" !in progressCols) {
                    db.execSQL("ALTER TABLE `playback_progress` ADD COLUMN `mediaType` TEXT NOT NULL DEFAULT 'AUDIO'")
                }
                if ("lastReadPage" !in progressCols) {
                    db.execSQL("ALTER TABLE `playback_progress` ADD COLUMN `lastReadPage` INTEGER NOT NULL DEFAULT 0")
                }
                if ("totalPages" !in progressCols) {
                    db.execSQL("ALTER TABLE `playback_progress` ADD COLUMN `totalPages` INTEGER NOT NULL DEFAULT 0")
                }
            }
        }

        val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                fun existingColumns(table: String): Set<String> {
                    val cols = HashSet<String>()
                    db.query("PRAGMA table_info(`$table`)").use { cursor ->
                        val nameIdx = cursor.getColumnIndex("name")
                        while (cursor.moveToNext()) {
                            if (nameIdx >= 0) cols.add(cursor.getString(nameIdx))
                        }
                    }
                    return cols
                }

                // 1. Add resolution column to dhamma_audios & downloads
                if ("resolution" !in existingColumns("dhamma_audios")) {
                    db.execSQL("ALTER TABLE `dhamma_audios` ADD COLUMN `resolution` TEXT NOT NULL DEFAULT ''")
                }
                if ("resolution" !in existingColumns("downloads")) {
                    db.execSQL("ALTER TABLE `downloads` ADD COLUMN `resolution` TEXT NOT NULL DEFAULT ''")
                }

                // 2. Rebuild favorites for multi-account ownerUid + sync metadata
                val favCols = existingColumns("favorites")
                if ("ownerUid" !in favCols) {
                    db.execSQL(
                        """
                        CREATE TABLE IF NOT EXISTS `favorites_new` (
                            `id` TEXT NOT NULL,
                            `itemType` TEXT NOT NULL,
                            `itemId` TEXT NOT NULL,
                            `title` TEXT NOT NULL,
                            `subtitle` TEXT NOT NULL,
                            `createdAt` INTEGER NOT NULL,
                            `ownerUid` TEXT NOT NULL,
                            `syncPending` INTEGER NOT NULL,
                            `deleted` INTEGER NOT NULL,
                            `updatedAt` INTEGER NOT NULL,
                            PRIMARY KEY(`id`)
                        )
                        """.trimIndent()
                    )
                    db.execSQL(
                        "INSERT OR REPLACE INTO `favorites_new` (`id`, `itemType`, `itemId`, `title`, `subtitle`, `createdAt`, `ownerUid`, `syncPending`, `deleted`, `updatedAt`) " +
                            "SELECT `id`, `itemType`, `itemId`, `title`, `subtitle`, `createdAt`, '', 0, 0, `createdAt` FROM `favorites`"
                    )
                    db.execSQL("DROP TABLE IF EXISTS `favorites`")
                    db.execSQL("ALTER TABLE `favorites_new` RENAME TO `favorites`")
                }
                db.execSQL("DROP INDEX IF EXISTS `index_favorites_itemType_itemId`")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_favorites_ownerUid_itemType_itemId` ON `favorites` (`ownerUid`, `itemType`, `itemId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_favorites_ownerUid_deleted` ON `favorites` (`ownerUid`, `deleted`)")

                // 3. Upgrade playlists with ownerUid + sync metadata
                val plCols = existingColumns("playlists")
                if ("ownerUid" !in plCols) {
                    db.execSQL("ALTER TABLE `playlists` ADD COLUMN `ownerUid` TEXT NOT NULL DEFAULT ''")
                }
                if ("syncPending" !in plCols) {
                    db.execSQL("ALTER TABLE `playlists` ADD COLUMN `syncPending` INTEGER NOT NULL DEFAULT 0")
                }
                if ("deleted" !in plCols) {
                    db.execSQL("ALTER TABLE `playlists` ADD COLUMN `deleted` INTEGER NOT NULL DEFAULT 0")
                }
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_playlists_ownerUid_deleted` ON `playlists` (`ownerUid`, `deleted`)")

                // 4. Rebuild playback_progress with composite PK (audioId, ownerUid)
                val progCols = existingColumns("playback_progress")
                if ("ownerUid" !in progCols) {
                    db.execSQL(
                        """
                        CREATE TABLE IF NOT EXISTS `playback_progress_new` (
                            `audioId` TEXT NOT NULL,
                            `title` TEXT NOT NULL,
                            `teacherId` TEXT NOT NULL,
                            `teacherName` TEXT NOT NULL,
                            `categoryId` TEXT NOT NULL,
                            `categoryName` TEXT NOT NULL,
                            `audioUrl` TEXT NOT NULL,
                            `coverUrl` TEXT NOT NULL,
                            `format` TEXT NOT NULL,
                            `positionSec` INTEGER NOT NULL,
                            `durationSec` INTEGER NOT NULL,
                            `completed` INTEGER NOT NULL,
                            `updatedAt` INTEGER NOT NULL,
                            `mediaType` TEXT NOT NULL,
                            `lastReadPage` INTEGER NOT NULL,
                            `totalPages` INTEGER NOT NULL,
                            `ownerUid` TEXT NOT NULL,
                            `syncPending` INTEGER NOT NULL,
                            `deleted` INTEGER NOT NULL,
                            PRIMARY KEY(`audioId`, `ownerUid`)
                        )
                        """.trimIndent()
                    )
                    db.execSQL(
                        "INSERT OR REPLACE INTO `playback_progress_new` " +
                            "(`audioId`, `title`, `teacherId`, `teacherName`, `categoryId`, `categoryName`, `audioUrl`, `coverUrl`, `format`, `positionSec`, `durationSec`, `completed`, `updatedAt`, `mediaType`, `lastReadPage`, `totalPages`, `ownerUid`, `syncPending`, `deleted`) " +
                            "SELECT `audioId`, `title`, `teacherId`, `teacherName`, `categoryId`, `categoryName`, `audioUrl`, `coverUrl`, `format`, `positionSec`, `durationSec`, `completed`, `updatedAt`, `mediaType`, `lastReadPage`, `totalPages`, '', 0, 0 FROM `playback_progress`"
                    )
                    db.execSQL("DROP TABLE IF EXISTS `playback_progress`")
                    db.execSQL("ALTER TABLE `playback_progress_new` RENAME TO `playback_progress`")
                }
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_playback_progress_updatedAt` ON `playback_progress` (`updatedAt`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_playback_progress_ownerUid_mediaType_deleted` ON `playback_progress` (`ownerUid`, `mediaType`, `deleted`)")

                // 5. Rebuild app_settings with ownerUid PK & new preferences
                val setCols = existingColumns("app_settings")
                if ("ownerUid" !in setCols || "id" in setCols) {
                    db.execSQL(
                        """
                        CREATE TABLE IF NOT EXISTS `app_settings_new` (
                            `ownerUid` TEXT NOT NULL,
                            `darkTheme` INTEGER NOT NULL,
                            `audioQuality` TEXT NOT NULL,
                            `defaultSpeed` REAL NOT NULL,
                            `wifiOnlyDownload` INTEGER NOT NULL,
                            `autoOfflineSave` INTEGER NOT NULL,
                            `allowMobileDataDownload` INTEGER NOT NULL,
                            `pdfContinuousMode` INTEGER NOT NULL,
                            `notificationsEnabled` INTEGER NOT NULL,
                            `updatedAt` INTEGER NOT NULL,
                            `syncPending` INTEGER NOT NULL,
                            PRIMARY KEY(`ownerUid`)
                        )
                        """.trimIndent()
                    )
                    db.execSQL(
                        "INSERT OR REPLACE INTO `app_settings_new` " +
                            "(`ownerUid`, `darkTheme`, `audioQuality`, `defaultSpeed`, `wifiOnlyDownload`, `autoOfflineSave`, `allowMobileDataDownload`, `pdfContinuousMode`, `notificationsEnabled`, `updatedAt`, `syncPending`) " +
                            "SELECT '', `darkTheme`, `audioQuality`, `defaultSpeed`, `wifiOnlyDownload`, 0, 1, 1, `notificationsEnabled`, `updatedAt`, 0 FROM `app_settings` LIMIT 1"
                    )
                    db.execSQL("DROP TABLE IF EXISTS `app_settings`")
                    db.execSQL("ALTER TABLE `app_settings_new` RENAME TO `app_settings`")
                }

                // 6. Create bookmarks table
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `bookmarks` (
                        `id` TEXT NOT NULL,
                        `mediaId` TEXT NOT NULL,
                        `mediaType` TEXT NOT NULL,
                        `positionSec` INTEGER NOT NULL,
                        `pageNumber` INTEGER NOT NULL,
                        `note` TEXT NOT NULL,
                        `ownerUid` TEXT NOT NULL,
                        `syncPending` INTEGER NOT NULL,
                        `deleted` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_bookmarks_ownerUid_mediaId_deleted` ON `bookmarks` (`ownerUid`, `mediaId`, `deleted`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_bookmarks_ownerUid_updatedAt` ON `bookmarks` (`ownerUid`, `updatedAt`)")
            }
        }

        fun getInstance(context: Context): DhammaDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    DhammaDatabase::class.java,
                    "dhamma_audio_pro.db"
                )
                    .setJournalMode(JournalMode.WRITE_AHEAD_LOGGING)
                    .addMigrations(MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8)
                    .addCallback(object : Callback() {
                        override fun onOpen(db: SupportSQLiteDatabase) {
                            super.onOpen(db)
                            runCatching {
                                db.execSQL("PRAGMA busy_timeout=5000")
                                db.execSQL("PRAGMA synchronous=NORMAL")
                            }
                        }
                    })
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
