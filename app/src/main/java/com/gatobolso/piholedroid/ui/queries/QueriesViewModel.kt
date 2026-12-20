package com.gatobolso.piholedroid.ui.queries

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.gatobolso.piholedroid.domain.model.LogLine
import com.gatobolso.piholedroid.domain.model.LogSource
import com.gatobolso.piholedroid.domain.model.PiHoleInstance
import com.gatobolso.piholedroid.domain.model.QueryLogEntry
import com.gatobolso.piholedroid.domain.model.QueryLogFilter
import com.gatobolso.piholedroid.domain.model.QueryStatusCategory
import com.gatobolso.piholedroid.domain.repository.InstancesRepository
import com.gatobolso.piholedroid.domain.repository.QueriesRepository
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

enum class QueriesSubTab(val label: String) {
    QUERY_LOG("Consultas DNS"),
    LIVE_LOGS("Logs en vivo")
}

data class QueriesUiState(
    val activeInstance: PiHoleInstance? = null,
    val subTab: QueriesSubTab = QueriesSubTab.QUERY_LOG,
    val filter: QueryLogFilter = QueryLogFilter(),
    val entries: List<QueryLogEntry> = emptyList(),
    val nextCursor: Long? = null,
    val recordsTotal: Long = 0L,
    val recordsFiltered: Long = 0L,
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val isLoadingMore: Boolean = false,
    val selectedEntry: QueryLogEntry? = null,
    val isMutatingDomain: Boolean = false,
    val errorMessage: String? = null,
    // Live logs
    val logSource: LogSource = LogSource.DNSMASQ,
    val logLines: List<LogLine> = emptyList(),
    val isTailStreaming: Boolean = true,
    val isLoadingLogs: Boolean = false,
    val logErrorMessage: String? = null,
    val userMessage: String? = null
)

