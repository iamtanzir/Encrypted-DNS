package com.encrypteddns.app.di

import com.encrypteddns.app.BuildConfig
import com.encrypteddns.app.data.AppDatabase
import com.encrypteddns.app.data.dao.FirewallRuleDao
import com.encrypteddns.app.data.datastore.AppPreferences
import com.encrypteddns.app.data.remote.FilterDownloadManager
import com.encrypteddns.app.data.remote.api.CustomFilterApi
import com.encrypteddns.app.data.repository.CustomFilterManager
import com.encrypteddns.app.data.repository.FilterListRepository
import com.encrypteddns.app.data.repository.PrivateDnsCatalogRepository
import com.encrypteddns.app.ui.dnsprovider.DnsProviderViewModel
import com.encrypteddns.app.ui.privatedns.PrivateDnsViewModel
import com.encrypteddns.app.ui.filter.detail.FilterDetailViewModel
import com.encrypteddns.app.ui.filter.overlap.FilterOverlapViewModel
import com.encrypteddns.app.ui.filter.FilterSetupViewModel
import com.encrypteddns.app.ui.home.HomeViewModel
import com.encrypteddns.app.ui.logs.LogViewModel
import com.encrypteddns.app.ui.onboarding.OnboardingViewModel
import com.encrypteddns.app.ui.appearance.AppearanceViewModel
import com.encrypteddns.app.ui.settings.SettingsViewModel
import com.encrypteddns.app.ui.statistics.StatisticsViewModel
import com.encrypteddns.app.ui.appmanagement.AppManagementViewModel
import com.encrypteddns.app.ui.domainrules.DomainRulesViewModel
import com.encrypteddns.app.ui.firewall.FirewallViewModel
import com.encrypteddns.app.ui.splash.SplashViewModel
import com.encrypteddns.app.ui.wireguard.WireGuardEditViewModel
import com.encrypteddns.app.ui.wireguard.WireGuardImportViewModel
import com.encrypteddns.app.ui.proxyvpn.ProxyVpnViewModel
import com.encrypteddns.app.ui.httpsfiltering.HttpsFilteringViewModel
import com.encrypteddns.app.ui.httpsfiltering.wizard.CertInstallationWizardViewModel
import io.ktor.client.HttpClient
import io.ktor.client.engine.cio.CIO
import io.ktor.client.engine.cio.endpoint
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.logging.LogLevel
import io.ktor.client.plugins.logging.Logger
import io.ktor.client.plugins.logging.Logging
import org.koin.android.ext.koin.androidApplication
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module
import timber.log.Timber

