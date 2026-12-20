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
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Refresh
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gatobolso.piholedroid.R
import com.gatobolso.piholedroid.domain.model.BlockingStatus
import com.gatobolso.piholedroid.domain.model.DomainRuleType
import com.gatobolso.piholedroid.domain.model.PiHoleVersionSummary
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

enum class MainTab {
    PANEL,
    QUERIES,
    LISTS,
    SYSTEM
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
    BackHandler(enabled = !drawerState.isOpen && currentTab != MainTab.PANEL) {
        currentTab = MainTab.PANEL
    }

    LaunchedEffect(dashboardState.userMessage) {
        val msg = dashboardState.userMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            dashboardViewModel.clearMessage()
        }
    }

    val showMessage: (String) -> Unit = remember(coroutineScope, snackbarHostState) {
        { message ->
            coroutineScope.launch {
                snackbarHostState.showSnackbar(message)
            }
        }
    }

    // Wait for the drawer close animation to finish before switching screens/triggering heavy work
    // so the slide transition never competes with full-screen composition and layout.
    val closeDrawerThen: (() -> Unit) -> Unit = remember(coroutineScope, drawerState) {
        { action ->
            coroutineScope.launch {
                drawerState.close()
                action()
            }
        }
    }

    val listsSnapshot = listsState.snapshot
    val domainsOnLists = dashboardState.snapshot?.summary?.domainsBeingBlocked
    val diagnosisCount = systemState.snapshot?.diagnosisMessages?.size ?: 0
    val groupsCount = listsSnapshot?.groups?.size
    val clientsCount = listsSnapshot?.clients?.size
    val listsCount = listsSnapshot?.lists?.size

    val sidebarCounts = remember(
        groupsCount,
        clientsCount,
        listsSnapshot?.domains,
        domainsOnLists,
        listsCount,
        diagnosisCount
    ) {
        val domains = listsSnapshot?.domains
        var allowDomainsCount: Int? = null
        var denyDomainsCount: Int? = null
        if (domains != null) {
            var allow = 0
            var deny = 0
            domains.forEach { rule ->
                if (rule.type == DomainRuleType.ALLOW) allow++ else deny++
            }
            allowDomainsCount = allow
            denyDomainsCount = deny
        }
        SidebarDrawerCounts(
            groupsCount = groupsCount,
            clientsCount = clientsCount,
            allowDomainsCount = allowDomainsCount,
            denyDomainsCount = denyDomainsCount,
            domainsOnLists = domainsOnLists,
            listsCount = listsCount,
            diagnosisCount = diagnosisCount
        )
    }

    val dashVersion = dashboardState.snapshot?.version
    val sysRuntime = systemState.snapshot?.runtime
    val lastKnownVersion = dashboardState.activeInstance?.lastKnownVersion
    val activeVersion = remember(dashVersion, sysRuntime, lastKnownVersion) {
        dashVersion
            ?: sysRuntime?.let { runtime ->
                if (runtime.coreVersion != null || runtime.ftlVersion != null || runtime.webVersion != null) {
                    PiHoleVersionSummary(
                        coreLocal = runtime.coreVersion,
                        webLocal = runtime.webVersion,
                        ftlLocal = runtime.ftlVersion
                    )
                } else {
                    null
                }
            }
            ?: lastKnownVersion
    }

    val blockingStatus = dashboardState.snapshot?.blocking?.status ?: BlockingStatus.UNKNOWN
    val visibleCountdown = if (blockingStatus == BlockingStatus.DISABLED) {
        dashboardState.countdownSeconds
    } else {
        null
    }
    val queryFreq = dashboardState.snapshot?.summary?.queryFrequencyPerSec
    val loadAverages = dashboardState.snapshot?.systemInfo?.loadAverages.orEmpty()
    val memoryUsedPercent = dashboardState.snapshot?.systemInfo?.memoryUsedPercent

    val sidebarStatus = remember(
        blockingStatus,
        visibleCountdown,
        queryFreq,
        loadAverages,
        memoryUsedPercent,
        activeVersion
    ) {
        SidebarStatusInfo(
            blockingStatus = blockingStatus,
            countdownSeconds = visibleCountdown,
            queryFrequencyPerSec = queryFreq,
            loadAverages = loadAverages,
            memoryUsedPercent = memoryUsedPercent,
            version = activeVersion
        )
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            PiHoleDrawerSheet(
                status = sidebarStatus,
                counts = sidebarCounts,
                currentTab = currentTab,
                currentQueriesSubTab = queriesState.subTab,
                currentLogSource = queriesState.logSource,
                currentListsSubTab = listsState.subTab,
                currentSystemSubTab = systemState.subTab,
                currentSettingsSection = systemState.settingsSection,
                onOpenDashboard = {
                    closeDrawerThen { currentTab = MainTab.PANEL }
                },
                onOpenQueryLog = {
                    closeDrawerThen {
                        queriesViewModel.selectSubTab(QueriesSubTab.QUERY_LOG)
                        currentTab = MainTab.QUERIES
                    }
                },
                onOpenLiveLogSource = { source ->
                    closeDrawerThen {
                        queriesViewModel.openLiveLogs(source)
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
                onOpenSettingsSection = { section ->
                    closeDrawerThen {
                        systemViewModel.openSettingsSection(section)
                        currentTab = MainTab.SYSTEM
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
                }
            )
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
