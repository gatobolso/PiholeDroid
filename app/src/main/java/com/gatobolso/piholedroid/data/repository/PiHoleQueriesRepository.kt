package com.gatobolso.piholedroid.data.repository

import com.gatobolso.piholedroid.data.local.InstancesDataStore
import com.gatobolso.piholedroid.data.remote.PiHoleSessionManager
import com.gatobolso.piholedroid.data.remote.dto.DomainWriteRequestDto
import com.gatobolso.piholedroid.domain.model.LogLine
import com.gatobolso.piholedroid.domain.model.LogSource
import com.gatobolso.piholedroid.domain.model.LogTailChunk
import com.gatobolso.piholedroid.domain.model.PiHoleInstance
import com.gatobolso.piholedroid.domain.model.QueryLogEntry
import com.gatobolso.piholedroid.domain.model.QueryLogFilter
import com.gatobolso.piholedroid.domain.model.QueryLogPage
import com.gatobolso.piholedroid.domain.repository.QueriesRepository
import kotlinx.coroutines.flow.first

class PiHoleQueriesRepository(
    private val dataStore: InstancesDataStore,
    private val sessionManager: PiHoleSessionManager
) : QueriesRepository {

    override suspend fun fetchQueries(
        instanceId: String,
        filter: QueryLogFilter,
        cursor: Long?
    ): Result<QueryLogPage> {
        val instance = getInstance(instanceId)
            ?: return Result.failure(IllegalStateException("Instancia no encontrada"))

        val domainParam = filter.domainQuery.trim().takeIf { it.isNotEmpty() }?.let { raw ->
            if (raw.contains("*")) raw else "*$raw*"
        }
        val clientParam = filter.clientIp.trim().takeIf { it.isNotEmpty() }

        return sessionManager.executeAuthenticated(
            lockKey = instance.id,
            baseUrl = instance.baseUrl,
            allowSelfSignedCerts = instance.allowSelfSignedCerts,
            password = instance.password,
            existingSid = instance.activeSid,
            existingCsrf = instance.activeCsrf,
            existingExpiresAtEpochMs = instance.sidExpiresAtEpochMs,
            onSessionUpdated = { newSid, newCsrf, validity ->
                updateStoredSession(instance.id, newSid, newCsrf, validity)
            }
        ) { api, sid ->
            api.getQueries(
                sid = sid,
                length = filter.pageSize,
                cursor = cursor,
                domain = domainParam,
                clientIp = clientParam,
                type = filter.recordType,
                status = filter.statusCategory.apiStatusValue,
                upstream = filter.statusCategory.apiUpstreamValue,
                disk = if (filter.fromDisk) true else null
            )
        }.map { dto ->
            QueryLogPage(
                entries = dto.queries.map { q ->
                    QueryLogEntry(
                        id = q.id,
                        timestampEpochSec = q.time,
                        type = q.type,
                        domain = q.domain,
                        cname = q.cname,
                        status = q.status,
                        clientIp = q.client?.ip.orEmpty(),
                        clientName = q.client?.name,
                        dnssec = q.dnssec,
                        replyType = q.reply?.type,
                        replyTimeMs = q.reply?.time?.takeIf { it >= 0.0 },
                        listId = q.listId,
                        upstream = q.upstream,
                        edeCode = q.ede?.code?.takeIf { it >= 0 },
                        edeText = q.ede?.text
                    )
                },
                nextCursor = dto.cursor,
                recordsTotal = dto.recordsTotal,
                recordsFiltered = dto.recordsFiltered
            )
        }
    }

    override suspend fun allowExactDomain(
        instanceId: String,
        domain: String,
        comment: String?
    ): Result<Unit> = addDomainRule(instanceId, type = "allow", domain = domain, comment = comment)

    override suspend fun blockExactDomain(
        instanceId: String,
        domain: String,
        comment: String?
    ): Result<Unit> = addDomainRule(instanceId, type = "deny", domain = domain, comment = comment)

    private suspend fun addDomainRule(
        instanceId: String,
        type: String,
        domain: String,
        comment: String?
    ): Result<Unit> {
        val instance = getInstance(instanceId)
            ?: return Result.failure(IllegalStateException("Instancia no encontrada"))

        val cleanDomain = domain.trim()
        if (cleanDomain.isEmpty()) {
            return Result.failure(IllegalArgumentException("Dominio vacío"))
        }

        return sessionManager.executeAuthenticated(
            lockKey = instance.id,
            baseUrl = instance.baseUrl,
            allowSelfSignedCerts = instance.allowSelfSignedCerts,
            password = instance.password,
            existingSid = instance.activeSid,
            existingCsrf = instance.activeCsrf,
            existingExpiresAtEpochMs = instance.sidExpiresAtEpochMs,
            onSessionUpdated = { newSid, newCsrf, validity ->
                updateStoredSession(instance.id, newSid, newCsrf, validity)
            }
        ) { api, sid ->
            api.addDomains(
                sid = sid,
                type = type,
                kind = "exact",
                request = DomainWriteRequestDto(
                    domain = listOf(cleanDomain),
                    comment = comment,
                    groups = listOf(0),
                    enabled = true
                )
            )
        }.map { }
    }

    override suspend fun fetchLogs(
        instanceId: String,
        source: LogSource,
        nextId: Int?
    ): Result<LogTailChunk> {
        val instance = getInstance(instanceId)
            ?: return Result.failure(IllegalStateException("Instancia no encontrada"))

        return sessionManager.executeAuthenticated(
            lockKey = instance.id,
            baseUrl = instance.baseUrl,
            allowSelfSignedCerts = instance.allowSelfSignedCerts,
            password = instance.password,
            existingSid = instance.activeSid,
            existingCsrf = instance.activeCsrf,
            existingExpiresAtEpochMs = instance.sidExpiresAtEpochMs,
            onSessionUpdated = { newSid, newCsrf, validity ->
                updateStoredSession(instance.id, newSid, newCsrf, validity)
            }
        ) { api, sid ->
            api.getLogs(
                sid = sid,
                source = source.pathSegment,
                nextId = nextId
            )
        }.map { dto ->
            LogTailChunk(
                lines = dto.log.map { line ->
                    LogLine(
                        timestampEpochSec = line.timestamp,
                        message = line.message,
                        priority = line.prio
                    )
                },
                nextId = dto.nextID,
                pid = dto.pid,
                fileName = dto.file
            )
        }
    }

    private suspend fun getInstance(instanceId: String): PiHoleInstance? =
        dataStore.instances.first().firstOrNull { it.id == instanceId }

    private suspend fun updateStoredSession(
        instanceId: String,
        sid: String?,
        csrf: String?,
        validity: Int?
    ) {
        val exp = validity?.takeIf { it > 0 }?.let {
            System.currentTimeMillis() + it * 1000L
        }
        dataStore.updateSession(instanceId, sid, csrf, exp)
    }
}
