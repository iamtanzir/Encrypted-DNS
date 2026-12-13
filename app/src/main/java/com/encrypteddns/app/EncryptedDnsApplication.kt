package com.encrypteddns.app

import android.app.Application
import com.encrypteddns.app.data.datastore.AppPreferences
import com.encrypteddns.app.di.appModule
import com.encrypteddns.app.protonvpn.protonVpnModule
import com.encrypteddns.app.update.updateModule
import com.encrypteddns.app.worker.DailySummaryScheduler
import com.encrypteddns.app.worker.FilterUpdateScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.koin.android.ext.android.inject
import org.koin.android.ext.koin.androidContext
import org.koin.android.ext.koin.androidLogger
import org.koin.core.context.startKoin
import timber.log.Timber
import timber.log.Timber.DebugTree
import com.encrypteddns.app.utils.CrashReportingManager
import com.encrypteddns.app.utils.FileLoggingTree


class EncryptedDnsApplication : Application() {
    // Run startup DataStore migrations and scheduling off the main looper so Activity
    // attachBaseContext never deadlocks waiting on a Main-bound DataStore edit transform.
    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        startKoin {
            androidLogger()
            androidContext(this@EncryptedDnsApplication)
            modules(appModule, updateModule, protonVpnModule)
        }

        if (BuildConfig.DEBUG) {
            Timber.plant(DebugTree())
            CrashReportingManager.setEnabled(this, true)
        }
        
        // Plant File logging tree for all builds to allow log export
        Timber.plant(FileLoggingTree(this))
        Timber.i(
            "=== Process started: Encrypted DNS v%s (%d), pid=%d ===",
            BuildConfig.VERSION_NAME,
            BuildConfig.VERSION_CODE,
            android.os.Process.myPid()
        )
        com.encrypteddns.app.data.logging.HttpDebugLogStore.init(this)

        // Schedule auto-update for filter lists after Koin is initialized
        val appPreferences: AppPreferences by inject()
        val geoIpManager: com.encrypteddns.app.data.geoip.GeoIpManager by inject()
        applicationScope.launch {
            // Restore Crash Reporting & Diagnostic File Logging state dynamically
            val isCrashReportingEnabled = BuildConfig.DEBUG || appPreferences.crashReportingEnabled.first()
            CrashReportingManager.setEnabled(this@EncryptedDnsApplication, isCrashReportingEnabled)
            val isDiagnosticLoggingEnabled = appPreferences.diagnosticLoggingEnabled.first()
            FileLoggingTree.setEnabled(this@EncryptedDnsApplication, isDiagnosticLoggingEnabled)

            // Move v6.3.0 single-config users onto the multi-profile schema.
            appPreferences.migrateLegacyWgConfigIfNeeded()

            FilterUpdateScheduler.scheduleFilterUpdate(this@EncryptedDnsApplication, appPreferences)
            com.encrypteddns.app.worker.ConfigUpdateScheduler.scheduleConfigUpdate(this@EncryptedDnsApplication, appPreferences)
            com.encrypteddns.app.ui.browser.rules.BrowserRuleUpdateWorker.schedule(this@EncryptedDnsApplication)
            com.encrypteddns.app.worker.GeoIpUpdateWorker.schedule(this@EncryptedDnsApplication)
            com.encrypteddns.app.worker.LogCleanupWorker.syncSchedule(
                this@EncryptedDnsApplication,
                appPreferences.logRetentionDays.first()
            )

            // Schedule daily summary only if enabled
            if (appPreferences.dailySummaryEnabled.first()) {
                DailySummaryScheduler.scheduleDailySummary(this@EncryptedDnsApplication)
            }

            // Warm up GeoIP database on IO thread
            com.encrypteddns.app.data.geoip.GeoIpLookup.init(this@EncryptedDnsApplication)

            // Fetch GeoIP database dynamically on fresh install if not present
            if (!geoIpManager.isDatabaseAvailable()) {
                geoIpManager.checkAndUpdate(force = false)
            }
        }

        // Trusted Wi-Fi networks (#197): auto-pause/resume on SSID change.
        com.encrypteddns.app.service.TrustedNetworkManager(this, appPreferences).start()

        // Default-deny rule for apps installed while the firewall is on.
        val newAppFirewallMonitor: com.encrypteddns.app.service.NewAppFirewallMonitor by inject()
        newAppFirewallMonitor.start()
    }
}
