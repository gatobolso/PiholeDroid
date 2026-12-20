package com.gatobolso.piholedroid.ui.system

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.gatobolso.piholedroid.domain.model.CnameRecord
import com.gatobolso.piholedroid.domain.model.DhcpLease
import com.gatobolso.piholedroid.domain.model.DiagnosisMessage
import com.gatobolso.piholedroid.domain.model.ListSearchResult
import com.gatobolso.piholedroid.domain.model.LocalDnsHostRecord
import com.gatobolso.piholedroid.domain.model.NetworkDevice
import com.gatobolso.piholedroid.domain.model.NetworkInterfaceInfo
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
    LOCAL_DNS("Local DNS Records"),
    NETWORK_DHCP("Network"),
    TOOLS("Pi-hole diagnosis"),
    UPDATE_GRAVITY("Update Gravity"),
    SEARCH_LISTS("Search Lists"),
    INTERFACES("Interfaces"),
    TELEPORTER("Teleporter"),
    SETTINGS("Settings")
}

enum class SettingsSection(val label: String) {
    SYSTEM("System"),
    DNS("DNS"),
    DHCP("DHCP"),
    WEB_API("Web interface / API"),
    PRIVACY("Privacy")
}

data class SystemUiState(
    val activeInstance: PiHoleInstance? = null,
    val subTab: SystemSubTab = SystemSubTab.LOCAL_DNS,
    val settingsSection: SettingsSection = SettingsSection.SYSTEM,
    val snapshot: SystemOverviewSnapshot? = null,
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val isMutating: Boolean = false,
    val isRunningGravity: Boolean = false,
    val gravityOutputLog: String? = null,
    val pendingTeleporterExportBytes: ByteArray? = null,
    val interfaces: List<NetworkInterfaceInfo> = emptyList(),
    val isLoadingInterfaces: Boolean = false,
    val interfacesError: String? = null,
    val searchQuery: String = "",
    val searchPartial: Boolean = true,
    val isSearchingLists: Boolean = false,
    val searchResult: ListSearchResult? = null,
    val searchError: String? = null,
    val errorMessage: String? = null,
    val userMessage: String? = null
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is SystemUiState) return false
        return activeInstance == other.activeInstance &&
            subTab == other.subTab &&
            settingsSection == other.settingsSection &&
            snapshot == other.snapshot &&
            isLoading == other.isLoading &&
            isRefreshing == other.isRefreshing &&
            isMutating == other.isMutating &&
            isRunningGravity == other.isRunningGravity &&
            gravityOutputLog == other.gravityOutputLog &&
            pendingTeleporterExportBytes.contentEquals(other.pendingTeleporterExportBytes) &&
            interfaces == other.interfaces &&
            isLoadingInterfaces == other.isLoadingInterfaces &&
            interfacesError == other.interfacesError &&
            searchQuery == other.searchQuery &&
            searchPartial == other.searchPartial &&
            isSearchingLists == other.isSearchingLists &&
            searchResult == other.searchResult &&
            searchError == other.searchError &&
            errorMessage == other.errorMessage &&
            userMessage == other.userMessage
    }

    override fun hashCode(): Int {
        var result = activeInstance?.hashCode() ?: 0
        result = 31 * result + subTab.hashCode()
        result = 31 * result + settingsSection.hashCode()
        result = 31 * result + (snapshot?.hashCode() ?: 0)
        result = 31 * result + isLoading.hashCode()
        result = 31 * result + isRefreshing.hashCode()
        result = 31 * result + isMutating.hashCode()
        result = 31 * result + isRunningGravity.hashCode()
        result = 31 * result + (gravityOutputLog?.hashCode() ?: 0)
        result = 31 * result + (pendingTeleporterExportBytes?.contentHashCode() ?: 0)
        result = 31 * result + interfaces.hashCode()
        result = 31 * result + isLoadingInterfaces.hashCode()
        result = 31 * result + (interfacesError?.hashCode() ?: 0)
        result = 31 * result + searchQuery.hashCode()
        result = 31 * result + searchPartial.hashCode()
        result = 31 * result + isSearchingLists.hashCode()
        result = 31 * result + (searchResult?.hashCode() ?: 0)
        result = 31 * result + (searchError?.hashCode() ?: 0)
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
    private val settingsSection = MutableStateFlow(SettingsSection.SYSTEM)
    private val snapshot = MutableStateFlow<SystemOverviewSnapshot?>(null)
    private val isLoading = MutableStateFlow(false)
    private val isRefreshing = MutableStateFlow(false)
    private val isMutating = MutableStateFlow(false)
    private val isRunningGravity = MutableStateFlow(false)
    private val gravityOutputLog = MutableStateFlow<String?>(null)
    private val pendingTeleporterExportBytes = MutableStateFlow<ByteArray?>(null)

    private val interfaces = MutableStateFlow<List<NetworkInterfaceInfo>>(emptyList())
    private val isLoadingInterfaces = MutableStateFlow(false)
    private val interfacesError = MutableStateFlow<String?>(null)

    private val searchQuery = MutableStateFlow("")
    private val searchPartial = MutableStateFlow(true)
    private val isSearchingLists = MutableStateFlow(false)
    private val searchResult = MutableStateFlow<ListSearchResult?>(null)
    private val searchError = MutableStateFlow<String?>(null)

    private val errorMessage = MutableStateFlow<String?>(null)
    private val userMessage = MutableStateFlow<String?>(null)

    private val interfacesFlow = combine(
        interfaces,
        isLoadingInterfaces,
        interfacesError
    ) { list, loading, err -> Triple(list, loading, err) }

    private val searchFlow = combine(
        searchQuery,
        searchPartial,
        isSearchingLists,
        searchResult,
        searchError
    ) { q, partial, searching, res, err -> SearchSlice(q, partial, searching, res, err) }

    val uiState: StateFlow<SystemUiState> = combine(
        instancesRepository.activeInstance,
        subTab,
        settingsSection,
        snapshot,
        isLoading,
        isRefreshing,
        isMutating,
        isRunningGravity,
        gravityOutputLog,
        pendingTeleporterExportBytes,
        interfacesFlow,
        searchFlow,
        errorMessage,
        userMessage
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val ifaceTriple = values[10] as Triple<List<NetworkInterfaceInfo>, Boolean, String?>
        val searchSlice = values[11] as SearchSlice
        SystemUiState(
            activeInstance = values[0] as PiHoleInstance?,
            subTab = values[1] as SystemSubTab,
            settingsSection = values[2] as SettingsSection,
            snapshot = values[3] as SystemOverviewSnapshot?,
            isLoading = values[4] as Boolean,
            isRefreshing = values[5] as Boolean,
            isMutating = values[6] as Boolean,
            isRunningGravity = values[7] as Boolean,
            gravityOutputLog = values[8] as String?,
            pendingTeleporterExportBytes = values[9] as ByteArray?,
            interfaces = ifaceTriple.first,
            isLoadingInterfaces = ifaceTriple.second,
            interfacesError = ifaceTriple.third,
            searchQuery = searchSlice.query,
            searchPartial = searchSlice.partial,
            isSearchingLists = searchSlice.searching,
            searchResult = searchSlice.result,
            searchError = searchSlice.error,
            errorMessage = values[12] as String?,
            userMessage = values[13] as String?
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
                    interfaces.value = emptyList()
                    interfacesError.value = null
                    searchResult.value = null
                    searchError.value = null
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
        if (tab == SystemSubTab.INTERFACES && interfaces.value.isEmpty()) {
            loadInterfaces()
        }
    }

    fun openSettingsSection(section: SettingsSection) {
        settingsSection.value = section
        subTab.value = SystemSubTab.SETTINGS
    }

    fun refresh() {
        val id = uiState.value.activeInstance?.id ?: return
        viewModelScope.launch {
            loadInternal(instanceId = id, isPullRefresh = true)
            if (subTab.value == SystemSubTab.INTERFACES) {
                loadInterfacesInternal(id)
            }
        }
    }

    fun loadInterfaces() {
        val id = uiState.value.activeInstance?.id ?: return
        viewModelScope.launch {
            loadInterfacesInternal(id)
        }
    }

    fun updateSearchQuery(query: String) {
        searchQuery.value = query
    }

    fun toggleSearchPartial(partial: Boolean) {
        searchPartial.value = partial
    }

    fun executeListSearch() {
        val id = uiState.value.activeInstance?.id ?: return
        val q = searchQuery.value.trim()
        if (q.isEmpty()) {
            searchError.value = "Introduce un dominio o término para buscar."
            return
        }
        viewModelScope.launch {
            isSearchingLists.value = true
            searchError.value = null
            val res = systemRepository.searchLists(id, q, partial = searchPartial.value)
            isSearchingLists.value = false
            res.fold(
                onSuccess = { result -> searchResult.value = result },
                onFailure = { err -> searchError.value = err.message ?: "Error al buscar en listas" }
            )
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

    private suspend fun loadInterfacesInternal(instanceId: String) {
        isLoadingInterfaces.value = true
        interfacesError.value = null
        val res = systemRepository.loadNetworkInterfaces(instanceId)
        isLoadingInterfaces.value = false
        res.fold(
            onSuccess = { list -> interfaces.value = list },
            onFailure = { err -> interfacesError.value = err.message ?: "No se pudieron obtener las interfaces" }
        )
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

    private data class SearchSlice(
        val query: String,
        val partial: Boolean,
        val searching: Boolean,
        val result: ListSearchResult?,
        val error: String?
    )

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
