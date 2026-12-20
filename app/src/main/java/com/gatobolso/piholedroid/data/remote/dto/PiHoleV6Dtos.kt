package com.gatobolso.piholedroid.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class AuthRequestDto(
    val password: String,
    val totp: Int? = null
)

@Serializable
data class AuthResponseDto(
    val session: SessionDto? = null,
    val error: PiHoleErrorDto? = null,
    val took: Double? = null
)

@Serializable
data class SessionDto(
    val valid: Boolean = false,
    val totp: Boolean = false,
    val sid: String? = null,
    val csrf: String? = null,
    val validity: Int? = null,
    val message: String? = null
)

@Serializable
data class PiHoleErrorEnvelopeDto(
    val session: SessionDto? = null,
    val error: PiHoleErrorDto? = null,
    val took: Double? = null
)

@Serializable
data class PiHoleErrorDto(
    val key: String? = null,
    val message: String? = null,
    val hint: String? = null
)

@Serializable
data class VersionResponseDto(
    val version: VersionContainerDto? = null,
    val took: Double? = null
)

@Serializable
data class VersionContainerDto(
    val core: ComponentVersionDto? = null,
    val web: ComponentVersionDto? = null,
    val ftl: ComponentVersionDto? = null,
    val docker: DockerVersionDto? = null
)

@Serializable
data class ComponentVersionDto(
    val local: VersionDetailDto? = null,
    val remote: VersionDetailDto? = null
)

@Serializable
data class VersionDetailDto(
    val version: String? = null,
    val branch: String? = null,
    val hash: String? = null,
    val date: String? = null
)

@Serializable
data class DockerVersionDto(
    val local: String? = null,
    val remote: String? = null
)

@Serializable
data class SystemInfoResponseDto(
    val system: SystemMetricsDto? = null,
    val took: Double? = null
)

@Serializable
data class SystemMetricsDto(
    val uptime: Long? = null,
    val memory: SystemMemoryDto? = null,
    val cpu: SystemCpuDto? = null
)

@Serializable
data class SystemMemoryDto(
    val ram: SystemRamDto? = null
)

@Serializable
data class SystemRamDto(
    val total: Long? = null,
    val used: Long? = null,
    @SerialName("%used")
    val percentUsed: Double? = null
)

@Serializable
data class SystemCpuDto(
    val nprocs: Int? = null,
    val load: SystemLoadDto? = null
)

@Serializable
data class SystemLoadDto(
    val raw: List<Double> = emptyList()
)

@Serializable
data class BlockingRequestDto(
    val blocking: Boolean,
    val timer: Int? = null
)

@Serializable
data class BlockingResponseDto(
    val blocking: String? = null,
    val timer: Double? = null,
    val took: Double? = null
)

@Serializable
data class StatsSummaryResponseDto(
    val queries: QueriesSummaryDto? = null,
    val clients: ClientsSummaryDto? = null,
    val gravity: GravitySummaryDto? = null,
    val took: Double? = null
)

@Serializable
data class QueriesSummaryDto(
    val total: Long = 0L,
    val blocked: Long = 0L,
    @SerialName("percent_blocked")
    val percentBlocked: Double = 0.0,
    @SerialName("unique_domains")
    val uniqueDomains: Long = 0L,
    val forwarded: Long = 0L,
    val cached: Long = 0L,
    val frequency: Double = 0.0,
    val types: Map<String, Long> = emptyMap(),
    val status: Map<String, Long> = emptyMap(),
    val replies: Map<String, Long> = emptyMap()
)

@Serializable
data class ClientsSummaryDto(
    val active: Int = 0,
    val total: Int = 0
)

@Serializable
data class GravitySummaryDto(
    @SerialName("domains_being_blocked")
    val domainsBeingBlocked: Long = 0L,
    @SerialName("last_update")
    val lastUpdate: Long? = null
)

@Serializable
data class HistoryResponseDto(
    val history: List<HistoryEntryDto> = emptyList(),
    val took: Double? = null
)

@Serializable
data class HistoryEntryDto(
    val timestamp: Long = 0L,
    val total: Long = 0L,
    val cached: Long = 0L,
    val blocked: Long = 0L,
    val forwarded: Long = 0L
)

@Serializable
data class TopDomainsResponseDto(
    val domains: List<TopDomainDto> = emptyList(),
    @SerialName("total_queries")
    val totalQueries: Long = 0L,
    @SerialName("blocked_queries")
    val blockedQueries: Long = 0L,
    val took: Double? = null
)

@Serializable
data class TopDomainDto(
    val domain: String = "",
    val count: Long = 0L
)

@Serializable
data class TopClientsResponseDto(
    val clients: List<TopClientDto> = emptyList(),
    @SerialName("total_queries")
    val totalQueries: Long = 0L,
    @SerialName("blocked_queries")
    val blockedQueries: Long = 0L,
    val took: Double? = null
)

