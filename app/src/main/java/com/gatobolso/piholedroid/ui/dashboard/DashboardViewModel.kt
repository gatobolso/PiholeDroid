package com.gatobolso.piholedroid.ui.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.gatobolso.piholedroid.data.remote.PiHoleSessionException
import com.gatobolso.piholedroid.data.remote.SessionOutcome
import com.gatobolso.piholedroid.domain.model.BlockingStatus
import com.gatobolso.piholedroid.domain.model.DashboardSnapshot
import com.gatobolso.piholedroid.domain.model.PiHoleInstance
import com.gatobolso.piholedroid.domain.repository.DashboardRepository
import com.gatobolso.piholedroid.domain.repository.InstancesRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.ceil

data class DashboardUiState(
    val instances: List<PiHoleInstance> = emptyList(),
    val activeInstance: PiHoleInstance? = null,
    val snapshot: DashboardSnapshot? = null,
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val isUpdatingBlocking: Boolean = false,
    val autoRefreshEnabled: Boolean = true,
    val countdownSeconds: Int? = null,
    val showPauseSheet: Boolean = false,
    val totpPromptInstanceId: String? = null,
    val errorMessage: String? = null,
    val userMessage: String? = null
)

class DashboardViewModel(
    private val instancesRepository: InstancesRepository,
    private val dashboardRepository: DashboardRepository
) : ViewModel() {

    private val snapshot = MutableStateFlow<DashboardSnapshot?>(null)
    private val isLoading = MutableStateFlow(false)
    private val isRefreshing = MutableStateFlow(false)
    private val isUpdatingBlocking = MutableStateFlow(false)
    private val autoRefreshEnabled = MutableStateFlow(true)
    private val countdownSeconds = MutableStateFlow<Int?>(null)
    private val showPauseSheet = MutableStateFlow(false)
    private val totpPromptInstanceId = MutableStateFlow<String?>(null)
    private val errorMessage = MutableStateFlow<String?>(null)
    private val userMessage = MutableStateFlow<String?>(null)

    private var countdownJob: Job? = null
    private var autoRefreshJob: Job? = null

    val uiState: StateFlow<DashboardUiState> = combine(
        instancesRepository.instances,
        instancesRepository.activeInstance,
        snapshot,
        isLoading,
        isRefreshing,
        isUpdatingBlocking,
        autoRefreshEnabled,
        countdownSeconds,
        showPauseSheet,
        totpPromptInstanceId,
        errorMessage,
        userMessage
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        DashboardUiState(
            instances = values[0] as List<PiHoleInstance>,
            activeInstance = values[1] as PiHoleInstance?,
            snapshot = values[2] as DashboardSnapshot?,
            isLoading = values[3] as Boolean,
            isRefreshing = values[4] as Boolean,
            isUpdatingBlocking = values[5] as Boolean,
            autoRefreshEnabled = values[6] as Boolean,
            countdownSeconds = values[7] as Int?,
            showPauseSheet = values[8] as Boolean,
            totpPromptInstanceId = values[9] as String?,
            errorMessage = values[10] as String?,
            userMessage = values[11] as String?
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = DashboardUiState(isLoading = true)
    )

    init {
        viewModelScope.launch {
            instancesRepository.activeInstance
                .distinctUntilChangedBy { it?.id }
                .collectLatest { active ->
                    if (active == null) {
                        snapshot.value = null
                        countdownSeconds.value = null
                        isLoading.value = false
                    } else {
                        if (snapshot.value?.instance?.id != active.id) {
                            snapshot.value = null
                        }
                        loadDashboardInternal(instanceId = active.id, isPullRefresh = false)
                    }
                }
        }

        startAutoRefreshLoop()
    }

    private fun startAutoRefreshLoop() {
        autoRefreshJob?.cancel()
        autoRefreshJob = viewModelScope.launch {
            while (isActive) {
                delay(10_000L)
                val current = uiState.value
                if (current.autoRefreshEnabled &&
                    current.activeInstance != null &&
                    !current.isLoading &&
                    !current.isRefreshing &&
                    current.totpPromptInstanceId == null
                ) {
                    loadDashboardInternal(
                        instanceId = current.activeInstance.id,
                        isPullRefresh = false,
                        silent = true
                    )
                }
            }
        }
    }

    fun refresh(isPullRefresh: Boolean = true, totpCode: Int? = null) {
        val active = uiState.value.activeInstance ?: return
        viewModelScope.launch {
            loadDashboardInternal(
                instanceId = active.id,
                isPullRefresh = isPullRefresh,
                totpCode = totpCode
            )
        }
    }

    fun switchInstance(instanceId: String) {
        viewModelScope.launch {
            instancesRepository.setActiveInstance(instanceId)
        }
    }

    fun toggleAutoRefresh() {
        val newValue = !autoRefreshEnabled.value
        autoRefreshEnabled.value = newValue
        userMessage.value = if (newValue) {
            "Actualización automática cada 10s activada"
        } else {
            "Actualización automática pausada"
        }
    }

    fun openPauseSheet() {
        showPauseSheet.value = true
    }

    fun dismissPauseSheet() {
        showPauseSheet.value = false
    }

    fun pauseBlocking(timerSeconds: Int?) {
        val active = uiState.value.activeInstance ?: return
        showPauseSheet.value = false
        viewModelScope.launch {
            isUpdatingBlocking.value = true
            val result = dashboardRepository.setBlocking(
                instanceId = active.id,
                enabled = false,
                timerSeconds = timerSeconds
            )
            isUpdatingBlocking.value = false
            result.fold(
                onSuccess = { blockingState ->
                    snapshot.value = snapshot.value?.copy(blocking = blockingState)
                    syncCountdown(blockingState.status, blockingState.timerRemainingSeconds)
                    userMessage.value = if (timerSeconds != null && timerSeconds > 0) {
                        "Bloqueo pausado temporalmente"
                    } else {
                        "Bloqueo DNS pausado indefinidamente"
                    }
                },
                onFailure = { error ->
                    handleFailure(active.id, error)
                }
            )
        }
    }

    fun resumeBlocking() {
        val active = uiState.value.activeInstance ?: return
        viewModelScope.launch {
            isUpdatingBlocking.value = true
            val result = dashboardRepository.setBlocking(
                instanceId = active.id,
                enabled = true,
                timerSeconds = null
            )
            isUpdatingBlocking.value = false
            result.fold(
                onSuccess = { blockingState ->
                    snapshot.value = snapshot.value?.copy(blocking = blockingState)
                    syncCountdown(blockingState.status, blockingState.timerRemainingSeconds)
                    userMessage.value = "Bloqueo DNS reactivado"
                },
                onFailure = { error ->
                    handleFailure(active.id, error)
                }
            )
        }
    }

    fun submitTotp(instanceId: String, rawCode: String) {
        val code = rawCode.trim().toIntOrNull()
        if (code == null) {
            userMessage.value = "Introduce un código TOTP numérico de 6 dígitos"
            return
        }
        totpPromptInstanceId.value = null
        viewModelScope.launch {
            loadDashboardInternal(instanceId = instanceId, isPullRefresh = false, totpCode = code)
        }
    }

    fun dismissTotpPrompt() {
        totpPromptInstanceId.value = null
    }

    fun clearMessage() {
        userMessage.value = null
    }

    private suspend fun loadDashboardInternal(
        instanceId: String,
        isPullRefresh: Boolean,
        totpCode: Int? = null,
        silent: Boolean = false
    ) {
        if (!silent) {
            if (isPullRefresh) {
                isRefreshing.value = true
            } else if (snapshot.value == null) {
                isLoading.value = true
            } else {
                isRefreshing.value = true
            }
        }
        errorMessage.value = null

        val result = dashboardRepository.loadDashboard(instanceId, totpCode)
        isLoading.value = false
        isRefreshing.value = false

        result.fold(
            onSuccess = { loaded ->
                snapshot.value = loaded
                errorMessage.value = null
                syncCountdown(loaded.blocking.status, loaded.blocking.timerRemainingSeconds)
            },
            onFailure = { error ->
                handleFailure(instanceId, error, silent = silent)
            }
        )
    }

    private fun handleFailure(
        instanceId: String,
        error: Throwable,
        silent: Boolean = false
    ) {
        if (error is PiHoleSessionException && error.outcome is SessionOutcome.TotpRequired) {
            totpPromptInstanceId.value = instanceId
            errorMessage.value = error.outcome.message
            return
        }
        val msg = error.message ?: "Error al comunicar con Pi-hole"
        if (snapshot.value == null) {
            errorMessage.value = msg
        } else if (!silent) {
            userMessage.value = msg
        }
    }

    private fun syncCountdown(status: BlockingStatus, timerRemainingSeconds: Double?) {
        countdownJob?.cancel()
        if (status == BlockingStatus.DISABLED && timerRemainingSeconds != null && timerRemainingSeconds > 0) {
            var remaining = ceil(timerRemainingSeconds).toInt()
            countdownSeconds.value = remaining
            countdownJob = viewModelScope.launch {
                while (isActive && remaining > 0) {
                    delay(1_000L)
                    remaining -= 1
                    countdownSeconds.value = remaining
                }
                if (isActive) {
                    countdownSeconds.value = null
                    uiState.value.activeInstance?.id?.let { id ->
                        loadDashboardInternal(instanceId = id, isPullRefresh = false, silent = true)
                    }
                }
            }
        } else {
            countdownSeconds.value = null
        }
    }

    class Factory(
        private val instancesRepository: InstancesRepository,
        private val dashboardRepository: DashboardRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return DashboardViewModel(instancesRepository, dashboardRepository) as T
        }
    }
}
