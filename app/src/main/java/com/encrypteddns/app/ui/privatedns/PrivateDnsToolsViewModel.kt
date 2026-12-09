package com.encrypteddns.app.ui.privatedns

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.encrypteddns.app.R
import com.encrypteddns.app.data.dao.DnsLogDao
import com.encrypteddns.app.data.dao.FilterListDao
import com.encrypteddns.app.data.datastore.AppPreferences
import com.encrypteddns.app.data.entities.DnsLogEntry
import com.encrypteddns.app.data.entities.DnsProtocol
import com.encrypteddns.app.data.entities.FilterList
import com.encrypteddns.app.data.repository.FilterListRepository
import com.encrypteddns.app.data.repository.PrivateDnsCatalogRepository
import com.encrypteddns.app.data.repository.PrivateDnsDirectory
import com.encrypteddns.app.service.AdBlockVpnService
import com.encrypteddns.app.service.RootProxyService
import com.encrypteddns.app.service.ServiceController
import com.encrypteddns.app.service.VpnState
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Calendar

/* ------------------------------------------------------------------ */
/* Activity                                                            */
/* ------------------------------------------------------------------ */

enum class ActivityFilter { ALL, BLOCKED, ALLOWED, SECURITY }

data class ActivityCounters(
    val total: Int = 0,
    val blocked: Int = 0,
    val security: Int = 0,
    val apps: Int = 0
) {
    val allowed: Int get() = (total - blocked).coerceAtLeast(0)
}

data class ActivityUiState(
    val counters: ActivityCounters = ActivityCounters(),
    val entries: List<DnsLogEntry> = emptyList(),
    val filter: ActivityFilter = ActivityFilter.ALL
)

/* ------------------------------------------------------------------ */
/* Diagnostics                                                         */
/* ------------------------------------------------------------------ */

enum class CheckStatus { PENDING, RUNNING, OK, WARN, FAIL }

data class DiagnosticCheck(
    val id: String,
    val status: CheckStatus = CheckStatus.PENDING,
    val latencyMs: Long? = null
)

data class DiagnosticsState(
    val running: Boolean = false,
    val checks: List<DiagnosticCheck> = defaultDiagnosticChecks(),
    /** 0 = no interference detected, 100 = severely degraded. Null until a run finishes. */
    val interference: Int? = null,
    val vpnRunning: Boolean = false,
    val lastRun: Long = 0L
)

fun defaultDiagnosticChecks(): List<DiagnosticCheck> = listOf(
    DiagnosticCheck("internet"),
    DiagnosticCheck("dns"),
    DiagnosticCheck("dot"),
    DiagnosticCheck("vpn"),
    DiagnosticCheck("system"),
    DiagnosticCheck("blocklist")
)

/**
 * Turns the individual check results into a single 0-100 "interference" figure.
 * Anything above zero points at a concrete failing row in the UI, so the score
 * never becomes a mystery number.
 */
object DnsInterferenceScore {

    fun compute(checks: List<DiagnosticCheck>): Int {
        val rows = checks.associateBy { it.id }
        var score = 0

        fun penalty(id: String, fail: Int, warn: Int = 0) {
            when (rows[id]?.status) {
                CheckStatus.FAIL -> score += fail
                CheckStatus.WARN -> score += warn
                else -> Unit
            }
        }

        penalty("internet", fail = 30, warn = 10)
        penalty("dns", fail = 30, warn = 10)
        penalty("dot", fail = 20, warn = 8)
        penalty("vpn", fail = 10)
        penalty("blocklist", fail = 5, warn = 5)
        penalty("system", fail = 5, warn = 5)
        return score.coerceIn(0, 100)
    }

    fun verdictKey(score: Int): String = when {
        score <= 15 -> "clean"
        score <= 45 -> "minor"
        else -> "high"
    }
}

/* ------------------------------------------------------------------ */
/* AutoFix                                                             */
/* ------------------------------------------------------------------ */

enum class AutoFixStepState { PENDING, RUNNING, DONE, FAILED, SKIPPED }

data class AutoFixStep(
    val id: String,
    val state: AutoFixStepState = AutoFixStepState.PENDING,
    val detail: String? = null
)

