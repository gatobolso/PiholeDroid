package com.gatobolso.piholedroid.ui.queries

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gatobolso.piholedroid.domain.model.LogLine
import com.gatobolso.piholedroid.domain.model.LogSource
import com.gatobolso.piholedroid.domain.model.QueryLogEntry
import com.gatobolso.piholedroid.domain.model.QueryStatusCategory
import com.gatobolso.piholedroid.ui.theme.PiHoleAmber
import com.gatobolso.piholedroid.ui.theme.PiHoleDroidTheme
import com.gatobolso.piholedroid.ui.theme.PiHoleGreen
import com.gatobolso.piholedroid.ui.theme.PiHoleRed
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date

@Composable
fun QueriesRoute(
    viewModel: QueriesViewModel,
    contentPadding: PaddingValues,
    onShowMessage: (String) -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(uiState.userMessage) {
        val msg = uiState.userMessage
        if (msg != null) {
            onShowMessage(msg)
            viewModel.clearMessage()
        }
    }

    QueriesContent(
        uiState = uiState,
        contentPadding = contentPadding,
        onSelectSubTab = viewModel::selectSubTab,
        onDomainQueryChange = viewModel::onDomainQueryChange,
        onClientFilterChange = viewModel::onClientFilterChange,
        onStatusCategoryChange = viewModel::onStatusCategoryChange,
        onRecordTypeChange = viewModel::onRecordTypeChange,
        onToggleDiskMode = viewModel::onToggleDiskMode,
        onRefresh = viewModel::refresh,
        onLoadMore = viewModel::loadMore,
        onSelectEntry = viewModel::selectEntry,
        onAllowDomain = viewModel::allowDomain,
        onBlockDomain = viewModel::blockDomain,
        onSelectLogSource = viewModel::selectLogSource,
        onToggleTailStreaming = viewModel::toggleTailStreaming,
        onClearLogs = viewModel::clearLogsView
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QueriesContent(
    uiState: QueriesUiState,
    contentPadding: PaddingValues,
    onSelectSubTab: (QueriesSubTab) -> Unit,
    onDomainQueryChange: (String) -> Unit,
    onClientFilterChange: (String) -> Unit,
    onStatusCategoryChange: (QueryStatusCategory) -> Unit,
    onRecordTypeChange: (String?) -> Unit,
    onToggleDiskMode: () -> Unit,
    onRefresh: () -> Unit,
    onLoadMore: () -> Unit,
    onSelectEntry: (QueryLogEntry?) -> Unit,
    onAllowDomain: (String) -> Unit,
    onBlockDomain: (String) -> Unit,
    onSelectLogSource: (LogSource) -> Unit,
    onToggleTailStreaming: () -> Unit,
    onClearLogs: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = contentPadding.calculateTopPadding())
    ) {
        PrimaryTabRow(selectedTabIndex = uiState.subTab.ordinal) {
            QueriesSubTab.entries.forEach { tab ->
                Tab(
                    selected = uiState.subTab == tab,
                    onClick = { onSelectSubTab(tab) },
                    text = { Text(tab.label) }
                )
            }
        }

        when (uiState.subTab) {
            QueriesSubTab.QUERY_LOG -> QueryLogPane(
                uiState = uiState,
                bottomPadding = contentPadding.calculateBottomPadding(),
                onDomainQueryChange = onDomainQueryChange,
                onClientFilterChange = onClientFilterChange,
                onStatusCategoryChange = onStatusCategoryChange,
                onRecordTypeChange = onRecordTypeChange,
                onToggleDiskMode = onToggleDiskMode,
                onRefresh = onRefresh,
                onLoadMore = onLoadMore,
                onSelectEntry = onSelectEntry,
                onAllowDomain = onAllowDomain,
                onBlockDomain = onBlockDomain
            )

            QueriesSubTab.LIVE_LOGS -> LiveLogsPane(
                uiState = uiState,
                bottomPadding = contentPadding.calculateBottomPadding(),
                onSelectLogSource = onSelectLogSource,
                onToggleTailStreaming = onToggleTailStreaming,
                onRefresh = onRefresh,
                onClearLogs = onClearLogs
            )
        }
    }

    uiState.selectedEntry?.let { entry ->
        QueryDetailBottomSheet(
            entry = entry,
            isMutating = uiState.isMutatingDomain,
            onDismiss = { onSelectEntry(null) },
            onAllowDomain = { onAllowDomain(entry.domain) },
            onBlockDomain = { onBlockDomain(entry.domain) },
            onFilterByClient = {
                onClientFilterChange(entry.clientIp)
                onSelectEntry(null)
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun QueryLogPane(
    uiState: QueriesUiState,
    bottomPadding: androidx.compose.ui.unit.Dp,
    onDomainQueryChange: (String) -> Unit,
    onClientFilterChange: (String) -> Unit,
    onStatusCategoryChange: (QueryStatusCategory) -> Unit,
    onRecordTypeChange: (String?) -> Unit,
    onToggleDiskMode: () -> Unit,
    onRefresh: () -> Unit,
    onLoadMore: () -> Unit,
    onSelectEntry: (QueryLogEntry?) -> Unit,
    onAllowDomain: (String) -> Unit,
    onBlockDomain: (String) -> Unit
) {
    val locale = LocalLocale.current.platformLocale
    val nf = remember(locale) { NumberFormat.getIntegerInstance(locale) }
    val timeFormat = remember(locale) { SimpleDateFormat("HH:mm:ss", locale) }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = uiState.filter.domainQuery,
                onValueChange = onDomainQueryChange,
                placeholder = { Text("Buscar dominio (admite * comodín)") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (uiState.filter.domainQuery.isNotEmpty()) {
                        IconButton(onClick = { onDomainQueryChange("") }) {
                            Icon(Icons.Default.Clear, contentDescription = "Limpiar")
                        }
                    }
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            // Status filter chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                QueryStatusCategory.entries.forEach { category ->
                    FilterChip(
                        selected = uiState.filter.statusCategory == category,
                        onClick = { onStatusCategoryChange(category) },
                        label = { Text(category.label) }
                    )
                }
            }

            // Record types + disk + client filter chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = uiState.filter.fromDisk,
                    onClick = onToggleDiskMode,
                    leadingIcon = {
                        Icon(
                            Icons.Default.Storage,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = { Text("Base histórica") }
                )

                if (uiState.filter.clientIp.isNotBlank()) {
                    FilterChip(
                        selected = true,
                        onClick = { onClientFilterChange("") },
                        leadingIcon = {
                            Icon(
                                Icons.Default.FilterList,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        trailingIcon = {
                            Icon(
                                Icons.Default.Clear,
                                contentDescription = "Quitar cliente",
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = { Text("Cliente: ${uiState.filter.clientIp}") }
                    )
                }

                listOf(null to "Tipo: Todos", "A" to "A", "AAAA" to "AAAA", "HTTPS" to "HTTPS", "PTR" to "PTR", "TXT" to "TXT")
                    .forEach { item ->
                        FilterChip(
                            selected = uiState.filter.recordType == item.first,
                            onClick = { onRecordTypeChange(item.first) },
                            label = { Text(item.second) }
                        )
                    }
            }

            if (uiState.recordsTotal > 0L || uiState.entries.isNotEmpty()) {
                Text(
                    text = "Mostrando ${nf.format(uiState.entries.size)} de ${nf.format(uiState.recordsFiltered)} filtradas (${nf.format(uiState.recordsTotal)} totales)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        HorizontalDivider()

        if (uiState.isLoading && uiState.entries.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = bottomPadding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else if (uiState.errorMessage != null && uiState.entries.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp)
                    .padding(bottom = bottomPadding),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = uiState.errorMessage,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Button(onClick = onRefresh) { Text("Reintentar") }
                }
            }
        } else {
            PullToRefreshBox(
                isRefreshing = uiState.isRefreshing,
                onRefresh = onRefresh,
                modifier = Modifier
                    .fillMaxSize()
                    .consumeWindowInsets(PaddingValues(bottom = bottomPadding))
            ) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 12.dp,
                        end = 12.dp,
                        top = 8.dp,
                        bottom = bottomPadding + 16.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (uiState.entries.isEmpty()) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 36.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "No hay consultas que coincidan con los filtros",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        items(
                            items = uiState.entries,
                            key = { it.id }
                        ) { entry ->
                            QueryRowCard(
                                entry = entry,
                                timeText = timeFormat.format(Date((entry.timestampEpochSec * 1000.0).toLong())),
                                onClick = { onSelectEntry(entry) },
                                onQuickAllow = { onAllowDomain(entry.domain) },
                                onQuickBlock = { onBlockDomain(entry.domain) }
                            )
                        }

                        if (uiState.nextCursor != null) {
                            item {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    OutlinedButton(
                                        onClick = onLoadMore,
                                        enabled = !uiState.isLoadingMore
                                    ) {
                                        if (uiState.isLoadingMore) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(16.dp),
                                                strokeWidth = 2.dp
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                        }
                                        Text("Cargar más antiguas")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QueryRowCard(
    entry: QueryLogEntry,
    timeText: String,
    onClick: () -> Unit,
    onQuickAllow: () -> Unit,
    onQuickBlock: () -> Unit
) {
    val locale = LocalLocale.current.platformLocale
    val statusColor = when {
        entry.isBlocked -> PiHoleRed
        entry.isCached -> PiHoleGreen
        else -> Color(0xFF1E88E5)
    }

    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        color = statusColor.copy(alpha = 0.14f),
                        shape = MaterialTheme.shapes.extraSmall
                    ) {
                        Text(
                            text = entry.status,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = statusColor,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerHighest,
                        shape = MaterialTheme.shapes.extraSmall
                    ) {
                        Text(
                            text = entry.type,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                        )
                    }
                    Text(
                        text = timeText,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Text(
                    text = entry.domain,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                val replyDetail = buildString {
                    append(entry.clientDisplay)
                    if (!entry.replyType.isNullOrBlank()) {
                        append(" · ")
                        append(entry.replyType)
                    }
                    entry.replyTimeMs?.let { ms ->
                        append(" (")
                        append(String.format(locale, "%.1f", ms))
                        append(" ms)")
                    }
                }
                Text(
                    text = replyDetail,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (entry.isBlocked) {
                IconButton(onClick = onQuickAllow) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = "Permitir dominio",
                        tint = PiHoleGreen
                    )
                }
            } else {
                IconButton(onClick = onQuickBlock) {
                    Icon(
                        imageVector = Icons.Default.Block,
                        contentDescription = "Bloquear dominio",
                        tint = PiHoleRed
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun QueryDetailBottomSheet(
    entry: QueryLogEntry,
    isMutating: Boolean,
    onDismiss: () -> Unit,
    onAllowDomain: () -> Unit,
    onBlockDomain: () -> Unit,
    onFilterByClient: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val locale = LocalLocale.current.platformLocale
    val fullTime = remember(locale) { SimpleDateFormat("dd/MM/yyyy HH:mm:ss", locale) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = entry.domain,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )

            DetailRow("Estado", entry.status)
            DetailRow("Tipo", entry.type)
            DetailRow("Fecha", fullTime.format(Date((entry.timestampEpochSec * 1000.0).toLong())))
            DetailRow("Cliente", entry.clientDisplay)
            entry.cname?.let { DetailRow("CNAME", it) }
            entry.upstream?.let { DetailRow("Upstream", it) }
            entry.replyType?.let { DetailRow("Respuesta", it) }
            entry.replyTimeMs?.let { DetailRow("Latencia", "${String.format(locale, "%.2f", it)} ms") }
            entry.dnssec?.let { DetailRow("DNSSEC", it) }
            entry.listId?.takeIf { it >= 0 }?.let { DetailRow("ID de lista", it.toString()) }
            entry.edeCode?.let { code ->
                DetailRow("EDE ($code)", entry.edeText ?: "-")
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onAllowDomain,
                    enabled = !isMutating,
                    colors = ButtonDefaults.buttonColors(containerColor = PiHoleGreen),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Permitir")
                }
                Button(
                    onClick = onBlockDomain,
                    enabled = !isMutating,
                    colors = ButtonDefaults.buttonColors(containerColor = PiHoleRed),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Block, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Bloquear")
                }
            }

            OutlinedButton(
                onClick = onFilterByClient,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.FilterList, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Filtrar consultas de ${entry.clientIp}")
            }
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun LiveLogsPane(
    uiState: QueriesUiState,
    bottomPadding: androidx.compose.ui.unit.Dp,
    onSelectLogSource: (LogSource) -> Unit,
    onToggleTailStreaming: () -> Unit,
    onRefresh: () -> Unit,
    onClearLogs: () -> Unit
) {
    val listState = rememberLazyListState()
    val locale = LocalLocale.current.platformLocale
    val timeFormatter = remember(locale) { SimpleDateFormat("HH:mm:ss", locale) }

    LaunchedEffect(uiState.logLines.size) {
        if (uiState.logLines.isNotEmpty() && uiState.isTailStreaming) {
            listState.animateScrollToItem(uiState.logLines.lastIndex)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LogSource.entries.forEach { source ->
                FilterChip(
                    selected = uiState.logSource == source,
                    onClick = { onSelectLogSource(source) },
                    label = { Text(source.label) }
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onToggleTailStreaming) {
                Icon(
                    imageVector = if (uiState.isTailStreaming) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(if (uiState.isTailStreaming) "Pausar tail" else "Reanudar tail")
            }
            TextButton(onClick = onRefresh) {
                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Recargar")
            }
            Spacer(modifier = Modifier.weight(1f))
            IconButton(onClick = onClearLogs) {
                Icon(Icons.Default.DeleteSweep, contentDescription = "Limpiar vista")
            }
        }

        uiState.logErrorMessage?.let { err ->
            Text(
                text = err,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surfaceContainerLowest)
        ) {
            if (uiState.isLoadingLogs && uiState.logLines.isEmpty()) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 12.dp,
                        end = 12.dp,
                        top = 8.dp,
                        bottom = bottomPadding + 16.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(uiState.logLines) { line ->
                        LogLineRow(line = line, timeFormatter = timeFormatter)
                    }
                }
            }
        }
    }
}

@Composable
private fun LogLineRow(
    line: LogLine,
    timeFormatter: SimpleDateFormat
) {
    val lineColor = when (line.priority?.uppercase()) {
        "CRIT", "ERR", "ERROR" -> PiHoleRed
        "WARN", "WARNING" -> PiHoleAmber
        else -> MaterialTheme.colorScheme.onSurface
    }
    val prefix = line.timestampEpochSec?.let { ts ->
        timeFormatter.format(Date(ts * 1000L)) + " "
    }.orEmpty()

    Text(
        text = "$prefix${line.message}",
        fontFamily = FontFamily.Monospace,
        fontSize = 11.sp,
        lineHeight = 15.sp,
        color = lineColor
    )
}

@Preview(showBackground = true)
@Composable
private fun QueriesContentPreview() {
    PiHoleDroidTheme {
        QueriesContent(
            uiState = QueriesUiState(
                entries = listOf(
                    QueryLogEntry(
                        id = 1L,
                        timestampEpochSec = 1742782000.0,
                        type = "A",
                        domain = "doubleclick.net",
                        cname = null,
                        status = "GRAVITY",
                        clientIp = "192.168.1.40",
                        clientName = "smart-tv.lan",
                        dnssec = "INSECURE",
                        replyType = "IP",
                        replyTimeMs = 0.2,
                        listId = 1,
                        upstream = null,
                        edeCode = null,
                        edeText = null
                    ),
                    QueryLogEntry(
                        id = 2L,
                        timestampEpochSec = 1742781998.0,
                        type = "HTTPS",
                        domain = "api.github.com",
                        cname = null,
                        status = "CACHE",
                        clientIp = "192.168.1.25",
                        clientName = "desktop.lan",
                        dnssec = "SECURE",
                        replyType = "IP",
                        replyTimeMs = 0.1,
                        listId = null,
                        upstream = "1.1.1.1#53",
                        edeCode = null,
                        edeText = null
                    )
                ),
                recordsTotal = 14820L,
                recordsFiltered = 2L
            ),
            contentPadding = PaddingValues(0.dp),
            onSelectSubTab = {},
            onDomainQueryChange = {},
            onClientFilterChange = {},
            onStatusCategoryChange = {},
            onRecordTypeChange = {},
            onToggleDiskMode = {},
            onRefresh = {},
            onLoadMore = {},
            onSelectEntry = {},
            onAllowDomain = {},
            onBlockDomain = {},
            onSelectLogSource = {},
            onToggleTailStreaming = {},
            onClearLogs = {}
        )
    }
}
