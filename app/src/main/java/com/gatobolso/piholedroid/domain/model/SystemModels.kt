package com.gatobolso.piholedroid.domain.model

data class LocalDnsHostRecord(
    val rawEntry: String,
    val ip: String,
    val domain: String
)

data class CnameRecord(
    val rawEntry: String,
    val cname: String,
    val target: String,
    val ttl: Int?
)

data class DhcpLease(
    val ip: String,
    val hostname: String,
    val macAddress: String,
    val clientId: String?,
    val expiresEpochSec: Long
)

data class NetworkDeviceAddress(
    val ip: String,
    val hostname: String?
)

data class NetworkDevice(
    val id: Long,
    val macAddress: String,
    val vendor: String?,
    val firstSeenEpochSec: Long?,
    val lastQueryEpochSec: Long?,
    val ips: List<NetworkDeviceAddress>
) {
    val primaryDisplay: String
        get() = ips.firstOrNull { !it.hostname.isNullOrBlank() }?.hostname
            ?: ips.firstOrNull()?.ip
            ?: macAddress
}

data class DiagnosisMessage(
    val id: Long,
    val timestampEpochSec: Long,
    val type: String,
    val message: String
)

data class PiHoleCoreSettings(
    val upstreams: List<String>,
    val dnssec: Boolean,
    val queryLogging: Boolean,
    val privacyLevel: Int,
    val dhcpActive: Boolean,
    val dhcpStart: String,
    val dhcpEnd: String,
    val dhcpRouter: String,
    val dhcpLeaseTime: String,
    val appSudo: Boolean,
    val listeningMode: String = "LOCAL",
    val dnsInterface: String = "",
    val domainName: String = "lan",
    val domainLocal: Boolean = true,
    val domainIsObject: Boolean = true,
    val expandHosts: Boolean = false,
    val domainNeeded: Boolean = false,
    val bogusPriv: Boolean = true,
    val dhcpNetmask: String = "",
    val dhcpIpv6: Boolean = false,
    val dhcpRapidCommit: Boolean = false,
    val dhcpMultiDns: Boolean = false,
    val dhcpIgnoreUnknownClients: Boolean = false,
    val dhcpHosts: List<String> = emptyList()
)

data class SystemRuntimeSummary(
    val hostname: String? = null,
    val kernelSysname: String? = null,
    val kernelRelease: String? = null,
    val kernelVersion: String? = null,
    val machine: String? = null,
    val uptimeSeconds: Long? = null,
    val cpuCores: Int? = null,
    val cpuPercent: Double? = null,
    val cpuProcesses: Int? = null,
    val ftlCpuPercent: Double? = null,
    val loadAverages: List<Double> = emptyList(),
    val memoryUsedPercent: Double? = null,
    val memoryUsedBytes: Long? = null,
    val memoryTotalBytes: Long? = null,
    val ftlMemoryPercent: Double? = null,
    val swapUsedPercent: Double? = null,
    val swapUsedBytes: Long? = null,
    val swapTotalBytes: Long? = null,
    val ftlPid: Int? = null,
    val ftlUptimeSeconds: Long? = null,
    val primaryIpv4: String? = null,
    val primaryIpv4Interface: String? = null,
    val primaryIpv6: String? = null,
    val primaryIpv6Interface: String? = null,
    val coreVersion: String? = null,
    val webVersion: String? = null,
    val ftlVersion: String? = null
)

data class DnsCacheEntryStat(
    val name: String,
    val valid: Long,
    val stale: Long
)

data class DnsCacheMetrics(
    val size: Long = 0L,
    val inserted: Long = 0L,
    val evicted: Long = 0L,
    val expired: Long = 0L,
    val immortal: Long = 0L,
    val entries: List<DnsCacheEntryStat> = emptyList()
) {
    val activeRecords: Long
        get() = entries.sumOf { it.valid }
}

data class DnsReplyMetrics(
    val local: Long = 0L,
    val forwarded: Long = 0L,
    val optimized: Long = 0L,
    val unanswered: Long = 0L,
    val auth: Long = 0L,
    val sum: Long = 0L
)

data class DhcpServerMetrics(
    val discover: Long = 0L,
    val offer: Long = 0L,
    val request: Long = 0L,
    val ack: Long = 0L,
    val nak: Long = 0L,
    val decline: Long = 0L,
    val inform: Long = 0L,
    val release: Long = 0L,
    val noanswer: Long = 0L,
    val bootp: Long = 0L,
    val pxe: Long = 0L,
    val allocated4: Long = 0L,
    val pruned4: Long = 0L,
    val allocated6: Long = 0L,
    val pruned6: Long = 0L
)

data class NetworkInterfaceAddressInfo(
    val address: String,
    val family: String? = null,
    val prefixLength: Int? = null
)

data class NetworkInterfaceInfo(
    val name: String,
    val type: String?,
    val state: String?,
    val carrier: Boolean?,
    val speedMbps: Long?,
    val macAddress: String?,
    val flags: List<String>,
    val addresses: List<NetworkInterfaceAddressInfo>,
    val rxBytes: Long?,
    val txBytes: Long?
)

data class ListSearchDomainHit(
    val id: Long,
    val domain: String,
    val type: String,
    val kind: String,
    val enabled: Boolean,
    val comment: String?
)

data class ListSearchGravityHit(
    val domain: String,
    val listId: Long?,
    val listAddress: String?,
    val comment: String?,
    val enabled: Boolean
)

data class ListSearchResult(
    val query: String,
    val domainHits: List<ListSearchDomainHit>,
    val gravityHits: List<ListSearchGravityHit>
)

data class SystemOverviewSnapshot(
    val localHosts: List<LocalDnsHostRecord>,
    val cnameRecords: List<CnameRecord>,
    val dhcpLeases: List<DhcpLease>,
    val networkDevices: List<NetworkDevice>,
    val diagnosisMessages: List<DiagnosisMessage>,
    val settings: PiHoleCoreSettings,
    val runtime: SystemRuntimeSummary = SystemRuntimeSummary(),
    val dnsCacheMetrics: DnsCacheMetrics? = null,
    val dnsReplyMetrics: DnsReplyMetrics? = null,
    val dhcpServerMetrics: DhcpServerMetrics? = null
)
