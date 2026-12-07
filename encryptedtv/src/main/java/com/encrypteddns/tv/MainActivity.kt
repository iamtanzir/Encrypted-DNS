package com.encrypteddns.tv

import android.net.VpnService
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Surface
import com.encrypteddns.tv.data.datastore.TvPreferences
import com.encrypteddns.tv.service.RootProxyService
import com.encrypteddns.tv.service.ServiceController
import com.encrypteddns.tv.service.TvVpnService
import com.encrypteddns.tv.ui.navigation.TvNavigationDrawer
import com.encrypteddns.tv.ui.navigation.TvScreen
import com.encrypteddns.tv.ui.screens.apps.WhitelistAppScreen
import com.encrypteddns.tv.ui.screens.dns.DnsSetupScreen
import com.encrypteddns.tv.ui.screens.filters.FiltersScreen
import com.encrypteddns.tv.ui.screens.home.HomeScreen
import com.encrypteddns.tv.ui.screens.logs.LogsScreen
import com.encrypteddns.tv.ui.screens.proxy.ProxyScreen
import com.encrypteddns.tv.ui.screens.rules.DomainRulesScreen
import com.encrypteddns.tv.ui.screens.settings.SettingsScreen
import com.encrypteddns.tv.ui.theme.EncryptedDnsTheme
import com.encrypteddns.tv.ui.update.TvUpdateDialog
import com.encrypteddns.tv.ui.update.findActivity
import com.encrypteddns.tv.update.TvUpdateController
import com.encrypteddns.tv.update.UpdateChannel
import com.encrypteddns.tv.utils.TvLocaleHelper
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.koin.android.ext.android.inject
import org.koin.compose.koinInject

class MainActivity : AppCompatActivity() {

    private val tvPrefs: TvPreferences by inject()

    private val vpnPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK) {
            TvVpnService.start(this)
        }
    }

    @OptIn(ExperimentalTvMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        lifecycleScope.launch {
            val savedLang = tvPrefs.appLanguage.first()
            TvLocaleHelper.setLocale(this@MainActivity, savedLang)
        }

        setContent {
            val themeMode by tvPrefs.themeMode.collectAsStateWithLifecycle(
                initialValue = TvPreferences.THEME_DARK
            )
            EncryptedDnsTheme(themeMode = themeMode) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    shape = RectangleShape,
                ) {
                    EncryptedDnsTvApp(
                        onRequestVpnPermission = { requestProtectionToggle() },
                        onStopVpn = { ServiceController.requestStop(this@MainActivity) },
                    )
                }
            }
        }
    }

    private fun requestProtectionToggle() {
        lifecycleScope.launch {
            val mode = tvPrefs.getRoutingModeSnapshot()
            if (mode == TvPreferences.ROUTING_MODE_ROOT) {
                RootProxyService.start(this@MainActivity)
            } else {
                requestVpnPermission()
            }
        }
    }

    private fun requestVpnPermission() {
        val prepareIntent = VpnService.prepare(this)
        if (prepareIntent != null) {
            vpnPermissionLauncher.launch(prepareIntent)
        } else {
            TvVpnService.start(this)
        }
    }
}

@Composable
fun EncryptedDnsTvApp(
    onRequestVpnPermission: () -> Unit,
    onStopVpn: () -> Unit,
) {
    var selectedScreen by remember { mutableStateOf(TvScreen.Home) }
    val context = androidx.compose.ui.platform.LocalContext.current
    val tvPrefs: TvPreferences = koinInject()
    val updateController: TvUpdateController = koinInject()
    val updateState by updateController.state.collectAsStateWithLifecycle()
    val updateScope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        if (updateController.supportsInAppUpdate) {
            val savedChannel = tvPrefs.getUpdateChannelSnapshot()
            val channel = if (savedChannel != null) {
                UpdateChannel.fromId(savedChannel)
            } else {
                UpdateChannel.fromVersionName(BuildConfig.VERSION_NAME)
            }
            updateController.checkForUpdate(channel = channel, manual = false)
        }
    }

    TvNavigationDrawer(
        selectedScreen = selectedScreen,
        onScreenSelected = { selectedScreen = it },
    ) {
        when (selectedScreen) {
            TvScreen.Home -> HomeScreen(
                onRequestVpnPermission = onRequestVpnPermission,
                onStopVpn = onStopVpn,
            )
            TvScreen.Filters -> FiltersScreen()
            TvScreen.Rules -> DomainRulesScreen()
            TvScreen.Apps -> WhitelistAppScreen()
            TvScreen.Logs -> LogsScreen()
            TvScreen.Dns -> DnsSetupScreen()
            TvScreen.Proxy -> ProxyScreen()
            TvScreen.Settings -> SettingsScreen()
        }
    }

    if (updateController.supportsInAppUpdate) {
        TvUpdateDialog(
            state = updateState,
            onStartUpdate = {
                val activity = context.findActivity() ?: return@TvUpdateDialog
                updateScope.launch { updateController.startUpdate(activity) }
            },
            onCompleteUpdate = { updateController.completeUpdate() },
            onDismiss = { skip ->
                updateScope.launch { updateController.dismissUpdate(skip) }
            },
        )
    }
}