val appModule = module {

    // HTTP Client
    single {
        HttpClient(CIO) {
            engine {
                requestTimeout = 60_000
                endpoint {
                    connectTimeout = 30_000
                }
            }

            install(Logging) {
                logger = object : Logger {
                    override fun log(message: String) {
                        Timber.d(message)
                    }
                }
                val logLevel = if (BuildConfig.DEBUG) LogLevel.INFO else LogLevel.NONE
                level = logLevel
            }

            install(HttpTimeout) {
                requestTimeoutMillis = 60_000
                connectTimeoutMillis = 30_000
            }

            install(io.ktor.client.plugins.websocket.WebSockets)
        }
    }

    // DNS Clients (Removed - now handled by Go tunnel)

    // Database
    single { AppDatabase.getInstance(androidContext()) }
    single { get<AppDatabase>().dnsLogDao() }
    single { get<AppDatabase>().filterListDao() }
    single { get<AppDatabase>().whitelistDomainDao() }
    single { get<AppDatabase>().dnsErrorDao() }
    single { get<AppDatabase>().customDnsRuleDao() }
    single { get<AppDatabase>().configDao() }
    single { get<AppDatabase>().firewallRuleDao() }
    single { get<AppDatabase>().elementRuleDao() }

    // Preferences
    single { AppPreferences(androidContext()) }

    single {
        PrivateDnsCatalogRepository(
            context = androidContext(),
            httpClient = get()
        )
    }

    // Interactive firewall prompt
    single { com.encrypteddns.app.service.FirewallPromptManager(androidContext(), get()) }

    // Blocks newly installed apps by default when the user enables that option
    single {
        com.encrypteddns.app.service.NewAppFirewallMonitor(
            context = androidContext(),
            appPrefs = get(),
            firewallRuleDao = get()
        )
    }

    // Repository
    single { FilterDownloadManager(androidContext(), get()) }
    single {
        FilterListRepository(
            context = androidContext(),
            filterListDao = get(),
            whitelistDomainDao = get(),
            customDnsRuleDao = get(),
            client = get(),
            downloadManager = get(),
            appPreferences = get()
        )
    }
    single { CustomFilterApi(get()) }
    single {
        CustomFilterManager(
            context = androidContext(),
            client = get(),
            filterListDao = get(),
            customFilterApi = get()
        )
    }

    // Browser Dynamic Rules & Search Suggestions
    single { com.encrypteddns.app.ui.browser.rules.BrowserRuleStorage(androidContext()) }
    single<com.encrypteddns.app.ui.browser.rules.BrowserRuleRepository> {
        com.encrypteddns.app.ui.browser.rules.BrowserRuleRepositoryImpl(
            storage = get(),
            client = get()
        )
    }
    single<com.encrypteddns.app.ui.browser.data.SearchSuggestionRepository> {
        com.encrypteddns.app.ui.browser.data.SearchSuggestionRepositoryImpl(
            client = get()
        )
    }

    // GeoIP Database Manager
    single {
        com.encrypteddns.app.data.geoip.GeoIpManager(
            context = androidContext(),
            client = get()
        )
    }

    // ViewModels
    viewModel {
        HomeViewModel(
            context = androidContext(),
            appPrefs = get(),
            dnsLogDao = get(),
            filterRepo = get(),
            filterListDao = get(),
            whitelistDomainDao = get(),
            customDnsRuleDao = get()
        )
    }
    viewModel { StatisticsViewModel(dnsLogDao = get(), filterListDao = get()) }
    viewModel {
        com.encrypteddns.app.ui.kahfguard.KahfGuardViewModel(
            appPrefs = get(),
            filterListDao = get(),
            firewallRuleDao = get(),
            dnsLogDao = get(),
            application = androidApplication()
        )
    }
    viewModel {
        LogViewModel(
            dnsLogDao = get(),
            filterListDao = get(),
            whitelistDomainDao = get(),
            customDnsRuleDao = get(),
            filterListRepository = get(),
            appPrefs = get(),
            application = androidApplication(),
            firewallRuleDao = get()
        )
    }
    single {
        com.encrypteddns.app.utils.SettingsBackupManager(
            context = androidApplication(),
            appPrefs = get(),
            filterListDao = get(),
            whitelistDomainDao = get(),
            customDnsRuleDao = get(),
            firewallRuleDao = get(),
            configDao = get(),
            filterRepo = get()
        )
    }
    viewModel {
        SettingsViewModel(
            appPrefs = get(),
            filterRepo = get(),
            dnsLogDao = get(),
            whitelistDomainDao = get(),
            filterListDao = get(),
            customDnsRuleDao = get(),
            firewallRuleDao = get(),
            backupManager = get(),
            application = androidApplication()
        )
    }
    viewModel {
        FilterSetupViewModel(
            filterRepo = get(),
            filterListDao = get(),
            customFilterManager = get(),
            application = androidApplication(),
            appPreferences = get()
        )
    }
    viewModel { (filterId: Long) ->
        FilterDetailViewModel(
            filterId = filterId,
            filterListDao = get(),
            dnsLogDao = get(),
            filterRepo = get(),
            application = androidApplication(),
            customFilterManager = get()
        )
    }
    viewModel {
        com.encrypteddns.app.ui.trustednetworks.TrustedNetworksViewModel(
            appPrefs = get(),
            application = androidApplication()
        )
    }
    viewModel {
        DnsProviderViewModel(
            appPrefs = get(),
            application = androidApplication()
        )
    }
    viewModel {
        PrivateDnsViewModel(
            appPrefs = get(),
            catalogRepository = get(),
            application = androidApplication()
        )
    }
    viewModel {
        com.encrypteddns.app.ui.privatedns.PrivateDnsToolsViewModel(
            appPrefs = get(),
            dnsLogDao = get(),
            filterListDao = get(),
            filterListRepository = get(),
            catalogRepository = get(),
            application = androidApplication()
        )
    }
    viewModel {
        AppManagementViewModel(
            appPrefs = get(),
            dnsLogDao = get(),
            application = androidApplication(),
        )
    }
    viewModel {
        OnboardingViewModel(
            appPrefs = get(),
            application = androidApplication()
        )
    }
    viewModel {
        FirewallViewModel(
            appPrefs = get(),
            firewallRuleDao = get(),
            promptManager = get(),
            application = androidApplication()
        )
    }
    viewModel {
        com.encrypteddns.app.ui.firewall.prompt.FirewallPromptViewModel(
            promptManager = get(),
            application = androidApplication()
        )
    }
    viewModel {
        com.encrypteddns.app.ui.firewall.settings.FirewallSettingsViewModel(
            appPrefs = get(),
            promptManager = get(),
            application = androidApplication()
        )
    }
    viewModel {
        AppearanceViewModel(
            appPrefs = get(),
            application = androidApplication()
        )
    }
    viewModel {
        SplashViewModel(
            appPrefs = get(),
        )
    }
    viewModel {
        FilterOverlapViewModel(
            filterListDao = get(),
            application = androidApplication()
        )
    }
    viewModel {
        DomainRulesViewModel(
            whitelistDomainDao = get(),
            customDnsRuleDao = get(),
            filterRepo = get(),
            appPrefs = get(),
            application = androidApplication()
        )
    }
    viewModel {
        WireGuardImportViewModel(
            application = androidApplication()
        )
    }
    viewModel {
        ProxyVpnViewModel(
            application = androidApplication()
        )
    }
    viewModel {
        com.encrypteddns.app.ui.vpnsettings.VpnSettingsViewModel(
            application = androidApplication(),
            appPrefs = get()
        )
    }
    viewModel {
        WireGuardEditViewModel(
            application = androidApplication()
        )
    }
    viewModel {
        com.encrypteddns.app.ui.proxyvpn.edit.ProxyEditViewModel(
            application = androidApplication(),
            appPrefs = get()
        )
    }
    viewModel {
        HttpsFilteringViewModel(
            application = androidApplication()
        )
    }
    viewModel {
        CertInstallationWizardViewModel(
            application = androidApplication()
        )
    }
    viewModel {
        com.encrypteddns.app.ui.browser.BrowserViewModel(
            application = androidApplication(),
            ruleRepository = get(),
            suggestionRepository = get(),
            elementRuleDao = get()
        )
    }
    viewModel {
        com.encrypteddns.app.ui.browser.elementrules.ElementRulesViewModel(
            application = androidApplication(),
            elementRuleDao = get()
        )
    }
    viewModel {
        com.encrypteddns.app.ui.settings.geoip.GeoIpViewModel(
            application = androidApplication(),
            geoIpManager = get(),
            appPreferences = get()
        )
    }

    // DNS Leak Test
    single<com.encrypteddns.app.data.repository.DnsLeakRepository> {
        com.encrypteddns.app.data.repository.DnsLeakRepositoryImpl(
            client = get(),
            appPrefs = get(),
        )
    }
    viewModel {
        com.encrypteddns.app.ui.dnsprovider.leak.DnsLeakTestViewModel(
            dnsLeakRepository = get()
        )
    }
    viewModel {
        com.encrypteddns.app.ui.tailscale.TailscaleViewModel(
            application = androidApplication()
        )
    }
}

