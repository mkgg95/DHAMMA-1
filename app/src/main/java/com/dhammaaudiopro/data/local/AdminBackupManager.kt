package com.dhammaaudiopro.data.local

import androidx.room.withTransaction
import com.dhammaaudiopro.data.model.AdminBackupSummary
import java.security.MessageDigest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/**
 * Exports and restores Admin Events, Event Sources, Discovery Logs, and Verification Audits
 * with deterministic SHA-256 integrity verification.
 *
 * Security & Privacy Guarantees:
 * - Strictly NEVER exports `admin_accounts` (password hashes, recovery hashes, lockouts).
 * - Strictly NEVER modifies user `favorites`, `playlists`, `downloads`, `playback_progress`, or `app_settings`.
 */
class AdminBackupManager(private val db: DhammaDatabase) {

    suspend fun exportBackupJson(): String = withContext(Dispatchers.IO) {
        val dao = db.dhammaEventDao()
        val events = dao.getAllOnce()
        val sources = dao.getAllSourcesOnce()
        val logs = dao.getDiscoveryLogsOnce()
        val audits = dao.getVerificationsOnce()
        val now = System.currentTimeMillis()

        val payload = JSONObject().apply {
            put("events", JSONArray().apply {
                events.forEach { e ->
                    put(
                        JSONObject().apply {
                            put("id", e.id)
                            put("dedupKey", e.dedupKey)
                            put("title", e.title)
                            put("sayadawName", e.sayadawName)
                            put("sayadawPhotoUrl", e.sayadawPhotoUrl)
                            put("categoryName", e.categoryName)
                            put("eventDateText", e.eventDateText)
                            put("startTimeEpochMs", e.startTimeEpochMs)
                            put("endTimeEpochMs", e.endTimeEpochMs)
                            put("timezoneId", e.timezoneId)
                            put("location", e.location)
                            put("organizer", e.organizer)
                            put("description", e.description)
                            put("posterUrl", e.posterUrl)
                            put("sourcePlatform", e.sourcePlatform)
                            put("sourcePageName", e.sourcePageName)
                            put("sourceUrl", e.sourceUrl)
                            put("liveUrl", e.liveUrl)
                            put("verificationStatus", e.verificationStatus)
                            put("lifecycleStatus", e.lifecycleStatus)
                            put("pinned", e.pinned)
                            put("discoveredAt", e.discoveredAt)
                            put("updatedAt", e.updatedAt)
                        }
                    )
                }
            })
            put("sources", JSONArray().apply {
                sources.forEach { s ->
                    put(
                        JSONObject().apply {
                            put("id", s.id)
                            put("name", s.name)
                            put("platform", s.platform)
                            put("channelOrPageId", s.channelOrPageId)
                            put("feedOrPageUrl", s.feedOrPageUrl)
                            put("keywordsFilter", s.keywordsFilter)
                            put("active", s.active)
                            put("lastPolledAt", s.lastPolledAt)
                            put("lastStatus", s.lastStatus)
                            put("lastErrorMessage", s.lastErrorMessage)
                            put("createdAt", s.createdAt)
                        }
                    )
                }
            })
            put("logs", JSONArray().apply {
                logs.forEach { l ->
                    put(
                        JSONObject().apply {
                            put("id", l.id)
                            put("sourceId", l.sourceId)
                            put("sourceName", l.sourceName)
                            put("ranAt", l.ranAt)
                            put("fetchedCount", l.fetchedCount)
                            put("insertedCount", l.insertedCount)
                            put("dedupedCount", l.dedupedCount)
                            put("status", l.status)
                            put("errorMessage", l.errorMessage)
                        }
                    )
                }
            })
            put("verifications", JSONArray().apply {
                audits.forEach { v ->
                    put(
                        JSONObject().apply {
                            put("id", v.id)
                            put("eventId", v.eventId)
                            put("actionType", v.actionType)
                            put("adminActor", v.adminActor)
                            put("previousStatus", v.previousStatus)
                            put("newStatus", v.newStatus)
                            put("note", v.note)
                            put("verifiedAt", v.verifiedAt)
                        }
                    )
                }
            })
        }

        val checksum = sha256Hex(canonicalizeJson(payload))
        val root = JSONObject().apply {
            put("schemaVersion", SCHEMA_VERSION)
            put("exportedAt", now)
            put("checksumSha256", checksum)
            put("payload", payload)
        }
        root.toString(2)
    }

