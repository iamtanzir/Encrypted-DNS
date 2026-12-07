package com.encrypteddns.app.data.remote.api

import io.ktor.client.HttpClient
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import timber.log.Timber

/**
 * Response from the backend filter compiler API.
 */
data class BuildResponse(
    val downloadUrl: String,
    val ruleCount: Int,
    val fileSize: Long
)

/**
 * API service for calling the backend filter compiler.
 * Custom filter lists are compiled on-device; no network service is used.
 */
class CustomFilterApi(
    private val client: HttpClient
) {
    companion object {
        // Custom filters are compiled on-device with the bundled Go engine; no remote service.
    }

    /**
     * Kept for API compatibility. Custom filter lists are always compiled locally by
     * [com.encrypteddns.app.data.repository.CustomFilterLocalCompiler].
     *
     * @throws CustomFilterException always, so callers take the local-compile path.
     */
    suspend fun buildFilter(filterUrl: String): BuildResponse =
        buildFilter(listOf(filterUrl))

    suspend fun buildFilter(urls: List<String>, name: String? = null): BuildResponse =
        throw CustomFilterException("Remote filter compiler is disabled; compiling on-device.")

    // ── Manual JSON parsing (no serialization plugin) ──────────────────

    private fun extractString(json: String, key: String): String? {
        val pattern = "\"$key\"\\s*:\\s*\"(.*?)\"".toRegex()
        return pattern.find(json)?.groupValues?.get(1)
    }

    private fun extractInt(json: String, key: String): Int {
        val pattern = "\"$key\"\\s*:\\s*(\\d+)".toRegex()
        return pattern.find(json)?.groupValues?.get(1)?.toIntOrNull() ?: 0
    }

    private fun extractLong(json: String, key: String): Long {
        val pattern = "\"$key\"\\s*:\\s*(\\d+)".toRegex()
        return pattern.find(json)?.groupValues?.get(1)?.toLongOrNull() ?: 0L
    }

    private fun escapeJson(str: String): String =
        str.replace("\\", "\\\\")
            .replace("\"", "\\\"")
            .replace("\n", "\\n")
            .replace("\r", "\\r")
            .replace("\t", "\\t")
}

/**
 * Exception thrown by custom filter operations.
 */
class CustomFilterException(
    message: String,
    cause: Throwable? = null
) : Exception(message, cause)
