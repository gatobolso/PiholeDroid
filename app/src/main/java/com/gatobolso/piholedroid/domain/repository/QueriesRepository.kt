package com.gatobolso.piholedroid.domain.repository

import com.gatobolso.piholedroid.domain.model.LogSource
import com.gatobolso.piholedroid.domain.model.LogTailChunk
import com.gatobolso.piholedroid.domain.model.QueryLogFilter
import com.gatobolso.piholedroid.domain.model.QueryLogPage

interface QueriesRepository {
    suspend fun fetchQueries(
        instanceId: String,
        filter: QueryLogFilter,
        cursor: Long? = null
    ): Result<QueryLogPage>

    suspend fun allowExactDomain(
        instanceId: String,
        domain: String,
        comment: String? = "Permitido desde PiholeDroid"
    ): Result<Unit>

    suspend fun blockExactDomain(
        instanceId: String,
        domain: String,
        comment: String? = "Bloqueado desde PiholeDroid"
    ): Result<Unit>

    suspend fun fetchLogs(
        instanceId: String,
        source: LogSource,
        nextId: Int? = null
    ): Result<LogTailChunk>
}
