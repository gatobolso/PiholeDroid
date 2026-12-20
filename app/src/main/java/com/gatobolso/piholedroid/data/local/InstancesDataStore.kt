package com.gatobolso.piholedroid.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.gatobolso.piholedroid.core.security.CryptoProvider
import com.gatobolso.piholedroid.domain.model.PiHoleInstance
import com.gatobolso.piholedroid.domain.model.PiHoleVersionSummary
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

private val Context.instancesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "piholedroid_instances_store"
)

class InstancesDataStore(
    context: Context,
    private val cryptoProvider: CryptoProvider
) {
    private val dataStore = context.instancesDataStore
    private val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
        encodeDefaults = true
    }

    val instances: Flow<List<PiHoleInstance>> = dataStore.data.map { prefs ->
        decodeInstances(prefs[KEY_INSTANCES_JSON]).map { it.toDomain(cryptoProvider) }
    }

    val activeInstanceId: Flow<String?> = dataStore.data.map { prefs ->
        val list = decodeInstances(prefs[KEY_INSTANCES_JSON])
        val storedActive = prefs[KEY_ACTIVE_INSTANCE_ID]
        when {
            storedActive != null && list.any { it.id == storedActive } -> storedActive
            list.isNotEmpty() -> list.first().id
            else -> null
        }
    }

    suspend fun upsertInstance(instance: PiHoleInstance, setAsActive: Boolean) {
        dataStore.edit { prefs ->
            val current = decodeInstances(prefs[KEY_INSTANCES_JSON]).toMutableList()
            val dto = instance.toStoredDto(cryptoProvider)
            val existingIdx = current.indexOfFirst { it.id == instance.id }
            if (existingIdx >= 0) {
                current[existingIdx] = dto
            } else {
                current.add(dto)
            }
            prefs[KEY_INSTANCES_JSON] = json.encodeToString(current)
            if (setAsActive || prefs[KEY_ACTIVE_INSTANCE_ID].isNullOrBlank()) {
                prefs[KEY_ACTIVE_INSTANCE_ID] = instance.id
            }
        }
    }

    suspend fun deleteInstance(instanceId: String) {
        dataStore.edit { prefs ->
            val current = decodeInstances(prefs[KEY_INSTANCES_JSON])
                .filterNot { it.id == instanceId }
            prefs[KEY_INSTANCES_JSON] = json.encodeToString(current)
            if (prefs[KEY_ACTIVE_INSTANCE_ID] == instanceId) {
                val nextId = current.firstOrNull()?.id
                if (nextId != null) {
                    prefs[KEY_ACTIVE_INSTANCE_ID] = nextId
                } else {
                    prefs.remove(KEY_ACTIVE_INSTANCE_ID)
                }
            }
        }
    }

    suspend fun setActiveInstance(instanceId: String) {
        dataStore.edit { prefs ->
            prefs[KEY_ACTIVE_INSTANCE_ID] = instanceId
        }
    }

    suspend fun updateSession(
        instanceId: String,
        sid: String?,
        csrf: String?,
        expiresAtEpochMs: Long?
    ) {
        dataStore.edit { prefs ->
            val current = decodeInstances(prefs[KEY_INSTANCES_JSON]).toMutableList()
            val idx = current.indexOfFirst { it.id == instanceId }
            if (idx >= 0) {
                val existing = current[idx]
                current[idx] = existing.copy(
                    encryptedSid = sid?.let { cryptoProvider.encrypt(it) },
                    encryptedCsrf = csrf?.let { cryptoProvider.encrypt(it) },
                    sidExpiresAtEpochMs = expiresAtEpochMs
                )
                prefs[KEY_INSTANCES_JSON] = json.encodeToString(current)
            }
        }
    }

    suspend fun updateConnectionMetadata(
        instanceId: String,
        version: PiHoleVersionSummary,
        connectedAtEpochMs: Long
    ) {
        dataStore.edit { prefs ->
            val current = decodeInstances(prefs[KEY_INSTANCES_JSON]).toMutableList()
            val idx = current.indexOfFirst { it.id == instanceId }
            if (idx >= 0) {
                current[idx] = current[idx].copy(
                    lastKnownVersion = StoredVersionDto(
                        coreLocal = version.coreLocal,
                        coreRemote = version.coreRemote,
                        webLocal = version.webLocal,
                        webRemote = version.webRemote,
                        ftlLocal = version.ftlLocal,
                        ftlRemote = version.ftlRemote,
                        dockerLocal = version.dockerLocal,
                        dockerRemote = version.dockerRemote
                    ),
                    lastConnectedAtEpochMs = connectedAtEpochMs
                )
                prefs[KEY_INSTANCES_JSON] = json.encodeToString(current)
            }
        }
    }

    private fun decodeInstances(raw: String?): List<StoredInstanceDto> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            json.decodeFromString<List<StoredInstanceDto>>(raw)
        }.getOrDefault(emptyList())
    }

    private companion object {
        val KEY_INSTANCES_JSON = stringPreferencesKey("instances_json_v1")
        val KEY_ACTIVE_INSTANCE_ID = stringPreferencesKey("active_instance_id_v1")
    }
}

