package com.dhammaaudiopro

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import com.dhammaaudiopro.data.model.DhammaAudio
import com.dhammaaudiopro.service.DhammaPlaybackService
import com.dhammaaudiopro.viewmodel.DhammaViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PlayerStabilityAndAnrSafetyTest {

    private fun sampleAudio(
        id: String,
        url: String = "https://dhammadownload.com/Audio-Library/Test/$id.mp3",
        durationSec: Int = 120
    ): DhammaAudio = DhammaAudio(
        id = id,
        title = "Track $id",
        teacherId = "teacher_1",
        teacherName = "Test Sayadaw",
        categoryId = "cat_1",
        categoryName = "တရားတော်",
        audioUrl = url,
        durationSec = durationSec
    )

    @Test
    fun artworkCompositor_memoryLookupNeverBlocksOrReturnsRecycledBitmap() {
        val uri = Uri.Builder()
            .scheme(DhammaPlaybackService.ARTWORK_SCHEME)
            .authority(DhammaPlaybackService.ARTWORK_HOST)
            .appendQueryParameter("photo", "https://example.com/missing_test_photo.jpg")
            .appendQueryParameter("teacher", "UncachedSayadawXYZ")
            .appendQueryParameter("category", "uncached_cat_xyz")
            .build()

        // Fresh cache miss should not block or fabricate a bitmap synchronously.
        val cold = DhammaPlaybackService.DhammaArtworkCompositor.getCachedBitmap(uri)
        assertNull(cold)

        val valid = Bitmap.createBitmap(32, 32, Bitmap.Config.ARGB_8888)
        DhammaPlaybackService.DhammaArtworkCompositor.putComposite(uri.toString(), valid)
        assertSame(valid, DhammaPlaybackService.DhammaArtworkCompositor.getCachedOrFallback(uri))

        // If a bitmap was somehow recycled externally, compositor must never return it.
        val recycledUri = Uri.Builder()
            .scheme(DhammaPlaybackService.ARTWORK_SCHEME)
            .authority(DhammaPlaybackService.ARTWORK_HOST)
            .appendQueryParameter("teacher", "RecycledTest")
            .build()
        val recycled = Bitmap.createBitmap(16, 16, Bitmap.Config.ARGB_8888)
        DhammaPlaybackService.DhammaArtworkCompositor.putComposite(recycledUri.toString(), recycled)
        recycled.recycle()
        assertNull(DhammaPlaybackService.DhammaArtworkCompositor.getCachedBitmap(recycledUri))
    }

    @Test
    fun artworkCompositor_decodeSampledBytesHandlesEmptyAndCorruptSafely() {
        assertNull(DhammaPlaybackService.DhammaArtworkCompositor.decodeSampledBytes(ByteArray(0), 512, 512))
        // Robolectric's ShadowBitmapFactory accepts arbitrary non-empty bytes without real Skia decoding,
        // so verify corrupt input completes cleanly without throwing or returning a recycled bitmap.
        val result = DhammaPlaybackService.DhammaArtworkCompositor.decodeSampledBytes(
            "not-a-valid-image".toByteArray(Charsets.UTF_8),
            512,
            512
        )
        assertTrue(result == null || !result.isRecycled)
    }

    @Test
    fun artworkCompositor_fallbackCacheReusesCompositeAcrossTracks() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val first = DhammaPlaybackService.DhammaArtworkCompositor.getOrCreateFallback(
            context = ctx,
            teacherName = "Sayadaw A",
            categoryId = "paritta"
        )
        val second = DhammaPlaybackService.DhammaArtworkCompositor.getOrCreateFallback(
            context = ctx,
            teacherName = "Sayadaw A",
            categoryId = "paritta"
        )
        assertNotNull(first)
        assertNotNull(second)
        assertFalse(first!!.isRecycled)
        assertSame(first, second)
    }

    @Test
    fun buildBoundedPlayQueue_deduplicatesByIdAndCanonicalUrl() {
        val target = sampleAudio("t2", "https://dhammadownload.com/Audio/Talk2.mp3")
        val dupUrl = sampleAudio("t2_dup", "http://www.dhammadownload.com/Audio//Talk2.mp3")
        val dupId = sampleAudio("t1", "https://dhammadownload.com/Audio/Other.mp3")
        val list = listOf(
            sampleAudio("t1", "https://dhammadownload.com/Audio/Talk1.mp3"),
            dupId,
            dupUrl,
            target,
            sampleAudio("t3", "https://dhammadownload.com/Audio/Talk3.mp3")
        )

        val (queue, idx) = DhammaViewModel.buildBoundedPlayQueue(target, list)
        assertEquals(3, queue.size)
        assertEquals(listOf("t1", "t2", "t3"), queue.map { it.id })
        assertEquals(1, idx)
        assertEquals("t2", queue[idx].id)
    }

    @Test
    fun buildBoundedPlayQueue_boundsLargeCatalogAndKeepsSelectedTrack() {
        val largeList = (0 until 500).map { i -> sampleAudio("track_$i") }
        val target = largeList[317]

        val (queue, idx) = DhammaViewModel.buildBoundedPlayQueue(target, largeList)
        assertEquals(DhammaViewModel.MAX_PLAY_QUEUE_SIZE, queue.size)
        assertTrue(idx in queue.indices)
        assertEquals(target.id, queue[idx].id)
    }

    @Test
    fun buildBoundedPlayQueue_handlesMissingOrEmptyQueueSafely() {
        val target = sampleAudio("solo")

        val (emptyQueue, emptyIdx) = DhammaViewModel.buildBoundedPlayQueue(target, emptyList())
        assertEquals(1, emptyQueue.size)
        assertEquals(0, emptyIdx)
        assertEquals("solo", emptyQueue[0].id)

        val other = sampleAudio("other")
        val (missingQueue, missingIdx) = DhammaViewModel.buildBoundedPlayQueue(target, listOf(other))
        assertEquals(2, missingQueue.size)
        assertEquals(0, missingIdx)
        assertEquals("solo", missingQueue[0].id)
    }
}
