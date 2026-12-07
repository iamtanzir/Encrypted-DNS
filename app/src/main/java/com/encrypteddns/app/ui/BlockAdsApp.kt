package com.encrypteddns.app.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import com.encrypteddns.app.ui.data.HomeAppKey
import com.encrypteddns.app.ui.data.OnboardingKey
import com.encrypteddns.app.ui.data.SplashKey
import com.encrypteddns.app.ui.dialog.VPNConflictDialog
import com.encrypteddns.app.ui.firewall.prompt.FirewallPromptHost
import com.encrypteddns.app.ui.onboarding.OnboardingScreen
import com.encrypteddns.app.ui.splash.SplashScreen


@Composable
fun EncryptedDnsApp(
    modifier: Modifier = Modifier,
    onRequestVpnPermission: () -> Unit,
    showVpnConflictDialog: Boolean = false,
    onDismissVpnConflictDialog: () -> Unit = {},
    onShowVpnConflictDialog: () -> Unit = {},
) {

    if (showVpnConflictDialog) {
        VPNConflictDialog(
            onDismissVpnConflictDialog = onDismissVpnConflictDialog,
        )
    }

    val backStack = rememberNavBackStack(SplashKey)
    NavDisplay(
        backStack = backStack,
        onBack = { if (backStack.size > 1) backStack.removeLastOrNull() },
        modifier = modifier,
        entryProvider = entryProvider {
            entry<SplashKey> {
                SplashScreen(
                    onNavigateToHome = {
                        backStack.add(HomeAppKey)
                        backStack.remove(SplashKey)
                    },
                    onNavigateToOnboarding = {
                        backStack.add(OnboardingKey)
                        backStack.remove(SplashKey)
                    }
                )
            }
            entry<OnboardingKey> {
                OnboardingScreen(
                    onNavigateToHome = {
                        backStack.add(HomeAppKey)
                        backStack.remove(OnboardingKey)
                    }
                )
            }
            entry<HomeAppKey> {
                FirewallPromptHost()
                HomeApp(
                    onRequestVpnPermission = onRequestVpnPermission,
                    onShowVpnConflictDialog = onShowVpnConflictDialog
                )
            }

        }
    )
}
