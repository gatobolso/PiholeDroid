package com.gatobolso.piholedroid.domain.repository

import com.gatobolso.piholedroid.domain.model.AdlistType
import com.gatobolso.piholedroid.domain.model.DomainRuleKind
import com.gatobolso.piholedroid.domain.model.DomainRuleType
import com.gatobolso.piholedroid.domain.model.ListsOverviewSnapshot

interface ListsRepository {
    suspend fun loadOverview(instanceId: String): Result<ListsOverviewSnapshot>

    suspend fun addDomain(
        instanceId: String,
        domain: String,
        type: DomainRuleType,
        kind: DomainRuleKind,
        comment: String?,
        groups: List<Int>,
        enabled: Boolean
    ): Result<Unit>

    suspend fun updateDomain(
        instanceId: String,
        domain: String,
        type: DomainRuleType,
        kind: DomainRuleKind,
        comment: String?,
        groups: List<Int>,
        enabled: Boolean
    ): Result<Unit>

    suspend fun deleteDomain(
        instanceId: String,
        domain: String,
        type: DomainRuleType,
        kind: DomainRuleKind
    ): Result<Unit>

    suspend fun addList(
        instanceId: String,
        address: String,
        type: AdlistType,
        comment: String?,
        groups: List<Int>,
        enabled: Boolean
    ): Result<Unit>

    suspend fun updateList(
        instanceId: String,
        address: String,
        type: AdlistType,
        comment: String?,
        groups: List<Int>,
        enabled: Boolean
    ): Result<Unit>

    suspend fun deleteList(
        instanceId: String,
        address: String,
        type: AdlistType
    ): Result<Unit>

    suspend fun addGroup(
        instanceId: String,
        name: String,
        comment: String?,
        enabled: Boolean
    ): Result<Unit>

    suspend fun updateGroup(
        instanceId: String,
        originalName: String,
        newName: String,
        comment: String?,
        enabled: Boolean
    ): Result<Unit>

    suspend fun deleteGroup(
        instanceId: String,
        name: String
    ): Result<Unit>

    suspend fun addClient(
        instanceId: String,
        client: String,
        comment: String?,
        groups: List<Int>
    ): Result<Unit>

    suspend fun updateClient(
        instanceId: String,
        client: String,
        comment: String?,
        groups: List<Int>
    ): Result<Unit>

    suspend fun deleteClient(
        instanceId: String,
        client: String
    ): Result<Unit>
}
