package com.gatobolso.piholedroid.data.remote

import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class PiHoleSessionManagerTest {

    private lateinit var server: MockWebServer
    private lateinit var clientFactory: PiHoleHttpClientFactory
    private lateinit var sessionManager: PiHoleSessionManager

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        clientFactory = PiHoleHttpClientFactory()
        sessionManager = PiHoleSessionManager(clientFactory)
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    private fun baseUrl(): String = server.url("/").toString().trimEnd('/')

    @Test
    fun `authenticates with password and returns sid`() = runTest {
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody(
                    """
                    {
                      "session": {
                        "valid": true,
                        "totp": false,
                        "sid": "abc123==",
                        "csrf": "csrf456==",
                        "validity": 1800,
                        "message": "password correct"
                      },
                      "took": 0.01
                    }
                    """.trimIndent()
                )
        )

        val outcome = sessionManager.ensureSession(
            lockKey = "inst-1",
            baseUrl = baseUrl(),
            allowSelfSignedCerts = false,
            password = "secret",
            existingSid = null,
            existingCsrf = null,
            existingExpiresAtEpochMs = null
        )

        assertTrue(outcome is SessionOutcome.Ready)
        val ready = outcome as SessionOutcome.Ready
        assertEquals("abc123==", ready.sid)
        assertEquals("csrf456==", ready.csrf)
        assertEquals(1800, ready.validitySeconds)
        assertTrue(ready.requiresPassword)

        val recorded = server.takeRequest()
        assertEquals("POST", recorded.method)
        assertEquals("/api/auth", recorded.path)
    }

    @Test
    fun `supports passwordless pihole instance`() = runTest {
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody(
                    """
                    {
                      "session": {
                        "valid": true,
                        "totp": false,
                        "sid": null,
                        "validity": -1,
                        "message": "no password set"
                      }
                    }
                    """.trimIndent()
                )
        )

        val outcome = sessionManager.ensureSession(
            lockKey = "inst-2",
            baseUrl = baseUrl(),
            allowSelfSignedCerts = false,
            password = "",
            existingSid = null,
            existingCsrf = null,
            existingExpiresAtEpochMs = null
        )

        assertTrue(outcome is SessionOutcome.Ready)
        val ready = outcome as SessionOutcome.Ready
        assertNull(ready.sid)
        assertEquals(false, ready.requiresPassword)
    }

    @Test
    fun `detects totp required on 401 response`() = runTest {
        server.enqueue(
            MockResponse()
                .setResponseCode(401)
                .setBody(
                    """
                    {
                      "session": {
                        "valid": false,
                        "totp": true,
                        "sid": null,
                        "validity": -1,
                        "message": "2FA token required"
                      }
                    }
                    """.trimIndent()
                )
        )

        val outcome = sessionManager.ensureSession(
            lockKey = "inst-3",
            baseUrl = baseUrl(),
            allowSelfSignedCerts = false,
            password = "secret",
            existingSid = null,
            existingCsrf = null,
            existingExpiresAtEpochMs = null
        )

        assertTrue(outcome is SessionOutcome.TotpRequired)
    }

    @Test
    fun `retries once with fresh sid when server returns 401`() = runTest {
        // 1. Validate existing SID via GET /api/auth
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody("""{"session":{"valid":true,"sid":"old-sid","validity":300}}""")
        )
        // 2. Actual call returns 401 (expired on server)
        server.enqueue(MockResponse().setResponseCode(401))
        // 3. Re-auth via POST /api/auth
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody("""{"session":{"valid":true,"sid":"new-sid","csrf":"c2","validity":1800}}""")
        )
        // 4. Retried call succeeds
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody("""{"blocking":"enabled","timer":null}""")
        )

        var latestSid: String? = null
        val result = sessionManager.executeAuthenticated(
            lockKey = "inst-4",
            baseUrl = baseUrl(),
            allowSelfSignedCerts = false,
            password = "secret",
            existingSid = "old-sid",
            existingCsrf = "c1",
            existingExpiresAtEpochMs = System.currentTimeMillis() + 60_000L,
            onSessionUpdated = { sid, _, _ -> latestSid = sid }
        ) { api, sid ->
            api.getBlockingStatus(sid)
        }

        assertTrue(result.isSuccess)
        assertEquals("enabled", result.getOrThrow().blocking)
        assertEquals("new-sid", latestSid)
    }
}
