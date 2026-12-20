package com.gatobolso.piholedroid.ui.instances

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PauseCircle
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gatobolso.piholedroid.R
import com.gatobolso.piholedroid.domain.model.BlockingState
import com.gatobolso.piholedroid.domain.model.BlockingStatus
import com.gatobolso.piholedroid.domain.model.InstanceConnectionStatus
import com.gatobolso.piholedroid.domain.model.PiHoleInstance
import com.gatobolso.piholedroid.domain.model.PiHoleVersionSummary
import com.gatobolso.piholedroid.domain.model.QuickStatsSummary
import com.gatobolso.piholedroid.ui.theme.PiHoleAmber
import com.gatobolso.piholedroid.ui.theme.PiHoleDroidTheme
import com.gatobolso.piholedroid.ui.theme.PiHoleGreen
import java.text.NumberFormat

@Composable
fun InstancesRoute(
    viewModel: InstancesViewModel,
    canNavigateBack: Boolean,
    onNavigateBack: () -> Unit,
    onAddInstance: () -> Unit,
    onEditInstance: (String) -> Unit,
    onInstanceActivated: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    InstancesScreen(
        uiState = uiState,
        canNavigateBack = canNavigateBack,
        onNavigateBack = onNavigateBack,
        onAddInstance = onAddInstance,
        onEditInstance = onEditInstance,
        onRefreshAll = viewModel::refreshAll,
        onRefreshInstance = { viewModel.refreshInstance(it) },
        onSelectActive = { instanceId ->
            viewModel.selectActiveInstance(instanceId, onInstanceActivated)
        },
        onLogoutSession = viewModel::logoutSession,
        onDeleteInstance = viewModel::deleteInstance,
        onDismissTotp = viewModel::dismissTotpPrompt,
        onSubmitTotp = viewModel::submitTotp,
        onClearMessage = viewModel::clearMessage
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InstancesScreen(
    uiState: InstancesUiState,
    canNavigateBack: Boolean,
    onNavigateBack: () -> Unit,
    onAddInstance: () -> Unit,
    onEditInstance: (String) -> Unit,
    onRefreshAll: () -> Unit,
    onRefreshInstance: (String) -> Unit,
    onSelectActive: (String) -> Unit,
    onLogoutSession: (String) -> Unit,
    onDeleteInstance: (String) -> Unit,
    onDismissTotp: () -> Unit,
    onSubmitTotp: (String, String) -> Unit,
    onClearMessage: () -> Unit
) {
    val snackbarHostState = remember { SnackbarHostState() }
    var deleteCandidate by remember { mutableStateOf<PiHoleInstance?>(null) }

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
                title = { Text("Instancias Pi-hole") },
                navigationIcon = {
                    if (canNavigateBack) {
                        IconButton(onClick = onNavigateBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Volver"
                            )
                        }
                    }
                },
                actions = {
                    if (uiState.instances.isNotEmpty()) {
                        IconButton(
                            onClick = onRefreshAll,
                            enabled = !uiState.isRefreshingAll
                        ) {
                            if (uiState.isRefreshingAll) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = "Comprobar todas"
                                )
                            }
                        }
                    }
                }
            )
        },
        floatingActionButton = {
            if (uiState.instances.isNotEmpty()) {
                FloatingActionButton(onClick = onAddInstance) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Añadir instancia Pi-hole"
                    )
                }
            }
        }
    ) { innerPadding ->
        if (uiState.instances.isEmpty()) {
            EmptyInstancesState(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .consumeWindowInsets(innerPadding),
                onAddInstance = onAddInstance
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .consumeWindowInsets(innerPadding),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = innerPadding.calculateTopPadding() + 8.dp,
                    bottom = innerPadding.calculateBottomPadding() + 88.dp
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(
                    items = uiState.instances,
                    key = { it.id }
                ) { instance ->
                    val status = uiState.statuses[instance.id] ?: InstanceConnectionStatus.Unknown
                    val isActive = instance.id == uiState.activeInstanceId
                    InstanceCard(
                        instance = instance,
                        isActive = isActive,
                        status = status,
                        onSelectActive = { onSelectActive(instance.id) },
                        onRefresh = { onRefreshInstance(instance.id) },
                        onEdit = { onEditInstance(instance.id) },
                        onLogout = { onLogoutSession(instance.id) },
                        onRequestDelete = { deleteCandidate = instance }
                    )
                }
            }
        }
    }

    deleteCandidate?.let { candidate ->
        AlertDialog(
            onDismissRequest = { deleteCandidate = null },
            title = { Text("Eliminar instancia") },
            text = {
                Text("¿Seguro que quieres eliminar \"${candidate.name}\"? Si hay una sesión API activa, se cerrará automáticamente.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteInstance(candidate.id)
                        deleteCandidate = null
                    }
                ) {
                    Text("Eliminar", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteCandidate = null }) {
                    Text("Cancelar")
                }
            }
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
                        "Introduce el código de 6 dígitos de tu app autenticadora para iniciar sesión en esta instancia.",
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
private fun EmptyInstancesState(
    modifier: Modifier = Modifier,
    onAddInstance: () -> Unit
) {
    Column(
        modifier = modifier.padding(horizontal = 32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            shadowElevation = 2.dp,
            modifier = Modifier.size(92.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Image(
                    painter = painterResource(R.drawable.ic_pihole_logo),
                    contentDescription = null,
                    modifier = Modifier.size(56.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(24.dp))
        Text(
            text = "Conecta tus instancias Pi-hole",
            style = MaterialTheme.typography.headlineSmall,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Añade uno o varios servidores Pi-hole v6 en tu red local o VPN para supervisar métricas, consultas DNS, listas y configuración desde tu móvil.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(24.dp))
        Button(
            onClick = onAddInstance,
            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 14.dp)
        ) {
            Icon(Icons.Default.Add, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Añadir primer Pi-hole")
        }
    }
}

@Composable
private fun InstanceCard(
    instance: PiHoleInstance,
    isActive: Boolean,
    status: InstanceConnectionStatus,
    onSelectActive: () -> Unit,
    onRefresh: () -> Unit,
    onEdit: () -> Unit,
    onLogout: () -> Unit,
    onRequestDelete: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }

    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        colors = if (isActive) {
            CardDefaults.elevatedCardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
            )
        } else {
            CardDefaults.elevatedCardColors()
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = instance.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (isActive) {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = MaterialTheme.shapes.small
                            ) {
                                Text(
                                    text = "Activa",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (instance.usesHttps) {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = "HTTPS",
                                modifier = Modifier.size(14.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = instance.baseUrl,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Box {
                    IconButton(onClick = { menuExpanded = true }) {
                        Icon(Icons.Default.MoreVert, contentDescription = "Opciones")
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Editar") },
                            leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                onEdit()
                            }
                        )
                        if (!instance.activeSid.isNullOrBlank()) {
                            DropdownMenuItem(
                                text = { Text("Cerrar sesión API") },
                                leadingIcon = { Icon(Icons.Default.Security, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    onLogout()
                                }
                            )
                        }
                        DropdownMenuItem(
                            text = { Text("Eliminar", color = MaterialTheme.colorScheme.error) },
                            leadingIcon = {
                                Icon(
                                    Icons.Default.Delete,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                onRequestDelete()
                            }
                        )
                    }
                }
            }

            StatusSection(instance = instance, status = status)

            HorizontalDivider()

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onRefresh,
                    enabled = status !is InstanceConnectionStatus.Checking,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Probar")
                }

                Button(
                    onClick = onSelectActive,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(if (isActive) "Abrir panel" else "Activar")
                }
            }
        }
    }
}

@Composable
private fun StatusSection(
    instance: PiHoleInstance,
    status: InstanceConnectionStatus
) {
    when (status) {
        InstanceConnectionStatus.Unknown -> {
            val cached = instance.lastKnownVersion
            val label = if (cached != null) {
                "Última versión: Core ${cached.coreLocal ?: "-"} · FTL ${cached.ftlLocal ?: "-"}"
            } else {
                "Sin verificar todavía"
            }
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        InstanceConnectionStatus.Checking -> {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    strokeWidth = 2.dp
                )
                Text(
                    text = "Conectando con Pi-hole v6...",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        is InstanceConnectionStatus.Online -> {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val isBlocked = status.blocking.status == BlockingStatus.ENABLED
                    val statusColor = if (isBlocked) PiHoleGreen else PiHoleAmber
                    AssistChip(
                        onClick = {},
                        enabled = false,
                        label = {
                            Text(
                                when (status.blocking.status) {
                                    BlockingStatus.ENABLED -> "Bloqueo activo"
                                    BlockingStatus.DISABLED -> "Bloqueo pausado"
                                    BlockingStatus.UNKNOWN -> "Estado desconocido"
                                }
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = if (isBlocked) Icons.Default.CheckCircle else Icons.Default.PauseCircle,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = statusColor
                            )
                        },
                        colors = AssistChipDefaults.assistChipColors(
                            disabledLabelColor = MaterialTheme.colorScheme.onSurface,
                            disabledLeadingIconContentColor = statusColor
                        )
                    )

                    Text(
                        text = "FTL ${status.version.ftlLocal ?: "-"} · Core ${status.version.coreLocal ?: "-"}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                status.stats?.let { stats ->
                    val platformLocale = LocalLocale.current.platformLocale
                    val nf = remember(platformLocale) { NumberFormat.getIntegerInstance(platformLocale) }
                    Text(
                        text = "${nf.format(stats.blockedQueries)} bloqueadas (${
                            String.format(platformLocale, "%.1f", stats.percentBlocked)
                        }%) · ${nf.format(stats.domainsBeingBlocked)} dominios en lista",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        is InstanceConnectionStatus.TotpRequired -> {
            ErrorInlineBanner(message = status.message, isWarning = true)
        }

        is InstanceConnectionStatus.AuthError -> {
            ErrorInlineBanner(message = status.message, isWarning = false)
        }

        is InstanceConnectionStatus.SslError -> {
            ErrorInlineBanner(message = status.message, isWarning = false)
        }

        is InstanceConnectionStatus.NetworkError -> {
            ErrorInlineBanner(message = status.message, isWarning = false)
        }
    }
}

@Composable
private fun ErrorInlineBanner(
    message: String,
    isWarning: Boolean
) {
    val containerColor = if (isWarning) {
        MaterialTheme.colorScheme.tertiaryContainer
    } else {
        MaterialTheme.colorScheme.errorContainer
    }
    val contentColor = if (isWarning) {
        MaterialTheme.colorScheme.onTertiaryContainer
    } else {
        MaterialTheme.colorScheme.onErrorContainer
    }

    Surface(
        color = containerColor,
        shape = MaterialTheme.shapes.small,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Default.ErrorOutline,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = contentColor
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun InstancesScreenPreview() {
    PiHoleDroidTheme {
        InstancesScreen(
            uiState = InstancesUiState(
                instances = listOf(
                    PiHoleInstance(
                        id = "1",
                        name = "Casa · Raspberry Pi 5",
                        baseUrl = "http://192.168.1.50",
                        password = "secret",
                        activeSid = "sid123"
                    ),
                    PiHoleInstance(
                        id = "2",
                        name = "VPS WireGuard",
                        baseUrl = "https://dns.casa.local:8443",
                        password = "",
                        allowSelfSignedCerts = true
                    )
                ),
                activeInstanceId = "1",
                statuses = mapOf(
                    "1" to InstanceConnectionStatus.Online(
                        version = PiHoleVersionSummary(coreLocal = "v6.4", ftlLocal = "v6.7"),
                        blocking = BlockingState(BlockingStatus.ENABLED),
                        stats = QuickStatsSummary(
                            totalQueries = 12840,
                            blockedQueries = 2150,
                            percentBlocked = 16.7,
                            domainsBeingBlocked = 142310,
                            activeClients = 18
                        ),
                        requiresPassword = true,
                        sessionValiditySeconds = 1800
                    ),
                    "2" to InstanceConnectionStatus.NetworkError("Tiempo de espera agotado")
                )
            ),
            canNavigateBack = true,
            onNavigateBack = {},
            onAddInstance = {},
            onEditInstance = {},
            onRefreshAll = {},
            onRefreshInstance = {},
            onSelectActive = {},
            onLogoutSession = {},
            onDeleteInstance = {},
            onDismissTotp = {},
            onSubmitTotp = { _, _ -> },
            onClearMessage = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun EmptyInstancesPreview() {
    PiHoleDroidTheme {
        InstancesScreen(
            uiState = InstancesUiState(),
            canNavigateBack = false,
            onNavigateBack = {},
            onAddInstance = {},
            onEditInstance = {},
            onRefreshAll = {},
            onRefreshInstance = {},
            onSelectActive = {},
            onLogoutSession = {},
            onDeleteInstance = {},
            onDismissTotp = {},
            onSubmitTotp = { _, _ -> },
            onClearMessage = {}
        )
    }
}
