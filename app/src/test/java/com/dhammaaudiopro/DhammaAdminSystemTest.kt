package com.dhammaaudiopro

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.dhammaaudiopro.data.local.AdminSessionStore
import com.dhammaaudiopro.data.model.AdminEventDraft
import com.dhammaaudiopro.data.model.AdminSession
import com.dhammaaudiopro.data.model.EventLifecycleStatus
import com.dhammaaudiopro.data.model.EventSourcePlatform
import com.dhammaaudiopro.data.model.EventVerificationStatus
import com.dhammaaudiopro.data.remote.AdminApiResult
import com.dhammaaudiopro.data.remote.DhammaAdminApi
import com.dhammaaudiopro.data.remote.DhammaEventsApi
import com.sun.net.httpserver.HttpExchange
import com.sun.net.httpserver.HttpServer
import java.net.InetSocketAddress
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DhammaAdminSystemTest {

    private lateinit var server: HttpServer
    private lateinit var baseUrl: String
    private val activeTokens = ConcurrentHashMap<String, String>()
    private val events = mutableListOf<JSONObject>()
    private val sources = mutableListOf<JSONObject>()
    private val logs = mutableListOf<JSONObject>()

    private val expectedAdminEmail = "unit-admin@dhamma-test.invalid"
    private val expectedAdminPass = "UnitTestPass!2026"

    @Before
    fun startMockBackendServer() {
        server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        baseUrl = "http://127.0.0.1:${server.address.port}"

        server.createContext("/") { ex ->
            val path = ex.requestURI.path.trimEnd('/').ifEmpty { "/" }
            val method = ex.requestMethod.uppercase()
            val bodyStr = ex.requestBody.bufferedReader(Charsets.UTF_8).use { it.readText() }

            when {
                method == "GET" && path == "/api/events" -> {
                    val arr = JSONArray()
                    events.filter { it.optString("verificationStatus") == "VERIFIED" }.forEach { arr.put(it) }
                    respondJson(ex, 200, JSONObject().put("items", arr))
                }

                method == "POST" && path == "/api/admin/auth/login" -> {
                    val req = JSONObject(bodyStr)
                    val email = req.optString("email")
                    val pass = req.optString("password")
                    if (email.equals(expectedAdminEmail, ignoreCase = true) && pass == expectedAdminPass) {
                        val token = "tok_${UUID.randomUUID()}"
                        activeTokens[token] = email
                        respondJson(
                            ex,
                            200,
                            JSONObject()
                                .put("token", token)
                                .put(
                                    "admin",
                                    JSONObject()
                                        .put("email", email)
                                        .put("role", "ADMIN")
                                        .put("expiresAt", System.currentTimeMillis() + 3_600_000L)
                                )
                        )
                    } else {
                        respondJson(ex, 401, JSONObject().put("error", "Invalid credentials"))
                    }
                }

                method == "GET" && path == "/api/admin/auth/session" -> {
                    val email = authenticate(ex) ?: return@createContext
                    respondJson(
                        ex,
                        200,
                        JSONObject()
                            .put("authenticated", true)
                            .put(
                                "admin",
                                JSONObject()
                                    .put("email", email)
                                    .put("role", "ADMIN")
                                    .put("expiresAt", System.currentTimeMillis() + 3_600_000L)
                            )
                    )
                }

                method == "POST" && path == "/api/admin/auth/logout" -> {
                    val token = ex.requestHeaders.getFirst("Authorization")?.removePrefix("Bearer ")?.trim().orEmpty()
                    activeTokens.remove(token)
                    respondJson(ex, 200, JSONObject().put("ok", true))
                }

                path.startsWith("/api/admin/") -> {
                    authenticate(ex) ?: return@createContext
                    handleAdminRoute(ex, method, path, bodyStr)
                }

                else -> respondJson(ex, 404, JSONObject().put("error", "Not found"))
            }
        }
        server.start()
    }

    @After
    fun stopServer() {
        server.stop(0)
    }

    private fun authenticate(ex: HttpExchange): String? {
        val header = ex.requestHeaders.getFirst("Authorization").orEmpty()
        val token = header.removePrefix("Bearer ").trim()
        val email = activeTokens[token]
        if (!header.startsWith("Bearer ") || email == null) {
            respondJson(ex, 401, JSONObject().put("error", "Unauthorized"))
            return null
        }
        return email
    }

    private fun handleAdminRoute(ex: HttpExchange, method: String, path: String, bodyStr: String) {
        when {
            method == "GET" && path == "/api/admin/events" -> {
                val query = ex.requestURI.query.orEmpty()
                val filterStatus = query.split("&").firstOrNull { it.startsWith("verificationStatus=") }
                    ?.substringAfter("=")
                val arr = JSONArray()
                events.filter { filterStatus.isNullOrBlank() || it.optString("verificationStatus") == filterStatus }
                    .forEach { arr.put(it) }
                respondJson(ex, 200, JSONObject().put("items", arr))
            }

            method == "POST" && path == "/api/admin/events" -> {
                val req = JSONObject(bodyStr)
                val evt = JSONObject(req.toString())
                    .put("id", "evt_${events.size + 1}")
                    .put("discoveredAt", System.currentTimeMillis())
                    .put("updatedAt", System.currentTimeMillis())
                events.add(evt)
                respondJson(ex, 201, JSONObject().put("item", evt))
            }

            method == "POST" && path == "/api/admin/events/discover" -> {
                val discovered = JSONObject()
                    .put("id", "evt_disc_${events.size + 1}")
                    .put("title", "သီတဂူ တိုက်ရိုက် Live တရားပွဲ")
                    .put("sayadawName", "သီတဂူဆရာတော်")
                    .put("sourcePlatform", "YOUTUBE")
                    .put("liveUrl", "https://www.youtube.com/watch?v=discLive01")
                    .put("sourceUrl", "https://www.youtube.com/watch?v=discLive01")
                    .put("verificationStatus", "PENDING")
                    .put("lifecycleStatus", "UPCOMING")
                    .put("discoveredAt", System.currentTimeMillis())
                    .put("updatedAt", System.currentTimeMillis())
                events.add(discovered)
                val logEntry = JSONObject()
                    .put("id", "log_${logs.size + 1}")
                    .put("sourceId", sources.firstOrNull()?.optString("id") ?: "src_1")
                    .put("sourceName", sources.firstOrNull()?.optString("name") ?: "Sitagu YT")
                    .put("ranAt", System.currentTimeMillis())
                    .put("fetchedCount", 1)
                    .put("insertedCount", 1)
                    .put("dedupedCount", 0)
                    .put("status", "SUCCESS")
                logs.add(logEntry)
                respondJson(
                    ex,
                    200,
                    JSONObject()
                        .put("sourcesChecked", sources.size)
                        .put("fetchedTotal", 1)
                        .put("insertedTotal", 1)
                        .put("dedupedTotal", 0)
                        .put("logs", JSONArray().put(logEntry))
                )
            }

            method == "POST" && path.matches(Regex("^/api/admin/events/[^/]+/verify$")) -> {
                val id = path.removePrefix("/api/admin/events/").removeSuffix("/verify")
                val target = events.firstOrNull { it.optString("id") == id }
                if (target == null) {
                    respondJson(ex, 404, JSONObject().put("error", "Not found"))
                    return
                }
                val req = JSONObject(bodyStr)
                target.put("verificationStatus", req.optString("status"))
                target.put("updatedAt", System.currentTimeMillis())
                respondJson(ex, 200, JSONObject().put("item", target))
            }

            method == "PUT" && path.matches(Regex("^/api/admin/events/[^/]+$")) -> {
                val id = path.removePrefix("/api/admin/events/")
                val target = events.firstOrNull { it.optString("id") == id }
                if (target == null) {
                    respondJson(ex, 404, JSONObject().put("error", "Not found"))
                    return
                }
                val patch = JSONObject(bodyStr)
                for (k in patch.keys()) {
                    target.put(k, patch.get(k))
                }
                target.put("updatedAt", System.currentTimeMillis())
                respondJson(ex, 200, JSONObject().put("item", target))
            }

            method == "DELETE" && path.matches(Regex("^/api/admin/events/[^/]+$")) -> {
                val id = path.removePrefix("/api/admin/events/")
                val removed = events.removeAll { it.optString("id") == id }
                if (removed) respondJson(ex, 200, JSONObject().put("ok", true))
                else respondJson(ex, 404, JSONObject().put("error", "Not found"))
            }

            method == "GET" && path == "/api/admin/event-sources" -> {
                val arr = JSONArray()
                sources.forEach { arr.put(it) }
                respondJson(ex, 200, JSONObject().put("items", arr))
            }

            method == "POST" && path == "/api/admin/event-sources" -> {
                val req = JSONObject(bodyStr)
                val src = JSONObject(req.toString())
                    .put("id", "src_${sources.size + 1}")
                    .put("createdAt", System.currentTimeMillis())
                sources.add(src)
                respondJson(ex, 201, JSONObject().put("item", src))
            }

            method == "PUT" && path.matches(Regex("^/api/admin/event-sources/[^/]+$")) -> {
                val id = path.removePrefix("/api/admin/event-sources/")
                val target = sources.firstOrNull { it.optString("id") == id }
                if (target == null) {
                    respondJson(ex, 404, JSONObject().put("error", "Not found"))
                    return
                }
                val req = JSONObject(bodyStr)
                target.put("active", req.optBoolean("active", true))
                respondJson(ex, 200, JSONObject().put("item", target))
            }

            method == "DELETE" && path.matches(Regex("^/api/admin/event-sources/[^/]+$")) -> {
                val id = path.removePrefix("/api/admin/event-sources/")
                val removed = sources.removeAll { it.optString("id") == id }
                if (removed) respondJson(ex, 200, JSONObject().put("ok", true))
                else respondJson(ex, 404, JSONObject().put("error", "Not found"))
            }

            method == "GET" && path == "/api/admin/discovery-logs" -> {
                val arr = JSONArray()
                logs.forEach { arr.put(it) }
                respondJson(ex, 200, JSONObject().put("items", arr))
            }

            else -> respondJson(ex, 404, JSONObject().put("error", "Unknown endpoint"))
        }
    }

    private fun respondJson(ex: HttpExchange, status: Int, obj: JSONObject) {
        val bytes = obj.toString().toByteArray(Charsets.UTF_8)
        ex.responseHeaders.add("Content-Type", "application/json; charset=utf-8")
        ex.sendResponseHeaders(status, bytes.size.toLong())
        ex.responseBody.use { it.write(bytes) }
    }

    @Test
    fun adminApiAndSessionStore_enforceHttpsAuthIsolationAndFullModerationLifecycle() = runBlocking {
        // 1. Non-HTTPS external URLs MUST be rejected cleanly
        assertNull(DhammaAdminApi.validateServerBaseUrl("http://evil-external-site.com"))
        assertNotNull(DhammaAdminApi.validateServerBaseUrl("https://dhamma-audio-pro.ai.studio"))
        assertNotNull(DhammaAdminApi.validateServerBaseUrl(baseUrl))

        // 2. Unauthenticated requests fail closed with Unauthorized
        val unauthEvents = DhammaAdminApi.fetchAdminEvents(baseUrl, "forged-token")
        assertTrue(unauthEvents is AdminApiResult.Unauthorized)

        val badLogin = DhammaAdminApi.login(baseUrl, expectedAdminEmail, "wrong-password")
        assertTrue(badLogin is AdminApiResult.Unauthorized)

        // 3. Valid Login issues token and session verifies cleanly
        val loginRes = DhammaAdminApi.login(baseUrl, expectedAdminEmail, expectedAdminPass)
        assertTrue(loginRes is AdminApiResult.Success)
        val (token, session) = (loginRes as AdminApiResult.Success).data
        assertEquals("ADMIN", session.role)

        val verifyRes = DhammaAdminApi.verifySession(baseUrl, token)
        assertTrue(verifyRes is AdminApiResult.Success)

        // 4. Add a YouTube source, trigger discovery -> event lands in PENDING, INVISIBLE to public /api/events
        val addSrc = DhammaAdminApi.createSource(
            baseUrl = baseUrl,
            token = token,
            name = "Sitagu Channel",
            platform = EventSourcePlatform.YOUTUBE,
            channelOrPageId = "UC12345",
            feedOrPageUrl = "https://www.youtube.com/feeds/videos.xml?channel_id=UC12345",
            keywordsFilter = "တရား,live"
        )
        assertTrue(addSrc is AdminApiResult.Success)
        val srcId = (addSrc as AdminApiResult.Success).data.id

        val discRes = DhammaAdminApi.triggerDiscovery(baseUrl, token)
        assertTrue(discRes is AdminApiResult.Success)
        assertEquals(1, (discRes as AdminApiResult.Success).data.insertedTotal)

        // Public feed MUST NOT return PENDING events
        val publicBeforeVerify = DhammaEventsApi.fetchVerifiedEventsResult(baseUrl).getOrThrow()
        assertTrue(publicBeforeVerify.isEmpty())

        val adminPending = (DhammaAdminApi.fetchAdminEvents(baseUrl, token, EventVerificationStatus.PENDING)
            as AdminApiResult.Success).data
        assertEquals(1, adminPending.size)
        val evtId = adminPending.first().id

        // 5. Approve (VERIFIED) -> immediately visible to public users
        val approveRes = DhammaAdminApi.verifyEvent(baseUrl, token, evtId, EventVerificationStatus.VERIFIED, "OK")
        assertTrue(approveRes is AdminApiResult.Success)
        val publicAfterVerify = DhammaEventsApi.fetchVerifiedEventsResult(baseUrl).getOrThrow()
        assertEquals(1, publicAfterVerify.size)

        // 5b. Reject (REJECTED) -> disappears from public users immediately
        val rejectRes = DhammaAdminApi.verifyEvent(baseUrl, token, evtId, EventVerificationStatus.REJECTED, "Needs check")
        assertTrue(rejectRes is AdminApiResult.Success)
        assertTrue(DhammaEventsApi.fetchVerifiedEventsResult(baseUrl).getOrThrow().isEmpty())

        // 6. Edit event + Postpone + Hide -> disappears from public users
        val updateRes = DhammaAdminApi.updateEvent(
            baseUrl,
            token,
            AdminEventDraft(
                id = evtId,
                title = "သီတဂူ တိုက်ရိုက် Live (ရွှေ့ဆိုင်း)",
                sayadawName = "သီတဂူဆရာတော်",
                location = "မန္တလေး",
                lifecycleStatus = EventLifecycleStatus.POSTPONED,
                verificationStatus = EventVerificationStatus.HIDDEN,
                pinned = true
            )
        )
        assertTrue(updateRes is AdminApiResult.Success)
        val publicAfterHide = DhammaEventsApi.fetchVerifiedEventsResult(baseUrl).getOrThrow()
        assertTrue(publicAfterHide.isEmpty())

        // 7. Toggle Source & Read Discovery Logs
        val toggleOff = DhammaAdminApi.toggleSourceActive(baseUrl, token, srcId, false)
        assertTrue(toggleOff is AdminApiResult.Success)
        assertFalse((toggleOff as AdminApiResult.Success).data.active)

        val logsRes = DhammaAdminApi.fetchDiscoveryLogs(baseUrl, token)
        assertTrue(logsRes is AdminApiResult.Success)
        assertEquals(1, (logsRes as AdminApiResult.Success).data.size)

        // 8. Delete event & delete source
        assertTrue(DhammaAdminApi.deleteEvent(baseUrl, token, evtId) is AdminApiResult.Success)
        assertTrue(DhammaAdminApi.deleteSource(baseUrl, token, srcId) is AdminApiResult.Success)

        // 9. Logout revokes token so subsequent calls fail with Unauthorized
        assertTrue(DhammaAdminApi.logout(baseUrl, token) is AdminApiResult.Success)
        assertTrue(DhammaAdminApi.verifySession(baseUrl, token) is AdminApiResult.Unauthorized)
    }

    @Test
    fun adminSessionStore_enforcesExpirationAndNeverPersistsPasswords() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = AdminSessionStore(context)
        val exp = System.currentTimeMillis() + 60_000L
        store.saveSession(
            token = "tok_ephemeral_test_123",
            session = AdminSession(
                email = "admin@dhamma-test.invalid",
                role = "ADMIN",
                expiresAtEpochMs = exp,
                serverBaseUrl = "https://dhamma-audio-pro.ai.studio"
            )
        )
        assertEquals("tok_ephemeral_test_123", store.getToken())
        assertEquals("admin@dhamma-test.invalid", store.getSavedSessionMetadata()?.email)

        // Check SharedPreferences XML directly — no plaintext password key exists
        val prefs = context.getSharedPreferences("dhamma_admin_session_store", Context.MODE_PRIVATE)
        assertFalse(prefs.contains("password"))
        assertFalse(prefs.contains("admin_password"))

        // Expired token metadata must reject & clear automatically
        store.saveSession(
            token = "tok_expired_999",
            session = AdminSession(
                email = "admin@dhamma-test.invalid",
                role = "ADMIN",
                expiresAtEpochMs = System.currentTimeMillis() - 5_000L,
                serverBaseUrl = "https://dhamma-audio-pro.ai.studio"
            )
        )
        assertNull(store.getSavedSessionMetadata())

        store.clearSession(keepServerUrl = true)
        assertNull(store.getToken())
        assertNull(store.getSavedSessionMetadata())
    }
}
