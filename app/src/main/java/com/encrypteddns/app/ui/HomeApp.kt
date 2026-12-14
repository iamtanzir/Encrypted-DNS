package com.encrypteddns.app.ui

import android.annotation.SuppressLint
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import com.encrypteddns.app.BuildConfig
import com.encrypteddns.app.data.datastore.AppPreferences
import com.encrypteddns.app.ui.about.AboutScreen
import com.encrypteddns.app.ui.appearance.AppearanceLanguageScreen
import com.encrypteddns.app.ui.appearance.AppearanceNavigationScreen
import com.encrypteddns.app.ui.appearance.AppearanceThemeScreen
import com.encrypteddns.app.ui.appmanagement.AppManagementScreen
import com.encrypteddns.app.ui.data.AboutKey
import com.encrypteddns.app.ui.data.AppManagementKey
import com.encrypteddns.app.ui.data.AppearanceLanguageKey
import com.encrypteddns.app.ui.data.AppearanceNavigationKey
import com.encrypteddns.app.ui.data.AppearanceThemeKey
import com.encrypteddns.app.ui.browser.BrowserActivity
import com.encrypteddns.app.ui.browser.BrowserScreen
import com.encrypteddns.app.ui.browser.elementrules.ElementRulesScreen
import com.encrypteddns.app.ui.data.BottomBarScreen
import com.encrypteddns.app.ui.data.BrowserKey
import com.encrypteddns.app.ui.data.ElementRulesKey
import com.encrypteddns.app.ui.data.DnsProviderKey
import com.encrypteddns.app.ui.data.PrivateDnsKey
import com.encrypteddns.app.ui.data.DomainRulesKey
import com.encrypteddns.app.ui.data.FilterDetailKey
import com.encrypteddns.app.ui.data.FilterOverlapKey
import com.encrypteddns.app.ui.data.FilterKey
import com.encrypteddns.app.ui.data.FireWallKey
import com.encrypteddns.app.ui.data.FirewallSettingsKey
import com.encrypteddns.app.ui.data.HomeKey
import com.encrypteddns.app.ui.data.KahfGuardKey
import com.encrypteddns.app.ui.data.HttpsDebugLogsKey
import com.encrypteddns.app.ui.data.HttpsFilteringKey
import com.encrypteddns.app.ui.data.HttpsSettingsKey
import com.encrypteddns.app.ui.data.HttpsSkippedDomainsKey
import com.encrypteddns.app.ui.data.CertInstallationWizardKey
import com.encrypteddns.app.ui.data.GeoIpKey
import com.encrypteddns.app.ui.httpsfiltering.wizard.CertInstallationWizardScreen
import com.encrypteddns.app.ui.settings.geoip.GeoIpScreen
import com.encrypteddns.app.ui.data.LogsKey
import com.encrypteddns.app.ui.data.SettingsKey
import com.encrypteddns.app.ui.data.StatisticsKey
import com.encrypteddns.app.ui.data.TrustedNetworksKey
import com.encrypteddns.app.ui.data.WireGuardEditKey
import com.encrypteddns.app.ui.data.ProxyVpnKey
import com.encrypteddns.app.ui.data.ProtonVpnKey
import com.encrypteddns.app.ui.data.ProxyEditKey
import com.encrypteddns.app.ui.data.VpnSettingsKey
import com.encrypteddns.app.ui.data.WireGuardImportKey
import com.encrypteddns.app.ui.data.TailscaleKey
import com.encrypteddns.app.ui.tailscale.TailscaleScreen
import com.encrypteddns.app.ui.proxyvpn.edit.ProxyEditScreen
import com.encrypteddns.app.ui.dnsprovider.DnsProviderScreen
import com.encrypteddns.app.ui.privatedns.PrivateDnsScreen
import com.encrypteddns.app.ui.domainrules.DomainRulesScreen
import com.encrypteddns.app.ui.filter.FilterSetupScreen
import com.encrypteddns.app.ui.filter.detail.FilterDetailScreen
import com.encrypteddns.app.ui.filter.overlap.FilterOverlapScreen
import com.encrypteddns.app.ui.firewall.FirewallScreen
import com.encrypteddns.app.ui.firewall.settings.FirewallSettingsScreen
import com.encrypteddns.app.ui.component.EncryptedDnsNavigationBar
import com.encrypteddns.app.ui.component.EncryptedDnsNavigationRail
import com.encrypteddns.app.ui.component.LiquidGlassPreset
import com.encrypteddns.app.ui.component.LocalFloatingBottomBarPadding
import com.encrypteddns.app.ui.component.LocalLiquidGlassBackdrop
import com.encrypteddns.app.ui.component.LocalLiquidGlassPreset
import com.encrypteddns.app.ui.component.liquidGlassBackdropSource
import com.encrypteddns.app.ui.component.rememberIsExpandedLayout
import com.encrypteddns.app.ui.component.rememberLiquidGlassBackdropState
import com.encrypteddns.app.ui.home.HomeScreen
import com.encrypteddns.app.ui.home.component.FeatureBadgeKind
import com.encrypteddns.app.ui.home.component.HomeFeatureTipType
import com.encrypteddns.app.ui.httpsfiltering.HttpsDebugLogsScreen
import com.encrypteddns.app.ui.httpsfiltering.HttpsFilteringScreen
import com.encrypteddns.app.ui.httpsfiltering.HttpsFilteringSettingsScreen
import com.encrypteddns.app.ui.httpsfiltering.HttpsSkippedDomainsScreen
import com.encrypteddns.app.ui.logs.LogsScreen
import com.encrypteddns.app.ui.settings.SettingsDetailPane
import com.encrypteddns.app.ui.settings.SettingsScreen
import com.encrypteddns.app.ui.statistics.StatisticsScreen
import com.encrypteddns.app.ui.wireguard.WireGuardEditScreen
import com.encrypteddns.app.ui.proxyvpn.ProxyVpnScreen
import com.encrypteddns.app.ui.update.AppUpdateDialog
import com.encrypteddns.app.ui.update.findActivity
import com.encrypteddns.app.ui.vpnsettings.VpnSettingsScreen
import com.encrypteddns.app.update.AppUpdateController
import com.encrypteddns.app.update.UpdateChannel
import kotlinx.coroutines.launch
import org.koin.compose.koinInject

