package com.encrypteddns.app.data.repository

import android.content.Context
import com.encrypteddns.app.data.entities.PrivateDnsCatalog
import com.encrypteddns.app.data.entities.PrivateDnsHost
import com.encrypteddns.app.data.entities.PrivateDnsProvider
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import timber.log.Timber
import java.io.File

enum class PrivateDnsSource { BUNDLED, CACHE, NETWORK }

data class PrivateDnsDirectory(
    val providers: List<PrivateDnsProvider> = PrivateDnsCatalog.providers,
    val updated: String = PrivateDnsCatalog.UPDATED,
    val source: PrivateDnsSource = PrivateDnsSource.BUNDLED
) {
    val allHosts: List<PrivateDnsHost> = providers.flatMap { it.hosts }
    val dotHosts: List<PrivateDnsHost> = allHosts.filter { it.supportsDot }
    val dotHostCount: Int = dotHosts.size
}

/**
 * Keeps the Private DNS directory up to date.
 *
 * The catalogue shipped in [PrivateDnsCatalog] is always the offline fallback.
 * A successful refresh downloads the published JSON, validates every hostname,
 * merges in the bundled extra endpoints (so locally added variants such as the
 * Kahf Guard levels never disappear) and caches the raw JSON on disk. Any
 * network, parse or validation failure leaves the current list untouched.
 */
