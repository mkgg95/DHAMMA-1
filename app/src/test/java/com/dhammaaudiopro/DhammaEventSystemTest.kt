package com.dhammaaudiopro

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.work.Configuration
import androidx.work.WorkManager
import androidx.work.testing.WorkManagerTestInitHelper
import com.dhammaaudiopro.data.local.DhammaDatabase
import com.dhammaaudiopro.data.model.DhammaEvent
import com.dhammaaudiopro.data.model.EventFilterTab
import com.dhammaaudiopro.data.model.EventLifecycleStatus
import com.dhammaaudiopro.data.model.EventSourcePlatform
import com.dhammaaudiopro.data.model.EventVerificationStatus
import com.dhammaaudiopro.data.remote.DhammaEventProcessor
import com.dhammaaudiopro.data.remote.DhammaEventsApi
import com.dhammaaudiopro.data.repository.DhammaRepository
import com.dhammaaudiopro.worker.DhammaEventReminderScheduler
import java.time.ZonedDateTime
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DhammaEventSystemTest {

    private lateinit var db: DhammaDatabase
    private lateinit var repo: DhammaRepository

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, DhammaDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repo = DhammaRepository(db, enableRemoteQueryHydration = false)
    }

    @After
    fun teardown() {
        db.close()
    }

    @Test
    fun canonicalizeUrlAndDeduplicate_mergesYouTubeAndFacebookDuplicatesKeepingVerified() {
        assertEquals(
            "youtube.com/watch?v=abcXYZ123",
            DhammaEventProcessor.canonicalizeEventUrl("https://youtu.be/abcXYZ123?si=track123")
        )
        assertEquals(
            "youtube.com/watch?v=abcXYZ123",
            DhammaEventProcessor.canonicalizeEventUrl("https://www.youtube.com/live/abcXYZ123?feature=share")
        )
        assertEquals(
            "facebook.com/SitaguLive/posts/998877",
            DhammaEventProcessor.canonicalizeEventUrl("https://m.facebook.com/SitaguLive/posts/998877/?fbclid=IwAR0123&mibextid=Z")
        )

        val eventTimeMs = ZonedDateTime.of(2026, 12, 20, 19, 30, 0, 0, DhammaEventProcessor.YANGON_ZONE)
            .toInstant().toEpochMilli()

        val pendingFb = DhammaEvent(
            id = "fb-1",
            dedupKey = "fb_key",
            title = "အထူးဓမ္မသဘင် တရားပွဲ",
            sayadawName = "သီတဂူဆရာတော်ဘုရားကြီး",
            startTimeEpochMs = eventTimeMs,
            sourcePlatform = EventSourcePlatform.FACEBOOK,
            sourceUrl = "https://www.facebook.com/SitaguLive/posts/998877",
            verificationStatus = EventVerificationStatus.PENDING
        )
        val verifiedYtSameTalk = DhammaEvent(
            id = "yt-1",
            dedupKey = "yt_key",
            title = "အထူးဓမ္မသဘင် တရားပွဲ",
            sayadawName = "သီတဂူဆရာတော်ဘုရားကြီး",
            startTimeEpochMs = eventTimeMs,
            location = "ရန်ကုန်မြို့",
            sourcePlatform = EventSourcePlatform.YOUTUBE,
            sourceUrl = "https://youtu.be/abcXYZ123",
            liveUrl = "https://www.youtube.com/watch?v=abcXYZ123",
            verificationStatus = EventVerificationStatus.VERIFIED,
            pinned = true
        )

        val deduped = DhammaEventProcessor.deduplicateEvents(listOf(pendingFb, verifiedYtSameTalk))
        assertEquals(1, deduped.size)
        assertEquals(EventVerificationStatus.VERIFIED, deduped.first().verificationStatus)
        assertEquals("ရန်ကုန်မြို့", deduped.first().location)
        assertTrue(deduped.first().pinned)
    }

    @Test
    fun yangonTimezoneLifecycle_transitionsUpcomingTodayLiveCompletedAndPreservesManualOverrides() {
        val zone = DhammaEventProcessor.YANGON_ZONE
        val baseStart = ZonedDateTime.of(2026, 12, 15, 19, 0, 0, 0, zone).toInstant().toEpochMilli()
        val baseEnd = ZonedDateTime.of(2026, 12, 15, 21, 0, 0, 0, zone).toInstant().toEpochMilli()

        val event = DhammaEvent(
            id = "evt-life",
            dedupKey = "k-life",
            title = "ညနေခင်း ဓမ္မသဘင်",
            sayadawName = "ပါမောက္ခချုပ်ဆရာတော်",
            startTimeEpochMs = baseStart,
            endTimeEpochMs = baseEnd,
            verificationStatus = EventVerificationStatus.VERIFIED
        )

        val prevDayMs = ZonedDateTime.of(2026, 12, 14, 15, 0, 0, 0, zone).toInstant().toEpochMilli()
        val sameMorningMs = ZonedDateTime.of(2026, 12, 15, 10, 0, 0, 0, zone).toInstant().toEpochMilli()
        val duringLiveMs = ZonedDateTime.of(2026, 12, 15, 19, 45, 0, 0, zone).toInstant().toEpochMilli()
        val afterEndMs = ZonedDateTime.of(2026, 12, 15, 22, 0, 0, 0, zone).toInstant().toEpochMilli()

        assertEquals(EventLifecycleStatus.UPCOMING, DhammaEventProcessor.computeLifecycleStatus(event, prevDayMs))
        assertEquals(EventLifecycleStatus.TODAY, DhammaEventProcessor.computeLifecycleStatus(event, sameMorningMs))
        assertEquals(EventLifecycleStatus.LIVE_NOW, DhammaEventProcessor.computeLifecycleStatus(event, duringLiveMs))
        assertEquals(EventLifecycleStatus.COMPLETED, DhammaEventProcessor.computeLifecycleStatus(event, afterEndMs))

        val postponed = event.copy(lifecycleStatus = EventLifecycleStatus.POSTPONED)
        assertEquals(EventLifecycleStatus.POSTPONED, DhammaEventProcessor.computeLifecycleStatus(postponed, duringLiveMs))

        val cancelled = event.copy(lifecycleStatus = EventLifecycleStatus.CANCELLED)
        assertEquals(EventLifecycleStatus.CANCELLED, DhammaEventProcessor.computeLifecycleStatus(cancelled, duringLiveMs))
    }

    @Test
    fun repositoryVerifiedEventsFlow_neverExposesPendingRejectedOrHiddenEvents() = runBlocking {
        val futureStart = System.currentTimeMillis() + 3_600_000L
        val events = listOf(
            DhammaEvent(
                id = "e-verified",
                dedupKey = "k-verified",
                title = "မဟာသတိပဋ္ဌာန် တရားပွဲ",
                sayadawName = "မဟာစည်ဆရာတော်",
                startTimeEpochMs = futureStart,
                location = "မန္တလေး",
                sourcePlatform = EventSourcePlatform.YOUTUBE,
                liveUrl = "https://www.youtube.com/watch?v=verified1",
                verificationStatus = EventVerificationStatus.VERIFIED
            ),
            DhammaEvent(
                id = "e-pending",
                dedupKey = "k-pending",
                title = "Pending Unapproved Post",
                sayadawName = "Unknown",
                startTimeEpochMs = futureStart,
                verificationStatus = EventVerificationStatus.PENDING
            ),
            DhammaEvent(
                id = "e-rejected",
                dedupKey = "k-rejected",
                title = "Rejected Spam",
                sayadawName = "Spam",
                startTimeEpochMs = futureStart,
                verificationStatus = EventVerificationStatus.REJECTED
            ),
            DhammaEvent(
                id = "e-hidden",
                dedupKey = "k-hidden",
                title = "Hidden Event",
                sayadawName = "Hidden",
                startTimeEpochMs = futureStart,
                verificationStatus = EventVerificationStatus.HIDDEN
            )
        )
        repo.saveEvents(events)

        val visible = repo.verifiedEventsFlow.first()
        assertEquals(1, visible.size)
        assertEquals("e-verified", visible.first().id)

        // Bilingual search check (Myanmar + English + Location)
        val hitsByEn = DhammaEventProcessor.filterAndSearchEvents(visible, EventFilterTab.ALL, "mahasi mandalay".replace("mandalay", "မန္တလေး"))
        assertEquals(1, hitsByEn.size)
        val hitsByPartialEnd = DhammaEventProcessor.filterAndSearchEvents(visible, EventFilterTab.ALL, "တရားပွဲ")
        assertEquals(1, hitsByPartialEnd.size)
        assertTrue(DhammaEventProcessor.filterAndSearchEvents(visible, EventFilterTab.COMPLETED, "").isEmpty())
    }

    @Test
    fun eventsApiParsers_parseVerifiedJsonAndPendingYouTubeRssSafely() {
        val json = """
            {
              "items": [
                {
                  "id": "api-1",
                  "title": "သီတဂူ ဓမ္မသဘင် Live",
                  "sayadawName": "သီတဂူဆရာတော်",
                  "startTimeEpochMs": 1797339600000,
                  "sourcePlatform": "YOUTUBE",
                  "liveUrl": "https://www.youtube.com/watch?v=live123",
                  "verificationStatus": "VERIFIED",
                  "pinned": true
                },
                {
                  "id": "api-2",
                  "title": "Unverified Draft",
                  "sayadawName": "Test",
                  "verificationStatus": "PENDING"
                }
              ]
            }
        """.trimIndent()
        val parsed = DhammaEventsApi.parseEventsPayload(json)
        assertEquals(2, parsed.size)
        val published = DhammaEventProcessor.filterPublishedForUsers(parsed)
        assertEquals(1, published.size)
        assertEquals("api-1", published.first().id)

        val rss = """
            <?xml version="1.0" encoding="UTF-8"?>
            <feed xmlns:yt="http://www.youtube.com/xml/schemas/2015" xmlns:media="http://search.yahoo.com/mrss/">
              <entry>
                <title>ဓမ္မသဘင် တရားတော် Live</title>
                <link rel="alternate" href="https://www.youtube.com/watch?v=rss789"/>
                <published>2026-12-15T12:30:00Z</published>
              </entry>
              <entry>
                <title>Unrelated Random Vlog</title>
                <link rel="alternate" href="https://www.youtube.com/watch?v=vlog999"/>
                <published>2026-12-15T12:00:00Z</published>
              </entry>
            </feed>
        """.trimIndent()
        val rssEvents = DhammaEventsApi.parsePublicYouTubeFeedXml(rss, "Dhamma Channel")
        assertEquals(1, rssEvents.size)
        assertEquals(EventVerificationStatus.PENDING, rssEvents.first().verificationStatus)
    }

    @Test
    fun eventReminderSchedulerAndRoomToggle_scheduleAndCancelCleanly() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        WorkManagerTestInitHelper.initializeTestWorkManager(
            context,
            Configuration.Builder().build()
        )
        val futureStart = System.currentTimeMillis() + 7_200_000L
        val event = DhammaEvent(
            id = "rem-evt-1",
            dedupKey = "rem-k-1",
            title = "တရားပွဲ အသိပေးစမ်းသပ်မှု",
            sayadawName = "သီတဂူဆရာတော်",
            startTimeEpochMs = futureStart,
            verificationStatus = EventVerificationStatus.VERIFIED
        )
        repo.saveEvents(listOf(event))

        val scheduledAt = DhammaEventReminderScheduler.scheduleReminder(context, event, leadMinutes = 30)
        assertTrue(scheduledAt > System.currentTimeMillis())
        repo.setEventReminder(event.id, enabled = true, scheduledAtMs = scheduledAt)

        val workInfos = WorkManager.getInstance(context)
            .getWorkInfosForUniqueWork(DhammaEventReminderScheduler.uniqueWorkName(event.id))
            .get()
        assertTrue(workInfos.isNotEmpty())
        assertTrue(repo.verifiedEventsFlow.first().first { it.id == event.id }.reminderEnabled)

        DhammaEventReminderScheduler.cancelReminder(context, event.id)
        repo.setEventReminder(event.id, enabled = false)
        assertFalse(repo.verifiedEventsFlow.first().first { it.id == event.id }.reminderEnabled)
    }
}
