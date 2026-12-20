package com.gatobolso.piholedroid.data.remote

import com.gatobolso.piholedroid.data.remote.dto.AuthRequestDto
import com.gatobolso.piholedroid.data.remote.dto.AuthResponseDto
import com.gatobolso.piholedroid.data.remote.dto.BlockingRequestDto
import com.gatobolso.piholedroid.data.remote.dto.BlockingResponseDto
import com.gatobolso.piholedroid.data.remote.dto.ClientCreateRequestDto
import com.gatobolso.piholedroid.data.remote.dto.ClientSuggestionsResponseDto
import com.gatobolso.piholedroid.data.remote.dto.ClientUpdateRequestDto
import com.gatobolso.piholedroid.data.remote.dto.ClientsResponseDto
import com.gatobolso.piholedroid.data.remote.dto.ConfigPatchRequestDto
import com.gatobolso.piholedroid.data.remote.dto.ConfigResponseDto
import com.gatobolso.piholedroid.data.remote.dto.DhcpLeasesResponseDto
import com.gatobolso.piholedroid.data.remote.dto.DomainBatchDeleteItemDto
import com.gatobolso.piholedroid.data.remote.dto.DomainUpdateRequestDto
import com.gatobolso.piholedroid.data.remote.dto.DomainWriteRequestDto
import com.gatobolso.piholedroid.data.remote.dto.DomainsResponseDto
import com.gatobolso.piholedroid.data.remote.dto.FtlInfoResponseDto
import com.gatobolso.piholedroid.data.remote.dto.GroupWriteRequestDto
import com.gatobolso.piholedroid.data.remote.dto.GroupsResponseDto
import com.gatobolso.piholedroid.data.remote.dto.HistoryResponseDto
import com.gatobolso.piholedroid.data.remote.dto.HostInfoResponseDto
import com.gatobolso.piholedroid.data.remote.dto.InfoMessagesResponseDto
import com.gatobolso.piholedroid.data.remote.dto.InfoMetricsResponseDto
import com.gatobolso.piholedroid.data.remote.dto.ListBatchDeleteItemDto
import com.gatobolso.piholedroid.data.remote.dto.ListCreateRequestDto
import com.gatobolso.piholedroid.data.remote.dto.ListUpdateRequestDto
import com.gatobolso.piholedroid.data.remote.dto.ListsResponseDto
import com.gatobolso.piholedroid.data.remote.dto.LogTailResponseDto
import com.gatobolso.piholedroid.data.remote.dto.NetworkDevicesResponseDto
import com.gatobolso.piholedroid.data.remote.dto.NetworkGatewayResponseDto
import com.gatobolso.piholedroid.data.remote.dto.NetworkInterfacesResponseDto
import com.gatobolso.piholedroid.data.remote.dto.QueriesResponseDto
import com.gatobolso.piholedroid.data.remote.dto.SearchListsResponseDto
import com.gatobolso.piholedroid.data.remote.dto.SimpleBatchDeleteItemDto
import com.gatobolso.piholedroid.data.remote.dto.StatsSummaryResponseDto
import com.gatobolso.piholedroid.data.remote.dto.SystemInfoResponseDto
import com.gatobolso.piholedroid.data.remote.dto.TopClientsResponseDto
import com.gatobolso.piholedroid.data.remote.dto.TopDomainsResponseDto
import com.gatobolso.piholedroid.data.remote.dto.UpstreamsResponseDto
import com.gatobolso.piholedroid.data.remote.dto.VersionResponseDto
import kotlinx.serialization.json.JsonObject
import okhttp3.MultipartBody
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Multipart
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.Query
import retrofit2.http.Streaming

interface PiHoleV6Api {

    @POST("api/auth")
    suspend fun authenticate(
        @Body request: AuthRequestDto
    ): Response<AuthResponseDto>

    @GET("api/auth")
    suspend fun getAuthStatus(
        @Header("X-FTL-SID") sid: String? = null
    ): Response<AuthResponseDto>

    @DELETE("api/auth")
    suspend fun logout(
        @Header("X-FTL-SID") sid: String
    ): Response<Unit>

    @GET("api/info/version")
    suspend fun getVersion(
        @Header("X-FTL-SID") sid: String? = null
    ): Response<VersionResponseDto>

