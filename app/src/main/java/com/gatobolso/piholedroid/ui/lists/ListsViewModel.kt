package com.gatobolso.piholedroid.ui.lists

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.gatobolso.piholedroid.domain.model.AdlistEntry
import com.gatobolso.piholedroid.domain.model.AdlistType
import com.gatobolso.piholedroid.domain.model.ConfiguredClient
import com.gatobolso.piholedroid.domain.model.DomainRule
import com.gatobolso.piholedroid.domain.model.DomainRuleKind
import com.gatobolso.piholedroid.domain.model.DomainRuleType
import com.gatobolso.piholedroid.domain.model.ListsOverviewSnapshot
import com.gatobolso.piholedroid.domain.model.PiHoleGroup
import com.gatobolso.piholedroid.domain.model.PiHoleInstance
import com.gatobolso.piholedroid.domain.model.SuggestedClient
import com.gatobolso.piholedroid.domain.repository.InstancesRepository
import com.gatobolso.piholedroid.domain.repository.ListsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class ListsSubTab(val label: String) {
    DOMAINS("Dominios"),
    ADLISTS("Listas"),
    GROUPS("Grupos"),
    CLIENTS("Clientes")
}

data class ListsUiState(
    val activeInstance: PiHoleInstance? = null,
    val subTab: ListsSubTab = ListsSubTab.DOMAINS,
    val snapshot: ListsOverviewSnapshot? = null,
    val searchQuery: String = "",
    val domainTypeFilter: DomainRuleType? = null,
    val domainKindFilter: DomainRuleKind? = null,
    val adlistTypeFilter: AdlistType? = null,
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val isMutating: Boolean = false,
    val errorMessage: String? = null,
    val userMessage: String? = null
)