    fun validateBackupJson(rawJson: String): AdminBackupSummary {
        val trimmed = rawJson.trim()
        if (trimmed.isEmpty()) {
            return AdminBackupSummary(valid = false, errorMessage = "Backup JSON အချက်အလက် မရှိပါ")
        }
        return try {
            val root = JSONObject(trimmed)
            val schema = root.optString("schemaVersion")
            if (schema != SCHEMA_VERSION) {
                return AdminBackupSummary(
                    valid = false,
                    schemaVersion = schema,
                    errorMessage = "Backup Schema Version ($schema) မကိုက်ညီပါ"
                )
            }
            val expectedChecksum = root.optString("checksumSha256").lowercase()
            val payload = root.optJSONObject("payload")
                ?: return AdminBackupSummary(valid = false, errorMessage = "Backup payload မတွေ့ရှိပါ")
            val actualChecksum = sha256Hex(canonicalizeJson(payload)).lowercase()
            if (expectedChecksum.isBlank() || expectedChecksum != actualChecksum) {
                return AdminBackupSummary(
                    valid = false,
                    schemaVersion = schema,
                    errorMessage = "SHA-256 Checksum မကိုက်ညီပါ — Backup ဖိုင် ပြင်ဆင်ခံထားရနိုင်ပါသည်"
                )
            }

            AdminBackupSummary(
                valid = true,
                schemaVersion = schema,
                exportedAt = root.optLong("exportedAt", 0L),
                eventCount = payload.optJSONArray("events")?.length() ?: 0,
                sourceCount = payload.optJSONArray("sources")?.length() ?: 0,
                logCount = payload.optJSONArray("logs")?.length() ?: 0,
                auditCount = payload.optJSONArray("verifications")?.length() ?: 0
            )
        } catch (ex: Exception) {
            AdminBackupSummary(
                valid = false,
                errorMessage = "JSON Format မမှန်ကန်ပါ: ${ex.message ?: "Parse Error"}"
            )
        }
    }

