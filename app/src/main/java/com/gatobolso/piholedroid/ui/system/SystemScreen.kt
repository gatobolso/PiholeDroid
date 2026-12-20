package com.gatobolso.piholedroid.ui.system

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.unit.IntOffset
import kotlin.math.roundToInt
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gatobolso.piholedroid.domain.model.CnameRecord
import com.gatobolso.piholedroid.domain.model.DhcpLease
import com.gatobolso.piholedroid.domain.model.DhcpServerMetrics
import com.gatobolso.piholedroid.domain.model.DiagnosisMessage
import com.gatobolso.piholedroid.domain.model.DnsCacheEntryStat
import com.gatobolso.piholedroid.domain.model.DnsCacheMetrics
import com.gatobolso.piholedroid.domain.model.DnsReplyMetrics
import com.gatobolso.piholedroid.domain.model.ListSearchResult
import com.gatobolso.piholedroid.domain.model.LocalDnsHostRecord
import com.gatobolso.piholedroid.domain.model.NetworkDevice
import com.gatobolso.piholedroid.domain.model.NetworkInterfaceInfo
import com.gatobolso.piholedroid.domain.model.PiHoleCoreSettings
import com.gatobolso.piholedroid.domain.model.SystemOverviewSnapshot
import com.gatobolso.piholedroid.domain.model.SystemRuntimeSummary
import com.gatobolso.piholedroid.ui.theme.PiHoleAmber
import com.gatobolso.piholedroid.ui.theme.PiHoleDroidTheme
import com.gatobolso.piholedroid.ui.theme.PiHoleGreen
import com.gatobolso.piholedroid.ui.theme.PiHoleRed
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SystemRoute(
    viewModel: SystemViewModel,
    contentPadding: PaddingValues,
    onShowMessage: (String) -> Unit,
    onInspectClientQueries: (String) -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val locale = LocalLocale.current.platformLocale

    LaunchedEffect(uiState.userMessage) {
        val msg = uiState.userMessage
        if (msg != null) {
            onShowMessage(msg)
            viewModel.clearMessage()
        }
    }

    val createDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri: Uri? ->
        val bytes = uiState.pendingTeleporterExportBytes
        viewModel.consumePendingTeleporterExport()
        if (uri != null && bytes != null) {
            coroutineScope.launch {
                val writeResult = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(bytes)
                        } ?: error("No se pudo abrir el archivo de destino")
                    }
                }
                writeResult.fold(
                    onSuccess = { viewModel.showMessage("Copia Teleporter guardada") },
                    onFailure = { err ->
                        viewModel.showMessage(err.message ?: "Error al guardar el archivo")
                    }
                )
            }
        }
    }

    val openDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            coroutineScope.launch {
                val readResult = withContext(Dispatchers.IO) {
                    runCatching {
                        val fileName = resolveFileName(context, uri) ?: "teleporter-backup.zip"
                        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                            ?: error("No se pudo leer el archivo seleccionado")
                        fileName to bytes
                    }
                }
                readResult.fold(
                    onSuccess = { pair ->
                        viewModel.importTeleporter(pair.first, pair.second)
                    },
                    onFailure = { err ->
                        viewModel.showMessage(err.message ?: "No se pudo abrir el archivo")
                    }
                )
            }
        }
    }

    LaunchedEffect(uiState.pendingTeleporterExportBytes) {
        if (uiState.pendingTeleporterExportBytes != null) {
            val stamp = SimpleDateFormat("yyyyMMdd-HHmm", locale).format(Date())
            createDocumentLauncher.launch("pi-hole-teleporter-$stamp.zip")
        }
    }

    SystemContent(
        uiState = uiState,
        contentPadding = contentPadding,
        onRefresh = viewModel::refresh,
        onAddLocalHost = viewModel::addLocalHost,
        onDeleteLocalHost = viewModel::deleteLocalHost,
        onAddCname = viewModel::addCname,
        onDeleteCname = viewModel::deleteCname,
        onDeleteDhcpLease = viewModel::deleteDhcpLease,
        onDeleteNetworkDevice = viewModel::deleteNetworkDevice,
        onDismissDiagnosis = viewModel::dismissDiagnosisMessage,
        onRunGravity = viewModel::runGravity,
        onDismissGravityLog = viewModel::dismissGravityLog,
        onRestartDns = viewModel::restartDns,
        onFlushLogs = viewModel::flushLogs,
        onFlushNetwork = viewModel::flushNetworkTable,
        onExportTeleporter = viewModel::prepareTeleporterExport,
        onImportTeleporter = {
            openDocumentLauncher.launch(
                arrayOf("application/zip", "application/x-gzip", "application/gzip", "*/*")
            )
        },
        onSaveSettings = viewModel::saveCoreSettings,
        onSearchQueryChange = viewModel::updateSearchQuery,
        onSearchPartialToggle = viewModel::toggleSearchPartial,
        onExecuteListSearch = viewModel::executeListSearch,
        onReloadInterfaces = viewModel::loadInterfaces,
        onInspectClientQueries = onInspectClientQueries
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SystemContent(
    uiState: SystemUiState,
    contentPadding: PaddingValues,
    onRefresh: () -> Unit,
    onAddLocalHost: (String, String) -> Unit,
    onDeleteLocalHost: (LocalDnsHostRecord) -> Unit,
    onAddCname: (String, String, Int?) -> Unit,
    onDeleteCname: (CnameRecord) -> Unit,
    onDeleteDhcpLease: (DhcpLease) -> Unit,
    onDeleteNetworkDevice: (NetworkDevice) -> Unit,
    onDismissDiagnosis: (DiagnosisMessage) -> Unit,
    onRunGravity: () -> Unit,
    onDismissGravityLog: () -> Unit,
    onRestartDns: () -> Unit,
    onFlushLogs: () -> Unit,
    onFlushNetwork: () -> Unit,
    onExportTeleporter: () -> Unit,
    onImportTeleporter: () -> Unit,
    onSaveSettings: (PiHoleCoreSettings) -> Unit,
    onSearchQueryChange: (String) -> Unit = {},
    onSearchPartialToggle: (Boolean) -> Unit = {},
    onExecuteListSearch: () -> Unit = {},
    onReloadInterfaces: () -> Unit = {},
    onInspectClientQueries: (String) -> Unit = {}
) {
    val bottomPadding = contentPadding.calculateBottomPadding()
    var showAddHostDialog by remember { mutableStateOf(false) }
    var showAddCnameDialog by remember { mutableStateOf(false) }
    var confirmAction by remember { mutableStateOf<Pair<String, () -> Unit>?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = contentPadding.calculateTopPadding())
    ) {
        val requiresOverview = uiState.subTab != SystemSubTab.INTERFACES &&
            uiState.subTab != SystemSubTab.SEARCH_LISTS

        if (requiresOverview && uiState.isLoading && uiState.snapshot == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = bottomPadding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else if (requiresOverview && uiState.errorMessage != null && uiState.snapshot == null) {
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
                when (uiState.subTab) {
                    SystemSubTab.LOCAL_DNS -> {
                        uiState.snapshot?.let { snapshot ->
                            LocalDnsPane(
                                snapshot = snapshot,
                                bottomPadding = bottomPadding,
                                isMutating = uiState.isMutating,
                                onAddHost = { showAddHostDialog = true },
                                onDeleteHost = { r ->
                                    confirmAction = "¿Eliminar el registro \"${r.domain} → ${r.ip}\"?" to {
                                        onDeleteLocalHost(r)
                                    }
                                },
                                onAddCname = { showAddCnameDialog = true },
                                onDeleteCname = { r ->
                                    confirmAction = "¿Eliminar el CNAME \"${r.cname} → ${r.target}\"?" to {
                                        onDeleteCname(r)
                                    }
                                }
                            )
                        }
                    }

                    SystemSubTab.NETWORK_DHCP -> {
                        uiState.snapshot?.let { snapshot ->
                            NetworkPane(
                                snapshot = snapshot,
                                bottomPadding = bottomPadding,
                                isMutating = uiState.isMutating,
                                onDeleteDevice = { device ->
                                    confirmAction = "¿Eliminar dispositivo ${device.primaryDisplay} de la tabla de red?" to {
                                        onDeleteNetworkDevice(device)
                                    }
                                },
                                onInspectClientQueries = onInspectClientQueries
                            )
                        }
                    }

                    SystemSubTab.TOOLS -> {
                        uiState.snapshot?.let { snapshot ->
                            DiagnosisPane(
                                messages = snapshot.diagnosisMessages,
                                bottomPadding = bottomPadding,
                                isMutating = uiState.isMutating,
                                onDismissDiagnosis = onDismissDiagnosis
                            )
                        }
                    }

                    SystemSubTab.UPDATE_GRAVITY -> {
                        UpdateGravityPane(
                            bottomPadding = bottomPadding,
                            isMutating = uiState.isMutating,
                            isRunningGravity = uiState.isRunningGravity,
                            gravityOutputLog = uiState.gravityOutputLog,
                            onRunGravity = onRunGravity,
                            onDismissLog = onDismissGravityLog
                        )
                    }

                    SystemSubTab.SEARCH_LISTS -> {
                        SearchListsPane(
                            query = uiState.searchQuery,
                            partial = uiState.searchPartial,
                            isSearching = uiState.isSearchingLists,
                            result = uiState.searchResult,
                            error = uiState.searchError,
                            bottomPadding = bottomPadding,
                            onQueryChange = onSearchQueryChange,
                            onPartialToggle = onSearchPartialToggle,
                            onSearch = onExecuteListSearch
                        )
                    }

                    SystemSubTab.INTERFACES -> {
                        InterfacesPane(
                            interfaces = uiState.interfaces,
                            isLoading = uiState.isLoadingInterfaces,
                            error = uiState.interfacesError,
                            bottomPadding = bottomPadding,
                            onReload = onReloadInterfaces
                        )
                    }

                    SystemSubTab.TELEPORTER -> {
                        TeleporterPane(
                            bottomPadding = bottomPadding,
                            isMutating = uiState.isMutating,
                            onExportTeleporter = onExportTeleporter,
                            onImportTeleporter = onImportTeleporter
                        )
                    }

                    SystemSubTab.SETTINGS -> {
                        uiState.snapshot?.let { snapshot ->
                            SettingsPane(
                                section = uiState.settingsSection,
                                settings = snapshot.settings,
                                runtime = snapshot.runtime,
                                dnsCacheMetrics = snapshot.dnsCacheMetrics,
                                dnsReplyMetrics = snapshot.dnsReplyMetrics,
                                dhcpServerMetrics = snapshot.dhcpServerMetrics,
                                leases = snapshot.dhcpLeases,
                                activeInstanceBaseUrl = uiState.activeInstance?.baseUrl,
                                bottomPadding = bottomPadding,
                                isMutating = uiState.isMutating,
                                onSave = onSaveSettings,
                                onDeleteLease = { lease ->
                                    confirmAction = "¿Liberar concesión DHCP de ${lease.ip}?" to {
                                        onDeleteDhcpLease(lease)
                                    }
                                },
                                onRestartDns = {
                                    confirmAction = "¿Reiniciar el resolvedor DNS de Pi-hole (pihole-FTL)?" to onRestartDns
                                },
                                onFlushLogs = {
                                    confirmAction = "¿Vaciar los logs DNS y las últimas 24h de caché en memoria?" to onFlushLogs
                                },
                                onFlushNetwork = {
                                    confirmAction = "¿Vaciar la tabla de dispositivos de red / ARP?" to onFlushNetwork
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAddHostDialog) {
        AddLocalHostDialog(
            onDismiss = { showAddHostDialog = false },
            onSave = { ip, domain ->
                showAddHostDialog = false
                onAddLocalHost(ip, domain)
            }
        )
    }

    if (showAddCnameDialog) {
        AddCnameDialog(
            onDismiss = { showAddCnameDialog = false },
            onSave = { cname, target, ttl ->
                showAddCnameDialog = false
                onAddCname(cname, target, ttl)
            }
        )
    }

    if (uiState.subTab != SystemSubTab.UPDATE_GRAVITY) {
        uiState.gravityOutputLog?.let { logText ->
            AlertDialog(
                onDismissRequest = onDismissGravityLog,
                title = { Text("Resultado de Gravity") },
                text = {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 360.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        Text(
                            text = logText,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            lineHeight = 15.sp
                        )
                    }
                },
                confirmButton = {
                    Button(onClick = onDismissGravityLog) { Text("Cerrar") }
                }
            )
        }
    }

    confirmAction?.let { target ->
        AlertDialog(
            onDismissRequest = { confirmAction = null },
            title = { Text("Confirmar acción") },
            text = { Text(target.first) },
            confirmButton = {
                Button(
                    onClick = {
                        confirmAction = null
                        target.second()
                    }
                ) { Text("Confirmar") }
            },
            dismissButton = {
                TextButton(onClick = { confirmAction = null }) { Text("Cancelar") }
            }
        )
    }
}

@Composable
private fun LocalDnsPane(
    snapshot: SystemOverviewSnapshot,
    bottomPadding: Dp,
    isMutating: Boolean,
    onAddHost: () -> Unit,
    onDeleteHost: (LocalDnsHostRecord) -> Unit,
    onAddCname: () -> Unit,
    onDeleteCname: (CnameRecord) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 12.dp,
            bottom = bottomPadding + 24.dp
        ),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Registros DNS A / AAAA (${snapshot.localHosts.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                TextButton(onClick = onAddHost, enabled = !isMutating) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Añadir")
                }
            }
        }

        if (snapshot.localHosts.isEmpty()) {
            item { EmptySystemHint("No hay registros DNS locales configurados.") }
        } else {
            items(items = snapshot.localHosts, key = { "host_${it.rawEntry}" }) { record ->
                ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = record.domain,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = record.ip,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { onDeleteHost(record) }, enabled = !isMutating) {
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

        item {
            HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Registros CNAME (${snapshot.cnameRecords.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                TextButton(onClick = onAddCname, enabled = !isMutating) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Añadir")
                }
            }
        }

        if (snapshot.cnameRecords.isEmpty()) {
            item { EmptySystemHint("No hay registros CNAME configurados.") }
        } else {
            items(items = snapshot.cnameRecords, key = { "cname_${it.rawEntry}" }) { cname ->
                ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${cname.cname} → ${cname.target}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            cname.ttl?.let { ttl ->
                                Text(
                                    text = "TTL: $ttl s",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        IconButton(onClick = { onDeleteCname(cname) }, enabled = !isMutating) {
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

@Composable
private fun NetworkPane(
    snapshot: SystemOverviewSnapshot,
    bottomPadding: Dp,
    isMutating: Boolean,
    onDeleteDevice: (NetworkDevice) -> Unit,
    onInspectClientQueries: (String) -> Unit
) {
    val locale = LocalLocale.current.platformLocale
    val dateFmt = remember(locale) { SimpleDateFormat("dd/MM HH:mm", locale) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 12.dp,
            bottom = bottomPadding + 24.dp
        ),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text(
                text = "Dispositivos de red detectados (${snapshot.networkDevices.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
        }

        if (snapshot.networkDevices.isEmpty()) {
            item { EmptySystemHint("No hay dispositivos registrados en la tabla de red.") }
        } else {
            items(items = snapshot.networkDevices, key = { "dev_${it.id}" }) { device ->
                val primaryIp = device.ips.firstOrNull()?.ip
                ElevatedCard(
                    onClick = { if (!primaryIp.isNullOrBlank()) onInspectClientQueries(primaryIp) },
                    enabled = !primaryIp.isNullOrBlank(),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = device.primaryDisplay,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            val ipsText = device.ips.joinToString(", ") { it.ip }.ifBlank { "Sin IP" }
                            Text(
                                text = "$ipsText · ${device.macAddress}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            val lastQuery = device.lastQueryEpochSec?.takeIf { it > 0L }?.let {
                                "Última consulta: ${dateFmt.format(Date(it * 1000L))}"
                            }
                            val meta = listOfNotNull(
                                device.vendor?.takeIf { it.isNotBlank() },
                                lastQuery
                            ).joinToString(" · ")
                            if (meta.isNotBlank()) {
                                Text(
                                    text = meta,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        IconButton(onClick = { onDeleteDevice(device) }, enabled = !isMutating) {
                            Icon(
                                Icons.Default.DeleteOutline,
                                contentDescription = "Eliminar dispositivo",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DiagnosisPane(
    messages: List<DiagnosisMessage>,
    bottomPadding: Dp,
    isMutating: Boolean,
    onDismissDiagnosis: (DiagnosisMessage) -> Unit
) {
    val locale = LocalLocale.current.platformLocale
    val dateFmt = remember(locale) { SimpleDateFormat("dd/MM/yyyy HH:mm", locale) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 12.dp,
            bottom = bottomPadding + 24.dp
        ),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text(
                text = "Pi-hole diagnosis (${messages.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
        }

        if (messages.isEmpty()) {
            item { EmptySystemHint("Sin advertencias de diagnóstico activas.") }
        } else {
            items(items = messages, key = { "diag_${it.id}" }) { msg ->
                ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.WarningAmber,
                            contentDescription = null,
                            tint = PiHoleAmber
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "${msg.type} · ${dateFmt.format(Date(msg.timestampEpochSec * 1000L))}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = msg.message,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        IconButton(onClick = { onDismissDiagnosis(msg) }, enabled = !isMutating) {
                            Icon(Icons.Default.DeleteOutline, contentDescription = "Descartar")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UpdateGravityPane(
    bottomPadding: Dp,
    isMutating: Boolean,
    isRunningGravity: Boolean,
    gravityOutputLog: String?,
    onRunGravity: () -> Unit,
    onDismissLog: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 12.dp,
            bottom = bottomPadding + 24.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Update Gravity",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Descarga y reconstruye la base de datos de dominios bloqueados a partir de las listas suscritas.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = onRunGravity,
                        enabled = !isRunningGravity && !isMutating,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (isRunningGravity) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Actualizando Gravity...")
                        } else {
                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Update")
                        }
                    }
                }
            }
        }

        gravityOutputLog?.let { logText ->
            item {
                ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Registro de ejecución",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            TextButton(onClick = onDismissLog) { Text("Limpiar") }
                        }
                        Text(
                            text = logText,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            lineHeight = 15.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchListsPane(
    query: String,
    partial: Boolean,
    isSearching: Boolean,
    result: ListSearchResult?,
    error: String?,
    bottomPadding: Dp,
    onQueryChange: (String) -> Unit,
    onPartialToggle: (Boolean) -> Unit,
    onSearch: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 12.dp,
            bottom = bottomPadding + 24.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Search Lists",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Busca si un dominio está presente en reglas personalizadas o en tus adlists de Gravity.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = query,
                        onValueChange = onQueryChange,
                        label = { Text("Dominio (ej. doubleclick.net)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { onSearch() }),
                        modifier = Modifier.fillMaxWidth()
                    )
                    SwitchSettingRow(
                        title = "Coincidencia parcial (partial match)",
                        checked = partial,
                        onCheckedChange = onPartialToggle
                    )
                    Button(
                        onClick = onSearch,
                        enabled = !isSearching && query.isNotBlank(),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (isSearching) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Buscando...")
                        } else {
                            Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Buscar en listas")
                        }
                    }
                    error?.let {
                        Text(
                            text = it,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }

        if (result != null) {
            item {
                Text(
                    text = "Reglas de dominio (${result.domainHits.size})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
            }
            if (result.domainHits.isEmpty()) {
                item { EmptySystemHint("Sin coincidencias en reglas de dominio para \"${result.query}\".") }
            } else {
                items(items = result.domainHits, key = { "dom_${it.id}_${it.domain}" }) { hit ->
                    val isAllow = hit.type.equals("allow", ignoreCase = true)
                    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = hit.domain,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(1f)
                                )
                                Surface(
                                    color = (if (isAllow) PiHoleGreen else PiHoleRed).copy(alpha = 0.16f),
                                    shape = MaterialTheme.shapes.extraSmall
                                ) {
                                    Text(
                                        text = "${hit.type} · ${hit.kind}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isAllow) PiHoleGreen else PiHoleRed,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            hit.comment?.takeIf { it.isNotBlank() }?.let { comment ->
                                Text(
                                    text = comment,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            item {
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                Text(
                    text = "Adlists / Gravity (${result.gravityHits.size})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
            }
            if (result.gravityHits.isEmpty()) {
                item { EmptySystemHint("Sin coincidencias en Gravity para \"${result.query}\".") }
            } else {
                items(
                    items = result.gravityHits,
                    key = { "grav_${it.listId}_${it.domain}_${it.listAddress}" }
                ) { hit ->
                    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = hit.domain,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            val source = hit.listAddress ?: hit.listId?.let { "Lista #$it" }
                            source?.let {
                                Text(
                                    text = it,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            hit.comment?.takeIf { it.isNotBlank() }?.let { comment ->
                                Text(
                                    text = comment,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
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
private fun InterfacesPane(
    interfaces: List<NetworkInterfaceInfo>,
    isLoading: Boolean,
    error: String?,
    bottomPadding: Dp,
    onReload: () -> Unit
) {
    val locale = LocalLocale.current.platformLocale

    if (isLoading && interfaces.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = bottomPadding),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator()
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 12.dp,
            bottom = bottomPadding + 24.dp
        ),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Network Interfaces (${interfaces.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                IconButton(onClick = onReload, enabled = !isLoading) {
                    Icon(Icons.Default.Refresh, contentDescription = "Recargar")
                }
            }
        }

        error?.let { err ->
            item {
                ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(err, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                        OutlinedButton(onClick = onReload) { Text("Reintentar") }
                    }
                }
            }
        }

        if (interfaces.isEmpty() && error == null) {
            item { EmptySystemHint("No se detectaron interfaces de red.") }
        } else {
            items(items = interfaces, key = { it.name }) { iface ->
                val isUp = iface.state.equals("up", ignoreCase = true) ||
                    iface.flags.any { it.equals("UP", ignoreCase = true) }
                ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Wifi,
                                    contentDescription = null,
                                    tint = if (isUp) PiHoleGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = iface.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                iface.type?.let { type ->
                                    Text(
                                        text = "($type)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Surface(
                                color = (if (isUp) PiHoleGreen else MaterialTheme.colorScheme.surfaceContainerHighest)
                                    .copy(alpha = if (isUp) 0.16f else 1f),
                                shape = MaterialTheme.shapes.extraSmall
                            ) {
                                Text(
                                    text = iface.state?.uppercase(locale) ?: if (isUp) "UP" else "DOWN",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isUp) PiHoleGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }

                        val metaParts = buildList {
                            iface.macAddress?.takeIf { it.isNotBlank() }?.let { add("MAC: $it") }
                            iface.speedMbps?.takeIf { it > 0L }?.let { add("$it Mbps") }
                            iface.carrier?.let { add(if (it) "Link activo" else "Sin enlace") }
                        }
                        if (metaParts.isNotEmpty()) {
                            Text(
                                text = metaParts.joinToString(" · "),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        if (iface.addresses.isNotEmpty()) {
                            iface.addresses.forEach { addr ->
                                val cidr = addr.prefixLength?.let { "/$it" }.orEmpty()
                                val fam = addr.family?.let { " ($it)" }.orEmpty()
                                Text(
                                    text = "${addr.address}$cidr$fam",
                                    fontFamily = FontFamily.Monospace,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }

                        if (iface.rxBytes != null || iface.txBytes != null) {
                            val rx = iface.rxBytes?.let { formatBytes(it, locale) } ?: "-"
                            val tx = iface.txBytes?.let { formatBytes(it, locale) } ?: "-"
                            Text(
                                text = "RX: $rx  ·  TX: $tx",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TeleporterPane(
    bottomPadding: Dp,
    isMutating: Boolean,
    onExportTeleporter: () -> Unit,
    onImportTeleporter: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 12.dp,
            bottom = bottomPadding + 24.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.Backup, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(
                            text = "Teleporter (Copia de seguridad)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Text(
                        text = "Exporta o restaura listas, grupos, clientes, DNS local y configuración completa de Pi-hole (.zip).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onExportTeleporter,
                            enabled = !isMutating,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Exportar")
                        }
                        OutlinedButton(
                            onClick = onImportTeleporter,
                            enabled = !isMutating,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Restaurar")
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SettingsPane(
    section: SettingsSection,
    settings: PiHoleCoreSettings,
    runtime: SystemRuntimeSummary,
    dnsCacheMetrics: DnsCacheMetrics?,
    dnsReplyMetrics: DnsReplyMetrics?,
    dhcpServerMetrics: DhcpServerMetrics?,
    leases: List<DhcpLease>,
    activeInstanceBaseUrl: String?,
    bottomPadding: Dp,
    isMutating: Boolean,
    onSave: (PiHoleCoreSettings) -> Unit,
    onDeleteLease: (DhcpLease) -> Unit,
    onRestartDns: () -> Unit,
    onFlushLogs: () -> Unit,
    onFlushNetwork: () -> Unit,
    initialExpertMode: Boolean = false
) {
    val locale = LocalLocale.current.platformLocale
    val dateFmt = remember(locale) { SimpleDateFormat("dd/MM HH:mm", locale) }
    val fullDateFmt = remember(locale) { SimpleDateFormat("EEEE, MMMM d yyyy, HH:mm:ss", locale) }
    val nf = remember(locale) { NumberFormat.getIntegerInstance(locale) }
    var expertMode by rememberSaveable { mutableStateOf(initialExpertMode) }

    var upstreamsText by remember(settings) {
        mutableStateOf(settings.upstreams.joinToString("\n"))
    }
    var dnssec by remember(settings) { mutableStateOf(settings.dnssec) }
    var queryLogging by remember(settings) { mutableStateOf(settings.queryLogging) }
    var listeningMode by remember(settings) { mutableStateOf(settings.listeningMode) }
    var domainName by remember(settings) { mutableStateOf(settings.domainName) }
    var expandHosts by remember(settings) { mutableStateOf(settings.expandHosts) }
    var domainNeeded by remember(settings) { mutableStateOf(settings.domainNeeded) }
    var bogusPriv by remember(settings) { mutableStateOf(settings.bogusPriv) }
    var privacyLevel by remember(settings) { mutableIntStateOf(settings.privacyLevel) }
    var dhcpActive by remember(settings) { mutableStateOf(settings.dhcpActive) }
    var dhcpStart by remember(settings) { mutableStateOf(settings.dhcpStart) }
    var dhcpEnd by remember(settings) { mutableStateOf(settings.dhcpEnd) }
    var dhcpRouter by remember(settings) { mutableStateOf(settings.dhcpRouter) }
    var dhcpNetmask by remember(settings) { mutableStateOf(settings.dhcpNetmask) }
    var dhcpLeaseTime by remember(settings) { mutableStateOf(settings.dhcpLeaseTime) }
    var dhcpIpv6 by remember(settings) { mutableStateOf(settings.dhcpIpv6) }
    var dhcpRapidCommit by remember(settings) { mutableStateOf(settings.dhcpRapidCommit) }
    var dhcpMultiDns by remember(settings) { mutableStateOf(settings.dhcpMultiDns) }
    var dhcpIgnoreUnknownClients by remember(settings) { mutableStateOf(settings.dhcpIgnoreUnknownClients) }
    var dhcpHostsText by remember(settings) {
        mutableStateOf(settings.dhcpHosts.joinToString("\n"))
    }
    var appSudo by remember(settings) { mutableStateOf(settings.appSudo) }

    val buildUpdatedSettings = {
        PiHoleCoreSettings(
            upstreams = upstreamsText.lines().map { it.trim() }.filter { it.isNotEmpty() },
            dnssec = dnssec,
            queryLogging = queryLogging,
            privacyLevel = privacyLevel,
            dhcpActive = dhcpActive,
            dhcpStart = dhcpStart.trim(),
            dhcpEnd = dhcpEnd.trim(),
            dhcpRouter = dhcpRouter.trim(),
            dhcpLeaseTime = dhcpLeaseTime.trim(),
            appSudo = appSudo,
            listeningMode = listeningMode,
            dnsInterface = settings.dnsInterface,
            domainName = domainName.trim(),
            domainLocal = settings.domainLocal,
            domainIsObject = settings.domainIsObject,
            expandHosts = expandHosts,
            domainNeeded = domainNeeded,
            bogusPriv = bogusPriv,
            dhcpNetmask = dhcpNetmask.trim(),
            dhcpIpv6 = dhcpIpv6,
            dhcpRapidCommit = dhcpRapidCommit,
            dhcpMultiDns = dhcpMultiDns,
            dhcpIgnoreUnknownClients = dhcpIgnoreUnknownClients,
            dhcpHosts = dhcpHostsText.lines().map { it.trim() }.filter { it.isNotEmpty() }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 12.dp,
            bottom = bottomPadding + 24.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        when (section) {
            SettingsSection.SYSTEM -> {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "System Settings",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Normal
                        )
                        BasicExpertToggle(
                            expertMode = expertMode,
                            onToggle = { expertMode = !expertMode }
                        )
                    }
                }

                item {
                    SystemInformationCard(
                        runtime = runtime,
                        locale = locale,
                        fullDateFmt = fullDateFmt
                    )
                }

                if (expertMode && dnsCacheMetrics != null) {
                    item {
                        DnsCacheMetricsCard(
                            cache = dnsCacheMetrics,
                            locale = locale,
                            nf = nf
                        )
                    }
                }

                if (expertMode && dhcpServerMetrics != null) {
                    item {
                        DhcpServerMetricsCard(
                            dhcp = dhcpServerMetrics,
                            nf = nf
                        )
                    }
                }

                dnsReplyMetrics?.let { replies ->
                    item {
                        DnsReplyMetricsCard(
                            replies = replies,
                            locale = locale,
                            nf = nf
                        )
                    }
                }

                if (expertMode) {
                    item {
                        ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "Actions",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Medium
                                )
                                Button(
                                    onClick = onRestartDns,
                                    enabled = !isMutating,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = PiHoleAmber,
                                        contentColor = Color.White
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Restart DNS resolver")
                                }
                                Button(
                                    onClick = onFlushNetwork,
                                    enabled = !isMutating,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = PiHoleRed,
                                        contentColor = Color.White
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Flush network table")
                                }
                                Button(
                                    onClick = onFlushLogs,
                                    enabled = !isMutating,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = PiHoleRed,
                                        contentColor = Color.White
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Flush logs (last 24 hours)")
                                }
                            }
                        }
                    }
                }
            }

            SettingsSection.DNS -> {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "DNS Settings",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Normal
                        )
                        BasicExpertToggle(
                            expertMode = expertMode,
                            onToggle = { expertMode = !expertMode }
                        )
                    }
                }

                item {
                    UpstreamDnsServersCard(
                        upstreamsText = upstreamsText,
                        onUpstreamsTextChange = { upstreamsText = it },
                        onReset = { upstreamsText = settings.upstreams.joinToString("\n") }
                    )
                }

                if (expertMode) {
                    item {
                        DnsInterfaceSettingsCard(
                            listeningMode = listeningMode,
                            interfaceName = settings.dnsInterface.ifBlank {
                                runtime.primaryIpv4Interface.orEmpty()
                            },
                            onListeningModeChange = { listeningMode = it },
                            onReset = { listeningMode = settings.listeningMode }
                        )
                    }

                    item {
                        DnsDomainSettingsCard(
                            domainName = domainName,
                            expandHosts = expandHosts,
                            onDomainNameChange = { domainName = it },
                            onExpandHostsChange = { expandHosts = it },
                            onReset = {
                                domainName = settings.domainName
                                expandHosts = settings.expandHosts
                            }
                        )
                    }

                    item {
                        AdvancedDnsSettingsCard(
                            domainNeeded = domainNeeded,
                            bogusPriv = bogusPriv,
                            dnssec = dnssec,
                            onDomainNeededChange = { domainNeeded = it },
                            onBogusPrivChange = { bogusPriv = it },
                            onDnssecChange = { dnssec = it },
                            onReset = {
                                domainNeeded = settings.domainNeeded
                                bogusPriv = settings.bogusPriv
                                dnssec = settings.dnssec
                            }
                        )
                    }
                }

                item {
                    Button(
                        onClick = { onSave(buildUpdatedSettings()) },
                        enabled = !isMutating,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF3C8DBC),
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(4.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Save & Apply")
                    }
                }
            }

            SettingsSection.DHCP -> {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "DHCP Settings",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Normal
                        )
                        BasicExpertToggle(
                            expertMode = expertMode,
                            onToggle = { expertMode = !expertMode }
                        )
                    }
                }

                item {
                    DhcpSettingsCard(
                        dhcpActive = dhcpActive,
                        dhcpStart = dhcpStart,
                        dhcpEnd = dhcpEnd,
                        dhcpRouter = dhcpRouter,
                        dhcpNetmask = dhcpNetmask,
                        dhcpIpv6 = dhcpIpv6,
                        onDhcpActiveChange = { dhcpActive = it },
                        onDhcpStartChange = { dhcpStart = it },
                        onDhcpEndChange = { dhcpEnd = it },
                        onDhcpRouterChange = { dhcpRouter = it },
                        onDhcpNetmaskChange = { dhcpNetmask = it },
                        onDhcpIpv6Change = { dhcpIpv6 = it },
                        onReset = {
                            dhcpActive = settings.dhcpActive
                            dhcpStart = settings.dhcpStart
                            dhcpEnd = settings.dhcpEnd
                            dhcpRouter = settings.dhcpRouter
                            dhcpNetmask = settings.dhcpNetmask
                            dhcpIpv6 = settings.dhcpIpv6
                        }
                    )
                }

                if (expertMode) {
                    item {
                        AdvancedDhcpSettingsCard(
                            leaseTime = dhcpLeaseTime,
                            rapidCommit = dhcpRapidCommit,
                            multiDns = dhcpMultiDns,
                            ignoreUnknownClients = dhcpIgnoreUnknownClients,
                            onLeaseTimeChange = { dhcpLeaseTime = it },
                            onRapidCommitChange = { dhcpRapidCommit = it },
                            onMultiDnsChange = { dhcpMultiDns = it },
                            onIgnoreUnknownClientsChange = { dhcpIgnoreUnknownClients = it },
                            onReset = {
                                dhcpLeaseTime = settings.dhcpLeaseTime
                                dhcpRapidCommit = settings.dhcpRapidCommit
                                dhcpMultiDns = settings.dhcpMultiDns
                                dhcpIgnoreUnknownClients = settings.dhcpIgnoreUnknownClients
                            }
                        )
                    }
                }

                item {
                    ActiveDhcpLeasesCard(
                        leases = leases,
                        dateFmt = dateFmt,
                        isMutating = isMutating,
                        onDeleteLease = onDeleteLease,
                        onCopyLeaseToStatic = { lease ->
                            val newLine = listOfNotNull(
                                lease.macAddress.takeIf { it.isNotBlank() },
                                lease.ip.takeIf { it.isNotBlank() },
                                lease.hostname.takeIf { it.isNotBlank() }
                            ).joinToString(",")
                            val lines = dhcpHostsText.lines().map { it.trim() }.filter { it.isNotEmpty() }
                            if (newLine.isNotEmpty() && lines.none { it.equals(newLine, ignoreCase = true) }) {
                                dhcpHostsText = (lines + newLine).joinToString("\n")
                            }
                        }
                    )
                }

                if (expertMode) {
                    item {
                        StaticDhcpConfigurationCard(
                            hostsText = dhcpHostsText,
                            onHostsTextChange = { dhcpHostsText = it },
                            onReset = { dhcpHostsText = settings.dhcpHosts.joinToString("\n") }
                        )
                    }
                }

                item {
                    Button(
                        onClick = { onSave(buildUpdatedSettings()) },
                        enabled = !isMutating,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF3C8DBC),
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(4.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Save & Apply")
                    }
                }
            }

            SettingsSection.WEB_API -> {
                item {
                    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Web interface / API",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            activeInstanceBaseUrl?.let { url ->
                                SystemInfoRow("Servidor conectado", url)
                            }
                            SwitchSettingRow(
                                title = "Permitir cambios con App Password (app_sudo)",
                                checked = appSudo,
                                onCheckedChange = { appSudo = it }
                            )
                        }
                    }
                }
                item {
                    SaveSettingsButton(isMutating = isMutating) {
                        onSave(buildUpdatedSettings())
                    }
                }
            }

            SettingsSection.PRIVACY -> {
                item {
                    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Privacy",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Nivel de privacidad (misc.privacylevel)",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                val levels = listOf(
                                    0 to "0 · Mostrar todo",
                                    1 to "1 · Ocultar dominios",
                                    2 to "2 · Ocultar dom. y clientes",
                                    3 to "3 · Anónimo"
                                )
                                levels.forEach { item ->
                                    FilterChip(
                                        selected = privacyLevel == item.first,
                                        onClick = { privacyLevel = item.first },
                                        label = { Text(item.second) }
                                    )
                                }
                            }
                        }
                    }
                }
                item {
                    SaveSettingsButton(isMutating = isMutating) {
                        onSave(buildUpdatedSettings())
                    }
                }
            }
        }
    }
}

@Composable
private fun SaveSettingsButton(
    isMutating: Boolean,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        enabled = !isMutating,
        modifier = Modifier.fillMaxWidth()
    ) {
        Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text("Guardar configuración en Pi-hole")
    }
}

private data class DnsUpstreamPreset(
    val name: String,
    val ipv4Primary: String,
    val ipv4Secondary: String,
    val ipv6Primary: String? = null,
    val ipv6Secondary: String? = null
)

private val PiHoleUpstreamPresets = listOf(
    DnsUpstreamPreset(
        name = "Google (ECS, DNSSEC)",
        ipv4Primary = "8.8.8.8",
        ipv4Secondary = "8.8.4.4",
        ipv6Primary = "2001:4860:4860:0:0:0:0:8888",
        ipv6Secondary = "2001:4860:4860:0:0:0:0:8844"
    ),
    DnsUpstreamPreset(
        name = "OpenDNS (ECS, DNSSEC)",
        ipv4Primary = "208.67.222.222",
        ipv4Secondary = "208.67.220.220",
        ipv6Primary = "2620:119:35::35",
        ipv6Secondary = "2620:119:53::53"
    ),
    DnsUpstreamPreset(
        name = "Level3",
        ipv4Primary = "4.2.2.1",
        ipv4Secondary = "4.2.2.2"
    ),
    DnsUpstreamPreset(
        name = "Comodo",
        ipv4Primary = "8.26.56.26",
        ipv4Secondary = "8.20.247.20"
    ),
    DnsUpstreamPreset(
        name = "Quad9 (filtered, DNSSEC)",
        ipv4Primary = "9.9.9.9",
        ipv4Secondary = "149.112.112.112",
        ipv6Primary = "2620:fe::fe",
        ipv6Secondary = "2620:fe::9"
    ),
    DnsUpstreamPreset(
        name = "Quad9 (unfiltered, DNSSEC)",
        ipv4Primary = "9.9.9.10",
        ipv4Secondary = "149.112.112.10",
        ipv6Primary = "2620:fe::10",
        ipv6Secondary = "2620:fe::fe:10"
    ),
    DnsUpstreamPreset(
        name = "Quad9 (filtered, ECS, DNSSEC)",
        ipv4Primary = "9.9.9.11",
        ipv4Secondary = "149.112.112.11",
        ipv6Primary = "2620:fe::11",
        ipv6Secondary = "2620:fe::fe:11"
    ),
    DnsUpstreamPreset(
        name = "Cloudflare (DNSSEC)",
        ipv4Primary = "1.1.1.1",
        ipv4Secondary = "1.0.0.1",
        ipv6Primary = "2606:4700:4700::1111",
        ipv6Secondary = "2606:4700:4700::1001"
    )
)

private fun normalizeUpstreamToken(raw: String): String {
    val trimmed = raw.trim().lowercase(Locale.ROOT)
    val withoutDefaultPort = if (trimmed.endsWith("#53")) trimmed.removeSuffix("#53") else trimmed
    if (!withoutDefaultPort.contains(':') || withoutDefaultPort.contains('#')) return withoutDefaultPort
    return expandIpv6ForComparison(withoutDefaultPort) ?: withoutDefaultPort
}

private fun expandIpv6ForComparison(address: String): String? {
    val halves = address.split("::")
    if (halves.size > 2) return null
    val left = if (halves[0].isEmpty()) emptyList() else halves[0].split(":")
    val right = if (halves.size == 2 && halves[1].isNotEmpty()) halves[1].split(":") else emptyList()
    val missing = 8 - (left.size + right.size)
    if (missing < 0 || (halves.size == 1 && missing != 0)) return null
    val groups = buildList {
        addAll(left)
        repeat(missing) { add("0") }
        addAll(right)
    }
    return groups.joinToString(":") { g ->
        g.trimStart('0').ifEmpty { "0" }
    }
}

private fun presetUpstreamKeys(): Set<String> = buildSet {
    PiHoleUpstreamPresets.forEach { preset ->
        add(normalizeUpstreamToken(preset.ipv4Primary))
        add(normalizeUpstreamToken(preset.ipv4Secondary))
        preset.ipv6Primary?.let { add(normalizeUpstreamToken(it)) }
        preset.ipv6Secondary?.let { add(normalizeUpstreamToken(it)) }
    }
}

private fun toggleUpstreamInList(currentLines: List<String>, target: String, enable: Boolean): List<String> {
    val targetKey = normalizeUpstreamToken(target)
    val filtered = currentLines.filterNot { normalizeUpstreamToken(it) == targetKey }
    return if (enable) filtered + target else filtered
}

@Composable
private fun PiHoleSettingsCard(
    title: String,
    showExpertIcon: Boolean = false,
    onReset: (() -> Unit)? = null,
    accentColor: Color = PiHoleAmber,
    content: @Composable () -> Unit
) {
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(4.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .background(accentColor)
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Medium
                        )
                        if (showExpertIcon) {
                            Icon(
                                imageVector = Icons.Default.Build,
                                contentDescription = "Expert setting",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                    if (onReset != null) {
                        IconButton(
                            onClick = onReset,
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Reset section",
                                tint = PiHoleAmber,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
                HorizontalDivider()
                content()
            }
        }
    }
}

@Composable
private fun UpstreamDnsServersCard(
    upstreamsText: String,
    onUpstreamsTextChange: (String) -> Unit,
    onReset: () -> Unit
) {
    val lines = remember(upstreamsText) {
        upstreamsText.lines().map { it.trim() }.filter { it.isNotEmpty() }
    }
    val activeKeys = remember(lines) { lines.map(::normalizeUpstreamToken).toSet() }
    val presetKeys = remember { presetUpstreamKeys() }
    val customCount = remember(lines) {
        lines.count { normalizeUpstreamToken(it) !in presetKeys }
    }
    var customExpanded by rememberSaveable { mutableStateOf(true) }

    PiHoleSettingsCard(
        title = "Upstream DNS Servers",
        onReset = onReset
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "IPv4",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                modifier = Modifier.width(68.dp)
            )
            Text(
                text = "IPv6",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                modifier = Modifier.width(68.dp)
            )
            Text(
                text = "Name",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 6.dp)
            )
        }
        HorizontalDivider()

        PiHoleUpstreamPresets.forEachIndexed { index, preset ->
            val stripeColor = if (index % 2 == 0) {
                MaterialTheme.colorScheme.surfaceContainerLow
            } else {
                Color.Transparent
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(stripeColor)
                    .padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.width(68.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CompactDnsCheckbox(
                        checked = normalizeUpstreamToken(preset.ipv4Primary) in activeKeys,
                        onCheckedChange = { checked ->
                            val updated = toggleUpstreamInList(lines, preset.ipv4Primary, checked)
                            onUpstreamsTextChange(updated.joinToString("\n"))
                        }
                    )
                    CompactDnsCheckbox(
                        checked = normalizeUpstreamToken(preset.ipv4Secondary) in activeKeys,
                        onCheckedChange = { checked ->
                            val updated = toggleUpstreamInList(lines, preset.ipv4Secondary, checked)
                            onUpstreamsTextChange(updated.joinToString("\n"))
                        }
                    )
                }
                Row(
                    modifier = Modifier.width(68.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (preset.ipv6Primary != null && preset.ipv6Secondary != null) {
                        CompactDnsCheckbox(
                            checked = normalizeUpstreamToken(preset.ipv6Primary) in activeKeys,
                            onCheckedChange = { checked ->
                                val updated = toggleUpstreamInList(lines, preset.ipv6Primary, checked)
                                onUpstreamsTextChange(updated.joinToString("\n"))
                            }
                        )
                        CompactDnsCheckbox(
                            checked = normalizeUpstreamToken(preset.ipv6Secondary) in activeKeys,
                            onCheckedChange = { checked ->
                                val updated = toggleUpstreamInList(lines, preset.ipv6Secondary, checked)
                                onUpstreamsTextChange(updated.joinToString("\n"))
                            }
                        )
                    } else {
                        Spacer(modifier = Modifier.size(32.dp))
                    }
                }
                Text(
                    text = preset.name,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 6.dp, end = 4.dp)
                )
            }
            if (index < PiHoleUpstreamPresets.lastIndex) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            }
        }

        Text(
            text = buildAnnotatedString {
                append(
                    "ECS (Extended Client Subnet) defines a mechanism for recursive resolvers to send partial client IP address information to authoritative DNS name servers. " +
                        "Content Delivery Networks (CDNs) and latency-sensitive services use this to give geo-located responses when responding to name lookups coming through public DNS resolvers. "
                )
                withStyle(SpanStyle(fontStyle = FontStyle.Italic)) {
                    append("Note that ECS may result in reduced privacy.")
                }
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(4.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            color = MaterialTheme.colorScheme.surfaceContainerLowest
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { customExpanded = !customExpanded }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val plural = if (customCount == 1) "" else "s"
                    Text(
                        text = "Custom DNS servers ($customCount custom server$plural enabled)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = if (customExpanded) Icons.Default.Remove else Icons.Default.Add,
                        contentDescription = if (customExpanded) "Collapse" else "Expand",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
                if (customExpanded) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "The following list contains all DNS servers selected above. " +
                                "Furthermore, you can add your own custom DNS servers here. " +
                                "The expected format is one server per line in form of IP#port, where the port is optional. " +
                                "If given, it has to be separated by a hash # from the address (e.g. 127.0.0.1#5335 for a local unbound instance running on port 5335). " +
                                "The port defaults to 53 if omitted.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedTextField(
                            value = upstreamsText,
                            onValueChange = onUpstreamsTextChange,
                            textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                            placeholder = { Text("127.0.0.1#5335") },
                            minLines = 3,
                            maxLines = 8,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactDnsCheckbox(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Box(
        modifier = Modifier.size(32.dp),
        contentAlignment = Alignment.Center
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}

@Composable
private fun DnsInterfaceSettingsCard(
    listeningMode: String,
    interfaceName: String,
    onListeningModeChange: (String) -> Unit,
    onReset: () -> Unit
) {
    val ifaceDisplay = interfaceName.ifBlank { "default" }
    val normalizedMode = listeningMode.uppercase(Locale.ROOT)

    PiHoleSettingsCard(
        title = "Interface settings",
        showExpertIcon = true,
        onReset = onReset
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(4.dp),
            border = BorderStroke(1.dp, PiHoleGreen),
            color = PiHoleGreen.copy(alpha = 0.06f)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "Recommended setting",
                    style = MaterialTheme.typography.titleSmall,
                    color = PiHoleGreen,
                    fontWeight = FontWeight.SemiBold
                )
                DnsInterfaceRadioRow(
                    selected = normalizedMode == "LOCAL",
                    label = "Allow only local requests",
                    description = "Allows only queries from devices that are on a subnet directly connected to this Pi-hole (local devices).",
                    onClick = { onListeningModeChange("LOCAL") }
                )
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(4.dp),
            border = BorderStroke(1.dp, PiHoleRed),
            color = PiHoleRed.copy(alpha = 0.06f)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "Potentially dangerous options",
                    style = MaterialTheme.typography.titleSmall,
                    color = PiHoleRed,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Make sure your Pi-hole is properly firewall-ed!",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium
                )
                DnsInterfaceRadioRow(
                    selected = normalizedMode == "SINGLE",
                    label = "Respond only on interface $ifaceDisplay",
                    description = null,
                    monospaceSuffix = ifaceDisplay,
                    onClick = { onListeningModeChange("SINGLE") }
                )
                DnsInterfaceRadioRow(
                    selected = normalizedMode == "BIND",
                    label = "Bind only to interface $ifaceDisplay",
                    description = null,
                    monospaceSuffix = ifaceDisplay,
                    onClick = { onListeningModeChange("BIND") }
                )
                DnsInterfaceRadioRow(
                    selected = normalizedMode == "ALL",
                    label = "Permit all origins",
                    description = null,
                    onClick = { onListeningModeChange("ALL") }
                )
                Text(
                    text = "These options are dangerous on devices directly connected to the Internet such as cloud instances and are only safe if your Pi-hole is properly firewalled. " +
                        "In a typical at-home setup where your Pi-hole is located within your local network (and you have not forwarded port 53 in your router!) they are safe to use.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun DnsInterfaceRadioRow(
    selected: Boolean,
    label: String,
    description: String?,
    monospaceSuffix: String? = null,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.Top
    ) {
        RadioButton(
            selected = selected,
            onClick = onClick,
            modifier = Modifier.size(32.dp)
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(start = 6.dp, top = 4.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            if (monospaceSuffix != null && label.endsWith(monospaceSuffix)) {
                val prefix = label.removeSuffix(monospaceSuffix)
                Text(
                    text = buildAnnotatedString {
                        append(prefix.trimEnd())
                        append(" ")
                        withStyle(
                            SpanStyle(
                                fontFamily = FontFamily.Monospace,
                                background = MaterialTheme.colorScheme.surfaceContainerHighest
                            )
                        ) {
                            append(" $monospaceSuffix ")
                        }
                    },
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium
                )
            } else {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium
                )
            }
            if (!description.isNullOrBlank()) {
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun DnsDomainSettingsCard(
    domainName: String,
    expandHosts: Boolean,
    onDomainNameChange: (String) -> Unit,
    onExpandHostsChange: (Boolean) -> Unit,
    onReset: () -> Unit
) {
    PiHoleSettingsCard(
        title = "DNS domain settings",
        showExpertIcon = true,
        onReset = onReset
    ) {
        Text(
            text = "Pi-hole domain name",
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold
        )
        OutlinedTextField(
            value = domainName,
            onValueChange = onDomainNameChange,
            prefix = {
                Text(
                    text = "Domain  ",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Text(
            text = "The DNS domains for your Pi-hole. This DNS domain is purely local. " +
                "FTL may answer queries from its local cache and configuration but \"never\" forwards any requests upstream \"unless\" you have configured a dns.revServer exactly for this domain. " +
                "If no domain is specified and you are using Pi-hole's DHCP server, then any hostnames with a domain part (i.e., with a period) will be disallowed.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        DnsCheckboxSettingRow(
            checked = expandHosts,
            title = "Expand hostnames",
            description = "If set, the domain is added to simple names (without a period) in /etc/hosts in the same way as for DHCP-derived names.",
            onCheckedChange = onExpandHostsChange
        )
    }
}

@Composable
private fun AdvancedDnsSettingsCard(
    domainNeeded: Boolean,
    bogusPriv: Boolean,
    dnssec: Boolean,
    onDomainNeededChange: (Boolean) -> Unit,
    onBogusPrivChange: (Boolean) -> Unit,
    onDnssecChange: (Boolean) -> Unit,
    onReset: () -> Unit
) {
    PiHoleSettingsCard(
        title = "Advanced DNS settings",
        showExpertIcon = true,
        onReset = onReset
    ) {
        DnsCheckboxSettingRow(
            checked = domainNeeded,
            title = "Never forward non-FQDN queries",
            description = "Tells Pi-hole to never forward queries for plain names, without dots or domain parts, to upstream nameservers. " +
                "If the name is not known from /etc/hosts or DHCP then a \"not found\" answer is returned.",
            onCheckedChange = onDomainNeededChange
        )
        DnsCheckboxSettingRow(
            checked = bogusPriv,
            title = "Never forward reverse lookups for private IP ranges",
            description = "All reverse lookups for private IP ranges (i.e., 192.168.0.x/24, etc.) which are not found in /etc/hosts or the DHCP leases are answered with \"no such domain\" rather than being forwarded upstream.",
            onCheckedChange = onBogusPrivChange
        )
        Text(
            text = buildAnnotatedString {
                withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) {
                    append("Important:\n")
                }
                append(
                    "Enabling these two options may increase your privacy, but may also prevent you from being able to access local hostnames if the Pi-hole is not used as DHCP server. " +
                        "Make sure you have set up conditional forwarding in this case."
                )
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        DnsCheckboxSettingRow(
            checked = dnssec,
            title = "Use DNSSEC",
            description = "Validate DNS replies and cache DNSSEC data. When forwarding DNS queries, Pi-hole requests the DNSSEC records needed to validate the replies. " +
                "Use an upstream DNS server which supports DNSSEC when activating DNSSEC.",
            onCheckedChange = onDnssecChange
        )
    }
}

@Composable
private fun DnsCheckboxSettingRow(
    checked: Boolean,
    title: String,
    description: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier.size(32.dp),
            contentAlignment = Alignment.Center
        ) {
            Checkbox(
                checked = checked,
                onCheckedChange = onCheckedChange
            )
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(start = 6.dp, top = 4.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun DhcpSettingsCard(
    dhcpActive: Boolean,
    dhcpStart: String,
    dhcpEnd: String,
    dhcpRouter: String,
    dhcpNetmask: String,
    dhcpIpv6: Boolean,
    onDhcpActiveChange: (Boolean) -> Unit,
    onDhcpStartChange: (String) -> Unit,
    onDhcpEndChange: (String) -> Unit,
    onDhcpRouterChange: (String) -> Unit,
    onDhcpNetmaskChange: (String) -> Unit,
    onDhcpIpv6Change: (Boolean) -> Unit,
    onReset: () -> Unit
) {
    PiHoleSettingsCard(
        title = "DHCP Settings",
        onReset = onReset
    ) {
        DnsCheckboxSettingRow(
            checked = dhcpActive,
            title = "DHCP server enabled",
            description = "Make sure your router's DHCP server is disabled when using the Pi-hole DHCP server!",
            onCheckedChange = onDhcpActiveChange
        )

        Text(
            text = "Range of IP addresses to hand out",
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = dhcpStart,
                onValueChange = onDhcpStartChange,
                prefix = {
                    Text(
                        text = "Start  ",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                placeholder = { Text("192.168.0.100", style = MaterialTheme.typography.bodySmall) },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = dhcpEnd,
                onValueChange = onDhcpEndChange,
                prefix = {
                    Text(
                        text = "End  ",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                placeholder = { Text("192.168.0.199", style = MaterialTheme.typography.bodySmall) },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "Router (gateway) IP address",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                OutlinedTextField(
                    value = dhcpRouter,
                    onValueChange = onDhcpRouterChange,
                    prefix = {
                        Text(
                            text = "Router  ",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    placeholder = { Text("192.168.0.1", style = MaterialTheme.typography.bodySmall) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "Netmask",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold
                )
                OutlinedTextField(
                    value = dhcpNetmask,
                    onValueChange = onDhcpNetmaskChange,
                    prefix = {
                        Text(
                            text = "Netmask  ",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    placeholder = { Text("automatic", style = MaterialTheme.typography.bodySmall) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        Text(
            text = buildAnnotatedString {
                append("Leave the netmask field empty to have Pi-hole infer it from the configured IP address of your device. If you want to specify a netmask, you can use the format ")
                withStyle(
                    SpanStyle(
                        fontFamily = FontFamily.Monospace,
                        color = PiHoleRed
                    )
                ) {
                    append("255.255.255.0")
                }
                append(".")
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        DnsCheckboxSettingRow(
            checked = dhcpIpv6,
            title = "Enable additional IPv6 support (SLAAC + RA)",
            description = "Enable this option to enable IPv6 support for the Pi-hole DHCP server. " +
                "This will allow the Pi-hole to hand out IPv6 addresses to clients and also provide IPv6 router advertisements (RA) to clients. " +
                "This option is only useful if the Pi-hole is configured with an IPv6 address.",
            onCheckedChange = onDhcpIpv6Change
        )
    }
}

@Composable
private fun AdvancedDhcpSettingsCard(
    leaseTime: String,
    rapidCommit: Boolean,
    multiDns: Boolean,
    ignoreUnknownClients: Boolean,
    onLeaseTimeChange: (String) -> Unit,
    onRapidCommitChange: (Boolean) -> Unit,
    onMultiDnsChange: (Boolean) -> Unit,
    onIgnoreUnknownClientsChange: (Boolean) -> Unit,
    onReset: () -> Unit
) {
    PiHoleSettingsCard(
        title = "Advanced DHCP Settings",
        showExpertIcon = true,
        onReset = onReset
    ) {
        Text(
            text = "DHCP lease time",
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold
        )
        OutlinedTextField(
            value = leaseTime,
            onValueChange = onLeaseTimeChange,
            prefix = {
                Text(
                    text = "Lease time  ",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            placeholder = { Text("1d", style = MaterialTheme.typography.bodySmall) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Text(
            text = buildAnnotatedString {
                append("The lease time can be in seconds, minutes (e.g., \"45m\"), hours (e.g., \"1h\"), days (like \"2d\"), or even weeks (\"1w\"). If no lease time is specified (empty), ")
                withStyle(SpanStyle(fontFamily = FontFamily.Monospace)) {
                    append("dnsmasq")
                }
                append("'s default lease time is one hour for IPv4 and one day for IPv6. You may also use \"infinite\" as string but be aware of the drawbacks: assigned addresses will only be made available again after the lease time has passed or when leases are manually deleted below.")
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        DnsCheckboxSettingRow(
            checked = rapidCommit,
            title = "Enable DHCPv4 rapid commit (fast address assignment)",
            description = "The DHCPv4 rapid commit option allows the Pi-hole DHCP server to assign an IP address to a client right away. " +
                "This can notably speed up the address assignment process and you will notice, e.g., faster WiFi joins in your network. " +
                "This option should only be enabled if the Pi-hole DHCP server is the only DHCP server in your network.",
            onCheckedChange = onRapidCommitChange
        )

        DnsCheckboxSettingRow(
            checked = multiDns,
            title = "Advertise DNS server multiple times",
            description = "Advertise DNS server multiple times to clients. Some devices will add their own proprietary DNS servers to the list of DNS servers, " +
                "which can cause issues with Pi-hole. This option will advertise the Pi-hole DNS server multiple times to clients, which should prevent this from happening.",
            onCheckedChange = onMultiDnsChange
        )

        DnsCheckboxSettingRow(
            checked = ignoreUnknownClients,
            title = "Ignore unknown DHCP clients",
            description = "If this option is set, Pi-hole ignores all clients which are not explicitly configured through dhcp.hosts. " +
                "This can be useful to prevent unauthorized clients from getting an IP address from the DHCP server. " +
                "It should be noted that this option is not a security feature, as clients can still assign themselves an IP address and use the network. " +
                "It is merely a convenience feature to prevent unknown clients from getting a valid IP configuration assigned automatically.",
            onCheckedChange = onIgnoreUnknownClientsChange
        )
        Text(
            text = buildAnnotatedString {
                withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) {
                    append("Note: ")
                }
                append("When this feature is enabled ")
                withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) {
                    append("you will need to configure new clients manually in ")
                }
                withStyle(SpanStyle(fontFamily = FontFamily.Monospace)) {
                    append("dhcp.hosts")
                }
                append(" before they can use the network.")
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ActiveDhcpLeasesCard(
    leases: List<DhcpLease>,
    dateFmt: SimpleDateFormat,
    isMutating: Boolean,
    onDeleteLease: (DhcpLease) -> Unit,
    onCopyLeaseToStatic: (DhcpLease) -> Unit
) {
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var pageSize by rememberSaveable { mutableIntStateOf(10) }
    var pageSizeMenuExpanded by remember { mutableStateOf(false) }
    var currentPage by rememberSaveable { mutableIntStateOf(0) }

    val filteredLeases = remember(leases, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) {
            leases
        } else {
            leases.filter { lease ->
                lease.ip.lowercase().contains(q) ||
                    lease.hostname.lowercase().contains(q) ||
                    lease.macAddress.lowercase().contains(q) ||
                    lease.clientId.orEmpty().lowercase().contains(q)
            }
        }
    }

    val effectivePageSize = if (pageSize <= 0) filteredLeases.size.coerceAtLeast(1) else pageSize
    val totalPages = ((filteredLeases.size + effectivePageSize - 1) / effectivePageSize).coerceAtLeast(1)
    val safePage = currentPage.coerceIn(0, totalPages - 1)
    val fromIndex = safePage * effectivePageSize
    val toIndex = (fromIndex + effectivePageSize).coerceAtMost(filteredLeases.size)
    val pageItems = if (filteredLeases.isEmpty()) emptyList() else filteredLeases.subList(fromIndex, toIndex)

    PiHoleSettingsCard(
        title = "Currently active DHCP leases"
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box {
                OutlinedButton(
                    onClick = { pageSizeMenuExpanded = true },
                    shape = RoundedCornerShape(4.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = if (pageSize <= 0) "Show: All" else "Show: $pageSize",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Icon(
                        imageVector = Icons.Default.ArrowDropDown,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                }
                DropdownMenu(
                    expanded = pageSizeMenuExpanded,
                    onDismissRequest = { pageSizeMenuExpanded = false }
                ) {
                    listOf(10, 25, 50, 100, -1).forEach { size ->
                        DropdownMenuItem(
                            text = { Text(if (size <= 0) "All" else "$size") },
                            onClick = {
                                pageSize = size
                                currentPage = 0
                                pageSizeMenuExpanded = false
                            }
                        )
                    }
                }
            }
            OutlinedTextField(
                value = searchQuery,
                onValueChange = {
                    searchQuery = it
                    currentPage = 0
                },
                placeholder = { Text("Search", style = MaterialTheme.typography.bodySmall) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
        }

        if (filteredLeases.isEmpty()) {
            Text(
                text = if (leases.isEmpty()) {
                    "No active DHCP leases."
                } else {
                    "No leases match \"$searchQuery\"."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 8.dp)
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                pageItems.forEach { lease ->
                    val expText = if (lease.expiresEpochSec <= 0L) {
                        "Never"
                    } else {
                        dateFmt.format(Date(lease.expiresEpochSec * 1000L))
                    }
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(4.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = lease.ip,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        fontFamily = FontFamily.Monospace
                                    )
                                    if (lease.hostname.isNotBlank()) {
                                        Text(
                                            text = lease.hostname,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Text(
                                    text = "MAC: ${lease.macAddress} · Exp: $expText",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (!lease.clientId.isNullOrBlank()) {
                                    Text(
                                        text = "Client ID: ${lease.clientId}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Surface(
                                color = Color(0xFFDD4B39),
                                shape = RoundedCornerShape(3.dp),
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .clickable(enabled = !isMutating) { onDeleteLease(lease) }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.DeleteOutline,
                                        contentDescription = "Delete lease",
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(3.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .clickable { onCopyLeaseToStatic(lease) }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.ContentCopy,
                                        contentDescription = "Copy to static DHCP",
                                        tint = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Showing ${fromIndex + 1} to $toIndex of ${filteredLeases.size} entries",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (totalPages > 1) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = { currentPage = (safePage - 1).coerceAtLeast(0) },
                            enabled = safePage > 0,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text("Previous", style = MaterialTheme.typography.labelSmall)
                        }
                        Text(
                            text = "${safePage + 1}/$totalPages",
                            style = MaterialTheme.typography.labelSmall
                        )
                        TextButton(
                            onClick = { currentPage = (safePage + 1).coerceAtMost(totalPages - 1) },
                            enabled = safePage < totalPages - 1,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text("Next", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }
    }
}

private data class StaticDhcpRow(
    val lineIndex: Int,
    val raw: String,
    val isAdvanced: Boolean,
    val mac: String,
    val ip: String,
    val hostname: String
)

private fun parseStaticDhcpLines(hostsText: String): List<StaticDhcpRow> {
    return hostsText.lines().mapIndexedNotNull { idx, rawLine ->
        val trimmed = rawLine.trim()
        if (trimmed.isEmpty()) return@mapIndexedNotNull null
        val parts = trimmed.split(",").map { it.trim() }
        val hasAdvancedToken = parts.size > 3 || parts.any { part ->
            part.startsWith("id:", ignoreCase = true) ||
                part.startsWith("set:", ignoreCase = true) ||
                part.startsWith("tag:", ignoreCase = true) ||
                part.equals("ignore", ignoreCase = true) ||
                part.equals("infinite", ignoreCase = true)
        }
        StaticDhcpRow(
            lineIndex = idx + 1,
            raw = trimmed,
            isAdvanced = hasAdvancedToken,
            mac = parts.getOrNull(0).orEmpty(),
            ip = parts.getOrNull(1).orEmpty(),
            hostname = parts.getOrNull(2).orEmpty()
        )
    }
}

@Composable
private fun StaticDhcpConfigurationCard(
    hostsText: String,
    onHostsTextChange: (String) -> Unit,
    onReset: () -> Unit
) {
    var newMac by rememberSaveable { mutableStateOf("") }
    var newIp by rememberSaveable { mutableStateOf("") }
    var newHostname by rememberSaveable { mutableStateOf("") }
    var showAdvancedHelp by rememberSaveable { mutableStateOf(false) }

    val parsedRows = remember(hostsText) { parseStaticDhcpLines(hostsText) }

    PiHoleSettingsCard(
        title = "Static DHCP configuration",
        showExpertIcon = true,
        onReset = onReset
    ) {
        if (parsedRows.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                parsedRows.forEachIndexed { listIndex, row ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(4.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (row.isAdvanced) {
                                Text(
                                    text = "Advanced settings present in line ${row.lineIndex}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontStyle = FontStyle.Italic,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f)
                                )
                            } else {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = row.mac,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        fontFamily = FontFamily.Monospace
                                    )
                                    Text(
                                        text = listOf(row.ip, row.hostname)
                                            .filter { it.isNotBlank() }
                                            .joinToString(" · "),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Surface(
                                color = Color(0xFFDD4B39),
                                shape = RoundedCornerShape(3.dp),
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .clickable {
                                        val remaining = parsedRows.filterIndexed { i, _ -> i != listIndex }
                                            .map { it.raw }
                                        onHostsTextChange(remaining.joinToString("\n"))
                                    }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.DeleteOutline,
                                        contentDescription = "Remove static lease",
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "Add static lease",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = newMac,
                    onValueChange = { newMac = it },
                    placeholder = { Text("MAC address", style = MaterialTheme.typography.labelSmall) },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = newIp,
                    onValueChange = { newIp = it },
                    placeholder = { Text("IP address", style = MaterialTheme.typography.labelSmall) },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = newHostname,
                    onValueChange = { newHostname = it },
                    placeholder = { Text("Hostname", style = MaterialTheme.typography.labelSmall) },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    color = Color(0xFF3C8DBC),
                    shape = RoundedCornerShape(4.dp),
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .clickable {
                            val entry = listOf(newMac.trim(), newIp.trim(), newHostname.trim())
                                .filter { it.isNotEmpty() }
                                .joinToString(",")
                            if (entry.isNotEmpty()) {
                                val current = hostsText.lines().map { it.trim() }.filter { it.isNotEmpty() }
                                onHostsTextChange((current + entry).joinToString("\n"))
                                newMac = ""
                                newIp = ""
                                newHostname = ""
                            }
                        }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Add static lease",
                            tint = Color.White
                        )
                    }
                }
            }
        }

        HorizontalDivider()

        Text(
            text = "Description:",
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            text = "Specify per host parameters for the DHCP server. This allows a machine with a particular hardware address to be always allocated the same hostname, IP address and lease time. " +
                "A hostname specified like this overrides any supplied by the DHCP client on the machine. " +
                "It is also allowable to omit the hardware address and include the hostname, in which case the IP address and lease times will apply to any machine claiming that name.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Text(
            text = "Each entry should be on a separate line, and should be of the form:",
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold
        )
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(4.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Text(
                text = "[<hwaddr>][,id:<client_id>|*][,set:<tag>][,tag:<tag>][,<ipaddr>][,<hostname>][,<lease_time>][,ignore]",
                style = MaterialTheme.typography.labelSmall,
                fontFamily = FontFamily.Monospace,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
            )
        }

        Text(
            text = "Advanced Settings:",
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold
        )
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = "• Only one entry per MAC address is allowed.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = buildAnnotatedString {
                    append("• IPv6 addresses must be enclosed in square brackets like ")
                    withStyle(SpanStyle(fontFamily = FontFamily.Monospace)) {
                        append("[2001:db8::1]")
                    }
                    append(".")
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "• Static DHCP hostnames may contain letters, digits, hyphens, dots, and underscores, but must start with a letter or digit.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        val lineCount = hostsText.lines().size.coerceAtLeast(3)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Column(
                modifier = Modifier.padding(top = 16.dp),
                horizontalAlignment = Alignment.End
            ) {
                for (i in 1..lineCount) {
                    Text(
                        text = "$i",
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            OutlinedTextField(
                value = hostsText,
                onValueChange = onHostsTextChange,
                textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                placeholder = {
                    Text(
                        "00:20:e0:3b:13:af,192.168.0.123,laptop,infinite",
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace
                    )
                },
                minLines = 3,
                maxLines = 12,
                modifier = Modifier.weight(1f)
            )
        }

        Text(
            text = "Examples:",
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold
        )
        DhcpExampleBox(
            entry = "00:20:e0:3b:13:af,192.168.0.123",
            explanation = "tells Pi-hole to give the machine with hardware address 00:20:e0:3b:13:af the address 192.168.0.123"
        )
        DhcpExampleBox(
            entry = "00:20:e0:3b:13:af,laptop",
            explanation = "tells Pi-hole to give the machine with hardware address 00:20:e0:3b:13:af the name laptop"
        )
        DhcpExampleBox(
            entry = "00:20:e0:3b:13:af,192.168.0.123,laptop,infinite",
            explanation = "tells Pi-hole to give the machine with hardware address 00:20:e0:3b:13:af the address 192.168.0.123, the name laptop, and an infinite DHCP lease"
        )
        DhcpExampleBox(
            entry = "00:20:e0:3b:13:af,[2001:db8::1]",
            explanation = "tells Pi-hole to give the machine with hardware address 00:20:e0:3b:13:af the address [2001:db8::1]"
        )

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(4.dp))
                .clickable { showAdvancedHelp = !showAdvancedHelp },
            shape = RoundedCornerShape(4.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Advanced settings help",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFF3C8DBC)
                    )
                    Icon(
                        imageVector = if (showAdvancedHelp) Icons.Default.Remove else Icons.Default.Add,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
                if (showAdvancedHelp) {
                    Text(
                        text = "Optional fields include id:<client_id> (or * to match any client ID), set:<tag> to assign a dnsmasq tag, tag:<tag> to match a tag, lease_time (e.g. 45m, 1h, 2d, infinite), and ignore to suppress DHCP replies for a host.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun DhcpExampleBox(
    entry: String,
    explanation: String
) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(4.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Text(
                text = entry,
                style = MaterialTheme.typography.labelSmall,
                fontFamily = FontFamily.Monospace,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
            )
        }
        Text(
            text = explanation,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun BasicExpertToggle(
    expertMode: Boolean,
    onToggle: () -> Unit
) {
    val trackWidth = 92.dp
    val trackHeight = 30.dp
    val trackPadding = 3.dp
    val thumbWidth = 16.dp
    val innerWidth = trackWidth - trackPadding * 2
    val labelWidth = innerWidth - thumbWidth

    val animSpecColor = tween<Color>(durationMillis = 220, easing = FastOutSlowInEasing)
    val animSpecDp = tween<Dp>(durationMillis = 220, easing = FastOutSlowInEasing)

    // Keep as State objects and read inside drawBehind / offset lambdas to skip recomposition per frame.
    val trackColorState = animateColorAsState(
        targetValue = if (expertMode) PiHoleRed else PiHoleGreen,
        animationSpec = animSpecColor,
        label = "basicExpertTrackColor"
    )
    val thumbOffsetState = animateDpAsState(
        targetValue = if (expertMode) innerWidth - thumbWidth else 0.dp,
        animationSpec = animSpecDp,
        label = "basicExpertThumbOffset"
    )
    val labelOffsetState = animateDpAsState(
        targetValue = if (expertMode) 0.dp else thumbWidth,
        animationSpec = animSpecDp,
        label = "basicExpertLabelOffset"
    )
    val thumbColor = MaterialTheme.colorScheme.surface
    val shape = RoundedCornerShape(4.dp)

    Box(
        modifier = Modifier
            .size(width = trackWidth, height = trackHeight)
            .clip(shape)
            .drawBehind {
                drawRoundRect(
                    color = trackColorState.value,
                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                )
            }
            .clickable(onClick = onToggle)
            .padding(trackPadding)
    ) {
        Box(
            modifier = Modifier
                .offset { IntOffset(x = labelOffsetState.value.toPx().roundToInt(), y = 0) }
                .size(width = labelWidth, height = trackHeight - trackPadding * 2),
            contentAlignment = Alignment.Center
        ) {
            AnimatedContent(
                targetState = expertMode,
                transitionSpec = {
                    fadeIn(tween(150, delayMillis = 60)) togetherWith fadeOut(tween(100))
                },
                label = "basicExpertLabel"
            ) { isExpert ->
                Text(
                    text = if (isExpert) "Expert" else "Basic",
                    color = Color.White,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }

        Box(
            modifier = Modifier
                .offset { IntOffset(x = thumbOffsetState.value.toPx().roundToInt(), y = 0) }
                .size(width = thumbWidth, height = trackHeight - trackPadding * 2)
                .clip(RoundedCornerShape(3.dp))
                .background(thumbColor)
        )
    }
}

@Composable
private fun SystemInformationCard(
    runtime: SystemRuntimeSummary,
    locale: Locale,
    fullDateFmt: SimpleDateFormat
) {
    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "System Information",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium
            )
            HorizontalDivider()

            val nowMs = remember(runtime) { System.currentTimeMillis() }

            SystemKeyValueRow(
                label = "Hostname:",
                value = runtime.hostname?.takeIf { it.isNotBlank() } ?: "-"
            )

            val cpuText = buildString {
                runtime.cpuPercent?.let { append("${String.format(locale, "%.1f", it)}%") }
                    ?: append("-")
                runtime.cpuCores?.let { append(" on $it cores") }
                runtime.cpuProcesses?.let { append(" running $it processes") }
                runtime.ftlCpuPercent?.let { append(" (${String.format(locale, "%.1f", it)}% used by FTL)") }
            }
            SystemKeyValueRow(label = "CPU:", value = cpuText)

            val ramText = buildString {
                runtime.memoryUsedPercent?.let { append("${String.format(locale, "%.1f", it)}%") } ?: append("-")
                runtime.memoryTotalBytes?.let { append(" of ${formatBytes(it, locale)} is used") }
                runtime.ftlMemoryPercent?.let { append(" (${String.format(locale, "%.1f", it)}% used by FTL)") }
            }
            SystemKeyValueRow(label = "RAM:", value = ramText)

            val swapText = if ((runtime.swapTotalBytes ?: 0L) <= 0L) {
                "No swap space available"
            } else {
                val pct = runtime.swapUsedPercent?.let { "${String.format(locale, "%.1f", it)}%" } ?: "-"
                "$pct of ${formatBytes(runtime.swapTotalBytes ?: 0L, locale)} is used"
            }
            SystemKeyValueRow(label = "Swap:", value = swapText)

            val kernelParts = listOfNotNull(
                runtime.kernelSysname?.takeIf { it.isNotBlank() },
                runtime.hostname?.takeIf { it.isNotBlank() },
                runtime.kernelRelease?.takeIf { it.isNotBlank() },
                runtime.kernelVersion?.takeIf { it.isNotBlank() },
                runtime.machine?.takeIf { it.isNotBlank() }
            )
            SystemKeyValueRow(
                label = "Kernel:",
                value = kernelParts.joinToString(" ").ifBlank { "-" }
            )

            val uptimeText = runtime.uptimeSeconds?.let { sec ->
                val since = fullDateFmt.format(Date(nowMs - sec * 1000L))
                "${formatUptimeLong(sec)} (running since $since)"
            } ?: "-"
            SystemKeyValueRow(label = "Uptime:", value = uptimeText)

            val ftlText = buildString {
                runtime.ftlPid?.let { append("PID $it") }
                runtime.ftlUptimeSeconds?.let { sec ->
                    val since = fullDateFmt.format(Date(nowMs - sec * 1000L))
                    if (isNotEmpty()) append(", ")
                    append("last restart was on $since")
                }
            }.ifBlank { "-" }
            SystemKeyValueRow(label = "FTL:", value = ftlText)

            HorizontalDivider(modifier = Modifier.padding(top = 4.dp))
            Text(
                text = "Primary IP addresses",
                style = MaterialTheme.typography.titleSmall,
                color = Color(0xFF3C8DBC),
                fontWeight = FontWeight.Medium
            )
            SystemAddressBadgeRow(
                label = "IPv4",
                badgeText = "${runtime.primaryIpv4 ?: "N/A"} @ ${runtime.primaryIpv4Interface ?: "N/A"}"
            )
            SystemAddressBadgeRow(
                label = "IPv6",
                badgeText = "${runtime.primaryIpv6 ?: "N/A"} @ ${runtime.primaryIpv6Interface ?: "N/A"}"
            )
        }
    }
}

@Composable
private fun DnsCacheMetricsCard(
    cache: DnsCacheMetrics,
    locale: Locale,
    nf: NumberFormat
) {
    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "DNS cache metrics",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium
            )
            HorizontalDivider()

            val activePct = if (cache.size > 0L) {
                cache.activeRecords * 100.0 / cache.size.toDouble()
            } else {
                0.0
            }
            SystemMetricTableRow("DNS cache size:", nf.format(cache.size))
            SystemMetricTableRow(
                "Active cache records:",
                "${nf.format(cache.activeRecords)} (${String.format(locale, "%.1f", activePct)}%)"
            )
            SystemMetricTableRow("Total cache insertions:", nf.format(cache.inserted))
            SystemMetricTableRow("DNS cache evictions:", nf.format(cache.evicted))
            SystemMetricTableRow("Expired DNS cache entries:", nf.format(cache.expired))
            SystemMetricTableRow("Immortal DNS cache entries:", nf.format(cache.immortal))

            val slices = remember(cache) { buildCacheDonutSlices(cache) }
            if (slices.isNotEmpty()) {
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val totalValue = slices.sumOf { it.value }.coerceAtLeast(1L).toFloat()
                    Canvas(
                        modifier = Modifier
                            .size(132.dp)
                            .padding(14.dp)
                    ) {
                        var startAngle = -90f
                        val strokePx = 28.dp.toPx()
                        slices.forEach { slice ->
                            val sweep = (slice.value.toFloat() / totalValue) * 360f
                            if (sweep > 0f) {
                                drawArc(
                                    color = slice.color,
                                    startAngle = startAngle,
                                    sweepAngle = sweep,
                                    useCenter = false,
                                    style = Stroke(width = strokePx, cap = StrokeCap.Butt)
                                )
                                startAngle += sweep
                            }
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        slices.forEach { slice ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(9.dp)
                                        .clip(RoundedCornerShape(2.dp))
                                        .background(slice.color)
                                )
                                Text(
                                    text = slice.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = nf.format(slice.value),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private data class CacheDonutSlice(
    val label: String,
    val value: Long,
    val color: Color
)

private fun buildCacheDonutSlices(cache: DnsCacheMetrics): List<CacheDonutSlice> {
    val palette = listOf(
        Color(0xFFDD4B39),
        Color(0xFF00C0EF),
        Color(0xFF00A65A),
        Color(0xFFF39C12),
        Color(0xFF3C8DBC),
        Color(0xFF9C27B0),
        Color(0xFFE91E63)
    )
    val result = mutableListOf<CacheDonutSlice>()
    cache.entries.forEachIndexed { idx, entry ->
        val baseColor = palette[idx % palette.size]
        if (entry.valid > 0L) {
            result.add(CacheDonutSlice(entry.name, entry.valid, baseColor))
        }
        if (entry.stale > 0L) {
            result.add(CacheDonutSlice("${entry.name} (stale)", entry.stale, baseColor.copy(alpha = 0.55f)))
        }
    }
    val used = result.sumOf { it.value }
    val empty = (cache.size - used).coerceAtLeast(0L)
    if (empty > 0L || result.isEmpty()) {
        result.add(CacheDonutSlice("empty", empty.coerceAtLeast(if (result.isEmpty()) 1L else 0L), Color(0xFF5A656B)))
    }
    return result
}

@Composable
private fun DhcpServerMetricsCard(
    dhcp: DhcpServerMetrics,
    nf: NumberFormat
) {
    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "DHCP server metrics",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium
            )
            HorizontalDivider()
            SystemMetricTableRow("DHCPDISCOVER:", nf.format(dhcp.discover))
            SystemMetricTableRow("DHCPOFFER:", nf.format(dhcp.offer))
            SystemMetricTableRow("DHCPREQUEST:", nf.format(dhcp.request))
            SystemMetricTableRow("DHCPACK:", nf.format(dhcp.ack))
            SystemMetricTableRow("DHCPNAK:", nf.format(dhcp.nak))
            SystemMetricTableRow("DHCPDECLINE:", nf.format(dhcp.decline))
            SystemMetricTableRow("DHCPINFORM:", nf.format(dhcp.inform))
            SystemMetricTableRow("DHCPRELEASE:", nf.format(dhcp.release))
            SystemMetricTableRow("DHCPNOANSWER:", nf.format(dhcp.noanswer))
            SystemMetricTableRow("BOOTP:", nf.format(dhcp.bootp))
            SystemMetricTableRow("PXE:", nf.format(dhcp.pxe))
            SystemMetricTableRow(
                "Allocated / pruned IPv4 leases:",
                "${nf.format(dhcp.allocated4)} / ${nf.format(dhcp.pruned4)}"
            )
            SystemMetricTableRow(
                "Allocated / pruned IPv6 leases:",
                "${nf.format(dhcp.allocated6)} / ${nf.format(dhcp.pruned6)}"
            )
        }
    }
}

@Composable
private fun DnsReplyMetricsCard(
    replies: DnsReplyMetrics,
    locale: Locale,
    nf: NumberFormat
) {
    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "DNS reply metrics",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium
            )
            HorizontalDivider()
            val denom = replies.sum.takeIf { it > 0L }
                ?: (replies.local + replies.forwarded + replies.optimized + replies.unanswered + replies.auth)
            fun fmtReply(count: Long): String {
                val pct = if (denom > 0L) count * 100.0 / denom.toDouble() else 0.0
                return "${nf.format(count)} (${String.format(locale, "%.1f", pct)}%)"
            }
            SystemMetricTableRow("Local/cache replies:", fmtReply(replies.local))
            SystemMetricTableRow("Forwarded queries:", fmtReply(replies.forwarded))
            SystemMetricTableRow("Cache optimizer replies:", fmtReply(replies.optimized))
            SystemMetricTableRow("Unanswered queries:", fmtReply(replies.unanswered))
            SystemMetricTableRow("Authoritative replies:", fmtReply(replies.auth))
        }
    }
}

@Composable
private fun SystemKeyValueRow(
    label: String,
    value: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.width(96.dp)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun SystemAddressBadgeRow(
    label: String,
    badgeText: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.width(96.dp)
        )
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerHighest,
            shape = RoundedCornerShape(4.dp)
        ) {
            Text(
                text = badgeText,
                fontFamily = FontFamily.Monospace,
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
            )
        }
    }
}

@Composable
private fun SystemMetricTableRow(
    label: String,
    value: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun SystemInfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun SwitchSettingRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp)
        )
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun AddLocalHostDialog(
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit
) {
    var ip by remember { mutableStateOf("") }
    var domain by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nuevo registro DNS local") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = ip,
                    onValueChange = { ip = it },
                    label = { Text("Dirección IP (IPv4 o IPv6)") },
                    placeholder = { Text("192.168.1.100") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = domain,
                    onValueChange = { domain = it },
                    label = { Text("Dominio") },
                    placeholder = { Text("nas.lan") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(ip, domain) },
                enabled = ip.isNotBlank() && domain.isNotBlank()
            ) { Text("Guardar") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@Composable
private fun AddCnameDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, Int?) -> Unit
) {
    var cname by remember { mutableStateOf("") }
    var target by remember { mutableStateOf("") }
    var ttlText by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nuevo registro CNAME") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = cname,
                    onValueChange = { cname = it },
                    label = { Text("Dominio alias (CNAME)") },
                    placeholder = { Text("plex.lan") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = target,
                    onValueChange = { target = it },
                    label = { Text("Dominio destino (Target)") },
                    placeholder = { Text("nas.lan") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = ttlText,
                    onValueChange = { ttlText = it.filter(Char::isDigit) },
                    label = { Text("TTL en segundos (opcional)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(cname, target, ttlText.toIntOrNull()) },
                enabled = cname.isNotBlank() && target.isNotBlank()
            ) { Text("Guardar") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@Composable
private fun EmptySystemHint(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(vertical = 8.dp)
    )
}

private fun formatUptimeLong(seconds: Long): String {
    val safe = seconds.coerceAtLeast(0L)
    val days = safe / 86400L
    val hours = (safe % 86400L) / 3600L
    val mins = (safe % 3600L) / 60L
    return when {
        days > 1L -> "$days days"
        days == 1L -> "1 day"
        hours > 0L -> "$hours hours, $mins min"
        else -> "$mins min"
    }
}

private fun formatBytes(bytes: Long, locale: Locale): String {
    if (bytes < 1024L) return "$bytes B"
    val kb = bytes / 1024.0
    if (kb < 1024.0) return String.format(locale, "%.1f KB", kb)
    val mb = kb / 1024.0
    if (mb < 1024.0) return String.format(locale, "%.1f MB", mb)
    val gb = mb / 1024.0
    return String.format(locale, "%.1f GB", gb)
}

private fun resolveFileName(context: android.content.Context, uri: Uri): String? {
    return runCatching {
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (idx >= 0 && cursor.moveToFirst()) cursor.getString(idx) else null
        }
    }.getOrNull()
}

@Preview(showBackground = true)
@Composable
private fun SystemContentPreview() {
    PiHoleDroidTheme {
        SystemContent(
            uiState = SystemUiState(
                subTab = SystemSubTab.LOCAL_DNS,
                snapshot = SystemOverviewSnapshot(
                    localHosts = listOf(
                        LocalDnsHostRecord("192.168.1.10 nas.lan", "192.168.1.10", "nas.lan"),
                        LocalDnsHostRecord("192.168.1.20 homeassistant.lan", "192.168.1.20", "homeassistant.lan")
                    ),
                    cnameRecords = listOf(
                        CnameRecord("plex.lan,nas.lan,300", "plex.lan", "nas.lan", 300)
                    ),
                    dhcpLeases = emptyList(),
                    networkDevices = emptyList(),
                    diagnosisMessages = emptyList(),
                    settings = PiHoleCoreSettings(
                        upstreams = listOf("1.1.1.1"),
                        dnssec = true,
                        queryLogging = true,
                        privacyLevel = 0,
                        dhcpActive = false,
                        dhcpStart = "",
                        dhcpEnd = "",
                        dhcpRouter = "",
                        dhcpLeaseTime = "",
                        appSudo = true
                    )
                )
            ),
            contentPadding = PaddingValues(0.dp),
            onRefresh = {},
            onAddLocalHost = { _, _ -> },
            onDeleteLocalHost = {},
            onAddCname = { _, _, _ -> },
            onDeleteCname = {},
            onDeleteDhcpLease = {},
            onDeleteNetworkDevice = {},
            onDismissDiagnosis = {},
            onRunGravity = {},
            onDismissGravityLog = {},
            onRestartDns = {},
            onFlushLogs = {},
            onFlushNetwork = {},
            onExportTeleporter = {},
            onImportTeleporter = {},
            onSaveSettings = {}
        )
    }
}

@Preview(showBackground = true, heightDp = 1100)
@Composable
private fun SystemSettingsExpertPreview() {
    PiHoleDroidTheme(darkTheme = true) {
        SettingsPane(
            section = SettingsSection.SYSTEM,
            settings = PiHoleCoreSettings(
                upstreams = listOf("1.1.1.1"),
                dnssec = true,
                queryLogging = true,
                privacyLevel = 0,
                dhcpActive = false,
                dhcpStart = "",
                dhcpEnd = "",
                dhcpRouter = "",
                dhcpLeaseTime = "",
                appSudo = true
            ),
            runtime = SystemRuntimeSummary(
                hostname = "pihole1",
                kernelSysname = "Linux",
                kernelRelease = "6.12.57+deb13-amd64",
                kernelVersion = "#1 SMP PREEMPT_DYNAMIC",
                machine = "x86_64",
                uptimeSeconds = 3 * 86400L,
                cpuCores = 2,
                cpuPercent = 2.8,
                cpuProcesses = 146,
                ftlCpuPercent = 2.8,
                memoryUsedPercent = 12.2,
                memoryTotalBytes = 1_932_735_283L,
                ftlMemoryPercent = 2.1,
                swapTotalBytes = 0L,
                ftlPid = 685,
                ftlUptimeSeconds = 3 * 86400L - 120L,
                primaryIpv4 = "192.168.0.20",
                primaryIpv4Interface = "enp5s0",
                coreVersion = "v6.6",
                ftlVersion = "v6.9",
                webVersion = "v6.6.1"
            ),
            dnsCacheMetrics = DnsCacheMetrics(
                size = 10_000L,
                inserted = 36_007L,
                evicted = 0L,
                expired = 1395L,
                immortal = 27L,
                entries = listOf(
                    DnsCacheEntryStat("A", 1400L, 120L),
                    DnsCacheEntryStat("AAAA", 540L, 40L),
                    DnsCacheEntryStat("CNAME", 320L, 15L),
                    DnsCacheEntryStat("HTTPS", 180L, 10L)
                )
            ),
            dnsReplyMetrics = DnsReplyMetrics(
                local = 58_732L,
                forwarded = 9_834L,
                optimized = 3_323L,
                unanswered = 5L,
                auth = 0L,
                sum = 71_894L
            ),
            dhcpServerMetrics = DhcpServerMetrics(),
            leases = emptyList(),
            activeInstanceBaseUrl = "https://192.168.0.20",
            bottomPadding = 0.dp,
            isMutating = false,
            onSave = {},
            onDeleteLease = {},
            onRestartDns = {},
            onFlushLogs = {},
            onFlushNetwork = {},
            initialExpertMode = true
        )
    }
}

@Preview(showBackground = true, heightDp = 920)
@Composable
private fun DnsSettingsBasicPreview() {
    PiHoleDroidTheme(darkTheme = true) {
        SettingsPane(
            section = SettingsSection.DNS,
            settings = PiHoleCoreSettings(
                upstreams = listOf("127.0.0.1#5335"),
                dnssec = false,
                queryLogging = true,
                privacyLevel = 0,
                dhcpActive = false,
                dhcpStart = "",
                dhcpEnd = "",
                dhcpRouter = "",
                dhcpLeaseTime = "",
                appSudo = true,
                listeningMode = "LOCAL",
                dnsInterface = "enp5s0",
                domainName = "lan",
                domainLocal = true,
                expandHosts = false,
                domainNeeded = false,
                bogusPriv = true
            ),
            runtime = SystemRuntimeSummary(primaryIpv4Interface = "enp5s0"),
            dnsCacheMetrics = null,
            dnsReplyMetrics = null,
            dhcpServerMetrics = null,
            leases = emptyList(),
            activeInstanceBaseUrl = "https://192.168.0.20",
            bottomPadding = 0.dp,
            isMutating = false,
            onSave = {},
            onDeleteLease = {},
            onRestartDns = {},
            onFlushLogs = {},
            onFlushNetwork = {},
            initialExpertMode = false
        )
    }
}

@Preview(showBackground = true, heightDp = 1550)
@Composable
private fun DnsSettingsExpertPreview() {
    PiHoleDroidTheme(darkTheme = true) {
        SettingsPane(
            section = SettingsSection.DNS,
            settings = PiHoleCoreSettings(
                upstreams = listOf("127.0.0.1#5335"),
                dnssec = false,
                queryLogging = true,
                privacyLevel = 0,
                dhcpActive = false,
                dhcpStart = "",
                dhcpEnd = "",
                dhcpRouter = "",
                dhcpLeaseTime = "",
                appSudo = true,
                listeningMode = "LOCAL",
                dnsInterface = "enp5s0",
                domainName = "lan",
                domainLocal = true,
                expandHosts = false,
                domainNeeded = false,
                bogusPriv = true
            ),
            runtime = SystemRuntimeSummary(primaryIpv4Interface = "enp5s0"),
            dnsCacheMetrics = null,
            dnsReplyMetrics = null,
            dhcpServerMetrics = null,
            leases = emptyList(),
            activeInstanceBaseUrl = "https://192.168.0.20",
            bottomPadding = 0.dp,
            isMutating = false,
            onSave = {},
            onDeleteLease = {},
            onRestartDns = {},
            onFlushLogs = {},
            onFlushNetwork = {},
            initialExpertMode = true
        )
    }
}

@Preview(showBackground = true, heightDp = 1150)
@Composable
private fun DhcpSettingsBasicPreview() {
    PiHoleDroidTheme(darkTheme = true) {
        SettingsPane(
            section = SettingsSection.DHCP,
            settings = PiHoleCoreSettings(
                upstreams = listOf("127.0.0.1#5335"),
                dnssec = false,
                queryLogging = true,
                privacyLevel = 0,
                dhcpActive = false,
                dhcpStart = "192.168.0.100",
                dhcpEnd = "192.168.0.199",
                dhcpRouter = "192.168.0.1",
                dhcpNetmask = "",
                dhcpLeaseTime = "1d",
                appSudo = true
            ),
            runtime = SystemRuntimeSummary(primaryIpv4Interface = "enp5s0"),
            dnsCacheMetrics = null,
            dnsReplyMetrics = null,
            dhcpServerMetrics = null,
            leases = listOf(
                DhcpLease("192.168.0.5", "tplink-salon", "3c:64:cf:09:a0:70", "01:3c:64:cf:09:a0:70", 0L),
                DhcpLease("192.168.0.6", "tplink-cocina", "3c:64:cf:09:a0:6c", "01:3c:64:cf:09:a0:6c", 0L),
                DhcpLease("192.168.0.7", "tplink-oficina", "3c:64:cf:09:cf:6c", "01:3c:64:cf:09:cf:6c", 0L)
            ),
            activeInstanceBaseUrl = "https://192.168.0.20",
            bottomPadding = 0.dp,
            isMutating = false,
            onSave = {},
            onDeleteLease = {},
            onRestartDns = {},
            onFlushLogs = {},
            onFlushNetwork = {},
            initialExpertMode = false
        )
    }
}

@Preview(showBackground = true, heightDp = 2400)
@Composable
private fun DhcpSettingsExpertPreview() {
    PiHoleDroidTheme(darkTheme = true) {
        SettingsPane(
            section = SettingsSection.DHCP,
            settings = PiHoleCoreSettings(
                upstreams = listOf("127.0.0.1#5335"),
                dnssec = false,
                queryLogging = true,
                privacyLevel = 0,
                dhcpActive = false,
                dhcpStart = "192.168.0.100",
                dhcpEnd = "192.168.0.199",
                dhcpRouter = "192.168.0.1",
                dhcpNetmask = "",
                dhcpLeaseTime = "1d",
                dhcpHosts = listOf(
                    "3c:64:cf:09:a0:70,192.168.0.5,tplink-salon,infinite",
                    "3c:64:cf:09:a0:6c,192.168.0.6,tplink-cocina,infinite",
                    "3c:64:cf:09:cf:6c,192.168.0.7,tplink-oficina,infinite"
                ),
                appSudo = true
            ),
            runtime = SystemRuntimeSummary(primaryIpv4Interface = "enp5s0"),
            dnsCacheMetrics = null,
            dnsReplyMetrics = null,
            dhcpServerMetrics = null,
            leases = listOf(
                DhcpLease("192.168.0.5", "tplink-salon", "3c:64:cf:09:a0:70", "01:3c:64:cf:09:a0:70", 0L),
                DhcpLease("192.168.0.6", "tplink-cocina", "3c:64:cf:09:a0:6c", "01:3c:64:cf:09:a0:6c", 0L),
                DhcpLease("192.168.0.7", "tplink-oficina", "3c:64:cf:09:cf:6c", "01:3c:64:cf:09:cf:6c", 0L)
            ),
            activeInstanceBaseUrl = "https://192.168.0.20",
            bottomPadding = 0.dp,
            isMutating = false,
            onSave = {},
            onDeleteLease = {},
            onRestartDns = {},
            onFlushLogs = {},
            onFlushNetwork = {},
            initialExpertMode = true
        )
    }
}

