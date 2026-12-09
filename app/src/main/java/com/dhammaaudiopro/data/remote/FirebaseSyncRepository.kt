package com.dhammaaudiopro.data.remote

import android.content.Context
import android.util.Log
import androidx.annotation.Keep
import com.dhammaaudiopro.R
import com.dhammaaudiopro.data.model.DownloadRecord
import com.dhammaaudiopro.data.model.FavoriteItem
import com.dhammaaudiopro.data.model.PlaybackProgress
import com.dhammaaudiopro.data.model.Playlist
import com.dhammaaudiopro.data.model.UserAppSettings
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.tasks.await
import java.util.UUID

enum class OperationType {
    CREATE,
    UPDATE,
    DELETE,
    LIST,
    GET,
    WRITE
}

data class CloudAccountState(
    val isSignedIn: Boolean = false,
    val uid: String = "",
    val displayName: String = "",
    val email: String = "",
    val photoUrl: String = "",
    val isAuthBusy: Boolean = false,
    val isSyncing: Boolean = false,
    val lastSyncedAtMs: Long = 0L,
    val syncStatusMessage: String? = null
)

@Keep
@IgnoreExtraProperties
data class SyncedFavoriteDoc(
    val id: String = "",
    val itemType: String = "audio",
    val itemId: String = "",
    val title: String = "",
    val subtitle: String = "",
    val createdAtMs: Long = 0L
)

@Keep
@IgnoreExtraProperties
data class SyncedPlaylistDoc(
    val id: String = "",
    val name: String = "",
    val description: String = "",
    val audioIds: List<String> = emptyList(),
    val createdAtMs: Long = 0L,
    val updatedAtMs: Long = 0L
)

@Keep
@IgnoreExtraProperties
data class SyncedHistoryDoc(
    val audioId: String = "",
    val title: String = "",
    val teacherId: String = "",
    val teacherName: String = "",
    val categoryId: String = "cat-discourse",
    val categoryName: String = "",
    val audioUrl: String = "",
    val coverUrl: String = "",
    val format: String = "MP3",
    val positionSec: Int = 0,
    val durationSec: Int = 0,
    val completed: Boolean = false,
    val updatedAtMs: Long = 0L
)

@Keep
@IgnoreExtraProperties
data class SyncedSettingsDoc(
    val darkTheme: Boolean = false,
    val audioQuality: String = "high",
    val defaultSpeed: Float = 1.0f,
    val wifiOnlyDownload: Boolean = false,
    val notificationsEnabled: Boolean = true,
    val updatedAtMs: Long = 0L
)

/**
 * Cloud Firestore synchronization repository for owner-scoped user preferences,
 * favorites, playlists, listening history, download metadata, and support feedback.
 *
 * Strictly uses `FirebaseFirestore.getInstance(context.getString(R.string.firestore_database_id))`
 * and obeys all parity constraints defined in `firestore.rules`.
 */
class FirebaseSyncRepository(context: Context) {

    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(
        context.applicationContext.getString(R.string.firestore_database_id)
    )

    private fun logAndWrapError(
        error: Exception,
        operation: OperationType,
        path: String
    ): Result<Nothing> {
        val uid = Firebase.auth.currentUser?.uid ?: "signed_out"
        Log.e(
            TAG,
            "Firestore error op=${operation.name} path=$path uid=$uid msg=${error.message}",
            error
        )
        return Result.failure(error)
    }

    private fun sanitizeDocId(raw: String): String {
        val cleaned = raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
            .trim('_')
            .take(120)
        return cleaned.ifEmpty { "doc_${UUID.randomUUID().toString().take(8)}" }
    }

    private fun safeHttpsUrl(raw: String): String =
        raw.trim().takeIf { it.startsWith("https://", ignoreCase = true) }?.take(1024) ?: ""

