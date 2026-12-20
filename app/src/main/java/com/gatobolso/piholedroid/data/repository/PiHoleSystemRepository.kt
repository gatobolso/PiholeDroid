package com.gatobolso.piholedroid.data.repository

import com.gatobolso.piholedroid.data.local.InstancesDataStore
import com.gatobolso.piholedroid.data.remote.PiHoleHttpClientFactory
import com.gatobolso.piholedroid.data.remote.PiHoleSessionException
import com.gatobolso.piholedroid.data.remote.PiHoleSessionManager
import com.gatobolso.piholedroid.data.remote.SessionOutcome
import com.gatobolso.piholedroid.data.remote.dto.ConfigPatchRequestDto
import com.gatobolso.piholedroid.data.remote.dto.DhcpConfigPatchDto
import com.gatobolso.piholedroid.data.remote.dto.DnsConfigPatchDto
import com.gatobolso.piholedroid.data.remote.dto.MiscConfigPatchDto
import com.gatobolso.piholedroid.data.remote.dto.PiHoleConfigPatchDto
import com.gatobolso.piholedroid.data.remote.dto.WebserverApiConfigPatchDto
import com.gatobolso.piholedroid.data.remote.dto.WebserverConfigPatchDto
import com.gatobolso.piholedroid.domain.model.CnameRecord
import com.gatobolso.piholedroid.domain.model.DhcpLease
import com.gatobolso.piholedroid.domain.model.DhcpServerMetrics
import com.gatobolso.piholedroid.domain.model.DiagnosisMessage
import com.gatobolso.piholedroid.domain.model.DnsCacheEntryStat
import com.gatobolso.piholedroid.domain.model.DnsCacheMetrics
import com.gatobolso.piholedroid.domain.model.DnsReplyMetrics
import com.gatobolso.piholedroid.domain.model.ListSearchDomainHit
import com.gatobolso.piholedroid.domain.model.ListSearchGravityHit
import com.gatobolso.piholedroid.domain.model.ListSearchResult
import com.gatobolso.piholedroid.domain.model.LocalDnsHostRecord
import com.gatobolso.piholedroid.domain.model.NetworkDevice
import com.gatobolso.piholedroid.domain.model.NetworkDeviceAddress
import com.gatobolso.piholedroid.domain.model.NetworkInterfaceAddressInfo
import com.gatobolso.piholedroid.domain.model.NetworkInterfaceInfo
import com.gatobolso.piholedroid.domain.model.PiHoleCoreSettings
import com.gatobolso.piholedroid.domain.model.PiHoleInstance
import com.gatobolso.piholedroid.domain.model.SystemOverviewSnapshot
import com.gatobolso.piholedroid.domain.model.SystemRuntimeSummary
import com.gatobolso.piholedroid.domain.repository.SystemRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody

class PiHoleSystemRepository(
    private val dataStore: InstancesDataStore,
    private val clientFactory: PiHoleHttpClientFactory,
    private val sessionManager: PiHoleSessionManager
) : SystemRepository {

    override suspend fun loadOverview(instanceId: String): Result<SystemOverviewSnapshot> {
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
            val configDeferred = async {
                sessionManager.executeAuthenticated(
                    lockKey = instance.id,
                    baseUrl = instance.baseUrl,
                    allowSelfSignedCerts = instance.allowSelfSignedCerts,
                    password = instance.password,
                    existingSid = sid,
                    existingCsrf = sessionOutcome.csrf,
                    existingExpiresAtEpochMs = instance.sidExpiresAtEpochMs,
                    onSessionUpdated = { newSid, newCsrf, valSec ->
                        updateStoredSession(instance.id, newSid, newCsrf, valSec)
                    }
                ) { client, activeSid -> client.getConfig(activeSid) }
            }
            val leasesDeferred = async { runCatching { api.getDhcpLeases(sid) } }
            val devicesDeferred = async { runCatching { api.getNetworkDevices(sid) } }
            val messagesDeferred = async { runCatching { api.getInfoMessages(sid) } }
            val systemInfoDeferred = async { runCatching { api.getSystemInfo(sid) } }
            val versionDeferred = async { runCatching { api.getVersion(sid) } }
            val hostInfoDeferred = async { runCatching { api.getHostInfo(sid) } }
            val ftlInfoDeferred = async { runCatching { api.getFtlInfo(sid) } }
            val metricsDeferred = async { runCatching { api.getInfoMetrics(sid) } }
            val gatewayDeferred = async { runCatching { api.getNetworkGateway(sid) } }

            val configResult = configDeferred.await()
            if (configResult.isFailure) {
                return@coroutineScope Result.failure(
                    configResult.exceptionOrNull() ?: IllegalStateException("Error al leer configuración")
                )
            }

            val config = configResult.getOrThrow().config
            val leasesDto = leasesDeferred.await().getOrNull()?.body()
            val devicesDto = devicesDeferred.await().getOrNull()?.body()
            val messagesDto = messagesDeferred.await().getOrNull()?.body()
            val sysMetrics = systemInfoDeferred.await().getOrNull()?.body()?.system
            val versionDto = versionDeferred.await().getOrNull()?.body()?.version
            val hostDto = hostInfoDeferred.await().getOrNull()?.body()?.host
            val ftlDto = ftlInfoDeferred.await().getOrNull()?.body()?.ftl
            val metricsDto = metricsDeferred.await().getOrNull()?.body()?.metrics
            val gatewayDto = gatewayDeferred.await().getOrNull()?.body()

            val localHosts = config?.dns?.hosts.orEmpty().mapNotNull { parseHostRecord(it) }
            val cnameRecords = config?.dns?.cnameRecords.orEmpty().mapNotNull { parseCnameRecord(it) }
            val ipv4Gateway = gatewayDto?.gateway?.firstOrNull { it.family.equals("inet", ignoreCase = true) }
            val ipv6Gateway = gatewayDto?.gateway?.firstOrNull { it.family.equals("inet6", ignoreCase = true) }

            val domainElement = config?.dns?.domain
            val parsedDomainName: String
            val parsedDomainLocal: Boolean
            val parsedDomainIsObject: Boolean
            when (domainElement) {
                is JsonObject -> {
                    parsedDomainName = domainElement["name"]?.jsonPrimitive?.contentOrNull.orEmpty().ifBlank { "lan" }
                    parsedDomainLocal = domainElement["local"]?.jsonPrimitive?.booleanOrNull ?: true
                    parsedDomainIsObject = true
                }
                is JsonPrimitive -> {
                    parsedDomainName = domainElement.contentOrNull.orEmpty()
                    parsedDomainLocal = true
                    parsedDomainIsObject = false
                }
                else -> {
                    parsedDomainName = "lan"
                    parsedDomainLocal = true
                    parsedDomainIsObject = true
                }
            }

            val settings = PiHoleCoreSettings(
                upstreams = config?.dns?.upstreams.orEmpty(),
                dnssec = config?.dns?.dnssec ?: false,
                queryLogging = config?.dns?.queryLogging ?: true,
                privacyLevel = config?.misc?.privacyLevel ?: 0,
                dhcpActive = config?.dhcp?.active ?: false,
                dhcpStart = config?.dhcp?.start.orEmpty(),
                dhcpEnd = config?.dhcp?.end.orEmpty(),
                dhcpRouter = config?.dhcp?.router.orEmpty(),
                dhcpLeaseTime = config?.dhcp?.leaseTime.orEmpty(),
                appSudo = config?.webserver?.api?.appSudo ?: false,
                listeningMode = config?.dns?.listeningMode?.takeIf { it.isNotBlank() } ?: "LOCAL",
                dnsInterface = config?.dns?.iface?.takeIf { it.isNotBlank() }
                    ?: ipv4Gateway?.iface.orEmpty(),
                domainName = parsedDomainName,
                domainLocal = parsedDomainLocal,
                domainIsObject = parsedDomainIsObject,
                expandHosts = config?.dns?.expandHosts ?: false,
                domainNeeded = config?.dns?.domainNeeded ?: false,
                bogusPriv = config?.dns?.bogusPriv ?: true,
                dhcpNetmask = config?.dhcp?.netmask.orEmpty(),
                dhcpIpv6 = config?.dhcp?.ipv6 ?: false,
                dhcpRapidCommit = config?.dhcp?.rapidCommit ?: false,
                dhcpMultiDns = config?.dhcp?.multiDNS ?: false,
                dhcpIgnoreUnknownClients = config?.dhcp?.ignoreUnknownClients ?: false,
                dhcpHosts = config?.dhcp?.hosts.orEmpty()
            )

            val ftlUptimeSec = ftlDto?.uptime?.let { raw ->
                val sysUp = sysMetrics?.uptime
                if (sysUp != null && sysUp > 0L && raw > sysUp * 10.0) {
                    (raw / 1000.0).toLong()
                } else {
                    raw.toLong()
                }
            }

            val runtime = SystemRuntimeSummary(
                hostname = hostDto?.uname?.nodename,
                kernelSysname = hostDto?.uname?.sysname,
                kernelRelease = hostDto?.uname?.release,
                kernelVersion = hostDto?.uname?.version,
                machine = hostDto?.uname?.machine,
                uptimeSeconds = sysMetrics?.uptime,
                cpuCores = sysMetrics?.cpu?.nprocs,
                cpuPercent = sysMetrics?.cpu?.percentCpu,
                cpuProcesses = sysMetrics?.procs,
                ftlCpuPercent = sysMetrics?.ftl?.percentCpu ?: ftlDto?.percentCpu,
                loadAverages = sysMetrics?.cpu?.load?.raw.orEmpty(),
                memoryUsedPercent = sysMetrics?.memory?.ram?.percentUsed,
                memoryUsedBytes = sysMetrics?.memory?.ram?.used,
                memoryTotalBytes = sysMetrics?.memory?.ram?.total,
                ftlMemoryPercent = sysMetrics?.ftl?.percentMem ?: ftlDto?.percentMem,
                swapUsedPercent = sysMetrics?.memory?.swap?.percentUsed,
                swapUsedBytes = sysMetrics?.memory?.swap?.used,
                swapTotalBytes = sysMetrics?.memory?.swap?.total,
                ftlPid = ftlDto?.pid,
                ftlUptimeSeconds = ftlUptimeSec,
                primaryIpv4 = ipv4Gateway?.local?.firstOrNull(),
                primaryIpv4Interface = ipv4Gateway?.iface,
                primaryIpv6 = ipv6Gateway?.local?.firstOrNull(),
                primaryIpv6Interface = ipv6Gateway?.iface,
                coreVersion = versionDto?.core?.local?.version,
                webVersion = versionDto?.web?.local?.version,
                ftlVersion = versionDto?.ftl?.local?.version
            )

            val dnsCacheMetrics = metricsDto?.dns?.cache?.let { cache ->
                DnsCacheMetrics(
                    size = cache.size,
                    inserted = cache.inserted,
                    evicted = cache.evicted,
                    expired = cache.expired,
                    immortal = cache.immortal,
                    entries = cache.content.map { entry ->
                        DnsCacheEntryStat(
                            name = entry.name.ifBlank { "TYPE_${entry.type}" },
                            valid = entry.count?.valid ?: 0L,
                            stale = entry.count?.stale ?: 0L
                        )
                    }
                )
            }

            val dnsReplyMetrics = metricsDto?.dns?.replies?.let { r ->
                DnsReplyMetrics(
                    local = r.local,
                    forwarded = r.forwarded,
                    optimized = r.optimized,
                    unanswered = r.unanswered,
                    auth = r.auth,
                    sum = r.sum
                )
            }

            val dhcpServerMetrics = metricsDto?.dhcp?.let { d ->
                DhcpServerMetrics(
                    discover = d.discover,
                    offer = d.offer,
                    request = d.request,
                    ack = d.ack,
                    nak = d.nak,
                    decline = d.decline,
                    inform = d.inform,
                    release = d.release,
                    noanswer = d.noanswer,
                    bootp = d.bootp,
                    pxe = d.pxe,
                    allocated4 = d.leases?.allocated4 ?: 0L,
                    pruned4 = d.leases?.pruned4 ?: 0L,
                    allocated6 = d.leases?.allocated6 ?: 0L,
                    pruned6 = d.leases?.pruned6 ?: 0L
                )
            }

            Result.success(
                SystemOverviewSnapshot(
                    localHosts = localHosts,
                    cnameRecords = cnameRecords,
                    dhcpLeases = leasesDto?.leases?.map { l ->
                        DhcpLease(
                            ip = l.ip,
                            hostname = l.name,
                            macAddress = l.hwaddr,
                            clientId = l.clientid,
                            expiresEpochSec = l.expires
                        )
                    }.orEmpty(),
                    networkDevices = devicesDto?.devices?.map { d ->
                        NetworkDevice(
                            id = d.id,
                            macAddress = d.hwaddr,
                            vendor = d.macVendor,
                            firstSeenEpochSec = d.firstSeen,
                            lastQueryEpochSec = d.lastQuery,
                            ips = d.ips.map { NetworkDeviceAddress(it.ip, it.name) }
                        )
                    }.orEmpty(),
                    diagnosisMessages = messagesDto?.messages?.map { m ->
                        DiagnosisMessage(
                            id = m.id,
                            timestampEpochSec = m.timestamp,
                            type = m.type,
                            message = m.plain.ifBlank { stripHtml(m.html.orEmpty()) }
                        )
                    }.orEmpty(),
                    settings = settings,
                    runtime = runtime,
                    dnsCacheMetrics = dnsCacheMetrics,
                    dnsReplyMetrics = dnsReplyMetrics,
                    dhcpServerMetrics = dhcpServerMetrics
                )
            )
        }
    }

    override suspend fun loadNetworkInterfaces(instanceId: String): Result<List<NetworkInterfaceInfo>> {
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
        ) { api, sid, _ ->
            api.getNetworkInterfaces(sid = sid, detailed = true)
        }.map { dto ->
            dto.interfaces.map { iface ->
                NetworkInterfaceInfo(
                    name = iface.name,
                    type = iface.type,
                    state = iface.state,
                    carrier = iface.carrier,
                    speedMbps = iface.speed,
                    macAddress = iface.address,
                    flags = iface.flags,
                    addresses = iface.addresses.mapNotNull(::parseInterfaceAddress),
                    rxBytes = extractStatBytes(iface.stats, "rx_bytes"),
                    txBytes = extractStatBytes(iface.stats, "tx_bytes")
                )
            }
        }
    }

    override suspend fun searchLists(
        instanceId: String,
        domain: String,
        partial: Boolean
    ): Result<ListSearchResult> {
        val clean = domain.trim()
        if (clean.isEmpty()) {
            return Result.failure(IllegalArgumentException("Introduce un dominio para buscar"))
        }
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
        ) { api, sid, _ ->
            api.searchLists(sid = sid, domain = clean, maxResults = 50, partial = partial)
        }.map { dto ->
            val domains = dto.search?.domains.orEmpty().map { d ->
                ListSearchDomainHit(
                    id = d.id,
                    domain = d.domain,
                    type = d.type,
                    kind = d.kind,
                    enabled = d.enabled,
                    comment = d.comment
                )
            }
            val gravity = dto.search?.gravity.orEmpty().mapNotNull { obj ->
                val hitDomain = obj["domain"]?.jsonPrimitive?.content ?: clean
                val listId = (obj["list_id"] ?: obj["id"])?.jsonPrimitive?.longOrNull
                val address = (obj["address"] ?: obj["url"])?.jsonPrimitive?.content
                val comment = obj["comment"]?.jsonPrimitive?.content
                val enabled = obj["enabled"]?.jsonPrimitive?.booleanOrNull ?: true
                if (hitDomain.isBlank() && address.isNullOrBlank()) null
                else ListSearchGravityHit(
                    domain = hitDomain,
                    listId = listId,
                    listAddress = address,
                    comment = comment,
                    enabled = enabled
                )
            }
            ListSearchResult(
                query = clean,
                domainHits = domains,
                gravityHits = gravity
            )
        }
    }

    override suspend fun addLocalHost(instanceId: String, ip: String, domain: String): Result<Unit> {
        val cleanIp = ip.trim()
        val cleanDomain = domain.trim()
        if (cleanIp.isEmpty() || cleanDomain.isEmpty()) {
            return Result.failure(IllegalArgumentException("IP y dominio son obligatorios"))
        }
        val entry = "$cleanIp $cleanDomain"
        return executeUnit(instanceId) { api, sid, csrf ->
            api.addLocalDnsHost(sid = sid, entry = entry, csrf = csrf)
        }
    }

    override suspend fun deleteLocalHost(instanceId: String, rawEntry: String): Result<Unit> =
        executeUnit(instanceId) { api, sid, csrf ->
            api.deleteLocalDnsHost(sid = sid, entry = rawEntry, csrf = csrf)
        }

    override suspend fun addCnameRecord(
        instanceId: String,
        cname: String,
        target: String,
        ttl: Int?
    ): Result<Unit> {
        val cleanCname = cname.trim()
        val cleanTarget = target.trim()
        if (cleanCname.isEmpty() || cleanTarget.isEmpty()) {
            return Result.failure(IllegalArgumentException("CNAME y destino son obligatorios"))
        }
        val entry = if (ttl != null && ttl > 0) {
            "$cleanCname,$cleanTarget,$ttl"
        } else {
            "$cleanCname,$cleanTarget"
        }
        return executeUnit(instanceId) { api, sid, csrf ->
            api.addCnameRecord(sid = sid, entry = entry, csrf = csrf)
        }
    }

    override suspend fun deleteCnameRecord(instanceId: String, rawEntry: String): Result<Unit> =
        executeUnit(instanceId) { api, sid, csrf ->
            api.deleteCnameRecord(sid = sid, entry = rawEntry, csrf = csrf)
        }

    override suspend fun deleteDhcpLease(instanceId: String, ip: String): Result<Unit> =
        executeUnit(instanceId) { api, sid, csrf ->
            api.deleteDhcpLease(sid = sid, ip = ip, csrf = csrf)
        }

    override suspend fun deleteNetworkDevice(instanceId: String, deviceId: Long): Result<Unit> =
        executeUnit(instanceId) { api, sid, csrf ->
            api.deleteNetworkDevice(sid = sid, deviceId = deviceId, csrf = csrf)
        }

    override suspend fun dismissDiagnosisMessage(instanceId: String, messageId: Long): Result<Unit> =
        executeUnit(instanceId) { api, sid, csrf ->
            api.deleteInfoMessage(sid = sid, messageId = messageId, csrf = csrf)
        }

    override suspend fun runGravity(instanceId: String): Result<String> {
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
            useLongTimeout = true,
            onSessionUpdated = { sid, csrf, valSec -> updateStoredSession(instance.id, sid, csrf, valSec) }
        ) { api, sid, csrf ->
            api.runGravity(sid = sid, csrf = csrf)
        }.mapCatching { body ->
            withContext(Dispatchers.IO) {
                body.use { cleanAnsi(it.string()) }
            }
        }
    }

    override suspend fun restartDns(instanceId: String): Result<Unit> {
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
            api.restartDns(sid = sid, csrf = csrf)
        }.map { }
    }

    override suspend fun flushLogs(instanceId: String): Result<Unit> {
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
            api.flushLogs(sid = sid, csrf = csrf)
        }.map { }
    }

    override suspend fun flushNetworkTable(instanceId: String): Result<Unit> {
        val instance = getInstance(instanceId)
            ?: return Result.failure(IllegalStateException("Instancia no encontrada"))

        val primary = sessionManager.executeAuthenticatedWithSession(
            lockKey = instance.id,
            baseUrl = instance.baseUrl,
            allowSelfSignedCerts = instance.allowSelfSignedCerts,
            password = instance.password,
            existingSid = instance.activeSid,
            existingCsrf = instance.activeCsrf,
            existingExpiresAtEpochMs = instance.sidExpiresAtEpochMs,
            onSessionUpdated = { sid, csrf, valSec -> updateStoredSession(instance.id, sid, csrf, valSec) }
        ) { api, sid, csrf ->
            api.flushNetwork(sid = sid, csrf = csrf)
        }
        if (primary.isSuccess) return Result.success(Unit)

        val msg = primary.exceptionOrNull()?.message.orEmpty()
        if (!msg.contains("404")) {
            return Result.failure(primary.exceptionOrNull() ?: IllegalStateException("Error al limpiar tabla de red"))
        }

        // Legacy FTL v6.0-v6.2 fallback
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
            api.flushArpLegacy(sid = sid, csrf = csrf)
        }.map { }
    }

    override suspend fun exportTeleporter(instanceId: String): Result<ByteArray> {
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
            useLongTimeout = true,
            onSessionUpdated = { sid, csrf, valSec -> updateStoredSession(instance.id, sid, csrf, valSec) }
        ) { api, sid, _ ->
            api.exportTeleporter(sid = sid)
        }.mapCatching { body ->
            withContext(Dispatchers.IO) {
                body.use { it.bytes() }
            }
        }
    }

    override suspend fun importTeleporter(
        instanceId: String,
        fileName: String,
        bytes: ByteArray
    ): Result<String> {
        val instance = getInstance(instanceId)
            ?: return Result.failure(IllegalStateException("Instancia no encontrada"))
        val mediaType = if (fileName.endsWith(".tar.gz", ignoreCase = true) ||
            fileName.endsWith(".tgz", ignoreCase = true)
        ) {
            "application/gzip".toMediaType()
        } else {
            "application/zip".toMediaType()
        }
        val part = MultipartBody.Part.createFormData(
            name = "file",
            filename = fileName,
            body = bytes.toRequestBody(mediaType)
        )
        return sessionManager.executeAuthenticatedWithSession(
            lockKey = instance.id,
            baseUrl = instance.baseUrl,
            allowSelfSignedCerts = instance.allowSelfSignedCerts,
            password = instance.password,
            existingSid = instance.activeSid,
            existingCsrf = instance.activeCsrf,
            existingExpiresAtEpochMs = instance.sidExpiresAtEpochMs,
            useLongTimeout = true,
            onSessionUpdated = { sid, csrf, valSec -> updateStoredSession(instance.id, sid, csrf, valSec) }
        ) { api, sid, csrf ->
            api.importTeleporter(sid = sid, file = part, csrf = csrf)
        }.map {
            "Copia Teleporter restaurada correctamente"
        }
    }

    override suspend fun updateCoreSettings(
        instanceId: String,
        previous: PiHoleCoreSettings,
        updated: PiHoleCoreSettings
    ): Result<Unit> {
        val instance = getInstance(instanceId)
            ?: return Result.failure(IllegalStateException("Instancia no encontrada"))

        val domainChanged = previous.domainName != updated.domainName ||
            previous.domainLocal != updated.domainLocal
        val dnsPatch = if (
            previous.upstreams != updated.upstreams ||
            previous.dnssec != updated.dnssec ||
            previous.queryLogging != updated.queryLogging ||
            previous.listeningMode != updated.listeningMode ||
            domainChanged ||
            previous.expandHosts != updated.expandHosts ||
            previous.domainNeeded != updated.domainNeeded ||
            previous.bogusPriv != updated.bogusPriv
        ) {
            val domainPayload: JsonElement? = if (domainChanged) {
                if (updated.domainIsObject) {
                    buildJsonObject {
                        put("name", updated.domainName)
                        put("local", updated.domainLocal)
                    }
                } else {
                    JsonPrimitive(updated.domainName)
                }
            } else {
                null
            }
            DnsConfigPatchDto(
                upstreams = updated.upstreams.takeIf { it != previous.upstreams },
                dnssec = updated.dnssec.takeIf { it != previous.dnssec },
                queryLogging = updated.queryLogging.takeIf { it != previous.queryLogging },
                listeningMode = updated.listeningMode.takeIf { it != previous.listeningMode },
                domain = domainPayload,
                expandHosts = updated.expandHosts.takeIf { it != previous.expandHosts },
                domainNeeded = updated.domainNeeded.takeIf { it != previous.domainNeeded },
                bogusPriv = updated.bogusPriv.takeIf { it != previous.bogusPriv }
            )
        } else {
            null
        }

        val dhcpPatch = if (
            previous.dhcpActive != updated.dhcpActive ||
            previous.dhcpStart != updated.dhcpStart ||
            previous.dhcpEnd != updated.dhcpEnd ||
            previous.dhcpRouter != updated.dhcpRouter ||
            previous.dhcpNetmask != updated.dhcpNetmask ||
            previous.dhcpLeaseTime != updated.dhcpLeaseTime ||
            previous.dhcpIpv6 != updated.dhcpIpv6 ||
            previous.dhcpRapidCommit != updated.dhcpRapidCommit ||
            previous.dhcpMultiDns != updated.dhcpMultiDns ||
            previous.dhcpIgnoreUnknownClients != updated.dhcpIgnoreUnknownClients ||
            previous.dhcpHosts != updated.dhcpHosts
        ) {
            DhcpConfigPatchDto(
                active = updated.dhcpActive.takeIf { it != previous.dhcpActive },
                start = updated.dhcpStart.takeIf { it != previous.dhcpStart },
                end = updated.dhcpEnd.takeIf { it != previous.dhcpEnd },
                router = updated.dhcpRouter.takeIf { it != previous.dhcpRouter },
                netmask = updated.dhcpNetmask.takeIf { it != previous.dhcpNetmask },
                leaseTime = updated.dhcpLeaseTime.takeIf { it != previous.dhcpLeaseTime },
                ipv6 = updated.dhcpIpv6.takeIf { it != previous.dhcpIpv6 },
                rapidCommit = updated.dhcpRapidCommit.takeIf { it != previous.dhcpRapidCommit },
                multiDNS = updated.dhcpMultiDns.takeIf { it != previous.dhcpMultiDns },
                ignoreUnknownClients = updated.dhcpIgnoreUnknownClients.takeIf { it != previous.dhcpIgnoreUnknownClients },
                hosts = updated.dhcpHosts.takeIf { it != previous.dhcpHosts }
            )
        } else {
            null
        }

        val miscPatch = if (previous.privacyLevel != updated.privacyLevel) {
            MiscConfigPatchDto(privacyLevel = updated.privacyLevel)
        } else {
            null
        }

        val webserverPatch = if (previous.appSudo != updated.appSudo) {
            WebserverConfigPatchDto(
                api = WebserverApiConfigPatchDto(appSudo = updated.appSudo)
            )
        } else {
            null
        }

        if (dnsPatch == null && dhcpPatch == null && miscPatch == null && webserverPatch == null) {
            return Result.success(Unit)
        }

        val patch = ConfigPatchRequestDto(
            config = PiHoleConfigPatchDto(
                dns = dnsPatch,
                dhcp = dhcpPatch,
                webserver = webserverPatch,
                misc = miscPatch
            )
        )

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
            api.patchConfig(sid = sid, request = patch, csrf = csrf)
        }.map { }
    }

    private suspend fun executeUnit(
        instanceId: String,
        call: suspend (api: com.gatobolso.piholedroid.data.remote.PiHoleV6Api, sid: String?, csrf: String?) -> retrofit2.Response<Unit>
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
            onSessionUpdated = { sid, csrf, valSec -> updateStoredSession(instance.id, sid, csrf, valSec) },
            call = call
        )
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

    private fun parseHostRecord(raw: String): LocalDnsHostRecord? {
        val parts = raw.trim().split(Regex("\\s+"), limit = 2)
        if (parts.size < 2) return null
        return LocalDnsHostRecord(rawEntry = raw, ip = parts[0], domain = parts[1])
    }

    private fun parseCnameRecord(raw: String): CnameRecord? {
        val parts = raw.split(",").map { it.trim() }
        if (parts.size < 2) return null
        return CnameRecord(
            rawEntry = raw,
            cname = parts[0],
            target = parts[1],
            ttl = parts.getOrNull(2)?.toIntOrNull()
        )
    }

    private fun cleanAnsi(raw: String): String =
        raw.replace(Regex("\u001B\\[[;\\d]*[ -/]*[@-~]"), "")

    private fun stripHtml(raw: String): String =
        raw.replace(Regex("<[^>]*>"), " ").replace(Regex("\\s+"), " ").trim()

    private fun parseInterfaceAddress(element: JsonElement): NetworkInterfaceAddressInfo? {
        return when (element) {
            is JsonPrimitive -> element.content.takeIf { it.isNotBlank() }?.let {
                NetworkInterfaceAddressInfo(address = it)
            }
            is JsonObject -> {
                val addr = element["address"]?.jsonPrimitive?.content ?: return null
                val family = element["family"]?.jsonPrimitive?.content
                val prefix = element["prefixlen"]?.jsonPrimitive?.intOrNull
                NetworkInterfaceAddressInfo(address = addr, family = family, prefixLength = prefix)
            }
            else -> null
        }
    }

    private fun extractStatBytes(stats: JsonObject?, key: String): Long? {
        val el = stats?.get(key) ?: return null
        return when (el) {
            is JsonPrimitive -> el.longOrNull
            is JsonObject -> el["value"]?.jsonPrimitive?.longOrNull
            else -> null
        }
    }
}