class QueriesViewModel(
    private val instancesRepository: InstancesRepository,
    private val queriesRepository: QueriesRepository
) : ViewModel() {

    private val subTab = MutableStateFlow(QueriesSubTab.QUERY_LOG)
    private val filter = MutableStateFlow(QueryLogFilter())
    private val entries = MutableStateFlow<List<QueryLogEntry>>(emptyList())
    private val nextCursor = MutableStateFlow<Long?>(null)
    private val recordsTotal = MutableStateFlow(0L)
    private val recordsFiltered = MutableStateFlow(0L)
    private val isLoading = MutableStateFlow(false)
    private val isRefreshing = MutableStateFlow(false)
    private val isLoadingMore = MutableStateFlow(false)
    private val selectedEntry = MutableStateFlow<QueryLogEntry?>(null)
    private val isMutatingDomain = MutableStateFlow(false)
    private val errorMessage = MutableStateFlow<String?>(null)

    private val logSource = MutableStateFlow(LogSource.DNSMASQ)
    private val logLines = MutableStateFlow<List<LogLine>>(emptyList())
    private val isTailStreaming = MutableStateFlow(true)
    private val isLoadingLogs = MutableStateFlow(false)
    private val logErrorMessage = MutableStateFlow<String?>(null)
    private val userMessage = MutableStateFlow<String?>(null)

    private var lastNextId: Int? = null
    private var lastPid: Int? = null
    private var logPollingJob: Job? = null
    private var searchDebounceJob: Job? = null

    val uiState: StateFlow<QueriesUiState> = combine(
        instancesRepository.activeInstance,
        subTab,
        filter,
        entries,
        nextCursor,
        recordsTotal,
        recordsFiltered,
        isLoading,
        isRefreshing,
        isLoadingMore,
        selectedEntry,
        isMutatingDomain,
        errorMessage,
        logSource,
        logLines,
        isTailStreaming,
        isLoadingLogs,
        logErrorMessage,
        userMessage
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        QueriesUiState(
            activeInstance = values[0] as PiHoleInstance?,
            subTab = values[1] as QueriesSubTab,
            filter = values[2] as QueryLogFilter,
            entries = values[3] as List<QueryLogEntry>,
            nextCursor = values[4] as Long?,
            recordsTotal = values[5] as Long,
            recordsFiltered = values[6] as Long,
            isLoading = values[7] as Boolean,
            isRefreshing = values[8] as Boolean,
            isLoadingMore = values[9] as Boolean,
            selectedEntry = values[10] as QueryLogEntry?,
            isMutatingDomain = values[11] as Boolean,
            errorMessage = values[12] as String?,
            logSource = values[13] as LogSource,
            logLines = values[14] as List<LogLine>,
            isTailStreaming = values[15] as Boolean,
            isLoadingLogs = values[16] as Boolean,
            logErrorMessage = values[17] as String?,
            userMessage = values[18] as String?
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = QueriesUiState(isLoading = true)
    )

    init {
        viewModelScope.launch {
            instancesRepository.activeInstance
                .distinctUntilChangedBy { it?.id }
                .collectLatest { active ->
                    entries.value = emptyList()
                    nextCursor.value = null
                    logLines.value = emptyList()
                    lastNextId = null
                    lastPid = null
                    if (active != null) {
                        loadQueries(reset = true)
                        restartLogPollingIfActive()
                    } else {
                        isLoading.value = false
                    }
                }
        }
    }

    fun selectSubTab(tab: QueriesSubTab) {
        if (subTab.value == tab) return
        subTab.value = tab
        if (tab == QueriesSubTab.LIVE_LOGS) {
            if (logLines.value.isEmpty()) {
                fetchLogChunk(reset = true)
            }
            restartLogPollingIfActive()
        } else {
            logPollingJob?.cancel()
        }
    }

    fun onDomainQueryChange(query: String) {
        filter.value = filter.value.copy(domainQuery = query)
        searchDebounceJob?.cancel()
        searchDebounceJob = viewModelScope.launch {
            delay(400L)
            loadQueries(reset = true)
        }
    }

    fun onClientFilterChange(clientIp: String) {
        filter.value = filter.value.copy(clientIp = clientIp)
        loadQueries(reset = true)
    }

    fun onStatusCategoryChange(category: QueryStatusCategory) {
        filter.value = filter.value.copy(statusCategory = category)
        loadQueries(reset = true)
    }

    fun onRecordTypeChange(recordType: String?) {
        filter.value = filter.value.copy(recordType = recordType)
        loadQueries(reset = true)
    }

    fun onToggleDiskMode() {
        filter.value = filter.value.copy(fromDisk = !filter.value.fromDisk)
        loadQueries(reset = true)
    }

    fun applyPresetFilter(
        domainQuery: String = "",
        clientIp: String = "",
        statusCategory: QueryStatusCategory = QueryStatusCategory.ALL,
        recordType: String? = null
    ) {
        searchDebounceJob?.cancel()
        logPollingJob?.cancel()
        subTab.value = QueriesSubTab.QUERY_LOG
        filter.value = filter.value.copy(
            domainQuery = domainQuery,
            clientIp = clientIp,
            statusCategory = statusCategory,
            recordType = recordType
        )
        loadQueries(reset = true)
    }

    fun refresh() {
        if (subTab.value == QueriesSubTab.QUERY_LOG) {
            loadQueries(reset = true, isPullRefresh = true)
        } else {
            fetchLogChunk(reset = true)
        }
    }

    fun loadMore() {
        val cursor = nextCursor.value ?: return
        if (isLoadingMore.value || isLoading.value) return
        val instanceId = uiState.value.activeInstance?.id ?: return

        viewModelScope.launch {
            isLoadingMore.value = true
            val result = queriesRepository.fetchQueries(
                instanceId = instanceId,
                filter = filter.value,
                cursor = cursor
            )
            isLoadingMore.value = false
            result.fold(
                onSuccess = { page ->
                    val existingIds = entries.value.mapTo(HashSet()) { it.id }
                    val merged = entries.value + page.entries.filter { it.id !in existingIds }
                    entries.value = merged
                    nextCursor.value = page.nextCursor
                    recordsTotal.value = page.recordsTotal
                    recordsFiltered.value = page.recordsFiltered
                },
                onFailure = { error ->
                    userMessage.value = error.message ?: "Error al cargar más consultas"
                }
            )
        }
    }

    fun selectEntry(entry: QueryLogEntry?) {
        selectedEntry.value = entry
    }

    fun allowDomain(domain: String) {
        val instanceId = uiState.value.activeInstance?.id ?: return
        viewModelScope.launch {
            isMutatingDomain.value = true
            val result = queriesRepository.allowExactDomain(instanceId, domain)
            isMutatingDomain.value = false
            result.fold(
                onSuccess = {
                    userMessage.value = "Dominio \"$domain\" añadido a Permitidos"
                    selectedEntry.value = null
                },
                onFailure = { error ->
                    userMessage.value = error.message ?: "No se pudo permitir el dominio"
                }
            )
        }
    }

    fun blockDomain(domain: String) {
        val instanceId = uiState.value.activeInstance?.id ?: return
        viewModelScope.launch {
            isMutatingDomain.value = true
            val result = queriesRepository.blockExactDomain(instanceId, domain)
            isMutatingDomain.value = false
            result.fold(
                onSuccess = {
                    userMessage.value = "Dominio \"$domain\" añadido a Bloqueados"
                    selectedEntry.value = null
                },
                onFailure = { error ->
                    userMessage.value = error.message ?: "No se pudo bloquear el dominio"
                }
            )
        }
    }

    fun openLiveLogs(source: LogSource) {
        val sourceChanged = logSource.value != source
        if (sourceChanged) {
            logSource.value = source
            lastNextId = null
            lastPid = null
            logLines.value = emptyList()
        }
        subTab.value = QueriesSubTab.LIVE_LOGS
        if (sourceChanged || logLines.value.isEmpty()) {
            fetchLogChunk(reset = true)
        }
        restartLogPollingIfActive()
    }

    fun selectLogSource(source: LogSource) {
        if (logSource.value == source) return
        logSource.value = source
        lastNextId = null
        lastPid = null
        logLines.value = emptyList()
        fetchLogChunk(reset = true)
    }

    fun toggleTailStreaming() {
        val next = !isTailStreaming.value
        isTailStreaming.value = next
        restartLogPollingIfActive()
    }

    fun clearLogsView() {
        logLines.value = emptyList()
    }

    fun clearMessage() {
        userMessage.value = null
    }

    private fun loadQueries(reset: Boolean, isPullRefresh: Boolean = false) {
        val instanceId = uiState.value.activeInstance?.id ?: return
        viewModelScope.launch {
            if (isPullRefresh) {
                isRefreshing.value = true
            } else if (reset && entries.value.isEmpty()) {
                isLoading.value = true
            } else {
                isRefreshing.value = true
            }
            errorMessage.value = null

            val result = queriesRepository.fetchQueries(
                instanceId = instanceId,
                filter = filter.value,
                cursor = null
            )
            isLoading.value = false
            isRefreshing.value = false

            result.fold(
                onSuccess = { page ->
                    entries.value = page.entries
                    nextCursor.value = page.nextCursor
                    recordsTotal.value = page.recordsTotal
                    recordsFiltered.value = page.recordsFiltered
                },
                onFailure = { error ->
                    if (entries.value.isEmpty()) {
                        errorMessage.value = error.message ?: "No se pudo cargar el Query Log"
                    } else {
                        userMessage.value = error.message ?: "Error al actualizar consultas"
                    }
                }
            )
        }
    }

    private fun restartLogPollingIfActive() {
        logPollingJob?.cancel()
        if (subTab.value != QueriesSubTab.LIVE_LOGS || !isTailStreaming.value) return
        logPollingJob = viewModelScope.launch {
            while (isActive) {
                fetchLogChunk(reset = false)
                delay(2_500L)
            }
        }
    }

    private fun fetchLogChunk(reset: Boolean) {
        val instanceId = uiState.value.activeInstance?.id ?: return
        viewModelScope.launch {
            if (reset) {
                lastNextId = null
                lastPid = null
                isLoadingLogs.value = true
            }
            logErrorMessage.value = null

            val result = queriesRepository.fetchLogs(
                instanceId = instanceId,
                source = logSource.value,
                nextId = lastNextId
            )
            isLoadingLogs.value = false

            result.fold(
                onSuccess = { chunk ->
                    val pidChanged = lastPid != null && chunk.pid != null && lastPid != chunk.pid
                    if (pidChanged || reset) {
                        logLines.value = chunk.lines.takeLast(500)
                    } else if (chunk.lines.isNotEmpty()) {
                        logLines.value = (logLines.value + chunk.lines).takeLast(500)
                    }
                    lastPid = chunk.pid
                    lastNextId = chunk.nextId
                },
                onFailure = { error ->
                    logErrorMessage.value = error.message ?: "No se pudieron leer los logs"
                }
            )
        }
    }

    override fun onCleared() {
        logPollingJob?.cancel()
        searchDebounceJob?.cancel()
        super.onCleared()
    }

    class Factory(
        private val instancesRepository: InstancesRepository,
        private val queriesRepository: QueriesRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return QueriesViewModel(instancesRepository, queriesRepository) as T
        }
    }
}
