package com.gatobolso.piholedroid.domain.model

data class QueryLogEntry(
    val id: Long,
    val timestampEpochSec: Double,
    val type: String,
    val domain: String,
    val cname: String?,
    val status: String,
    val clientIp: String,
    val clientName: String?,
    val dnssec: String?,
    val replyType: String?,
    val replyTimeMs: Double?,
    val listId: Int?,
    val upstream: String?,
    val edeCode: Int?,
    val edeText: String?
) {
    val isBlocked: Boolean
        get() = status.contains("GRAVITY", ignoreCase = true) ||
            status.contains("DENYLIST", ignoreCase = true) ||
            status.contains("REGEX", ignoreCase = true) ||
            status.contains("EXTERNAL_BLOCKED", ignoreCase = true)

    val isCached: Boolean
        get() = status.contains("CACHE", ignoreCase = true)

    val clientDisplay: String
        get() = if (!clientName.isNullOrBlank() && clientName != clientIp) {
            "$clientName ($clientIp)"
        } else {
            clientIp
        }
}

data class QueryLogPage(
    val entries: List<QueryLogEntry>,
    val nextCursor: Long?,
    val recordsTotal: Long,
    val recordsFiltered: Long
)

enum class QueryStatusCategory(
    val label: String,
    val apiStatusValue: String? = null,
    val apiUpstreamValue: String? = null
) {
    ALL("Todas"),
    BLOCKED_ALL("Bloqueadas", apiUpstreamValue = "blocklist"),
    ALLOWED("Reenviadas", apiStatusValue = "FORWARDED"),
    CACHED("Cacheadas", apiStatusValue = "CACHE"),
    BLOCKED_GRAVITY("Bloq. Gravity", apiStatusValue = "GRAVITY"),
    BLOCKED_DENY("Bloq. Lista", apiStatusValue = "DENYLIST"),
    BLOCKED_REGEX("Bloq. Regex", apiStatusValue = "REGEX")
}

data class QueryLogFilter(
    val domainQuery: String = "",
    val clientIp: String = "",
    val statusCategory: QueryStatusCategory = QueryStatusCategory.ALL,
    val recordType: String? = null,
    val fromDisk: Boolean = false,
    val pageSize: Int = 100
)

enum class LogSource(val pathSegment: String, val label: String) {
    DNSMASQ("dnsmasq", "pihole.log (dnsmasq)"),
    FTL("ftl", "FTL.log"),
    WEBSERVER("webserver", "webserver.log")
}

data class LogLine(
    val timestampEpochSec: Long?,
    val message: String,
    val priority: String?
)

data class LogTailChunk(
    val lines: List<LogLine>,
    val nextId: Int?,
    val pid: Int?,
    val fileName: String?
)
