package com.encrypteddns.app.ui.kahfguard

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.encrypteddns.app.data.dao.DnsLogDao
import com.encrypteddns.app.data.dao.FilterListDao
import com.encrypteddns.app.data.dao.FirewallRuleDao
import com.encrypteddns.app.data.datastore.AppPreferences
import com.encrypteddns.app.data.entities.BedtimeWindow
import com.encrypteddns.app.data.entities.DnsProtocol
import com.encrypteddns.app.data.entities.KahfContentFilter
import com.encrypteddns.app.data.entities.KahfGuardLevel
import com.encrypteddns.app.service.AdBlockVpnService
import com.encrypteddns.app.service.RootProxyService
import com.encrypteddns.app.service.ServiceController
import com.encrypteddns.app.service.VpnState
import com.encrypteddns.app.utils.ParentalPin
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar

data class KahfGuardUiState(
    val level: KahfGuardLevel = KahfGuardLevel.DEFAULT,
    /** Set when the active upstream is one of the Kahf Guard hostnames. */
    val appliedHost: String? = null,
    val protectionOn: Boolean = false,
    val safeSearch: Boolean = true,
    val youtubeRestricted: Boolean = true,
    val blockDohBypass: Boolean = true,
    val pinEnabled: Boolean = false,
    val bedtime: BedtimeWindow = BedtimeWindow(),
    val blockedToday: Int = 0,
    val contentFilters: Map<KahfContentFilter, Boolean> =
        KahfContentFilter.entries.associateWith { false },
    val protectedApps: Int = 0
) {
    val applied: Boolean get() = appliedHost != null
    val activeLevel: KahfGuardLevel? get() = KahfGuardLevel.fromHost(appliedHost)
    val bedtimeActive: Boolean
        get() {
            if (!bedtime.enabled) return false
            val now = Calendar.getInstance()
            return bedtime.isActive(now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE))
        }
}