@Serializable
data class TopClientDto(
    val ip: String = "",
    val name: String? = null,
    val count: Long = 0L
)

@Serializable
data class UpstreamsResponseDto(
    val upstreams: List<UpstreamDto> = emptyList(),
    @SerialName("forwarded_queries")
    val forwardedQueries: Long = 0L,
    @SerialName("total_queries")
    val totalQueries: Long = 0L,
    val took: Double? = null
)

@Serializable
data class UpstreamDto(
    val ip: String = "",
    val name: String? = null,
    val port: Int? = null,
    val count: Long = 0L,
    val statistics: UpstreamStatisticsDto? = null
)

@Serializable
data class UpstreamStatisticsDto(
    val response: Double? = null,
    val variance: Double? = null
)

@Serializable
data class QueriesResponseDto(
    val queries: List<QueryLogEntryDto> = emptyList(),
    val cursor: Long? = null,
    val recordsTotal: Long = 0L,
    val recordsFiltered: Long = 0L,
    val took: Double? = null
)

@Serializable
data class QueryLogEntryDto(
    val id: Long = 0L,
    val time: Double = 0.0,
    val type: String = "",
    val domain: String = "",
    val cname: String? = null,
    val status: String = "",
    val client: QueryClientDto? = null,
    val dnssec: String? = null,
    val reply: QueryReplyDto? = null,
    @SerialName("list_id")
    val listId: Int? = null,
    val upstream: String? = null,
    val ede: QueryEdeDto? = null
)

@Serializable
data class QueryClientDto(
    val ip: String = "",
    val name: String? = null
)

@Serializable
data class QueryReplyDto(
    val type: String? = null,
    val time: Double? = null
)

@Serializable
data class QueryEdeDto(
    val code: Int? = null,
    val text: String? = null
)

@Serializable
data class DomainWriteRequestDto(
    val domain: List<String>,
    val comment: String? = null,
    val groups: List<Int>? = null,
    val enabled: Boolean? = null
)

@Serializable
data class DomainBatchDeleteItemDto(
    val item: String,
    val type: String,
    val kind: String
)

@Serializable
data class LogTailResponseDto(
    val log: List<LogLineDto> = emptyList(),
    val nextID: Int? = null,
    val pid: Int? = null,
    val file: String? = null,
    val took: Double? = null
)

@Serializable
data class LogLineDto(
    val timestamp: Long? = null,
    val message: String = "",
    val prio: String? = null
)

@Serializable
data class DomainsResponseDto(
    val domains: List<DomainRuleDto> = emptyList(),
    val took: Double? = null
)

@Serializable
data class DomainRuleDto(
    val id: Long = 0L,
    val domain: String = "",
    val unicode: String? = null,
    val type: String = "deny",
    val kind: String = "exact",
    val comment: String? = null,
    val enabled: Boolean = true,
    @SerialName("date_added")
    val dateAdded: Long? = null,
    @SerialName("date_modified")
    val dateModified: Long? = null,
    val groups: List<Int> = listOf(0)
)

@Serializable
data class DomainUpdateRequestDto(
    val type: String,
    val kind: String,
    val comment: String? = null,
    val groups: List<Int>,
    val enabled: Boolean
)

@Serializable
data class ListsResponseDto(
    val lists: List<AdlistDto> = emptyList(),
    val took: Double? = null
)

@Serializable
data class AdlistDto(
    val id: Long = 0L,
    val address: String = "",
    val type: String = "block",
    val enabled: Boolean = true,
    val comment: String? = null,
    val groups: List<Int> = listOf(0),
    @SerialName("date_added")
    val dateAdded: Long? = null,
    @SerialName("date_modified")
    val dateModified: Long? = null,
    @SerialName("date_updated")
    val dateUpdated: Long? = null,
    val number: Long = 0L,
    @SerialName("invalid_domains")
    val invalidDomains: Long = 0L,
    @SerialName("abp_entries")
    val abpEntries: Long = 0L,
    val status: Int = 0
)

@Serializable
data class ListCreateRequestDto(
    val address: String,
    val comment: String? = null,
    val groups: List<Int>,
    val enabled: Boolean
)

@Serializable
data class ListUpdateRequestDto(
    val comment: String? = null,
    val type: String,
    val groups: List<Int>,
    val enabled: Boolean
)

@Serializable
data class ListBatchDeleteItemDto(
    val item: String,
    val type: String
)

@Serializable
data class GroupsResponseDto(
    val groups: List<GroupDto> = emptyList(),
    val took: Double? = null
)

@Serializable
data class GroupDto(
    val id: Int = 0,
    val name: String = "",
    val comment: String? = null,
    val enabled: Boolean = true,
    @SerialName("date_added")
    val dateAdded: Long? = null,
    @SerialName("date_modified")
    val dateModified: Long? = null
)

