package com.gatobolso.piholedroid.data.repository

import com.gatobolso.piholedroid.core.network.UrlNormalizer
import com.gatobolso.piholedroid.data.local.InstancesDataStore
import com.gatobolso.piholedroid.data.remote.PiHoleHttpClientFactory
import com.gatobolso.piholedroid.data.remote.PiHoleSessionException
import com.gatobolso.piholedroid.data.remote.PiHoleSessionManager
import com.gatobolso.piholedroid.data.remote.SessionOutcome
import com.gatobolso.piholedroid.data.remote.dto.BlockingResponseDto
import com.gatobolso.piholedroid.data.remote.dto.StatsSummaryResponseDto
import com.gatobolso.piholedroid.data.remote.dto.VersionResponseDto
import com.gatobolso.piholedroid.domain.model.BlockingState
import com.gatobolso.piholedroid.domain.model.BlockingStatus
import com.gatobolso.piholedroid.domain.model.ConnectionDraft
import com.gatobolso.piholedroid.domain.model.InstanceConnectionStatus
import com.gatobolso.piholedroid.domain.model.PiHoleInstance
import com.gatobolso.piholedroid.domain.model.PiHoleVersionSummary
import com.gatobolso.piholedroid.domain.model.QuickStatsSummary
import com.gatobolso.piholedroid.domain.repository.InstancesRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import java.util.UUID

