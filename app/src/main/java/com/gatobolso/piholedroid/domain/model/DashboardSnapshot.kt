package com.gatobolso.piholedroid.domain.model

data class DashboardSnapshot(
    val instance: PiHoleInstance,
    val blocking: BlockingState,
    val summary: DashboardSummary,
    val history: List<HistoryBucket>,
    val topAllowedDomains: List<RankedItem>,
    val topBlockedDomains: List<RankedItem>,
    val topClients: List<RankedClient>,
    val topBlockedClients: List<RankedClient>,
    val upstreams: List<UpstreamServer>,
    val totalForwardedQueries: Long,
    val version: PiHoleVersionSummary?,
    val systemInfo: SystemResourceInfo? = null,
    val fetchedAtEpochMs: Long
)

data class SystemResourceInfo(
    val loadAverages: List<Double> = emptyList(),
    val memoryUsedPercent: Double? = null
)

data class DashboardSummary(
    val totalQueries: Long,
    val blockedQueries: Long,
    val percentBlocked: Double,
    val uniqueDomains: Long,
    val forwardedQueries: Long,
    val cachedQueries: Long,
    val queryFrequencyPerSec: Double,
    val activeClients: Int,
    val totalClients: Int,
    val domainsBeingBlocked: Long,
    val gravityLastUpdateEpochSec: Long?,
    val queryTypes: List<StatBreakdownItem>,
    val replyTypes: List<StatBreakdownItem>,
    val statusBreakdown: List<StatBreakdownItem>
)

data class StatBreakdownItem(
    val label: String,
    val count: Long,
    val percentage: Double
)

data class HistoryBucket(
    val timestampEpochSec: Long,
    val total: Long,
    val cached: Long,
    val blocked: Long,
    val forwarded: Long
)

data class RankedItem(
    val name: String,
    val count: Long
)

data class RankedClient(
    val ip: String,
    val name: String?,
    val count: Long
) {
    val displayName: String
        get() = if (!name.isNullOrBlank() && name != ip) "$name ($ip)" else ip
}

data class UpstreamServer(
    val ip: String,
    val name: String?,
    val port: Int?,
    val count: Long,
    val averageResponseSeconds: Double?,
    val varianceSeconds: Double?
) {
    val displayLabel: String
        get() {
            val host = if (!name.isNullOrBlank()) "$name ($ip)" else ip
            return if (port != null && port != 53) "$host:$port" else host
        }
}
