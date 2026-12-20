package com.gatobolso.piholedroid.ui.main

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.QueryStats
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.SyncDisabled
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gatobolso.piholedroid.R
import com.gatobolso.piholedroid.domain.model.BlockingStatus
import com.gatobolso.piholedroid.domain.model.DomainRuleType
import com.gatobolso.piholedroid.domain.model.QueryStatusCategory
import com.gatobolso.piholedroid.ui.dashboard.DashboardContent
import com.gatobolso.piholedroid.ui.dashboard.DashboardViewModel
import com.gatobolso.piholedroid.ui.lists.ListsRoute
import com.gatobolso.piholedroid.ui.lists.ListsSubTab
import com.gatobolso.piholedroid.ui.lists.ListsViewModel
import com.gatobolso.piholedroid.ui.queries.QueriesRoute
import com.gatobolso.piholedroid.ui.queries.QueriesSubTab
import com.gatobolso.piholedroid.ui.queries.QueriesViewModel
import com.gatobolso.piholedroid.ui.system.SystemRoute
import com.gatobolso.piholedroid.ui.system.SystemSubTab
import com.gatobolso.piholedroid.ui.system.SystemViewModel
import kotlinx.coroutines.launch

enum class MainTab(val label: String, val icon: ImageVector) {
    PANEL("Panel", Icons.Default.Dashboard),
    QUERIES("Consultas", Icons.Default.QueryStats),
    LISTS("Listas", Icons.Default.FilterList),
    SYSTEM("Sistema", Icons.Default.Settings)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainShellRoute(
    dashboardViewModel: DashboardViewModel,
    queriesViewModel: QueriesViewModel,
    listsViewModel: ListsViewModel,
    systemViewModel: SystemViewModel,
    onManageInstances: () -> Unit,
    onEditActiveInstance: (String) -> Unit
) {
    val dashboardState by dashboardViewModel.uiState.collectAsStateWithLifecycle()
    val queriesState by queriesViewModel.uiState.collectAsStateWithLifecycle()
    val listsState by listsViewModel.uiState.collectAsStateWithLifecycle()
    val systemState by systemViewModel.uiState.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val coroutineScope = rememberCoroutineScope()
    var currentTab by rememberSaveable { mutableStateOf(MainTab.PANEL) }
    var switcherExpanded by remember { mutableStateOf(false) }

    BackHandler(enabled = drawerState.isOpen) {
        coroutineScope.launch { drawerState.close() }
    }

    LaunchedEffect(dashboardState.userMessage) {
        val msg = dashboardState.userMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            dashboardViewModel.clearMessage()
        }
    }

    val showMessage: (String) -> Unit = { message ->
        coroutineScope.launch {
            snackbarHostState.showSnackbar(message)
        }
    }

    val closeDrawerThen: (() -> Unit) -> Unit = { action ->
        action()
        coroutineScope.launch { drawerState.close() }
    }

    val listsSnapshot = listsState.snapshot
    val sidebarCounts = SidebarDrawerCounts(
        groupsCount = listsSnapshot?.groups?.size,
        clientsCount = listsSnapshot?.clients?.size,
        allowDomainsCount = listsSnapshot?.domains?.count { it.type == DomainRuleType.ALLOW },
        denyDomainsCount = listsSnapshot?.domains?.count { it.type == DomainRuleType.DENY },
        domainsOnLists = dashboardState.snapshot?.summary?.domainsBeingBlocked,
        listsCount = listsSnapshot?.lists?.size,
        diagnosisCount = systemState.snapshot?.diagnosisMessages?.size ?: 0
    )

