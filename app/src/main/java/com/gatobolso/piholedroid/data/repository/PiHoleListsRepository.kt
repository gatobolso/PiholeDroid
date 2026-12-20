package com.gatobolso.piholedroid.data.repository

import com.gatobolso.piholedroid.data.local.InstancesDataStore
import com.gatobolso.piholedroid.data.remote.PiHoleHttpClientFactory
import com.gatobolso.piholedroid.data.remote.PiHoleSessionException
import com.gatobolso.piholedroid.data.remote.PiHoleSessionManager
import com.gatobolso.piholedroid.data.remote.SessionOutcome
import com.gatobolso.piholedroid.data.remote.dto.ClientCreateRequestDto
import com.gatobolso.piholedroid.data.remote.dto.ClientUpdateRequestDto
import com.gatobolso.piholedroid.data.remote.dto.DomainBatchDeleteItemDto
import com.gatobolso.piholedroid.data.remote.dto.DomainUpdateRequestDto
import com.gatobolso.piholedroid.data.remote.dto.DomainWriteRequestDto
import com.gatobolso.piholedroid.data.remote.dto.GroupWriteRequestDto
import com.gatobolso.piholedroid.data.remote.dto.ListBatchDeleteItemDto
import com.gatobolso.piholedroid.data.remote.dto.ListCreateRequestDto
import com.gatobolso.piholedroid.data.remote.dto.ListUpdateRequestDto
import com.gatobolso.piholedroid.data.remote.dto.SimpleBatchDeleteItemDto
import com.gatobolso.piholedroid.domain.model.AdlistEntry
import com.gatobolso.piholedroid.domain.model.AdlistStatus
import com.gatobolso.piholedroid.domain.model.AdlistType
import com.gatobolso.piholedroid.domain.model.ConfiguredClient
import com.gatobolso.piholedroid.domain.model.DomainRule
import com.gatobolso.piholedroid.domain.model.DomainRuleKind
import com.gatobolso.piholedroid.domain.model.DomainRuleType
import com.gatobolso.piholedroid.domain.model.ListsOverviewSnapshot
import com.gatobolso.piholedroid.domain.model.PiHoleGroup
import com.gatobolso.piholedroid.domain.model.PiHoleInstance
import com.gatobolso.piholedroid.domain.model.SuggestedClient
import com.gatobolso.piholedroid.domain.repository.ListsRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first