data class AutoFixAttempt(
    val host: String,
    val provider: String,
    val latencyMs: Long?
)

data class AutoFixState(
    val running: Boolean = false,
    val steps: List<AutoFixStep> = defaultAutoFixSteps(),
    val attempts: List<AutoFixAttempt> = emptyList(),
    val appliedHost: String? = null,
    val appliedLatencyMs: Long? = null,
    val finished: Boolean = false,
    val success: Boolean = false
)

fun defaultAutoFixSteps(): List<AutoFixStep> = listOf(
    AutoFixStep("internet"),
    AutoFixStep("scan"),
    AutoFixStep("choose"),
    AutoFixStep("apply"),
    AutoFixStep("verify"),
    AutoFixStep("protect")
)

/** Provider order used when AutoFix has no previous speed measurements to reuse. */
internal val AUTOFIX_PRIORITY = listOf(
    "cloudflare",
    "google",
    "quad9",
    "adguard",
    "controld",
    "mullvad",
    "nextdns",
    "kahfguard",
    "cleanbrowsing",
    "dnssb"
)

internal fun autoFixCandidates(
    directory: PrivateDnsDirectory,
    currentHost: String?,
    limit: Int = 8
): List<PrivateDnsServer> {
    val hostsByName = directory.providers
        .flatMap { provider -> provider.hosts.map { PrivateDnsServer(provider, it) } }
        .filter { it.host.supportsDot }
        .distinctBy { it.host.host.lowercase() }
        .associateBy { it.host.host.lowercase() }

    val picked = ArrayList<PrivateDnsServer>(limit)
    currentHost?.let { saved ->
        hostsByName[saved.lowercase()]?.let { picked.add(it) }
    }

    for (providerId in AUTOFIX_PRIORITY) {
        if (picked.size >= limit) break
        val provider = directory.providers.firstOrNull { it.id == providerId } ?: continue
        val host = provider.hosts.firstOrNull { it.supportsDot } ?: continue
        if (picked.none { it.host.host.equals(host.host, ignoreCase = true) }) {
            picked.add(PrivateDnsServer(provider, host))
        }
    }

    if (picked.size < limit) {
        for (server in hostsByName.values) {
            if (picked.size >= limit) break
            if (picked.none { it.host.host.equals(server.host.host, ignoreCase = true) }) {
                picked.add(server)
            }
        }
    }
    return picked
}

/* ------------------------------------------------------------------ */
/* Protection                                                          */
/* ------------------------------------------------------------------ */

data class ProtectionGroup(
    val id: String,
    val lists: List<FilterList>,
    val enabledCount: Int,
    val domainCount: Long
) {
    val isOn: Boolean get() = lists.isNotEmpty() && enabledCount == lists.size
    val isPartlyOn: Boolean get() = enabledCount in 1 until lists.size
}

data class ProtectionUiState(
    val groups: List<ProtectionGroup> = emptyList(),
    val enabledCount: Int = 0,
    val totalCount: Int = 0,
    val domainCount: Long = 0,
    val securityEnabled: Int = 0,
    val securityTotal: Int = 0
)

internal fun protectionGroupId(category: String): String = when (category.lowercase()) {
    "security" -> "security"
    "ads", "ad", "adblock" -> "ads"
    "privacy" -> "privacy"
    "social" -> "social"
    "regional" -> "regional"
    "annoyances" -> "annoyances"
    else -> "other"
}

private val PROTECTION_GROUP_ORDER = listOf(
    "security", "ads", "privacy", "social", "annoyances", "regional", "other"
)

private val RECOMMENDED_GROUPS = setOf("security", "ads")

/* ------------------------------------------------------------------ */
/* ViewModel                                                           */
/* ------------------------------------------------------------------ */

enum class DnsDashboardTab { SERVERS, DIAGNOSTICS, ACTIVITY, PROTECTION }

