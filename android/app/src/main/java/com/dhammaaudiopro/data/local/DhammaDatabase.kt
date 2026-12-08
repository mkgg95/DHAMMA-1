package com.dhammaaudiopro.data.local

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

// ---------------------------------------------------------------------------
// Catalog Entities — Indexed for 50,000+ Dhamma Talks with Duplicate Guard
// ---------------------------------------------------------------------------

@Entity(
    tableName = "sources",
    indices = [Index(value = ["permissionStatus"])]
)
data class SourceEntity(
    @PrimaryKey val id: String,
    val name: String,
    val permissionStatus: String, // "authorized" | "pending_review" | "unconfigured"
    val streamingAllowed: Boolean,
    val downloadAllowed: Boolean,
    val lastSyncDate: Long? = null
)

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
    val photoUrl: String = "",
    val biography: String = "",
    val verified: Boolean = true,
    val featured: Boolean = false,
    val totalAudioCount: Int = 0,
    val sourceId: String = "",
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
        // Unique canonical URL prevents duplicate talks across incremental syncs
        Index(value = ["canonicalUrl"], unique = true),
        Index(value = ["sayadawId", "publishedDate"]),
        Index(value = ["categoryId", "publishedDate"]),
        Index(value = ["sourceId"]),
        Index(value = ["title"]),
        Index(value = ["playableStatus"])
    ]
)
data class DhammaAudioEntity(
    @PrimaryKey val id: String,
    val canonicalUrl: String,
    val title: String,
    val sayadawId: String,
    val sayadawName: String,
    val audioUrl: String,
    val durationSec: Int = 0,
    val categoryId: String,
    val categoryName: String,
    val thumbnailUrl: String = "",
    val sourceId: String,
    val format: String = "MP3",
    val publishedDate: Long = 0L,
    val verified: Boolean = true,
    val playableStatus: String = "unchecked", // "playable" | "broken" | "unchecked"
    val downloadable: Boolean = true
)

// ---------------------------------------------------------------------------
// Local-Only Listener Personal Entities (Zero Firebase Auth for regular users)
// ---------------------------------------------------------------------------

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
    val audioIdsJson: String = "[]",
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
    val coverUrl: String,
    val remoteAudioUrl: String,
    val localFilePath: String,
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
    val teacherName: String,
    val audioUrl: String = "",
    val coverUrl: String = "",
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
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
    val darkTheme: Boolean = true,
    val audioQuality: String = "high",
    val defaultSpeed: Float = 1.0f,
    val wifiOnlyDownload: Boolean = false,
    val notificationsEnabled: Boolean = true,
    val updatedAt: Long = System.currentTimeMillis()
)

// ---------------------------------------------------------------------------
// DAOs with Paginated Queries (50,000+ ready)
// ---------------------------------------------------------------------------

@Dao
interface CatalogDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSources(sources: List<SourceEntity>)

    @Query("SELECT * FROM sources ORDER BY name ASC")
    fun observeSources(): Flow<List<SourceEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCategories(categories: List<CategoryEntity>)

    @Query("SELECT * FROM categories ORDER BY sortOrder ASC")
    fun observeCategories(): Flow<List<CategoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSayadaws(sayadaws: List<SayadawEntity>)

    @Query("SELECT * FROM sayadaws ORDER BY totalAudioCount DESC, name ASC LIMIT :limit OFFSET :offset")
    suspend fun getSayadawsPage(limit: Int, offset: Int): List<SayadawEntity>

    @Query("SELECT * FROM sayadaws WHERE name LIKE '%' || :q || '%' ORDER BY totalAudioCount DESC LIMIT :limit OFFSET :offset")
    suspend fun searchSayadawsPage(q: String, limit: Int, offset: Int): List<SayadawEntity>

    @Query("SELECT COUNT(*) FROM sayadaws")
    suspend fun countSayadaws(): Int

    // IGNORE preserves existing records & enforces canonicalUrl duplicate guard during incremental sync
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAudiosIgnoreDuplicates(audios: List<DhammaAudioEntity>): List<Long>

    @Query("SELECT * FROM dhamma_audios WHERE sayadawId = :sayadawId ORDER BY publishedDate DESC LIMIT :limit OFFSET :offset")
    suspend fun getAudiosBySayadawPage(sayadawId: String, limit: Int, offset: Int): List<DhammaAudioEntity>

    @Query("SELECT * FROM dhamma_audios WHERE categoryId = :categoryId ORDER BY publishedDate DESC LIMIT :limit OFFSET :offset")
    suspend fun getAudiosByCategoryPage(categoryId: String, limit: Int, offset: Int): List<DhammaAudioEntity>

    @Query(
        "SELECT * FROM dhamma_audios " +
        "WHERE title LIKE '%' || :q || '%' OR sayadawName LIKE '%' || :q || '%' " +
        "ORDER BY publishedDate DESC LIMIT :limit OFFSET :offset"
    )
    suspend fun searchAudiosPage(q: String, limit: Int, offset: Int): List<DhammaAudioEntity>

    @Query("SELECT COUNT(*) FROM dhamma_audios")
    suspend fun countAudios(): Int

    @Query("UPDATE dhamma_audios SET playableStatus = :status WHERE id = :audioId")
    suspend fun updatePlayableStatus(audioId: String, status: String)
}

@Dao
interface FavoriteDao {
    @Query("SELECT * FROM favorites ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<FavoriteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: FavoriteEntity)

    @Query("DELETE FROM favorites WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface PlaylistDao {
    @Query("SELECT * FROM playlists ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<PlaylistEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(playlist: PlaylistEntity)

    @Query("DELETE FROM playlists WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface DownloadDao {
    @Query("SELECT * FROM downloads ORDER BY downloadedAt DESC")
    fun observeAll(): Flow<List<DownloadEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(record: DownloadEntity)

    @Query("DELETE FROM downloads WHERE audioId = :audioId")
    suspend fun deleteById(audioId: String)

    @Query("SELECT COALESCE(SUM(bytesDownloaded), 0) FROM downloads WHERE status = 'completed'")
    fun observeTotalCompletedBytes(): Flow<Long>
}

@Dao
interface PlaybackProgressDao {
    @Query("SELECT * FROM playback_progress WHERE completed = 0 AND positionMs > 5000 ORDER BY updatedAt DESC LIMIT 1")
    fun observeContinueListening(): Flow<PlaybackProgressEntity?>

    @Query("SELECT * FROM playback_progress ORDER BY updatedAt DESC LIMIT 20")
    fun observeRecentlyPlayed(): Flow<List<PlaybackProgressEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(progress: PlaybackProgressEntity)
}

@Dao
interface SearchHistoryDao {
    @Query("SELECT * FROM search_history ORDER BY searchedAt DESC LIMIT 20")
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

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(settings: AppSettingsEntity)
}

@Database(
    entities = [
        SourceEntity::class,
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
    version = 3,
    exportSchema = true
)
abstract class DhammaDatabase : RoomDatabase() {
    abstract fun catalogDao(): CatalogDao
    abstract fun favoriteDao(): FavoriteDao
    abstract fun playlistDao(): PlaylistDao
    abstract fun downloadDao(): DownloadDao
    abstract fun playbackProgressDao(): PlaybackProgressDao
    abstract fun searchHistoryDao(): SearchHistoryDao
    abstract fun appSettingsDao(): AppSettingsDao
}
