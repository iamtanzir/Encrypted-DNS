package com.encrypteddns.tv.di

import com.encrypteddns.tv.data.TvDatabase
import com.encrypteddns.tv.data.datastore.TvPreferences
import com.encrypteddns.tv.data.remote.FilterDownloadManager
import com.encrypteddns.tv.data.repository.FilterListRepository
import com.encrypteddns.tv.ui.screens.home.TvHomeViewModel
import io.ktor.client.HttpClient
import io.ktor.client.engine.cio.CIO
import io.ktor.client.engine.cio.endpoint
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val tvAppModule = module {
    // HTTP client
    single {
        HttpClient(CIO) {
            engine {
                requestTimeout = 60_000
                endpoint {
                    connectTimeout = 30_000
                }
            }
        }
    }

    // Database
    single { TvDatabase.getInstance(androidContext()) }
    single { get<TvDatabase>().dnsLogDao() }
    single { get<TvDatabase>().filterListDao() }
    single { get<TvDatabase>().whitelistDomainDao() }
    single { get<TvDatabase>().customDnsRuleDao() }
    single { get<TvDatabase>().firewallRuleDao() }

    // Firewall
    single { com.encrypteddns.tv.service.TvFirewallManager(get()) }

    // Preferences
    single { TvPreferences(androidContext()) }

    // Repositories
    single { FilterDownloadManager(androidContext(), get()) }
    single { FilterListRepository(androidContext(), get(), get(), get()) }
    single { com.encrypteddns.tv.utils.SubscriptionManager(get(), get()) }

    // ViewModels
    viewModel { TvHomeViewModel(get(), get(), get()) }
    viewModel { com.encrypteddns.tv.ui.screens.proxy.ProxyViewModel(get(), get()) }
}
