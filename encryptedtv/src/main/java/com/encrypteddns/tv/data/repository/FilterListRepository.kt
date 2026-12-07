package com.encrypteddns.tv.data.repository

import android.content.Context
import com.encrypteddns.tv.data.dao.FilterListDao
import com.encrypteddns.tv.data.entities.FilterList
import com.encrypteddns.tv.data.remote.FilterDownloadManager
import com.encrypteddns.tv.data.remote.RemoteFilterList
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsChannel
import io.ktor.client.statement.bodyAsText
import io.ktor.utils.io.readAvailable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import timber.log.Timber
import java.io.File

class FilterListRepository(
    private val context: Context,
    private val filterListDao: FilterListDao,
    private val client: HttpClient,
    private val downloadManager: FilterDownloadManager,
) {

    companion object {
        private const val FILTER_LIST_JSON_URL =
            "https://raw.githubusercontent.com/iamtanzir/Encrypted-DNS/main/app/src/fdroid/assets/preset/default_filters.json"
        private const val BUNDLED_ASSET_PATH = "preset/default_filters.json"
    }

    private val jsonParser = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    @Volatile
    private var adTriePaths: String = ""

    @Volatile
    private var securityTriePaths: String = ""

    @Volatile
    private var adBloomPaths: String = ""

    @Volatile
    private var securityBloomPaths: String = ""

    private val loadMutex = Mutex()

    private val _domainCountFlow = MutableStateFlow(0)
    val domainCountFlow: StateFlow<Int> = _domainCountFlow.asStateFlow()

    fun getAdTriePath(): String = adTriePaths
    fun getSecurityTriePath(): String = securityTriePaths
    fun getAdBloomPath(): String = adBloomPaths
    fun getSecurityBloomPath(): String = securityBloomPaths

    fun getCosmeticCssPath(): String? = null

    // Simplified blocking checks - Go engine handles most blocking via tries
    fun isBlocked(domain: String): Boolean = false
    fun hasCustomRule(domain: String): Long = -1L
    fun getBlockReason(domain: String): String = ""

    suspend fun seedDefaultsIfNeeded() = withContext(Dispatchers.IO) {
        if (com.encrypteddns.tv.BuildConfig.IS_STORE) {
            val builtIns = filterListDao.getAllSync().filter { it.isBuiltIn }
            if (builtIns.isNotEmpty()) {
                builtIns.forEach { filterListDao.delete(it) }
                Timber.d("Store flavor: deleted ${builtIns.size} built-in filters")
            }
            return@withContext
        }
        val existingBuiltIns = filterListDao.getAllSync().count { it.isBuiltIn }
        if (existingBuiltIns < 90) {
            seedFromBundledAsset()
        }
        fetchAndSyncRemoteFilterLists()
    }

    private suspend fun seedFromBundledAsset() = withContext(Dispatchers.IO) {
        try {
            val assetJson = context.assets.open(BUNDLED_ASSET_PATH).bufferedReader().use { it.readText() }
            val bundledLists = parseRemoteFilterJson(assetJson)
            if (bundledLists.isNotEmpty()) {
                syncFilterLists(bundledLists, allowDelete = false)
                Timber.d("Seeded ${bundledLists.size} TV filters from bundled asset")
            }
        } catch (e: Exception) {
            Timber.w(e, "Failed to seed TV filters from bundled asset")
        }
    }

    suspend fun fetchAndSyncRemoteFilterLists() = withContext(Dispatchers.IO) {
        if (com.encrypteddns.tv.BuildConfig.IS_STORE) {
            return@withContext
        }
        try {
            val channel = client.get(FILTER_LIST_JSON_URL).bodyAsChannel()
            val buffer = ByteArray(256 * 1024)
            val output = java.io.ByteArrayOutputStream()
            while (!channel.isClosedForRead) {
                val read = channel.readAvailable(buffer)
                if (read > 0) output.write(buffer, 0, read)
            }
            val jsonString = output.toString(Charsets.UTF_8.name())
            val remoteLists = parseRemoteFilterJson(jsonString)
            if (remoteLists.isEmpty()) return@withContext

            syncFilterLists(remoteLists, allowDelete = true)
        } catch (e: Exception) {
            Timber.e(e, "Failed to fetch remote filter list JSON")
        }
    }

    private suspend fun syncFilterLists(remoteLists: List<RemoteFilterList>, allowDelete: Boolean) {
        val existingLists = filterListDao.getAllSync()
        val existingByName = existingLists.associateBy { it.name }

        for (remote in remoteLists) {
            val existing = existingByName[remote.name]
            val category = if (remote.category == "security") FilterList.CATEGORY_SECURITY else FilterList.CATEGORY_AD
            if (existing != null) {
                filterListDao.update(
                    existing.copy(
                        url = remote.originalUrl ?: "",
                        description = remote.description ?: "",
                        category = category,
                        bloomUrl = remote.bloomUrl,
                        trieUrl = remote.trieUrl,
                        domainCount = remote.ruleCount,
                        ruleCount = remote.ruleCount,
                        originalUrl = remote.originalUrl ?: existing.originalUrl,
                        isBuiltIn = true,
                    )
                )
            } else {
                filterListDao.insert(
                    FilterList(
                        name = remote.name,
                        url = remote.originalUrl ?: "",
                        description = remote.description ?: "",
                        isEnabled = remote.isEnabled,
                        isBuiltIn = remote.isBuiltIn,
                        category = category,
                        ruleCount = remote.ruleCount,
                        bloomUrl = remote.bloomUrl,
                        trieUrl = remote.trieUrl,
                        originalUrl = remote.originalUrl ?: "",
                    )
                )
            }
        }

        if (allowDelete) {
            val remoteNames = remoteLists.map { it.name }.toSet()
            val obsolete = existingLists.filter { it.isBuiltIn && it.name !in remoteNames }
            for (o in obsolete) {
                filterListDao.delete(o)
            }
        }
    }

    private fun parseRemoteFilterJson(json: String): List<RemoteFilterList> {
        return try {
            jsonParser.decodeFromString<List<RemoteFilterList>>(json)
                .filter { it.name.isNotBlank() && it.bloomUrl.isNotBlank() && it.trieUrl.isNotBlank() }
        } catch (e: Exception) {
            Timber.e(e, "Failed to parse remote filter JSON")
            emptyList()
        }
    }

    /**
     * Force re-download all enabled filter files, bypassing cache.
     * Use when files may be corrupt from a previous partial download.
     */
    suspend fun forceReloadAllFilters(): Result<Int> = withContext(Dispatchers.IO) {
        loadMutex.withLock {
            try {
                // Delete all cached filter files
                val filterDir = File(context.filesDir, "remote_filters")
                if (filterDir.exists()) {
                    filterDir.listFiles()?.forEach { it.delete() }
                    Timber.d("Cleared filter cache: ${filterDir.absolutePath}")
                }

                // Re-sync from remote
                fetchAndSyncRemoteFilterLists()
            } catch (e: Exception) {
                Timber.e(e, "Failed to clear and re-sync filters")
            }
        }
        // Now download fresh files (loadMutex released, loadAllEnabledFilters will re-acquire)
        loadAllEnabledFilters(forceDownload = true)
    }

    private suspend fun compileLocally(filter: FilterList): Result<FilterList> =
        withContext(Dispatchers.IO) {
            val sourceUrls = (filter.originalUrl.ifEmpty { filter.url })
                .lines().map { it.trim() }.filter { it.isNotBlank() }
            if (sourceUrls.isEmpty()) {
                return@withContext Result.failure(IllegalArgumentException("No source URL"))
            }
            val remoteDir = File(context.filesDir, "remote_filters").apply { mkdirs() }
            val tempFile = File(context.cacheDir, "tv_filter_${filter.id}.txt")
            try {
                java.io.BufferedOutputStream(tempFile.outputStream()).use { output ->
                    for (rawUrl in sourceUrls) {
                        val body = client.get(rawUrl).bodyAsText()
                        output.write(body.toByteArray(Charsets.UTF_8))
                        output.write('\n'.code)
                    }
                }
                val trieFile = File(remoteDir, "${filter.id}.trie")
                val bloomFile = File(remoteDir, "${filter.id}.bloom")
                val ruleCount = tunnel.Tunnel.compileFilterList(
                    tempFile.absolutePath,
                    trieFile.absolutePath,
                    bloomFile.absolutePath,
                ).toInt()

                val updated = filter.copy(
                    ruleCount = ruleCount,
                    domainCount = ruleCount,
                    bloomUrl = "local://${filter.id}.bloom",
                    trieUrl = "local://${filter.id}.trie",
                    lastUpdated = System.currentTimeMillis(),
                )
                filterListDao.update(updated)
                Timber.d("Local compile: ${filter.name}, rules=$ruleCount")
                Result.success(updated)
            } catch (e: Exception) {
                Timber.e(e, "Local compile failed: ${filter.name}")
                Result.failure(e)
            } finally {
                tempFile.delete()
            }
        }

    suspend fun loadAllEnabledFilters(forceDownload: Boolean = false): Result<Int> = withContext(Dispatchers.IO) {
        loadMutex.withLock {
            try {
                val enabledLists = filterListDao.getEnabled()
                Timber.d("Enabled filters: ${enabledLists.size}")
                if (enabledLists.isEmpty()) {
                    Timber.d("No enabled filters, clearing all paths")
                    adTriePaths = ""
                    securityTriePaths = ""
                    adBloomPaths = ""
                    securityBloomPaths = ""
                    _domainCountFlow.value = 0
                    return@withContext Result.success(0)
                }

                val adTrieSb = StringBuilder()
                val secTrieSb = StringBuilder()
                val adBloomSb = StringBuilder()
                val secBloomSb = StringBuilder()
                var totalCount = 0

                for (filter in enabledLists) {
                    if (filter.originalUrl.isBlank() && filter.url.isBlank() &&
                        filter.bloomUrl.isBlank() && filter.trieUrl.isBlank()
                    ) {
                        Timber.d("Skipping ${filter.name}: no source URL")
                        continue
                    }
                    Timber.d("Downloading filter: ${filter.name} (force=$forceDownload)")
                    var activeFilter = filter
                    var result = downloadManager.downloadFilterList(activeFilter, forceUpdate = forceDownload)

                    // Presets ship a source URL only. If no prebuilt bundle is available,
                    // compile the raw list on-device with the bundled tunnel engine.
                    if (result.isFailure && activeFilter.originalUrl.startsWith("http")) {
                        Timber.i("Compiling ${filter.name} locally from ${activeFilter.originalUrl}")
                        val compiled = compileLocally(activeFilter)
                        if (compiled.isSuccess) {
                            activeFilter = compiled.getOrThrow()
                            result = downloadManager.downloadFilterList(activeFilter, forceUpdate = false)
                        }
                    }

                    if (result.isSuccess) {
                        val paths = result.getOrNull() ?: continue
                        Timber.d("  OK: ${filter.name} bloom=${paths.bloomPath}, trie=${paths.triePath}")
                        if (activeFilter.category == FilterList.CATEGORY_SECURITY) {
                            paths.triePath?.let { secTrieSb.append(it).append(",") }
                            paths.bloomPath?.let { secBloomSb.append(it).append(",") }
                        } else {
                            paths.triePath?.let { adTrieSb.append(it).append(",") }
                            paths.bloomPath?.let { adBloomSb.append(it).append(",") }
                        }
                        if (filter.domainCount != activeFilter.ruleCount) {
                            filterListDao.updateStats(
                                id = activeFilter.id,
                                count = activeFilter.ruleCount,
                                timestamp = System.currentTimeMillis(),
                            )
                        }
                        totalCount += activeFilter.ruleCount
                    } else {
                        Timber.e("  FAILED: ${filter.name} - ${result.exceptionOrNull()?.message}")
                    }
                }

                adTriePaths = adTrieSb.toString().trimEnd(',')
                securityTriePaths = secTrieSb.toString().trimEnd(',')
                adBloomPaths = adBloomSb.toString().trimEnd(',')
                securityBloomPaths = secBloomSb.toString().trimEnd(',')

                _domainCountFlow.value = totalCount
                Result.success(totalCount)
            } catch (e: Exception) {
                Timber.e(e, "Failed to load filters")
                Result.failure(e)
            }
        }
    }
}