    @GET("api/info/system")
    suspend fun getSystemInfo(
        @Header("X-FTL-SID") sid: String? = null
    ): Response<SystemInfoResponseDto>

    @GET("api/info/host")
    suspend fun getHostInfo(
        @Header("X-FTL-SID") sid: String? = null
    ): Response<HostInfoResponseDto>

    @GET("api/info/ftl")
    suspend fun getFtlInfo(
        @Header("X-FTL-SID") sid: String? = null
    ): Response<FtlInfoResponseDto>

    @GET("api/info/metrics")
    suspend fun getInfoMetrics(
        @Header("X-FTL-SID") sid: String? = null
    ): Response<InfoMetricsResponseDto>

    @GET("api/dns/blocking")
    suspend fun getBlockingStatus(
        @Header("X-FTL-SID") sid: String? = null
    ): Response<BlockingResponseDto>

    @POST("api/dns/blocking")
    suspend fun setBlockingStatus(
        @Header("X-FTL-SID") sid: String? = null,
        @Body request: BlockingRequestDto
    ): Response<BlockingResponseDto>

    @GET("api/stats/summary")
    suspend fun getStatsSummary(
        @Header("X-FTL-SID") sid: String? = null
    ): Response<StatsSummaryResponseDto>

    @GET("api/history")
    suspend fun getHistory(
        @Header("X-FTL-SID") sid: String? = null
    ): Response<HistoryResponseDto>

    @GET("api/stats/top_domains")
    suspend fun getTopDomains(
        @Header("X-FTL-SID") sid: String? = null,
        @Query("blocked") blocked: Boolean? = null,
        @Query("count") count: Int = 10
    ): Response<TopDomainsResponseDto>

    @GET("api/stats/top_clients")
    suspend fun getTopClients(
        @Header("X-FTL-SID") sid: String? = null,
        @Query("blocked") blocked: Boolean? = null,
        @Query("count") count: Int = 10
    ): Response<TopClientsResponseDto>

    @GET("api/stats/upstreams")
    suspend fun getUpstreams(
        @Header("X-FTL-SID") sid: String? = null
    ): Response<UpstreamsResponseDto>

    @GET("api/queries")
    suspend fun getQueries(
        @Header("X-FTL-SID") sid: String? = null,
        @Query("length") length: Int = 100,
        @Query("cursor") cursor: Long? = null,
        @Query("domain") domain: String? = null,
        @Query("client_ip") clientIp: String? = null,
        @Query("type") type: String? = null,
        @Query("status") status: String? = null,
        @Query("upstream") upstream: String? = null,
        @Query("disk") disk: Boolean? = null
    ): Response<QueriesResponseDto>

    @GET("api/domains")
    suspend fun getDomains(
        @Header("X-FTL-SID") sid: String? = null
    ): Response<DomainsResponseDto>

    @POST("api/domains/{type}/{kind}")
    suspend fun addDomains(
        @Header("X-FTL-SID") sid: String? = null,
        @Path("type") type: String,
        @Path("kind") kind: String,
        @Body request: DomainWriteRequestDto,
        @Header("X-FTL-CSRF") csrf: String? = null
    ): Response<JsonObject>

    @PUT("api/domains/{type}/{kind}/{domain}")
    suspend fun updateDomain(
        @Header("X-FTL-SID") sid: String? = null,
        @Path("type") type: String,
        @Path("kind") kind: String,
        @Path("domain") domain: String,
        @Body request: DomainUpdateRequestDto,
        @Header("X-FTL-CSRF") csrf: String? = null
    ): Response<JsonObject>

    @POST("api/domains:batchDelete")
    suspend fun batchDeleteDomains(
        @Header("X-FTL-SID") sid: String? = null,
        @Body items: List<DomainBatchDeleteItemDto>,
        @Header("X-FTL-CSRF") csrf: String? = null
    ): Response<Unit>

    @GET("api/logs/{source}")
    suspend fun getLogs(
        @Header("X-FTL-SID") sid: String? = null,
        @Path("source") source: String,
        @Query("nextID") nextId: Int? = null
    ): Response<LogTailResponseDto>

    @GET("api/lists")
    suspend fun getLists(
        @Header("X-FTL-SID") sid: String? = null
    ): Response<ListsResponseDto>

