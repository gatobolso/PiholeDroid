package com.gatobolso.piholedroid.data.remote

import com.gatobolso.piholedroid.data.remote.dto.ClientCreateRequestDto
import com.gatobolso.piholedroid.data.remote.dto.DomainUpdateRequestDto
import com.gatobolso.piholedroid.data.remote.dto.GroupWriteRequestDto
import com.gatobolso.piholedroid.data.remote.dto.ListBatchDeleteItemDto
import com.gatobolso.piholedroid.data.remote.dto.ListCreateRequestDto
import com.gatobolso.piholedroid.data.remote.dto.ListUpdateRequestDto
import com.gatobolso.piholedroid.data.remote.dto.SimpleBatchDeleteItemDto
import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class PiHoleListsApiTest {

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
    fun `parses domains lists groups clients and suggestions`() = runTest {
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """{"domains":[{"id":1,"domain":"ads.test","type":"deny","kind":"exact","enabled":true,"groups":[0]}]}"""
            )
        )
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """{"lists":[{"id":41,"address":"https://example.com/hosts","type":"block","enabled":true,"groups":[0],"number":12000,"status":1}]}"""
            )
        )
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """{"groups":[{"id":0,"name":"Default","enabled":true},{"id":2,"name":"Kids","enabled":true}]}"""
            )
        )
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """{"clients":[{"id":5,"client":"192.168.1.50","name":"laptop.lan","groups":[0,2]}]}"""
            )
        )
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """{"clients":[{"hwaddr":"aa:bb:cc:dd:ee:ff","macVendor":"Apple","lastQuery":1742782000,"addresses":["192.168.1.77"],"names":["iphone.lan"]}]}"""
            )
        )

        val domains = api.getDomains("s").body()!!
        val lists = api.getLists("s").body()!!
        val groups = api.getGroups("s").body()!!
        val clients = api.getClients("s").body()!!
        val suggestions = api.getClientSuggestions("s").body()!!

        assertEquals("ads.test", domains.domains.first().domain)
        assertEquals(12000L, lists.lists.first().number)
        assertEquals("Kids", groups.groups[1].name)
        assertEquals("laptop.lan", clients.clients.first().name)
        assertEquals("Apple", suggestions.clients.first().macVendor)
    }

    @Test
    fun `update and batchDelete serialize required fields and handle 204`() = runTest {
        server.enqueue(MockResponse().setResponseCode(200).setBody("""{"domains":[]}"""))
        server.enqueue(MockResponse().setResponseCode(201).setBody("""{"lists":[]}"""))
        server.enqueue(MockResponse().setResponseCode(200).setBody("""{"lists":[]}"""))
        server.enqueue(MockResponse().setResponseCode(204))
        server.enqueue(MockResponse().setResponseCode(201).setBody("""{"groups":[]}"""))
        server.enqueue(MockResponse().setResponseCode(204))
        server.enqueue(MockResponse().setResponseCode(201).setBody("""{"clients":[]}"""))
        server.enqueue(MockResponse().setResponseCode(204))

        api.updateDomain(
            sid = "s",
            type = "deny",
            kind = "exact",
            domain = "ads.test",
            request = DomainUpdateRequestDto(
                type = "deny",
                kind = "exact",
                comment = "",
                groups = listOf(0),
                enabled = false
            ),
            csrf = "csrf1"
        )
        api.addList(
            sid = "s",
            type = "block",
            request = ListCreateRequestDto(
                address = "https://example.com/list.txt",
                comment = null,
                groups = listOf(0),
                enabled = true
            ),
            csrf = "csrf1"
        )
        api.updateList(
            sid = "s",
            encodedAddress = "https://example.com/list.txt",
            type = "block",
            request = ListUpdateRequestDto(
                comment = "ok",
                type = "block",
                groups = listOf(0, 1),
                enabled = false
            ),
            csrf = "csrf1"
        )
        val delList = api.batchDeleteLists(
            sid = "s",
            items = listOf(ListBatchDeleteItemDto("https://example.com/list.txt", "block"))
        )
        api.addGroup(
            sid = "s",
            request = GroupWriteRequestDto("Kids", "Filtro infantil", true)
        )
        val delGroup = api.batchDeleteGroups(
            sid = "s",
            items = listOf(SimpleBatchDeleteItemDto("Kids"))
        )
        api.addClient(
            sid = "s",
            request = ClientCreateRequestDto("192.168.1.77", "iPhone", listOf(0))
        )
        val delClient = api.batchDeleteClients(
            sid = "s",
            items = listOf(SimpleBatchDeleteItemDto("192.168.1.77"))
        )

        assertTrue(delList.isSuccessful)
        assertTrue(delGroup.isSuccessful)
        assertTrue(delClient.isSuccessful)

        val r1 = server.takeRequest()
        assertEquals("PUT", r1.method)
        assertEquals("csrf1", r1.getHeader("X-FTL-CSRF"))
        assertTrue(r1.body.readUtf8().contains("\"enabled\":false"))

        val r2 = server.takeRequest()
        assertEquals("/api/lists?type=block", r2.path)

        val r3 = server.takeRequest()
        assertEquals("PUT", r3.method)
        assertEquals("lists", r3.requestUrl!!.pathSegments[1])
        assertEquals("https://example.com/list.txt", r3.requestUrl!!.pathSegments[2])
        assertEquals("block", r3.requestUrl!!.queryParameter("type"))
    }
}
