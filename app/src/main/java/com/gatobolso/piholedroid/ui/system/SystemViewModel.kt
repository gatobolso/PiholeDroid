package com.gatobolso.piholedroid.ui.system

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.gatobolso.piholedroid.domain.model.CnameRecord
import com.gatobolso.piholedroid.domain.model.DhcpLease
import com.gatobolso.piholedroid.domain.model.DiagnosisMessage
import com.gatobolso.piholedroid.domain.model.LocalDnsHostRecord
import com.gatobolso.piholedroid.domain.model.NetworkDevice
import com.gatobolso.piholedroid.domain.model.PiHoleCoreSettings
import com.gatobolso.piholedroid.domain.model.PiHoleInstance
import com.gatobolso.piholedroid.domain.model.SystemOverviewSnapshot
import com.gatobolso.piholedroid.domain.repository.InstancesRepository
import com.gatobolso.piholedroid.domain.repository.SystemRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class SystemSubTab(val label: String) {
    LOCAL_DNS("DNS Local"),
    NETWORK_DHCP("Red y DHCP"),
    TOOLS("Herramientas"),
    SETTINGS("Ajustes")
}

data class SystemUiState(
    val activeInstance: PiHoleInstance? = null,
    val subTab: SystemSubTab = SystemSubTab.LOCAL_DNS,
    val snapshot: SystemOverviewSnapshot? = null,
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val isMutating: Boolean = false,
    val isRunningGravity: Boolean = false,
    val gravityOutputLog: String? = null,
    val pendingTeleporterExportBytes: ByteArray? = null,
    val errorMessage: String? = null,
    val userMessage: String? = null
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is SystemUiState) return false
        return activeInstance == other.activeInstance &&
            subTab == other.subTab &&
            snapshot == other.snapshot &&
            isLoading == other.isLoading &&
            isRefreshing == other.isRefreshing &&
            isMutating == other.isMutating &&
            isRunningGravity == other.isRunningGravity &&
            gravityOutputLog == other.gravityOutputLog &&
            pendingTeleporterExportBytes.contentEquals(other.pendingTeleporterExportBytes) &&
            errorMessage == other.errorMessage &&
            userMessage == other.userMessage
    }

    override fun hashCode(): Int {
        var result = activeInstance?.hashCode() ?: 0
        result = 31 * result + subTab.hashCode()
        result = 31 * result + (snapshot?.hashCode() ?: 0)
        result = 31 * result + isLoading.hashCode()
        result = 31 * result + isRefreshing.hashCode()
        result = 31 * result + isMutating.hashCode()
        result = 31 * result + isRunningGravity.hashCode()
        result = 31 * result + (gravityOutputLog?.hashCode() ?: 0)
        result = 31 * result + (pendingTeleporterExportBytes?.contentHashCode() ?: 0)
        result = 31 * result + (errorMessage?.hashCode() ?: 0)
        result = 31 * result + (userMessage?.hashCode() ?: 0)
        return result
    }
}

