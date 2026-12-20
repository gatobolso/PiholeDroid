package com.gatobolso.piholedroid.domain.repository

import com.gatobolso.piholedroid.domain.model.ConnectionDraft
import com.gatobolso.piholedroid.domain.model.InstanceConnectionStatus
import com.gatobolso.piholedroid.domain.model.PiHoleInstance
import kotlinx.coroutines.flow.Flow

interface InstancesRepository {
    val instances: Flow<List<PiHoleInstance>>
    val activeInstanceId: Flow<String?>
    val activeInstance: Flow<PiHoleInstance?>
    val connectionStatuses: Flow<Map<String, InstanceConnectionStatus>>

    suspend fun testConnection(
        draft: ConnectionDraft,
        totpCode: Int? = null
    ): InstanceConnectionStatus

    suspend fun saveInstance(
        draft: ConnectionDraft,
        setAsActive: Boolean = true
    ): Result<PiHoleInstance>

    suspend fun deleteInstance(instanceId: String)

    suspend fun setActiveInstance(instanceId: String)

    suspend fun refreshInstanceStatus(
        instanceId: String,
        totpCode: Int? = null
    ): InstanceConnectionStatus

    suspend fun refreshAllInstances()

    suspend fun logoutInstanceSession(instanceId: String): Result<Unit>
}