class PiHoleListsRepository(
    private val dataStore: InstancesDataStore,
    private val clientFactory: PiHoleHttpClientFactory,
    private val sessionManager: PiHoleSessionManager
) : ListsRepository {

    override suspend fun loadOverview(instanceId: String): Result<ListsOverviewSnapshot> {
        val instance = getInstance(instanceId)
            ?: return Result.failure(IllegalStateException("Instancia no encontrada"))

        val sessionOutcome = sessionManager.ensureSession(
            lockKey = instance.id,
            baseUrl = instance.baseUrl,
            allowSelfSignedCerts = instance.allowSelfSignedCerts,
            password = instance.password,
            existingSid = instance.activeSid,
            existingCsrf = instance.activeCsrf,
            existingExpiresAtEpochMs = instance.sidExpiresAtEpochMs
        )

        val sid = when (sessionOutcome) {
            is SessionOutcome.Ready -> {
                updateStoredSession(
                    instance.id,
                    sessionOutcome.sid,
                    sessionOutcome.csrf,
                    sessionOutcome.validitySeconds
                )
                sessionOutcome.sid
            }
            else -> return Result.failure(PiHoleSessionException(sessionOutcome))
        }

        val api = clientFactory.getApi(instance.baseUrl, instance.allowSelfSignedCerts)

        return coroutineScope {
            val domainsDeferred = async {
                sessionManager.executeAuthenticated(
                    lockKey = instance.id,
                    baseUrl = instance.baseUrl,
                    allowSelfSignedCerts = instance.allowSelfSignedCerts,
                    password = instance.password,
                    existingSid = sid,
                    existingCsrf = sessionOutcome.csrf,
                    existingExpiresAtEpochMs = instance.sidExpiresAtEpochMs,
                    onSessionUpdated = { newSid, newCsrf, validity ->
                        updateStoredSession(instance.id, newSid, newCsrf, validity)
                    }
                ) { client, activeSid -> client.getDomains(activeSid) }
            }
            val listsDeferred = async { runCatching { api.getLists(sid) } }
            val groupsDeferred = async { runCatching { api.getGroups(sid) } }
            val clientsDeferred = async { runCatching { api.getClients(sid) } }
            val suggestionsDeferred = async { runCatching { api.getClientSuggestions(sid) } }

            val domainsResult = domainsDeferred.await()
            if (domainsResult.isFailure) {
                return@coroutineScope Result.failure(
                    domainsResult.exceptionOrNull() ?: IllegalStateException("Error al cargar reglas")
                )
            }

            val domainsDto = domainsResult.getOrThrow()
            val listsDto = listsDeferred.await().getOrNull()?.body()
            val groupsDto = groupsDeferred.await().getOrNull()?.body()
            val clientsDto = clientsDeferred.await().getOrNull()?.body()
            val suggestionsDto = suggestionsDeferred.await().getOrNull()?.body()

            Result.success(
                ListsOverviewSnapshot(
                    domains = domainsDto.domains.map { d ->
                        DomainRule(
                            id = d.id,
                            domain = d.domain,
                            unicode = d.unicode,
                            type = DomainRuleType.fromApi(d.type),
                            kind = DomainRuleKind.fromApi(d.kind),
                            comment = d.comment,
                            enabled = d.enabled,
                            groups = d.groups,
                            dateAdded = d.dateAdded,
                            dateModified = d.dateModified
                        )
                    },
                    lists = listsDto?.lists?.map { l ->
                        AdlistEntry(
                            id = l.id,
                            address = l.address,
                            type = AdlistType.fromApi(l.type),
                            enabled = l.enabled,
                            comment = l.comment,
                            groups = l.groups,
                            numberOfDomains = l.number,
                            invalidDomains = l.invalidDomains,
                            abpEntries = l.abpEntries,
                            status = AdlistStatus.fromCode(l.status),
                            dateUpdated = l.dateUpdated
                        )
                    }.orEmpty(),
                    groups = groupsDto?.groups?.map { g ->
                        PiHoleGroup(
                            id = g.id,
                            name = g.name,
                            comment = g.comment,
                            enabled = g.enabled
                        )
                    }.orEmpty(),
                    clients = clientsDto?.clients?.map { c ->
                        ConfiguredClient(
                            id = c.id,
                            client = c.client,
                            name = c.name,
                            comment = c.comment,
                            groups = c.groups
                        )
                    }.orEmpty(),
                    suggestions = suggestionsDto?.clients?.map { s ->
                        SuggestedClient(
                            hwaddr = s.hwaddr,
                            macVendor = s.macVendor,
                            lastQueryEpochSec = s.lastQuery,
                            addresses = s.addresses,
                            names = s.names
                        )
                    }.orEmpty()
                )
            )
        }
    }

    override suspend fun addDomain(
        instanceId: String,
        domain: String,
        type: DomainRuleType,
        kind: DomainRuleKind,
        comment: String?,
        groups: List<Int>,
        enabled: Boolean
    ): Result<Unit> {
        val instance = getInstance(instanceId)
            ?: return Result.failure(IllegalStateException("Instancia no encontrada"))
        val cleanDomain = domain.trim()
        if (cleanDomain.isEmpty()) return Result.failure(IllegalArgumentException("Dominio vacío"))

        return sessionManager.executeAuthenticatedWithSession(
            lockKey = instance.id,
            baseUrl = instance.baseUrl,
            allowSelfSignedCerts = instance.allowSelfSignedCerts,
            password = instance.password,
            existingSid = instance.activeSid,
            existingCsrf = instance.activeCsrf,
            existingExpiresAtEpochMs = instance.sidExpiresAtEpochMs,
            onSessionUpdated = { sid, csrf, valSec -> updateStoredSession(instance.id, sid, csrf, valSec) }
        ) { api, sid, csrf ->
            api.addDomains(
                sid = sid,
                type = type.apiValue,
                kind = kind.apiValue,
                request = DomainWriteRequestDto(
                    domain = listOf(cleanDomain),
                    comment = comment?.trim()?.takeIf { it.isNotEmpty() },
                    groups = groups.ifEmpty { listOf(0) },
                    enabled = enabled
                ),
                csrf = csrf
            )
        }.map { }
    }

    override suspend fun updateDomain(
        instanceId: String,
        domain: String,
        type: DomainRuleType,
        kind: DomainRuleKind,
        comment: String?,
        groups: List<Int>,
        enabled: Boolean
    ): Result<Unit> {
        val instance = getInstance(instanceId)
            ?: return Result.failure(IllegalStateException("Instancia no encontrada"))

        return sessionManager.executeAuthenticatedWithSession(
            lockKey = instance.id,
            baseUrl = instance.baseUrl,
            allowSelfSignedCerts = instance.allowSelfSignedCerts,
            password = instance.password,
            existingSid = instance.activeSid,
            existingCsrf = instance.activeCsrf,
            existingExpiresAtEpochMs = instance.sidExpiresAtEpochMs,
            onSessionUpdated = { sid, csrf, valSec -> updateStoredSession(instance.id, sid, csrf, valSec) }
        ) { api, sid, csrf ->
            api.updateDomain(
                sid = sid,
                type = type.apiValue,
                kind = kind.apiValue,
                domain = domain,
                request = DomainUpdateRequestDto(
                    type = type.apiValue,
                    kind = kind.apiValue,
                    comment = comment?.trim().orEmpty(),
                    groups = groups,
                    enabled = enabled
                ),
                csrf = csrf
            )
        }.map { }
    }

    override suspend fun deleteDomain(
        instanceId: String,
        domain: String,
        type: DomainRuleType,
        kind: DomainRuleKind
    ): Result<Unit> {
        val instance = getInstance(instanceId)
            ?: return Result.failure(IllegalStateException("Instancia no encontrada"))

        return sessionManager.executeAuthenticatedUnit(
            lockKey = instance.id,
            baseUrl = instance.baseUrl,
            allowSelfSignedCerts = instance.allowSelfSignedCerts,
            password = instance.password,
            existingSid = instance.activeSid,
            existingCsrf = instance.activeCsrf,
            existingExpiresAtEpochMs = instance.sidExpiresAtEpochMs,
            onSessionUpdated = { sid, csrf, valSec -> updateStoredSession(instance.id, sid, csrf, valSec) }
        ) { api, sid, csrf ->
            api.batchDeleteDomains(
                sid = sid,
                items = listOf(DomainBatchDeleteItemDto(item = domain, type = type.apiValue, kind = kind.apiValue)),
                csrf = csrf
            )
        }
    }

    override suspend fun addList(
        instanceId: String,
        address: String,
        type: AdlistType,
        comment: String?,
        groups: List<Int>,
        enabled: Boolean
    ): Result<Unit> {
        val instance = getInstance(instanceId)
            ?: return Result.failure(IllegalStateException("Instancia no encontrada"))
        val cleanAddress = address.trim()
        if (cleanAddress.isEmpty()) return Result.failure(IllegalArgumentException("URL de lista vacía"))

        return sessionManager.executeAuthenticatedWithSession(
            lockKey = instance.id,
            baseUrl = instance.baseUrl,
            allowSelfSignedCerts = instance.allowSelfSignedCerts,
            password = instance.password,
            existingSid = instance.activeSid,
            existingCsrf = instance.activeCsrf,
            existingExpiresAtEpochMs = instance.sidExpiresAtEpochMs,
            onSessionUpdated = { sid, csrf, valSec -> updateStoredSession(instance.id, sid, csrf, valSec) }
        ) { api, sid, csrf ->
            api.addList(
                sid = sid,
                type = type.apiValue,
                request = ListCreateRequestDto(
                    address = cleanAddress,
                    comment = comment?.trim()?.takeIf { it.isNotEmpty() },
                    groups = groups.ifEmpty { listOf(0) },
                    enabled = enabled
                ),
                csrf = csrf
            )
        }.map { }
    }

    override suspend fun updateList(
        instanceId: String,
        address: String,
        type: AdlistType,
        comment: String?,
        groups: List<Int>,
        enabled: Boolean
    ): Result<Unit> {
        val instance = getInstance(instanceId)
            ?: return Result.failure(IllegalStateException("Instancia no encontrada"))

        return sessionManager.executeAuthenticatedWithSession(
            lockKey = instance.id,
            baseUrl = instance.baseUrl,
            allowSelfSignedCerts = instance.allowSelfSignedCerts,
            password = instance.password,
            existingSid = instance.activeSid,
            existingCsrf = instance.activeCsrf,
            existingExpiresAtEpochMs = instance.sidExpiresAtEpochMs,
            onSessionUpdated = { sid, csrf, valSec -> updateStoredSession(instance.id, sid, csrf, valSec) }
        ) { api, sid, csrf ->
            api.updateList(
                sid = sid,
                encodedAddress = address,
                type = type.apiValue,
                request = ListUpdateRequestDto(
                    comment = comment?.trim().orEmpty(),
                    type = type.apiValue,
                    groups = groups,
                    enabled = enabled
                ),
                csrf = csrf
            )
        }.map { }
    }

    override suspend fun deleteList(
        instanceId: String,
        address: String,
        type: AdlistType
    ): Result<Unit> {
        val instance = getInstance(instanceId)
            ?: return Result.failure(IllegalStateException("Instancia no encontrada"))

        return sessionManager.executeAuthenticatedUnit(
            lockKey = instance.id,
            baseUrl = instance.baseUrl,
            allowSelfSignedCerts = instance.allowSelfSignedCerts,
            password = instance.password,
            existingSid = instance.activeSid,
            existingCsrf = instance.activeCsrf,
            existingExpiresAtEpochMs = instance.sidExpiresAtEpochMs,
            onSessionUpdated = { sid, csrf, valSec -> updateStoredSession(instance.id, sid, csrf, valSec) }
        ) { api, sid, csrf ->
            api.batchDeleteLists(
                sid = sid,
                items = listOf(ListBatchDeleteItemDto(item = address, type = type.apiValue)),
                csrf = csrf
            )
        }
    }

    override suspend fun addGroup(
        instanceId: String,
        name: String,
        comment: String?,
        enabled: Boolean
    ): Result<Unit> {
        val instance = getInstance(instanceId)
            ?: return Result.failure(IllegalStateException("Instancia no encontrada"))
        val cleanName = name.trim()
        if (cleanName.isEmpty()) return Result.failure(IllegalArgumentException("Nombre de grupo vacío"))

        return sessionManager.executeAuthenticatedWithSession(
            lockKey = instance.id,
            baseUrl = instance.baseUrl,
            allowSelfSignedCerts = instance.allowSelfSignedCerts,
            password = instance.password,
            existingSid = instance.activeSid,
            existingCsrf = instance.activeCsrf,
            existingExpiresAtEpochMs = instance.sidExpiresAtEpochMs,
            onSessionUpdated = { sid, csrf, valSec -> updateStoredSession(instance.id, sid, csrf, valSec) }
        ) { api, sid, csrf ->
            api.addGroup(
                sid = sid,
                request = GroupWriteRequestDto(
                    name = cleanName,
                    comment = comment?.trim()?.takeIf { it.isNotEmpty() },
                    enabled = enabled
                ),
                csrf = csrf
            )
        }.map { }
    }

    override suspend fun updateGroup(
        instanceId: String,
        originalName: String,
        newName: String,
        comment: String?,
        enabled: Boolean
    ): Result<Unit> {
        val instance = getInstance(instanceId)
            ?: return Result.failure(IllegalStateException("Instancia no encontrada"))
        val cleanName = newName.trim()
        if (cleanName.isEmpty()) return Result.failure(IllegalArgumentException("Nombre de grupo vacío"))

        return sessionManager.executeAuthenticatedWithSession(
            lockKey = instance.id,
            baseUrl = instance.baseUrl,
            allowSelfSignedCerts = instance.allowSelfSignedCerts,
            password = instance.password,
            existingSid = instance.activeSid,
            existingCsrf = instance.activeCsrf,
            existingExpiresAtEpochMs = instance.sidExpiresAtEpochMs,
            onSessionUpdated = { sid, csrf, valSec -> updateStoredSession(instance.id, sid, csrf, valSec) }
        ) { api, sid, csrf ->
            api.updateGroup(
                sid = sid,
                name = originalName,
                request = GroupWriteRequestDto(
                    name = cleanName,
                    comment = comment?.trim().orEmpty(),
                    enabled = enabled
                ),
                csrf = csrf
            )
        }.map { }
    }

    override suspend fun deleteGroup(instanceId: String, name: String): Result<Unit> {
        val instance = getInstance(instanceId)
            ?: return Result.failure(IllegalStateException("Instancia no encontrada"))

        return sessionManager.executeAuthenticatedUnit(
            lockKey = instance.id,
            baseUrl = instance.baseUrl,
            allowSelfSignedCerts = instance.allowSelfSignedCerts,
            password = instance.password,
            existingSid = instance.activeSid,
            existingCsrf = instance.activeCsrf,
            existingExpiresAtEpochMs = instance.sidExpiresAtEpochMs,
            onSessionUpdated = { sid, csrf, valSec -> updateStoredSession(instance.id, sid, csrf, valSec) }
        ) { api, sid, csrf ->
            api.batchDeleteGroups(
                sid = sid,
                items = listOf(SimpleBatchDeleteItemDto(item = name)),
                csrf = csrf
            )
        }
    }

    override suspend fun addClient(
        instanceId: String,
        client: String,
        comment: String?,
        groups: List<Int>
    ): Result<Unit> {
        val instance = getInstance(instanceId)
            ?: return Result.failure(IllegalStateException("Instancia no encontrada"))
        val cleanClient = client.trim()
        if (cleanClient.isEmpty()) return Result.failure(IllegalArgumentException("Identificador de cliente vacío"))

        return sessionManager.executeAuthenticatedWithSession(
            lockKey = instance.id,
            baseUrl = instance.baseUrl,
            allowSelfSignedCerts = instance.allowSelfSignedCerts,
            password = instance.password,
            existingSid = instance.activeSid,
            existingCsrf = instance.activeCsrf,
            existingExpiresAtEpochMs = instance.sidExpiresAtEpochMs,
            onSessionUpdated = { sid, csrf, valSec -> updateStoredSession(instance.id, sid, csrf, valSec) }
        ) { api, sid, csrf ->
            api.addClient(
                sid = sid,
                request = ClientCreateRequestDto(
                    client = cleanClient,
                    comment = comment?.trim()?.takeIf { it.isNotEmpty() },
                    groups = groups.ifEmpty { listOf(0) }
                ),
                csrf = csrf
            )
        }.map { }
    }

    override suspend fun updateClient(
        instanceId: String,
        client: String,
        comment: String?,
        groups: List<Int>
    ): Result<Unit> {
        val instance = getInstance(instanceId)
            ?: return Result.failure(IllegalStateException("Instancia no encontrada"))

        return sessionManager.executeAuthenticatedWithSession(
            lockKey = instance.id,
            baseUrl = instance.baseUrl,
            allowSelfSignedCerts = instance.allowSelfSignedCerts,
            password = instance.password,
            existingSid = instance.activeSid,
            existingCsrf = instance.activeCsrf,
            existingExpiresAtEpochMs = instance.sidExpiresAtEpochMs,
            onSessionUpdated = { sid, csrf, valSec -> updateStoredSession(instance.id, sid, csrf, valSec) }
        ) { api, sid, csrf ->
            api.updateClient(
                sid = sid,
                client = client,
                request = ClientUpdateRequestDto(
                    comment = comment?.trim().orEmpty(),
                    groups = groups
                ),
                csrf = csrf
            )
        }.map { }
    }

    override suspend fun deleteClient(instanceId: String, client: String): Result<Unit> {
        val instance = getInstance(instanceId)
            ?: return Result.failure(IllegalStateException("Instancia no encontrada"))

        return sessionManager.executeAuthenticatedUnit(
            lockKey = instance.id,
            baseUrl = instance.baseUrl,
            allowSelfSignedCerts = instance.allowSelfSignedCerts,
            password = instance.password,
            existingSid = instance.activeSid,
            existingCsrf = instance.activeCsrf,
            existingExpiresAtEpochMs = instance.sidExpiresAtEpochMs,
            onSessionUpdated = { sid, csrf, valSec -> updateStoredSession(instance.id, sid, csrf, valSec) }
        ) { api, sid, csrf ->
            api.batchDeleteClients(
                sid = sid,
                items = listOf(SimpleBatchDeleteItemDto(item = client)),
                csrf = csrf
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
