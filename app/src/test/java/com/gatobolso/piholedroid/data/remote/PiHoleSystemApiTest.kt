package com.gatobolso.piholedroid.data.remote

import com.gatobolso.piholedroid.data.remote.dto.ConfigPatchRequestDto
import com.gatobolso.piholedroid.data.remote.dto.DhcpConfigPatchDto
import com.gatobolso.piholedroid.data.remote.dto.DnsConfigPatchDto
import com.gatobolso.piholedroid.data.remote.dto.MiscConfigPatchDto
import com.gatobolso.piholedroid.data.remote.dto.PiHoleConfigPatchDto
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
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
                      "netmask": "255.255.255.0",
                      "leaseTime": "1d",
                      "ipv6": true,
                      "rapidCommit": true,
                      "multiDNS": true,
                      "ignoreUnknownClients": false,
                      "hosts": ["3c:64:cf:09:a0:70,192.168.0.5,tplink-salon,infinite"]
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
        assertEquals("255.255.255.0", cfg.dhcp?.netmask)
        assertEquals(true, cfg.dhcp?.ipv6)
        assertEquals(true, cfg.dhcp?.rapidCommit)
        assertEquals(true, cfg.dhcp?.multiDNS)
        assertEquals(false, cfg.dhcp?.ignoreUnknownClients)
        assertEquals(listOf("3c:64:cf:09:a0:70,192.168.0.5,tplink-salon,infinite"), cfg.dhcp?.hosts)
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
                    dhcp = DhcpConfigPatchDto(
                        netmask = "255.255.255.0",
                        ipv6 = false,
                        rapidCommit = true,
                        multiDNS = false,
                        ignoreUnknownClients = true,
                        hosts = listOf("00:20:e0:3b:13:af,192.168.0.123,laptop")
                    ),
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
        assertTrue(body.contains("\"netmask\":\"255.255.255.0\""))
        assertTrue(body.contains("\"ipv6\":false"))
        assertTrue(body.contains("\"rapidCommit\":true"))
        assertTrue(body.contains("\"multiDNS\":false"))
        assertTrue(body.contains("\"ignoreUnknownClients\":true"))
        assertTrue(body.contains("\"hosts\":[\"00:20:e0:3b:13:af,192.168.0.123,laptop\"]"))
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

    @Test
    fun `parses network interfaces and search lists responses`() = runTest {
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """
                {
                  "interfaces": [
                    {
                      "name": "eth0",
                      "type": "ether",
                      "state": "up",
                      "carrier": true,
                      "speed": 1000,
                      "address": "dc:a6:32:11:22:33",
                      "flags": ["UP", "BROADCAST", "RUNNING"],
                      "addresses": [
                        {"address": "192.168.1.2", "prefixlen": 24, "family": "inet"}
                      ],
                      "stats": {
                        "rx_bytes": {"value": 1048576},
                        "tx_bytes": 524288
                      }
                    }
                  ]
                }
                """.trimIndent()
            )
        )
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """
                {
                  "search": {
                    "domains": [
                      {
                        "id": 4,
                        "domain": "ads.example.com",
                        "type": "deny",
                        "kind": "exact",
                        "enabled": true
                      }
                    ],
                    "gravity": [
                      {
                        "list_id": 2,
                        "domain": "ads.example.com",
                        "address": "https://raw.githubusercontent.com/StevenBlack/hosts/master/hosts"
                      }
                    ]
                  }
                }
                """.trimIndent()
            )
        )

        val ifacesResp = api.getNetworkInterfaces("s", detailed = true)
        assertTrue(ifacesResp.isSuccessful)
        val iface = ifacesResp.body()!!.interfaces.single()
        assertEquals("eth0", iface.name)
        assertEquals("up", iface.state)
        assertEquals(1000L, iface.speed)

        val searchResp = api.searchLists("s", domain = "ads.example.com", maxResults = 50, partial = true)
        assertTrue(searchResp.isSuccessful)
        val payload = searchResp.body()!!.search!!
        assertEquals("ads.example.com", payload.domains.single().domain)
        assertEquals(1, payload.gravity.size)

        val ifaceReq = server.takeRequest()
        assertEquals("/api/network/interfaces?detailed=true", ifaceReq.path)
        val searchReq = server.takeRequest()
        assertEquals("/api/search/ads.example.com?N=50&partial=true", searchReq.path)
    }

    @Test
    fun `parses host ftl metrics and network gateway for system settings`() = runTest {
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """
                {
                  "host": {
                    "uname": {
                      "sysname": "Linux",
                      "nodename": "pihole1",
                      "release": "6.12.57+deb13-amd64",
                      "version": "#1 SMP PREEMPT_DYNAMIC",
                      "machine": "x86_64"
                    }
                  }
                }
                """.trimIndent()
            )
        )
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """{"ftl":{"pid":685,"uptime":259200.5,"%cpu":2.8,"%mem":2.1}}"""
            )
        )
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """
                {
                  "metrics": {
                    "dns": {
                      "cache": {
                        "size": 10000,
                        "inserted": 36007,
                        "evicted": 0,
                        "expired": 1395,
                        "immortal": 27,
                        "content": [{"type": 1, "name": "A", "count": {"valid": 1400, "stale": 120}}]
                      },
                      "replies": {
                        "local": 58732,
                        "forwarded": 9834,
                        "optimized": 3323,
                        "unanswered": 5,
                        "auth": 0,
                        "sum": 71894
                      }
                    },
                    "dhcp": {
                      "discover": 2,
                      "ack": 2,
                      "leases": {"allocated_4": 1, "pruned_4": 0, "allocated_6": 0, "pruned_6": 0}
                    }
                  }
                }
                """.trimIndent()
            )
        )
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """{"gateway":[{"family":"inet","interface":"enp5s0","address":"192.168.0.1","local":["192.168.0.20"]}]}"""
            )
        )

        val host = api.getHostInfo("s").body()!!.host!!
        val ftl = api.getFtlInfo("s").body()!!.ftl!!
        val metrics = api.getInfoMetrics("s").body()!!.metrics!!
        val gw = api.getNetworkGateway("s").body()!!.gateway.single()

        assertEquals("pihole1", host.uname?.nodename)
        assertEquals(685, ftl.pid)
        assertEquals(10000L, metrics.dns?.cache?.size)
        assertEquals(1400L, metrics.dns?.cache?.content?.single()?.count?.valid)
        assertEquals(58732L, metrics.dns?.replies?.local)
        assertEquals(2L, metrics.dhcp?.discover)
        assertEquals("enp5s0", gw.iface)
        assertEquals("192.168.0.20", gw.local.single())
    }

    @Test
    fun `parses and patches extended dns settings for basic and expert modes`() = runTest {
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """
                {
                  "config": {
                    "dns": {
                      "upstreams": ["127.0.0.1#5335"],
                      "dnssec": false,
                      "listeningMode": "LOCAL",
                      "interface": "enp5s0",
                      "domain": {"name": "lan", "local": true},
                      "expandHosts": false,
                      "domainNeeded": false,
                      "bogusPriv": true
                    }
                  }
                }
                """.trimIndent()
            )
        )
        server.enqueue(MockResponse().setResponseCode(200).setBody("""{"config":{}}"""))

        val dns = api.getConfig("s").body()!!.config!!.dns!!
        assertEquals(listOf("127.0.0.1#5335"), dns.upstreams)
        assertEquals("LOCAL", dns.listeningMode)
        assertEquals("enp5s0", dns.iface)
        assertEquals("lan", (dns.domain as JsonObject)["name"]?.jsonPrimitive?.content)
        assertEquals(true, dns.bogusPriv)

        val patchResp = api.patchConfig(
            sid = "s",
            request = ConfigPatchRequestDto(
                config = PiHoleConfigPatchDto(
                    dns = DnsConfigPatchDto(
                        upstreams = listOf("1.1.1.1", "127.0.0.1#5335"),
                        listeningMode = "ALL",
                        domain = buildJsonObject {
                            put("name", "home.arpa")
                            put("local", true)
                        },
                        expandHosts = true,
                        domainNeeded = true,
                        bogusPriv = false,
                        dnssec = true
                    )
                )
            ),
            csrf = "csrf-tok"
        )
        assertTrue(patchResp.isSuccessful)
        server.takeRequest()
        val patchBody = server.takeRequest().body.readUtf8()
        assertTrue(patchBody.contains("\"listeningMode\":\"ALL\""))
        assertTrue(patchBody.contains("\"name\":\"home.arpa\""))
        assertTrue(patchBody.contains("\"expandHosts\":true"))
        assertTrue(patchBody.contains("\"domainNeeded\":true"))
        assertTrue(patchBody.contains("\"bogusPriv\":false"))
        assertTrue(patchBody.contains("\"dnssec\":true"))
    }
}
