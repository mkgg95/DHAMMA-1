package com.dhammaaudiopro.data.remote

import android.content.Context
import android.util.Log
import androidx.room.withTransaction
import com.dhammaaudio.kmpzqx.R
import com.dhammaaudiopro.data.local.AppSettingsEntity
import com.dhammaaudiopro.data.local.BookmarkEntity
import com.dhammaaudiopro.data.local.DhammaDatabase
import com.dhammaaudiopro.data.local.FavoriteEntity
import com.dhammaaudiopro.data.local.PlaybackProgressEntity
import com.dhammaaudiopro.data.local.PlaylistEntity
import com.dhammaaudiopro.data.model.AccountUser
import com.dhammaaudiopro.data.model.DhammaMediaType
import com.dhammaaudiopro.data.model.PendingSyncSummary
import com.dhammaaudiopro.worker.DhammaDownloadManager
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import org.json.JSONObject

data class SyncAllResult(
    val pushedCount: Int = 0,
    val pulledCount: Int = 0,
    val syncedAt: Long = System.currentTimeMillis()
)

data class RestoreSummary(
    val favoritesRestored: Int = 0,
    val playlistsRestored: Int = 0,
    val listeningRestored: Int = 0,
    val watchingRestored: Int = 0,
    val readingRestored: Int = 0,
    val bookmarksRestored: Int = 0,
    val settingsRestored: Boolean = false
) {
    val totalRestored: Int
        get() = favoritesRestored + playlistsRestored + listeningRestored +
            watchingRestored + readingRestored + bookmarksRestored +
            if (settingsRestored) 1 else 0
}