class PrivateDnsToolsViewModel(
    private val appPrefs: AppPreferences,
    private val dnsLogDao: DnsLogDao,
    private val filterListDao: FilterListDao,
    private val filterListRepository: FilterListRepository,
    private val catalogRepository: PrivateDnsCatalogRepository,
    application: Application
) : AndroidViewModel(application) {

    private val todayStart: Long = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    private val _tab = MutableStateFlow(DnsDashboardTab.SERVERS)
    val tab: StateFlow<DnsDashboardTab> = _tab.asStateFlow()

    private val _activityFilter = MutableStateFlow(ActivityFilter.ALL)
    val activityFilter: StateFlow<ActivityFilter> = _activityFilter.asStateFlow()

    private val _diagnostics = MutableStateFlow(DiagnosticsState())
    val diagnostics: StateFlow<DiagnosticsState> = _diagnostics.asStateFlow()

    private val _autoFix = MutableStateFlow(AutoFixState())
    val autoFix: StateFlow<AutoFixState> = _autoFix.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 1)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    init {
        viewModelScope.launch {
            val allowInStore = appPrefs.filter.storeUseDefaultFilters.firstOrNull() == true
            filterListRepository.seedDefaultsIfNeeded(allowInStore = allowInStore)
        }
    }

    /** True when either the VPN engine or the root proxy tunnel is currently up. */
    val vpnRunning: StateFlow<Boolean> = combine(
        AdBlockVpnService.state,
        RootProxyService.state
    ) { vpn, root ->
        vpn == VpnState.RUNNING || root == VpnState.RUNNING
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    val activity: StateFlow<ActivityUiState> = combine(
        combine(
            dnsLogDao.getTotalSince(todayStart),
            dnsLogDao.getBlockedSince(todayStart),
            dnsLogDao.getSecurityBlockedSince(todayStart),
            dnsLogDao.getUniqueAppsSince(todayStart)
        ) { total, blocked, security, apps ->
            ActivityCounters(total = total, blocked = blocked, security = security, apps = apps)
        },
        dnsLogDao.getRecentLogs(300),
        _activityFilter
    ) { counters, logs, filter ->
        ActivityUiState(
            counters = counters,
            entries = logs.filter { matchesActivityFilter(it, filter) },
            filter = filter
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ActivityUiState())

    val protection: StateFlow<ProtectionUiState> = filterListDao.getAll()
        .map { lists -> buildProtectionState(lists) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ProtectionUiState())

    fun selectTab(tab: DnsDashboardTab) {
        _tab.value = tab
    }

    fun setActivityFilter(filter: ActivityFilter) {
        _activityFilter.value = filter
    }

    fun toggleProtectionList(list: FilterList) {
        viewModelScope.launch {
            filterListDao.setEnabled(list.id, !list.isEnabled)
            afterProtectionChange()
        }
    }

    fun setProtectionGroupEnabled(group: ProtectionGroup, enabled: Boolean) {
        viewModelScope.launch {
            group.lists.forEach { list ->
                if (list.isEnabled != enabled) filterListDao.setEnabled(list.id, enabled)
            }
            afterProtectionChange()
        }
    }

    /** Enables the security and ad groups only, leaving huge regional packs off by default. */
    fun applyRecommendedProtection() {
        viewModelScope.launch {
            filterListDao.getAllSync().forEach { list ->
                val enabled = protectionGroupId(list.category) in RECOMMENDED_GROUPS
                if (list.isEnabled != enabled) filterListDao.setEnabled(list.id, enabled)
            }
            afterProtectionChange()
        }
    }

    fun disableAllProtection() {
        viewModelScope.launch {
            filterListDao.getAllSync()
                .filter { it.isEnabled }
                .forEach { filterListDao.setEnabled(it.id, false) }
            afterProtectionChange()
        }
    }

    private suspend fun afterProtectionChange() {
        filterListRepository.loadAllEnabledFilters()
        ServiceController.requestRestart(getApplication<Application>())
    }

    /* ---------------------------- diagnostics ---------------------------- */

    fun runDiagnostics() {
        if (_diagnostics.value.running) return
        viewModelScope.launch {
            _diagnostics.update {
                it.copy(
                    running = true,
                    interference = null,
                    checks = defaultDiagnosticChecks().map { check ->
                        check.copy(status = CheckStatus.RUNNING)
                    }
                )
            }

            val internet = PrivateDnsHealthChecker.tcpConnect("1.1.1.1", 443)
            setCheck("internet", statusForLatency(internet, warnAboveMs = 400), internet)

            val dns = PrivateDnsHealthChecker.resolve("example.com")
            setCheck("dns", statusForLatency(dns, warnAboveMs = 400), dns)

            val protocol = appPrefs.dnsProtocol.first()
            val upstream = appPrefs.upstreamDns.first()
            val dotHost = if (protocol == DnsProtocol.DOT && PrivateDnsHostnames.isValid(upstream)) {
                upstream
            } else {
                com.encrypteddns.app.data.entities.PrivateDnsCatalog.AUTOMATIC_HOST
            }
            val dot = PrivateDnsLatencyTester.measure(dotHost)
            setCheck("dot", statusForLatency(dot, warnAboveMs = 250), dot)

            val running = vpnRunning.value
            setCheck("vpn", if (running) CheckStatus.OK else CheckStatus.FAIL)

            val system = PrivateDnsSystem.read(getApplication())
            setCheck(
                "system",
                // The app resolves through its own tunnel, so Android's system
                // Private DNS being off is a normal configuration, not a fault.
                when (system.mode) {
                    SystemPrivateDnsMode.UNKNOWN -> CheckStatus.WARN
                    else -> CheckStatus.OK
                }
            )

            val enabledLists = filterListDao.getAllSync().count { it.isEnabled }
            setCheck(
                "blocklist",
                if (enabledLists > 0) CheckStatus.OK else CheckStatus.WARN
            )

            val checks = _diagnostics.value.checks
            _diagnostics.update {
                it.copy(
                    running = false,
                    checks = checks,
                    interference = DnsInterferenceScore.compute(checks),
                    lastRun = System.currentTimeMillis()
                )
            }
        }
    }

    private fun setCheck(id: String, status: CheckStatus, latencyMs: Long? = null) {
        _diagnostics.update { current ->
            current.copy(
                checks = current.checks.map { check ->
                    if (check.id == id) check.copy(status = status, latencyMs = latencyMs) else check
                }
            )
        }
    }

    private fun statusForLatency(latencyMs: Long?, warnAboveMs: Long): CheckStatus = when {
        latencyMs == null -> CheckStatus.FAIL
        latencyMs > warnAboveMs -> CheckStatus.WARN
        else -> CheckStatus.OK
    }

    /* ------------------------------ AutoFix ------------------------------ */

    fun runAutoFix() {
        if (_autoFix.value.running) return
        viewModelScope.launch {
            _autoFix.value = AutoFixState(running = true, steps = defaultAutoFixSteps())
            val app = getApplication<Application>()

            setStep("internet", AutoFixStepState.RUNNING)
            val internet = PrivateDnsHealthChecker.tcpConnect("1.1.1.1", 443)
            if (internet == null) {
                setStep("internet", AutoFixStepState.FAILED)
                finishAutoFix(success = false)
                _messages.emit(app.getString(R.string.private_dns_autofix_no_network))
                return@launch
            }
            setStep("internet", AutoFixStepState.DONE, "${internet} ms")

            val directory = catalogRepository.directory.value
            val currentHost = appPrefs.upstreamDns.first().takeIf {
                appPrefs.dnsProtocol.first() == DnsProtocol.DOT
            }
            val candidates = autoFixCandidates(directory, currentHost)
            if (candidates.isEmpty()) {
                setStep("scan", AutoFixStepState.FAILED)
                finishAutoFix(success = false)
                _messages.emit(app.getString(R.string.private_dns_autofix_no_servers))
                return@launch
            }

            setStep("scan", AutoFixStepState.RUNNING, candidates.size.toString())
            val results = java.util.Collections.synchronizedMap(LinkedHashMap<String, Long?>())
            PrivateDnsLatencyTester.measureAll(candidates.map { it.host.host }) { host, latency ->
                results[host.lowercase()] = latency
                val attempts = candidates.map { server ->
                    AutoFixAttempt(
                        host = server.host.host,
                        provider = server.provider.name,
                        latencyMs = results[server.host.host.lowercase()]
                    )
                }
                _autoFix.update { it.copy(attempts = attempts) }
            }
            val reachable = candidates.mapNotNull { server ->
                results[server.host.host.lowercase()]?.let { server to it }
            }
            if (reachable.isEmpty()) {
                setStep("scan", AutoFixStepState.FAILED)
                finishAutoFix(success = false)
                _messages.emit(app.getString(R.string.private_dns_autofix_all_failed))
                return@launch
            }
            setStep("scan", AutoFixStepState.DONE, "${reachable.size}/${candidates.size}")

            val (bestServer, bestLatency) = reachable.minBy { it.second }
            val bestHost = bestServer.host.host
            setStep("choose", AutoFixStepState.DONE, "$bestHost · $bestLatency ms")

            setStep("apply", AutoFixStepState.RUNNING)
            runCatching {
                appPrefs.setDnsProviderId(AppPreferences.CUSTOM_DNS_PROVIDER_ID)
                appPrefs.setDnsProtocol(DnsProtocol.DOT)
                appPrefs.setUpstreamDns(bestHost)
                ServiceController.requestRestart(app)
            }.onFailure {
                setStep("apply", AutoFixStepState.FAILED)
                finishAutoFix(success = false)
                _messages.emit(app.getString(R.string.private_dns_autofix_apply_failed))
                return@launch
            }
            _autoFix.update {
                it.copy(appliedHost = bestHost, appliedLatencyMs = bestLatency)
            }
            setStep("apply", AutoFixStepState.DONE, bestHost)

            setStep("verify", AutoFixStepState.RUNNING)
            val verified = PrivateDnsLatencyTester.measure(bestHost)
            if (verified == null) {
                setStep("verify", AutoFixStepState.FAILED)
                finishAutoFix(success = false)
                _messages.emit(app.getString(R.string.private_dns_autofix_verify_failed, bestHost))
                return@launch
            }
            setStep("verify", AutoFixStepState.DONE, "$verified ms")

            setStep("protect", AutoFixStepState.RUNNING)
            if (vpnRunning.value) {
                setStep("protect", AutoFixStepState.DONE)
            } else {
                setStep("protect", AutoFixStepState.SKIPPED)
            }

            finishAutoFix(success = true)
            _messages.emit(app.getString(R.string.private_dns_autofix_done, bestHost, verified))
            runDiagnostics()
        }
    }

    private fun setStep(id: String, state: AutoFixStepState, detail: String? = null) {
        _autoFix.update { current ->
            current.copy(
                steps = current.steps.map { step ->
                    if (step.id == id) step.copy(state = state, detail = detail ?: step.detail) else step
                }
            )
        }
    }

    private fun finishAutoFix(success: Boolean) {
        _autoFix.update {
            it.copy(running = false, finished = true, success = success)
        }
    }
}

/* ------------------------------------------------------------------ */
/* Pure helpers                                                        */
/* ------------------------------------------------------------------ */

internal fun matchesActivityFilter(entry: DnsLogEntry, filter: ActivityFilter): Boolean = when (filter) {
    ActivityFilter.ALL -> true
    ActivityFilter.BLOCKED -> entry.isBlocked
    ActivityFilter.ALLOWED -> !entry.isBlocked
    ActivityFilter.SECURITY -> entry.isBlocked && isSecurityBlock(entry)
}

internal fun isSecurityBlock(entry: DnsLogEntry): Boolean {
    val reason = entry.blockedBy.uppercase()
    return reason.contains("SECURITY") || reason.contains("FIREWALL")
}

private fun buildProtectionState(lists: List<FilterList>): ProtectionUiState {
    val groups = lists
        .groupBy { protectionGroupId(it.category) }
        .map { (id, members) ->
            ProtectionGroup(
                id = id,
                lists = members.sortedBy { it.name.lowercase() },
                enabledCount = members.count { it.isEnabled },
                domainCount = members.sumOf { it.domainCount.toLong() }
            )
        }
        .sortedBy { group -> PROTECTION_GROUP_ORDER.indexOf(group.id).let { if (it < 0) 99 else it } }

    val security = groups.firstOrNull { it.id == "security" }
    return ProtectionUiState(
        groups = groups,
        enabledCount = lists.count { it.isEnabled },
        totalCount = lists.size,
        domainCount = lists.filter { it.isEnabled }.sumOf { it.domainCount.toLong() },
        securityEnabled = security?.enabledCount ?: 0,
        securityTotal = security?.lists?.size ?: 0
    )
}