    suspend fun restoreBackupJson(rawJson: String): Result<AdminBackupSummary> = withContext(Dispatchers.IO) {
        val summary = validateBackupJson(rawJson)
        if (!summary.valid) {
            return@withContext Result.failure(IllegalArgumentException(summary.errorMessage))
        }

        try {
            val root = JSONObject(rawJson.trim())
            val payload = root.getJSONObject("payload")

            val eventsArr = payload.optJSONArray("events") ?: JSONArray()
            val events = buildList(eventsArr.length()) {
                for (i in 0 until eventsArr.length()) {
                    val o = eventsArr.optJSONObject(i) ?: continue
                    add(
                        DhammaEventEntity(
                            id = o.getString("id"),
                            dedupKey = o.getString("dedupKey"),
                            title = o.getString("title"),
                            sayadawName = o.getString("sayadawName"),
                            sayadawPhotoUrl = o.optString("sayadawPhotoUrl"),
                            categoryName = o.optString("categoryName", "ဓမ္မသဘင်").ifBlank { "ဓမ္မသဘင်" },
                            eventDateText = o.optString("eventDateText"),
                            startTimeEpochMs = o.optLong("startTimeEpochMs", 0L),
                            endTimeEpochMs = o.optLong("endTimeEpochMs", 0L),
                            timezoneId = o.optString("timezoneId", "Asia/Yangon").ifBlank { "Asia/Yangon" },
                            location = o.optString("location"),
                            organizer = o.optString("organizer"),
                            description = o.optString("description"),
                            posterUrl = o.optString("posterUrl"),
                            sourcePlatform = o.optString("sourcePlatform", "WEBSITE"),
                            sourcePageName = o.optString("sourcePageName"),
                            sourceUrl = o.optString("sourceUrl"),
                            liveUrl = o.optString("liveUrl"),
                            verificationStatus = o.optString("verificationStatus", "PENDING"),
                            lifecycleStatus = o.optString("lifecycleStatus", "UPCOMING"),
                            pinned = o.optBoolean("pinned", false),
                            discoveredAt = o.optLong("discoveredAt", 0L),
                            updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
                        )
                    )
                }
            }

            val sourcesArr = payload.optJSONArray("sources") ?: JSONArray()
            val sources = buildList(sourcesArr.length()) {
                for (i in 0 until sourcesArr.length()) {
                    val o = sourcesArr.optJSONObject(i) ?: continue
                    add(
                        EventSourceEntity(
                            id = o.getString("id"),
                            name = o.getString("name"),
                            platform = o.optString("platform", "YOUTUBE"),
                            channelOrPageId = o.optString("channelOrPageId"),
                            feedOrPageUrl = o.optString("feedOrPageUrl"),
                            keywordsFilter = o.optString("keywordsFilter"),
                            active = o.optBoolean("active", true),
                            lastPolledAt = o.optLong("lastPolledAt", 0L),
                            lastStatus = o.optString("lastStatus", "READY"),
                            lastErrorMessage = o.optString("lastErrorMessage"),
                            createdAt = o.optLong("createdAt", System.currentTimeMillis())
                        )
                    )
                }
            }

            val logsArr = payload.optJSONArray("logs") ?: JSONArray()
            val logs = buildList(logsArr.length()) {
                for (i in 0 until logsArr.length()) {
                    val o = logsArr.optJSONObject(i) ?: continue
                    add(
                        DiscoveryLogEntity(
                            id = o.getString("id"),
                            sourceId = o.getString("sourceId"),
                            sourceName = o.optString("sourceName"),
                            ranAt = o.optLong("ranAt", 0L),
                            fetchedCount = o.optInt("fetchedCount", 0),
                            insertedCount = o.optInt("insertedCount", 0),
                            dedupedCount = o.optInt("dedupedCount", 0),
                            status = o.optString("status", "SUCCESS"),
                            errorMessage = o.optString("errorMessage")
                        )
                    )
                }
            }

            val verArr = payload.optJSONArray("verifications") ?: JSONArray()
            val verifications = buildList(verArr.length()) {
                for (i in 0 until verArr.length()) {
                    val o = verArr.optJSONObject(i) ?: continue
                    add(
                        EventVerificationEntity(
                            id = o.getString("id"),
                            eventId = o.getString("eventId"),
                            actionType = o.optString("actionType", "VERIFY"),
                            adminActor = o.optString("adminActor"),
                            previousStatus = o.optString("previousStatus"),
                            newStatus = o.optString("newStatus"),
                            note = o.optString("note"),
                            verifiedAt = o.optLong("verifiedAt", 0L)
                        )
                    )
                }
            }

            db.withTransaction {
                val dao = db.dhammaEventDao()
                if (events.isNotEmpty()) dao.upsertEvents(events)
                if (sources.isNotEmpty()) dao.upsertSources(sources)
                if (logs.isNotEmpty()) dao.insertDiscoveryLogs(logs)
                if (verifications.isNotEmpty()) dao.insertVerifications(verifications)
            }

            Result.success(summary)
        } catch (ex: Exception) {
            Result.failure(ex)
        }
    }

    private fun canonicalizeJson(value: Any?): String = when (value) {
        is JSONObject -> {
            val keys = value.keys().asSequence().toList().sorted()
            keys.joinToString(prefix = "{", postfix = "}", separator = ",") { k ->
                "${JSONObject.quote(k)}:${canonicalizeJson(value.opt(k))}"
            }
        }
        is JSONArray -> {
            (0 until value.length()).joinToString(prefix = "[", postfix = "]", separator = ",") { idx ->
                canonicalizeJson(value.opt(idx))
            }
        }
        is String -> JSONObject.quote(value)
        is Number, is Boolean -> value.toString()
        else -> "null"
    }

    private fun sha256Hex(text: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(text.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    companion object {
        const val SCHEMA_VERSION = "dhamma_audio_admin_backup_v1"
    }
}
