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
        Index(value = ["title"])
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
    val searchBlob: String = ""
)

@Entity(
    tableName = "favorites",
    indices = [Index(value = ["itemType", "itemId"], unique = true)]
)
data class FavoriteEntity(
    @PrimaryKey val id: String,
    val itemType: String, // "audio" | "teacher"
    val itemId: String,
    val title: String,
    val subtitle: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey val id: String,
    val name: String,
    val description: String = "",
    val audioIdsCsv: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "downloads",
    indices = [Index(value = ["status"]), Index(value = ["sayadawId"])]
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
    val downloadedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "playback_progress",
    indices = [Index(value = ["updatedAt"])]
)
data class PlaybackProgressEntity(
    @PrimaryKey val audioId: String,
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
    @PrimaryKey val id: Int = 1,
    val darkTheme: Boolean = false,
    val audioQuality: String = "high",
    val defaultSpeed: Float = 1.0f,
    val wifiOnlyDownload: Boolean = false,
    val notificationsEnabled: Boolean = true,
    val updatedAt: Long = System.currentTimeMillis()
)

data class CategoryCountRow(
    val categoryId: String,
    val count: Int
)

@Dao
interface CatalogDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCategories(categories: List<CategoryEntity>)

    @Query("SELECT * FROM categories ORDER BY sortOrder ASC")
    fun observeCategories(): Flow<List<CategoryEntity>>

    @Query("SELECT categoryId, COUNT(*) as count FROM dhamma_audios GROUP BY categoryId")
    fun observeCategoryCounts(): Flow<List<CategoryCountRow>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertSayadawsIgnore(sayadaws: List<SayadawEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSayadaw(sayadaw: SayadawEntity)

    @Query("SELECT * FROM sayadaws WHERE id = :id LIMIT 1")
    suspend fun getSayadawById(id: String): SayadawEntity?

    @Query("SELECT * FROM sayadaws ORDER BY priorityScore DESC, totalAudioCount DESC, name ASC")
    fun observeAllSayadaws(): Flow<List<SayadawEntity>>

    @Query("SELECT * FROM sayadaws WHERE indexed = 1 OR featured = 1 ORDER BY priorityScore DESC, totalAudioCount DESC LIMIT :limit")
    fun observeFeaturedSayadaws(limit: Int = 14): Flow<List<SayadawEntity>>

    @Query("SELECT * FROM sayadaws ORDER BY totalAudioCount DESC, priorityScore DESC, name ASC LIMIT :limit")
    fun observePopularSayadaws(limit: Int = 16): Flow<List<SayadawEntity>>

    @Query("SELECT * FROM sayadaws WHERE indexed = 0 ORDER BY priorityScore DESC, name ASC LIMIT :limit")
    suspend fun getTopUnindexedSayadaws(limit: Int): List<SayadawEntity>

    @Query("SELECT COUNT(*) FROM sayadaws")
    fun observeSayadawCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM sayadaws WHERE indexed = 1")
    fun observeIndexedSayadawCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM sayadaws WHERE photoUrl != ''")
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

    @Query(
        "UPDATE sayadaws SET " +
            "totalAudioCount = MAX(totalAudioCount, (SELECT COUNT(*) FROM dhamma_audios WHERE sayadawId = sayadaws.id)), " +
            "indexed = CASE WHEN (SELECT COUNT(*) FROM dhamma_audios WHERE sayadawId = sayadaws.id) > 0 THEN 1 ELSE indexed END"
    )
    suspend fun refreshSayadawCountsFromAudios()

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAudiosIgnoreDuplicates(audios: List<DhammaAudioEntity>): List<Long>

    @Query("SELECT COUNT(*) FROM dhamma_audios")
    fun observeAudioCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM dhamma_audios WHERE sayadawId = :sayadawId")
    suspend fun countAudiosForSayadaw(sayadawId: String): Int

    @Query("SELECT * FROM dhamma_audios ORDER BY publishedDate DESC LIMIT :limit")
    fun observeLatestAudios(limit: Int = 12): Flow<List<DhammaAudioEntity>>

    @Query("SELECT * FROM dhamma_audios WHERE sayadawId = :sayadawId ORDER BY publishedDate DESC, title ASC")
    suspend fun getAudiosBySayadaw(sayadawId: String): List<DhammaAudioEntity>

    @Query("SELECT * FROM dhamma_audios WHERE id IN (:ids)")
    suspend fun getAudiosByIds(ids: List<String>): List<DhammaAudioEntity>

    @Query("SELECT * FROM dhamma_audios WHERE id = :id LIMIT 1")
    suspend fun getAudioById(id: String): DhammaAudioEntity?

    @Query("UPDATE dhamma_audios SET durationSec = :durationSec WHERE id = :audioId AND durationSec = 0")
    suspend fun updateDurationIfUnknown(audioId: String, durationSec: Int)

    @Query(
        "SELECT * FROM dhamma_audios " +
            "WHERE (:categoryId = 'all' OR categoryId = :categoryId) " +
            "AND (:q = '' OR searchBlob LIKE '%' || :q || '%' OR title LIKE '%' || :q || '%' OR sayadawName LIKE '%' || :q || '%') " +
            "ORDER BY " +
            "CASE WHEN :sort = 'title' THEN title END ASC, " +
            "CASE WHEN :sort = 'sayadaw' THEN sayadawName END ASC, " +
            "publishedDate DESC " +
            "LIMIT :limit OFFSET :offset"
    )
    suspend fun queryAudios(
        categoryId: String,
        q: String,
        sort: String,
        limit: Int,
        offset: Int
    ): List<DhammaAudioEntity>

    @Query(
        "SELECT COUNT(*) FROM dhamma_audios " +
            "WHERE (:categoryId = 'all' OR categoryId = :categoryId) " +
            "AND (:q = '' OR searchBlob LIKE '%' || :q || '%' OR title LIKE '%' || :q || '%' OR sayadawName LIKE '%' || :q || '%')"
    )
    suspend fun countQueryAudios(categoryId: String, q: String): Int

    @Query(
        "SELECT COUNT(*) FROM dhamma_audios " +
            "WHERE searchBlob LIKE '%' || :keyword || '%' OR title LIKE '%' || :keyword || '%'"
    )
    suspend fun countKeywordMatches(keyword: String): Int

    @Query(
        "SELECT * FROM dhamma_audios " +
            "WHERE searchBlob LIKE '%' || :keyword || '%' OR title LIKE '%' || :keyword || '%' " +
            "ORDER BY publishedDate DESC LIMIT :limit"
    )
    suspend fun searchByKeyword(keyword: String, limit: Int = 20): List<DhammaAudioEntity>
}

