package com.gatobolso.piholedroid.data.remote

import com.gatobolso.piholedroid.data.remote.dto.AuthRequestDto
import com.gatobolso.piholedroid.data.remote.dto.AuthResponseDto
import com.gatobolso.piholedroid.data.remote.dto.PiHoleErrorEnvelopeDto
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import retrofit2.Response
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.concurrent.ConcurrentHashMap
import javax.net.ssl.SSLException

sealed interface SessionOutcome {
    data class Ready(
        val sid: String?,
        val csrf: String?,
        val validitySeconds: Int?,
        val requiresPassword: Boolean
    ) : SessionOutcome

    data class TotpRequired(val message: String) : SessionOutcome
    data class AuthError(val message: String) : SessionOutcome
    data class SslError(val message: String) : SessionOutcome
    data class NetworkError(val message: String) : SessionOutcome
}

class PiHoleSessionManager(
    private val clientFactory: PiHoleHttpClientFactory
) {
    private val instanceMutexes = ConcurrentHashMap<String, Mutex>()

    private fun mutexFor(key: String): Mutex =
        instanceMutexes.getOrPut(key) { Mutex() }

    suspend fun ensureSession(
        lockKey: String,
        baseUrl: String,
        allowSelfSignedCerts: Boolean,
        password: String,
        existingSid: String?,
        existingCsrf: String?,
        existingExpiresAtEpochMs: Long?,
        totpCode: Int? = null,
        forceRefresh: Boolean = false
    ): SessionOutcome = mutexFor(lockKey).withLock {
        val api = clientFactory.getApi(baseUrl, allowSelfSignedCerts)

        if (!forceRefresh && !existingSid.isNullOrBlank()) {
            val notExpiredLocally = existingExpiresAtEpochMs == null ||
                existingExpiresAtEpochMs > System.currentTimeMillis() + 10_000L
            if (notExpiredLocally) {
                val checkResult = runCatching { api.getAuthStatus(existingSid) }
                if (checkResult.isSuccess) {
                    val response = checkResult.getOrThrow()
                    val body = response.body()
                    if (response.isSuccessful && body?.session?.valid == true) {
                        val sid = body.session.sid ?: existingSid
                        return@withLock SessionOutcome.Ready(
                            sid = sid,
                            csrf = body.session.csrf ?: existingCsrf,
                            validitySeconds = body.session.validity,
                            requiresPassword = sid.isNotBlank()
                        )
                    }
                } else {
                    return@withLock mapThrowable(checkResult.exceptionOrNull()!!)
                }
            }
        }

        // First probe GET /api/auth without SID when password is blank or checking passwordless mode
        if (password.isBlank()) {
            val statusResult = runCatching { api.getAuthStatus(null) }
            if (statusResult.isFailure) {
                return@withLock mapThrowable(statusResult.exceptionOrNull()!!)
            }
            val response = statusResult.getOrThrow()
            val body = response.body()
            if (response.isSuccessful && body?.session?.valid == true) {
                return@withLock SessionOutcome.Ready(
                    sid = null,
                    csrf = null,
                    validitySeconds = null,
                    requiresPassword = false
                )
            }
            if (response.code() == 401) {
                return@withLock SessionOutcome.AuthError(
                    "Esta instancia requiere contraseña o App Password."
                )
            }
            return@withLock SessionOutcome.NetworkError(
                "Respuesta inesperada del servidor (HTTP ${response.code()})."
            )
        }

        // Authenticate via POST /api/auth
        val authResult = runCatching {
            api.authenticate(AuthRequestDto(password = password, totp = totpCode))
        }
        if (authResult.isFailure) {
            return@withLock mapThrowable(authResult.exceptionOrNull()!!)
        }

        val response = authResult.getOrThrow()
        if (response.isSuccessful) {
            val session = response.body()?.session
            if (session?.valid == true) {
                return@withLock SessionOutcome.Ready(
                    sid = session.sid,
                    csrf = session.csrf,
                    validitySeconds = session.validity,
                    requiresPassword = !session.sid.isNullOrBlank()
                )
            }
        }

        return@withLock mapAuthFailure(response)
    }

    suspend fun <T> executeAuthenticated(
        lockKey: String,
        baseUrl: String,
        allowSelfSignedCerts: Boolean,
        password: String,
        existingSid: String?,
        existingCsrf: String?,
        existingExpiresAtEpochMs: Long?,
        onSessionUpdated: suspend (sid: String?, csrf: String?, validitySeconds: Int?) -> Unit,
        call: suspend (api: PiHoleV6Api, sid: String?) -> Response<T>
    ): Result<T> = executeAuthenticatedWithSession(
        lockKey = lockKey,
        baseUrl = baseUrl,
        allowSelfSignedCerts = allowSelfSignedCerts,
        password = password,
        existingSid = existingSid,
        existingCsrf = existingCsrf,
        existingExpiresAtEpochMs = existingExpiresAtEpochMs,
        onSessionUpdated = onSessionUpdated,
        call = { api, sid, _ -> call(api, sid) }
    )

    suspend fun <T> executeAuthenticatedWithSession(
        lockKey: String,
        baseUrl: String,
        allowSelfSignedCerts: Boolean,
        password: String,
        existingSid: String?,
        existingCsrf: String?,
        existingExpiresAtEpochMs: Long?,
        useLongTimeout: Boolean = false,
        onSessionUpdated: suspend (sid: String?, csrf: String?, validitySeconds: Int?) -> Unit,
        call: suspend (api: PiHoleV6Api, sid: String?, csrf: String?) -> Response<T>
    ): Result<T> {
        val api = if (useLongTimeout) {
            clientFactory.getLongTimeoutApi(baseUrl, allowSelfSignedCerts)
        } else {
            clientFactory.getApi(baseUrl, allowSelfSignedCerts)
        }
        val initialSession = ensureSession(
            lockKey = lockKey,
            baseUrl = baseUrl,
            allowSelfSignedCerts = allowSelfSignedCerts,
            password = password,
            existingSid = existingSid,
            existingCsrf = existingCsrf,
            existingExpiresAtEpochMs = existingExpiresAtEpochMs
        )

        val ready = when (initialSession) {
            is SessionOutcome.Ready -> {
                onSessionUpdated(initialSession.sid, initialSession.csrf, initialSession.validitySeconds)
                initialSession
            }
            is SessionOutcome.TotpRequired -> return Result.failure(PiHoleSessionException(initialSession))
            is SessionOutcome.AuthError -> return Result.failure(PiHoleSessionException(initialSession))
            is SessionOutcome.SslError -> return Result.failure(PiHoleSessionException(initialSession))
            is SessionOutcome.NetworkError -> return Result.failure(PiHoleSessionException(initialSession))
        }

        val firstAttempt = runCatching { call(api, ready.sid, ready.csrf) }
        if (firstAttempt.isFailure) {
            return Result.failure(PiHoleSessionException(mapThrowable(firstAttempt.exceptionOrNull()!!)))
        }

        val response = firstAttempt.getOrThrow()
        if (response.isSuccessful && response.body() != null) {
            return Result.success(response.body()!!)
        }

        // Single retry if SID expired on server side (401)
        if (response.code() == 401 && password.isNotBlank()) {
            val refreshed = ensureSession(
                lockKey = lockKey,
                baseUrl = baseUrl,
                allowSelfSignedCerts = allowSelfSignedCerts,
                password = password,
                existingSid = null,
                existingCsrf = null,
                existingExpiresAtEpochMs = null,
                forceRefresh = true
            )
            if (refreshed is SessionOutcome.Ready) {
                onSessionUpdated(refreshed.sid, refreshed.csrf, refreshed.validitySeconds)
                val retryAttempt = runCatching { call(api, refreshed.sid, refreshed.csrf) }
                if (retryAttempt.isSuccess) {
                    val retryResponse = retryAttempt.getOrThrow()
                    if (retryResponse.isSuccessful && retryResponse.body() != null) {
                        return Result.success(retryResponse.body()!!)
                    }
                    return Result.failure(
                        PiHoleSessionException(
                            SessionOutcome.NetworkError(extractHttpErrorMessage(retryResponse))
                        )
                    )
                }
                return Result.failure(PiHoleSessionException(mapThrowable(retryAttempt.exceptionOrNull()!!)))
            }
            return Result.failure(PiHoleSessionException(refreshed))
        }

        return Result.failure(
            PiHoleSessionException(
                SessionOutcome.NetworkError(extractHttpErrorMessage(response))
            )
        )
    }

    suspend fun executeAuthenticatedUnit(
        lockKey: String,
        baseUrl: String,
        allowSelfSignedCerts: Boolean,
        password: String,
        existingSid: String?,
        existingCsrf: String?,
        existingExpiresAtEpochMs: Long?,
        onSessionUpdated: suspend (sid: String?, csrf: String?, validitySeconds: Int?) -> Unit,
        call: suspend (api: PiHoleV6Api, sid: String?, csrf: String?) -> Response<Unit>
    ): Result<Unit> {
        val api = clientFactory.getApi(baseUrl, allowSelfSignedCerts)
        val initialSession = ensureSession(
            lockKey = lockKey,
            baseUrl = baseUrl,
            allowSelfSignedCerts = allowSelfSignedCerts,
            password = password,
            existingSid = existingSid,
            existingCsrf = existingCsrf,
            existingExpiresAtEpochMs = existingExpiresAtEpochMs
        )

        val ready = when (initialSession) {
            is SessionOutcome.Ready -> {
                onSessionUpdated(initialSession.sid, initialSession.csrf, initialSession.validitySeconds)
                initialSession
            }
            is SessionOutcome.TotpRequired -> return Result.failure(PiHoleSessionException(initialSession))
            is SessionOutcome.AuthError -> return Result.failure(PiHoleSessionException(initialSession))
            is SessionOutcome.SslError -> return Result.failure(PiHoleSessionException(initialSession))
            is SessionOutcome.NetworkError -> return Result.failure(PiHoleSessionException(initialSession))
        }

        val firstAttempt = runCatching { call(api, ready.sid, ready.csrf) }
        if (firstAttempt.isFailure) {
            return Result.failure(PiHoleSessionException(mapThrowable(firstAttempt.exceptionOrNull()!!)))
        }

        val response = firstAttempt.getOrThrow()
        if (response.isSuccessful) {
            return Result.success(Unit)
        }

        if (response.code() == 401 && password.isNotBlank()) {
            val refreshed = ensureSession(
                lockKey = lockKey,
                baseUrl = baseUrl,
                allowSelfSignedCerts = allowSelfSignedCerts,
                password = password,
                existingSid = null,
                existingCsrf = null,
                existingExpiresAtEpochMs = null,
                forceRefresh = true
            )
            if (refreshed is SessionOutcome.Ready) {
                onSessionUpdated(refreshed.sid, refreshed.csrf, refreshed.validitySeconds)
                val retryAttempt = runCatching { call(api, refreshed.sid, refreshed.csrf) }
                if (retryAttempt.isSuccess) {
                    val retryResponse = retryAttempt.getOrThrow()
                    if (retryResponse.isSuccessful) {
                        return Result.success(Unit)
                    }
                    return Result.failure(
                        PiHoleSessionException(
                            SessionOutcome.NetworkError(extractHttpErrorMessage(retryResponse))
                        )
                    )
                }
                return Result.failure(PiHoleSessionException(mapThrowable(retryAttempt.exceptionOrNull()!!)))
            }
            return Result.failure(PiHoleSessionException(refreshed))
        }

        return Result.failure(
            PiHoleSessionException(
                SessionOutcome.NetworkError(extractHttpErrorMessage(response))
            )
        )
    }

    private fun <T> extractHttpErrorMessage(response: Response<T>): String {
        val raw = runCatching { response.errorBody()?.string() }.getOrNull()
        val parsed = if (!raw.isNullOrBlank()) {
            runCatching {
                clientFactory.json.decodeFromString<PiHoleErrorEnvelopeDto>(raw)
            }.getOrNull()
        } else {
            null
        }
        val err = parsed?.error
        val detail = listOfNotNull(err?.message, err?.hint)
            .filter { it.isNotBlank() }
            .joinToString(" · ")
        return if (detail.isNotBlank()) {
            detail
        } else {
            "Error HTTP ${response.code()} del servidor Pi-hole"
        }
    }

    suspend fun logout(
        baseUrl: String,
        allowSelfSignedCerts: Boolean,
        sid: String?
    ): Result<Unit> {
        if (sid.isNullOrBlank()) return Result.success(Unit)
        val api = clientFactory.getApi(baseUrl, allowSelfSignedCerts)
        return runCatching {
            val response = api.logout(sid)
            if (!response.isSuccessful && response.code() != 401) {
                throw IOException("HTTP ${response.code()}")
            }
        }
    }

    private fun mapAuthFailure(response: Response<AuthResponseDto>): SessionOutcome {
        val errorRaw = runCatching { response.errorBody()?.string() }.getOrNull()
        val parsed = if (!errorRaw.isNullOrBlank()) {
            runCatching {
                clientFactory.json.decodeFromString<PiHoleErrorEnvelopeDto>(errorRaw)
            }.getOrNull()
        } else {
            null
        }

        val session = parsed?.session ?: response.body()?.session
        val error = parsed?.error ?: response.body()?.error
        val combinedText = listOfNotNull(
            session?.message,
            error?.key,
            error?.message,
            error?.hint
        ).joinToString(" ").lowercase()

        if (session?.totp == true || combinedText.contains("totp") || combinedText.contains("2fa")) {
            return SessionOutcome.TotpRequired(
                "Esta cuenta tiene verificación en dos pasos (2FA). Introduce el código TOTP o usa un App Password."
            )
        }

        if (combinedText.contains("seats") || combinedText.contains("max_sessions")) {
            return SessionOutcome.AuthError(
                "Pi-hole alcanzó el límite máximo de sesiones API activas (max_sessions). Cierra sesiones antiguas en la web."
            )
        }

        if (response.code() == 401 || response.code() == 403 || error?.key == "unauthorized") {
            return SessionOutcome.AuthError(
                "Contraseña o App Password incorrecta."
            )
        }

        val detail = error?.message ?: session?.message ?: "HTTP ${response.code()}"
        return SessionOutcome.NetworkError("Error de autenticación: $detail")
    }

    fun mapThrowable(throwable: Throwable): SessionOutcome {
        return when (throwable) {
            is SSLException -> SessionOutcome.SslError(
                "Error de certificado SSL/TLS. Si usas HTTPS local con certificado autofirmado, activa la opción correspondiente."
            )
            is UnknownHostException -> SessionOutcome.NetworkError(
                "No se encontró el servidor. Verifica la IP/hostname y que estés conectado a la misma red."
            )
            is ConnectException -> SessionOutcome.NetworkError(
                "Conexión rechazada. Verifica el puerto, el protocolo (http/https) y que Pi-hole esté en ejecución."
            )
            is SocketTimeoutException -> SessionOutcome.NetworkError(
                "Tiempo de espera agotado al conectar con Pi-hole."
            )
            else -> SessionOutcome.NetworkError(
                throwable.localizedMessage ?: "Error de red inesperado"
            )
        }
    }
}

class PiHoleSessionException(val outcome: SessionOutcome) : Exception(
    when (outcome) {
        is SessionOutcome.TotpRequired -> outcome.message
        is SessionOutcome.AuthError -> outcome.message
        is SessionOutcome.SslError -> outcome.message
        is SessionOutcome.NetworkError -> outcome.message
        is SessionOutcome.Ready -> "Sesión lista"
    }
)
