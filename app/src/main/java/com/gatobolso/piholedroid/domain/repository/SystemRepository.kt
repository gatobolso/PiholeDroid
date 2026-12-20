package com.gatobolso.piholedroid.domain.repository

import com.gatobolso.piholedroid.domain.model.ListSearchResult
import com.gatobolso.piholedroid.domain.model.NetworkInterfaceInfo
import com.gatobolso.piholedroid.domain.model.PiHoleCoreSettings
import com.gatobolso.piholedroid.domain.model.SystemOverviewSnapshot

interface SystemRepository {
    suspend fun loadOverview(instanceId: String): Result<SystemOverviewSnapshot>
    suspend fun loadNetworkInterfaces(instanceId: String): Result<List<NetworkInterfaceInfo>>
    suspend fun searchLists(
        instanceId: String,
        domain: String,
        partial: Boolean = true
    ): Result<ListSearchResult>

    suspend fun addLocalHost(instanceId: String, ip: String, domain: String): Result<Unit>
    suspend fun deleteLocalHost(instanceId: String, rawEntry: String): Result<Unit>

    suspend fun addCnameRecord(instanceId: String, cname: String, target: String, ttl: Int?): Result<Unit>
    suspend fun deleteCnameRecord(instanceId: String, rawEntry: String): Result<Unit>

    suspend fun deleteDhcpLease(instanceId: String, ip: String): Result<Unit>
    suspend fun deleteNetworkDevice(instanceId: String, deviceId: Long): Result<Unit>
    suspend fun dismissDiagnosisMessage(instanceId: String, messageId: Long): Result<Unit>

    suspend fun runGravity(instanceId: String): Result<String>
    suspend fun restartDns(instanceId: String): Result<Unit>
    suspend fun flushLogs(instanceId: String): Result<Unit>
    suspend fun flushNetworkTable(instanceId: String): Result<Unit>

    suspend fun exportTeleporter(instanceId: String): Result<ByteArray>
    suspend fun importTeleporter(
        instanceId: String,
        fileName: String,
        bytes: ByteArray
    ): Result<String>

    suspend fun updateCoreSettings(
        instanceId: String,
        previous: PiHoleCoreSettings,
        updated: PiHoleCoreSettings
    ): Result<Unit>
}
