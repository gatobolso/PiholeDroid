package com.gatobolso.piholedroid.data.remote

import com.gatobolso.piholedroid.data.remote.dto.BlockingRequestDto
import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class PiHoleDashboardApiTest {

    private lateinit var server: MockWebServer
    private lateinit var factory: PiHoleHttpClientFactory
    private lateinit var api: PiHoleV6Api

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        factory = PiHoleHttpClientFactory()
        api = factory.getApi(server.url("/").toString().trimEnd('/'), allowSelfSignedCerts = false)
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun `setBlockingStatus sends timer when pausing and parses response`() = runTest {
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody("""{"blocking":"disabled","timer":300,"took":0.01}""")
        )

        val response = api.setBlockingStatus(
            sid = "sid-xyz",
            request = BlockingRequestDto(blocking = false, timer = 300)
        )

        assertTrue(response.isSuccessful)
        assertEquals("disabled", response.body()?.blocking)
        assertEquals(300.0, response.body()?.timer ?: -1.0, 0.01)

        val recorded = server.takeRequest()
        assertEquals("POST", recorded.method)
        assertEquals("/api/dns/blocking", recorded.path)
        assertEquals("sid-xyz", recorded.getHeader("X-FTL-SID"))
        val body = recorded.body.readUtf8()
        assertTrue(body.contains("\"blocking\":false"))
        assertTrue(body.contains("\"timer\":300"))
    }

    @Test
    fun `setBlockingStatus omits timer when enabling`() = runTest {
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody("""{"blocking":"enabled","timer":null,"took":0.005}""")
        )

        val response = api.setBlockingStatus(
            sid = "sid-xyz",
            request = BlockingRequestDto(blocking = true, timer = null)
        )

        assertTrue(response.isSuccessful)
        assertEquals("enabled", response.body()?.blocking)
        assertNull(response.body()?.timer)

        val recorded = server.takeRequest()
        val body = recorded.body.readUtf8()
        assertTrue(body.contains("\"blocking\":true"))
        assertFalse(body.contains("timer"))
    }

    @Test
    fun `parses summary history top domains clients and upstreams`() = runTest {
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """
                {
                  "queries": {
                    "total": 7685,
                    "blocked": 1122,
                    "percent_blocked": 14.6,
                    "unique_domains": 1226,
                    "forwarded": 2232,
                    "cached": 4291,
                    "frequency": 0.15,
                    "types": {"A": 2439, "AAAA": 2849},
                    "status": {"GRAVITY": 1067, "CACHE": 4291},
                    "replies": {"IP": 2778, "CNAME": 2239}
                  },
                  "clients": {"active": 3, "total": 5},
                  "gravity": {"domains_being_blocked": 134553, "last_update": 1742782275}
                }
                """.trimIndent()
            )
        )
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """{"history":[{"timestamp":1742781000,"total":120,"cached":60,"blocked":20,"forwarded":40}]}"""
            )
        )
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """{"domains":[{"domain":"ads.example.com","count":99}],"total_queries":7685,"blocked_queries":1122}"""
            )
        )
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """{"clients":[{"ip":"192.168.1.50","name":"laptop.lan","count":450}]}"""
            )
        )
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """{"upstreams":[{"ip":"1.1.1.1","name":"cloudflare","port":53,"count":2000,"statistics":{"response":0.015,"variance":0.002}}],"forwarded_queries":2000,"total_queries":7685}"""
            )
        )

        val summary = api.getStatsSummary("s").body()!!
        val history = api.getHistory("s").body()!!
        val topDomains = api.getTopDomains("s", blocked = true, count = 10).body()!!
        val topClients = api.getTopClients("s", blocked = false, count = 10).body()!!
        val upstreams = api.getUpstreams("s").body()!!

        assertEquals(7685L, summary.queries?.total)
        assertEquals(2439L, summary.queries?.types?.get("A"))
        assertEquals(1, history.history.size)
        assertEquals("ads.example.com", topDomains.domains.first().domain)
        assertEquals("laptop.lan", topClients.clients.first().name)
        assertEquals(0.015, upstreams.upstreams.first().statistics?.response ?: 0.0, 0.0001)
    }

    @Test
    fun `getSystemInfo parses cpu load raw and memory percent used`() = runTest {
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """
                {
                  "system": {
                    "uptime": 84210,
                    "memory": {
                      "ram": {
                        "total": 4096000000,
                        "used": 528384000,
                        "%used": 12.9
                      }
                    },
                    "cpu": {
                      "nprocs": 4,
                      "load": {
                        "raw": [0.12, 0.08, 0.05]
                      }
                    }
                  }
                }
                """.trimIndent()
            )
        )

        val resp = api.getSystemInfo("sid-sys")
        assertTrue(resp.isSuccessful)
        val sys = resp.body()?.system!!
        assertEquals(listOf(0.12, 0.08, 0.05), sys.cpu?.load?.raw)
        assertEquals(12.9, sys.memory?.ram?.percentUsed ?: -1.0, 0.01)

        val req = server.takeRequest()
        assertEquals("/api/info/system", req.path)
        assertEquals("sid-sys", req.getHeader("X-FTL-SID"))
    }
}