class SystemViewModel(
    private val instancesRepository: InstancesRepository,
    private val systemRepository: SystemRepository
) : ViewModel() {

    private val subTab = MutableStateFlow(SystemSubTab.LOCAL_DNS)
    private val snapshot = MutableStateFlow<SystemOverviewSnapshot?>(null)
    private val isLoading = MutableStateFlow(false)
    private val isRefreshing = MutableStateFlow(false)
    private val isMutating = MutableStateFlow(false)
    private val isRunningGravity = MutableStateFlow(false)
    private val gravityOutputLog = MutableStateFlow<String?>(null)
    private val pendingTeleporterExportBytes = MutableStateFlow<ByteArray?>(null)
    private val errorMessage = MutableStateFlow<String?>(null)
    private val userMessage = MutableStateFlow<String?>(null)

    val uiState: StateFlow<SystemUiState> = combine(
        instancesRepository.activeInstance,
        subTab,
        snapshot,
        isLoading,
        isRefreshing,
        isMutating,
        isRunningGravity,
        gravityOutputLog,
        pendingTeleporterExportBytes,
        errorMessage,
        userMessage
    ) { values ->
        SystemUiState(
            activeInstance = values[0] as PiHoleInstance?,
            subTab = values[1] as SystemSubTab,
            snapshot = values[2] as SystemOverviewSnapshot?,
            isLoading = values[3] as Boolean,
            isRefreshing = values[4] as Boolean,
            isMutating = values[5] as Boolean,
            isRunningGravity = values[6] as Boolean,
            gravityOutputLog = values[7] as String?,
            pendingTeleporterExportBytes = values[8] as ByteArray?,
            errorMessage = values[9] as String?,
            userMessage = values[10] as String?
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SystemUiState(isLoading = true)
    )

    init {
        viewModelScope.launch {
            instancesRepository.activeInstance
                .distinctUntilChangedBy { it?.id }
                .collectLatest { active ->
                    snapshot.value = null
                    gravityOutputLog.value = null
                    if (active != null) {
                        loadInternal(instanceId = active.id, isPullRefresh = false)
                    } else {
                        isLoading.value = false
                    }
                }
        }
    }

    fun selectSubTab(tab: SystemSubTab) {
        subTab.value = tab
    }

    fun refresh() {
        val id = uiState.value.activeInstance?.id ?: return
        viewModelScope.launch {
            loadInternal(instanceId = id, isPullRefresh = true)
        }
    }

    fun addLocalHost(ip: String, domain: String) =
        mutate("Registro DNS local añadido") { id ->
            systemRepository.addLocalHost(id, ip, domain)
        }

    fun deleteLocalHost(record: LocalDnsHostRecord) =
        mutate("Registro DNS local eliminado") { id ->
            systemRepository.deleteLocalHost(id, record.rawEntry)
        }

    fun addCname(cname: String, target: String, ttl: Int?) =
        mutate("Registro CNAME añadido") { id ->
            systemRepository.addCnameRecord(id, cname, target, ttl)
        }

    fun deleteCname(record: CnameRecord) =
        mutate("Registro CNAME eliminado") { id ->
            systemRepository.deleteCnameRecord(id, record.rawEntry)
        }

    fun deleteDhcpLease(lease: DhcpLease) =
        mutate("Concesión DHCP liberada") { id ->
            systemRepository.deleteDhcpLease(id, lease.ip)
        }

    fun deleteNetworkDevice(device: NetworkDevice) =
        mutate("Dispositivo de red eliminado") { id ->
            systemRepository.deleteNetworkDevice(id, device.id)
        }

    fun dismissDiagnosisMessage(message: DiagnosisMessage) =
        mutate("Aviso de diagnóstico descartado") { id ->
            systemRepository.dismissDiagnosisMessage(id, message.id)
        }

    fun runGravity() {
        val id = uiState.value.activeInstance?.id ?: return
        if (isRunningGravity.value) return
        viewModelScope.launch {
            isRunningGravity.value = true
            val result = systemRepository.runGravity(id)
            isRunningGravity.value = false
            result.fold(
                onSuccess = { output ->
                    gravityOutputLog.value = output.ifBlank { "Gravity actualizado correctamente." }
                    loadInternal(instanceId = id, isPullRefresh = true)
                },
                onFailure = { error ->
                    userMessage.value = error.message ?: "No se pudo ejecutar Gravity"
                }
            )
        }
    }

    fun dismissGravityLog() {
        gravityOutputLog.value = null
    }

    fun restartDns() = mutate("Resolvedor DNS reiniciado") { id ->
        systemRepository.restartDns(id)
    }

    fun flushLogs() = mutate("Logs DNS vaciados") { id ->
        systemRepository.flushLogs(id)
    }

    fun flushNetworkTable() = mutate("Tabla de red / ARP vaciada") { id ->
        systemRepository.flushNetworkTable(id)
    }

    fun prepareTeleporterExport() {
        val id = uiState.value.activeInstance?.id ?: return
        viewModelScope.launch {
            isMutating.value = true
            val result = systemRepository.exportTeleporter(id)
            isMutating.value = false
            result.fold(
                onSuccess = { bytes ->
                    pendingTeleporterExportBytes.value = bytes
                },
                onFailure = { error ->
                    userMessage.value = error.message ?: "No se pudo exportar la copia Teleporter"
                }
            )
        }
    }

    fun consumePendingTeleporterExport() {
        pendingTeleporterExportBytes.value = null
    }

    fun importTeleporter(fileName: String, bytes: ByteArray) {
        val id = uiState.value.activeInstance?.id ?: return
        viewModelScope.launch {
            isMutating.value = true
            val result = systemRepository.importTeleporter(id, fileName, bytes)
            isMutating.value = false
            result.fold(
                onSuccess = { msg ->
                    userMessage.value = msg
                    loadInternal(instanceId = id, isPullRefresh = true)
                },
                onFailure = { error ->
                    userMessage.value = error.message ?: "Error al restaurar copia Teleporter"
                }
            )
        }
    }

    fun saveCoreSettings(updated: PiHoleCoreSettings) {
        val current = uiState.value.snapshot?.settings ?: return
        mutate("Configuración de Pi-hole guardada") { id ->
            systemRepository.updateCoreSettings(id, current, updated)
        }
    }

    fun showMessage(msg: String) {
        userMessage.value = msg
    }

    fun clearMessage() {
        userMessage.value = null
    }

    private fun mutate(successMessage: String, block: suspend (String) -> Result<Unit>) {
        val id = uiState.value.activeInstance?.id ?: return
        viewModelScope.launch {
            isMutating.value = true
            val result = block(id)
            isMutating.value = false
            result.fold(
                onSuccess = {
                    userMessage.value = successMessage
                    loadInternal(instanceId = id, isPullRefresh = true)
                },
                onFailure = { error ->
                    userMessage.value = error.message ?: "Operación fallida"
                }
            )
        }
    }

    private suspend fun loadInternal(instanceId: String, isPullRefresh: Boolean) {
        if (isPullRefresh) {
            isRefreshing.value = true
        } else if (snapshot.value == null) {
            isLoading.value = true
        } else {
            isRefreshing.value = true
        }
        errorMessage.value = null

        val result = systemRepository.loadOverview(instanceId)
        isLoading.value = false
        isRefreshing.value = false

        result.fold(
            onSuccess = { data ->
                snapshot.value = data
                errorMessage.value = null
            },
            onFailure = { error ->
                val msg = error.message ?: "Error al cargar el sistema"
                if (snapshot.value == null) {
                    errorMessage.value = msg
                } else {
                    userMessage.value = msg
                }
            }
        )
    }

    class Factory(
        private val instancesRepository: InstancesRepository,
        private val systemRepository: SystemRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SystemViewModel(instancesRepository, systemRepository) as T
        }
    }
}