class KahfGuardViewModel(
    private val appPrefs: AppPreferences,
    private val filterListDao: FilterListDao,
    firewallRuleDao: FirewallRuleDao,
    dnsLogDao: DnsLogDao,
    application: Application
) : AndroidViewModel(application) {

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 1)
    val messages = _messages.asSharedFlow()

    private val todayStart: Long = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    private val protection: StateFlow<Boolean> = combine(
        AdBlockVpnService.state,
        RootProxyService.state
    ) { vpn, root ->
        vpn == VpnState.RUNNING || root == VpnState.RUNNING
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    private val activeDns: Flow<ActiveDns> = combine(
        appPrefs.upstreamDns,
        appPrefs.dnsProtocol,
        appPrefs.safeSearchEnabled,
        appPrefs.youtubeRestrictedMode,
        appPrefs.blockDohBypass
    ) { upstream, protocol, safeSearch, youtube, blockDoh ->
        ActiveDns(upstream, protocol, safeSearch, youtube, blockDoh)
    }

    private val guardPrefs: Flow<GuardPrefs> = combine(
        appPrefs.kahfGuard.level,
        appPrefs.kahfGuard.safeSearch,
        appPrefs.kahfGuard.youtubeRestricted,
        appPrefs.kahfGuard.pinEnabled
    ) { level, _, _, pin ->
        GuardPrefs(level = level, pinEnabled = pin, bedtime = BedtimeWindow())
    }.combine(appPrefs.kahfGuard.bedtime) { prefs, bedtime ->
        prefs.copy(bedtime = bedtime)
    }

    private val contentFilters: Flow<Map<KahfContentFilter, Boolean>> =
        filterListDao.getAll().map { lists ->
            val enabled = lists.filter { it.isEnabled }
                .mapNotNull { KahfContentFilter.fromListName(it.name) }
                .toSet()
            KahfContentFilter.entries.associateWith { it in enabled }
        }

    val state: StateFlow<KahfGuardUiState> = combine(
        activeDns,
        guardPrefs,
        contentFilters,
        combine(protection, dnsLogDao.getBlockedSince(todayStart)) { running, blocked ->
            running to blocked
        },
        firewallRuleDao.getEnabledCount()
    ) { dns, guard, filters, (running, blocked), apps ->
        KahfGuardUiState(
            level = guard.level,
            appliedHost = dns.appliedHost,
            protectionOn = running,
            safeSearch = dns.safeSearch,
            youtubeRestricted = dns.youtubeRestricted,
            blockDohBypass = dns.blockDohBypass,
            pinEnabled = guard.pinEnabled,
            bedtime = guard.bedtime,
            blockedToday = blocked,
            contentFilters = filters,
            protectedApps = apps
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), KahfGuardUiState())

    private data class ActiveDns(
        val upstream: String,
        val protocol: DnsProtocol,
        val safeSearch: Boolean,
        val youtubeRestricted: Boolean,
        val blockDohBypass: Boolean
    ) {
        val appliedHost: String? =
            KahfGuardLevel.fromHost(upstream)?.host?.takeIf { protocol == DnsProtocol.DOT }
    }

    private data class GuardPrefs(
        val level: KahfGuardLevel,
        val pinEnabled: Boolean,
        val bedtime: BedtimeWindow
    )

    /** Applies a Kahf Guard tier as the app's encrypted upstream. */
    fun applyLevel(level: KahfGuardLevel) {
        viewModelScope.launch {
            runCatching {
                appPrefs.kahfGuard.setLevel(level)
                appPrefs.kahfGuard.setSafeSearch(true)
                appPrefs.kahfGuard.setYoutubeRestricted(level.enforcesYouTubeRestricted)
                appPrefs.kahfGuard.setBlockDohBypass(true)
                appPrefs.setDnsProviderId(AppPreferences.CUSTOM_DNS_PROVIDER_ID)
                appPrefs.setDnsProtocol(DnsProtocol.DOT)
                appPrefs.setUpstreamDns(level.host)
                appPrefs.setDohUrl(level.dohUrl)
                appPrefs.setSafeSearchEnabled(true)
                appPrefs.setYoutubeRestrictedMode(level.enforcesYouTubeRestricted)
                appPrefs.setBlockDohBypass(true)
            }.onFailure {
                _messages.emit("Could not apply Kahf Guard. Try again.")
                return@launch
            }
            ServiceController.requestRestart(getApplication())
            _messages.emit("Kahf Guard ${level.id} protection applied")
        }
    }

    fun setSafeSearch(enabled: Boolean) {
        viewModelScope.launch {
            appPrefs.kahfGuard.setSafeSearch(enabled)
            appPrefs.setSafeSearchEnabled(enabled)
            restartIfRunning()
        }
    }

    fun setYoutubeRestricted(enabled: Boolean) {
        viewModelScope.launch {
            appPrefs.kahfGuard.setYoutubeRestricted(enabled)
            appPrefs.setYoutubeRestrictedMode(enabled)
            restartIfRunning()
        }
    }

    fun setBlockDohBypass(enabled: Boolean) {
        viewModelScope.launch {
            appPrefs.kahfGuard.setBlockDohBypass(enabled)
            appPrefs.setBlockDohBypass(enabled)
            restartIfRunning()
        }
    }

    fun setContentFilter(filter: KahfContentFilter, enabled: Boolean) {
        viewModelScope.launch {
            val list = filterListDao.getAllSync()
                .firstOrNull { it.name.equals(filter.listName, ignoreCase = true) }
            if (list == null) {
                _messages.emit("${filter.title} list is not bundled in this build")
                return@launch
            }
            filterListDao.setEnabled(list.id, enabled)
            restartIfRunning()
            _messages.emit(
                if (enabled) "${filter.title} blocked" else "${filter.title} allowed"
            )
        }
    }

    /** One-tap setup: medium tier plus the core family content lists. */
    fun enableFamilyDefaults() {
        viewModelScope.launch {
            applyLevel(KahfGuardLevel.MEDIUM)
            val lists = filterListDao.getAllSync()
            KahfContentFilter.RECOMMENDED.forEach { filter ->
                lists.firstOrNull { it.name.equals(filter.listName, ignoreCase = true) }
                    ?.let { filterListDao.setEnabled(it.id, true) }
            }
            if (!appPrefs.firewallEnabled.first()) appPrefs.setFirewallEnabled(true)
            ServiceController.requestRestart(getApplication())
            _messages.emit("Family protection enabled")
        }
    }

    fun setBedtime(window: BedtimeWindow) {
        viewModelScope.launch {
            appPrefs.kahfGuard.setBedtime(window)
            if (window.enabled && !appPrefs.firewallEnabled.first()) {
                appPrefs.setFirewallEnabled(true)
            }
            restartIfRunning()
            _messages.emit(
                if (window.enabled) {
                    "Bedtime set for ${BedtimeWindow.format(window.startMinute)}–${
                        BedtimeWindow.format(window.endMinute)
                    }"
                } else {
                    "Bedtime paused"
                }
            )
        }
    }

    fun setPin(pin: String) {
        viewModelScope.launch {
            if (!ParentalPin.isValidFormat(pin)) {
                _messages.emit("Use 4–8 digits for the PIN")
                return@launch
            }
            val salt = ParentalPin.newSalt()
            appPrefs.kahfGuard.setPin(true, salt, ParentalPin.hash(pin, salt))
            _messages.emit("Kahf Guard PIN enabled")
        }
    }

    fun removePin(pin: String) {
        viewModelScope.launch {
            if (!verifyPin(pin)) {
                _messages.emit("Wrong PIN")
                return@launch
            }
            appPrefs.kahfGuard.clearPin()
            _messages.emit("PIN removed")
        }
    }

    suspend fun verifyPin(pin: String): Boolean {
        val snapshot = appPrefs.kahfGuard.snapshot()
        if (!snapshot.pinEnabled) return true
        return ParentalPin.verify(pin, snapshot.pinSalt, snapshot.pinHash)
    }

    private fun restartIfRunning() {
        if (protection.value) ServiceController.requestRestart(getApplication())
    }
}
