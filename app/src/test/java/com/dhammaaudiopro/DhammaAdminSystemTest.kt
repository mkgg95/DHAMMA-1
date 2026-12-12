package com.dhammaaudiopro

import android.app.Application
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Looper
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.dhammaaudiopro.data.local.AdminBackupManager
import com.dhammaaudiopro.data.local.AdminSessionStore
import com.dhammaaudiopro.data.local.DhammaDatabase
import com.dhammaaudiopro.data.local.FavoriteEntity
import com.dhammaaudiopro.data.local.LocalAdminAuthManager
import com.dhammaaudiopro.data.local.LocalAuthResult
import com.dhammaaudiopro.data.model.AdminEventDraft
import com.dhammaaudiopro.data.model.AdminSession
import com.dhammaaudiopro.data.model.EventLifecycleStatus
import com.dhammaaudiopro.data.model.EventSourcePlatform
import com.dhammaaudiopro.data.model.EventVerificationStatus
import com.dhammaaudiopro.data.remote.DhammaEventsApi
import com.dhammaaudiopro.data.remote.LocalDhammaDiscoveryEngine
import com.dhammaaudiopro.data.repository.DhammaRepository
import com.dhammaaudiopro.service.DhammaPlaybackService
import com.dhammaaudiopro.viewmodel.DhammaViewModel
import com.sun.net.httpserver.HttpServer
import java.net.InetSocketAddress
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DhammaAdminSystemTest {

    private lateinit var context: Context
    private lateinit var db: DhammaDatabase
    private lateinit var sessionStore: AdminSessionStore
    private lateinit var feedServer: HttpServer
    private lateinit var feedBaseUrl: String

    private var clockMs = 1_750_000_000_000L

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, DhammaDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        sessionStore = AdminSessionStore(context)
        sessionStore.clearAll()

        feedServer = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        feedBaseUrl = "http://127.0.0.1:${feedServer.address.port}"

        feedServer.createContext("/youtube.xml") { ex ->
            val xml = """
                <?xml version="1.0" encoding="UTF-8"?>
                <feed xmlns:yt="http://www.youtube.com/xml/schemas/2015">
                  <title>Sitagu Official</title>
                  <entry>
                    <title>သီတဂူဆရာတော် အထူးဓမ္မသဘင် Live</title>
                    <link rel="alternate" href="https://www.youtube.com/watch?v=sitaguLive01"/>
                    <published>2026-12-20T12:30:00Z</published>
                    <author><name>Sitagu</name></author>
                  </entry>
                  <entry>
                    <title>Random Music Video Not Dhamma</title>
                    <link rel="alternate" href="https://www.youtube.com/watch?v=music999"/>
                    <published>2026-12-20T10:00:00Z</published>
                  </entry>
                </feed>
            """.trimIndent().toByteArray(Charsets.UTF_8)
            ex.responseHeaders.add("Content-Type", "application/atom+xml; charset=utf-8")
            ex.sendResponseHeaders(200, xml.size.toLong())
            ex.responseBody.use { it.write(xml) }
        }

        feedServer.createContext("/monastery.rss") { ex ->
            val rss = """
                <?xml version="1.0" encoding="UTF-8"?>
                <rss version="2.0">
                  <channel>
                    <title>Mahasi Yeiktha</title>
                    <item>
                      <title>မဟာစည် သတိပဋ္ဌာန် တရားစခန်း ဖွင့်ပွဲ</title>
                      <link>https://mahasi.example.org/events/2026-12-retreat</link>
                      <pubDate>Sun, 20 Dec 2026 09:00:00 +0630</pubDate>
                      <description>၇ ရက် တရားစခန်း ဓမ္မသဘင်</description>
                    </item>
                  </channel>
                </rss>
            """.trimIndent().toByteArray(Charsets.UTF_8)
            ex.responseHeaders.add("Content-Type", "application/rss+xml; charset=utf-8")
            ex.sendResponseHeaders(200, rss.size.toLong())
            ex.responseBody.use { it.write(rss) }
        }

        feedServer.createContext("/schema.html") { ex ->
            val html = """
                <!doctype html>
                <html><head>
                <script type="application/ld+json">
                {
                  "@context": "https://schema.org",
                  "@type": "Event",
                  "name": "ပါမောက္ခချုပ်ဆရာတော် ဓမ္မပူဇာ တရားပွဲ",
                  "startDate": "2026-12-24T19:00:00+06:30",
                  "location": { "@type": "Place", "name": "မန္တလေးမြို့" },
                  "url": "https://itbm.example.org/dhamma-2026"
                }
                </script>
                </head><body><p>Dhamma Event</p></body></html>
            """.trimIndent().toByteArray(Charsets.UTF_8)
            ex.responseHeaders.add("Content-Type", "text/html; charset=utf-8")
            ex.sendResponseHeaders(200, html.size.toLong())
            ex.responseBody.use { it.write(html) }
        }

        feedServer.createContext("/broken") { ex ->
            val msg = "Internal Error".toByteArray(Charsets.UTF_8)
            ex.sendResponseHeaders(503, msg.size.toLong())
            ex.responseBody.use { it.write(msg) }
        }

        feedServer.start()
    }

    @After
    fun teardown() {
        feedServer.stop(0)
        sessionStore.clearAll()
        db.close()
    }

    @Test
    fun standaloneAuth_enforcesFirstTimeSetupLockoutHashingRateLimitTimeoutAndRecovery() = runBlocking {
        val auth = LocalAdminAuthManager(db, sessionStore) { clockMs }

        assertTrue(auth.needsInitialSetup())
        assertNull(auth.verifyActiveSession())

        val setupRes = auth.createPrimaryAdmin(
            username = "dhamma_owner",
            password = "StrongOwnerPass!2026",
            sessionTimeoutMinutes = 30
        )
        assertTrue(setupRes is LocalAuthResult.Success)
        val (initialSession, recoveryCode) = (setupRes as LocalAuthResult.Success).data
        assertEquals("dhamma_owner", initialSession.username)
        assertTrue(recoveryCode.startsWith("DHAMMA-"))
        assertFalse(auth.needsInitialSetup())

        // Second setup attempt MUST fail permanently
        val secondSetup = auth.createPrimaryAdmin("attacker", "AttackPass123!", 30)
        assertTrue(secondSetup is LocalAuthResult.Error)

        // Password and recovery code MUST NEVER be persisted in plaintext in Room or SharedPrefs
        val entity = db.adminAccountDao().getPrimaryAccount()!!
        assertTrue(entity.passwordHash.startsWith("pbkdf2$"))
        assertNotEquals("StrongOwnerPass!2026", entity.passwordHash)
        assertFalse(entity.recoveryCodeHash.contains(recoveryCode))

        val prefs = context.getSharedPreferences("dhamma_admin_session_store", Context.MODE_PRIVATE)
        assertFalse(prefs.contains("password"))
        assertFalse(prefs.contains("server_base_url"))

        // Logout clears session token cleanly
        auth.logout()
        assertNull(auth.verifyActiveSession())

        // 5 consecutive failed logins trigger rate-limit lockout
        repeat(4) {
            val bad = auth.login("dhamma_owner", "WrongPassword")
            assertTrue(bad is LocalAuthResult.Error)
        }
        val locked = auth.login("dhamma_owner", "WrongPassword")
        assertTrue(locked is LocalAuthResult.Locked)

        // Even correct password is blocked during active lockout
        val stillLocked = auth.login("dhamma_owner", "StrongOwnerPass!2026")
        assertTrue(stillLocked is LocalAuthResult.Locked)

        // Advance clock past 60s lockout -> login succeeds
        clockMs += 65_000L
        val loginOk = auth.login("dhamma_owner", "StrongOwnerPass!2026")
        assertTrue(loginOk is LocalAuthResult.Success)
        assertNotNull(auth.verifyActiveSession())

        // Session expiration (timeout > 30 min) automatically invalidates session
        clockMs += 31 * 60_000L
        assertNull(auth.verifyActiveSession())

        // Recovery code resets password and rotates recovery code
        val recovered = auth.recoverPasswordWithCode("dhamma_owner", recoveryCode, "RotatedPass!2026")
        assertTrue(recovered is LocalAuthResult.Success)
        val (_, rotatedRecoveryCode) = (recovered as LocalAuthResult.Success).data
        assertNotEquals(recoveryCode, rotatedRecoveryCode)

        // Old recovery code no longer works
        assertTrue(auth.recoverPasswordWithCode("dhamma_owner", recoveryCode, "AnotherPass!999") is LocalAuthResult.Error)

        // New password works and Change Password validates current password
        auth.logout()
        assertTrue(auth.login("dhamma_owner", "RotatedPass!2026") is LocalAuthResult.Success)
        val changeOk = auth.changePassword("RotatedPass!2026", "FinalAdminPass!2026")
        assertTrue(changeOk is LocalAuthResult.Success)
    }

    @Test
    fun localDiscoveryEngine_parsesFeedsDeduplicatesAndQuarantinesInPending() = runBlocking {
        val repo = DhammaRepository(db, enableRemoteQueryHydration = false)
        val engine = LocalDhammaDiscoveryEngine(db)

        val s1 = repo.addEventSource(
            name = "Sitagu YT",
            platform = EventSourcePlatform.YOUTUBE,
            channelOrPageId = "UC_SITAGU",
            feedOrPageUrl = "$feedBaseUrl/youtube.xml",
            keywordsFilter = "တရား,ဓမ္မ,live"
        ).getOrThrow()

        val s2 = repo.addEventSource(
            name = "Mahasi Web RSS",
            platform = EventSourcePlatform.WEBSITE,
            channelOrPageId = "",
            feedOrPageUrl = "$feedBaseUrl/monastery.rss",
            keywordsFilter = ""
        ).getOrThrow()

        val s3 = repo.addEventSource(
            name = "ITBM Schema Page",
            platform = EventSourcePlatform.WEBSITE,
            channelOrPageId = "",
            feedOrPageUrl = "$feedBaseUrl/schema.html",
            keywordsFilter = ""
        ).getOrThrow()

        val sBad = repo.addEventSource(
            name = "Offline Mirror",
            platform = EventSourcePlatform.WEBSITE,
            channelOrPageId = "",
            feedOrPageUrl = "$feedBaseUrl/broken",
            keywordsFilter = ""
        ).getOrThrow()

        // First discovery run: 1 from YT (non-dhamma music skipped), 1 from RSS, 1 from HTML Schema, 1 HTTP 503 failure
        val run1 = engine.discoverAllActiveSources()
        assertEquals(4, run1.sourcesChecked)
        assertEquals(3, run1.insertedTotal)
        assertEquals(1, run1.failedSources)

        val allAfter1 = repo.allAdminEventsFlow.first()
        assertEquals(3, allAfter1.size)
        assertTrue(allAfter1.all { it.verificationStatus == EventVerificationStatus.PENDING })
        // Public users MUST NOT see any PENDING events
        assertTrue(repo.verifiedEventsFlow.first().isEmpty())

        // Second discovery run: multi-layer deduplication skips duplicates cleanly
        val run2 = engine.discoverSingleSource(s1.id)
        assertEquals(0, run2.insertedTotal)
        assertEquals(1, run2.dedupedTotal)

        // Verify error status recorded on broken source + discovery_logs persisted
        val logs = repo.discoveryLogsFlow.first()
        assertTrue(logs.any { it.sourceId == sBad.id && it.status == "ERROR" })
        val sources = repo.eventSourcesFlow.first()
        assertEquals("ERROR", sources.first { it.id == sBad.id }.lastStatus)
        assertEquals("SUCCESS", sources.first { it.id == s2.id }.lastStatus)
        assertEquals("SUCCESS", sources.first { it.id == s3.id }.lastStatus)

        // Approve 1 event -> public feed gets ONLY that verified event + audit trail logged
        val evt = allAfter1.first { it.sourcePlatform == EventSourcePlatform.YOUTUBE }
        repo.verifyAdminEvent(evt.id, EventVerificationStatus.VERIFIED, "dhamma_owner", "Approved YT live")
        assertEquals(1, repo.verifiedEventsFlow.first().size)

        // Reject -> disappears from public feed
        repo.verifyAdminEvent(evt.id, EventVerificationStatus.REJECTED, "dhamma_owner", "Duplicate post")
        assertTrue(repo.verifiedEventsFlow.first().isEmpty())

        // Verify again then Hide -> disappears from public feed
        repo.verifyAdminEvent(evt.id, EventVerificationStatus.VERIFIED, "dhamma_owner", "Re-verified")
        assertEquals(1, repo.verifiedEventsFlow.first().size)
        repo.verifyAdminEvent(evt.id, EventVerificationStatus.HIDDEN, "dhamma_owner", "Archived")
        assertTrue(repo.verifiedEventsFlow.first().isEmpty())

        val audits = repo.verificationAuditsFlow.first()
        assertEquals(4, audits.size)
    }

    @Test
    fun backupExportAndRestore_verifiesSha256AndPreservesUserFavoritesAndLibrary() = runBlocking {
        val repo = DhammaRepository(db, enableRemoteQueryHydration = false)
        val backup = AdminBackupManager(db)

        // Seed user personal favorite that must survive admin restore
        db.favoriteDao().insert(
            FavoriteEntity(
                id = "user-fav-1",
                itemType = "audio",
                itemId = "audio-001",
                title = "မေတ္တာသုတ်",
                subtitle = "မင်းကွန်းဆရာတော်",
                createdAt = 1700000000000L
            )
        )

        val createdEvent = repo.saveAdminEvent(
            AdminEventDraft(
                title = "သီတဂူ တရားပွဲ Backup Test",
                sayadawName = "သီတဂူဆရာတော်",
                verificationStatus = EventVerificationStatus.VERIFIED,
                lifecycleStatus = EventLifecycleStatus.UPCOMING,
                pinned = true
            ),
            adminActor = "dhamma_owner"
        ).getOrThrow()

        val exportedJson = backup.exportBackupJson()
        val validSummary = backup.validateBackupJson(exportedJson)
        assertTrue(validSummary.valid)
        assertEquals(1, validSummary.eventCount)
        assertFalse(exportedJson.contains("passwordHash"))

        // Tampering with JSON must fail SHA-256 verification cleanly
        val tamperedObj = JSONObject(exportedJson)
        tamperedObj.getJSONObject("payload").getJSONArray("events").getJSONObject(0)
            .put("title", "Tampered Title!")
        val tamperedSummary = backup.validateBackupJson(tamperedObj.toString())
        assertFalse(tamperedSummary.valid)
        assertTrue(backup.restoreBackupJson(tamperedObj.toString()).isFailure)

        // Delete event from DB, then restore from valid backup -> event comes back & user favorite stays intact
        repo.deleteAdminEvent(createdEvent.id, "dhamma_owner")
        assertTrue(repo.verifiedEventsFlow.first().isEmpty())

        val restoreRes = backup.restoreBackupJson(exportedJson)
        assertTrue(restoreRes.isSuccess)
        val restoredEvents = repo.verifiedEventsFlow.first()
        assertEquals(1, restoredEvents.size)
        assertEquals("သီတဂူ တရားပွဲ Backup Test", restoredEvents.first().title)

        val favs = db.favoriteDao().getAllOnce()
        assertEquals(1, favs.size)
        assertEquals("user-fav-1", favs.first().id)
    }

    @Test
    fun catalogAdminCrud_createsEditsDeletesSayadawsCategoriesAndAudiosWithoutWebsite() = runBlocking {
        val repo = DhammaRepository(db, enableRemoteQueryHydration = false)

        val cat = repo.saveAdminCategory(null, "ဓမ္မသဘင်အထူး", "Special Dhamma Talks", 12).getOrThrow()
        val sayadaw = repo.saveAdminSayadaw(
            id = null,
            name = "စမ်းသပ် ဆရာတော်",
            englishSlug = "test-sayadaw",
            photoUrl = "https://example.org/sayadaw.jpg",
            bio = "Dhamma bio",
            featured = true
        ).getOrThrow()

        val audio = repo.saveAdminAudio(
            id = null,
            title = "သတိပဋ္ဌာန် တရားတော်",
            sayadawId = sayadaw.id,
            categoryId = cat.id,
            audioUrl = "https://example.org/audio/satipatthana.mp3",
            coverUrl = "",
            durationSec = 1850,
            format = "MP3"
        ).getOrThrow()

        assertEquals("ဓမ္မသဘင်အထူး", audio.categoryName)
        assertEquals(1, repo.allAudiosAdminFlow.first().size)
        assertEquals(1, repo.allSayadawsFlow.first().size)

        // Delete audio & sayadaw & category cleanly
        repo.deleteAdminAudio(audio.id)
        assertTrue(repo.allAudiosAdminFlow.first().isEmpty())
        repo.deleteAdminSayadaw(sayadaw.id)
        assertTrue(repo.allSayadawsFlow.first().isEmpty())
        repo.deleteAdminCategory(cat.id)

        // Standalone syncVerifiedEvents with blank endpoint NEVER hits website & returns local verified count
        val localRes = repo.syncVerifiedEvents("")
        assertTrue(localRes.isSuccess)
        assertEquals(0, localRes.getOrNull())
        assertTrue(DhammaEventsApi.defaultEventsSyncUrl().isBlank())
    }

    @Test
    fun viewModel_runsFullStandaloneSetupLoginCrudAndLogoutWithoutWebsite() = runBlocking {
        DhammaViewModel.skipAutoSyncForTesting = true
        val app = ApplicationProvider.getApplicationContext<Application>()
        val prodDb = DhammaDatabase.getInstance(app)
        prodDb.adminAccountDao().deleteAllAccountsForTest()
        val mainLooper = Shadows.shadowOf(Looper.getMainLooper())

        fun awaitState(timeoutMs: Long = 5_000L, predicate: () -> Boolean) {
            val deadline = System.currentTimeMillis() + timeoutMs
            while (!predicate() && System.currentTimeMillis() < deadline) {
                mainLooper.idleFor(50, TimeUnit.MILLISECONDS)
                Thread.sleep(15L)
            }
            mainLooper.idle()
            assertTrue("Timed out waiting for expected ViewModel Admin state", predicate())
        }

        val svcController = Robolectric.buildService(DhammaPlaybackService::class.java).create()
        val svc = svcController.get()
        val svcComponent = ComponentName(app, DhammaPlaybackService::class.java)
        val svcIntent = Intent("androidx.media3.session.MediaSessionService").setPackage(app.packageName)
        val binder = svc.onBind(svcIntent)
        Shadows.shadowOf(app).setComponentNameAndServiceForBindService(svcComponent, binder)

        val vm = DhammaViewModel(app)
        val verifiedCollector = CoroutineScope(Dispatchers.Default).launch {
            vm.verifiedEvents.collect {}
        }
        try {
            vm.openAdminDashboard()
            awaitState { vm.adminState.value.isOpen && !vm.adminState.value.isAuthLoading && vm.adminState.value.needsInitialSetup }
            assertTrue(vm.adminState.value.isOpen)
            assertTrue(vm.adminState.value.needsInitialSetup)

            vm.createPrimaryAdminAccount("vm_admin", "VmAdminPass!2026", 30)
            awaitState { vm.adminState.value.session != null && !vm.adminState.value.isAuthLoading }
            val stAfterSetup = vm.adminState.value
            assertFalse(stAfterSetup.needsInitialSetup)
            assertEquals("vm_admin", stAfterSetup.session?.username)
            assertTrue(stAfterSetup.oneTimeRecoveryCode?.startsWith("DHAMMA-") == true)

            vm.saveAdminEvent(
                AdminEventDraft(
                    title = "ViewModel Standalone Live",
                    sayadawName = "သီတဂူဆရာတော်",
                    verificationStatus = EventVerificationStatus.VERIFIED
                )
            )
            awaitState { vm.verifiedEvents.value.any { it.title == "ViewModel Standalone Live" } }
            assertTrue(vm.verifiedEvents.value.any { it.title == "ViewModel Standalone Live" })

            vm.logoutAdmin()
            awaitState { vm.adminState.value.session == null && vm.adminState.value.allEvents.isEmpty() }
            assertNull(vm.adminState.value.session)
            assertTrue(vm.adminState.value.allEvents.isEmpty())
        } finally {
            verifiedCollector.cancel()
            vm.logoutAdmin()
            mainLooper.idle()
            svcController.destroy()
            prodDb.adminAccountDao().deleteAllAccountsForTest()
            DhammaViewModel.skipAutoSyncForTesting = false
        }
    }
}