    @POST("api/lists")
    suspend fun addList(
        @Header("X-FTL-SID") sid: String? = null,
        @Query("type") type: String,
        @Body request: ListCreateRequestDto,
        @Header("X-FTL-CSRF") csrf: String? = null
    ): Response<JsonObject>

    @PUT("api/lists/{list}")
    suspend fun updateList(
        @Header("X-FTL-SID") sid: String? = null,
        @Path("list") encodedAddress: String,
        @Query("type") type: String,
        @Body request: ListUpdateRequestDto,
        @Header("X-FTL-CSRF") csrf: String? = null
    ): Response<JsonObject>

    @POST("api/lists:batchDelete")
    suspend fun batchDeleteLists(
        @Header("X-FTL-SID") sid: String? = null,
        @Body items: List<ListBatchDeleteItemDto>,
        @Header("X-FTL-CSRF") csrf: String? = null
    ): Response<Unit>

    @GET("api/groups")
    suspend fun getGroups(
        @Header("X-FTL-SID") sid: String? = null
    ): Response<GroupsResponseDto>

    @POST("api/groups")
    suspend fun addGroup(
        @Header("X-FTL-SID") sid: String? = null,
        @Body request: GroupWriteRequestDto,
        @Header("X-FTL-CSRF") csrf: String? = null
    ): Response<JsonObject>

    @PUT("api/groups/{name}")
    suspend fun updateGroup(
        @Header("X-FTL-SID") sid: String? = null,
        @Path("name") name: String,
        @Body request: GroupWriteRequestDto,
        @Header("X-FTL-CSRF") csrf: String? = null
    ): Response<JsonObject>

    @POST("api/groups:batchDelete")
    suspend fun batchDeleteGroups(
        @Header("X-FTL-SID") sid: String? = null,
        @Body items: List<SimpleBatchDeleteItemDto>,
        @Header("X-FTL-CSRF") csrf: String? = null
    ): Response<Unit>

    @GET("api/clients")
    suspend fun getClients(
        @Header("X-FTL-SID") sid: String? = null
    ): Response<ClientsResponseDto>

    @GET("api/clients/_suggestions")
    suspend fun getClientSuggestions(
        @Header("X-FTL-SID") sid: String? = null
    ): Response<ClientSuggestionsResponseDto>

    @POST("api/clients")
    suspend fun addClient(
        @Header("X-FTL-SID") sid: String? = null,
        @Body request: ClientCreateRequestDto,
        @Header("X-FTL-CSRF") csrf: String? = null
    ): Response<JsonObject>

    @PUT("api/clients/{client}")
    suspend fun updateClient(
        @Header("X-FTL-SID") sid: String? = null,
        @Path("client") client: String,
        @Body request: ClientUpdateRequestDto,
        @Header("X-FTL-CSRF") csrf: String? = null
    ): Response<JsonObject>

    @POST("api/clients:batchDelete")
    suspend fun batchDeleteClients(
        @Header("X-FTL-SID") sid: String? = null,
        @Body items: List<SimpleBatchDeleteItemDto>,
        @Header("X-FTL-CSRF") csrf: String? = null
    ): Response<Unit>

    @GET("api/config")
    suspend fun getConfig(
        @Header("X-FTL-SID") sid: String? = null
    ): Response<ConfigResponseDto>

    @PATCH("api/config")
    suspend fun patchConfig(
        @Header("X-FTL-SID") sid: String? = null,
        @Body request: ConfigPatchRequestDto,
        @Header("X-FTL-CSRF") csrf: String? = null
    ): Response<ConfigResponseDto>

    @PUT("api/config/dns/hosts/{entry}")
    suspend fun addLocalDnsHost(
        @Header("X-FTL-SID") sid: String? = null,
        @Path("entry") entry: String,
        @Header("X-FTL-CSRF") csrf: String? = null
    ): Response<Unit>

    @DELETE("api/config/dns/hosts/{entry}")
    suspend fun deleteLocalDnsHost(
        @Header("X-FTL-SID") sid: String? = null,
        @Path("entry") entry: String,
        @Header("X-FTL-CSRF") csrf: String? = null
    ): Response<Unit>

