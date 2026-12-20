package com.gatobolso.piholedroid.data.remote

import com.gatobolso.piholedroid.data.remote.dto.ConfigPatchRequestDto
import com.gatobolso.piholedroid.data.remote.dto.DnsConfigPatchDto
import com.gatobolso.piholedroid.data.remote.dto.MiscConfigPatchDto
import com.gatobolso.piholedroid.data.remote.dto.PiHoleConfigPatchDto
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class PiHoleSystemApiTest {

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
    fun `parses config dhcp leases network devices and diagnosis messages`() = runTest {
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """
                {
                  "config": {
                    "dns": {
                      "upstreams": ["1.1.1.1", "9.9.9.9"],
                      "dnssec": true,
                      "queryLogging": true,
                      "hosts": ["192.168.1.10 nas.lan"],
                      "cnameRecords": ["plex.lan,nas.lan,300"]
                    },
                    "dhcp": {
                      "active": true,
                      "start": "192.168.1.100",
                      "end": "192.168.1.200",
                      "router": "192.168.1.1",
                      "leaseTime": "24h"
                    },
                    "webserver": {"api": {"app_sudo": true}},
                    "misc": {"privacylevel": 0}
                  }
                }
                """.trimIndent()
            )
        )
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """{"leases":[{"expires":0,"name":"nas","ip":"192.168.1.10","hwaddr":"aa:bb:cc:dd:ee:ff"}]}"""
            )
        )
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """{"devices":[{"id":3,"hwaddr":"aa:bb:cc:dd:ee:ff","macVendor":"Synology","ips":[{"ip":"192.168.1.10","name":"nas.lan"}]}]}"""
            )
        )
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """{"messages":[{"id":7,"timestamp":1742782000,"type":"RATE_LIMIT","plain":"Client rate-limited"}]}"""
            )
        )

        val cfg = api.getConfig("s").body()!!.config!!
        val leases = api.getDhcpLeases("s").body()!!.leases
        val devices = api.getNetworkDevices("s").body()!!.devices
        val msgs = api.getInfoMessages("s").body()!!.messages

        assertEquals(listOf("1.1.1.1", "9.9.9.9"), cfg.dns?.upstreams)
        assertEquals(true, cfg.dns?.dnssec)
        assertEquals(true, cfg.webserver?.api?.appSudo)
        assertEquals("192.168.1.10 nas.lan", cfg.dns?.hosts?.first())
        assertEquals("nas", leases.first().name)
        assertEquals("Synology", devices.first().macVendor)
        assertEquals("RATE_LIMIT", msgs.first().type)
    }

    @Test
    fun `patchConfig serializes explicit false and zero values`() = runTest {
        server.enqueue(MockResponse().setResponseCode(200).setBody("""{"config":{}}"""))

        val resp = api.patchConfig(
            sid = "s",
            request = ConfigPatchRequestDto(
                config = PiHoleConfigPatchDto(
                    dns = DnsConfigPatchDto(dnssec = false),
                    misc = MiscConfigPatchDto(privacyLevel = 0)
                )
            ),
            csrf = "csrf-tok"
        )
        assertTrue(resp.isSuccessful)

        val recorded = server.takeRequest()
        assertEquals("PATCH", recorded.method)
        assertEquals("/api/config", recorded.path)
        assertEquals("csrf-tok", recorded.getHeader("X-FTL-CSRF"))
        val body = recorded.body.readUtf8()
        assertTrue(body.contains("\"dnssec\":false"))
        assertTrue(body.contains("\"privacylevel\":0"))
    }

    @Test
    fun `local dns hosts cname gravity and teleporter endpoints work`() = runTest {
        server.enqueue(MockResponse().setResponseCode(201))
        server.enqueue(MockResponse().setResponseCode(204))
        server.enqueue(MockResponse().setResponseCode(200).setBody(" [i] Neutrino emissions detected..."))
        server.enqueue(MockResponse().setResponseCode(200).setBody("PKZIPDATA"))
        server.enqueue(MockResponse().setResponseCode(200).setBody("""{"files":["pihole.toml"]}"""))

        val hostPut = api.addLocalDnsHost("s", "192.168.1.10 nas.lan", "c")
        val cnameDel = api.deleteCnameRecord("s", "plex.lan,nas.lan", "c")
        val gravity = api.runGravity("s", "c")
        val exportZip = api.exportTeleporter("s")
        val importResp = api.importTeleporter(
            sid = "s",
            file = MultipartBody.Part.createFormData(
                "file",
                "backup.zip",
                byteArrayOf(1, 2, 3).toRequestBody("application/zip".toMediaType())
            ),
            csrf = "c"
        )

        assertTrue(hostPut.isSuccessful)
        assertTrue(cnameDel.isSuccessful)
        assertEquals(" [i] Neutrino emissions detected...", gravity.body()!!.string())
        assertEquals("PKZIPDATA", exportZip.body()!!.string())
        assertTrue(importResp.isSuccessful)

        val req1 = server.takeRequest()
        assertEquals("PUT", req1.method)
        assertEquals("192.168.1.10 nas.lan", req1.requestUrl!!.pathSegments.last())

        val req2 = server.takeRequest()
        assertEquals("DELETE", req2.method)
        assertEquals("plex.lan,nas.lan", req2.requestUrl!!.pathSegments.last())
    }
}
