package com.gatobolso.piholedroid.domain.model

enum class DomainRuleType(val apiValue: String, val label: String) {
    ALLOW("allow", "Permitido"),
    DENY("deny", "Bloqueado");

    companion object {
        fun fromApi(value: String): DomainRuleType =
            entries.firstOrNull { it.apiValue.equals(value, ignoreCase = true) } ?: DENY
    }
}

enum class DomainRuleKind(val apiValue: String, val label: String) {
    EXACT("exact", "Exacto"),
    REGEX("regex", "Regex");

    companion object {
        fun fromApi(value: String): DomainRuleKind =
            entries.firstOrNull { it.apiValue.equals(value, ignoreCase = true) } ?: EXACT
    }
}

data class DomainRule(
    val id: Long,
    val domain: String,
    val unicode: String?,
    val type: DomainRuleType,
    val kind: DomainRuleKind,
    val comment: String?,
    val enabled: Boolean,
    val groups: List<Int>,
    val dateAdded: Long?,
    val dateModified: Long?
) {
    val displayDomain: String
        get() = unicode?.takeIf { it.isNotBlank() } ?: domain
}

enum class AdlistType(val apiValue: String, val label: String) {
    BLOCK("block", "Bloqueo"),
    ALLOW("allow", "Permitida");

    companion object {
        fun fromApi(value: String): AdlistType =
            entries.firstOrNull { it.apiValue.equals(value, ignoreCase = true) } ?: BLOCK
    }
}

enum class AdlistStatus(val code: Int, val label: String) {
    NOT_UPDATED(0, "Pendiente de Gravity"),
    DOWNLOADED(1, "Actualizada"),
    UNCHANGED(2, "Sin cambios"),
    UNAVAILABLE_CACHED(3, "No disponible (caché local)"),
    UNAVAILABLE_NO_CACHE(4, "Error de descarga");

    companion object {
        fun fromCode(code: Int): AdlistStatus =
            entries.firstOrNull { it.code == code } ?: NOT_UPDATED
    }
}

data class AdlistEntry(
    val id: Long,
    val address: String,
    val type: AdlistType,
    val enabled: Boolean,
    val comment: String?,
    val groups: List<Int>,
    val numberOfDomains: Long,
    val invalidDomains: Long,
    val abpEntries: Long,
    val status: AdlistStatus,
    val dateUpdated: Long?
)

data class PiHoleGroup(
    val id: Int,
    val name: String,
    val comment: String?,
    val enabled: Boolean
)

data class ConfiguredClient(
    val id: Long,
    val client: String,
    val name: String?,
    val comment: String?,
    val groups: List<Int>
) {
    val displayTitle: String
        get() = if (!name.isNullOrBlank() && name != client) "$name ($client)" else client
}

data class SuggestedClient(
    val hwaddr: String?,
    val macVendor: String?,
    val lastQueryEpochSec: Long?,
    val addresses: List<String>,
    val names: List<String>
) {
    val primaryIdentifier: String
        get() = addresses.firstOrNull() ?: hwaddr.orEmpty()

    val displayName: String
        get() = names.firstOrNull()?.takeIf { it.isNotBlank() }
            ?: addresses.firstOrNull()
            ?: hwaddr.orEmpty()
}

data class ListsOverviewSnapshot(
    val domains: List<DomainRule>,
    val lists: List<AdlistEntry>,
    val groups: List<PiHoleGroup>,
    val clients: List<ConfiguredClient>,
    val suggestions: List<SuggestedClient>
)
