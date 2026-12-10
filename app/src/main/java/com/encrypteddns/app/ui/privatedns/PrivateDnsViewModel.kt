package com.encrypteddns.app.ui.privatedns

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.encrypteddns.app.R
import com.encrypteddns.app.data.datastore.AppPreferences
import com.encrypteddns.app.data.entities.DnsProtocol
import com.encrypteddns.app.data.entities.DnsProviders
import com.encrypteddns.app.data.entities.PrivateDnsCatalog
import com.encrypteddns.app.data.entities.PrivateDnsHost
import com.encrypteddns.app.data.entities.PrivateDnsMode
import com.encrypteddns.app.data.entities.PrivateDnsProvider
import com.encrypteddns.app.data.repository.PrivateDnsCatalogRepository
import com.encrypteddns.app.service.ServiceController
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class PrivateDnsFilter(val tag: String?) {
    ALL(null),
    ENCRYPTED("dot"),
    NONE("none"),
    ADS("ads"),
    FAMILY("adult"),
    MALWARE("malware")
}

data class SpeedTestState(
    /** Measured handshake time in ms, keyed by lowercase hostname. */
    val latencies: Map<String, Long> = emptyMap(),
    val failed: Set<String> = emptySet(),
    val testing: Set<String> = emptySet(),
    val testingAll: Boolean = false
)

data class PrivateDnsServer(
    val provider: PrivateDnsProvider,
    val host: PrivateDnsHost
)

enum class HealthStatus { IDLE, RUNNING, OK, FAIL, SKIP }

data class HealthCheckRow(
    val id: String,
    val status: HealthStatus = HealthStatus.IDLE,
    val latencyMs: Long? = null
)

data class HealthCheckState(
    val running: Boolean = false,
    val rows: List<HealthCheckRow> = defaultHealthRows()
)

fun defaultHealthRows(): List<HealthCheckRow> = listOf(
    HealthCheckRow("internet"),
    HealthCheckRow("dns"),
    HealthCheckRow("dot"),
    HealthCheckRow("system")
)

data class PrivateDnsUiState(
    /** Radio that should look selected. Null when the current DNS is a custom encrypted setup. */
    val mode: PrivateDnsMode? = null,
    val persistedMode: PrivateDnsMode = PrivateDnsMode.OFF,
    val protocol: DnsProtocol = DnsProtocol.PLAIN,
    val upstream: String = "",
    val hostInput: String = "",
    val showHostField: Boolean = false,
    val hostError: Boolean = false,
    val query: String = "",
    val filter: PrivateDnsFilter = PrivateDnsFilter.ALL,
    val servers: List<PrivateDnsServer> = PrivateDnsCatalog.providers.flatMap { provider ->
        provider.hosts.map { PrivateDnsServer(provider, it) }
    },
    val dotHostCount: Int = PrivateDnsCatalog.dotHosts.size,
    val updated: String = PrivateDnsCatalog.UPDATED,
    val isRefreshing: Boolean = false,
    val sortFastest: Boolean = false,
    val speed: SpeedTestState = SpeedTestState(),
    val system: SystemPrivateDnsState = SystemPrivateDnsState(),
    val health: HealthCheckState = HealthCheckState()
) {
    val savedHost: String? = if (protocol == DnsProtocol.DOT) upstream else null

    fun latencyOf(host: String): Long? = speed.latencies[host.lowercase()]
    fun hasFailed(host: String): Boolean = speed.failed.contains(host.lowercase())
    fun isTesting(host: String): Boolean = speed.testing.contains(host.lowercase())

    /** True when Android's own Private DNS is already set to this exact hostname. */
    fun isSystemActive(host: String): Boolean =
        system.mode == SystemPrivateDnsMode.HOSTNAME &&
            system.hostname?.equals(host, ignoreCase = true) == true
}

