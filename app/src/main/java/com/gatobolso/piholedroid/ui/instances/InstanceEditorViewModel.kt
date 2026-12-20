package com.gatobolso.piholedroid.ui.instances

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.gatobolso.piholedroid.core.network.UrlNormalizer
import com.gatobolso.piholedroid.domain.model.ConnectionDraft
import com.gatobolso.piholedroid.domain.model.InstanceConnectionStatus
import com.gatobolso.piholedroid.domain.repository.InstancesRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class InstanceEditorUiState(
    val instanceId: String? = null,
    val isEditMode: Boolean = false,
    val name: String = "",
    val baseUrl: String = "",
    val normalizedUrlPreview: String? = null,
    val urlError: String? = null,
    val password: String = "",
    val allowSelfSignedCerts: Boolean = false,
    val isTesting: Boolean = false,
    val isSaving: Boolean = false,
    val testResult: InstanceConnectionStatus? = null,
    val showTotpDialog: Boolean = false,
    val saveError: String? = null
)

class InstanceEditorViewModel(
    private val repository: InstancesRepository,
    private val editingInstanceId: String?
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        InstanceEditorUiState(
            instanceId = editingInstanceId,
            isEditMode = editingInstanceId != null
        )
    )
    val uiState: StateFlow<InstanceEditorUiState> = _uiState.asStateFlow()

    init {
        if (editingInstanceId != null) {
            viewModelScope.launch {
                val existing = repository.instances.first()
                    .firstOrNull { it.id == editingInstanceId }
                if (existing != null) {
                    _uiState.update {
                        it.copy(
                            name = existing.name,
                            baseUrl = existing.baseUrl,
                            normalizedUrlPreview = existing.baseUrl,
                            password = existing.password,
                            allowSelfSignedCerts = existing.allowSelfSignedCerts
                        )
                    }
                }
            }
        }
    }

    fun onNameChange(value: String) {
        _uiState.update { it.copy(name = value, saveError = null) }
    }

    fun onUrlChange(value: String) {
        val preview = if (value.isBlank()) {
            null
        } else {
            UrlNormalizer.normalize(value).getOrNull()
        }
        _uiState.update {
            it.copy(
                baseUrl = value,
                normalizedUrlPreview = preview,
                urlError = null,
                testResult = null,
                saveError = null
            )
        }
    }

    fun onPasswordChange(value: String) {
        _uiState.update { it.copy(password = value, testResult = null, saveError = null) }
    }

    fun onAllowSelfSignedChange(enabled: Boolean) {
        _uiState.update {
            it.copy(allowSelfSignedCerts = enabled, testResult = null, saveError = null)
        }
    }

    fun testConnection(totpCode: Int? = null) {
        val current = _uiState.value
        val normalized = UrlNormalizer.normalize(current.baseUrl)
        if (normalized.isFailure) {
            _uiState.update {
                it.copy(urlError = normalized.exceptionOrNull()?.message ?: "URL inválida")
            }
            return
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isTesting = true,
                    showTotpDialog = false,
                    testResult = InstanceConnectionStatus.Checking,
                    urlError = null
                )
            }
            val draft = ConnectionDraft(
                id = current.instanceId,
                name = current.name,
                baseUrl = normalized.getOrThrow(),
                password = current.password,
                allowSelfSignedCerts = current.allowSelfSignedCerts
            )
            val result = repository.testConnection(draft, totpCode)
            _uiState.update {
                it.copy(
                    isTesting = false,
                    testResult = result,
                    showTotpDialog = result is InstanceConnectionStatus.TotpRequired
                )
            }
        }
    }

    fun dismissTotpDialog() {
        _uiState.update { it.copy(showTotpDialog = false) }
    }

    fun save(onSaved: () -> Unit) {
        val current = _uiState.value
        val normalized = UrlNormalizer.normalize(current.baseUrl)
        if (normalized.isFailure) {
            _uiState.update {
                it.copy(urlError = normalized.exceptionOrNull()?.message ?: "URL inválida")
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, saveError = null) }
            val draft = ConnectionDraft(
                id = current.instanceId,
                name = current.name,
                baseUrl = normalized.getOrThrow(),
                password = current.password,
                allowSelfSignedCerts = current.allowSelfSignedCerts
            )
            val result = repository.saveInstance(draft, setAsActive = true)
            if (result.isSuccess) {
                val saved = result.getOrThrow()
                repository.refreshInstanceStatus(saved.id)
                _uiState.update { it.copy(isSaving = false) }
                onSaved()
            } else {
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        saveError = result.exceptionOrNull()?.message ?: "No se pudo guardar"
                    )
                }
            }
        }
    }

    class Factory(
        private val repository: InstancesRepository,
        private val editingInstanceId: String?
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return InstanceEditorViewModel(repository, editingInstanceId) as T
        }
    }
}
