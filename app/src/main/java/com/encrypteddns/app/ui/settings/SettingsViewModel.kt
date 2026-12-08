package com.encrypteddns.app.ui.settings

import android.app.Application
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.encrypteddns.app.R
import com.encrypteddns.app.data.dao.CustomDnsRuleDao
import com.encrypteddns.app.data.dao.DnsLogDao
import com.encrypteddns.app.data.dao.FilterListDao
import com.encrypteddns.app.data.dao.FirewallRuleDao
import com.encrypteddns.app.data.dao.WhitelistDomainDao
import com.encrypteddns.app.data.datastore.AppPreferences
import com.encrypteddns.app.data.entities.CustomDnsRule
import com.encrypteddns.app.data.entities.FilterList
import com.encrypteddns.app.data.entities.FilterListBackup
import com.encrypteddns.app.data.entities.FirewallRule
import com.encrypteddns.app.data.entities.FirewallRuleBackup
import com.encrypteddns.app.data.entities.PrivateDnsCatalog
import com.encrypteddns.app.data.entities.PrivateDnsMode
import com.encrypteddns.app.data.entities.RuleType
import com.encrypteddns.app.data.entities.SettingsBackup
import com.encrypteddns.app.data.entities.WhitelistDomain
import com.encrypteddns.app.data.repository.FilterListRepository
import com.encrypteddns.app.service.AdBlockVpnService
import com.encrypteddns.app.service.ServiceController
import com.encrypteddns.app.ui.event.UiEvent
import com.encrypteddns.app.ui.event.toast
import com.encrypteddns.app.utils.CustomRuleParser
import com.encrypteddns.app.worker.DailySummaryScheduler
import com.encrypteddns.app.worker.FilterUpdateScheduler
import com.encrypteddns.app.service.IptablesManager
import com.encrypteddns.app.service.RootProxyService
import com.encrypteddns.app.utils.CrashReportingManager
import com.encrypteddns.app.utils.ExportHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val appPrefs: AppPreferences,
    private val filterRepo: FilterListRepository,
    private val dnsLogDao: DnsLogDao,
    private val whitelistDomainDao: WhitelistDomainDao,
    private val filterListDao: FilterListDao,
    private val customDnsRuleDao: CustomDnsRuleDao,
    private val firewallRuleDao: FirewallRuleDao,
    private val backupManager: com.encrypteddns.app.utils.SettingsBackupManager? = null,
    application: Application,
) : AndroidViewModel(application) {

    val autoReconnect: StateFlow<Boolean> = appPrefs.autoReconnect
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val filterLists: StateFlow<List<FilterList>> = filterListDao.getAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val crashReportingEnabled: StateFlow<Boolean> = appPrefs.crashReportingEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val diagnosticLoggingEnabled: StateFlow<Boolean> = appPrefs.diagnosticLoggingEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val hideFromRecents: StateFlow<Boolean> = appPrefs.hideFromRecents
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val autoUpdateEnabled: StateFlow<Boolean> = appPrefs.autoUpdateEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val autoUpdateFrequency: StateFlow<String> = appPrefs.autoUpdateFrequency
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            AppPreferences.UPDATE_FREQUENCY_24H
        )

    val autoUpdateWifiOnly: StateFlow<Boolean> = appPrefs.autoUpdateWifiOnly
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val autoUpdateNotification: StateFlow<String> = appPrefs.autoUpdateNotification
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            AppPreferences.NOTIFICATION_NORMAL
        )

    val filterBuildMode: StateFlow<String> = appPrefs.filterBuildMode
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            AppPreferences.BUILD_MODE_ONLINE
        )

    val dnsResponseType: StateFlow<String> = appPrefs.dnsResponseType
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            AppPreferences.DNS_RESPONSE_CUSTOM_IP
        )

    val safeSearchEnabled: StateFlow<Boolean> = appPrefs.safeSearchEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)


    val youtubeRestrictedMode: StateFlow<Boolean> = appPrefs.youtubeRestrictedMode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val dailySummaryEnabled: StateFlow<Boolean> = appPrefs.dailySummaryEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val milestoneNotificationsEnabled: StateFlow<Boolean> = appPrefs.milestoneNotificationsEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val homeTipsEnabled: StateFlow<Boolean> = appPrefs.homeTipsEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val logRetentionDays: StateFlow<Int> = appPrefs.logRetentionDays
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val updateChannel: StateFlow<com.encrypteddns.app.update.UpdateChannel> = appPrefs.updateChannel
        .map { stored ->
            if (stored != null) {
                com.encrypteddns.app.update.UpdateChannel.fromId(stored)
            } else {
                com.encrypteddns.app.update.UpdateChannel.fromVersionName(com.encrypteddns.app.BuildConfig.VERSION_NAME)
            }
        }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            com.encrypteddns.app.update.UpdateChannel.fromVersionName(com.encrypteddns.app.BuildConfig.VERSION_NAME)
        )

    val upstreamDns: StateFlow<String> = kotlinx.coroutines.flow.combine(
        appPrefs.dnsProviderId,
        appPrefs.upstreamDns
    ) { id, upstream ->
        if (id == AppPreferences.CUSTOM_DNS_PROVIDER_ID) {
            upstream
        } else {
            com.encrypteddns.app.data.entities.DnsProviders.getById(id ?: "")?.name ?: upstream
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppPreferences.DEFAULT_UPSTREAM_DNS)

    /** Raw upstream value (hostname or IP) used by the Private DNS status row. */
    val privateDnsHost: StateFlow<String> = appPrefs.upstreamDns
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppPreferences.DEFAULT_UPSTREAM_DNS)

    val privateDnsMode: StateFlow<PrivateDnsMode> = kotlinx.coroutines.flow.combine(
        appPrefs.dnsProtocol,
        appPrefs.upstreamDns
    ) { protocol, upstream ->
        PrivateDnsCatalog.modeOf(protocol, upstream)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), PrivateDnsMode.OFF)


    val routingMode: StateFlow<String> = appPrefs.routingMode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppPreferences.ROUTING_MODE_DIRECT)

    val excludeLan: StateFlow<Boolean> = appPrefs.excludeLan
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    private val _events = MutableSharedFlow<UiEvent>(extraBufferCapacity = 1)
    val events: SharedFlow<UiEvent> = _events.asSharedFlow()

    init {
        viewModelScope.launch {
            filterRepo.seedDefaultsIfNeeded()
        }
    }

    fun setAutoReconnect(enabled: Boolean) {
        viewModelScope.launch { appPrefs.setAutoReconnect(enabled) }
    }

    fun setCrashReportingEnabled(enabled: Boolean) {
        viewModelScope.launch {
            appPrefs.setCrashReportingEnabled(enabled)
            CrashReportingManager.setEnabled(getApplication(), enabled)
        }
    }

    fun setDiagnosticLoggingEnabled(enabled: Boolean) {
        viewModelScope.launch {
            appPrefs.setDiagnosticLoggingEnabled(enabled)
            com.encrypteddns.app.utils.FileLoggingTree.setEnabled(getApplication(), enabled)
        }
    }

    fun setHideFromRecents(enabled: Boolean) {
        viewModelScope.launch { appPrefs.setHideFromRecents(enabled) }
    }


    fun setExcludeLan(enabled: Boolean) {
        viewModelScope.launch {
            appPrefs.setExcludeLan(enabled)
            requestVpnRestart()
        }
    }

    fun setRoutingModeEnabled(enabled: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            if (enabled) {
                if (IptablesManager.isRootAvailable()) {
                    applyRoutingMode(AppPreferences.ROUTING_MODE_ROOT)
                } else {
                    _events.toast(R.string.root_not_available)
                }
            } else {
                applyRoutingMode(AppPreferences.ROUTING_MODE_DIRECT)
            }
        }
    }

    private suspend fun applyRoutingMode(mode: String) {
        val oldMode = appPrefs.routingMode.first()
        if (oldMode == mode) return

        appPrefs.setRoutingMode(mode)
        val context = getApplication<Application>().applicationContext

        val isRoot = mode == AppPreferences.ROUTING_MODE_ROOT

        if (AdBlockVpnService.isRunning || RootProxyService.isRunning) {
            if (isRoot) {
                val stopIntent = Intent(context, AdBlockVpnService::class.java).apply {
                    action = AdBlockVpnService.ACTION_STOP
                }
                context.startService(stopIntent)
                delay(800)
                RootProxyService.start(context)
            } else {
                RootProxyService.stop(context)
                delay(800)
                val startIntent = Intent(context, AdBlockVpnService::class.java).apply {
                    action = AdBlockVpnService.ACTION_START
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(startIntent)
                } else {
                    context.startService(startIntent)
                }
            }
        }
    }

    private suspend fun scheduleUpdates() {
        val context = getApplication<Application>().applicationContext
        FilterUpdateScheduler.scheduleFilterUpdate(context, appPrefs)
        com.encrypteddns.app.worker.ConfigUpdateScheduler.scheduleConfigUpdate(context, appPrefs)
    }

    fun setAutoUpdateEnabled(enabled: Boolean) {
        viewModelScope.launch {
            appPrefs.setAutoUpdateEnabled(enabled)
            scheduleUpdates()
        }
    }

    fun setAutoUpdateFrequency(frequency: String) {
        viewModelScope.launch {
            appPrefs.setAutoUpdateFrequency(frequency)
            scheduleUpdates()
        }
    }

    fun setAutoUpdateWifiOnly(wifiOnly: Boolean) {
        viewModelScope.launch {
            appPrefs.setAutoUpdateWifiOnly(wifiOnly)
            scheduleUpdates()
        }
    }

    fun setAutoUpdateNotification(notificationType: String) {
        viewModelScope.launch {
            appPrefs.setAutoUpdateNotification(notificationType)
        }
    }

    fun setFilterBuildMode(mode: String) {
        viewModelScope.launch {
            appPrefs.setFilterBuildMode(mode)
        }
    }

    fun setDnsResponseType(responseType: String) {
        viewModelScope.launch {
            appPrefs.setDnsResponseType(responseType)
            requestVpnRestart()
        }
    }

    fun setSafeSearchEnabled(enabled: Boolean) {
        viewModelScope.launch {
            appPrefs.setSafeSearchEnabled(enabled)
            requestVpnRestart()
        }
    }


    fun setYoutubeRestrictedMode(enabled: Boolean) {
        viewModelScope.launch {
            appPrefs.setYoutubeRestrictedMode(enabled)
            requestVpnRestart()
        }
    }

    fun setDailySummaryEnabled(enabled: Boolean) {
        viewModelScope.launch {
            appPrefs.setDailySummaryEnabled(enabled)
            if (enabled) {
                DailySummaryScheduler.scheduleDailySummary(
                    getApplication<Application>().applicationContext
                )
            } else {
                DailySummaryScheduler.cancelDailySummary(
                    getApplication<Application>().applicationContext
                )
            }
        }
    }

    fun setMilestoneNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            appPrefs.setMilestoneNotificationsEnabled(enabled)
        }
    }

    fun setHomeTipsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            appPrefs.setHomeTipsEnabled(enabled)
        }
    }

    fun clearLogs() {
        viewModelScope.launch {
            dnsLogDao.clearAll()
            _events.toast(R.string.filter_log_cleared)
        }
    }

    fun setLogRetentionDays(days: Int) {
        viewModelScope.launch {
            appPrefs.setLogRetentionDays(days)
            val context = getApplication<Application>().applicationContext
            com.encrypteddns.app.worker.LogCleanupWorker.syncSchedule(context, days)
            if (days > 0) {
                val cutoff = System.currentTimeMillis() - (days.toLong() * com.encrypteddns.app.worker.LogCleanupWorker.MILLIS_PER_DAY)
                dnsLogDao.deleteLogsOlderThan(cutoff)
            }
        }
    }

    fun setUpdateChannel(channel: com.encrypteddns.app.update.UpdateChannel) {
        viewModelScope.launch {
            appPrefs.setUpdateChannel(channel.id)
        }
    }

    fun resetSettings() {
        viewModelScope.launch {
            val context = getApplication<Application>().applicationContext
            val wasRoot = RootProxyService.isRunning

            appPrefs.resetSettings()

            if (wasRoot) {
                RootProxyService.stop(context)
                delay(800)
                if (appPrefs.vpnEnabled.first()) {
                    val startIntent = Intent(context, AdBlockVpnService::class.java).apply {
                        action = AdBlockVpnService.ACTION_START
                    }
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        context.startForegroundService(startIntent)
                    } else {
                        context.startService(startIntent)
                    }
                }
            } else {
                requestVpnRestart()
            }

            scheduleUpdates()
            DailySummaryScheduler.scheduleDailySummary(context)
            CrashReportingManager.setEnabled(getApplication(), false)

            _events.toast(R.string.settings_reset_success)
        }
    }

    // ── Export Settings ──────────────────────────────────────────────
    fun exportSettings(uri: Uri? = null) {
        viewModelScope.launch {
            try {
                val targetUri = withContext(Dispatchers.IO) {
                    ExportHelper.resolveTargetUri(
                        context = getApplication(),
                        uri = uri,
                        defaultFileName = "encrypteddns_settings.json",
                        mimeType = "application/json"
                    )
                }
                val mgr = backupManager ?: createFallbackBackupManager()
                mgr.exportBackup(targetUri)
                _events.toast(R.string.filter_settings_export)
            } catch (e: Exception) {
                timber.log.Timber.e(e, "Export settings failed, attempting Downloads fallback")
                if (uri != null) {
                    try {
                        val fallbackUri = withContext(Dispatchers.IO) {
                            ExportHelper.resolveDownloadsUri(
                                context = getApplication(),
                                fileName = "encrypteddns_settings.json",
                                mimeType = "application/json"
                            )
                        }
                        val mgr = backupManager ?: createFallbackBackupManager()
                        mgr.exportBackup(fallbackUri)
                        _events.toast(R.string.filter_settings_export)
                        return@launch
                    } catch (e2: Exception) {
                        timber.log.Timber.e(e2, "Fallback to Downloads also failed")
                    }
                }
                _events.toast(R.string.filter_export_failed, listOf("${e.message}"))
            }
        }
    }

    // ── Import Settings ──────────────────────────────────────────────
    fun importSettings(uri: Uri) {
        viewModelScope.launch {
            try {
                val mgr = backupManager ?: createFallbackBackupManager()
                mgr.importBackup(uri)
                _events.toast(R.string.filter_settings_imported)
                requestVpnRestart()
            } catch (e: Exception) {
                timber.log.Timber.e(e, "Import settings failed for URI: %s", uri)
                _events.toast(R.string.filter_import_failed, listOf("${e.message}"))
            }
        }
    }

    private fun createFallbackBackupManager(): com.encrypteddns.app.utils.SettingsBackupManager {
        val configDao = try {
            org.koin.java.KoinJavaComponent.get<com.encrypteddns.app.data.dao.ConfigDao>(com.encrypteddns.app.data.dao.ConfigDao::class.java)
        } catch (_: Exception) {
            com.encrypteddns.app.data.AppDatabase.getInstance(getApplication()).configDao()
        }
        return com.encrypteddns.app.utils.SettingsBackupManager(
            context = getApplication(),
            appPrefs = appPrefs,
            filterListDao = filterListDao,
            whitelistDomainDao = whitelistDomainDao,
            customDnsRuleDao = customDnsRuleDao,
            firewallRuleDao = firewallRuleDao,
            configDao = configDao,
            filterRepo = filterRepo
        )
    }

    private fun requestVpnRestart() {
        ServiceController.requestRestart(getApplication<Application>().applicationContext)
    }
}