    suspend fun ensureUserProfile(user: FirebaseUser): Result<Unit> {
        val uid = sanitizeDocId(user.uid)
        val path = "users/$uid"
        return try {
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            val displayName = (user.displayName ?: "").trim().take(120)
            val email = (user.email ?: "").trim().take(200)
            val photoUrl = safeHttpsUrl(user.photoUrl?.toString().orEmpty())

            if (!snap.exists()) {
                val payload = mapOf(
                    "uid" to uid,
                    "displayName" to displayName,
                    "email" to email,
                    "photoUrl" to photoUrl,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            } else {
                val updates = mapOf(
                    "displayName" to displayName,
                    "email" to email,
                    "photoUrl" to photoUrl,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: Exception) {
            logAndWrapError(e, OperationType.WRITE, path)
        }
    }

    suspend fun pushFavorite(uid: String, item: FavoriteItem): Result<Unit> {
        val safeUid = sanitizeDocId(uid)
        val favId = sanitizeDocId(item.id)
        val path = "users/$safeUid/favorites/$favId"
        return try {
            val payload = mapOf(
                "itemType" to if (item.itemType == "teacher") "teacher" else "audio",
                "itemId" to item.itemId.take(120),
                "title" to item.title.ifBlank { "Dhamma Audio" }.take(240),
                "subtitle" to item.subtitle.take(200),
                "createdAt" to FieldValue.serverTimestamp()
            )
            db.collection("users")
                .document(safeUid)
                .collection("favorites")
                .document(favId)
                .set(payload)
                .await()
            Result.success(Unit)
        } catch (e: Exception) {
            logAndWrapError(e, OperationType.CREATE, path)
        }
    }

    suspend fun deleteFavorite(uid: String, favoriteId: String): Result<Unit> {
        val safeUid = sanitizeDocId(uid)
        val favId = sanitizeDocId(favoriteId)
        val path = "users/$safeUid/favorites/$favId"
        return try {
            db.collection("users")
                .document(safeUid)
                .collection("favorites")
                .document(favId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: Exception) {
            logAndWrapError(e, OperationType.DELETE, path)
        }
    }

    suspend fun pushPlaylist(uid: String, playlist: Playlist): Result<Unit> {
        val safeUid = sanitizeDocId(uid)
        val plId = sanitizeDocId(playlist.id)
        val path = "users/$safeUid/playlists/$plId"
        return try {
            val docRef = db.collection("users")
                .document(safeUid)
                .collection("playlists")
                .document(plId)
            val snap = docRef.get().await()
            val ids = playlist.audioIds.take(150)
            val cleanName = playlist.name.trim().ifEmpty { "Playlist" }.take(120)
            val cleanDesc = playlist.description.trim().take(400)

            if (!snap.exists()) {
                val payload = mapOf(
                    "name" to cleanName,
                    "description" to cleanDesc,
                    "audioIds" to ids,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            } else {
                val updates = mapOf(
                    "name" to cleanName,
                    "description" to cleanDesc,
                    "audioIds" to ids,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: Exception) {
            logAndWrapError(e, OperationType.WRITE, path)
        }
    }

    suspend fun deletePlaylist(uid: String, playlistId: String): Result<Unit> {
        val safeUid = sanitizeDocId(uid)
        val plId = sanitizeDocId(playlistId)
        val path = "users/$safeUid/playlists/$plId"
        return try {
            db.collection("users")
                .document(safeUid)
                .collection("playlists")
                .document(plId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: Exception) {
            logAndWrapError(e, OperationType.DELETE, path)
        }
    }

    suspend fun pushHistory(uid: String, progress: PlaybackProgress): Result<Unit> {
        val safeUid = sanitizeDocId(uid)
        val audioId = sanitizeDocId(progress.audioId)
        val path = "users/$safeUid/history/$audioId"
        return try {
            val payload = mapOf(
                "title" to progress.title.ifBlank { "Dhamma Talk" }.take(240),
                "teacherId" to progress.teacherId.take(120),
                "teacherName" to progress.teacherName.take(160),
                "categoryId" to progress.categoryId.take(80),
                "categoryName" to progress.categoryName.take(120),
                "audioUrl" to safeHttpsUrl(progress.audioUrl),
                "coverUrl" to safeHttpsUrl(progress.coverUrl),
                "format" to progress.format.take(20),
                "positionSec" to progress.positionSec.coerceIn(0, 86400),
                "durationSec" to progress.durationSec.coerceIn(0, 86400),
                "completed" to progress.completed,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("users")
                .document(safeUid)
                .collection("history")
                .document(audioId)
                .set(payload, SetOptions.merge())
                .await()
            Result.success(Unit)
        } catch (e: Exception) {
            logAndWrapError(e, OperationType.WRITE, path)
        }
    }

    suspend fun pushDownloadMetadata(uid: String, record: DownloadRecord): Result<Unit> {
        val safeUid = sanitizeDocId(uid)
        val audioId = sanitizeDocId(record.audioId)
        val path = "users/$safeUid/downloads/$audioId"
        return try {
            val normalizedStatus = when (record.status) {
                "completed", "paused", "failed", "downloading" -> record.status
                else -> "paused"
            }
            val payload = mapOf(
                "sayadawId" to record.sayadawId.take(120),
                "title" to record.title.ifBlank { "Dhamma Audio" }.take(240),
                "teacherName" to record.teacherName.take(160),
                "coverUrl" to safeHttpsUrl(record.coverUrl),
                "remoteAudioUrl" to safeHttpsUrl(record.audioUrl),
                "format" to record.format.take(20),
                "durationSec" to record.durationSec.coerceIn(0, 86400),
                "status" to normalizedStatus,
                "bytesDownloaded" to record.bytesDownloaded.coerceAtLeast(0L),
                "totalBytes" to record.totalBytes.coerceAtLeast(0L),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("users")
                .document(safeUid)
                .collection("downloads")
                .document(audioId)
                .set(payload, SetOptions.merge())
                .await()
            Result.success(Unit)
        } catch (e: Exception) {
            logAndWrapError(e, OperationType.WRITE, path)
        }
    }

    suspend fun deleteDownloadMetadata(uid: String, audioId: String): Result<Unit> {
        val safeUid = sanitizeDocId(uid)
        val safeAudioId = sanitizeDocId(audioId)
        val path = "users/$safeUid/downloads/$safeAudioId"
        return try {
            db.collection("users")
                .document(safeUid)
                .collection("downloads")
                .document(safeAudioId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: Exception) {
            logAndWrapError(e, OperationType.DELETE, path)
        }
    }

    suspend fun pushSettings(uid: String, settings: UserAppSettings): Result<Unit> {
        val safeUid = sanitizeDocId(uid)
        val path = "users/$safeUid/settings/preferences"
        return try {
            val payload = mapOf(
                "darkTheme" to settings.darkTheme,
                "audioQuality" to if (settings.audioQuality == "standard") "standard" else "high",
                "defaultSpeed" to settings.defaultSpeed.coerceIn(0.5f, 2.5f).toDouble(),
                "wifiOnlyDownload" to settings.wifiOnlyDownload,
                "notificationsEnabled" to settings.notificationsEnabled,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("users")
                .document(safeUid)
                .collection("settings")
                .document("preferences")
                .set(payload, SetOptions.merge())
                .await()
            Result.success(Unit)
        } catch (e: Exception) {
            logAndWrapError(e, OperationType.WRITE, path)
        }
    }

    suspend fun submitFeedback(
        uid: String,
        senderName: String,
        senderEmail: String,
        category: String,
        subject: String,
        message: String,
        appVersion: String
    ): Result<String> {
        val safeUid = sanitizeDocId(uid)
        val feedbackId = "fb_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val path = "users/$safeUid/feedback/$feedbackId"
        return try {
            val allowedCategory = when (category) {
                "bug", "suggestion", "content", "other" -> category
                else -> "other"
            }
            val payload = mapOf(
                "senderName" to senderName.trim().ifEmpty { "Dhamma Listener" }.take(100),
                "senderEmail" to senderEmail.trim().take(200),
                "category" to allowedCategory,
                "subject" to subject.trim().ifEmpty { "DHAMMA AUDIO Support" }.take(160),
                "message" to message.trim().take(2000),
                "appVersion" to appVersion.trim().ifEmpty { "1.0.0" }.take(40),
                "status" to "submitted",
                "createdAt" to FieldValue.serverTimestamp()
            )
            db.collection("users")
                .document(safeUid)
                .collection("feedback")
                .document(feedbackId)
                .set(payload)
                .await()
            Result.success(feedbackId)
        } catch (e: Exception) {
            logAndWrapError(e, OperationType.CREATE, path)
        }
    }

    fun attachUserSyncListeners(
        uid: String,
        onFavorites: (List<SyncedFavoriteDoc>) -> Unit,
        onPlaylists: (List<SyncedPlaylistDoc>) -> Unit,
        onHistory: (List<SyncedHistoryDoc>) -> Unit,
        onSettings: (SyncedSettingsDoc?) -> Unit,
        onError: (Exception) -> Unit
    ): List<ListenerRegistration> {
        val safeUid = sanitizeDocId(uid)
        val userDoc = db.collection("users").document(safeUid)

        val favReg = userDoc.collection("favorites")
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    onError(err)
                    return@addSnapshotListener
                }
                if (snap != null) {
                    val items = snap.documents.mapNotNull { it.toSyncedFavorite() }
                    onFavorites(items)
                }
            }

        val plReg = userDoc.collection("playlists")
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    onError(err)
                    return@addSnapshotListener
                }
                if (snap != null) {
                    val items = snap.documents.mapNotNull { it.toSyncedPlaylist() }
                    onPlaylists(items)
                }
            }

        val histReg = userDoc.collection("history")
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    onError(err)
                    return@addSnapshotListener
                }
                if (snap != null) {
                    val items = snap.documents.mapNotNull { it.toSyncedHistory() }
                    onHistory(items)
                }
            }

        val settingsReg = userDoc.collection("settings").document("preferences")
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    onError(err)
                    return@addSnapshotListener
                }
                onSettings(snap?.toSyncedSettings())
            }

        return listOf(favReg, plReg, histReg, settingsReg)
    }

    private fun DocumentSnapshot.toSyncedFavorite(): SyncedFavoriteDoc? {
        if (!exists()) return null
        val data = getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: return null
        val itemId = (data["itemId"] as? String).orEmpty()
        val title = (data["title"] as? String).orEmpty()
        if (itemId.isBlank() || title.isBlank()) return null
        val createdAtMs = getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            ?.toDate()?.time ?: System.currentTimeMillis()
        return SyncedFavoriteDoc(
            id = id,
            itemType = (data["itemType"] as? String) ?: "audio",
            itemId = itemId,
            title = title,
            subtitle = (data["subtitle"] as? String).orEmpty(),
            createdAtMs = createdAtMs
        )
    }

    private fun DocumentSnapshot.toSyncedPlaylist(): SyncedPlaylistDoc? {
        if (!exists()) return null
        val data = getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: return null
        val name = (data["name"] as? String).orEmpty()
        if (name.isBlank()) return null
        val rawIds = data["audioIds"] as? List<*> ?: emptyList<Any?>()
        val audioIds = rawIds.mapNotNull { it as? String }
        val createdAtMs = getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            ?.toDate()?.time ?: System.currentTimeMillis()
        val updatedAtMs = getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            ?.toDate()?.time ?: createdAtMs
        return SyncedPlaylistDoc(
            id = id,
            name = name,
            description = (data["description"] as? String).orEmpty(),
            audioIds = audioIds,
            createdAtMs = createdAtMs,
            updatedAtMs = updatedAtMs
        )
    }

    private fun DocumentSnapshot.toSyncedHistory(): SyncedHistoryDoc? {
        if (!exists()) return null
        val data = getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: return null
        val title = (data["title"] as? String).orEmpty()
        if (title.isBlank()) return null
        val updatedAtMs = getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            ?.toDate()?.time ?: System.currentTimeMillis()
        return SyncedHistoryDoc(
            audioId = id,
            title = title,
            teacherId = (data["teacherId"] as? String).orEmpty(),
            teacherName = (data["teacherName"] as? String).orEmpty(),
            categoryId = (data["categoryId"] as? String) ?: "cat-discourse",
            categoryName = (data["categoryName"] as? String).orEmpty(),
            audioUrl = (data["audioUrl"] as? String).orEmpty(),
            coverUrl = (data["coverUrl"] as? String).orEmpty(),
            format = (data["format"] as? String) ?: "MP3",
            positionSec = ((data["positionSec"] as? Number)?.toInt() ?: 0).coerceAtLeast(0),
            durationSec = ((data["durationSec"] as? Number)?.toInt() ?: 0).coerceAtLeast(0),
            completed = (data["completed"] as? Boolean) ?: false,
            updatedAtMs = updatedAtMs
        )
    }

    private fun DocumentSnapshot.toSyncedSettings(): SyncedSettingsDoc? {
        if (!exists()) return null
        val data = getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: return null
        val updatedAtMs = getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            ?.toDate()?.time ?: 0L
        return SyncedSettingsDoc(
            darkTheme = (data["darkTheme"] as? Boolean) ?: false,
            audioQuality = (data["audioQuality"] as? String) ?: "high",
            defaultSpeed = ((data["defaultSpeed"] as? Number)?.toFloat() ?: 1.0f).coerceIn(0.5f, 2.5f),
            wifiOnlyDownload = (data["wifiOnlyDownload"] as? Boolean) ?: false,
            notificationsEnabled = (data["notificationsEnabled"] as? Boolean) ?: true,
            updatedAtMs = updatedAtMs
        )
    }

    companion object {
        private const val TAG = "FirebaseSyncRepository"
    }
}