@Dao
interface FavoriteDao {
    @Query("SELECT * FROM favorites ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<FavoriteEntity>>

    @Query("SELECT * FROM favorites")
    suspend fun getAllOnce(): List<FavoriteEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: FavoriteEntity)

    @Query("DELETE FROM favorites WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface PlaylistDao {
    @Query("SELECT * FROM playlists ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<PlaylistEntity>>

    @Query("SELECT * FROM playlists")
    suspend fun getAllOnce(): List<PlaylistEntity>

    @Query("SELECT * FROM playlists WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): PlaylistEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(playlist: PlaylistEntity)

    @Query("DELETE FROM playlists WHERE id = :id")
    suspend fun deleteById(id: String)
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

    @Query("UPDATE downloads SET status = 'paused' WHERE status = 'downloading'")
    suspend fun pauseAllActive()

    @Query("DELETE FROM downloads WHERE audioId = :audioId")
    suspend fun deleteById(audioId: String)

    @Query("DELETE FROM downloads")
    suspend fun deleteAll()
}

@Dao
interface PlaybackProgressDao {
    @Query("SELECT * FROM playback_progress WHERE completed = 0 AND positionSec > 5 ORDER BY updatedAt DESC LIMIT 1")
    fun observeContinueListening(): Flow<PlaybackProgressEntity?>

    @Query("SELECT * FROM playback_progress ORDER BY updatedAt DESC LIMIT 20")
    fun observeRecentlyPlayed(): Flow<List<PlaybackProgressEntity>>

    @Query("SELECT * FROM playback_progress ORDER BY updatedAt DESC LIMIT 50")
    suspend fun getAllOnce(): List<PlaybackProgressEntity>

    @Query("SELECT * FROM playback_progress WHERE audioId = :audioId LIMIT 1")
    suspend fun getById(audioId: String): PlaybackProgressEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(progress: PlaybackProgressEntity)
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
    @Query("SELECT * FROM app_settings WHERE id = 1")
    fun observeSettings(): Flow<AppSettingsEntity?>

    @Query("SELECT * FROM app_settings WHERE id = 1")
    suspend fun getOnce(): AppSettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(settings: AppSettingsEntity)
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
        SearchHistoryEntity::class,
        AppSettingsEntity::class
    ],
    version = 4,
    exportSchema = false
)
abstract class DhammaDatabase : RoomDatabase() {
    abstract fun catalogDao(): CatalogDao
    abstract fun favoriteDao(): FavoriteDao
    abstract fun playlistDao(): PlaylistDao
    abstract fun downloadDao(): DownloadDao
    abstract fun playbackProgressDao(): PlaybackProgressDao
    abstract fun searchHistoryDao(): SearchHistoryDao
    abstract fun appSettingsDao(): AppSettingsDao

    companion object {
        @Volatile
        private var INSTANCE: DhammaDatabase? = null

        fun getInstance(context: Context): DhammaDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    DhammaDatabase::class.java,
                    "dhamma_audio_pro.db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
