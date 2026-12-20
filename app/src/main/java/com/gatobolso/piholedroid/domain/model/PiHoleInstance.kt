package com.gatobolso.piholedroid.domain.model

data class PiHoleInstance(
    val id: String,
    val name: String,
    val baseUrl: String,
    val password: String,
    val allowSelfSignedCerts: Boolean = false,
    val activeSid: String? = null,
    val activeCsrf: String? = null,
    val sidExpiresAtEpochMs: Long? = null,
    val lastKnownVersion: PiHoleVersionSummary? = null,
    val lastConnectedAtEpochMs: Long? = null
) {
    val hasValidLocalSession: Boolean
        get() = !activeSid.isNullOrBlank() &&
            (sidExpiresAtEpochMs == null || sidExpiresAtEpochMs > System.currentTimeMillis())

    val usesHttps: Boolean
        get() = baseUrl.startsWith("https://", ignoreCase = true)
}

data class PiHoleVersionSummary(
    val coreLocal: String? = null,
    val coreRemote: String? = null,
    val webLocal: String? = null,
    val webRemote: String? = null,
    val ftlLocal: String? = null,
    val ftlRemote: String? = null,
    val dockerLocal: String? = null,
    val dockerRemote: String? = null
) {
    val hasUpdates: Boolean
        get() = (!coreLocal.isNullOrBlank() && !coreRemote.isNullOrBlank() && coreLocal != coreRemote) ||
            (!webLocal.isNullOrBlank() && !webRemote.isNullOrBlank() && webLocal != webRemote) ||
            (!ftlLocal.isNullOrBlank() && !ftlRemote.isNullOrBlank() && ftlLocal != ftlRemote) ||
            (!dockerLocal.isNullOrBlank() && !dockerRemote.isNullOrBlank() && dockerLocal != dockerRemote)
}

enum class BlockingStatus {
    ENABLED,
    DISABLED,
    UNKNOWN
}

data class BlockingState(
    val status: BlockingStatus,
    val timerRemainingSeconds: Double? = null
)

data class QuickStatsSummary(
    val totalQueries: Long,
    val blockedQueries: Long,
    val percentBlocked: Double,
    val domainsBeingBlocked: Long,
    val activeClients: Int
)

sealed interface InstanceConnectionStatus {
    data object Unknown : InstanceConnectionStatus
    data object Checking : InstanceConnectionStatus
    data class Online(
        val version: PiHoleVersionSummary,
        val blocking: BlockingState,
        val stats: QuickStatsSummary?,
        val requiresPassword: Boolean,
        val sessionValiditySeconds: Int?
    ) : InstanceConnectionStatus

    data class TotpRequired(val message: String) : InstanceConnectionStatus
    data class AuthError(val message: String) : InstanceConnectionStatus
    data class SslError(val message: String) : InstanceConnectionStatus
    data class NetworkError(val message: String) : InstanceConnectionStatus
}

data class ConnectionDraft(
    val id: String? = null,
    val name: String,
    val baseUrl: String,
    val password: String,
    val allowSelfSignedCerts: Boolean
)
