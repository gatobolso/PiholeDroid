package com.gatobolso.piholedroid.ui.instances

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.gatobolso.piholedroid.domain.model.InstanceConnectionStatus
import com.gatobolso.piholedroid.domain.model.PiHoleInstance
import com.gatobolso.piholedroid.domain.repository.InstancesRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class InstancesUiState(
    val instances: List<PiHoleInstance> = emptyList(),
    val activeInstanceId: String? = null,
    val statuses: Map<String, InstanceConnectionStatus> = emptyMap(),
    val isRefreshingAll: Boolean = false,
    val totpPromptInstanceId: String? = null,
    val userMessage: String? = null
)

class InstancesViewModel(
    private val repository: InstancesRepository
) : ViewModel() {

    private val isRefreshingAll = MutableStateFlow(false)
    private val totpPromptInstanceId = MutableStateFlow<String?>(null)
    private val userMessage = MutableStateFlow<String?>(null)

    val uiState: StateFlow<InstancesUiState> = combine(
        repository.instances,
        repository.activeInstanceId,
        repository.connectionStatuses,
        isRefreshingAll,
        totpPromptInstanceId,
        userMessage
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        InstancesUiState(
            instances = values[0] as List<PiHoleInstance>,
            activeInstanceId = values[1] as String?,
            statuses = values[2] as Map<String, InstanceConnectionStatus>,
            isRefreshingAll = values[3] as Boolean,
            totpPromptInstanceId = values[4] as String?,
            userMessage = values[5] as String?
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = InstancesUiState()
    )

    fun refreshAll() {
        if (isRefreshingAll.value) return
        viewModelScope.launch {
            isRefreshingAll.value = true
            repository.refreshAllInstances()
            isRefreshingAll.value = false
        }
    }

    fun refreshInstance(instanceId: String, totpCode: Int? = null) {
        viewModelScope.launch {
            val status = repository.refreshInstanceStatus(instanceId, totpCode)
            if (status is InstanceConnectionStatus.TotpRequired) {
                totpPromptInstanceId.value = instanceId
            }
        }
    }

    fun dismissTotpPrompt() {
        totpPromptInstanceId.value = null
    }

    fun submitTotp(instanceId: String, rawCode: String) {
        val parsed = rawCode.trim().toIntOrNull()
        if (parsed == null) {
            userMessage.value = "Introduce un código TOTP numérico válido (6 dígitos)"
            return
        }
        totpPromptInstanceId.value = null
        refreshInstance(instanceId, parsed)
    }

    fun selectActiveInstance(instanceId: String, onSelected: () -> Unit) {
        viewModelScope.launch {
            repository.setActiveInstance(instanceId)
            onSelected()
        }
    }

    fun logoutSession(instanceId: String) {
        viewModelScope.launch {
            val result = repository.logoutInstanceSession(instanceId)
            userMessage.value = if (result.isSuccess) {
                "Sesión API cerrada correctamente"
            } else {
                "Sesión local limpiada (${result.exceptionOrNull()?.message ?: "sin respuesta del servidor"})"
            }
        }
    }

    fun deleteInstance(instanceId: String) {
        viewModelScope.launch {
            repository.deleteInstance(instanceId)
            userMessage.value = "Instancia eliminada"
        }
    }

    fun clearMessage() {
        userMessage.value = null
    }

    class Factory(
        private val repository: InstancesRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return InstancesViewModel(repository) as T
        }
    }
}
