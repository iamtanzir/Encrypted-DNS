package com.encrypteddns.app.ui.privatedns

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.encrypteddns.app.R
import com.encrypteddns.app.data.datastore.AppPreferences
import com.encrypteddns.app.data.entities.DnsProtocol
import com.encrypteddns.app.data.entities.DnsProviders
import com.encrypteddns.app.data.entities.PrivateDnsCatalog
import com.encrypteddns.app.data.entities.PrivateDnsMode
import com.encrypteddns.app.data.entities.PrivateDnsProvider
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
import kotlinx.coroutines.launch

enum class PrivateDnsFilter(val tag: String?) {
    ALL(null),
    NONE("none"),
    ADS("ads"),
    FAMILY("adult"),
    MALWARE("malware")
}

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
    val providers: List<PrivateDnsProvider> = PrivateDnsCatalog.providers,
    val dotHostCount: Int = PrivateDnsCatalog.dotHosts.size
) {
    val savedHost: String? = if (protocol == DnsProtocol.DOT) upstream else null
}

class PrivateDnsViewModel(
    private val appPrefs: AppPreferences,
    application: Application
) : AndroidViewModel(application) {

    private val _pendingMode = MutableStateFlow<PrivateDnsMode?>(null)
    private val _hostInput = MutableStateFlow("")
    private val _hostError = MutableStateFlow(false)
    private val _query = MutableStateFlow("")
    private val _filter = MutableStateFlow(PrivateDnsFilter.ALL)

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
    }

    val state: StateFlow<PrivateDnsUiState> = combine(
        appPrefs.dnsProtocol,
        appPrefs.upstreamDns,
        _pendingMode,
        _hostInput,
        _hostError,
        _query,
        _filter
    ) { args: Array<Any?> ->
        val protocol = args[0] as DnsProtocol
        val upstream = args[1] as String
        val pending = args[2] as PrivateDnsMode?
        val hostInput = args[3] as String
        val hostError = args[4] as Boolean
        val query = args[5] as String
        val filter = args[6] as PrivateDnsFilter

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
            providers = filterProviders(query, filter)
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

private fun filterProviders(query: String, filter: PrivateDnsFilter): List<PrivateDnsProvider> {
    val needle = query.trim().lowercase()
    return PrivateDnsCatalog.providers.mapNotNull { provider ->
        val hosts = provider.hosts.filter { host ->
            val matchesFilter = filter.tag == null || host.filters.contains(filter.tag)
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
