package com.gatobolso.piholedroid.core.network

import java.net.URI

object UrlNormalizer {

    fun normalize(rawInput: String): Result<String> {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) {
            return Result.failure(IllegalArgumentException("La URL no puede estar vacía"))
        }

        val withScheme = when {
            trimmed.startsWith("http://", ignoreCase = true) ||
                trimmed.startsWith("https://", ignoreCase = true) -> trimmed
            trimmed.contains("://") -> {
                return Result.failure(IllegalArgumentException("Solo se admiten URLs http:// o https://"))
            }
            else -> "http://$trimmed"
        }

        val uri = runCatching { URI(withScheme) }.getOrElse {
            return Result.failure(IllegalArgumentException("Formato de URL inválido"))
        }

        val scheme = uri.scheme?.lowercase()
        if (scheme != "http" && scheme != "https") {
            return Result.failure(IllegalArgumentException("Solo se admiten URLs http:// o https://"))
        }

        val host = uri.host
        if (host.isNullOrBlank()) {
            return Result.failure(IllegalArgumentException("La URL debe incluir un host o IP válida"))
        }

        var path = uri.rawPath.orEmpty()
        // Strip accidental /admin or /api suffix entered by user
        val adminIndex = path.indexOf("/admin", ignoreCase = true)
        if (adminIndex >= 0) {
            path = path.substring(0, adminIndex)
        } else {
            val apiIndex = path.indexOf("/api", ignoreCase = true)
            if (apiIndex >= 0) {
                path = path.substring(0, apiIndex)
            }
        }
        path = path.trimEnd('/')

        val portPart = if (uri.port != -1) ":${uri.port}" else ""
        val authority = if (host.contains(":") && !host.startsWith("[")) {
            "[$host]$portPart"
        } else {
            "$host$portPart"
        }

        return Result.success("$scheme://$authority$path")
    }

    fun isHttps(baseUrl: String): Boolean = baseUrl.startsWith("https://", ignoreCase = true)

    fun toRetrofitBaseUrl(baseUrl: String): String =
        if (baseUrl.endsWith("/")) baseUrl else "$baseUrl/"
}
