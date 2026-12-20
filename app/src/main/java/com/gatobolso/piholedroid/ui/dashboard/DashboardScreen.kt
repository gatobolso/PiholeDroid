package com.gatobolso.piholedroid.ui.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.PanTool
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PauseCircle
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.SyncDisabled
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gatobolso.piholedroid.domain.model.BlockingState
import com.gatobolso.piholedroid.domain.model.BlockingStatus
import com.gatobolso.piholedroid.domain.model.DashboardSnapshot
import com.gatobolso.piholedroid.domain.model.DashboardSummary
import com.gatobolso.piholedroid.domain.model.HistoryBucket
import com.gatobolso.piholedroid.domain.model.PiHoleInstance
import com.gatobolso.piholedroid.domain.model.PiHoleVersionSummary
import com.gatobolso.piholedroid.domain.model.RankedClient
import com.gatobolso.piholedroid.domain.model.RankedItem
import com.gatobolso.piholedroid.domain.model.StatBreakdownItem
import com.gatobolso.piholedroid.domain.model.UpstreamServer
import com.gatobolso.piholedroid.ui.theme.PiHoleAmber
import com.gatobolso.piholedroid.ui.theme.PiHoleDroidTheme
import com.gatobolso.piholedroid.ui.theme.PiHoleGreen
import com.gatobolso.piholedroid.ui.theme.PiHoleRed
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date

