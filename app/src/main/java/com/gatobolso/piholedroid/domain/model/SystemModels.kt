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
    val appSudo: Boolean
)

data class SystemOverviewSnapshot(
    val localHosts: List<LocalDnsHostRecord>,
    val cnameRecords: List<CnameRecord>,
    val dhcpLeases: List<DhcpLease>,
    val networkDevices: List<NetworkDevice>,
    val diagnosisMessages: List<DiagnosisMessage>,
    val settings: PiHoleCoreSettings
)
