package com.dhammaaudiopro

import com.dhammaaudiopro.data.cache.InMemoryCacheTimestampStore
import com.dhammaaudiopro.data.cache.MediaCacheBucket
import com.dhammaaudiopro.data.cache.MediaCacheCoordinator
import com.dhammaaudiopro.ui.components.hasValidPdfMagic
import com.dhammaaudiopro.ui.components.trimPdfPreviewCache
import java.io.File
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class MediaCacheAndPerformanceTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun separateBuckets_doNotAffectEachOthersTtl() {
        var now = 1_000_000L
        val coordinator = MediaCacheCoordinator(
            store = InMemoryCacheTimestampStore(),
            clockMs = { now }
        )

        coordinator.markSuccess(MediaCacheBucket.VIDEO)

        assertFalse(coordinator.shouldRefresh(MediaCacheBucket.VIDEO, hasCachedData = true))
        assertTrue(coordinator.shouldRefresh(MediaCacheBucket.PDF_BOOK, hasCachedData = true))
        assertTrue(coordinator.shouldRefresh(MediaCacheBucket.PDF_DOC, hasCachedData = true))
        assertTrue(coordinator.shouldRefresh(MediaCacheBucket.AUDIO, hasCachedData = true))

        // Advance past Video TTL (30 min)
        now += MediaCacheBucket.VIDEO.ttlMs + 1L
        assertTrue(coordinator.shouldRefresh(MediaCacheBucket.VIDEO, hasCachedData = true))
    }

    @Test
    fun failureBackoff_preventsRetryStorm_untilElapsedOrForced() {
        var now = 2_000_000L
        val coordinator = MediaCacheCoordinator(
            store = InMemoryCacheTimestampStore(),
            clockMs = { now }
        )

        coordinator.markFailure(MediaCacheBucket.VIDEO)
        assertFalse(coordinator.shouldRefresh(MediaCacheBucket.VIDEO, hasCachedData = false))
        assertTrue(coordinator.shouldRefresh(MediaCacheBucket.VIDEO, hasCachedData = false, force = true))
        // Unrelated bucket is NOT backed off
        assertTrue(coordinator.shouldRefresh(MediaCacheBucket.PDF_BOOK, hasCachedData = false))

        now += MediaCacheBucket.VIDEO.failureBackoffMs + 1L
        assertTrue(coordinator.shouldRefresh(MediaCacheBucket.VIDEO, hasCachedData = false))
    }

    @Test
    fun corruptedTimestamp_recoversSafelyToZero() {
        val now = 5_000_000L
        val store = InMemoryCacheTimestampStore()
        // Corrupt with far-future timestamp (> 24h ahead)
        store.putLong("${MediaCacheBucket.PDF_BOOK.prefKey}_last_ok_ms", now + 48L * 60L * 60L * 1000L)
        val coordinator = MediaCacheCoordinator(store = store, clockMs = { now })

        assertEquals(0L, coordinator.lastSuccessAt(MediaCacheBucket.PDF_BOOK))
        assertTrue(coordinator.shouldRefresh(MediaCacheBucket.PDF_BOOK, hasCachedData = true))

        // Negative corrupted timestamp
        store.putLong("${MediaCacheBucket.VIDEO.prefKey}_last_ok_ms", -123L)
        assertEquals(0L, coordinator.lastSuccessAt(MediaCacheBucket.VIDEO))
        assertTrue(coordinator.shouldRefresh(MediaCacheBucket.VIDEO, hasCachedData = true))
    }

    @Test
    fun runDeduplicated_mergesConcurrentSameBucket_andRunsDifferentBucketsIndependently() = runBlocking {
        val coordinator = MediaCacheCoordinator(store = InMemoryCacheTimestampStore())
        val videoCalls = AtomicInteger(0)
        val pdfCalls = AtomicInteger(0)

        val videoJobs = (1..5).map {
            async {
                coordinator.runDeduplicated(MediaCacheBucket.VIDEO) {
                    videoCalls.incrementAndGet()
                    delay(80L)
                    Result.success(12)
                }
            }
        }
        val pdfJob = async {
            coordinator.runDeduplicated(MediaCacheBucket.PDF_BOOK) {
                pdfCalls.incrementAndGet()
                delay(40L)
                Result.success(7)
            }
        }

        val videoResults = videoJobs.awaitAll()
        val pdfResult = pdfJob.await()

        assertEquals(1, videoCalls.get())
        assertEquals(1, pdfCalls.get())
        assertTrue(videoResults.all { it.getOrNull() == 12 })
        assertEquals(7, pdfResult.getOrNull())
    }

    @Test
    fun trimPdfPreviewCache_evictsOldestOnly_andPreservesActiveAndPartFiles() {
        val cacheDir = tempFolder.newFolder("dhamma_pdf_cache")
        val oldFile = File(cacheDir, "old.pdf").apply {
            writeBytes(ByteArray(400))
            setLastModified(1_000L)
        }
        val midFile = File(cacheDir, "mid.pdf").apply {
            writeBytes(ByteArray(400))
            setLastModified(2_000L)
        }
        val activeFile = File(cacheDir, "active.pdf").apply {
            writeBytes(ByteArray(400))
            setLastModified(500L)
        }
        val partFile = File(cacheDir, "resume.pdf.part").apply {
            writeBytes(ByteArray(400))
            setLastModified(100L)
        }

        trimPdfPreviewCache(cacheDir, maxBytes = 450L, excludeName = "active.pdf")

        assertFalse("Oldest cached PDF should be evicted", oldFile.exists())
        assertTrue("Newer cached PDF should stay under cap", midFile.exists())
        assertTrue("Excluded active PDF must not be deleted", activeFile.exists())
        assertTrue("Partial resume file must not be deleted", partFile.exists())
    }

    @Test
    fun hasValidPdfMagic_distinguishesValidPdfFromHtmlOrEmpty() {
        val valid = tempFolder.newFile("valid.pdf").apply {
            writeBytes("%PDF-1.7\n1 0 obj\n<<>>\nendobj\n".toByteArray(Charsets.ISO_8859_1))
        }
        val validWithBom = tempFolder.newFile("bom.pdf").apply {
            writeBytes("\uFEFF%PDF-1.4\nbody".toByteArray(Charsets.UTF_8))
        }
        val html = tempFolder.newFile("error.pdf").apply {
            writeBytes("<html><body>404 Not Found</body></html>".toByteArray(Charsets.UTF_8))
        }
        val empty = tempFolder.newFile("empty.pdf")

        assertTrue(hasValidPdfMagic(valid))
        assertTrue(hasValidPdfMagic(validWithBom))
        assertFalse(hasValidPdfMagic(html))
        assertFalse(hasValidPdfMagic(empty))
    }
}
