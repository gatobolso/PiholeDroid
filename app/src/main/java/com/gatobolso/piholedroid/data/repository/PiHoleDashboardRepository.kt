package com.gatobolso.piholedroid.data.repository

import com.gatobolso.piholedroid.data.local.InstancesDataStore
import com.gatobolso.piholedroid.data.remote.PiHoleHttpClientFactory
import com.gatobolso.piholedroid.data.remote.PiHoleSessionException
import com.gatobolso.piholedroid.data.remote.PiHoleSessionManager
import com.gatobolso.piholedroid.data.remote.SessionOutcome
import com.gatobolso.piholedroid.data.remote.dto.BlockingRequestDto
import com.gatobolso.piholedroid.data.remote.dto.BlockingResponseDto
import com.gatobolso.piholedroid.data.remote.dto.StatsSummaryResponseDto
import com.gatobolso.piholedroid.data.remote.dto.VersionResponseDto
import com.gatobolso.piholedroid.domain.model.BlockingState
import com.gatobolso.piholedroid.domain.model.BlockingStatus
import com.gatobolso.piholedroid.domain.model.DashboardSnapshot
import com.gatobolso.piholedroid.domain.model.DashboardSummary
import com.gatobolso.piholedroid.domain.model.HistoryBucket
import com.gatobolso.piholedroid.domain.model.PiHoleVersionSummary
import com.gatobolso.piholedroid.domain.model.RankedClient
import com.gatobolso.piholedroid.domain.model.RankedItem
import com.gatobolso.piholedroid.domain.model.StatBreakdownItem
import com.gatobolso.piholedroid.domain.model.SystemResourceInfo
import com.gatobolso.piholedroid.domain.model.UpstreamServer
import com.gatobolso.piholedroid.domain.repository.DashboardRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first