class CloudSyncRepository(
    context: Context,
    private val db: DhammaDatabase
) {
    private val appContext: Context = context.applicationContext
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance(
        appContext.getString(R.string.firestore_database_id)
    )

    private val favoriteDao = db.favoriteDao()
    private val playlistDao = db.playlistDao()
    private val progressDao = db.playbackProgressDao()
    private val bookmarkDao = db.bookmarkDao()
    private val settingsDao = db.appSettingsDao()

    enum class OperationType {
        CREATE,
        UPDATE,
        DELETE,
        GET,
        LIST,
        WRITE
    }

    private data class BatchWriteOp(
        val ref: DocumentReference,
        val data: Map<String, Any>
    )

    suspend fun countGuestData(): Int = withContext(Dispatchers.IO) {
        favoriteDao.countActiveForOwner("") +
            playlistDao.countActiveForOwner("") +
            progressDao.countActiveForOwner("") +
            bookmarkDao.countActiveForOwner("")
    }

    suspend fun computePendingSummary(uid: String): PendingSyncSummary = withContext(Dispatchers.IO) {
        if (uid.isBlank()) return@withContext PendingSyncSummary()
        PendingSyncSummary(
            favorites = favoriteDao.countPendingForOwner(uid),
            playlists = playlistDao.countPendingForOwner(uid),
            bookmarks = bookmarkDao.countPendingForOwner(uid),
            progress = progressDao.countPendingForOwner(uid),
            settingsPending = settingsDao.countPendingForOwner(uid)
        )
    }

    suspend fun fetchLastSyncTimestamps(uid: String): Pair<Long, Long> = withContext(Dispatchers.IO) {
        if (uid.isBlank()) return@withContext 0L to 0L
        val path = "users/$uid"
        try {
            val snap = firestore.collection("users").document(uid).get().await()
            val lastSync = snap.getLong("lastSyncAt") ?: 0L
            val lastBackup = snap.getLong("lastBackupAt") ?: 0L
            lastSync to lastBackup
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            0L to 0L
        }
    }

    suspend fun syncAll(user: AccountUser, isExplicitBackup: Boolean): Result<SyncAllResult> =
        withContext(Dispatchers.IO) {
            val uid = user.uid
            if (!user.isSignedIn || uid.isBlank()) {
                return@withContext Result.failure(IllegalStateException("Google Account ဝင်ရောက်ထားခြင်း မရှိပါ"))
            }

            val userRef = firestore.collection("users").document(uid)
            val favCol = userRef.collection("favorites")
            val plCol = userRef.collection("playlists")
            val progCol = userRef.collection("progress")
            val bmCol = userRef.collection("bookmarks")
            val settingsRef = userRef.collection("settings").document("preferences")

            try {
                val now = System.currentTimeMillis()
                val batchOps = mutableListOf<BatchWriteOp>()
                var pulledCount = 0

                val syncedFavIds = mutableListOf<String>()
                val syncedPlaylistIds = mutableListOf<String>()
                val syncedProgressAudioIds = mutableListOf<String>()
                val syncedBookmarkIds = mutableListOf<String>()
                var markSettingsSynced = false

                // 1. Fetch remote snapshots
                val profileSnap = try {
                    userRef.get().await()
                } catch (e: Exception) {
                    handleFirestoreError(e, OperationType.GET, "users/$uid")
                    throw e
                }
                val remoteFavs = try {
                    favCol.get().await().documents.associateBy { it.id }
                } catch (e: Exception) {
                    handleFirestoreError(e, OperationType.LIST, "users/$uid/favorites")
                    throw e
                }
                val remotePlaylists = try {
                    plCol.get().await().documents.associateBy { it.id }
                } catch (e: Exception) {
                    handleFirestoreError(e, OperationType.LIST, "users/$uid/playlists")
                    throw e
                }
                val remoteProgress = try {
                    progCol.get().await().documents.associateBy { it.id }
                } catch (e: Exception) {
                    handleFirestoreError(e, OperationType.LIST, "users/$uid/progress")
                    throw e
                }
                val remoteBookmarks = try {
                    bmCol.get().await().documents.associateBy { it.id }
                } catch (e: Exception) {
                    handleFirestoreError(e, OperationType.LIST, "users/$uid/bookmarks")
                    throw e
                }
                val remoteSettingsSnap = try {
                    settingsRef.get().await()
                } catch (e: Exception) {
                    handleFirestoreError(e, OperationType.GET, "users/$uid/settings/preferences")
                    throw e
                }

                // 2. Two-way merge Favorites
                val localFavs = favoriteDao.getAllForOwnerIncludingDeleted(uid)
                val localFavByDocId = localFavs.associateBy { safeDocId("${it.itemType}_${it.itemId}") }
                val favUpserts = mutableListOf<FavoriteEntity>()

                for ((docId, remote) in remoteFavs) {
                    val itemType = remote.getString("itemType")?.takeIf { it == "audio" || it == "teacher" } ?: continue
                    val itemId = remote.getString("itemId")?.takeIf { it.isNotBlank() } ?: continue
                    val remoteUpdated = remote.getLong("clientUpdatedAt") ?: 0L
                    val remoteDeleted = remote.getBoolean("deleted") ?: false
                    val local = localFavByDocId[docId]
                    if (local == null || (!local.syncPending && remoteUpdated > local.updatedAt)) {
                        val localEntity = FavoriteEntity(
                            id = local?.id ?: "${uid}__${itemType}_${itemId}",
                            itemType = itemType,
                            itemId = itemId,
                            title = remote.getString("title").orEmpty(),
                            subtitle = remote.getString("subtitle").orEmpty(),
                            createdAt = local?.createdAt ?: remoteUpdated.takeIf { it > 0L } ?: now,
                            ownerUid = uid,
                            syncPending = false,
                            deleted = remoteDeleted,
                            updatedAt = remoteUpdated.takeIf { it > 0L } ?: now
                        )
                        favUpserts.add(localEntity)
                        if (local == null || local.updatedAt != localEntity.updatedAt || local.deleted != remoteDeleted) {
                            pulledCount += 1
                        }
                    }
                }

                for (local in localFavs) {
                    val docId = safeDocId("${local.itemType}_${local.itemId}")
                    val remote = remoteFavs[docId]
                    val remoteUpdated = remote?.getLong("clientUpdatedAt") ?: -1L
                    val shouldPush = local.syncPending ||
                        (remote == null && !local.deleted) ||
                        (isExplicitBackup && local.updatedAt >= remoteUpdated)
                    if (shouldPush) {
                        val createdAtField: Any = remote?.getTimestamp("createdAt") ?: FieldValue.serverTimestamp()
                        batchOps.add(
                            BatchWriteOp(
                                ref = favCol.document(docId),
                                data = mapOf(
                                    "id" to docId,
                                    "itemType" to if (local.itemType == "teacher") "teacher" else "audio",
                                    "itemId" to local.itemId.take(160).ifBlank { docId },
                                    "title" to local.title.take(400),
                                    "subtitle" to local.subtitle.take(400),
                                    "deleted" to local.deleted,
                                    "clientUpdatedAt" to local.updatedAt.coerceAtLeast(0L),
                                    "createdAt" to createdAtField,
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            )
                        )
                        if (local.syncPending) syncedFavIds.add(local.id)
                    }
                }

                // 3. Two-way merge Playlists
                val localPlaylists = playlistDao.getAllForOwnerIncludingDeleted(uid)
                val localPlByDocId = localPlaylists.associateBy { safeDocId(it.id) }
                val plUpserts = mutableListOf<PlaylistEntity>()

                for ((docId, remote) in remotePlaylists) {
                    val remoteUpdated = remote.getLong("clientUpdatedAt") ?: 0L
                    val remoteDeleted = remote.getBoolean("deleted") ?: false
                    val local = localPlByDocId[docId]
                    if (local == null || (!local.syncPending && remoteUpdated > local.updatedAt)) {
                        val idsList = (remote.get("audioIds") as? List<*>)
                            ?.mapNotNull { it?.toString()?.trim() }
                            ?.filter { it.isNotEmpty() }
                            ?.distinct()
                            .orEmpty()
                        val localEntity = PlaylistEntity(
                            id = local?.id ?: docId,
                            name = remote.getString("name").orEmpty().ifBlank { "Playlist" },
                            description = remote.getString("description").orEmpty(),
                            audioIdsCsv = idsList.joinToString(","),
                            createdAt = local?.createdAt ?: remoteUpdated.takeIf { it > 0L } ?: now,
                            updatedAt = remoteUpdated.takeIf { it > 0L } ?: now,
                            ownerUid = uid,
                            syncPending = false,
                            deleted = remoteDeleted
                        )
                        plUpserts.add(localEntity)
                        if (local == null || local.updatedAt != localEntity.updatedAt || local.deleted != remoteDeleted) {
                            pulledCount += 1
                        }
                    }
                }

                for (local in localPlaylists) {
                    val docId = safeDocId(local.id)
                    val remote = remotePlaylists[docId]
                    val remoteUpdated = remote?.getLong("clientUpdatedAt") ?: -1L
                    val shouldPush = local.syncPending ||
                        (remote == null && !local.deleted) ||
                        (isExplicitBackup && local.updatedAt >= remoteUpdated)
                    if (shouldPush) {
                        val createdAtField: Any = remote?.getTimestamp("createdAt") ?: FieldValue.serverTimestamp()
                        batchOps.add(
                            BatchWriteOp(
                                ref = plCol.document(docId),
                                data = mapOf(
                                    "id" to docId,
                                    "name" to local.name.take(160),
                                    "description" to local.description.take(500),
                                    "audioIds" to parseCsv(local.audioIdsCsv).distinct().take(200),
                                    "deleted" to local.deleted,
                                    "clientUpdatedAt" to local.updatedAt.coerceAtLeast(0L),
                                    "createdAt" to createdAtField,
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            )
                        )
                        if (local.syncPending) syncedPlaylistIds.add(local.id)
                    }
                }

                // 4. Two-way merge Progress (Audio, Video, PDF)
                val localProgressList = progressDao.getAllForOwnerIncludingDeleted(uid)
                val localProgByDocId = localProgressList.associateBy { safeDocId(it.audioId) }
                val progUpserts = mutableListOf<PlaybackProgressEntity>()

                for ((docId, remote) in remoteProgress) {
                    val remoteAudioId = remote.getString("audioId")?.takeIf { it.isNotBlank() } ?: docId
                    val remoteUpdated = remote.getLong("clientUpdatedAt") ?: 0L
                    val remoteDeleted = remote.getBoolean("deleted") ?: false
                    val local = localProgByDocId[docId]
                    if (local == null || (!local.syncPending && remoteUpdated > local.updatedAt)) {
                        val entity = PlaybackProgressEntity(
                            audioId = local?.audioId ?: remoteAudioId,
                            title = remote.getString("title").orEmpty(),
                            teacherId = remote.getString("teacherId").orEmpty(),
                            teacherName = remote.getString("teacherName").orEmpty(),
                            categoryId = remote.getString("categoryId").orEmpty().ifBlank { "cat-discourse" },
                            categoryName = remote.getString("categoryName").orEmpty(),
                            audioUrl = remote.getString("audioUrl").orEmpty(),
                            coverUrl = remote.getString("coverUrl").orEmpty(),
                            format = remote.getString("format").orEmpty().ifBlank { "MP3" },
                            positionSec = (remote.getLong("positionSec") ?: 0L).toInt().coerceIn(0, 864000),
                            durationSec = (remote.getLong("durationSec") ?: 0L).toInt().coerceIn(0, 864000),
                            completed = remote.getBoolean("completed") ?: false,
                            updatedAt = remoteUpdated.takeIf { it > 0L } ?: now,
                            mediaType = DhammaMediaType.fromRaw(remote.getString("mediaType")).name,
                            lastReadPage = (remote.getLong("lastReadPage") ?: 0L).toInt().coerceIn(0, 50000),
                            totalPages = (remote.getLong("totalPages") ?: 0L).toInt().coerceIn(0, 50000),
                            ownerUid = uid,
                            syncPending = false,
                            deleted = remoteDeleted
                        )
                        progUpserts.add(entity)
                        if (local == null || local.updatedAt != entity.updatedAt || local.deleted != remoteDeleted) {
                            pulledCount += 1
                        }
                    }
                }

                for (local in localProgressList) {
                    val docId = safeDocId(local.audioId)
                    val remote = remoteProgress[docId]
                    val remoteUpdated = remote?.getLong("clientUpdatedAt") ?: -1L
                    val shouldPush = local.syncPending ||
                        (remote == null && !local.deleted) ||
                        (isExplicitBackup && local.updatedAt >= remoteUpdated)
                    if (shouldPush) {
                        val createdAtField: Any = remote?.getTimestamp("createdAt") ?: FieldValue.serverTimestamp()
                        batchOps.add(
                            BatchWriteOp(
                                ref = progCol.document(docId),
                                data = mapOf(
                                    "audioId" to local.audioId.take(160).ifBlank { docId },
                                    "mediaType" to DhammaMediaType.fromRaw(local.mediaType).name,
                                    "title" to local.title.take(400),
                                    "teacherId" to local.teacherId.take(160),
                                    "teacherName" to local.teacherName.take(300),
                                    "categoryId" to local.categoryId.take(120),
                                    "categoryName" to local.categoryName.take(200),
                                    "audioUrl" to local.audioUrl.take(1024),
                                    "coverUrl" to local.coverUrl.take(1024),
                                    "format" to local.format.take(32),
                                    "positionSec" to local.positionSec.coerceIn(0, 864000),
                                    "durationSec" to local.durationSec.coerceIn(0, 864000),
                                    "lastReadPage" to local.lastReadPage.coerceIn(0, 50000),
                                    "totalPages" to local.totalPages.coerceIn(0, 50000),
                                    "completed" to local.completed,
                                    "deleted" to local.deleted,
                                    "clientUpdatedAt" to local.updatedAt.coerceAtLeast(0L),
                                    "createdAt" to createdAtField,
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            )
                        )
                        if (local.syncPending) syncedProgressAudioIds.add(local.audioId)
                    }
                }

                // 5. Two-way merge Bookmarks
                val localBookmarks = bookmarkDao.getAllForOwnerIncludingDeleted(uid)
                val localBmByDocId = localBookmarks.associateBy { safeDocId(it.id) }
                val bmUpserts = mutableListOf<BookmarkEntity>()

                for ((docId, remote) in remoteBookmarks) {
                    val remoteMediaId = remote.getString("mediaId")?.takeIf { it.isNotBlank() } ?: continue
                    val remoteUpdated = remote.getLong("clientUpdatedAt") ?: 0L
                    val remoteDeleted = remote.getBoolean("deleted") ?: false
                    val local = localBmByDocId[docId]
                    if (local == null || (!local.syncPending && remoteUpdated > local.updatedAt)) {
                        val entity = BookmarkEntity(
                            id = local?.id ?: docId,
                            mediaId = remoteMediaId,
                            mediaType = DhammaMediaType.fromRaw(remote.getString("mediaType")).name,
                            positionSec = (remote.getLong("positionSec") ?: 0L).toInt().coerceIn(0, 864000),
                            pageNumber = (remote.getLong("pageNumber") ?: 0L).toInt().coerceIn(0, 50000),
                            note = remote.getString("note").orEmpty(),
                            ownerUid = uid,
                            syncPending = false,
                            deleted = remoteDeleted,
                            createdAt = local?.createdAt ?: remoteUpdated.takeIf { it > 0L } ?: now,
                            updatedAt = remoteUpdated.takeIf { it > 0L } ?: now
                        )
                        bmUpserts.add(entity)
                        if (local == null || local.updatedAt != entity.updatedAt || local.deleted != remoteDeleted) {
                            pulledCount += 1
                        }
                    }
                }

                for (local in localBookmarks) {
                    val docId = safeDocId(local.id)
                    val remote = remoteBookmarks[docId]
                    val remoteUpdated = remote?.getLong("clientUpdatedAt") ?: -1L
                    val shouldPush = local.syncPending ||
                        (remote == null && !local.deleted) ||
                        (isExplicitBackup && local.updatedAt >= remoteUpdated)
                    if (shouldPush) {
                        val createdAtField: Any = remote?.getTimestamp("createdAt") ?: FieldValue.serverTimestamp()
                        batchOps.add(
                            BatchWriteOp(
                                ref = bmCol.document(docId),
                                data = mapOf(
                                    "id" to docId,
                                    "mediaId" to local.mediaId.take(160).ifBlank { docId },
                                    "mediaType" to DhammaMediaType.fromRaw(local.mediaType).name,
                                    "positionSec" to local.positionSec.coerceIn(0, 864000),
                                    "pageNumber" to local.pageNumber.coerceIn(0, 50000),
                                    "note" to local.note.take(500),
                                    "deleted" to local.deleted,
                                    "clientUpdatedAt" to local.updatedAt.coerceAtLeast(0L),
                                    "createdAt" to createdAtField,
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            )
                        )
                        if (local.syncPending) syncedBookmarkIds.add(local.id)
                    }
                }

                // 6. Two-way merge Settings
                val localSettings = settingsDao.getOnceForOwner(uid)
                val remoteSettingsUpdated = if (remoteSettingsSnap.exists()) {
                    remoteSettingsSnap.getLong("clientUpdatedAt") ?: 0L
                } else -1L
                var settingsToSaveLocal: AppSettingsEntity? = null

                if (remoteSettingsSnap.exists() &&
                    (localSettings == null || (!localSettings.syncPending && remoteSettingsUpdated > localSettings.updatedAt))
                ) {
                    settingsToSaveLocal = AppSettingsEntity(
                        ownerUid = uid,
                        darkTheme = false,
                        audioQuality = if (remoteSettingsSnap.getString("audioQuality") == "standard") "standard" else "high",
                        defaultSpeed = (remoteSettingsSnap.getDouble("defaultSpeed") ?: 1.0).toFloat().coerceIn(0.5f, 2.5f),
                        wifiOnlyDownload = remoteSettingsSnap.getBoolean("wifiOnlyDownload") ?: false,
                        autoOfflineSave = remoteSettingsSnap.getBoolean("autoOfflineSave") ?: false,
                        allowMobileDataDownload = remoteSettingsSnap.getBoolean("allowMobileDataDownload") ?: true,
                        pdfContinuousMode = remoteSettingsSnap.getBoolean("pdfContinuousMode") ?: true,
                        notificationsEnabled = remoteSettingsSnap.getBoolean("notificationsEnabled") ?: true,
                        updatedAt = remoteSettingsUpdated.takeIf { it > 0L } ?: now,
                        syncPending = false
                    )
                    pulledCount += 1
                } else if (localSettings != null && (localSettings.syncPending || !remoteSettingsSnap.exists() || isExplicitBackup)) {
                    val createdAtField: Any = if (remoteSettingsSnap.exists()) {
                        remoteSettingsSnap.getTimestamp("createdAt") ?: FieldValue.serverTimestamp()
                    } else FieldValue.serverTimestamp()
                    batchOps.add(
                        BatchWriteOp(
                            ref = settingsRef,
                            data = mapOf(
                                "id" to "preferences",
                                "audioQuality" to if (localSettings.audioQuality == "standard") "standard" else "high",
                                "defaultSpeed" to localSettings.defaultSpeed.toDouble().coerceIn(0.5, 2.5),
                                "wifiOnlyDownload" to localSettings.wifiOnlyDownload,
                                "autoOfflineSave" to localSettings.autoOfflineSave,
                                "allowMobileDataDownload" to localSettings.allowMobileDataDownload,
                                "notificationsEnabled" to localSettings.notificationsEnabled,
                                "pdfContinuousMode" to localSettings.pdfContinuousMode,
                                "clientUpdatedAt" to localSettings.updatedAt.coerceAtLeast(0L),
                                "createdAt" to createdAtField,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    )
                    if (localSettings.syncPending) markSettingsSynced = true
                }

                // 7. Always refresh user profile metadata
                val prevBackupAt = if (profileSnap.exists()) profileSnap.getLong("lastBackupAt") ?: 0L else 0L
                val nextBackupAt = if (isExplicitBackup) now else prevBackupAt
                val profileCreatedAt: Any = if (profileSnap.exists()) {
                    profileSnap.getTimestamp("createdAt") ?: FieldValue.serverTimestamp()
                } else FieldValue.serverTimestamp()

                batchOps.add(
                    BatchWriteOp(
                        ref = userRef,
                        data = mapOf(
                            "uid" to uid,
                            "email" to user.email.take(256),
                            "displayName" to user.displayName.take(160),
                            "photoUrl" to user.photoUrl.take(1024),
                            "lastSyncAt" to now,
                            "lastBackupAt" to nextBackupAt,
                            "createdAt" to profileCreatedAt,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                )

                // Commit Firestore writes in chunks of 400 (limit is 500)
                val pushedOpsCount = (batchOps.size - 1).coerceAtLeast(0)
                commitBatches(batchOps, "users/$uid")

                // Persist merged remote changes & mark local items synced inside Room
                db.withTransaction {
                    favUpserts.forEach { favoriteDao.upsert(it) }
                    plUpserts.forEach { playlistDao.upsert(it) }
                    progUpserts.forEach { progressDao.upsert(it) }
                    bmUpserts.forEach { bookmarkDao.upsert(it) }
                    settingsToSaveLocal?.let { settingsDao.upsert(it) }

                    syncedFavIds.chunked(400).forEach { favoriteDao.markSynced(it) }
                    syncedPlaylistIds.chunked(400).forEach { playlistDao.markSynced(it) }
                    syncedProgressAudioIds.chunked(400).forEach { progressDao.markSyncedForOwner(uid, it) }
                    syncedBookmarkIds.chunked(400).forEach { bookmarkDao.markSynced(it) }
                    if (markSettingsSynced) settingsDao.markSyncedForOwner(uid)
                }

                Result.success(
                    SyncAllResult(
                        pushedCount = pushedOpsCount,
                        pulledCount = pulledCount,
                        syncedAt = now
                    )
                )
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                handleFirestoreError(e, OperationType.WRITE, "users/$uid")
                Result.failure(e)
            }
        }

    suspend fun restoreFromCloud(user: AccountUser): Result<RestoreSummary> =
        withContext(Dispatchers.IO) {
            val uid = user.uid
            if (!user.isSignedIn || uid.isBlank()) {
                return@withContext Result.failure(IllegalStateException("Google Account ဝင်ရောက်ထားခြင်း မရှိပါ"))
            }

            val userRef = firestore.collection("users").document(uid)
            try {
                val now = System.currentTimeMillis()
                val remoteFavs = userRef.collection("favorites").get().await().documents
                val remotePlaylists = userRef.collection("playlists").get().await().documents
                val remoteProgress = userRef.collection("progress").get().await().documents
                val remoteBookmarks = userRef.collection("bookmarks").get().await().documents
                val remoteSettingsSnap = userRef.collection("settings").document("preferences").get().await()

                var favRestored = 0
                var plRestored = 0
                var listeningRestored = 0
                var watchingRestored = 0
                var readingRestored = 0
                var bmRestored = 0
                var settingsRestored = false

                db.withTransaction {
                    for (doc in remoteFavs) {
                        val itemType = doc.getString("itemType")?.takeIf { it == "audio" || it == "teacher" } ?: continue
                        val itemId = doc.getString("itemId")?.takeIf { it.isNotBlank() } ?: continue
                        val deleted = doc.getBoolean("deleted") ?: false
                        val updatedAt = doc.getLong("clientUpdatedAt") ?: now
                        val existing = favoriteDao.getByOwnerAndItem(uid, itemType, itemId)
                        if (existing == null || updatedAt >= existing.updatedAt) {
                            favoriteDao.upsert(
                                FavoriteEntity(
                                    id = existing?.id ?: "${uid}__${itemType}_${itemId}",
                                    itemType = itemType,
                                    itemId = itemId,
                                    title = doc.getString("title").orEmpty(),
                                    subtitle = doc.getString("subtitle").orEmpty(),
                                    createdAt = existing?.createdAt ?: updatedAt,
                                    ownerUid = uid,
                                    syncPending = false,
                                    deleted = deleted,
                                    updatedAt = updatedAt
                                )
                            )
                            if (!deleted) favRestored += 1
                        }
                    }

                    for (doc in remotePlaylists) {
                        val deleted = doc.getBoolean("deleted") ?: false
                        val updatedAt = doc.getLong("clientUpdatedAt") ?: now
                        val existing = playlistDao.getByIdIncludingDeleted(doc.id)
                        if (existing == null || updatedAt >= existing.updatedAt) {
                            val audioIds = (doc.get("audioIds") as? List<*>)
                                ?.mapNotNull { it?.toString()?.trim() }
                                ?.filter { it.isNotEmpty() }
                                ?.distinct()
                                .orEmpty()
                            playlistDao.upsert(
                                PlaylistEntity(
                                    id = existing?.id ?: doc.id,
                                    name = doc.getString("name").orEmpty().ifBlank { "Playlist" },
                                    description = doc.getString("description").orEmpty(),
                                    audioIdsCsv = audioIds.joinToString(","),
                                    createdAt = existing?.createdAt ?: updatedAt,
                                    updatedAt = updatedAt,
                                    ownerUid = uid,
                                    syncPending = false,
                                    deleted = deleted
                                )
                            )
                            if (!deleted) plRestored += 1
                        }
                    }

                    for (doc in remoteProgress) {
                        val audioId = doc.getString("audioId")?.takeIf { it.isNotBlank() } ?: doc.id
                        val deleted = doc.getBoolean("deleted") ?: false
                        val updatedAt = doc.getLong("clientUpdatedAt") ?: now
                        val mediaType = DhammaMediaType.fromRaw(doc.getString("mediaType"))
                        val existing = progressDao.getByIdIncludingDeleted(audioId, uid)
                        if (existing == null || updatedAt >= existing.updatedAt) {
                            progressDao.upsert(
                                PlaybackProgressEntity(
                                    audioId = audioId,
                                    title = doc.getString("title").orEmpty(),
                                    teacherId = doc.getString("teacherId").orEmpty(),
                                    teacherName = doc.getString("teacherName").orEmpty(),
                                    categoryId = doc.getString("categoryId").orEmpty().ifBlank { "cat-discourse" },
                                    categoryName = doc.getString("categoryName").orEmpty(),
                                    audioUrl = doc.getString("audioUrl").orEmpty(),
                                    coverUrl = doc.getString("coverUrl").orEmpty(),
                                    format = doc.getString("format").orEmpty().ifBlank { "MP3" },
                                    positionSec = (doc.getLong("positionSec") ?: 0L).toInt().coerceIn(0, 864000),
                                    durationSec = (doc.getLong("durationSec") ?: 0L).toInt().coerceIn(0, 864000),
                                    completed = doc.getBoolean("completed") ?: false,
                                    updatedAt = updatedAt,
                                    mediaType = mediaType.name,
                                    lastReadPage = (doc.getLong("lastReadPage") ?: 0L).toInt().coerceIn(0, 50000),
                                    totalPages = (doc.getLong("totalPages") ?: 0L).toInt().coerceIn(0, 50000),
                                    ownerUid = uid,
                                    syncPending = false,
                                    deleted = deleted
                                )
                            )
                            if (!deleted) {
                                when (mediaType) {
                                    DhammaMediaType.AUDIO -> listeningRestored += 1
                                    DhammaMediaType.VIDEO -> watchingRestored += 1
                                    DhammaMediaType.PDF -> readingRestored += 1
                                }
                            }
                        }
                    }

                    for (doc in remoteBookmarks) {
                        val mediaId = doc.getString("mediaId")?.takeIf { it.isNotBlank() } ?: continue
                        val deleted = doc.getBoolean("deleted") ?: false
                        val updatedAt = doc.getLong("clientUpdatedAt") ?: now
                        val existing = bookmarkDao.getById(doc.id)
                        if (existing == null || updatedAt >= existing.updatedAt) {
                            bookmarkDao.upsert(
                                BookmarkEntity(
                                    id = existing?.id ?: doc.id,
                                    mediaId = mediaId,
                                    mediaType = DhammaMediaType.fromRaw(doc.getString("mediaType")).name,
                                    positionSec = (doc.getLong("positionSec") ?: 0L).toInt().coerceIn(0, 864000),
                                    pageNumber = (doc.getLong("pageNumber") ?: 0L).toInt().coerceIn(0, 50000),
                                    note = doc.getString("note").orEmpty(),
                                    ownerUid = uid,
                                    syncPending = false,
                                    deleted = deleted,
                                    createdAt = existing?.createdAt ?: updatedAt,
                                    updatedAt = updatedAt
                                )
                            )
                            if (!deleted) bmRestored += 1
                        }
                    }

                    if (remoteSettingsSnap.exists()) {
                        val updatedAt = remoteSettingsSnap.getLong("clientUpdatedAt") ?: now
                        settingsDao.upsert(
                            AppSettingsEntity(
                                ownerUid = uid,
                                darkTheme = false,
                                audioQuality = if (remoteSettingsSnap.getString("audioQuality") == "standard") "standard" else "high",
                                defaultSpeed = (remoteSettingsSnap.getDouble("defaultSpeed") ?: 1.0).toFloat().coerceIn(0.5f, 2.5f),
                                wifiOnlyDownload = remoteSettingsSnap.getBoolean("wifiOnlyDownload") ?: false,
                                autoOfflineSave = remoteSettingsSnap.getBoolean("autoOfflineSave") ?: false,
                                allowMobileDataDownload = remoteSettingsSnap.getBoolean("allowMobileDataDownload") ?: true,
                                pdfContinuousMode = remoteSettingsSnap.getBoolean("pdfContinuousMode") ?: true,
                                notificationsEnabled = remoteSettingsSnap.getBoolean("notificationsEnabled") ?: true,
                                updatedAt = updatedAt,
                                syncPending = false
                            )
                        )
                        settingsRestored = true
                    }
                }

                Result.success(
                    RestoreSummary(
                        favoritesRestored = favRestored,
                        playlistsRestored = plRestored,
                        listeningRestored = listeningRestored,
                        watchingRestored = watchingRestored,
                        readingRestored = readingRestored,
                        bookmarksRestored = bmRestored,
                        settingsRestored = settingsRestored
                    )
                )
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                handleFirestoreError(e, OperationType.LIST, "users/$uid")
                Result.failure(e)
            }
        }

    suspend fun migrateGuestDataToUid(uid: String): Result<Int> = withContext(Dispatchers.IO) {
        if (uid.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Account UID မရှိပါ"))
        }
        try {
            var migrated = 0
            val now = System.currentTimeMillis()
            db.withTransaction {
                val guestFavs = favoriteDao.getAllForOwnerIncludingDeleted("").filter { !it.deleted }
                for (fav in guestFavs) {
                    val existing = favoriteDao.getByOwnerAndItem(uid, fav.itemType, fav.itemId)
                    if (existing == null || existing.deleted) {
                        favoriteDao.upsert(
                            fav.copy(
                                id = existing?.id ?: "${uid}__${fav.itemType}_${fav.itemId}",
                                ownerUid = uid,
                                syncPending = true,
                                deleted = false,
                                updatedAt = maxOf(fav.updatedAt, now)
                            )
                        )
                        migrated += 1
                    }
                }

                val guestPlaylists = playlistDao.getAllForOwnerIncludingDeleted("").filter { !it.deleted }
                for (pl in guestPlaylists) {
                    val targetId = "${uid}__${pl.id}"
                    val existing = playlistDao.getByIdIncludingDeleted(targetId)
                    if (existing == null || existing.deleted) {
                        playlistDao.upsert(
                            pl.copy(
                                id = targetId,
                                ownerUid = uid,
                                syncPending = true,
                                deleted = false,
                                updatedAt = maxOf(pl.updatedAt, now)
                            )
                        )
                        migrated += 1
                    }
                }

                val guestProgress = progressDao.getAllForOwnerIncludingDeleted("").filter { !it.deleted }
                for (prog in guestProgress) {
                    val existing = progressDao.getByIdIncludingDeleted(prog.audioId, uid)
                    if (existing == null || existing.deleted || prog.updatedAt > existing.updatedAt) {
                        progressDao.upsert(
                            prog.copy(
                                ownerUid = uid,
                                syncPending = true,
                                deleted = false,
                                updatedAt = maxOf(prog.updatedAt, now)
                            )
                        )
                        migrated += 1
                    }
                }

                val guestBookmarks = bookmarkDao.getAllForOwnerIncludingDeleted("").filter { !it.deleted }
                for (bm in guestBookmarks) {
                    val targetId = "${uid}__${bm.id}"
                    val existing = bookmarkDao.getById(targetId)
                    if (existing == null || existing.deleted) {
                        bookmarkDao.upsert(
                            bm.copy(
                                id = targetId,
                                ownerUid = uid,
                                syncPending = true,
                                deleted = false,
                                updatedAt = maxOf(bm.updatedAt, now)
                            )
                        )
                        migrated += 1
                    }
                }

                val guestSettings = settingsDao.getOnceForOwner("")
                val userSettings = settingsDao.getOnceForOwner(uid)
                if (guestSettings != null && userSettings == null) {
                    settingsDao.upsert(
                        guestSettings.copy(
                            ownerUid = uid,
                            syncPending = true,
                            updatedAt = maxOf(guestSettings.updatedAt, now)
                        )
                    )
                }
            }
            Result.success(migrated)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun clearLocalGuestData() = withContext(Dispatchers.IO) {
        db.withTransaction {
            favoriteDao.deleteAllForOwner("")
            playlistDao.deleteAllForOwner("")
            progressDao.deleteAllForOwner("")
            bookmarkDao.deleteAllForOwner("")
        }
    }

    suspend fun clearLocalUserData(uid: String, includePhysicalDownloads: Boolean) =
        withContext(Dispatchers.IO) {
            db.withTransaction {
                favoriteDao.deleteAllForOwner(uid)
                playlistDao.deleteAllForOwner(uid)
                progressDao.deleteAllForOwner(uid)
                bookmarkDao.deleteAllForOwner(uid)
                settingsDao.deleteForOwner(uid)
            }
            if (includePhysicalDownloads) {
                DhammaDownloadManager(appContext).deleteAllOfflineFiles()
                db.downloadDao().deleteAll()
            }
        }

    suspend fun deleteCloudUserData(uid: String): Result<Unit> = withContext(Dispatchers.IO) {
        if (uid.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Account UID မရှိပါ"))
        }
        val userRef = firestore.collection("users").document(uid)
        try {
            val refsToDelete = mutableListOf<DocumentReference>()
            val subCollections = listOf("favorites", "playlists", "progress", "bookmarks", "settings")
            for (sub in subCollections) {
                val docs = userRef.collection(sub).get().await().documents
                docs.forEach { refsToDelete.add(it.reference) }
            }
            refsToDelete.add(userRef)

            refsToDelete.chunked(400).forEach { chunk ->
                val batch = firestore.batch()
                chunk.forEach { batch.delete(it) }
                batch.commit().await()
            }

            // Clear pending flags locally so deleted cloud items aren't immediately re-pushed
            db.withTransaction {
                val favIds = favoriteDao.getAllForOwnerIncludingDeleted(uid).map { it.id }
                favIds.chunked(400).forEach { favoriteDao.markSynced(it) }
                val plIds = playlistDao.getAllForOwnerIncludingDeleted(uid).map { it.id }
                plIds.chunked(400).forEach { playlistDao.markSynced(it) }
                val progIds = progressDao.getAllForOwnerIncludingDeleted(uid).map { it.audioId }
                progIds.chunked(400).forEach { progressDao.markSyncedForOwner(uid, it) }
                val bmIds = bookmarkDao.getAllForOwnerIncludingDeleted(uid).map { it.id }
                bmIds.chunked(400).forEach { bookmarkDao.markSynced(it) }
                settingsDao.markSyncedForOwner(uid)
            }
            Result.success(Unit)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "users/$uid")
            Result.failure(e)
        }
    }

    suspend fun deleteAccountAndCloudData(uid: String): Result<Unit> = withContext(Dispatchers.IO) {
        if (uid.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Account UID မရှိပါ"))
        }
        val currentUser = FirebaseAuth.getInstance().currentUser
            ?: return@withContext Result.failure(IllegalStateException("Google Account ဝင်ရောက်ထားခြင်း မရှိပါ"))

        val cloudDelete = deleteCloudUserData(uid)
        if (cloudDelete.isFailure) {
            return@withContext cloudDelete
        }
        clearLocalUserData(uid, includePhysicalDownloads = false)

        return@withContext try {
            currentUser.delete().await()
            Result.success(Unit)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend fun commitBatches(ops: List<BatchWriteOp>, pathHint: String) {
        if (ops.isEmpty()) return
        ops.chunked(400).forEach { chunk ->
            try {
                val batch = firestore.batch()
                chunk.forEach { op ->
                    batch.set(op.ref, op.data)
                }
                batch.commit().await()
            } catch (e: Exception) {
                handleFirestoreError(e, OperationType.WRITE, pathHint)
                throw e
            }
        }
    }

    private fun handleFirestoreError(
        exception: Exception,
        operationType: OperationType,
        path: String?
    ) {
        val currentUser = runCatching { FirebaseAuth.getInstance().currentUser }.getOrNull()
        val payload = buildString {
            append('{')
            append("\"error\":").append(JSONObject.quote(exception.message ?: exception.javaClass.simpleName)).append(',')
            append("\"operationType\":").append(JSONObject.quote(operationType.name.lowercase())).append(',')
            append("\"path\":").append(path?.let { JSONObject.quote(it) } ?: "null").append(',')
            append("\"authUid\":").append(currentUser?.uid?.let { JSONObject.quote(it) } ?: "null").append(',')
            append("\"email\":").append(currentUser?.email?.let { JSONObject.quote(it) } ?: "null")
            append('}')
        }
        Log.e("FirestoreError", payload, exception)
    }

    private fun parseCsv(csv: String): List<String> =
        csv.split(',').map { it.trim() }.filter { it.isNotEmpty() }

    private fun safeDocId(raw: String): String =
        raw.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(150).ifBlank { "item" }
}