class ListsViewModel(
    private val instancesRepository: InstancesRepository,
    private val listsRepository: ListsRepository
) : ViewModel() {

    private val subTab = MutableStateFlow(ListsSubTab.DOMAINS)
    private val snapshot = MutableStateFlow<ListsOverviewSnapshot?>(null)
    private val searchQuery = MutableStateFlow("")
    private val domainTypeFilter = MutableStateFlow<DomainRuleType?>(null)
    private val domainKindFilter = MutableStateFlow<DomainRuleKind?>(null)
    private val adlistTypeFilter = MutableStateFlow<AdlistType?>(null)
    private val isLoading = MutableStateFlow(false)
    private val isRefreshing = MutableStateFlow(false)
    private val isMutating = MutableStateFlow(false)
    private val errorMessage = MutableStateFlow<String?>(null)
    private val userMessage = MutableStateFlow<String?>(null)

    val uiState: StateFlow<ListsUiState> = combine(
        instancesRepository.activeInstance,
        subTab,
        snapshot,
        searchQuery,
        domainTypeFilter,
        domainKindFilter,
        adlistTypeFilter,
        isLoading,
        isRefreshing,
        isMutating,
        errorMessage,
        userMessage
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        ListsUiState(
            activeInstance = values[0] as PiHoleInstance?,
            subTab = values[1] as ListsSubTab,
            snapshot = values[2] as ListsOverviewSnapshot?,
            searchQuery = values[3] as String,
            domainTypeFilter = values[4] as DomainRuleType?,
            domainKindFilter = values[5] as DomainRuleKind?,
            adlistTypeFilter = values[6] as AdlistType?,
            isLoading = values[7] as Boolean,
            isRefreshing = values[8] as Boolean,
            isMutating = values[9] as Boolean,
            errorMessage = values[10] as String?,
            userMessage = values[11] as String?
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ListsUiState(isLoading = true)
    )

    init {
        viewModelScope.launch {
            instancesRepository.activeInstance
                .distinctUntilChangedBy { it?.id }
                .collectLatest { active ->
                    snapshot.value = null
                    if (active != null) {
                        loadInternal(instanceId = active.id, isPullRefresh = false)
                    } else {
                        isLoading.value = false
                    }
                }
        }
    }

    fun selectSubTab(tab: ListsSubTab) {
        subTab.value = tab
    }

    fun onSearchQueryChange(query: String) {
        searchQuery.value = query
    }

    fun onDomainTypeFilterChange(type: DomainRuleType?) {
        domainTypeFilter.value = type
    }

    fun onDomainKindFilterChange(kind: DomainRuleKind?) {
        domainKindFilter.value = kind
    }

    fun onAdlistTypeFilterChange(type: AdlistType?) {
        adlistTypeFilter.value = type
    }

    fun refresh() {
        val activeId = uiState.value.activeInstance?.id ?: return
        viewModelScope.launch {
            loadInternal(instanceId = activeId, isPullRefresh = true)
        }
    }

    fun addDomain(
        domain: String,
        type: DomainRuleType,
        kind: DomainRuleKind,
        comment: String?,
        groups: List<Int>,
        enabled: Boolean
    ) = mutate("Regla añadida") { instanceId ->
        listsRepository.addDomain(instanceId, domain, type, kind, comment, groups, enabled)
    }

    fun toggleDomain(rule: DomainRule) = mutate(
        if (!rule.enabled) "Regla activada" else "Regla desactivada"
    ) { instanceId ->
        listsRepository.updateDomain(
            instanceId = instanceId,
            domain = rule.domain,
            type = rule.type,
            kind = rule.kind,
            comment = rule.comment,
            groups = rule.groups,
            enabled = !rule.enabled
        )
    }

    fun updateDomain(
        rule: DomainRule,
        comment: String?,
        groups: List<Int>,
        enabled: Boolean
    ) = mutate("Regla actualizada") { instanceId ->
        listsRepository.updateDomain(
            instanceId = instanceId,
            domain = rule.domain,
            type = rule.type,
            kind = rule.kind,
            comment = comment,
            groups = groups,
            enabled = enabled
        )
    }

    fun deleteDomain(rule: DomainRule) = mutate("Regla eliminada") { instanceId ->
        listsRepository.deleteDomain(instanceId, rule.domain, rule.type, rule.kind)
    }

    fun addList(
        address: String,
        type: AdlistType,
        comment: String?,
        groups: List<Int>,
        enabled: Boolean
    ) = mutate("Lista añadida (ejecuta Gravity en Sistema para aplicarla)") { instanceId ->
        listsRepository.addList(instanceId, address, type, comment, groups, enabled)
    }

    fun toggleList(entry: AdlistEntry) = mutate(
        if (!entry.enabled) "Lista activada" else "Lista desactivada"
    ) { instanceId ->
        listsRepository.updateList(
            instanceId = instanceId,
            address = entry.address,
            type = entry.type,
            comment = entry.comment,
            groups = entry.groups,
            enabled = !entry.enabled
        )
    }

    fun updateList(
        entry: AdlistEntry,
        comment: String?,
        groups: List<Int>,
        enabled: Boolean
    ) = mutate("Lista actualizada") { instanceId ->
        listsRepository.updateList(
            instanceId = instanceId,
            address = entry.address,
            type = entry.type,
            comment = comment,
            groups = groups,
            enabled = enabled
        )
    }

    fun deleteList(entry: AdlistEntry) = mutate("Lista eliminada") { instanceId ->
        listsRepository.deleteList(instanceId, entry.address, entry.type)
    }

    fun addGroup(name: String, comment: String?, enabled: Boolean) =
        mutate("Grupo creado") { instanceId ->
            listsRepository.addGroup(instanceId, name, comment, enabled)
        }

    fun toggleGroup(group: PiHoleGroup) = mutate(
        if (!group.enabled) "Grupo activado" else "Grupo desactivado"
    ) { instanceId ->
        listsRepository.updateGroup(
            instanceId = instanceId,
            originalName = group.name,
            newName = group.name,
            comment = group.comment,
            enabled = !group.enabled
        )
    }

    fun updateGroup(
        group: PiHoleGroup,
        newName: String,
        comment: String?,
        enabled: Boolean
    ) = mutate("Grupo actualizado") { instanceId ->
        listsRepository.updateGroup(
            instanceId = instanceId,
            originalName = group.name,
            newName = newName,
            comment = comment,
            enabled = enabled
        )
    }

    fun deleteGroup(group: PiHoleGroup) = mutate("Grupo eliminado") { instanceId ->
        listsRepository.deleteGroup(instanceId, group.name)
    }

    fun addClient(client: String, comment: String?, groups: List<Int>) =
        mutate("Cliente configurado") { instanceId ->
            listsRepository.addClient(instanceId, client, comment, groups)
        }

    fun addSuggestedClient(suggestion: SuggestedClient, groups: List<Int>) {
        val id = suggestion.primaryIdentifier
        if (id.isBlank()) {
            userMessage.value = "Esta sugerencia no tiene IP ni MAC válida"
            return
        }
        val autoComment = suggestion.names.firstOrNull()?.takeIf { it.isNotBlank() }
            ?: suggestion.macVendor?.takeIf { it.isNotBlank() }
        addClient(client = id, comment = autoComment, groups = groups)
    }

    fun updateClient(client: ConfiguredClient, comment: String?, groups: List<Int>) =
        mutate("Cliente actualizado") { instanceId ->
            listsRepository.updateClient(instanceId, client.client, comment, groups)
        }

    fun deleteClient(client: ConfiguredClient) = mutate("Cliente eliminado") { instanceId ->
        listsRepository.deleteClient(instanceId, client.client)
    }

    fun clearMessage() {
        userMessage.value = null
    }

    private fun mutate(successMsg: String, block: suspend (String) -> Result<Unit>) {
        val activeId = uiState.value.activeInstance?.id ?: return
        viewModelScope.launch {
            isMutating.value = true
            val result = block(activeId)
            isMutating.value = false
            result.fold(
                onSuccess = {
                    userMessage.value = successMsg
                    loadInternal(instanceId = activeId, isPullRefresh = true)
                },
                onFailure = { error ->
                    userMessage.value = error.message ?: "No se pudo completar la operación"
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

        val result = listsRepository.loadOverview(instanceId)
        isLoading.value = false
        isRefreshing.value = false

        result.fold(
            onSuccess = { data ->
                snapshot.value = data
                errorMessage.value = null
            },
            onFailure = { error ->
                val msg = error.message ?: "Error al cargar listas y reglas"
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
        private val listsRepository: ListsRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ListsViewModel(instancesRepository, listsRepository) as T
        }
    }
}
