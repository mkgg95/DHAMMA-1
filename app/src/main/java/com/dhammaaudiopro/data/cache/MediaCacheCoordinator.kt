package com.dhammaaudiopro.data.cache

import android.content.SharedPreferences
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Isolated cache buckets so Audio, Video, PDF Books, and Dhamma PDF Documents
 * never share invalidation state, TTL timestamps, or in-flight sync locks.
 */
enum class MediaCacheBucket(val prefKey: String, val ttlMs: Long, val failureBackoffMs: Long) {
    AUDIO(
        prefKey = "bucket_audio",
        ttlMs = 30L * 60L * 1000L, // 30 minutes
        failureBackoffMs = 2L * 60L * 1000L // 2 minutes
    ),
    VIDEO(
        prefKey = "bucket_video",
        ttlMs = 30L * 60L * 1000L,
        failureBackoffMs = 2L * 60L * 1000L
    ),
    PDF_BOOK(
        prefKey = "bucket_pdf_book",
        ttlMs = 45L * 60L * 1000L,
        failureBackoffMs = 2L * 60L * 1000L
    ),
    PDF_DOC(
        prefKey = "bucket_pdf_doc",
        ttlMs = 45L * 60L * 1000L,
        failureBackoffMs = 2L * 60L * 1000L
    )
}

interface CacheTimestampStore {
    fun getLong(key: String, defaultValue: Long): Long
    fun putLong(key: String, value: Long)
    fun remove(key: String)
}

class SharedPrefsCacheTimestampStore(
    private val prefs: SharedPreferences
) : CacheTimestampStore {
    override fun getLong(key: String, defaultValue: Long): Long {
        return try {
            prefs.getLong(key, defaultValue)
        } catch (_: ClassCastException) {
            // Corruption recovery: clear malformed entry instead of crashing
            prefs.edit().remove(key).apply()
            defaultValue
        } catch (_: Exception) {
            defaultValue
        }
    }

    override fun putLong(key: String, value: Long) {
        runCatching { prefs.edit().putLong(key, value).apply() }
    }

    override fun remove(key: String) {
        runCatching { prefs.edit().remove(key).apply() }
    }
}

class InMemoryCacheTimestampStore : CacheTimestampStore {
    private val map = HashMap<String, Long>()
    @Synchronized
    override fun getLong(key: String, defaultValue: Long): Long = map[key] ?: defaultValue

    @Synchronized
    override fun putLong(key: String, value: Long) {
        map[key] = value
    }

    @Synchronized
    override fun remove(key: String) {
        map.remove(key)
    }
}

/**
 * Coordinates Stale-While-Revalidate metadata syncs per [MediaCacheBucket]:
 * - Tracks separate success/failure timestamps per bucket with corruption recovery.
 * - Deduplicates concurrent in-flight refreshes so fast menu taps share a single request.
 * - Never touches offline downloaded user files.
 */
class MediaCacheCoordinator(
    private val store: CacheTimestampStore = InMemoryCacheTimestampStore(),
    private val clockMs: () -> Long = { System.currentTimeMillis() }
) {
    private val stateMutex = Mutex()
    private val inFlight = HashMap<MediaCacheBucket, Deferred<Result<Int>>>()
    private val lastFailureAtMs = HashMap<MediaCacheBucket, Long>()

    fun lastSuccessAt(bucket: MediaCacheBucket): Long {
        val raw = store.getLong(successKey(bucket), 0L)
        val now = clockMs()
        // Guard against corrupted future timestamps (e.g. clock jumped backwards far)
        return if (raw < 0L || raw > now + MAX_CLOCK_SKEW_MS) {
            store.remove(successKey(bucket))
            0L
        } else {
            raw
        }
    }

    fun markSuccess(bucket: MediaCacheBucket) {
        val now = clockMs()
        store.putLong(successKey(bucket), now)
        lastFailureAtMs.remove(bucket)
    }

    fun markFailure(bucket: MediaCacheBucket) {
        lastFailureAtMs[bucket] = clockMs()
    }

    /**
     * Returns true when a background refresh should run for [bucket]:
     * - Always true if [hasCachedData] is false (unless inside failure backoff and not forced).
     * - True if [force] is true.
     * - True if the bucket's TTL has elapsed and we're not inside failure backoff.
     */
    fun shouldRefresh(
        bucket: MediaCacheBucket,
        hasCachedData: Boolean,
        force: Boolean = false
    ): Boolean {
        val now = clockMs()
        if (!force) {
            val failAt = lastFailureAtMs[bucket] ?: 0L
            if (failAt > 0L && (now - failAt) in 0L until bucket.failureBackoffMs) {
                return false
            }
        }
        if (force || !hasCachedData) return true
        val lastOk = lastSuccessAt(bucket)
        if (lastOk <= 0L) return true
        return (now - lastOk) >= bucket.ttlMs
    }

    /**
     * Executes [block] once per [bucket] at a time; concurrent callers await the same
     * in-flight [Deferred] result instead of firing duplicate HTTP requests.
     */
    suspend fun runDeduplicated(
        bucket: MediaCacheBucket,
        block: suspend () -> Result<Int>
    ): Result<Int> = coroutineScope {
        val existing = stateMutex.withLock { inFlight[bucket] }
        if (existing != null && existing.isActive) {
            return@coroutineScope existing.await()
        }
        val created = async {
            try {
                val res = block()
                if (res.isSuccess) {
                    markSuccess(bucket)
                } else {
                    markFailure(bucket)
                }
                res
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                markFailure(bucket)
                Result.failure(e)
            }
        }
        val activeDeferred = stateMutex.withLock {
            val current = inFlight[bucket]
            if (current != null && current.isActive) {
                created.cancel()
                current
            } else {
                inFlight[bucket] = created
                created
            }
        }
        try {
            activeDeferred.await()
        } finally {
            stateMutex.withLock {
                if (inFlight[bucket] === activeDeferred) {
                    inFlight.remove(bucket)
                }
            }
        }
    }

    fun clearMetadataTimestamps() {
        MediaCacheBucket.entries.forEach { bucket ->
            store.remove(successKey(bucket))
        }
        lastFailureAtMs.clear()
    }

    private fun successKey(bucket: MediaCacheBucket): String = "${bucket.prefKey}_last_ok_ms"

    companion object {
        private const val MAX_CLOCK_SKEW_MS = 24L * 60L * 60L * 1000L
    }
}