class PrivateDnsViewModel(
    private val appPrefs: AppPreferences,
    private val catalogRepository: PrivateDnsCatalogRepository,
    application: Application
) : AndroidViewModel(application) {

    private val _pendingMode = MutableStateFlow<PrivateDnsMode?>(null)
    private val _hostInput = MutableStateFlow("")
    private val _hostError = MutableStateFlow(false)
    private val _query = MutableStateFlow("")
    private val _filter = MutableStateFlow(PrivateDnsFilter.ALL)
    private val _speed = MutableStateFlow(SpeedTestState())
    private val _sortFastest = MutableStateFlow(false)
    private val _system = MutableStateFlow(SystemPrivateDnsState())
    private val _refreshing = MutableStateFlow(false)
    private val _health = MutableStateFlow(HealthCheckState())

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 1)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    init {
        viewModelScope.launch {
            appPrefs.upstreamDns.collect { upstream ->
                if (_pendingMode.value == null) {
                    _hostInput.value = upstream
                }
            }
        }
        refreshSystemState()
    }

    val state: StateFlow<PrivateDnsUiState> = combine(
        appPrefs.dnsProtocol,
        appPrefs.upstreamDns,
        _pendingMode,
        _hostInput,
        _hostError,
        _query,
        _filter,
        catalogRepository.directory,
        _speed,
        _sortFastest,
        _system,
        _refreshing,
        _health
    ) { args: Array<Any?> ->
        val protocol = args[0] as DnsProtocol
        val upstream = args[1] as String
        val pending = args[2] as PrivateDnsMode?
        val hostInput = args[3] as String
        val hostError = args[4] as Boolean
        val query = args[5] as String
        val filter = args[6] as PrivateDnsFilter
        val directory = args[7] as com.encrypteddns.app.data.repository.PrivateDnsDirectory
        val speed = args[8] as SpeedTestState
        val sortFastest = args[9] as Boolean
        val system = args[10] as SystemPrivateDnsState
        val refreshing = args[11] as Boolean
        val health = args[12] as HealthCheckState

        val persistedMode = PrivateDnsCatalog.modeOf(protocol, upstream)
        val selected = pending ?: when (persistedMode) {
            PrivateDnsMode.CUSTOM -> null
            else -> persistedMode
        }

        PrivateDnsUiState(
            mode = selected,
            persistedMode = persistedMode,
            protocol = protocol,
            upstream = upstream,
            hostInput = hostInput,
            showHostField = selected == PrivateDnsMode.HOSTNAME,
            hostError = hostError,
            query = query,
            filter = filter,
            servers = buildServers(
                filterProviders(directory.providers, query, filter),
                sortFastest,
                speed,
                filter
            ),
            dotHostCount = directory.dotHostCount,
            updated = directory.updated,
            isRefreshing = refreshing,
            sortFastest = sortFastest,
            speed = speed,
            system = system,
            health = health
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        PrivateDnsUiState()
    )

    fun onQueryChange(query: String) {
        _query.value = query
    }

    fun onFilterChange(filter: PrivateDnsFilter) {
        _filter.value = filter
    }

    fun onSortFastestChange(enabled: Boolean) {
        _sortFastest.value = enabled
    }

    fun onHostInputChange(value: String) {
        _hostInput.value = value
        if (_hostError.value) _hostError.value = false
    }

    /** Drops an unsaved "provider hostname" selection when the screen is left. */
    fun onLeaveScreen() {
        if (_pendingMode.value == PrivateDnsMode.HOSTNAME) {
            _pendingMode.value = null
        }
        _hostError.value = false
    }

    /** Re-reads Android's Private DNS keys when the screen becomes visible again. */
    fun refreshSystemState() {
        _system.value = PrivateDnsSystem.read(getApplication())
    }

    fun onSelectMode(mode: PrivateDnsMode) {
        when (mode) {
            PrivateDnsMode.OFF -> applyOff()
            PrivateDnsMode.AUTOMATIC -> applyAutomatic()
            PrivateDnsMode.HOSTNAME -> {
                _pendingMode.value = PrivateDnsMode.HOSTNAME
                _hostError.value = false
                viewModelScope.launch {
                    val protocol = appPrefs.dnsProtocol.first()
                    val upstream = appPrefs.upstreamDns.first()
                    _hostInput.value = if (protocol == DnsProtocol.DOT) upstream else ""
                }
            }
            PrivateDnsMode.CUSTOM -> Unit
        }
    }

    fun onSaveHostname() {
        val host = PrivateDnsHostnames.normalize(_hostInput.value)
        if (!PrivateDnsHostnames.isValid(host)) {
            _hostError.value = true
            return
        }
        viewModelScope.launch {
            applyHost(host, announce = true)
            _pendingMode.value = null
            _hostInput.value = host
            _hostError.value = false
        }
    }

    fun onSelectServer(hostName: String) {
        val host = PrivateDnsHostnames.normalize(hostName)
        if (!PrivateDnsHostnames.isValid(host)) return
        viewModelScope.launch {
            _hostInput.value = host
            _pendingMode.value = null
            _hostError.value = false
            applyHost(host, announce = true)
        }
    }

    /** Downloads the newest provider list, keeping the old one on any failure. */
    fun onRefreshDirectory() {
        if (_refreshing.value) return
        viewModelScope.launch {
            _refreshing.value = true
            val result = catalogRepository.refresh()
            _refreshing.value = false
            result
                .onSuccess { directory ->
                    _messages.emit(
                        getApplication<Application>().getString(
                            R.string.private_dns_refreshed,
                            directory.providers.size,
                            directory.dotHostCount,
                            directory.updated
                        )
                    )
                }
                .onFailure {
                    _messages.emit(
                        getApplication<Application>().getString(R.string.private_dns_refresh_failed)
                    )
                }
        }
    }

    fun onTestHost(hostName: String) {
        val key = hostName.lowercase()
        if (_speed.value.testing.contains(key)) return
        viewModelScope.launch {
            _speed.update { it.copy(testing = it.testing + key, failed = it.failed - key) }
            val latency = PrivateDnsLatencyTester.measure(hostName)
            _speed.update { current ->
                if (latency == null) {
                    current.copy(testing = current.testing - key, failed = current.failed + key)
                } else {
                    current.copy(
                        testing = current.testing - key,
                        latencies = current.latencies + (key to latency),
                        failed = current.failed - key
                    )
                }
            }
        }
    }

    fun onTestAllSpeeds() {
        if (_speed.value.testingAll) return
        val hosts = catalogRepository.directory.value.dotHosts
            .map { it.host }
            .distinct()
        if (hosts.isEmpty()) return
        val keys = hosts.mapTo(mutableSetOf()) { it.lowercase() }

        viewModelScope.launch {
            _speed.update {
                it.copy(
                    testingAll = true,
                    testing = it.testing + keys,
                    failed = it.failed - keys,
                    latencies = it.latencies - keys
                )
            }
            PrivateDnsLatencyTester.measureAll(hosts) { host, latency ->
                val key = host.lowercase()
                _speed.update { current ->
                    if (latency == null) {
                        current.copy(testing = current.testing - key, failed = current.failed + key)
                    } else {
                        current.copy(
                            testing = current.testing - key,
                            latencies = current.latencies + (key to latency),
                            failed = current.failed - key
                        )
                    }
                }
            }
            _speed.update { it.copy(testingAll = false, testing = it.testing - keys) }
            _sortFastest.value = true
            _messages.emit(
                getApplication<Application>().getString(R.string.private_dns_speed_test_done)
            )
        }
    }

    /** Runs a compact connectivity / DNS / DoT / system check for the overview card. */
    fun onRunHealthCheck() {
        if (_health.value.running) return
        viewModelScope.launch {
            _health.value = HealthCheckState(
                running = true,
                rows = defaultHealthRows().map { it.copy(status = HealthStatus.RUNNING) }
            )

            val protocol = appPrefs.dnsProtocol.first()
            val upstream = appPrefs.upstreamDns.first()
            val selectedHost = upstream.takeIf {
                protocol == DnsProtocol.DOT && PrivateDnsHostnames.isValid(upstream)
            }

            updateHealth("internet", PrivateDnsHealthChecker.tcpConnect("1.1.1.1", 443))
            updateHealth("dns", PrivateDnsHealthChecker.resolve("example.com"))
            updateHealth(
                "dot",
                selectedHost?.let { PrivateDnsLatencyTester.measure(it) },
                skip = selectedHost == null
            )

            refreshSystemState()
            val system = _system.value
            _health.update { current ->
                current.copy(
                    running = false,
                    rows = current.rows.map { row ->
                        if (row.id != "system") row
                        else row.copy(
                            status = if (system.mode == SystemPrivateDnsMode.UNKNOWN) {
                                HealthStatus.SKIP
                            } else {
                                HealthStatus.OK
                            }
                        )
                    }
                )
            }
        }
    }

    private fun updateHealth(id: String, latencyMs: Long?, skip: Boolean = false) {
        _health.update { current ->
            current.copy(
                rows = current.rows.map { row ->
                    if (row.id != id) row
                    else row.copy(
                        status = when {
                            skip -> HealthStatus.SKIP
                            latencyMs != null -> HealthStatus.OK
                            else -> HealthStatus.FAIL
                        },
                        latencyMs = latencyMs
                    )
                }
            )
        }
    }

    private fun applyOff() {
        viewModelScope.launch {
            appPrefs.setDnsProviderId(DnsProviders.SYSTEM.id)
            appPrefs.setDnsProtocol(DnsProtocol.PLAIN)
            appPrefs.setUpstreamDns(DnsProviders.SYSTEM.ipAddress)
            _pendingMode.value = null
            _hostInput.value = DnsProviders.SYSTEM.ipAddress
            _hostError.value = false
            ServiceController.requestRestart(getApplication<Application>())
            _messages.emit(getApplication<Application>().getString(R.string.private_dns_off_applied))
        }
    }

    private fun applyAutomatic() {
        viewModelScope.launch {
            applyHost(PrivateDnsCatalog.AUTOMATIC_HOST, announce = false)
            _pendingMode.value = null
            _hostInput.value = PrivateDnsCatalog.AUTOMATIC_HOST
            _hostError.value = false
            _messages.emit(getApplication<Application>().getString(R.string.private_dns_automatic_applied))
        }
    }

    private suspend fun applyHost(host: String, announce: Boolean) {
        appPrefs.setDnsProviderId(AppPreferences.CUSTOM_DNS_PROVIDER_ID)
        appPrefs.setDnsProtocol(DnsProtocol.DOT)
        appPrefs.setUpstreamDns(host)

        // DoT only needs the hostname. Do not touch the stored DoH URL here so a
        // later switch back to the DNS Server screen keeps working exactly as before.
        ServiceController.requestRestart(getApplication<Application>())

        if (announce) {
            _messages.emit(getApplication<Application>().getString(R.string.private_dns_applied, host))
        }
    }
}

