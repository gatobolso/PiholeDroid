package com.gatobolso.piholedroid.ui.lists

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gatobolso.piholedroid.domain.model.AdlistEntry
import com.gatobolso.piholedroid.domain.model.AdlistStatus
import com.gatobolso.piholedroid.domain.model.AdlistType
import com.gatobolso.piholedroid.domain.model.ConfiguredClient
import com.gatobolso.piholedroid.domain.model.DomainRule
import com.gatobolso.piholedroid.domain.model.DomainRuleKind
import com.gatobolso.piholedroid.domain.model.DomainRuleType
import com.gatobolso.piholedroid.domain.model.ListsOverviewSnapshot
import com.gatobolso.piholedroid.domain.model.PiHoleGroup
import com.gatobolso.piholedroid.domain.model.SuggestedClient
import com.gatobolso.piholedroid.ui.theme.PiHoleAmber
import com.gatobolso.piholedroid.ui.theme.PiHoleDroidTheme
import com.gatobolso.piholedroid.ui.theme.PiHoleGreen
import com.gatobolso.piholedroid.ui.theme.PiHoleRed
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date

@Composable
fun ListsRoute(
    viewModel: ListsViewModel,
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

    ListsContent(
        uiState = uiState,
        contentPadding = contentPadding,
        onSelectSubTab = viewModel::selectSubTab,
        onSearchQueryChange = viewModel::onSearchQueryChange,
        onDomainTypeFilterChange = viewModel::onDomainTypeFilterChange,
        onDomainKindFilterChange = viewModel::onDomainKindFilterChange,
        onAdlistTypeFilterChange = viewModel::onAdlistTypeFilterChange,
        onRefresh = viewModel::refresh,
        onAddDomain = viewModel::addDomain,
        onToggleDomain = viewModel::toggleDomain,
        onUpdateDomain = viewModel::updateDomain,
        onDeleteDomain = viewModel::deleteDomain,
        onAddList = viewModel::addList,
        onToggleList = viewModel::toggleList,
        onUpdateList = viewModel::updateList,
        onDeleteList = viewModel::deleteList,
        onAddGroup = viewModel::addGroup,
        onToggleGroup = viewModel::toggleGroup,
        onUpdateGroup = viewModel::updateGroup,
        onDeleteGroup = viewModel::deleteGroup,
        onAddClient = viewModel::addClient,
        onAddSuggestedClient = viewModel::addSuggestedClient,
        onUpdateClient = viewModel::updateClient,
        onDeleteClient = viewModel::deleteClient
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ListsContent(
    uiState: ListsUiState,
    contentPadding: PaddingValues,
    onSelectSubTab: (ListsSubTab) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onDomainTypeFilterChange: (DomainRuleType?) -> Unit,
    onDomainKindFilterChange: (DomainRuleKind?) -> Unit,
    onAdlistTypeFilterChange: (AdlistType?) -> Unit,
    onRefresh: () -> Unit,
    onAddDomain: (String, DomainRuleType, DomainRuleKind, String?, List<Int>, Boolean) -> Unit,
    onToggleDomain: (DomainRule) -> Unit,
    onUpdateDomain: (DomainRule, String?, List<Int>, Boolean) -> Unit,
    onDeleteDomain: (DomainRule) -> Unit,
    onAddList: (String, AdlistType, String?, List<Int>, Boolean) -> Unit,
    onToggleList: (AdlistEntry) -> Unit,
    onUpdateList: (AdlistEntry, String?, List<Int>, Boolean) -> Unit,
    onDeleteList: (AdlistEntry) -> Unit,
    onAddGroup: (String, String?, Boolean) -> Unit,
    onToggleGroup: (PiHoleGroup) -> Unit,
    onUpdateGroup: (PiHoleGroup, String, String?, Boolean) -> Unit,
    onDeleteGroup: (PiHoleGroup) -> Unit,
    onAddClient: (String, String?, List<Int>) -> Unit,
    onAddSuggestedClient: (SuggestedClient, List<Int>) -> Unit,
    onUpdateClient: (ConfiguredClient, String?, List<Int>) -> Unit,
    onDeleteClient: (ConfiguredClient) -> Unit
) {
    val bottomPadding = contentPadding.calculateBottomPadding()
    val groups = uiState.snapshot?.groups.orEmpty()
    val groupNameMap = remember(groups) { groups.associate { it.id to it.name } }

    var showCreateDomainDialog by remember { mutableStateOf(false) }
    var editingDomain by remember { mutableStateOf<DomainRule?>(null) }

    var showCreateListDialog by remember { mutableStateOf(false) }
    var editingList by remember { mutableStateOf<AdlistEntry?>(null) }

    var showCreateGroupDialog by remember { mutableStateOf(false) }
    var editingGroup by remember { mutableStateOf<PiHoleGroup?>(null) }

    var showCreateClientDialog by remember { mutableStateOf(false) }
    var prefillClientIdentifier by remember { mutableStateOf("") }
    var prefillClientComment by remember { mutableStateOf("") }
    var editingClient by remember { mutableStateOf<ConfiguredClient?>(null) }

    var deleteConfirmation by remember { mutableStateOf<Pair<String, () -> Unit>?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = contentPadding.calculateTopPadding())
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            PrimaryTabRow(selectedTabIndex = uiState.subTab.ordinal) {
                ListsSubTab.entries.forEach { tab ->
                    Tab(
                        selected = uiState.subTab == tab,
                        onClick = { onSelectSubTab(tab) },
                        text = { Text(tab.label, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                    )
                }
            }

            if (uiState.isLoading && uiState.snapshot == null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = bottomPadding),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            } else if (uiState.errorMessage != null && uiState.snapshot == null) {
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
                val snapshot = uiState.snapshot
                if (snapshot != null) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        if (uiState.subTab != ListsSubTab.GROUPS) {
                            OutlinedTextField(
                                value = uiState.searchQuery,
                                onValueChange = onSearchQueryChange,
                                placeholder = { Text("Filtrar por texto...") },
                                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                                trailingIcon = {
                                    if (uiState.searchQuery.isNotEmpty()) {
                                        IconButton(onClick = { onSearchQueryChange("") }) {
                                            Icon(Icons.Default.Clear, contentDescription = "Limpiar")
                                        }
                                    }
                                },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 8.dp)
                            )
                        }

                        PullToRefreshBox(
                            isRefreshing = uiState.isRefreshing,
                            onRefresh = onRefresh,
                            modifier = Modifier
                                .fillMaxSize()
                                .consumeWindowInsets(PaddingValues(bottom = bottomPadding))
                        ) {
                            when (uiState.subTab) {
                                ListsSubTab.DOMAINS -> DomainsTabPane(
                                    domains = snapshot.domains,
                                    searchQuery = uiState.searchQuery,
                                    typeFilter = uiState.domainTypeFilter,
                                    kindFilter = uiState.domainKindFilter,
                                    groupNameMap = groupNameMap,
                                    bottomPadding = bottomPadding,
                                    isMutating = uiState.isMutating,
                                    onTypeFilterChange = onDomainTypeFilterChange,
                                    onKindFilterChange = onDomainKindFilterChange,
                                    onToggle = onToggleDomain,
                                    onEdit = { editingDomain = it },
                                    onDelete = { rule ->
                                        deleteConfirmation =
                                            "¿Eliminar la regla \"${rule.displayDomain}\"?" to {
                                                onDeleteDomain(rule)
                                            }
                                    }
                                )

                                ListsSubTab.ADLISTS -> AdlistsTabPane(
                                    lists = snapshot.lists,
                                    searchQuery = uiState.searchQuery,
                                    typeFilter = uiState.adlistTypeFilter,
                                    groupNameMap = groupNameMap,
                                    bottomPadding = bottomPadding,
                                    isMutating = uiState.isMutating,
                                    onTypeFilterChange = onAdlistTypeFilterChange,
                                    onToggle = onToggleList,
                                    onEdit = { editingList = it },
                                    onDelete = { list ->
                                        deleteConfirmation =
                                            "¿Eliminar la lista \"${list.address}\"?" to {
                                                onDeleteList(list)
                                            }
                                    }
                                )

                                ListsSubTab.GROUPS -> GroupsTabPane(
                                    groups = snapshot.groups,
                                    bottomPadding = bottomPadding,
                                    isMutating = uiState.isMutating,
                                    onToggle = onToggleGroup,
                                    onEdit = { editingGroup = it },
                                    onDelete = { group ->
                                        deleteConfirmation =
                                            "¿Eliminar el grupo \"${group.name}\"?" to {
                                                onDeleteGroup(group)
                                            }
                                    }
                                )

                                ListsSubTab.CLIENTS -> ClientsTabPane(
                                    clients = snapshot.clients,
                                    suggestions = snapshot.suggestions,
                                    searchQuery = uiState.searchQuery,
                                    groupNameMap = groupNameMap,
                                    bottomPadding = bottomPadding,
                                    isMutating = uiState.isMutating,
                                    onEdit = { editingClient = it },
                                    onDelete = { client ->
                                        deleteConfirmation =
                                            "¿Eliminar el cliente \"${client.client}\"?" to {
                                                onDeleteClient(client)
                                            }
                                    },
                                    onAddSuggestion = { suggestion ->
                                        prefillClientIdentifier = suggestion.primaryIdentifier
                                        prefillClientComment = suggestion.names.firstOrNull()
                                            ?: suggestion.macVendor.orEmpty()
                                        showCreateClientDialog = true
                                    },
                                    onQuickAddSuggestion = { suggestion ->
                                        onAddSuggestedClient(suggestion, listOf(0))
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        if (uiState.snapshot != null) {
            FloatingActionButton(
                onClick = {
                    when (uiState.subTab) {
                        ListsSubTab.DOMAINS -> showCreateDomainDialog = true
                        ListsSubTab.ADLISTS -> showCreateListDialog = true
                        ListsSubTab.GROUPS -> showCreateGroupDialog = true
                        ListsSubTab.CLIENTS -> {
                            prefillClientIdentifier = ""
                            prefillClientComment = ""
                            showCreateClientDialog = true
                        }
                    }
                },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 16.dp, bottom = bottomPadding + 16.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = "Añadir")
            }
        }
    }

    if (showCreateDomainDialog) {
        DomainRuleDialog(
            title = "Nueva regla de dominio",
            initialDomain = "",
            domainEditable = true,
            initialType = DomainRuleType.DENY,
            initialKind = DomainRuleKind.EXACT,
            typeKindEditable = true,
            initialComment = "",
            initialGroups = listOf(0),
            initialEnabled = true,
            availableGroups = groups,
            onDismiss = { showCreateDomainDialog = false },
            onSave = { domain, type, kind, comment, selectedGroups, enabled ->
                showCreateDomainDialog = false
                onAddDomain(domain, type, kind, comment, selectedGroups, enabled)
            }
        )
    }

    editingDomain?.let { rule ->
        DomainRuleDialog(
            title = "Editar regla de dominio",
            initialDomain = rule.domain,
            domainEditable = false,
            initialType = rule.type,
            initialKind = rule.kind,
            typeKindEditable = false,
            initialComment = rule.comment.orEmpty(),
            initialGroups = rule.groups,
            initialEnabled = rule.enabled,
            availableGroups = groups,
            onDismiss = { editingDomain = null },
            onSave = { _, _, _, comment, selectedGroups, enabled ->
                editingDomain = null
                onUpdateDomain(rule, comment, selectedGroups, enabled)
            }
        )
    }

    if (showCreateListDialog) {
        AdlistDialog(
            title = "Añadir lista (Adlist / Allowlist)",
            initialAddress = "",
            addressEditable = true,
            initialType = AdlistType.BLOCK,
            typeEditable = true,
            initialComment = "",
            initialGroups = listOf(0),
            initialEnabled = true,
            availableGroups = groups,
            onDismiss = { showCreateListDialog = false },
            onSave = { address, type, comment, selectedGroups, enabled ->
                showCreateListDialog = false
                onAddList(address, type, comment, selectedGroups, enabled)
            }
        )
    }

    editingList?.let { list ->
        AdlistDialog(
            title = "Editar lista",
            initialAddress = list.address,
            addressEditable = false,
            initialType = list.type,
            typeEditable = false,
            initialComment = list.comment.orEmpty(),
            initialGroups = list.groups,
            initialEnabled = list.enabled,
            availableGroups = groups,
            onDismiss = { editingList = null },
            onSave = { _, _, comment, selectedGroups, enabled ->
                editingList = null
                onUpdateList(list, comment, selectedGroups, enabled)
            }
        )
    }

    if (showCreateGroupDialog) {
        GroupDialog(
            title = "Nuevo grupo",
            initialName = "",
            initialComment = "",
            initialEnabled = true,
            onDismiss = { showCreateGroupDialog = false },
            onSave = { name, comment, enabled ->
                showCreateGroupDialog = false
                onAddGroup(name, comment, enabled)
            }
        )
    }

    editingGroup?.let { group ->
        GroupDialog(
            title = "Editar grupo",
            initialName = group.name,
            initialComment = group.comment.orEmpty(),
            initialEnabled = group.enabled,
            onDismiss = { editingGroup = null },
            onSave = { newName, comment, enabled ->
                editingGroup = null
                onUpdateGroup(group, newName, comment, enabled)
            }
        )
    }

    if (showCreateClientDialog) {
        ClientDialog(
            title = "Configurar cliente",
            initialClient = prefillClientIdentifier,
            clientEditable = true,
            initialComment = prefillClientComment,
            initialGroups = listOf(0),
            availableGroups = groups,
            onDismiss = { showCreateClientDialog = false },
            onSave = { client, comment, selectedGroups ->
                showCreateClientDialog = false
                onAddClient(client, comment, selectedGroups)
            }
        )
    }

    editingClient?.let { client ->
        ClientDialog(
            title = "Editar cliente",
            initialClient = client.client,
            clientEditable = false,
            initialComment = client.comment.orEmpty(),
            initialGroups = client.groups,
            availableGroups = groups,
            onDismiss = { editingClient = null },
            onSave = { _, comment, selectedGroups ->
                editingClient = null
                onUpdateClient(client, comment, selectedGroups)
            }
        )
    }

    deleteConfirmation?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteConfirmation = null },
            title = { Text("Confirmar eliminación") },
            text = { Text(target.first) },
            confirmButton = {
                Button(
                    onClick = {
                        deleteConfirmation = null
                        target.second()
                    }
                ) { Text("Eliminar") }
            },
            dismissButton = {
                TextButton(onClick = { deleteConfirmation = null }) { Text("Cancelar") }
            }
        )
    }
}

@Composable
private fun DomainsTabPane(
    domains: List<DomainRule>,
    searchQuery: String,
    typeFilter: DomainRuleType?,
    kindFilter: DomainRuleKind?,
    groupNameMap: Map<Int, String>,
    bottomPadding: androidx.compose.ui.unit.Dp,
    isMutating: Boolean,
    onTypeFilterChange: (DomainRuleType?) -> Unit,
    onKindFilterChange: (DomainRuleKind?) -> Unit,
    onToggle: (DomainRule) -> Unit,
    onEdit: (DomainRule) -> Unit,
    onDelete: (DomainRule) -> Unit
) {
    val q = searchQuery.trim().lowercase()
    val filtered = remember(domains, q, typeFilter, kindFilter) {
        domains.filter { rule ->
            (typeFilter == null || rule.type == typeFilter) &&
                (kindFilter == null || rule.kind == kindFilter) &&
                (q.isEmpty() ||
                    rule.displayDomain.lowercase().contains(q) ||
                    (rule.comment?.lowercase()?.contains(q) == true))
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = typeFilter == null,
                onClick = { onTypeFilterChange(null) },
                label = { Text("Todos") }
            )
            DomainRuleType.entries.forEach { t ->
                FilterChip(
                    selected = typeFilter == t,
                    onClick = { onTypeFilterChange(if (typeFilter == t) null else t) },
                    label = { Text(t.label) }
                )
            }
            DomainRuleKind.entries.forEach { k ->
                FilterChip(
                    selected = kindFilter == k,
                    onClick = { onKindFilterChange(if (kindFilter == k) null else k) },
                    label = { Text(k.label) }
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 8.dp,
                bottom = bottomPadding + 88.dp
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (filtered.isEmpty()) {
                item { EmptyListMessage("No hay reglas de dominio que coincidan.") }
            } else {
                items(items = filtered, key = { "${it.id}_${it.domain}" }) { rule ->
                    val badgeColor = if (rule.type == DomainRuleType.ALLOW) PiHoleGreen else PiHoleRed
                    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                BadgeTag(text = rule.type.label, color = badgeColor)
                                BadgeTag(
                                    text = rule.kind.label,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                                Spacer(modifier = Modifier.weight(1f))
                                Switch(
                                    checked = rule.enabled,
                                    onCheckedChange = { onToggle(rule) },
                                    enabled = !isMutating
                                )
                            }
                            Text(
                                text = rule.displayDomain,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            if (!rule.comment.isNullOrBlank()) {
                                Text(
                                    text = rule.comment,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Grupos: ${formatGroupNames(rule.groups, groupNameMap)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row {
                                    IconButton(onClick = { onEdit(rule) }, enabled = !isMutating) {
                                        Icon(Icons.Default.Edit, contentDescription = "Editar")
                                    }
                                    IconButton(onClick = { onDelete(rule) }, enabled = !isMutating) {
                                        Icon(
                                            Icons.Default.DeleteOutline,
                                            contentDescription = "Eliminar",
                                            tint = MaterialTheme.colorScheme.error
                                        )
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
private fun AdlistsTabPane(
    lists: List<AdlistEntry>,
    searchQuery: String,
    typeFilter: AdlistType?,
    groupNameMap: Map<Int, String>,
    bottomPadding: androidx.compose.ui.unit.Dp,
    isMutating: Boolean,
    onTypeFilterChange: (AdlistType?) -> Unit,
    onToggle: (AdlistEntry) -> Unit,
    onEdit: (AdlistEntry) -> Unit,
    onDelete: (AdlistEntry) -> Unit
) {
    val locale = LocalLocale.current.platformLocale
    val nf = remember(locale) { NumberFormat.getIntegerInstance(locale) }
    val dateFmt = remember(locale) { SimpleDateFormat("dd/MM HH:mm", locale) }

    val q = searchQuery.trim().lowercase()
    val filtered = remember(lists, q, typeFilter) {
        lists.filter { entry ->
            (typeFilter == null || entry.type == typeFilter) &&
                (q.isEmpty() ||
                    entry.address.lowercase().contains(q) ||
                    (entry.comment?.lowercase()?.contains(q) == true))
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = typeFilter == null,
                onClick = { onTypeFilterChange(null) },
                label = { Text("Todas (${lists.size})") }
            )
            AdlistType.entries.forEach { t ->
                FilterChip(
                    selected = typeFilter == t,
                    onClick = { onTypeFilterChange(if (typeFilter == t) null else t) },
                    label = { Text(t.label) }
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 8.dp,
                bottom = bottomPadding + 88.dp
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (filtered.isEmpty()) {
                item { EmptyListMessage("No hay listas configuradas que coincidan.") }
            } else {
                items(items = filtered, key = { "${it.id}_${it.address}" }) { entry ->
                    val statusColor = when (entry.status) {
                        AdlistStatus.DOWNLOADED, AdlistStatus.UNCHANGED -> PiHoleGreen
                        AdlistStatus.NOT_UPDATED, AdlistStatus.UNAVAILABLE_CACHED -> PiHoleAmber
                        AdlistStatus.UNAVAILABLE_NO_CACHE -> PiHoleRed
                    }
                    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                BadgeTag(
                                    text = entry.type.label,
                                    color = if (entry.type == AdlistType.ALLOW) PiHoleGreen else Color(0xFF1E88E5)
                                )
                                BadgeTag(text = entry.status.label, color = statusColor)
                                Spacer(modifier = Modifier.weight(1f))
                                Switch(
                                    checked = entry.enabled,
                                    onCheckedChange = { onToggle(entry) },
                                    enabled = !isMutating
                                )
                            }
                            Text(
                                text = entry.address,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            val statsLine = buildString {
                                append("${nf.format(entry.numberOfDomains)} dominios")
                                if (entry.invalidDomains > 0) {
                                    append(" · ${nf.format(entry.invalidDomains)} inválidos")
                                }
                                entry.dateUpdated?.takeIf { it > 0L }?.let { ts ->
                                    append(" · Act: ${dateFmt.format(Date(ts * 1000L))}")
                                }
                            }
                            Text(
                                text = statsLine,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (!entry.comment.isNullOrBlank()) {
                                Text(
                                    text = entry.comment,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Grupos: ${formatGroupNames(entry.groups, groupNameMap)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row {
                                    IconButton(onClick = { onEdit(entry) }, enabled = !isMutating) {
                                        Icon(Icons.Default.Edit, contentDescription = "Editar")
                                    }
                                    IconButton(onClick = { onDelete(entry) }, enabled = !isMutating) {
                                        Icon(
                                            Icons.Default.DeleteOutline,
                                            contentDescription = "Eliminar",
                                            tint = MaterialTheme.colorScheme.error
                                        )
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
private fun GroupsTabPane(
    groups: List<PiHoleGroup>,
    bottomPadding: androidx.compose.ui.unit.Dp,
    isMutating: Boolean,
    onToggle: (PiHoleGroup) -> Unit,
    onEdit: (PiHoleGroup) -> Unit,
    onDelete: (PiHoleGroup) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 12.dp,
            bottom = bottomPadding + 88.dp
        ),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (groups.isEmpty()) {
            item { EmptyListMessage("No hay grupos disponibles.") }
        } else {
            items(items = groups, key = { it.id }) { group ->
                ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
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
                                BadgeTag(
                                    text = "ID ${group.id}",
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = group.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            if (!group.comment.isNullOrBlank()) {
                                Text(
                                    text = group.comment,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = group.enabled,
                            onCheckedChange = { onToggle(group) },
                            enabled = !isMutating
                        )
                        IconButton(onClick = { onEdit(group) }, enabled = !isMutating) {
                            Icon(Icons.Default.Edit, contentDescription = "Editar")
                        }
                        if (group.id != 0) {
                            IconButton(onClick = { onDelete(group) }, enabled = !isMutating) {
                                Icon(
                                    Icons.Default.DeleteOutline,
                                    contentDescription = "Eliminar",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ClientsTabPane(
    clients: List<ConfiguredClient>,
    suggestions: List<SuggestedClient>,
    searchQuery: String,
    groupNameMap: Map<Int, String>,
    bottomPadding: androidx.compose.ui.unit.Dp,
    isMutating: Boolean,
    onEdit: (ConfiguredClient) -> Unit,
    onDelete: (ConfiguredClient) -> Unit,
    onAddSuggestion: (SuggestedClient) -> Unit,
    onQuickAddSuggestion: (SuggestedClient) -> Unit
) {
    val q = searchQuery.trim().lowercase()
    val filteredClients = remember(clients, q) {
        clients.filter { c ->
            q.isEmpty() ||
                c.client.lowercase().contains(q) ||
                (c.name?.lowercase()?.contains(q) == true) ||
                (c.comment?.lowercase()?.contains(q) == true)
        }
    }
    val filteredSuggestions = remember(suggestions, q) {
        suggestions.filter { s ->
            q.isEmpty() ||
                s.displayName.lowercase().contains(q) ||
                (s.hwaddr?.lowercase()?.contains(q) == true) ||
                s.addresses.any { it.lowercase().contains(q) }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 8.dp,
            bottom = bottomPadding + 88.dp
        ),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text(
                text = "Clientes configurados (${filteredClients.size})",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
        }

        if (filteredClients.isEmpty()) {
            item { EmptyListMessage("Sin clientes configurados.") }
        } else {
            items(items = filteredClients, key = { "${it.id}_${it.client}" }) { client ->
                ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = client.displayTitle,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            if (!client.comment.isNullOrBlank()) {
                                Text(
                                    text = client.comment,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = "Grupos: ${formatGroupNames(client.groups, groupNameMap)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { onEdit(client) }, enabled = !isMutating) {
                            Icon(Icons.Default.Edit, contentDescription = "Editar")
                        }
                        IconButton(onClick = { onDelete(client) }, enabled = !isMutating) {
                            Icon(
                                Icons.Default.DeleteOutline,
                                contentDescription = "Eliminar",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }

        if (filteredSuggestions.isNotEmpty()) {
            item {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Clientes detectados (sugerencias: ${filteredSuggestions.size})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
            }
            items(
                items = filteredSuggestions,
                key = { s -> "${s.hwaddr}_${s.addresses.firstOrNull()}" }
            ) { suggestion ->
                ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = suggestion.displayName,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                            val meta = listOfNotNull(
                                suggestion.addresses.joinToString(", ").takeIf { it.isNotBlank() },
                                suggestion.hwaddr?.takeIf { it.isNotBlank() },
                                suggestion.macVendor?.takeIf { it.isNotBlank() }
                            ).joinToString(" · ")
                            if (meta.isNotBlank()) {
                                Text(
                                    text = meta,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        TextButton(
                            onClick = { onAddSuggestion(suggestion) },
                            enabled = !isMutating
                        ) {
                            Text("Editar")
                        }
                        IconButton(
                            onClick = { onQuickAddSuggestion(suggestion) },
                            enabled = !isMutating
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "Añadir rápido")
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GroupSelectorChips(
    availableGroups: List<PiHoleGroup>,
    selectedIds: Set<Int>,
    onToggleGroupId: (Int) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = "Grupos asignados",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            val effectiveGroups = availableGroups.ifEmpty {
                listOf(PiHoleGroup(id = 0, name = "Default", comment = null, enabled = true))
            }
            effectiveGroups.forEach { g ->
                FilterChip(
                    selected = g.id in selectedIds,
                    onClick = { onToggleGroupId(g.id) },
                    label = { Text(g.name) }
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DomainRuleDialog(
    title: String,
    initialDomain: String,
    domainEditable: Boolean,
    initialType: DomainRuleType,
    initialKind: DomainRuleKind,
    typeKindEditable: Boolean,
    initialComment: String,
    initialGroups: List<Int>,
    initialEnabled: Boolean,
    availableGroups: List<PiHoleGroup>,
    onDismiss: () -> Unit,
    onSave: (String, DomainRuleType, DomainRuleKind, String?, List<Int>, Boolean) -> Unit
) {
    var domain by remember { mutableStateOf(initialDomain) }
    var type by remember { mutableStateOf(initialType) }
    var kind by remember { mutableStateOf(initialKind) }
    var comment by remember { mutableStateOf(initialComment) }
    var selectedGroups by remember { mutableStateOf(initialGroups.toSet()) }
    var enabled by remember { mutableStateOf(initialEnabled) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = domain,
                    onValueChange = { domain = it },
                    label = { Text(if (kind == DomainRuleKind.REGEX) "Expresión Regex" else "Dominio") },
                    enabled = domainEditable,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (typeKindEditable) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DomainRuleType.entries.forEach { t ->
                            FilterChip(
                                selected = type == t,
                                onClick = { type = t },
                                label = { Text(t.label) }
                            )
                        }
                        DomainRuleKind.entries.forEach { k ->
                            FilterChip(
                                selected = kind == k,
                                onClick = { kind = k },
                                label = { Text(k.label) }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = comment,
                    onValueChange = { comment = it },
                    label = { Text("Comentario (opcional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Regla activa", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = enabled, onCheckedChange = { enabled = it })
                }
                GroupSelectorChips(
                    availableGroups = availableGroups,
                    selectedIds = selectedGroups,
                    onToggleGroupId = { id ->
                        selectedGroups = if (id in selectedGroups) selectedGroups - id else selectedGroups + id
                    }
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        domain,
                        type,
                        kind,
                        comment.takeIf { it.isNotBlank() },
                        selectedGroups.toList(),
                        enabled
                    )
                },
                enabled = domain.isNotBlank()
            ) { Text("Guardar") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdlistDialog(
    title: String,
    initialAddress: String,
    addressEditable: Boolean,
    initialType: AdlistType,
    typeEditable: Boolean,
    initialComment: String,
    initialGroups: List<Int>,
    initialEnabled: Boolean,
    availableGroups: List<PiHoleGroup>,
    onDismiss: () -> Unit,
    onSave: (String, AdlistType, String?, List<Int>, Boolean) -> Unit
) {
    var address by remember { mutableStateOf(initialAddress) }
    var type by remember { mutableStateOf(initialType) }
    var comment by remember { mutableStateOf(initialComment) }
    var selectedGroups by remember { mutableStateOf(initialGroups.toSet()) }
    var enabled by remember { mutableStateOf(initialEnabled) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text("URL de la lista") },
                    placeholder = { Text("https://...") },
                    enabled = addressEditable,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (typeEditable) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AdlistType.entries.forEach { t ->
                            FilterChip(
                                selected = type == t,
                                onClick = { type = t },
                                label = { Text(t.label) }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = comment,
                    onValueChange = { comment = it },
                    label = { Text("Comentario (opcional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Lista activa", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = enabled, onCheckedChange = { enabled = it })
                }
                GroupSelectorChips(
                    availableGroups = availableGroups,
                    selectedIds = selectedGroups,
                    onToggleGroupId = { id ->
                        selectedGroups = if (id in selectedGroups) selectedGroups - id else selectedGroups + id
                    }
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        address,
                        type,
                        comment.takeIf { it.isNotBlank() },
                        selectedGroups.toList(),
                        enabled
                    )
                },
                enabled = address.isNotBlank()
            ) { Text("Guardar") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@Composable
private fun GroupDialog(
    title: String,
    initialName: String,
    initialComment: String,
    initialEnabled: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, String?, Boolean) -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    var comment by remember { mutableStateOf(initialComment) }
    var enabled by remember { mutableStateOf(initialEnabled) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nombre del grupo") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = comment,
                    onValueChange = { comment = it },
                    label = { Text("Descripción (opcional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Grupo activo", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = enabled, onCheckedChange = { enabled = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name, comment.takeIf { it.isNotBlank() }, enabled) },
                enabled = name.isNotBlank()
            ) { Text("Guardar") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@Composable
private fun ClientDialog(
    title: String,
    initialClient: String,
    clientEditable: Boolean,
    initialComment: String,
    initialGroups: List<Int>,
    availableGroups: List<PiHoleGroup>,
    onDismiss: () -> Unit,
    onSave: (String, String?, List<Int>) -> Unit
) {
    var client by remember { mutableStateOf(initialClient) }
    var comment by remember { mutableStateOf(initialComment) }
    var selectedGroups by remember { mutableStateOf(initialGroups.toSet()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = client,
                    onValueChange = { client = it },
                    label = { Text("IP, CIDR, MAC o Hostname") },
                    placeholder = { Text("192.168.1.50 o AA:BB:CC:DD:EE:FF") },
                    enabled = clientEditable,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = comment,
                    onValueChange = { comment = it },
                    label = { Text("Alias / Comentario (opcional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                GroupSelectorChips(
                    availableGroups = availableGroups,
                    selectedIds = selectedGroups,
                    onToggleGroupId = { id ->
                        selectedGroups = if (id in selectedGroups) selectedGroups - id else selectedGroups + id
                    }
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(client, comment.takeIf { it.isNotBlank() }, selectedGroups.toList()) },
                enabled = client.isNotBlank()
            ) { Text("Guardar") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@Composable
private fun BadgeTag(text: String, color: Color) {
    Surface(
        color = color.copy(alpha = 0.14f),
        shape = MaterialTheme.shapes.extraSmall
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = color,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

@Composable
private fun EmptyListMessage(text: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 32.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

private fun formatGroupNames(ids: List<Int>, groupNameMap: Map<Int, String>): String {
    if (ids.isEmpty()) return "Ninguno"
    return ids.joinToString(", ") { id -> groupNameMap[id] ?: "Grupo $id" }
}

@Preview(showBackground = true)
@Composable
private fun ListsContentPreview() {
    PiHoleDroidTheme {
        ListsContent(
            uiState = ListsUiState(
                snapshot = ListsOverviewSnapshot(
                    domains = listOf(
                        DomainRule(
                            id = 1L,
                            domain = "telemetry.example.com",
                            unicode = null,
                            type = DomainRuleType.DENY,
                            kind = DomainRuleKind.EXACT,
                            comment = "Bloqueo manual",
                            enabled = true,
                            groups = listOf(0),
                            dateAdded = null,
                            dateModified = null
                        ),
                        DomainRule(
                            id = 2L,
                            domain = "^(.+\\.)?apple-dns\\.net$",
                            unicode = null,
                            type = DomainRuleType.ALLOW,
                            kind = DomainRuleKind.REGEX,
                            comment = "Permitir Apple",
                            enabled = true,
                            groups = listOf(0, 1),
                            dateAdded = null,
                            dateModified = null
                        )
                    ),
                    lists = emptyList(),
                    groups = listOf(
                        PiHoleGroup(0, "Default", "Grupo por defecto", true),
                        PiHoleGroup(1, "Apple", "Dispositivos Apple", true)
                    ),
                    clients = emptyList(),
                    suggestions = emptyList()
                )
            ),
            contentPadding = PaddingValues(0.dp),
            onSelectSubTab = {},
            onSearchQueryChange = {},
            onDomainTypeFilterChange = {},
            onDomainKindFilterChange = {},
            onAdlistTypeFilterChange = {},
            onRefresh = {},
            onAddDomain = { _, _, _, _, _, _ -> },
            onToggleDomain = {},
            onUpdateDomain = { _, _, _, _ -> },
            onDeleteDomain = {},
            onAddList = { _, _, _, _, _ -> },
            onToggleList = {},
            onUpdateList = { _, _, _, _ -> },
            onDeleteList = {},
            onAddGroup = { _, _, _ -> },
            onToggleGroup = {},
            onUpdateGroup = { _, _, _, _ -> },
            onDeleteGroup = {},
            onAddClient = { _, _, _ -> },
            onAddSuggestedClient = { _, _ -> },
            onUpdateClient = { _, _, _ -> },
            onDeleteClient = {}
        )
    }
}