@Serializable
data class GroupWriteRequestDto(
    val name: String,
    val comment: String? = null,
    val enabled: Boolean
)

@Serializable
data class SimpleBatchDeleteItemDto(
    val item: String
)

@Serializable
data class ClientsResponseDto(
    val clients: List<ClientDto> = emptyList(),
    val took: Double? = null
)

@Serializable
data class ClientDto(
    val id: Long = 0L,
    val client: String = "",
    val name: String? = null,
    val comment: String? = null,
    val groups: List<Int> = listOf(0),
    @SerialName("date_added")
    val dateAdded: Long? = null,
    @SerialName("date_modified")
    val dateModified: Long? = null
)

@Serializable
data class ClientCreateRequestDto(
    val client: String,
    val comment: String? = null,
    val groups: List<Int>
)

@Serializable
data class ClientUpdateRequestDto(
    val comment: String? = null,
    val groups: List<Int>
)

@Serializable
data class ClientSuggestionsResponseDto(
    val clients: List<ClientSuggestionDto> = emptyList(),
    val took: Double? = null
)

@Serializable
data class ClientSuggestionDto(
    val hwaddr: String? = null,
    val macVendor: String? = null,
    val lastQuery: Long? = null,
    val addresses: List<String> = emptyList(),
    val names: List<String> = emptyList()
)

@Serializable
data class DhcpLeasesResponseDto(
    val leases: List<DhcpLeaseDto> = emptyList(),
    val took: Double? = null
)

@Serializable
data class DhcpLeaseDto(
    val expires: Long = 0L,
    val name: String = "",
    val ip: String = "",
    val hwaddr: String = "",
    val clientid: String? = null
)

@Serializable
data class NetworkDevicesResponseDto(
    val devices: List<NetworkDeviceDto> = emptyList(),
    val took: Double? = null
)

@Serializable
data class NetworkDeviceDto(
    val id: Long = 0L,
    val hwaddr: String = "",
    val macVendor: String? = null,
    val firstSeen: Long? = null,
    val lastQuery: Long? = null,
    val ips: List<NetworkDeviceIpDto> = emptyList()
)

@Serializable
data class NetworkDeviceIpDto(
    val ip: String = "",
    val name: String? = null
)

@Serializable
data class InfoMessagesResponseDto(
    val messages: List<InfoMessageDto> = emptyList(),
    val took: Double? = null
)

@Serializable
data class InfoMessageDto(
    val id: Long = 0L,
    val timestamp: Long = 0L,
    val type: String = "",
    val plain: String = "",
    val html: String? = null
)

@Serializable
data class ConfigResponseDto(
    val config: PiHoleConfigDto? = null,
    val took: Double? = null
)

@Serializable
data class PiHoleConfigDto(
    val dns: DnsConfigDto? = null,
    val dhcp: DhcpConfigDto? = null,
    val webserver: WebserverConfigDto? = null,
    val misc: MiscConfigDto? = null
)

@Serializable
data class DnsConfigDto(
    val upstreams: List<String> = emptyList(),
    val dnssec: Boolean = false,
    val queryLogging: Boolean = true,
    val hosts: List<String> = emptyList(),
    val cnameRecords: List<String> = emptyList()
)

@Serializable
data class DhcpConfigDto(
    val active: Boolean = false,
    val start: String = "",
    val end: String = "",
    val router: String = "",
    val leaseTime: String = ""
)

@Serializable
data class WebserverConfigDto(
    val api: WebserverApiConfigDto? = null
)

@Serializable
data class WebserverApiConfigDto(
    @SerialName("app_sudo")
    val appSudo: Boolean = false
)

@Serializable
data class MiscConfigDto(
    @SerialName("privacylevel")
    val privacyLevel: Int = 0
)

@Serializable
data class ConfigPatchRequestDto(
    val config: PiHoleConfigPatchDto
)

@Serializable
data class PiHoleConfigPatchDto(
    val dns: DnsConfigPatchDto? = null,
    val dhcp: DhcpConfigPatchDto? = null,
    val webserver: WebserverConfigPatchDto? = null,
    val misc: MiscConfigPatchDto? = null
)

@Serializable
data class DnsConfigPatchDto(
    val upstreams: List<String>? = null,
    val dnssec: Boolean? = null,
    val queryLogging: Boolean? = null
)

@Serializable
data class DhcpConfigPatchDto(
    val active: Boolean? = null,
    val start: String? = null,
    val end: String? = null,
    val router: String? = null,
    val leaseTime: String? = null
)

@Serializable
data class WebserverConfigPatchDto(
    val api: WebserverApiConfigPatchDto? = null
)

@Serializable
data class WebserverApiConfigPatchDto(
    @SerialName("app_sudo")
    val appSudo: Boolean? = null
)

@Serializable
data class MiscConfigPatchDto(
    @SerialName("privacylevel")
    val privacyLevel: Int? = null
)