class PrivateDnsCatalogRepository(
    private val context: Context,
    private val httpClient: HttpClient
) {

    private val cacheFile = File(File(context.filesDir, "private_dns"), "directory.json")

    private val _directory = MutableStateFlow(loadInitial())
    val directory: StateFlow<PrivateDnsDirectory> = _directory.asStateFlow()

    private fun loadInitial(): PrivateDnsDirectory {
        val cached = runCatching {
            if (cacheFile.isFile) parseDirectory(cacheFile.readText())?.copy(source = PrivateDnsSource.CACHE) else null
        }.onFailure { Timber.w(it, "Private DNS cache could not be read") }.getOrNull()
        return cached ?: PrivateDnsDirectory()
    }

    /** Downloads and applies the latest directory. Never throws. */
    suspend fun refresh(): Result<PrivateDnsDirectory> = withContext(Dispatchers.IO) {
        runCatching {
            val applied = fetchFirstUsableDirectory()
                ?: error("Directory response did not contain any valid resolver")

            runCatching {
                cacheFile.parentFile?.mkdirs()
                cacheFile.writeText(applied.rawBody)
            }.onFailure { Timber.w(it, "Private DNS cache could not be written") }

            val directory = applied.directory.copy(source = PrivateDnsSource.NETWORK)
            _directory.value = directory
            directory
        }.onFailure { Timber.w(it, "Private DNS directory refresh failed") }
    }

    private data class FetchedDirectory(val directory: PrivateDnsDirectory, val rawBody: String)

    private suspend fun fetchFirstUsableDirectory(): FetchedDirectory? {
        val sources = listOf(
            PrivateDnsCatalog.SOURCE_JSON_URL,
            PrivateDnsCatalog.SOURCE_JSON_FALLBACK_URL
        )
        for (source in sources) {
            val body = runCatching {
                httpClient.get(source).bodyAsText().removePrefix("\uFEFF")
            }.getOrNull()?.takeIf { it.isNotBlank() } ?: continue

            val parsed = parseDirectory(body) ?: continue
            if (parsed.dotHostCount == 0) continue
            return FetchedDirectory(parsed, body)
        }
        return null
    }

    companion object {
        private val PARSE_JSON = Json { ignoreUnknownKeys = true; isLenient = true }

        private val HOST_REGEX = Regex(
            "^(?=.{1,253}$)([a-z0-9]([a-z0-9-]{0,61}[a-z0-9])?\\.)+[a-z]([a-z0-9-]{0,61}[a-z0-9])?$"
        )
        private val SUPPORTED_PROTOCOLS = setOf("dot", "doh", "dot+doh")

        /**
         * Parses the published directory JSON. Returns null when the payload is
         * unusable, so callers can keep showing the previous list.
         */
        fun parseDirectory(
            body: String,
            fallbackProviders: List<PrivateDnsProvider> = PrivateDnsCatalog.providers,
            fallbackUpdated: String = PrivateDnsCatalog.UPDATED
        ): PrivateDnsDirectory? {
            val root = runCatching {
                PARSE_JSON.parseToJsonElement(body.removePrefix("\uFEFF")).jsonObject
            }.getOrNull() ?: return null

            val updated = root["updated"]?.jsonPrimitive?.contentOrNull
                ?.takeIf { it.isNotBlank() }
                ?: fallbackUpdated

            val providerArray = root["providers"] as? JsonArray ?: return null
            val remoteProviders = providerArray.mapNotNull { element ->
                parseProvider(element as? JsonObject ?: return@mapNotNull null)
            }
            if (remoteProviders.isEmpty()) return null

            return PrivateDnsDirectory(
                providers = merge(remoteProviders, fallbackProviders),
                updated = updated
            )
        }

        private fun parseProvider(obj: JsonObject): PrivateDnsProvider? {
            val id = obj["id"]?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() }
                ?: return null
            val name = obj["name"]?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() }
                ?: return null
            val hostsArray = obj["hosts"] as? JsonArray ?: return null

            val seen = mutableSetOf<String>()
            val hosts = hostsArray.mapNotNull { element ->
                val host = parseHost(element as? JsonObject ?: return@mapNotNull null, id, name) ?: return@mapNotNull null
                if (seen.add(host.host.lowercase())) host else null
            }
            if (hosts.isEmpty()) return null

            return PrivateDnsProvider(
                id = id,
                name = name,
                website = obj["website"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                privacy = obj["privacy"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() } ?: "unknown",
                notes = obj["notes"]?.jsonPrimitive?.contentOrNull,
                hosts = hosts
            )
        }

        private fun parseHost(obj: JsonObject, providerId: String, providerName: String): PrivateDnsHost? {
            val host = obj["host"]?.jsonPrimitive?.contentOrNull
                ?.trim()?.lowercase()?.trim('.')
                ?.takeIf { HOST_REGEX.matches(it) }
                ?: return null
            val protocol = obj["protocol"]?.jsonPrimitive?.contentOrNull
                ?.trim()?.lowercase()
                ?.takeIf { it in SUPPORTED_PROTOCOLS }
                ?: return null

            return PrivateDnsHost(
                providerId = providerId,
                providerName = providerName,
                providerWebsite = "",
                privacy = "unknown",
                host = host,
                label = obj["label"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() } ?: "Standard",
                protocol = protocol,
                filters = obj["filters"]?.let { value ->
                    (value as? JsonArray)?.mapNotNull { it.jsonPrimitive.contentOrNull }
                }.orEmpty().ifEmpty { listOf("none") },
                region = obj["region"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() } ?: "global",
                dohUrl = obj["doh"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() },
                ipv4 = (obj["ipv4"] as? JsonArray)?.mapNotNull { it.jsonPrimitive.contentOrNull }.orEmpty(),
                notes = obj["notes"]?.jsonPrimitive?.contentOrNull
            )
        }

        /**
         * Remote data wins for hostnames it contains; bundled-only providers and
         * hostnames are appended so a refresh can never remove local extras.
         */
        private fun merge(
            remote: List<PrivateDnsProvider>,
            fallback: List<PrivateDnsProvider>
        ): List<PrivateDnsProvider> {
            val byId = linkedMapOf<String, PrivateDnsProvider>()
            remote.forEach { byId[it.id] = it }

            fallback.forEach { bundled ->
                val current = byId[bundled.id]
                if (current == null) {
                    byId[bundled.id] = bundled
                } else {
                    val known = current.hosts.mapTo(mutableSetOf()) { it.host.lowercase() }
                    val extras = bundled.hosts.filter { known.add(it.host.lowercase()) }
                    if (extras.isNotEmpty()) {
                        byId[bundled.id] = current.copy(hosts = current.hosts + extras)
                    }
                }
            }
            return byId.values.toList()
        }
    }
}
