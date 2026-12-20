package com.gatobolso.piholedroid.domain.repository

import com.gatobolso.piholedroid.domain.model.BlockingState
import com.gatobolso.piholedroid.domain.model.DashboardSnapshot

interface DashboardRepository {
    suspend fun loadDashboard(
        instanceId: String,
        totpCode: Int? = null
    ): Result<DashboardSnapshot>

    suspend fun setBlocking(
        instanceId: String,
        enabled: Boolean,
        timerSeconds: Int? = null
    ): Result<BlockingState>
}