private fun filterProviders(
    providers: List<PrivateDnsProvider>,
    query: String,
    filter: PrivateDnsFilter
): List<PrivateDnsProvider> {
    val needle = query.trim().lowercase()
    return providers.mapNotNull { provider ->
        val hosts = provider.hosts.filter { host ->
            val matchesFilter = when (filter) {
                PrivateDnsFilter.ENCRYPTED -> host.supportsDot
                else -> filter.tag == null || host.filters.contains(filter.tag)
            }
            val matchesQuery = needle.isEmpty() ||
                provider.name.lowercase().contains(needle) ||
                host.host.lowercase().contains(needle) ||
                host.label.lowercase().contains(needle) ||
                host.region.lowercase().contains(needle) ||
                host.notes.orEmpty().lowercase().contains(needle) ||
                host.ipv4.any { it.contains(needle) }
            matchesFilter && matchesQuery
        }
        if (hosts.isEmpty()) null else provider.copy(hosts = hosts)
    }
}

/**
 * "Fastest first" flattens the directory to one card per hostname and orders it
 * by the measured handshake time. Untested rows stay above failed ones.
 */
private fun buildServers(
    providers: List<PrivateDnsProvider>,
    enabled: Boolean,
    speed: SpeedTestState,
    filter: PrivateDnsFilter = PrivateDnsFilter.ALL
): List<PrivateDnsServer> {
    val servers = providers.flatMap { provider ->
        provider.hosts.map { PrivateDnsServer(provider, it) }
    }
    if (!enabled || (speed.latencies.isEmpty() && speed.failed.isEmpty())) {
        // Field-tested ad-blocking order: ControlD and AdGuard remove the most
        // in-app ads, then the community OISD lists and Mullvad.
        return if (filter == PrivateDnsFilter.ADS) {
            servers.sortedWith(
                compareBy(
                    { AD_BLOCKING_PICK_ORDER.indexOf(it.host.host.lowercase()).let { rank -> if (rank < 0) 99 else rank } },
                    { it.provider.name.lowercase() },
                    { it.host.host.lowercase() }
                )
            )
        } else {
            servers
        }
    }

    fun rank(server: PrivateDnsServer): Long {
        val key = server.host.host.lowercase()
        speed.latencies[key]?.let { return it }
        return if (speed.failed.contains(key)) Long.MAX_VALUE else Long.MAX_VALUE - 1
    }

    return servers.sortedWith(
        compareBy({ rank(it) }, { it.provider.name.lowercase() }, { it.host.host.lowercase() })
    )
}

/** Ad-blocking resolvers ordered by how well they removed in-app ads in real tests. */
private val AD_BLOCKING_PICK_ORDER = listOf(
    "dns.adguard-dns.com",
    "p2.freedns.controld.com",
    "dns.adguard.com",
    "x-oisd.freedns.controld.com",
    "x-oisd-basic.freedns.controld.com",
    "adblock.doh.mullvad.net",
    "dnsforge.de"
)