class PiHoleDashboardRepository(
    private val dataStore: InstancesDataStore,
    private val clientFactory: PiHoleHttpClientFactory,
    private val sessionManager: PiHoleSessionManager
) : DashboardRepository {

    override suspend fun loadDashboard(
        instanceId: String,
        totpCode: Int?
    ): Result<DashboardSnapshot> {
        val instance = dataStore.instances.first().firstOrNull { it.id == instanceId }
            ?: return Result.failure(IllegalStateException("Instancia no encontrada"))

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

        val sid = when (sessionOutcome) {
            is SessionOutcome.Ready -> {
                val expiresAt = sessionOutcome.validitySeconds?.takeIf { it > 0 }?.let {
                    System.currentTimeMillis() + it * 1000L
                }
                dataStore.updateSession(
                    instanceId = instance.id,
                    sid = sessionOutcome.sid,
                    csrf = sessionOutcome.csrf,
                    expiresAtEpochMs = expiresAt
                )
                sessionOutcome.sid
            }
            else -> return Result.failure(PiHoleSessionException(sessionOutcome))
        }

        val api = clientFactory.getApi(instance.baseUrl, instance.allowSelfSignedCerts)

        return coroutineScope {
            val summaryDeferred = async {
                sessionManager.executeAuthenticated(
                    lockKey = instance.id,
                    baseUrl = instance.baseUrl,
                    allowSelfSignedCerts = instance.allowSelfSignedCerts,
                    password = instance.password,
                    existingSid = sid,
                    existingCsrf = instance.activeCsrf,
                    existingExpiresAtEpochMs = instance.sidExpiresAtEpochMs,
                    onSessionUpdated = { newSid, newCsrf, validity ->
                        val newExp = validity?.takeIf { it > 0 }?.let {
                            System.currentTimeMillis() + it * 1000L
                        }
                        dataStore.updateSession(instance.id, newSid, newCsrf, newExp)
                    }
                ) { client, activeSid -> client.getStatsSummary(activeSid) }
            }

            val blockingDeferred = async { runCatching { api.getBlockingStatus(sid) } }
            val historyDeferred = async { runCatching { api.getHistory(sid) } }
            val topAllowedDeferred = async {
                runCatching { api.getTopDomains(sid = sid, blocked = false, count = 10) }
            }
            val topBlockedDeferred = async {
                runCatching { api.getTopDomains(sid = sid, blocked = true, count = 10) }
            }
            val topClientsDeferred = async {
                runCatching { api.getTopClients(sid = sid, blocked = false, count = 10) }
            }
            val topBlockedClientsDeferred = async {
                runCatching { api.getTopClients(sid = sid, blocked = true, count = 10) }
            }
            val upstreamsDeferred = async { runCatching { api.getUpstreams(sid) } }
            val versionDeferred = async { runCatching { api.getVersion(sid) } }
            val systemInfoDeferred = async { runCatching { api.getSystemInfo(sid) } }

            val summaryResult = summaryDeferred.await()
            if (summaryResult.isFailure) {
                return@coroutineScope Result.failure(
                    summaryResult.exceptionOrNull() ?: IllegalStateException("Error al cargar estadísticas")
                )
            }

            val summaryDto = summaryResult.getOrThrow()
            val blockingDto = blockingDeferred.await().getOrNull()?.body()
            val historyDto = historyDeferred.await().getOrNull()?.body()
            val topAllowedDto = topAllowedDeferred.await().getOrNull()?.body()
            val topBlockedDto = topBlockedDeferred.await().getOrNull()?.body()
            val topClientsDto = topClientsDeferred.await().getOrNull()?.body()
            val topBlockedClientsDto = topBlockedClientsDeferred.await().getOrNull()?.body()
            val upstreamsDto = upstreamsDeferred.await().getOrNull()?.body()
            val versionDto = versionDeferred.await().getOrNull()?.body()
            val systemInfoDto = systemInfoDeferred.await().getOrNull()?.body()

            val mappedVersion = versionDto?.toDomain()
            if (mappedVersion != null) {
                dataStore.updateConnectionMetadata(
                    instanceId = instance.id,
                    version = mappedVersion,
                    connectedAtEpochMs = System.currentTimeMillis()
                )
            }

            val updatedInstance = dataStore.instances.first()
                .firstOrNull { it.id == instance.id } ?: instance

            Result.success(
                DashboardSnapshot(
                    instance = updatedInstance,
                    blocking = blockingDto?.toDomain() ?: BlockingState(BlockingStatus.UNKNOWN),
                    summary = summaryDto.toDashboardSummary(),
                    history = historyDto?.history?.map {
                        HistoryBucket(
                            timestampEpochSec = it.timestamp,
                            total = it.total,
                            cached = it.cached,
                            blocked = it.blocked,
                            forwarded = it.forwarded
                        )
                    }.orEmpty(),
                    topAllowedDomains = topAllowedDto?.domains?.map {
                        RankedItem(name = it.domain, count = it.count)
                    }.orEmpty(),
                    topBlockedDomains = topBlockedDto?.domains?.map {
                        RankedItem(name = it.domain, count = it.count)
                    }.orEmpty(),
                    topClients = topClientsDto?.clients?.map {
                        RankedClient(ip = it.ip, name = it.name, count = it.count)
                    }.orEmpty(),
                    topBlockedClients = topBlockedClientsDto?.clients?.map {
                        RankedClient(ip = it.ip, name = it.name, count = it.count)
                    }.orEmpty(),
                    upstreams = upstreamsDto?.upstreams?.map {
                        UpstreamServer(
                            ip = it.ip,
                            name = it.name,
                            port = it.port,
                            count = it.count,
                            averageResponseSeconds = it.statistics?.response,
                            varianceSeconds = it.statistics?.variance
                        )
                    }.orEmpty(),
                    totalForwardedQueries = upstreamsDto?.forwardedQueries ?: 0L,
                    version = mappedVersion ?: updatedInstance.lastKnownVersion,
                    systemInfo = systemInfoDto?.system?.let { sys ->
                        SystemResourceInfo(
                            loadAverages = sys.cpu?.load?.raw.orEmpty(),
                            memoryUsedPercent = sys.memory?.ram?.percentUsed
                        )
                    },
                    fetchedAtEpochMs = System.currentTimeMillis()
                )
            )
        }
    }

    override suspend fun setBlocking(
        instanceId: String,
        enabled: Boolean,
        timerSeconds: Int?
    ): Result<BlockingState> {
        val instance = dataStore.instances.first().firstOrNull { it.id == instanceId }
            ?: return Result.failure(IllegalStateException("Instancia no encontrada"))

        val request = BlockingRequestDto(
            blocking = enabled,
            timer = if (!enabled && timerSeconds != null && timerSeconds > 0) timerSeconds else null
        )

        return sessionManager.executeAuthenticated(
            lockKey = instance.id,
            baseUrl = instance.baseUrl,
            allowSelfSignedCerts = instance.allowSelfSignedCerts,
            password = instance.password,
            existingSid = instance.activeSid,
            existingCsrf = instance.activeCsrf,
            existingExpiresAtEpochMs = instance.sidExpiresAtEpochMs,
            onSessionUpdated = { newSid, newCsrf, validity ->
                val newExp = validity?.takeIf { it > 0 }?.let {
                    System.currentTimeMillis() + it * 1000L
                }
                dataStore.updateSession(instance.id, newSid, newCsrf, newExp)
            }
        ) { api, sid ->
            api.setBlockingStatus(sid = sid, request = request)
        }.map { it.toDomain() }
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

    private fun StatsSummaryResponseDto.toDashboardSummary(): DashboardSummary {
        val q = queries
        val queryTypes = mapBreakdown(q?.types.orEmpty())
        val replyTypes = mapBreakdown(q?.replies.orEmpty())
        val statusBreakdown = mapBreakdown(q?.status.orEmpty())
        return DashboardSummary(
            totalQueries = q?.total ?: 0L,
            blockedQueries = q?.blocked ?: 0L,
            percentBlocked = q?.percentBlocked ?: 0.0,
            uniqueDomains = q?.uniqueDomains ?: 0L,
            forwardedQueries = q?.forwarded ?: 0L,
            cachedQueries = q?.cached ?: 0L,
            queryFrequencyPerSec = q?.frequency ?: 0.0,
            activeClients = clients?.active ?: 0,
            totalClients = clients?.total ?: 0,
            domainsBeingBlocked = gravity?.domainsBeingBlocked ?: 0L,
            gravityLastUpdateEpochSec = gravity?.lastUpdate,
            queryTypes = queryTypes,
            replyTypes = replyTypes,
            statusBreakdown = statusBreakdown
        )
    }

    private fun mapBreakdown(raw: Map<String, Long>): List<StatBreakdownItem> {
        val nonZero = raw.filterValues { it > 0L }
        val total = nonZero.values.sum().coerceAtLeast(1L)
        return nonZero.entries
            .sortedByDescending { it.value }
            .map { (label, count) ->
                StatBreakdownItem(
                    label = label,
                    count = count,
                    percentage = (count.toDouble() / total.toDouble()) * 100.0
                )
            }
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
}
