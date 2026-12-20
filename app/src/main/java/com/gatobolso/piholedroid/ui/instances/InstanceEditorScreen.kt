package com.gatobolso.piholedroid.ui.instances

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gatobolso.piholedroid.domain.model.BlockingStatus
import com.gatobolso.piholedroid.domain.model.InstanceConnectionStatus
import com.gatobolso.piholedroid.ui.theme.PiHoleDroidTheme

@Composable
fun InstanceEditorRoute(
    viewModel: InstanceEditorViewModel,
    onNavigateBack: () -> Unit,
    onSaved: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    InstanceEditorScreen(
        uiState = uiState,
        onNavigateBack = onNavigateBack,
        onNameChange = viewModel::onNameChange,
        onUrlChange = viewModel::onUrlChange,
        onPasswordChange = viewModel::onPasswordChange,
        onAllowSelfSignedChange = viewModel::onAllowSelfSignedChange,
        onTestConnection = { viewModel.testConnection() },
        onTestWithTotp = { code -> viewModel.testConnection(code) },
        onDismissTotp = viewModel::dismissTotpDialog,
        onSave = { viewModel.save(onSaved) }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InstanceEditorScreen(
    uiState: InstanceEditorUiState,
    onNavigateBack: () -> Unit,
    onNameChange: (String) -> Unit,
    onUrlChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onAllowSelfSignedChange: (Boolean) -> Unit,
    onTestConnection: () -> Unit,
    onTestWithTotp: (Int) -> Unit,
    onDismissTotp: () -> Unit,
    onSave: () -> Unit
) {
    var passwordVisible by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(if (uiState.isEditMode) "Editar instancia" else "Añadir instancia Pi-hole")
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Volver"
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            OutlinedTextField(
                value = uiState.name,
                onValueChange = onNameChange,
                label = { Text("Nombre (opcional)") },
                placeholder = { Text("Ej. Pi-hole Casa") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                modifier = Modifier.fillMaxWidth()
            )

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                OutlinedTextField(
                    value = uiState.baseUrl,
                    onValueChange = onUrlChange,
                    label = { Text("URL del servidor Pi-hole *") },
                    placeholder = { Text("http://192.168.1.50 o https://pi.hole:8443") },
                    isError = uiState.urlError != null,
                    supportingText = {
                        when {
                            uiState.urlError != null -> Text(uiState.urlError)
                            uiState.normalizedUrlPreview != null ->
                                Text("Se conectará a: ${uiState.normalizedUrlPreview}/api")
                            else -> Text("Acepta IP, hostname o dominio con puerto opcional")
                        }
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Uri,
                        imeAction = ImeAction.Next
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            OutlinedTextField(
                value = uiState.password,
                onValueChange = onPasswordChange,
                label = { Text("Contraseña o App Password") },
                placeholder = { Text("Déjalo vacío si tu Pi-hole no tiene contraseña") },
                visualTransformation = if (passwordVisible) {
                    VisualTransformation.None
                } else {
                    PasswordVisualTransformation()
                },
                trailingIcon = {
                    IconButton(onClick = { passwordVisible = !passwordVisible }) {
                        Icon(
                            imageVector = if (passwordVisible) {
                                Icons.Default.VisibilityOff
                            } else {
                                Icons.Default.Visibility
                            },
                            contentDescription = if (passwordVisible) "Ocultar" else "Mostrar"
                        )
                    }
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Password,
                    imeAction = ImeAction.Done
                ),
                modifier = Modifier.fillMaxWidth()
            )

            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Consejo Pi-hole v6: si tienes 2FA activado, genera un App Password en la web (Settings > Web interface / API > App passwords) para mantener la sesión sin introducir códigos TOTP.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }

            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 12.dp)
                    ) {
                        Text(
                            text = "Permitir certificados autofirmados",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = "Útil para Pi-hole v6 con HTTPS en red local sin certificado público",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = uiState.allowSelfSignedCerts,
                        onCheckedChange = onAllowSelfSignedChange
                    )
                }
            }

            uiState.testResult?.let { result ->
                ConnectionTestResultCard(result)
            }

            uiState.saveError?.let { error ->
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = error,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onTestConnection,
                    enabled = !uiState.isTesting && !uiState.isSaving && uiState.baseUrl.isNotBlank(),
                    modifier = Modifier.weight(1f)
                ) {
                    if (uiState.isTesting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text("Probar conexión")
                }

                Button(
                    onClick = onSave,
                    enabled = !uiState.isSaving && uiState.baseUrl.isNotBlank(),
                    modifier = Modifier.weight(1f)
                ) {
                    if (uiState.isSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text("Guardar")
                }
            }
        }
    }

    if (uiState.showTotpDialog) {
        var totpInput by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = onDismissTotp,
            title = { Text("Verificación 2FA (TOTP)") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Introduce el código de 6 dígitos para probar la conexión con esta contraseña.",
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
                Button(
                    onClick = {
                        totpInput.toIntOrNull()?.let(onTestWithTotp)
                    },
                    enabled = totpInput.length == 6
                ) {
                    Text("Probar")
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
private fun ConnectionTestResultCard(status: InstanceConnectionStatus) {
    when (status) {
        InstanceConnectionStatus.Checking -> {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    Text("Autenticando y consultando /api/info/version...")
                }
            }
        }

        is InstanceConnectionStatus.Online -> {
            Surface(
                color = MaterialTheme.colorScheme.tertiaryContainer,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Conexión exitosa con Pi-hole v6",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                        val blockingText = when (status.blocking.status) {
                            BlockingStatus.ENABLED -> "Bloqueo DNS activo"
                            BlockingStatus.DISABLED -> "Bloqueo DNS pausado"
                            BlockingStatus.UNKNOWN -> "Estado de bloqueo desconocido"
                        }
                        Text(
                            text = "Core ${status.version.coreLocal ?: "-"} · Web ${status.version.webLocal ?: "-"} · FTL ${status.version.ftlLocal ?: "-"}\n$blockingText",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    }
                }
            }
        }

        is InstanceConnectionStatus.TotpRequired,
        is InstanceConnectionStatus.AuthError,
        is InstanceConnectionStatus.SslError,
        is InstanceConnectionStatus.NetworkError -> {
            val msg = when (status) {
                is InstanceConnectionStatus.TotpRequired -> status.message
                is InstanceConnectionStatus.AuthError -> status.message
                is InstanceConnectionStatus.SslError -> status.message
                is InstanceConnectionStatus.NetworkError -> status.message
            }
            Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Default.ErrorOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onErrorContainer
                    )
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
            }
        }

        InstanceConnectionStatus.Unknown -> Unit
    }
}

@Preview(showBackground = true)
@Composable
private fun InstanceEditorPreview() {
    PiHoleDroidTheme {
        InstanceEditorScreen(
            uiState = InstanceEditorUiState(
                name = "Pi-hole Casa",
                baseUrl = "http://192.168.1.50",
                normalizedUrlPreview = "http://192.168.1.50"
            ),
            onNavigateBack = {},
            onNameChange = {},
            onUrlChange = {},
            onPasswordChange = {},
            onAllowSelfSignedChange = {},
            onTestConnection = {},
            onTestWithTotp = {},
            onDismissTotp = {},
            onSave = {}
        )
    }
}