@SuppressLint("UnusedMaterial3ScaffoldPaddingParameter")
@Composable
fun HomeApp(
    onRequestVpnPermission: () -> Unit = {},
    onShowVpnConflictDialog: () -> Unit = {}
) {
    val context = LocalContext.current
    val appPrefs: AppPreferences = koinInject()
    val updateController: AppUpdateController = koinInject()
    val updateState by updateController.state.collectAsStateWithLifecycle()
    val showUpdateDialog by updateController.dialogVisible.collectAsStateWithLifecycle()
    val updateScope = androidx.compose.runtime.rememberCoroutineScope()

    LaunchedEffect(Unit) {
        if (updateController.supportsInAppUpdate) {
            val savedChannel = appPrefs.getUpdateChannelSnapshot()
            val channel = if (savedChannel != null) {
                UpdateChannel.fromId(savedChannel)
            } else {
                UpdateChannel.fromVersionName(BuildConfig.VERSION_NAME)
            }
            updateController.checkForUpdate(channel = channel, manual = false)
        }
    }
    val showBottomNavLabels by appPrefs.showBottomNavLabels.collectAsStateWithLifecycle(
        initialValue = true,
    )
    val firewallEnabled by appPrefs.firewallEnabled.collectAsStateWithLifecycle(
        initialValue = false,
    )
    val secondaryTab by appPrefs.bottomNavSecondaryTab.collectAsStateWithLifecycle(
        initialValue = AppPreferences.BOTTOM_NAV_TAB_AUTO,
    )
    val navRailPosition by appPrefs.navRailPosition.collectAsStateWithLifecycle(
        initialValue = AppPreferences.NAV_POSITION_LEFT,
    )
    val floatingCapsuleNav by appPrefs.floatingCapsuleNav.collectAsStateWithLifecycle(
        initialValue = false,
    )
    val liquidGlassPreset by appPrefs.liquidGlassPreset.collectAsStateWithLifecycle(
        initialValue = AppPreferences.GLASS_PRESET_BALANCED,
    )
    val homeStack = rememberNavBackStack(HomeKey)
    val filterStack = rememberNavBackStack(FilterKey)
    val wireguardStack = rememberNavBackStack(ProxyVpnKey)
    val firewallStack = rememberNavBackStack(FireWallKey)
    val domainRuleStack = rememberNavBackStack(DomainRulesKey)
    val settingsStack = rememberNavBackStack(SettingsKey)
    var currentTab by rememberSaveable { mutableStateOf(BottomBarScreen.Home) }

    val currentBackStack = when (currentTab) {
        BottomBarScreen.Home -> homeStack
        BottomBarScreen.FilterSetup -> filterStack
        BottomBarScreen.Proxy -> wireguardStack
        BottomBarScreen.Firewall -> firewallStack
        BottomBarScreen.DomainRule -> domainRuleStack
        BottomBarScreen.Settings -> settingsStack
    }

    val bottomBarScreens = remember(secondaryTab) {
        BottomBarScreen.resolveBottomBarScreens(secondaryTab, BuildConfig.IS_STORE)
    }
    var showBottomBar by rememberSaveable { mutableStateOf(true) }
    fun safePop(stack: MutableList<*>) {
        if (stack.size > 1) {
            stack.removeLastOrNull()
        }
        showBottomBar = stack.size <= 1
    }

    var pendingSettingsPane by remember { mutableStateOf<SettingsDetailPane?>(null) }
    var pendingFilterId by remember { mutableStateOf<Long?>(null) }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWideScreen = rememberIsExpandedLayout(maxWidth)
        val useNavRail = isWideScreen && navRailPosition != AppPreferences.NAV_POSITION_BOTTOM

        // When unfolding from a single-pane detail screen into two-pane mode,
        // collapse the backstack to the list root and open that item in the detail pane.
        val settingsTopKey = settingsStack.lastOrNull()
        LaunchedEffect(isWideScreen, settingsTopKey) {
            if (isWideScreen && settingsStack.size > 1) {
                val mappedPane = when (settingsTopKey) {
                    is AboutKey -> SettingsDetailPane.ABOUT
                    is AppearanceThemeKey -> SettingsDetailPane.APPEARANCE_THEME
                    is AppearanceNavigationKey -> SettingsDetailPane.APPEARANCE_NAVIGATION
                    is AppearanceLanguageKey -> SettingsDetailPane.APPEARANCE_LANGUAGE
                    is AppManagementKey -> SettingsDetailPane.APP_MANAGEMENT
                    is TrustedNetworksKey -> SettingsDetailPane.TRUSTED_NETWORKS
                    is TailscaleKey -> SettingsDetailPane.TAILSCALE
                    is HttpsFilteringKey -> SettingsDetailPane.HTTPS_FILTERING
                    is HttpsDebugLogsKey -> SettingsDetailPane.HTTPS_DEBUG_LOGS
                    is HttpsSettingsKey -> SettingsDetailPane.HTTPS_SETTINGS
                    is HttpsSkippedDomainsKey -> SettingsDetailPane.HTTPS_SKIPPED_DOMAINS
                    is DnsProviderKey -> SettingsDetailPane.DNS_PROVIDER
                    is PrivateDnsKey -> SettingsDetailPane.PRIVATE_DNS
                    is KahfGuardKey -> SettingsDetailPane.KAHF_GUARD
                    is GeoIpKey -> SettingsDetailPane.GEO_IP
                    else -> null
                }
                if (mappedPane != null) {
                    pendingSettingsPane = mappedPane
                    while (settingsStack.size > 1) {
                        settingsStack.removeLastOrNull()
                    }
                    if (currentTab == BottomBarScreen.Settings) {
                        showBottomBar = true
                    }
                }
            }
        }

        val filterTopKey = filterStack.lastOrNull()
        LaunchedEffect(isWideScreen, filterTopKey) {
            if (isWideScreen && filterStack.size > 1 && filterTopKey is FilterDetailKey) {
                pendingFilterId = filterTopKey.filterId
                while (filterStack.size > 1) {
                    filterStack.removeLastOrNull()
                }
                if (currentTab == BottomBarScreen.FilterSetup) {
                    showBottomBar = true
                }
            }
        }

        // When on a non-Home tab root, back should switch to Home tab instead of exiting
        BackHandler(enabled = currentTab != BottomBarScreen.Home && currentBackStack.size <= 1) {
            currentTab = BottomBarScreen.Home
            showBottomBar = true
        }

        val renderNavDisplay: @Composable (Modifier) -> Unit = { navModifier ->
            NavDisplay(
                backStack = currentBackStack,
                onBack = {
                    safePop(currentBackStack)
                },
                modifier = navModifier,
            entryProvider = entryProvider {
                entry<HomeKey> {
                    HomeScreen(
                        onShowVpnConflictDialog = onShowVpnConflictDialog,
                        onRequestVpnPermission = onRequestVpnPermission,
                        onNavigateToLogScreen = { filterStatus ->
                            showBottomBar = false
                            homeStack.add(LogsKey(filterStatus))
                        },
                        onNavigateToLogsWithQuery = { domain ->
                            showBottomBar = false
                            homeStack.add(LogsKey(searchQuery = domain))
                        },
                        onNavigateToStatisticsScreen = {
                            showBottomBar = false
                            homeStack.add(StatisticsKey)
                        },
                        onNavigateToBrowser = { url ->
                            context.startActivity(BrowserActivity.createIntent(context, url))
                        },
                        onNavigateToDomainRules = {
                            showBottomBar = false
                            homeStack.add(DomainRulesKey)
                        },
                        onNavigateToProxyVpn = {
                            showBottomBar = false
                            homeStack.add(ProxyVpnKey)
                        },
                        onNavigateToKahfGuard = {
                            showBottomBar = false
                            homeStack.add(KahfGuardKey)
                        },
                        onNavigateToFeature = { featureType ->
                            showBottomBar = false
                            when (featureType) {
                                HomeFeatureTipType.APP_MANAGEMENT -> homeStack.add(AppManagementKey)
                                HomeFeatureTipType.TRUSTED_NETWORKS -> homeStack.add(TrustedNetworksKey)
                                HomeFeatureTipType.HTTPS_FILTERING -> homeStack.add(HttpsFilteringKey)
                                HomeFeatureTipType.WIREGUARD -> homeStack.add(WireGuardImportKey)
                            }
                        },
                        onFeatureBadgeClick = { kind ->
                            when (kind) {
                                FeatureBadgeKind.DNS_PROTOCOL -> {
                                    showBottomBar = false
                                    homeStack.add(DnsProviderKey)
                                }
                                FeatureBadgeKind.HTTPS_FILTER -> {
                                    showBottomBar = false
                                    homeStack.add(HttpsFilteringKey)
                                }
                                FeatureBadgeKind.TAILSCALE -> {
                                    showBottomBar = false
                                    homeStack.add(TailscaleKey)
                                }
                                FeatureBadgeKind.FIREWALL -> {
                                    showBottomBar = true
                                    currentTab = BottomBarScreen.Firewall
                                }
                                FeatureBadgeKind.FILTER_RULES -> {
                                    showBottomBar = true
                                    currentTab = BottomBarScreen.FilterSetup
                                }
                                FeatureBadgeKind.TUNNEL_MODE -> Unit
                            }
                        }
                    )
                }
                entry<FilterKey> {
                    FilterSetupScreen(
                        canNavigateBack = currentBackStack.size > 1,
                        onNavigateBack = {
                            safePop(currentBackStack)
                        },
                        onNavigateToFilterDetail = { filterId ->
                            showBottomBar = false
                            currentBackStack.add(FilterDetailKey(filterId))
                        },
                        onNavigateToOverlap = {
                            showBottomBar = false
                            currentBackStack.add(FilterOverlapKey)
                        },
                        externalFilterId = pendingFilterId,
                        onExternalFilterIdConsumed = { pendingFilterId = null }
                    )
                }
                entry<FireWallKey> {
                    FirewallScreen(
                        onNavigateToSettings = {
                            showBottomBar = false
                            currentBackStack.add(FirewallSettingsKey)
                        }
                    )
                }
                entry<FirewallSettingsKey> {
                    FirewallSettingsScreen(
                        onNavigateBack = { safePop(currentBackStack) }
                    )
                }
                entry<DomainRulesKey> {
                    DomainRulesScreen()
                }
                entry<SettingsKey> {
                    SettingsScreen(
                        onNavigateToAbout = {
                            showBottomBar = false
                            settingsStack.add(AboutKey)
                        },
                        onNavigateToTheme = {
                            showBottomBar = false
                            settingsStack.add(AppearanceThemeKey)
                        },
                        onNavigateToNavigation = {
                            showBottomBar = false
                            settingsStack.add(AppearanceNavigationKey)
                        },
                        onNavigateToLanguage = {
                            showBottomBar = false
                            settingsStack.add(AppearanceLanguageKey)
                        },
                        onNavigateToAppManagement = {
                            showBottomBar = false
                            settingsStack.add(AppManagementKey)
                        },
                        onNavigateToTrustedNetworks = {
                            showBottomBar = false
                            settingsStack.add(TrustedNetworksKey)
                        },
                        onNavigateToWireGuardImport = {
                            showBottomBar = false
                            settingsStack.add(WireGuardImportKey)
                        },
                        onNavigateToFilterSetup = {
                            showBottomBar = false
                            settingsStack.add(FilterKey)
                        },
                        hasVpnInBottomBar = bottomBarScreens.contains(BottomBarScreen.Proxy),
                        hasFilterInBottomBar = bottomBarScreens.contains(BottomBarScreen.FilterSetup),
                        onNavigateToHttpsFiltering = {
                            showBottomBar = false
                            settingsStack.add(HttpsFilteringKey)
                        },
                        onNavigateToCertWizard = {
                            showBottomBar = false
                            settingsStack.add(CertInstallationWizardKey)
                        },
                        onNavigateToHttpsDebugLogs = {
                            showBottomBar = false
                            settingsStack.add(HttpsDebugLogsKey)
                        },
                        onNavigateToHttpsSettings = {
                            showBottomBar = false
                            settingsStack.add(HttpsSettingsKey)
                        },
                        onNavigateToDNSProvider = {
                            showBottomBar = false
                            settingsStack.add(DnsProviderKey)
                        },
                        onNavigateToKahfGuard = {
                            showBottomBar = false
                            settingsStack.add(KahfGuardKey)
                        },
                        onNavigateToKahfGuardApps = {
                            showBottomBar = true
                            currentTab = BottomBarScreen.Firewall
                        },
                        onNavigateToKahfGuardActivity = {
                            currentTab = BottomBarScreen.Home
                            homeStack.add(StatisticsKey)
                        },
                        onNavigateToGeoIp = {
                            showBottomBar = false
                            settingsStack.add(GeoIpKey)
                        },
                        onNavigateToTailscale = {
                            showBottomBar = false
                            settingsStack.add(TailscaleKey)
                        },
                        externalDetailPane = pendingSettingsPane,
                        onExternalDetailPaneConsumed = { pendingSettingsPane = null }
                    )
                }
                entry<StatisticsKey> {
                    StatisticsScreen(
                        onNavigateBack = {
                            safePop(homeStack)
                        },
                        onNavigateToFilterDetail = { filterId ->
                            showBottomBar = false
                            homeStack.add(FilterDetailKey(filterId))
                        }
                    )
                }
                entry<LogsKey> {
                    LogsScreen(
                        initialFilterStatus = it.filterStatus,
                        initialSearchQuery = it.searchQuery,
                        onNavigateBack = {
                            safePop(homeStack)
                        }
                    )
                }
                entry<FilterDetailKey> {
                    FilterDetailScreen(
                        filterId = it.filterId,
                        onNavigateBack = {
                            safePop(currentBackStack)
                        }
                    )
                }
                entry<FilterOverlapKey> {
                    FilterOverlapScreen(
                        onNavigateBack = {
                            safePop(currentBackStack)
                        }
                    )
                }
                entry<AboutKey> {
                    AboutScreen(
                        onNavigateBack = {
                            safePop(settingsStack)
                        }
                    )
                }
                entry<AppearanceThemeKey> {
                    AppearanceThemeScreen(
                        onNavigateBack = {
                            safePop(settingsStack)
                        }
                    )
                }
                entry<AppearanceNavigationKey> {
                    AppearanceNavigationScreen(
                        onNavigateBack = {
                            safePop(settingsStack)
                        }
                    )
                }
                entry<AppearanceLanguageKey> {
                    AppearanceLanguageScreen(
                        onNavigateBack = {
                            safePop(settingsStack)
                        }
                    )
                }
                entry<AppManagementKey> {
                    AppManagementScreen(
                        onNavigateBack = {
                            safePop(currentBackStack)
                        }
                    )
                }
                entry<DnsProviderKey> {
                    DnsProviderScreen(
                        onNavigateBack = {
                            safePop(currentBackStack)
                        },
                        onNavigateToPrivateDns = {
                            currentBackStack.add(PrivateDnsKey)
                        }
                    )
                }
                entry<PrivateDnsKey> {
                    PrivateDnsScreen(
                        onNavigateBack = {
                            safePop(currentBackStack)
                        }
                    )
                }
                entry<KahfGuardKey> {
                    com.encrypteddns.app.ui.kahfguard.KahfGuardScreen(
                        onNavigateBack = { safePop(currentBackStack) },
                        onNavigateToApps = {
                            safePop(currentBackStack)
                            showBottomBar = true
                            currentTab = BottomBarScreen.Firewall
                        },
                        onNavigateToActivity = {
                            safePop(currentBackStack)
                            currentTab = BottomBarScreen.Home
                            homeStack.add(StatisticsKey)
                        }
                    )
                }
                entry<TrustedNetworksKey> {
                    com.encrypteddns.app.ui.trustednetworks.TrustedNetworksScreen(
                        onNavigateBack = {
                            safePop(currentBackStack)
                        }
                    )
                }
                entry<ProxyVpnKey> {
                    ProxyVpnScreen(
                        canNavigateBack = currentBackStack.size > 1,
                        onNavigateBack = {
                            safePop(currentBackStack)
                        },
                        onEditProfile = { profileId ->
                            currentBackStack.add(WireGuardEditKey(profileId))
                        },
                        onEditProxyProfile = { profileId ->
                            currentBackStack.add(ProxyEditKey(profileId))
                        },
                        onAddCustomProxy = {
                            currentBackStack.add(ProxyEditKey(null))
                        },
                        onOpenProtonVpn = {
                            currentBackStack.add(ProtonVpnKey)
                        },
                        onNavigateToVpnSettings = {
                            currentBackStack.add(VpnSettingsKey)
                        },
                    )
                }
                entry<ProtonVpnKey> {
                    com.encrypteddns.app.protonvpn.ui.ProtonVpnScreen(
                        onNavigateBack = {
                            safePop(currentBackStack)
                        },
                        onWireGuardConfigReady = { profileName, configText, activateImmediately, closeScreen ->
                            updateScope.launch {
                                runCatching {
                                    val wgConfig = com.encrypteddns.app.utils.WireGuardConfigParser.parse(configText)
                                    val profile = com.encrypteddns.app.data.entities.WireGuardProfile(
                                        id = com.encrypteddns.app.data.entities.WireGuardProfile.newId(),
                                        name = profileName,
                                        config = wgConfig,
                                    )
                                    appPrefs.wireguard.addOrUpdateWgProfile(profile, makeActive = activateImmediately)
                                    if (activateImmediately) {
                                        appPrefs.setActiveProxyType(AppPreferences.PROXY_TYPE_WIREGUARD)
                                    }
                                }
                                if (closeScreen) {
                                    safePop(currentBackStack)
                                }
                            }
                        },
                        onSyncProfiles = { snapshot ->
                            val existing = appPrefs.wireguard.getWgProfilesSnapshot()
                            var updatedCount = 0
                            val serverTagRegex = Regex("""[A-Z]{2}(?:-[A-Z]+)?#\d+""", RegexOption.IGNORE_CASE)
                            for (profile in existing) {
                                val isProton = profile.name.contains("Proton", ignoreCase = true) ||
                                    profile.config.interfaceConfig.address.any { it.startsWith("10.2.0.") }
                                if (!isProton) continue

                                val matchedTag = serverTagRegex.find(profile.name)?.value?.uppercase()
                                val targetServer = matchedTag?.let { snapshot.serversByName[it] }
                                    ?: snapshot.fastestFreeServer
                                val oldPeer = profile.config.peers.firstOrNull()
                                val updatedInterface = profile.config.interfaceConfig.copy(
                                    privateKey = snapshot.privateKeyBase64.ifBlank { profile.config.interfaceConfig.privateKey }
                                )
                                val updatedPeers = if (oldPeer != null && targetServer != null) {
                                    listOf(
                                        oldPeer.copy(
                                            publicKey = targetServer.peerPublicKey,
                                            endpoint = targetServer.endpoint,
                                        )
                                    ) + profile.config.peers.drop(1)
                                } else {
                                    profile.config.peers
                                }
                                val updatedConfig = profile.config.copy(
                                    interfaceConfig = updatedInterface,
                                    peers = updatedPeers,
                                )
                                if (updatedConfig != profile.config) {
                                    appPrefs.wireguard.addOrUpdateWgProfile(
                                        profile.copy(config = updatedConfig),
                                        makeActive = false,
                                    )
                                    updatedCount++
                                }
                            }
                            updatedCount
                        },
                        flagContent = { countryCode, size ->
                            com.encrypteddns.app.ui.proxyvpn.component.CountryFlag(
                                countryCode = countryCode,
                                modifier = Modifier.size(size),
                            )
                        },
                        socketProtector = { socket ->
                            com.encrypteddns.app.service.AdBlockVpnService.socketProtector?.invoke(socket)
                        },
                        onTestWireGuardPing = { configText ->
                            val parsed = com.encrypteddns.app.utils.WireGuardConfigParser.parse(configText)
                            val tempProfile = com.encrypteddns.app.data.entities.WireGuardProfile(
                                id = "proton-ping-temp",
                                name = "Proton Test",
                                config = parsed,
                            )
                            when (val res = com.encrypteddns.app.utils.WireGuardPingTester.pingProfile(tempProfile)) {
                                is com.encrypteddns.app.utils.NodePingResult.Success ->
                                    com.encrypteddns.app.protonvpn.data.ProtonPingResult.Success(res.latencyMs)
                                com.encrypteddns.app.utils.NodePingResult.Timeout ->
                                    com.encrypteddns.app.protonvpn.data.ProtonPingResult.Timeout
                                is com.encrypteddns.app.utils.NodePingResult.Error ->
                                    com.encrypteddns.app.protonvpn.data.ProtonPingResult.Error(res.message)
                                com.encrypteddns.app.utils.NodePingResult.Testing ->
                                    com.encrypteddns.app.protonvpn.data.ProtonPingResult.Measuring
                            }
                        },
                    )
                }
                entry<WireGuardImportKey> {
                    ProxyVpnScreen(
                        onNavigateBack = {
                            safePop(currentBackStack)
                        },
                        onEditProfile = { profileId ->
                            currentBackStack.add(WireGuardEditKey(profileId))
                        },
                        onEditProxyProfile = { profileId ->
                            currentBackStack.add(ProxyEditKey(profileId))
                        },
                        onAddCustomProxy = {
                            currentBackStack.add(ProxyEditKey(null))
                        },
                        onOpenProtonVpn = {
                            currentBackStack.add(ProtonVpnKey)
                        },
                        onNavigateToVpnSettings = {
                            currentBackStack.add(VpnSettingsKey)
                        },
                    )
                }
                entry<VpnSettingsKey> {
                    VpnSettingsScreen(
                        onNavigateBack = {
                            safePop(currentBackStack)
                        }
                    )
                }
                entry<WireGuardEditKey> { key ->
                    WireGuardEditScreen(
                        profileId = key.profileId,
                        onNavigateBack = {
                            safePop(currentBackStack)
                        },
                    )
                }
                entry<ProxyEditKey> { key ->
                    ProxyEditScreen(
                        profileId = key.profileId,
                        onNavigateBack = {
                            safePop(currentBackStack)
                        },
                    )
                }
                entry<HttpsFilteringKey> {
                    HttpsFilteringScreen(
                        onNavigateBack = {
                            safePop(currentBackStack)
                        },
                        onNavigateToWizard = {
                            currentBackStack.add(CertInstallationWizardKey)
                        },
                        onNavigateToDebugLogs = {
                            currentBackStack.add(HttpsDebugLogsKey)
                        },
                        onNavigateToSettings = {
                            currentBackStack.add(HttpsSettingsKey)
                        }
                    )
                }
                entry<HttpsDebugLogsKey> {
                    HttpsDebugLogsScreen(
                        onNavigateBack = {
                            safePop(currentBackStack)
                        }
                    )
                }
                entry<HttpsSettingsKey> {
                    HttpsFilteringSettingsScreen(
                        onNavigateBack = {
                            safePop(currentBackStack)
                        },
                        onNavigateToSkippedDomains = {
                            currentBackStack.add(HttpsSkippedDomainsKey)
                        }
                    )
                }
                entry<HttpsSkippedDomainsKey> {
                    HttpsSkippedDomainsScreen(
                        onNavigateBack = {
                            safePop(currentBackStack)
                        }
                    )
                }
                entry<CertInstallationWizardKey> {
                    CertInstallationWizardScreen(
                        onNavigateBack = {
                            safePop(currentBackStack)
                        }
                    )
                }
                entry<TailscaleKey> {
                    TailscaleScreen(
                        onNavigateBack = {
                            safePop(currentBackStack)
                        }
                    )
                }
                entry<BrowserKey> { key ->
                    BrowserScreen(
                        initialUrl = key.initialUrl,
                        onCloseBrowser = {
                            safePop(currentBackStack)
                        },
                        onNavigateToElementRules = {
                            currentBackStack.add(ElementRulesKey)
                        }
                    )
                }
                entry<ElementRulesKey> {
                    ElementRulesScreen(
                        onNavigateBack = {
                            safePop(currentBackStack)
                        }
                    )
                }
                entry<GeoIpKey> {
                    GeoIpScreen(
                        onNavigateBack = {
                            safePop(currentBackStack)
                        }
                    )
                }
            }
            )
        }

        val isRightRail = navRailPosition == AppPreferences.NAV_POSITION_RIGHT
        val showFloatingBottomOverlay = !useNavRail && floatingCapsuleNav && showBottomBar
        val showDockedBottomBar = !useNavRail && !floatingCapsuleNav && showBottomBar
        val floatingBottomPadding = if (showFloatingBottomOverlay) 80.dp else 0.dp
        val liquidGlassBackdrop = rememberLiquidGlassBackdropState()

        CompositionLocalProvider(
            LocalFloatingBottomBarPadding provides floatingBottomPadding,
            LocalLiquidGlassBackdrop provides if (showFloatingBottomOverlay) liquidGlassBackdrop else null,
            LocalLiquidGlassPreset provides LiquidGlassPreset.fromKey(liquidGlassPreset),
        ) {
            Scaffold(
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                bottomBar = {
                    if (showDockedBottomBar) {
                        EncryptedDnsNavigationBar(
                            screens = bottomBarScreens,
                            currentTab = currentTab,
                            firewallEnabled = firewallEnabled,
                            showLabels = showBottomNavLabels,
                            floatingCapsule = false,
                            onSelectTab = { currentTab = it }
                        )
                    }
                }
            ) { innerPadding ->
                Box(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .liquidGlassBackdropSource(
                                state = liquidGlassBackdrop,
                                enabled = showFloatingBottomOverlay,
                            )
                            .background(MaterialTheme.colorScheme.background)
                            .padding(bottom = innerPadding.calculateBottomPadding())
                            .consumeWindowInsets(PaddingValues(bottom = innerPadding.calculateBottomPadding()))
                    ) {
                        if (useNavRail && !isRightRail && showBottomBar) {
                            EncryptedDnsNavigationRail(
                                screens = bottomBarScreens,
                                currentTab = currentTab,
                                firewallEnabled = firewallEnabled,
                                showLabels = showBottomNavLabels,
                                floatingCapsule = floatingCapsuleNav,
                                onSelectTab = { currentTab = it }
                            )
                            if (!floatingCapsuleNav) {
                                VerticalDivider(
                                    modifier = Modifier.statusBarsPadding(),
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                                )
                            }
                        }
                        renderNavDisplay(
                            Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                        if (useNavRail && isRightRail && showBottomBar) {
                            if (!floatingCapsuleNav) {
                                VerticalDivider(
                                    modifier = Modifier.statusBarsPadding(),
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                                )
                            }
                            EncryptedDnsNavigationRail(
                                screens = bottomBarScreens,
                                currentTab = currentTab,
                                firewallEnabled = firewallEnabled,
                                showLabels = showBottomNavLabels,
                                floatingCapsule = floatingCapsuleNav,
                                onSelectTab = { currentTab = it }
                            )
                        }
                    }

                    if (showFloatingBottomOverlay) {
                        Box(modifier = Modifier.align(Alignment.BottomCenter)) {
                            EncryptedDnsNavigationBar(
                                screens = bottomBarScreens,
                                currentTab = currentTab,
                                firewallEnabled = firewallEnabled,
                                showLabels = showBottomNavLabels,
                                floatingCapsule = true,
                                onSelectTab = { currentTab = it }
                            )
                        }
                    }
                }
            }
        }
    }

    if (updateController.supportsInAppUpdate && showUpdateDialog) {
        AppUpdateDialog(
            state = updateState,
            onStartUpdate = {
                val activity = context.findActivity() ?: return@AppUpdateDialog
                updateScope.launch { updateController.startUpdate(activity) }
            },
            onCompleteUpdate = { updateController.completeUpdate() },
            onDismiss = { skip ->
                updateScope.launch { updateController.dismissUpdate(skip) }
            },
        )
    }
}