@Serializable
private data class StoredInstanceDto(
    val id: String,
    val name: String,
    val baseUrl: String,
    val encryptedPassword: String,
    val allowSelfSignedCerts: Boolean = false,
    val encryptedSid: String? = null,
    val encryptedCsrf: String? = null,
    val sidExpiresAtEpochMs: Long? = null,
    val lastKnownVersion: StoredVersionDto? = null,
    val lastConnectedAtEpochMs: Long? = null
)

@Serializable
private data class StoredVersionDto(
    val coreLocal: String? = null,
    val coreRemote: String? = null,
    val webLocal: String? = null,
    val webRemote: String? = null,
    val ftlLocal: String? = null,
    val ftlRemote: String? = null,
    val dockerLocal: String? = null,
    val dockerRemote: String? = null
)

private fun StoredInstanceDto.toDomain(crypto: CryptoProvider): PiHoleInstance = PiHoleInstance(
    id = id,
    name = name,
    baseUrl = baseUrl,
    password = crypto.decrypt(encryptedPassword),
    allowSelfSignedCerts = allowSelfSignedCerts,
    activeSid = encryptedSid?.let { crypto.decrypt(it) }?.takeIf { it.isNotEmpty() },
    activeCsrf = encryptedCsrf?.let { crypto.decrypt(it) }?.takeIf { it.isNotEmpty() },
    sidExpiresAtEpochMs = sidExpiresAtEpochMs,
    lastKnownVersion = lastKnownVersion?.let {
        PiHoleVersionSummary(
            coreLocal = it.coreLocal,
            coreRemote = it.coreRemote,
            webLocal = it.webLocal,
            webRemote = it.webRemote,
            ftlLocal = it.ftlLocal,
            ftlRemote = it.ftlRemote,
            dockerLocal = it.dockerLocal,
            dockerRemote = it.dockerRemote
        )
    },
    lastConnectedAtEpochMs = lastConnectedAtEpochMs
)

private fun PiHoleInstance.toStoredDto(crypto: CryptoProvider): StoredInstanceDto = StoredInstanceDto(
    id = id,
    name = name,
    baseUrl = baseUrl,
    encryptedPassword = crypto.encrypt(password),
    allowSelfSignedCerts = allowSelfSignedCerts,
    encryptedSid = activeSid?.let { crypto.encrypt(it) },
    encryptedCsrf = activeCsrf?.let { crypto.encrypt(it) },
    sidExpiresAtEpochMs = sidExpiresAtEpochMs,
    lastKnownVersion = lastKnownVersion?.let {
        StoredVersionDto(
            coreLocal = it.coreLocal,
            coreRemote = it.coreRemote,
            webLocal = it.webLocal,
            webRemote = it.webRemote,
            ftlLocal = it.ftlLocal,
            ftlRemote = it.ftlRemote,
            dockerLocal = it.dockerLocal,
            dockerRemote = it.dockerRemote
        )
    },
    lastConnectedAtEpochMs = lastConnectedAtEpochMs
)