class PiHoleInstancesRepository(
    private val dataStore: InstancesDataStore,
    private val clientFactory: PiHoleHttpClientFactory,
    private val sessionManager: PiHoleSessionManager
) : InstancesRepository {

    override val instances: Flow<List<PiHoleInstance>> = dataStore.instances
    override val activeInstanceId: Flow<String?> = dataStore.activeInstanceId

    override val activeInstance: Flow<PiHoleInstance?> =
        combine(instances, activeInstanceId) { list, activeId ->
            list.firstOrNull { it.id == activeId } ?: list.firstOrNull()
        }

    private val _connectionStatuses =
        MutableStateFlow<Map<String, InstanceConnectionStatus>>(emptyMap())
    override val connectionStatuses: Flow<Map<String, InstanceConnectionStatus>> =
        _connectionStatuses

    override suspend fun testConnection(
        draft: ConnectionDraft,
        totpCode: Int?
    ): InstanceConnectionStatus {
        val normalizedUrl = UrlNormalizer.normalize(draft.baseUrl).getOrElse { error ->
            return InstanceConnectionStatus.NetworkError(
                error.message ?: "URL inválida"
            )
        }

        val lockKey = draft.id ?: "draft:${normalizedUrl}"
        val sessionOutcome = sessionManager.ensureSession(
            lockKey = lockKey,
            baseUrl = normalizedUrl,
            allowSelfSignedCerts = draft.allowSelfSignedCerts,
            password = draft.password,
            existingSid = null,
            existingCsrf = null,
            existingExpiresAtEpochMs = null,
            totpCode = totpCode,
            forceRefresh = true
        )

        return when (sessionOutcome) {
            is SessionOutcome.Ready -> {
                val api = clientFactory.getApi(normalizedUrl, draft.allowSelfSignedCerts)
                val sid = sessionOutcome.sid
                val statusResult = fetchInstanceSnapshot(
                    apiCallVersion = { runCatching { api.getVersion(sid) } },
                    apiCallBlocking = { runCatching { api.getBlockingStatus(sid) } },
                    apiCallStats = { runCatching { api.getStatsSummary(sid) } },
                    requiresPassword = sessionOutcome.requiresPassword,
                    sessionValiditySeconds = sessionOutcome.validitySeconds
                )
                // Release temporary draft session seat if this was a pure test without saving
                if (draft.id == null && !sid.isNullOrBlank()) {
                    sessionManager.logout(normalizedUrl, draft.allowSelfSignedCerts, sid)
                }
                statusResult
            }
            is SessionOutcome.TotpRequired ->
                InstanceConnectionStatus.TotpRequired(sessionOutcome.message)
            is SessionOutcome.AuthError ->
                InstanceConnectionStatus.AuthError(sessionOutcome.message)
            is SessionOutcome.SslError ->
                InstanceConnectionStatus.SslError(sessionOutcome.message)
            is SessionOutcome.NetworkError ->
                InstanceConnectionStatus.NetworkError(sessionOutcome.message)
        }
    }

    override suspend fun saveInstance(
        draft: ConnectionDraft,
        setAsActive: Boolean
    ): Result<PiHoleInstance> {
        val normalizedUrl = UrlNormalizer.normalize(draft.baseUrl).getOrElse {
            return Result.failure(it)
        }
        val cleanName = draft.name.trim().ifEmpty {
            normalizedUrl.removePrefix("https://").removePrefix("http://")
        }

        val existing = draft.id?.let { id ->
            instances.first().firstOrNull { it.id == id }
        }

        val credentialsOrUrlChanged = existing != null && (
            existing.baseUrl != normalizedUrl ||
                existing.password != draft.password ||
                existing.allowSelfSignedCerts != draft.allowSelfSignedCerts
            )

        val instance = PiHoleInstance(
            id = existing?.id ?: UUID.randomUUID().toString(),
            name = cleanName,
            baseUrl = normalizedUrl,
            password = draft.password,
            allowSelfSignedCerts = draft.allowSelfSignedCerts,
            activeSid = if (credentialsOrUrlChanged) null else existing?.activeSid,
            activeCsrf = if (credentialsOrUrlChanged) null else existing?.activeCsrf,
            sidExpiresAtEpochMs = if (credentialsOrUrlChanged) null else existing?.sidExpiresAtEpochMs,
            lastKnownVersion = existing?.lastKnownVersion,
            lastConnectedAtEpochMs = existing?.lastConnectedAtEpochMs
        )

        if (credentialsOrUrlChanged && !existing.activeSid.isNullOrBlank()) {
            sessionManager.logout(
                baseUrl = existing.baseUrl,
                allowSelfSignedCerts = existing.allowSelfSignedCerts,
                sid = existing.activeSid
            )
        }

        dataStore.upsertInstance(instance, setAsActive = setAsActive)
        return Result.success(instance)
    }

    override suspend fun deleteInstance(instanceId: String) {
        val target = instances.first().firstOrNull { it.id == instanceId }
        if (target != null && !target.activeSid.isNullOrBlank()) {
            sessionManager.logout(
                baseUrl = target.baseUrl,
                allowSelfSignedCerts = target.allowSelfSignedCerts,
                sid = target.activeSid
            )
        }
        dataStore.deleteInstance(instanceId)
        _connectionStatuses.update { it - instanceId }
    }

    override suspend fun setActiveInstance(instanceId: String) {
        dataStore.setActiveInstance(instanceId)
    }

    override suspend fun refreshInstanceStatus(
        instanceId: String,
        totpCode: Int?
    ): InstanceConnectionStatus {
        val instance = instances.first().firstOrNull { it.id == instanceId }
            ?: return InstanceConnectionStatus.NetworkError("Instancia no encontrada")

        setStatus(instanceId, InstanceConnectionStatus.Checking)

        val sessionOutcome = sessionManager.ensureSession(
            lockKey = instance.id,
            baseUrl = instance.baseUrl,
            allowSelfSignedCerts = instance.allowSelfSignedCerts,
            password = instance.password,
            existingSid = instance.activeSid,
            existingCsrf = instance.activeCsrf,
            existingExpiresAtEpochMs = instance.sidExpiresAtEpochMs,
            totpCode = totpCode,
            forceRefresh = totpCode != null
        )

        val status: InstanceConnectionStatus = when (sessionOutcome) {
            is SessionOutcome.Ready -> {
                val expiresAt = sessionOutcome.validitySeconds?.let { seconds ->
                    if (seconds > 0) System.currentTimeMillis() + seconds * 1000L else null
                }
                dataStore.updateSession(
                    instanceId = instance.id,
                    sid = sessionOutcome.sid,
                    csrf = sessionOutcome.csrf,
                    expiresAtEpochMs = expiresAt
                )

                val versionResult = sessionManager.executeAuthenticated(
                    lockKey = instance.id,
                    baseUrl = instance.baseUrl,
                    allowSelfSignedCerts = instance.allowSelfSignedCerts,
                    password = instance.password,
                    existingSid = sessionOutcome.sid,
                    existingCsrf = sessionOutcome.csrf,
                    existingExpiresAtEpochMs = expiresAt,
                    onSessionUpdated = { sid, csrf, validity ->
                        val newExpiry = validity?.takeIf { it > 0 }?.let {
                            System.currentTimeMillis() + it * 1000L
                        }
                        dataStore.updateSession(instance.id, sid, csrf, newExpiry)
                    }
                ) { api, sid -> api.getVersion(sid) }

                if (versionResult.isFailure) {
                    val ex = versionResult.exceptionOrNull()
                    if (ex is PiHoleSessionException) {
                        ex.outcome.toConnectionStatus()
                    } else {
                        InstanceConnectionStatus.NetworkError(
                            ex?.localizedMessage ?: "No se pudo consultar la versión de Pi-hole"
                        )
                    }
                } else {
                    val api = clientFactory.getApi(instance.baseUrl, instance.allowSelfSignedCerts)
                    val latestSid = instances.first().firstOrNull { it.id == instance.id }?.activeSid
                    val blockingRes = runCatching { api.getBlockingStatus(latestSid) }
                    val statsRes = runCatching { api.getStatsSummary(latestSid) }

                    val version = versionResult.getOrThrow().toDomain()
                    dataStore.updateConnectionMetadata(
                        instanceId = instance.id,
                        version = version,
                        connectedAtEpochMs = System.currentTimeMillis()
                    )

                    InstanceConnectionStatus.Online(
                        version = version,
                        blocking = blockingRes.getOrNull()?.body()?.toDomain()
                            ?: BlockingState(BlockingStatus.UNKNOWN),
                        stats = statsRes.getOrNull()?.body()?.toDomain(),
                        requiresPassword = sessionOutcome.requiresPassword,
                        sessionValiditySeconds = sessionOutcome.validitySeconds
                    )
                }
            }
            is SessionOutcome.TotpRequired ->
                InstanceConnectionStatus.TotpRequired(sessionOutcome.message)
            is SessionOutcome.AuthError ->
                InstanceConnectionStatus.AuthError(sessionOutcome.message)
            is SessionOutcome.SslError ->
                InstanceConnectionStatus.SslError(sessionOutcome.message)
            is SessionOutcome.NetworkError ->
                InstanceConnectionStatus.NetworkError(sessionOutcome.message)
        }

        setStatus(instanceId, status)
        return status
    }

    override suspend fun refreshAllInstances() = coroutineScope {
        val current = instances.first()
        current.map { instance ->
            async { refreshInstanceStatus(instance.id) }
        }.awaitAll()
        Unit
    }

    override suspend fun logoutInstanceSession(instanceId: String): Result<Unit> {
        val instance = instances.first().firstOrNull { it.id == instanceId }
            ?: return Result.failure(IllegalArgumentException("Instancia no encontrada"))
        val result = sessionManager.logout(
            baseUrl = instance.baseUrl,
            allowSelfSignedCerts = instance.allowSelfSignedCerts,
            sid = instance.activeSid
        )
        dataStore.updateSession(
            instanceId = instanceId,
            sid = null,
            csrf = null,
            expiresAtEpochMs = null
        )
        setStatus(instanceId, InstanceConnectionStatus.Unknown)
        return result
    }

    private fun setStatus(instanceId: String, status: InstanceConnectionStatus) {
        _connectionStatuses.update { current -> current + (instanceId to status) }
    }

    private suspend fun fetchInstanceSnapshot(
        apiCallVersion: suspend () -> Result<retrofit2.Response<VersionResponseDto>>,
        apiCallBlocking: suspend () -> Result<retrofit2.Response<BlockingResponseDto>>,
        apiCallStats: suspend () -> Result<retrofit2.Response<StatsSummaryResponseDto>>,
        requiresPassword: Boolean,
        sessionValiditySeconds: Int?
    ): InstanceConnectionStatus = coroutineScope {
        val versionDeferred = async { apiCallVersion() }
        val blockingDeferred = async { apiCallBlocking() }
        val statsDeferred = async { apiCallStats() }

        val versionRes = versionDeferred.await()
        if (versionRes.isFailure) {
            return@coroutineScope sessionManager.mapThrowable(versionRes.exceptionOrNull()!!)
                .toConnectionStatus()
        }
        val versionHttp = versionRes.getOrThrow()
        if (!versionHttp.isSuccessful || versionHttp.body() == null) {
            return@coroutineScope InstanceConnectionStatus.NetworkError(
                "El servidor respondió HTTP ${versionHttp.code()} en /api/info/version. Verifica que sea Pi-hole v6."
            )
        }

        val blocking = blockingDeferred.await().getOrNull()?.body()?.toDomain()
            ?: BlockingState(BlockingStatus.UNKNOWN)
        val stats = statsDeferred.await().getOrNull()?.body()?.toDomain()

        InstanceConnectionStatus.Online(
            version = versionHttp.body()!!.toDomain(),
            blocking = blocking,
            stats = stats,
            requiresPassword = requiresPassword,
            sessionValiditySeconds = sessionValiditySeconds
        )
    }

    private fun SessionOutcome.toConnectionStatus(): InstanceConnectionStatus = when (this) {
        is SessionOutcome.TotpRequired -> InstanceConnectionStatus.TotpRequired(message)
        is SessionOutcome.AuthError -> InstanceConnectionStatus.AuthError(message)
        is SessionOutcome.SslError -> InstanceConnectionStatus.SslError(message)
        is SessionOutcome.NetworkError -> InstanceConnectionStatus.NetworkError(message)
        is SessionOutcome.Ready -> InstanceConnectionStatus.Unknown
    }

    private fun VersionResponseDto.toDomain(): PiHoleVersionSummary {
        val v = version
        return PiHoleVersionSummary(
            coreLocal = v?.core?.local?.version,
            coreRemote = v?.core?.remote?.version,
            webLocal = v?.web?.local?.version,
            webRemote = v?.web?.remote?.version,
            ftlLocal = v?.ftl?.local?.version,
            ftlRemote = v?.ftl?.remote?.version,
            dockerLocal = v?.docker?.local,
            dockerRemote = v?.docker?.remote
        )
    }

    private fun BlockingResponseDto.toDomain(): BlockingState {
        val mappedStatus = when (blocking?.lowercase()) {
            "enabled" -> BlockingStatus.ENABLED
            "disabled" -> BlockingStatus.DISABLED
            else -> BlockingStatus.UNKNOWN
        }
        return BlockingState(
            status = mappedStatus,
            timerRemainingSeconds = timer
        )
    }

    private fun StatsSummaryResponseDto.toDomain(): QuickStatsSummary? {
        val q = queries ?: return null
        return QuickStatsSummary(
            totalQueries = q.total,
            blockedQueries = q.blocked,
            percentBlocked = q.percentBlocked,
            domainsBeingBlocked = gravity?.domainsBeingBlocked ?: 0L,
            activeClients = clients?.active ?: 0
        )
    }
}