    val sidebarStatus = SidebarStatusInfo(
        instanceName = dashboardState.activeInstance?.name ?: "PiholeDroid",
        blockingStatus = dashboardState.snapshot?.blocking?.status ?: BlockingStatus.UNKNOWN,
        countdownSeconds = dashboardState.countdownSeconds,
        queryFrequencyPerSec = dashboardState.snapshot?.summary?.queryFrequencyPerSec,
        loadAverages = dashboardState.snapshot?.systemInfo?.loadAverages.orEmpty(),
        memoryUsedPercent = dashboardState.snapshot?.systemInfo?.memoryUsedPercent
    )

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            PiHoleDrawerSheet(
                status = sidebarStatus,
                counts = sidebarCounts,
                currentTab = currentTab,
                currentQueriesSubTab = queriesState.subTab,
                currentListsSubTab = listsState.subTab,
                currentSystemSubTab = systemState.subTab,
                onOpenDashboard = {
                    closeDrawerThen { currentTab = MainTab.PANEL }
                },
                onOpenQueryLog = {
                    closeDrawerThen {
                        queriesViewModel.selectSubTab(QueriesSubTab.QUERY_LOG)
                        currentTab = MainTab.QUERIES
                    }
                },
                onOpenLiveLogs = {
                    closeDrawerThen {
                        queriesViewModel.selectSubTab(QueriesSubTab.LIVE_LOGS)
                        currentTab = MainTab.QUERIES
                    }
                },
                onOpenListsTab = { subTab ->
                    closeDrawerThen {
                        listsViewModel.selectSubTab(subTab)
                        currentTab = MainTab.LISTS
                    }
                },
                onOpenSystemTab = { subTab ->
                    closeDrawerThen {
                        systemViewModel.selectSubTab(subTab)
                        currentTab = MainTab.SYSTEM
                    }
                },
                onRunGravity = {
                    closeDrawerThen {
                        systemViewModel.selectSubTab(SystemSubTab.TOOLS)
                        currentTab = MainTab.SYSTEM
                        systemViewModel.runGravity()
                    }
                },
                onPauseBlocking = { seconds ->
                    closeDrawerThen { dashboardViewModel.pauseBlocking(seconds) }
                },
                onOpenCustomPause = {
                    closeDrawerThen {
                        currentTab = MainTab.PANEL
                        dashboardViewModel.openPauseSheet()
                    }
                },
                onResumeBlocking = {
                    closeDrawerThen { dashboardViewModel.resumeBlocking() }
                },
                onManageInstances = {
                    closeDrawerThen { onManageInstances() }
                }
            )
        }
    ) {
    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = { coroutineScope.launch { drawerState.open() } }) {
                        Icon(
                            imageVector = Icons.Default.Menu,
                            contentDescription = "Abrir menú lateral"
                        )
                    }
                },
                title = {
                    Box {
                        Row(
                            modifier = Modifier.clickable(enabled = dashboardState.instances.isNotEmpty()) {
                                switcherExpanded = true
                            },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Image(
                                painter = painterResource(R.drawable.ic_pihole_logo),
                                contentDescription = null,
                                modifier = Modifier.size(26.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f, fill = false)) {
                                Text(
                                    text = dashboardState.activeInstance?.name ?: "PiholeDroid",
                                    style = MaterialTheme.typography.titleLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                dashboardState.activeInstance?.let { active ->
                                    Text(
                                        text = active.baseUrl,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            if (dashboardState.instances.isNotEmpty()) {
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(
                                    imageVector = Icons.Default.ArrowDropDown,
                                    contentDescription = "Cambiar instancia"
                                )
                            }
                        }

                        DropdownMenu(
                            expanded = switcherExpanded,
                            onDismissRequest = { switcherExpanded = false }
                        ) {
                            dashboardState.instances.forEach { instance ->
                                val selected = instance.id == dashboardState.activeInstance?.id
                                DropdownMenuItem(
                                    text = {
                                        Column {
                                            Text(instance.name, fontWeight = FontWeight.Medium)
                                            Text(
                                                instance.baseUrl,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    },
                                    trailingIcon = {
                                        if (selected) {
                                            Icon(Icons.Default.Check, contentDescription = null)
                                        }
                                    },
                                    onClick = {
                                        switcherExpanded = false
                                        dashboardViewModel.switchInstance(instance.id)
                                    }
                                )
                            }
                            HorizontalDivider()
                            DropdownMenuItem(
                                text = { Text("Gestionar instancias") },
                                leadingIcon = { Icon(Icons.Default.Hub, contentDescription = null) },
                                onClick = {
                                    switcherExpanded = false
                                    onManageInstances()
                                }
                            )
                        }
                    }
                },
                actions = {
                    if (currentTab == MainTab.PANEL) {
                        IconButton(onClick = dashboardViewModel::toggleAutoRefresh) {
                            Icon(
                                imageVector = if (dashboardState.autoRefreshEnabled) {
                                    Icons.Default.Sync
                                } else {
                                    Icons.Default.SyncDisabled
                                },
                                contentDescription = if (dashboardState.autoRefreshEnabled) {
                                    "Auto-actualización activa"
                                } else {
                                    "Auto-actualización pausada"
                                },
                                tint = if (dashboardState.autoRefreshEnabled) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                    }
                    IconButton(
                        onClick = {
                            when (currentTab) {
                                MainTab.PANEL -> dashboardViewModel.refresh(isPullRefresh = true)
                                MainTab.QUERIES -> queriesViewModel.refresh()
                                MainTab.LISTS -> listsViewModel.refresh()
                                MainTab.SYSTEM -> systemViewModel.refresh()
                            }
                        },
                        enabled = dashboardState.activeInstance != null
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = "Actualizar")
                    }
                    IconButton(onClick = onManageInstances) {
                        Icon(Icons.Default.Hub, contentDescription = "Instancias")
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar {
                MainTab.entries.forEach { tab ->
                    NavigationBarItem(
                        selected = currentTab == tab,
                        onClick = { currentTab = tab },
                        icon = { Icon(tab.icon, contentDescription = tab.label) },
                        label = { Text(tab.label, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                    )
                }
            }
        }
    ) { innerPadding ->
        when (currentTab) {
            MainTab.PANEL -> {
                DashboardContent(
                    uiState = dashboardState,
                    contentPadding = innerPadding,
                    onRefresh = { dashboardViewModel.refresh(isPullRefresh = true) },
                    onManageInstances = onManageInstances,
                    onEditInstance = onEditActiveInstance,
                    onOpenPauseSheet = dashboardViewModel::openPauseSheet,
                    onDismissPauseSheet = dashboardViewModel::dismissPauseSheet,
                    onPauseBlocking = dashboardViewModel::pauseBlocking,
                    onResumeBlocking = dashboardViewModel::resumeBlocking,
                    onSubmitTotp = dashboardViewModel::submitTotp,
                    onDismissTotp = dashboardViewModel::dismissTotpPrompt,
                    onOpenActiveClients = {
                        systemViewModel.selectSubTab(SystemSubTab.NETWORK_DHCP)
                        currentTab = MainTab.SYSTEM
                    },
                    onOpenBlockedQueries = {
                        queriesViewModel.applyPresetFilter(
                            statusCategory = QueryStatusCategory.BLOCKED_ALL
                        )
                        currentTab = MainTab.QUERIES
                    },
                    onOpenAllQueries = {
                        queriesViewModel.applyPresetFilter(
                            statusCategory = QueryStatusCategory.ALL
                        )
                        currentTab = MainTab.QUERIES
                    },
                    onOpenManageLists = {
                        listsViewModel.selectSubTab(ListsSubTab.ADLISTS)
                        currentTab = MainTab.LISTS
                    },
                    onInspectDomainQueries = { domain, blockedOnly ->
                        queriesViewModel.applyPresetFilter(
                            domainQuery = domain,
                            statusCategory = if (blockedOnly) {
                                QueryStatusCategory.BLOCKED_ALL
                            } else {
                                QueryStatusCategory.ALL
                            }
                        )
                        currentTab = MainTab.QUERIES
                    },
                    onInspectClientQueries = { clientIp, blockedOnly ->
                        queriesViewModel.applyPresetFilter(
                            clientIp = clientIp,
                            statusCategory = if (blockedOnly) {
                                QueryStatusCategory.BLOCKED_ALL
                            } else {
                                QueryStatusCategory.ALL
                            }
                        )
                        currentTab = MainTab.QUERIES
                    }
                )
            }

            MainTab.QUERIES -> {
                QueriesRoute(
                    viewModel = queriesViewModel,
                    contentPadding = innerPadding,
                    onShowMessage = showMessage
                )
            }

            MainTab.LISTS -> {
                ListsRoute(
                    viewModel = listsViewModel,
                    contentPadding = innerPadding,
                    onShowMessage = showMessage
                )
            }

            MainTab.SYSTEM -> {
                SystemRoute(
                    viewModel = systemViewModel,
                    contentPadding = innerPadding,
                    onShowMessage = showMessage,
                    onInspectClientQueries = { clientIp ->
                        queriesViewModel.applyPresetFilter(
                            clientIp = clientIp,
                            statusCategory = QueryStatusCategory.ALL
                        )
                        currentTab = MainTab.QUERIES
                    }
                )
            }
        }
    }
    }
}
