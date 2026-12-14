package com.encrypteddns.app.ui.settings.component

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.encrypteddns.app.R
import com.encrypteddns.app.data.datastore.AppPreferences

@Composable
fun ProtectionSection(
    autoReconnect: Boolean,
    safeSearchEnabled: Boolean,
    youtubeRestrictedMode: Boolean,
    dnsResponseType: String,
    upstreamDNS: String,
    kahfGuardStatus: String,
    onSetAutoReconnect: (Boolean) -> Unit,
    onSetSafeSearchEnabled: (Boolean) -> Unit,
    onSetYoutubeRestrictedMode: (Boolean) -> Unit,
    onShowDnsResponseTypeDialog: () -> Unit,
    onNavigateToDNSProvider: () -> Unit,
    onNavigateToKahfGuard: () -> Unit,
    modifier: Modifier = Modifier
) {
    val dividerColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.08f)

    Column(modifier = modifier) {
        SectionHeader(
            title = stringResource(R.string.settings_category_protection),
            description = stringResource(R.string.settings_category_protection_desc)
        )
        Spacer(modifier = Modifier.height(10.dp))

        SettingsCard {
            Column {
                // 1. DNS Server. This is the single entry point for the active resolver:
                //    the verified DoT / Private DNS directory is opened from inside it.
                SettingItem(
                    iconPainter = painterResource(R.drawable.ic_settings_dns),
                    iconTint = Color(0xFF2563EB),
                    title = stringResource(R.string.dns_provider_title),
                    desc = "Provider, protocol and Private DNS directory",
                    statusValue = upstreamDNS,
                    onClick = onNavigateToDNSProvider
                )

                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = dividerColor)

                // 2. Family protection hub. A separate option, never a banner above
                //    the home protection state.
                SettingItem(
                    iconPainter = painterResource(R.drawable.ic_shield),
                    iconTint = Color(0xFF059669),
                    title = "Kahf Guard family protection",
                    desc = "DNS filtering, SafeSearch, content and bedtime control",
                    statusValue = kahfGuardStatus,
                    onClick = onNavigateToKahfGuard
                )

                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = dividerColor)

                // 3. DNS Response Type
                SettingItem(
                    iconPainter = painterResource(R.drawable.ic_settings_block_mode),
                    iconTint = Color(0xFFEA580C),
                    title = stringResource(R.string.settings_dns_response_type),
                    desc = when (dnsResponseType) {
                        AppPreferences.DNS_RESPONSE_NXDOMAIN -> stringResource(R.string.dns_response_nxdomain)
                        AppPreferences.DNS_RESPONSE_REFUSED -> stringResource(R.string.dns_response_refused)
                        else -> stringResource(R.string.dns_response_custom_ip)
                    },
                    onClick = onShowDnsResponseTypeDialog
                )

                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = dividerColor)

                // 3. Auto-reconnect
                SettingsToggleItem(
                    iconPainter = painterResource(R.drawable.ic_settings_auto_reconnect),
                    iconTint = Color(0xFF2563EB),
                    title = stringResource(R.string.settings_auto_reconnect),
                    subtitle = stringResource(R.string.settings_auto_reconnect_desc),
                    isChecked = autoReconnect,
                    onCheckedChange = onSetAutoReconnect
                )

                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = dividerColor)

                // 4. Safe Search
                SettingsToggleItem(
                    iconPainter = painterResource(R.drawable.ic_settings_safesearch),
                    iconTint = Color(0xFF059669),
                    title = stringResource(R.string.settings_safe_search),
                    subtitle = stringResource(R.string.settings_safe_search_desc),
                    isChecked = safeSearchEnabled,
                    onCheckedChange = onSetSafeSearchEnabled
                )

                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = dividerColor)

                // 5. YouTube Restricted
                SettingsToggleItem(
                    iconPainter = painterResource(R.drawable.ic_settings_youtube),
                    iconTint = Color(0xFFE11D48),
                    title = stringResource(R.string.settings_youtube_restricted),
                    subtitle = stringResource(R.string.settings_youtube_restricted_desc),
                    isChecked = youtubeRestrictedMode,
                    onCheckedChange = onSetYoutubeRestrictedMode
                )
            }
        }
    }
}
