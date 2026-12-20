package com.gatobolso.piholedroid.ui.system

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gatobolso.piholedroid.domain.model.CnameRecord
import com.gatobolso.piholedroid.domain.model.DhcpLease
import com.gatobolso.piholedroid.domain.model.DiagnosisMessage
import com.gatobolso.piholedroid.domain.model.LocalDnsHostRecord
import com.gatobolso.piholedroid.domain.model.NetworkDevice
import com.gatobolso.piholedroid.domain.model.PiHoleCoreSettings
import com.gatobolso.piholedroid.domain.model.SystemOverviewSnapshot
import com.gatobolso.piholedroid.ui.theme.PiHoleAmber
import com.gatobolso.piholedroid.ui.theme.PiHoleDroidTheme
import com.gatobolso.piholedroid.ui.theme.PiHoleGreen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date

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
        onSelectSubTab = viewModel::selectSubTab,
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
        onInspectClientQueries = onInspectClientQueries
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SystemContent(
    uiState: SystemUiState,
    contentPadding: PaddingValues,
    onSelectSubTab: (SystemSubTab) -> Unit,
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
        PrimaryTabRow(selectedTabIndex = uiState.subTab.ordinal) {
            SystemSubTab.entries.forEach { tab ->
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
                PullToRefreshBox(
                    isRefreshing = uiState.isRefreshing,
                    onRefresh = onRefresh,
                    modifier = Modifier
                        .fillMaxSize()
                        .consumeWindowInsets(PaddingValues(bottom = bottomPadding))
                ) {
                    when (uiState.subTab) {
                        SystemSubTab.LOCAL_DNS -> LocalDnsPane(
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

                        SystemSubTab.NETWORK_DHCP -> NetworkDhcpPane(
                            snapshot = snapshot,
                            bottomPadding = bottomPadding,
                            isMutating = uiState.isMutating,
                            onDeleteLease = { lease ->
                                confirmAction = "¿Liberar concesión DHCP de ${lease.ip}?" to {
                                    onDeleteDhcpLease(lease)
                                }
                            },
                            onDeleteDevice = { device ->
                                confirmAction = "¿Eliminar dispositivo ${device.primaryDisplay} de la tabla de red?" to {
                                    onDeleteNetworkDevice(device)
                                }
                            },
                            onInspectClientQueries = onInspectClientQueries
                        )

                        SystemSubTab.TOOLS -> ToolsPane(
                            messages = snapshot.diagnosisMessages,
                            bottomPadding = bottomPadding,
                            isMutating = uiState.isMutating,
                            isRunningGravity = uiState.isRunningGravity,
                            onDismissDiagnosis = onDismissDiagnosis,
                            onRunGravity = onRunGravity,
                            onRestartDns = {
                                confirmAction = "¿Reiniciar el resolvedor DNS de Pi-hole (pihole-FTL)?" to onRestartDns
                            },
                            onFlushLogs = {
                                confirmAction = "¿Vaciar los logs DNS y las últimas 24h de caché en memoria?" to onFlushLogs
                            },
                            onFlushNetwork = {
                                confirmAction = "¿Vaciar la tabla de dispositivos de red / ARP?" to onFlushNetwork
                            },
                            onExportTeleporter = onExportTeleporter,
                            onImportTeleporter = onImportTeleporter
                        )

                        SystemSubTab.SETTINGS -> SettingsPane(
                            settings = snapshot.settings,
                            bottomPadding = bottomPadding,
                            isMutating = uiState.isMutating,
                            onSave = onSaveSettings
                        )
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
    bottomPadding: androidx.compose.ui.unit.Dp,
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
private fun NetworkDhcpPane(
    snapshot: SystemOverviewSnapshot,
    bottomPadding: androidx.compose.ui.unit.Dp,
    isMutating: Boolean,
    onDeleteLease: (DhcpLease) -> Unit,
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

        item {
            HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
            ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val active = snapshot.settings.dhcpActive
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Servidor DHCP de Pi-hole",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Surface(
                            color = (if (active) PiHoleGreen else MaterialTheme.colorScheme.surfaceContainerHighest)
                                .copy(alpha = if (active) 0.16f else 1f),
                            shape = MaterialTheme.shapes.extraSmall
                        ) {
                            Text(
                                text = if (active) "Activo" else "Inactivo",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (active) PiHoleGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                    if (snapshot.settings.dhcpStart.isNotBlank() && snapshot.settings.dhcpEnd.isNotBlank()) {
                        Text(
                            text = "Rango: ${snapshot.settings.dhcpStart} - ${snapshot.settings.dhcpEnd} (Router: ${snapshot.settings.dhcpRouter.ifBlank { "-" }})",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        item {
            Text(
                text = "Concesiones DHCP activas (${snapshot.dhcpLeases.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
        }

        if (snapshot.dhcpLeases.isEmpty()) {
            item { EmptySystemHint("No hay concesiones DHCP activas.") }
        } else {
            items(items = snapshot.dhcpLeases, key = { "lease_${it.ip}_${it.macAddress}" }) { lease ->
                ElevatedCard(modifier = Modifier.fillMaxWidth()) {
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
                                text = lease.hostname.ifBlank { lease.ip },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            val expText = if (lease.expiresEpochSec <= 0L) {
                                "Sin expiración"
                            } else {
                                "Expira: ${dateFmt.format(Date(lease.expiresEpochSec * 1000L))}"
                            }
                            Text(
                                text = "${lease.ip} · ${lease.macAddress} · $expText",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { onDeleteLease(lease) }, enabled = !isMutating) {
                            Icon(
                                Icons.Default.DeleteOutline,
                                contentDescription = "Liberar concesión",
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
private fun ToolsPane(
    messages: List<DiagnosisMessage>,
    bottomPadding: androidx.compose.ui.unit.Dp,
    isMutating: Boolean,
    isRunningGravity: Boolean,
    onDismissDiagnosis: (DiagnosisMessage) -> Unit,
    onRunGravity: () -> Unit,
    onRestartDns: () -> Unit,
    onFlushLogs: () -> Unit,
    onFlushNetwork: () -> Unit,
    onExportTeleporter: () -> Unit,
    onImportTeleporter: () -> Unit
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
                        text = "Acciones de Pi-hole",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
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
                            Text("Actualizar Gravity (listas de bloqueo)")
                        }
                    }

                    OutlinedButton(
                        onClick = onRestartDns,
                        enabled = !isMutating && !isRunningGravity,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Reiniciar resolvedor DNS (FTL)")
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onFlushLogs,
                            enabled = !isMutating,
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.CleaningServices, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Vaciar logs", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        OutlinedButton(
                            onClick = onFlushNetwork,
                            enabled = !isMutating,
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.CleaningServices, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Vaciar red", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }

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
                        text = "Exporta o restaura listas, grupos, clientes, DNS local y configuración de Pi-hole (.zip).",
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

        item {
            Text(
                text = "Diagnósticos de Pi-hole (${messages.size})",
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SettingsPane(
    settings: PiHoleCoreSettings,
    bottomPadding: androidx.compose.ui.unit.Dp,
    isMutating: Boolean,
    onSave: (PiHoleCoreSettings) -> Unit
) {
    var upstreamsText by remember(settings) {
        mutableStateOf(settings.upstreams.joinToString("\n"))
    }
    var dnssec by remember(settings) { mutableStateOf(settings.dnssec) }
    var queryLogging by remember(settings) { mutableStateOf(settings.queryLogging) }
    var privacyLevel by remember(settings) { mutableIntStateOf(settings.privacyLevel) }
    var dhcpActive by remember(settings) { mutableStateOf(settings.dhcpActive) }
    var dhcpStart by remember(settings) { mutableStateOf(settings.dhcpStart) }
    var dhcpEnd by remember(settings) { mutableStateOf(settings.dhcpEnd) }
    var dhcpRouter by remember(settings) { mutableStateOf(settings.dhcpRouter) }
    var dhcpLeaseTime by remember(settings) { mutableStateOf(settings.dhcpLeaseTime) }
    var appSudo by remember(settings) { mutableStateOf(settings.appSudo) }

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
                        text = "Configuración DNS",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    OutlinedTextField(
                        value = upstreamsText,
                        onValueChange = { upstreamsText = it },
                        label = { Text("Servidores Upstream (uno por línea)") },
                        placeholder = { Text("1.1.1.1\n9.9.9.9") },
                        minLines = 2,
                        maxLines = 5,
                        modifier = Modifier.fillMaxWidth()
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val quickUpstreams = listOf(
                            "Cloudflare" to listOf("1.1.1.1", "1.0.0.1"),
                            "Google" to listOf("8.8.8.8", "8.8.4.4"),
                            "Quad9" to listOf("9.9.9.9", "149.112.112.112")
                        )
                        quickUpstreams.forEach { preset ->
                            FilterChip(
                                selected = false,
                                onClick = { upstreamsText = preset.second.joinToString("\n") },
                                label = { Text(preset.first) }
                            )
                        }
                    }
                    SwitchSettingRow(
                        title = "Validación DNSSEC",
                        checked = dnssec,
                        onCheckedChange = { dnssec = it }
                    )
                    SwitchSettingRow(
                        title = "Registro de consultas (Query logging)",
                        checked = queryLogging,
                        onCheckedChange = { queryLogging = it }
                    )
                }
            }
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
                        text = "Privacidad y API",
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
                    SwitchSettingRow(
                        title = "Permitir cambios con App Password (app_sudo)",
                        checked = appSudo,
                        onCheckedChange = { appSudo = it }
                    )
                }
            }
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
                        text = "Servidor DHCP",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    SwitchSettingRow(
                        title = "Activar servidor DHCP",
                        checked = dhcpActive,
                        onCheckedChange = { dhcpActive = it }
                    )
                    OutlinedTextField(
                        value = dhcpStart,
                        onValueChange = { dhcpStart = it },
                        label = { Text("IP inicial (start)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = dhcpEnd,
                        onValueChange = { dhcpEnd = it },
                        label = { Text("IP final (end)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = dhcpRouter,
                        onValueChange = { dhcpRouter = it },
                        label = { Text("Puerta de enlace (router)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = dhcpLeaseTime,
                        onValueChange = { dhcpLeaseTime = it },
                        label = { Text("Duración concesión (ej. 24h)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        item {
            Button(
                onClick = {
                    val parsedUpstreams = upstreamsText
                        .lines()
                        .map { it.trim() }
                        .filter { it.isNotEmpty() }
                    onSave(
                        PiHoleCoreSettings(
                            upstreams = parsedUpstreams,
                            dnssec = dnssec,
                            queryLogging = queryLogging,
                            privacyLevel = privacyLevel,
                            dhcpActive = dhcpActive,
                            dhcpStart = dhcpStart.trim(),
                            dhcpEnd = dhcpEnd.trim(),
                            dhcpRouter = dhcpRouter.trim(),
                            dhcpLeaseTime = dhcpLeaseTime.trim(),
                            appSudo = appSudo
                        )
                    )
                },
                enabled = !isMutating,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Guardar configuración en Pi-hole")
            }
        }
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
            onSelectSubTab = {},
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