@Composable
fun DashboardRoute(
    viewModel: DashboardViewModel,
    onManageInstances: () -> Unit,
    onEditActiveInstance: (String) -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    DashboardScreen(
        uiState = uiState,
        onRefresh = { viewModel.refresh(isPullRefresh = true) },
        onSwitchInstance = viewModel::switchInstance,
        onToggleAutoRefresh = viewModel::toggleAutoRefresh,
        onManageInstances = onManageInstances,
        onEditInstance = onEditActiveInstance,
        onOpenPauseSheet = viewModel::openPauseSheet,
        onDismissPauseSheet = viewModel::dismissPauseSheet,
        onPauseBlocking = viewModel::pauseBlocking,
        onResumeBlocking = viewModel::resumeBlocking,
        onSubmitTotp = viewModel::submitTotp,
        onDismissTotp = viewModel::dismissTotpPrompt,
        onClearMessage = viewModel::clearMessage
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    uiState: DashboardUiState,
    onRefresh: () -> Unit,
    onSwitchInstance: (String) -> Unit,
    onToggleAutoRefresh: () -> Unit,
    onManageInstances: () -> Unit,
    onEditInstance: (String) -> Unit,
    onOpenPauseSheet: () -> Unit,
    onDismissPauseSheet: () -> Unit,
    onPauseBlocking: (Int?) -> Unit,
    onResumeBlocking: () -> Unit,
    onSubmitTotp: (String, String) -> Unit,
    onDismissTotp: () -> Unit,
    onClearMessage: () -> Unit,
    onOpenActiveClients: () -> Unit = {},
    onOpenBlockedQueries: () -> Unit = {},
    onOpenAllQueries: () -> Unit = {},
    onOpenManageLists: () -> Unit = {},
    onInspectDomainQueries: (String, Boolean) -> Unit = { _, _ -> },
    onInspectClientQueries: (String, Boolean) -> Unit = { _, _ -> }
) {
    val snackbarHostState = remember { SnackbarHostState() }
    var switcherExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(uiState.userMessage) {
        val msg = uiState.userMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            onClearMessage()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Box {
                        Row(
                            modifier = Modifier.clickable(enabled = uiState.instances.isNotEmpty()) {
                                switcherExpanded = true
                            },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = uiState.activeInstance?.name ?: "PiholeDroid",
                                    style = MaterialTheme.typography.titleLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                uiState.activeInstance?.let { active ->
                                    Text(
                                        text = active.baseUrl,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            if (uiState.instances.isNotEmpty()) {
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
                            uiState.instances.forEach { instance ->
                                val selected = instance.id == uiState.activeInstance?.id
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
                                        onSwitchInstance(instance.id)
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
                    IconButton(onClick = onToggleAutoRefresh) {
                        Icon(
                            imageVector = if (uiState.autoRefreshEnabled) {
                                Icons.Default.Sync
                            } else {
                                Icons.Default.SyncDisabled
                            },
                            contentDescription = if (uiState.autoRefreshEnabled) {
                                "Auto-actualización activa"
                            } else {
                                "Auto-actualización pausada"
                            },
                            tint = if (uiState.autoRefreshEnabled) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                    IconButton(
                        onClick = onRefresh,
                        enabled = !uiState.isLoading && !uiState.isRefreshing && uiState.activeInstance != null
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = "Actualizar")
                    }
                    IconButton(onClick = onManageInstances) {
                        Icon(Icons.Default.Hub, contentDescription = "Instancias")
                    }
                }
            )
        }
    ) { innerPadding ->
        DashboardContent(
            uiState = uiState,
            contentPadding = innerPadding,
            onRefresh = onRefresh,
            onManageInstances = onManageInstances,
            onEditInstance = onEditInstance,
            onOpenPauseSheet = onOpenPauseSheet,
            onDismissPauseSheet = onDismissPauseSheet,
            onPauseBlocking = onPauseBlocking,
            onResumeBlocking = onResumeBlocking,
            onSubmitTotp = onSubmitTotp,
            onDismissTotp = onDismissTotp,
            onOpenActiveClients = onOpenActiveClients,
            onOpenBlockedQueries = onOpenBlockedQueries,
            onOpenAllQueries = onOpenAllQueries,
            onOpenManageLists = onOpenManageLists,
            onInspectDomainQueries = onInspectDomainQueries,
            onInspectClientQueries = onInspectClientQueries
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardContent(
    uiState: DashboardUiState,
    contentPadding: PaddingValues,
    onRefresh: () -> Unit,
    onManageInstances: () -> Unit,
    onEditInstance: (String) -> Unit,
    onOpenPauseSheet: () -> Unit,
    onDismissPauseSheet: () -> Unit,
    onPauseBlocking: (Int?) -> Unit,
    onResumeBlocking: () -> Unit,
    onSubmitTotp: (String, String) -> Unit,
    onDismissTotp: () -> Unit,
    onOpenActiveClients: () -> Unit = {},
    onOpenBlockedQueries: () -> Unit = {},
    onOpenAllQueries: () -> Unit = {},
    onOpenManageLists: () -> Unit = {},
    onInspectDomainQueries: (String, Boolean) -> Unit = { _, _ -> },
    onInspectClientQueries: (String, Boolean) -> Unit = { _, _ -> }
) {
    val active = uiState.activeInstance
    if (active == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(contentPadding)
                .consumeWindowInsets(contentPadding),
            contentAlignment = Alignment.Center
        ) {
            Button(onClick = onManageInstances) {
                Text("Configurar instancia Pi-hole")
            }
        }
    } else if (uiState.isLoading && uiState.snapshot == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(contentPadding)
                .consumeWindowInsets(contentPadding),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CircularProgressIndicator()
                Text(
                    text = "Cargando panel de ${active.name}...",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    } else if (uiState.snapshot == null && uiState.errorMessage != null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(contentPadding)
                .consumeWindowInsets(contentPadding)
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Default.ErrorOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(36.dp)
                    )
                    Text(
                        text = uiState.errorMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(onClick = onRefresh) {
                            Text("Reintentar")
                        }
                        OutlinedButton(onClick = { onEditInstance(active.id) }) {
                            Text("Editar conexión")
                        }
                    }
                }
            }
        }
    } else {
        val snapshot = uiState.snapshot
        if (snapshot != null) {
            PullToRefreshBox(
                isRefreshing = uiState.isRefreshing,
                onRefresh = onRefresh,
                modifier = Modifier
                    .fillMaxSize()
                    .consumeWindowInsets(contentPadding)
            ) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = contentPadding.calculateTopPadding() + 8.dp,
                        bottom = contentPadding.calculateBottomPadding() + 24.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item {
                        BlockingControlCard(
                            blocking = snapshot.blocking,
                            countdownSeconds = uiState.countdownSeconds,
                            isUpdating = uiState.isUpdatingBlocking,
                            onPauseClick = onOpenPauseSheet,
                            onResumeClick = onResumeBlocking
                        )
                    }

                    item {
                        KpiSummaryGrid(
                            summary = snapshot.summary,
                            onOpenActiveClients = onOpenActiveClients,
                            onOpenBlockedQueries = onOpenBlockedQueries,
                            onOpenAllQueries = onOpenAllQueries,
                            onOpenManageLists = onOpenManageLists
                        )
                    }

                    item {
                        ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "Actividad DNS (últimas 24h)",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Toca una barra para ver el detalle del intervalo de 10 minutos",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                QueryHistoryChart(history = snapshot.history)
                            }
                        }
                    }

                    item {
                        BreakdownTabbedCard(summary = snapshot.summary)
                    }

                    item {
                        TopDomainsCard(
                            allowed = snapshot.topAllowedDomains,
                            blocked = snapshot.topBlockedDomains,
                            onInspectDomain = onInspectDomainQueries
                        )
                    }

                    item {
                        TopClientsCard(
                            clients = snapshot.topClients,
                            blockedClients = snapshot.topBlockedClients,
                            onInspectClient = onInspectClientQueries
                        )
                    }

                    if (snapshot.upstreams.isNotEmpty()) {
                        item {
                            UpstreamsCard(
                                upstreams = snapshot.upstreams,
                                totalForwarded = snapshot.totalForwardedQueries
                            )
                        }
                    }

                    snapshot.version?.let { version ->
                        item {
                            VersionMatrixCard(
                                version = version,
                                gravityLastUpdateEpochSec = snapshot.summary.gravityLastUpdateEpochSec
                            )
                        }
                    }
                }
            }
        }
    }

    if (uiState.showPauseSheet) {
        PauseBlockingBottomSheet(
            onDismiss = onDismissPauseSheet,
            onSelectDuration = onPauseBlocking
        )
    }

    uiState.totpPromptInstanceId?.let { targetId ->
        var totpInput by remember(targetId) { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = onDismissTotp,
            title = { Text("Código 2FA (TOTP)") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Introduce el código de 6 dígitos para autenticar esta instancia.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    OutlinedTextField(
                        value = totpInput,
                        onValueChange = { if (it.length <= 6) totpInput = it.filter(Char::isDigit) },
                        label = { Text("Código TOTP") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = { onSubmitTotp(targetId, totpInput) }) {
                    Text("Verificar")
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissTotp) {
                    Text("Cancelar")
                }
            }
        )
    }
}

@Composable
private fun BlockingControlCard(
    blocking: BlockingState,
    countdownSeconds: Int?,
    isUpdating: Boolean,
    onPauseClick: () -> Unit,
    onResumeClick: () -> Unit
) {
    val isEnabled = blocking.status == BlockingStatus.ENABLED
    val isDisabled = blocking.status == BlockingStatus.DISABLED
    val statusColor = when {
        isEnabled -> PiHoleGreen
        isDisabled -> PiHoleAmber
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.elevatedCardColors(
            containerColor = if (isDisabled) {
                MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f)
            } else {
                MaterialTheme.colorScheme.surfaceContainerLow
            }
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = if (isEnabled) Icons.Default.CheckCircle else Icons.Default.PauseCircle,
                contentDescription = null,
                tint = statusColor,
                modifier = Modifier.size(32.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = when (blocking.status) {
                        BlockingStatus.ENABLED -> "Bloqueo DNS activo"
                        BlockingStatus.DISABLED -> "Bloqueo DNS pausado"
                        BlockingStatus.UNKNOWN -> "Estado de bloqueo desconocido"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                val subtitle = when {
                    isDisabled && countdownSeconds != null && countdownSeconds > 0 ->
                        "Se reactivará en ${formatSeconds(countdownSeconds)}"
                    isDisabled -> "Pausado indefinidamente"
                    isEnabled -> "Filtrando consultas en la red"
                    else -> "Sin estado disponible"
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (isUpdating) {
                CircularProgressIndicator(
                    modifier = Modifier.size(24.dp),
                    strokeWidth = 2.dp
                )
            } else if (isDisabled) {
                Button(
                    onClick = onResumeClick,
                    colors = ButtonDefaults.buttonColors(containerColor = PiHoleGreen)
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Activar")
                }
            } else {
                FilledTonalButton(onClick = onPauseClick) {
                    Icon(Icons.Default.Pause, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Pausar")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun PauseBlockingBottomSheet(
    onDismiss: () -> Unit,
    onSelectDuration: (Int?) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var customMinutes by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Pausar bloqueo DNS",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "Elige durante cuánto tiempo quieres desactivar el filtrado en Pi-hole:",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                val presets = listOf(
                    "10 seg" to 10,
                    "30 seg" to 30,
                    "5 min" to 300,
                    "15 min" to 900,
                    "30 min" to 1800,
                    "1 hora" to 3600
                )
                presets.forEach { (label, seconds) ->
                    FilterChip(
                        selected = false,
                        onClick = { onSelectDuration(seconds) },
                        label = { Text(label) }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = customMinutes,
                    onValueChange = { value ->
                        if (value.length <= 4) customMinutes = value.filter(Char::isDigit)
                    },
                    label = { Text("Minutos personalizados") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
                val minutesInt = customMinutes.toIntOrNull()
                Button(
                    onClick = {
                        if (minutesInt != null && minutesInt > 0) {
                            onSelectDuration(minutesInt * 60)
                        }
                    },
                    enabled = minutesInt != null && minutesInt > 0
                ) {
                    Text("Aplicar")
                }
            }

            OutlinedButton(
                onClick = { onSelectDuration(null) },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = MaterialTheme.colorScheme.error
                )
            ) {
                Icon(Icons.Default.Block, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Pausar indefinidamente")
            }
        }
    }
}

@Composable
private fun KpiSummaryGrid(
    summary: DashboardSummary,
    onOpenActiveClients: () -> Unit,
    onOpenBlockedQueries: () -> Unit,
    onOpenAllQueries: () -> Unit,
    onOpenManageLists: () -> Unit
) {
    val locale = LocalLocale.current.platformLocale
    val nf = remember(locale) { NumberFormat.getIntegerInstance(locale) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            WebStyleKpiTile(
                title = "Consultas totales",
                value = nf.format(summary.totalQueries),
                footerLabel = "${summary.activeClients} clientes activos",
                backgroundColor = Color(0xFF00839B),
                footerColor = Color(0xFF006D82),
                watermarkIcon = Icons.Default.Public,
                onClick = onOpenActiveClients,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
            WebStyleKpiTile(
                title = "Bloqueadas",
                value = nf.format(summary.blockedQueries),
                footerLabel = "Ver bloqueadas",
                backgroundColor = Color(0xFFB72D21),
                footerColor = Color(0xFF992218),
                watermarkIcon = Icons.Default.PanTool,
                onClick = onOpenBlockedQueries,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            WebStyleKpiTile(
                title = "% Bloqueado",
                value = "${String.format(locale, "%.1f", summary.percentBlocked)} %",
                footerLabel = "Ver consultas",
                backgroundColor = Color(0xFFC67F00),
                footerColor = Color(0xFFA66800),
                watermarkIcon = Icons.Default.PieChart,
                onClick = onOpenAllQueries,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
            WebStyleKpiTile(
                title = "Dominios en lista",
                value = nf.format(summary.domainsBeingBlocked),
                footerLabel = "Gestionar listas",
                backgroundColor = Color(0xFF006B38),
                footerColor = Color(0xFF00552C),
                watermarkIcon = Icons.AutoMirrored.Filled.FormatListBulleted,
                onClick = onOpenManageLists,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
        }
    }
}

@Composable
private fun WebStyleKpiTile(
    title: String,
    value: String,
    footerLabel: String,
    backgroundColor: Color,
    footerColor: Color,
    watermarkIcon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = backgroundColor,
        shadowElevation = 2.dp,
        modifier = modifier
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 12.dp, vertical = 12.dp)
            ) {
                Icon(
                    imageVector = watermarkIcon,
                    contentDescription = null,
                    tint = Color.Black.copy(alpha = 0.16f),
                    modifier = Modifier
                        .size(64.dp)
                        .align(Alignment.CenterEnd)
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.CenterStart),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White.copy(alpha = 0.92f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = value,
                        fontSize = 23.sp,
                        lineHeight = 28.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(footerColor)
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = footerLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.95f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.9f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = footerColor,
                        modifier = Modifier.size(11.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BreakdownTabbedCard(summary: DashboardSummary) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Tipos DNS", "Respuestas", "Estados")

    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Desglose de consultas",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )

            PrimaryTabRow(selectedTabIndex = selectedTab) {
                tabs.forEachIndexed { index, title ->
                    Tab(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        text = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                    )
                }
            }

            val items = when (selectedTab) {
                0 -> summary.queryTypes
                1 -> summary.replyTypes
                else -> summary.statusBreakdown
            }
            BreakdownList(items = items)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TopDomainsCard(
    allowed: List<RankedItem>,
    blocked: List<RankedItem>,
    onInspectDomain: (String, Boolean) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val locale = LocalLocale.current.platformLocale
    val nf = remember(locale) { NumberFormat.getIntegerInstance(locale) }

    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Public,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Top dominios",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }

            PrimaryTabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("Permitidos") }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("Bloqueados") }
                )
            }

            val blockedTab = selectedTab == 1
            val list = if (blockedTab) blocked else allowed
            val barColor = if (blockedTab) PiHoleRed else PiHoleGreen
            if (list.isEmpty()) {
                Text(
                    text = "Sin dominios registrados en esta categoría",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                val maxCount = (list.maxOfOrNull { it.count } ?: 1L).coerceAtLeast(1L)
                list.forEach { item ->
                    RankedRow(
                        title = item.name,
                        countLabel = nf.format(item.count),
                        fraction = (item.count.toFloat() / maxCount.toFloat()).coerceIn(0f, 1f),
                        barColor = barColor,
                        onClick = { onInspectDomain(item.name, blockedTab) }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TopClientsCard(
    clients: List<RankedClient>,
    blockedClients: List<RankedClient>,
    onInspectClient: (String, Boolean) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val locale = LocalLocale.current.platformLocale
    val nf = remember(locale) { NumberFormat.getIntegerInstance(locale) }

    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Dns,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Top clientes",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }

            PrimaryTabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("Totales") }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("Bloqueados") }
                )
            }

            val blockedTab = selectedTab == 1
            val list = if (blockedTab) blockedClients else clients
            val barColor = if (blockedTab) PiHoleRed else Color(0xFF1E88E5)
            if (list.isEmpty()) {
                Text(
                    text = "Sin clientes registrados en esta categoría",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                val maxCount = (list.maxOfOrNull { it.count } ?: 1L).coerceAtLeast(1L)
                list.forEach { client ->
                    RankedRow(
                        title = client.displayName,
                        countLabel = nf.format(client.count),
                        fraction = (client.count.toFloat() / maxCount.toFloat()).coerceIn(0f, 1f),
                        barColor = barColor,
                        onClick = { onInspectClient(client.ip, blockedTab) }
                    )
                }
            }
        }
    }
}

@Composable
private fun RankedRow(
    title: String,
    countLabel: String,
    fraction: Float,
    barColor: Color,
    onClick: (() -> Unit)? = null
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) {
                    Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable(onClick = onClick)
                        .padding(vertical = 3.dp)
                } else {
                    Modifier
                }
            ),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp)
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = countLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (onClick != null) {
                    Icon(
                        imageVector = Icons.Default.ChevronRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
        LinearProgressIndicator(
            progress = { fraction },
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp)),
            color = barColor,
            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
        )
    }
}

@Composable
private fun UpstreamsCard(
    upstreams: List<UpstreamServer>,
    totalForwarded: Long
) {
    val locale = LocalLocale.current.platformLocale
    val nf = remember(locale) { NumberFormat.getIntegerInstance(locale) }
    val denom = totalForwarded.coerceAtLeast(upstreams.sumOf { it.count }).coerceAtLeast(1L)

    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Servidores Upstream",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )

            upstreams.forEach { upstream ->
                val sharePct = (upstream.count.toDouble() / denom.toDouble()) * 100.0
                val latencyLabel = upstream.averageResponseSeconds?.let { sec ->
                    "${String.format(locale, "%.1f", sec * 1000.0)} ms"
                }
                val rightText = buildString {
                    append(nf.format(upstream.count))
                    append(" (")
                    append(String.format(locale, "%.1f", sharePct))
                    append("%)")
                    if (latencyLabel != null) {
                        append(" · ")
                        append(latencyLabel)
                    }
                }
                RankedRow(
                    title = upstream.displayLabel,
                    countLabel = rightText,
                    fraction = (sharePct / 100.0).toFloat().coerceIn(0f, 1f),
                    barColor = MaterialTheme.colorScheme.secondary
                )
            }
        }
    }
}

@Composable
private fun VersionMatrixCard(
    version: PiHoleVersionSummary,
    gravityLastUpdateEpochSec: Long?
) {
    val locale = LocalLocale.current.platformLocale
    val dateFormatter = remember(locale) { SimpleDateFormat("dd/MM/yyyy HH:mm", locale) }

    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Sistema Pi-hole v6",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                if (version.hasUpdates) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = MaterialTheme.shapes.small
                    ) {
                        Text(
                            text = "Actualización disponible",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            VersionRow("Core", version.coreLocal, version.coreRemote)
            VersionRow("Web", version.webLocal, version.webRemote)
            VersionRow("FTL", version.ftlLocal, version.ftlRemote)
            if (!version.dockerLocal.isNullOrBlank()) {
                VersionRow("Docker", version.dockerLocal, version.dockerRemote)
            }
            if (gravityLastUpdateEpochSec != null && gravityLastUpdateEpochSec > 0L) {
                HorizontalDivider()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Última actualización Gravity",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = dateFormatter.format(Date(gravityLastUpdateEpochSec * 1000L)),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
    }
}

@Composable
private fun VersionRow(
    name: String,
    local: String?,
    remote: String?
) {
    val hasUpdate = !local.isNullOrBlank() && !remote.isNullOrBlank() && local != remote
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            name,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = if (hasUpdate) "$local → $remote" else (local ?: "-"),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (hasUpdate) FontWeight.SemiBold else FontWeight.Normal,
            color = if (hasUpdate) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
        )
    }
}

private fun formatSeconds(totalSeconds: Int): String {
    val safe = totalSeconds.coerceAtLeast(0)
    val hours = safe / 3600
    val minutes = (safe % 3600) / 60
    val seconds = safe % 60
    return if (hours > 0) {
        "%d:%02d:%02d".format(hours, minutes, seconds)
    } else {
        "%02d:%02d".format(minutes, seconds)
    }
}

@Preview(showBackground = true)
@Composable
private fun DashboardScreenPreview() {
    val instance = PiHoleInstance(
        id = "1",
        name = "Casa · Raspberry Pi 5",
        baseUrl = "http://192.168.1.50",
        password = "secret"
    )
    val snapshot = DashboardSnapshot(
        instance = instance,
        blocking = BlockingState(BlockingStatus.ENABLED),
        summary = DashboardSummary(
            totalQueries = 14820,
            blockedQueries = 2490,
            percentBlocked = 16.8,
            uniqueDomains = 1410,
            forwardedQueries = 5100,
            cachedQueries = 7230,
            queryFrequencyPerSec = 0.25,
            activeClients = 14,
            totalClients = 18,
            domainsBeingBlocked = 142310,
            gravityLastUpdateEpochSec = 1742782275L,
            queryTypes = listOf(
                StatBreakdownItem("A", 6500, 43.9),
                StatBreakdownItem("AAAA", 5100, 34.4),
                StatBreakdownItem("HTTPS", 2400, 16.2),
                StatBreakdownItem("PTR", 820, 5.5)
            ),
            replyTypes = listOf(
                StatBreakdownItem("IP", 7200, 52.0),
                StatBreakdownItem("CNAME", 3800, 27.4)
            ),
            statusBreakdown = listOf(
                StatBreakdownItem("CACHE", 7230, 48.8),
                StatBreakdownItem("FORWARDED", 5100, 34.4),
                StatBreakdownItem("GRAVITY", 2490, 16.8)
            )
        ),
        history = List(24) { idx ->
            HistoryBucket(
                timestampEpochSec = 1742700000L + idx * 600L,
                total = 120L + (idx * 17L) % 90L,
                cached = 55L + (idx * 7L) % 30L,
                blocked = 22L + (idx * 5L) % 25L,
                forwarded = 40L + (idx * 3L) % 20L
            )
        },
        topAllowedDomains = listOf(
            RankedItem("api.github.com", 420),
            RankedItem("clients4.google.com", 315)
        ),
        topBlockedDomains = listOf(
            RankedItem("doubleclick.net", 512),
            RankedItem("app-measurement.com", 289)
        ),
        topClients = listOf(
            RankedClient("192.168.1.25", "desktop-felipe.lan", 4120),
            RankedClient("192.168.1.33", "pixel.lan", 2940)
        ),
        topBlockedClients = listOf(
            RankedClient("192.168.1.40", "smart-tv.lan", 980)
        ),
        upstreams = listOf(
            UpstreamServer("1.1.1.1", "cloudflare", 53, 3200, 0.018, 0.002),
            UpstreamServer("9.9.9.9", "quad9", 53, 1900, 0.024, 0.003)
        ),
        totalForwardedQueries = 5100,
        version = PiHoleVersionSummary(
            coreLocal = "v6.4.3",
            coreRemote = "v6.4.3",
            webLocal = "v6.6",
            webRemote = "v6.6",
            ftlLocal = "v6.7",
            ftlRemote = "v6.7.1"
        ),
        fetchedAtEpochMs = 0L
    )

    PiHoleDroidTheme {
        DashboardScreen(
            uiState = DashboardUiState(
                instances = listOf(instance),
                activeInstance = instance,
                snapshot = snapshot
            ),
            onRefresh = {},
            onSwitchInstance = {},
            onToggleAutoRefresh = {},
            onManageInstances = {},
            onEditInstance = {},
            onOpenPauseSheet = {},
            onDismissPauseSheet = {},
            onPauseBlocking = {},
            onResumeBlocking = {},
            onSubmitTotp = { _, _ -> },
            onDismissTotp = {},
            onClearMessage = {}
        )
    }
}
