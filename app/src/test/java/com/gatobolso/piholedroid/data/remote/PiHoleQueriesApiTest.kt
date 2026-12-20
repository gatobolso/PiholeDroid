package com.gatobolso.piholedroid.data.remote

import com.gatobolso.piholedroid.data.remote.dto.DomainBatchDeleteItemDto
import com.gatobolso.piholedroid.data.remote.dto.DomainWriteRequestDto
import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class PiHoleQueriesApiTest {

    private lateinit var server: MockWebServer
    private lateinit var api: PiHoleV6Api

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        api = PiHoleHttpClientFactory().getApi(
            baseUrl = server.url("/").toString().trimEnd('/'),
            allowSelfSignedCerts = false
        )
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun `getQueries forwards query filters and parses entries and cursor`() = runTest {
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody(
                    """
                    {
                      "queries": [
                        {
                          "id": 42,
                          "time": 1742782000.5,
                          "type": "A",
                          "domain": "ads.example.com",
                          "cname": null,
                          "status": "GRAVITY",
                          "client": {"ip": "192.168.1.33", "name": "pixel.lan"},
                          "dnssec": "INSECURE",
                          "reply": {"type": "IP", "time": 0.4},
                          "list_id": 1,
                          "upstream": null,
                          "ede": {"code": 15, "text": "Blocked"}
                        }
                      ],
                      "cursor": 41,
                      "recordsTotal": 1200,
                      "recordsFiltered": 12,
                      "took": 0.004
                    }
                    """.trimIndent()
                )
        )

        val response = api.getQueries(
            sid = "sid-123",
            length = 50,
            cursor = 100L,
            domain = "*example*",
            clientIp = "192.168.1.33",
            type = "A",
            status = "GRAVITY",
            upstream = "blocklist",
            disk = true
        )

        assertTrue(response.isSuccessful)
        val body = response.body()!!
        assertEquals(41L, body.cursor)
        assertEquals(1200L, body.recordsTotal)
        assertEquals(12L, body.recordsFiltered)
        assertEquals(1, body.queries.size)
        val entry = body.queries.first()
        assertEquals(42L, entry.id)
        assertEquals("ads.example.com", entry.domain)
        assertEquals("pixel.lan", entry.client?.name)
        assertEquals(15, entry.ede?.code)

        val recorded = server.takeRequest()
        assertEquals("GET", recorded.method)
        assertEquals("sid-123", recorded.getHeader("X-FTL-SID"))
        val url = recorded.requestUrl!!
        assertEquals("/api/queries", url.encodedPath)
        assertEquals("50", url.queryParameter("length"))
        assertEquals("100", url.queryParameter("cursor"))
        assertEquals("*example*", url.queryParameter("domain"))
        assertEquals("192.168.1.33", url.queryParameter("client_ip"))
        assertEquals("A", url.queryParameter("type"))
        assertEquals("GRAVITY", url.queryParameter("status"))
        assertEquals("blocklist", url.queryParameter("upstream"))
        assertEquals("true", url.queryParameter("disk"))
    }

    @Test
    fun `addDomains and batchDeleteDomains send expected endpoints and payloads`() = runTest {
        server.enqueue(MockResponse().setResponseCode(201).setBody("""{"processed":{"success":[{"item":"tracker.com"}]}}"""))
        server.enqueue(MockResponse().setResponseCode(204))

        val addResp = api.addDomains(
            sid = "sid-abc",
            type = "deny",
            kind = "exact",
            request = DomainWriteRequestDto(
                domain = listOf("tracker.com"),
                comment = "Bloqueado desde app",
                groups = listOf(0),
                enabled = true
            )
        )
        assertTrue(addResp.isSuccessful)

        val delResp = api.batchDeleteDomains(
            sid = "sid-abc",
            items = listOf(DomainBatchDeleteItemDto(item = "tracker.com", type = "deny", kind = "exact"))
        )
        assertTrue(delResp.isSuccessful)

        val addReq = server.takeRequest()
        assertEquals("POST", addReq.method)
        assertEquals("/api/domains/deny/exact", addReq.path)
        assertTrue(addReq.body.readUtf8().contains("tracker.com"))

        val delReq = server.takeRequest()
        assertEquals("POST", delReq.method)
        assertEquals("/api/domains:batchDelete", delReq.path)
        assertTrue(delReq.body.readUtf8().contains("\"item\":\"tracker.com\""))
    }

    @Test
    fun `getLogs passes nextID and parses lines and pid`() = runTest {
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody(
                    """
                    {
                      "log": [
                        {"timestamp": 1742782010, "message": "query[A] example.com from 192.168.1.10", "prio": "INFO"}
                      ],
                      "nextID": 88,
                      "pid": 1412,
                      "file": "/var/log/pihole/pihole.log"
                    }
                    """.trimIndent()
                )
        )

        val resp = api.getLogs(sid = "sid-log", source = "dnsmasq", nextId = 87)
        assertTrue(resp.isSuccessful)
        val body = resp.body()!!
        assertEquals(88, body.nextID)
        assertEquals(1412, body.pid)
        assertEquals(1, body.log.size)
        assertEquals("INFO", body.log.first().prio)

        val req = server.takeRequest()
        assertEquals("/api/logs/dnsmasq?nextID=87", req.path)
    }
}