    @PUT("api/config/dns/cnameRecords/{entry}")
    suspend fun addCnameRecord(
        @Header("X-FTL-SID") sid: String? = null,
        @Path("entry") entry: String,
        @Header("X-FTL-CSRF") csrf: String? = null
    ): Response<Unit>

    @DELETE("api/config/dns/cnameRecords/{entry}")
    suspend fun deleteCnameRecord(
        @Header("X-FTL-SID") sid: String? = null,
        @Path("entry") entry: String,
        @Header("X-FTL-CSRF") csrf: String? = null
    ): Response<Unit>

    @GET("api/dhcp/leases")
    suspend fun getDhcpLeases(
        @Header("X-FTL-SID") sid: String? = null
    ): Response<DhcpLeasesResponseDto>

    @DELETE("api/dhcp/leases/{ip}")
    suspend fun deleteDhcpLease(
        @Header("X-FTL-SID") sid: String? = null,
        @Path("ip") ip: String,
        @Header("X-FTL-CSRF") csrf: String? = null
    ): Response<Unit>

    @GET("api/network/devices")
    suspend fun getNetworkDevices(
        @Header("X-FTL-SID") sid: String? = null,
        @Query("max_devices") maxDevices: Int = 200
    ): Response<NetworkDevicesResponseDto>

    @GET("api/network/interfaces")
    suspend fun getNetworkInterfaces(
        @Header("X-FTL-SID") sid: String? = null,
        @Query("detailed") detailed: Boolean = true
    ): Response<NetworkInterfacesResponseDto>

    @GET("api/network/gateway")
    suspend fun getNetworkGateway(
        @Header("X-FTL-SID") sid: String? = null
    ): Response<NetworkGatewayResponseDto>

    @GET("api/search/{domain}")
    suspend fun searchLists(
        @Header("X-FTL-SID") sid: String? = null,
        @Path("domain") domain: String,
        @Query("N") maxResults: Int = 50,
        @Query("partial") partial: Boolean = true
    ): Response<SearchListsResponseDto>

    @DELETE("api/network/devices/{id}")
    suspend fun deleteNetworkDevice(
        @Header("X-FTL-SID") sid: String? = null,
        @Path("id") deviceId: Long,
        @Header("X-FTL-CSRF") csrf: String? = null
    ): Response<Unit>

    @GET("api/info/messages")
    suspend fun getInfoMessages(
        @Header("X-FTL-SID") sid: String? = null
    ): Response<InfoMessagesResponseDto>

    @DELETE("api/info/messages/{id}")
    suspend fun deleteInfoMessage(
        @Header("X-FTL-SID") sid: String? = null,
        @Path("id") messageId: Long,
        @Header("X-FTL-CSRF") csrf: String? = null
    ): Response<Unit>

    @Streaming
    @POST("api/action/gravity")
    suspend fun runGravity(
        @Header("X-FTL-SID") sid: String? = null,
        @Header("X-FTL-CSRF") csrf: String? = null
    ): Response<ResponseBody>

    @POST("api/action/restartdns")
    suspend fun restartDns(
        @Header("X-FTL-SID") sid: String? = null,
        @Header("X-FTL-CSRF") csrf: String? = null
    ): Response<JsonObject>

    @POST("api/action/flush/logs")
    suspend fun flushLogs(
        @Header("X-FTL-SID") sid: String? = null,
        @Header("X-FTL-CSRF") csrf: String? = null
    ): Response<JsonObject>

    @POST("api/action/flush/network")
    suspend fun flushNetwork(
        @Header("X-FTL-SID") sid: String? = null,
        @Header("X-FTL-CSRF") csrf: String? = null
    ): Response<JsonObject>

    @POST("api/action/flush/arp")
    suspend fun flushArpLegacy(
        @Header("X-FTL-SID") sid: String? = null,
        @Header("X-FTL-CSRF") csrf: String? = null
    ): Response<JsonObject>

    @Streaming
    @GET("api/teleporter")
    suspend fun exportTeleporter(
        @Header("X-FTL-SID") sid: String? = null
    ): Response<ResponseBody>

    @Multipart
    @POST("api/teleporter")
    suspend fun importTeleporter(
        @Header("X-FTL-SID") sid: String? = null,
        @Part file: MultipartBody.Part,
        @Header("X-FTL-CSRF") csrf: String? = null
    ): Response<JsonObject>
}
