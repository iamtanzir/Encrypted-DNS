package com.encrypteddns.app.ui.privatedns

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.encrypteddns.app.R
import com.encrypteddns.app.data.entities.DnsProtocol
import com.encrypteddns.app.data.entities.PrivateDnsCatalog
import com.encrypteddns.app.data.entities.PrivateDnsHost
import com.encrypteddns.app.data.entities.PrivateDnsMode
import com.encrypteddns.app.data.entities.PrivateDnsProvider
import com.encrypteddns.app.ui.component.LocalFloatingBottomBarPadding
import com.encrypteddns.app.ui.settings.component.SettingsCard
import com.encrypteddns.app.ui.settings.component.SettingIconBadge
import com.encrypteddns.app.ui.theme.TextSecondary
import org.koin.androidx.compose.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrivateDnsScreen(
    modifier: Modifier = Modifier,
    viewModel: PrivateDnsViewModel = koinViewModel(),
    showBackButton: Boolean = true,
    onNavigateBack: () -> Unit = {}
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LaunchedEffect(viewModel.messages) {
        viewModel.messages.collect { message ->
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        }
    }

    DisposableEffect(viewModel) {
        onDispose { viewModel.onLeaveScreen() }
    }

    Scaffold(
        modifier = modifier,
        contentWindowInsets = if (showBackButton) ScaffoldDefaults.contentWindowInsets else WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.private_dns_title)) },
                windowInsets = if (showBackButton) TopAppBarDefaults.windowInsets else WindowInsets(0, 0, 0, 0),
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                navigationIcon = {
                    if (showBackButton) {
                        IconButton(onClick = onNavigateBack) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back"
                            )
                        }
                    }
                },
                actions = {
                    IconButton(onClick = { openUrl(context, PrivateDnsCatalog.SOURCE_URL) }) {
                        Icon(
                            Icons.AutoMirrored.Filled.OpenInNew,
                            contentDescription = stringResource(R.string.private_dns_open_source),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(bottom = 24.dp + LocalFloatingBottomBarPadding.current),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item { Spacer(modifier = Modifier.height(2.dp)) }

            item { IntroCard() }

            item {
                ModeCard(
                    state = state,
                    onSelectMode = viewModel::onSelectMode,
                    onHostInputChange = viewModel::onHostInputChange,
                    onSaveHostname = viewModel::onSaveHostname
                )
            }

            item {
                Spacer(modifier = Modifier.height(2.dp))
                DirectoryHeader(dotHostCount = state.dotHostCount)
            }

            item {
                OutlinedTextField(
                    value = state.query,
                    onValueChange = viewModel::onQueryChange,
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text(stringResource(R.string.private_dns_search)) },
                    leadingIcon = {
                        Icon(Icons.Default.Search, contentDescription = null)
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )
            }

            item {
                FilterRow(
                    selected = state.filter,
                    onSelect = viewModel::onFilterChange
                )
            }

            if (state.providers.isEmpty()) {
                item {
                    SettingsCard {
                        Text(
                            text = stringResource(R.string.private_dns_empty),
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp)
                        )
                    }
                }
            } else {
                items(state.providers, key = { it.id }) { provider ->
                    ProviderCard(
                        provider = provider,
                        savedHost = state.savedHost,
                        onSelectHost = viewModel::onSelectServer
                    )
                }
            }
        }
    }
}

private fun openUrl(context: android.content.Context, url: String) {
    runCatching {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    }
}

private fun openSystemPrivateDnsSettings(context: android.content.Context) {
    val direct = if (android.os.Build.VERSION.SDK_INT >= 28) {
        Intent("android.settings.PRIVATE_DNS_SETTINGS")
    } else {
        Intent(android.provider.Settings.ACTION_WIRELESS_SETTINGS)
    }
    runCatching { context.startActivity(direct) }.onFailure {
        runCatching {
            context.startActivity(Intent(android.provider.Settings.ACTION_WIRELESS_SETTINGS))
        }
    }
}

@Composable
private fun IntroCard() {
    SettingsCard {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.Top
        ) {
            SettingIconBadge(
                painter = painterResource(R.drawable.ic_settings_https),
                tint = Color(0xFF0284C7)
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.private_dns_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = stringResource(R.string.private_dns_intro),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.private_dns_system_hint),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary.copy(alpha = 0.85f)
                )
                val context = LocalContext.current
                TextButton(
                    onClick = { openSystemPrivateDnsSettings(context) },
                    contentPadding = PaddingValues(horizontal = 0.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = stringResource(R.string.private_dns_open_system),
                        style = MaterialTheme.typography.labelMedium
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        Icons.AutoMirrored.Filled.OpenInNew,
                        contentDescription = null,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ModeCard(
    state: PrivateDnsUiState,
    onSelectMode: (PrivateDnsMode) -> Unit,
    onHostInputChange: (String) -> Unit,
    onSaveHostname: () -> Unit
) {
    val dividerColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.08f)

    Column {
        SettingsCard {
            Column {
                ModeRow(
                    selected = state.mode == PrivateDnsMode.OFF,
                    title = stringResource(R.string.private_dns_mode_off),
                    description = stringResource(R.string.private_dns_mode_off_desc),
                    onClick = { onSelectMode(PrivateDnsMode.OFF) }
                )

                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = dividerColor)

                ModeRow(
                    selected = state.mode == PrivateDnsMode.AUTOMATIC,
                    title = stringResource(R.string.private_dns_mode_automatic),
                    description = stringResource(R.string.private_dns_mode_automatic_desc),
                    onClick = { onSelectMode(PrivateDnsMode.AUTOMATIC) }
                )

                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = dividerColor)

                ModeRow(
                    selected = state.mode == PrivateDnsMode.HOSTNAME,
                    title = stringResource(R.string.private_dns_mode_hostname),
                    description = stringResource(R.string.private_dns_mode_hostname_desc),
                    onClick = { onSelectMode(PrivateDnsMode.HOSTNAME) }
                )

                if (state.showHostField) {
                    Column(modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp)) {
                        OutlinedTextField(
                            value = state.hostInput,
                            onValueChange = onHostInputChange,
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text(stringResource(R.string.private_dns_hostname_label)) },
                            placeholder = { Text(stringResource(R.string.private_dns_hostname_hint)) },
                            isError = state.hostError,
                            supportingText = if (state.hostError) {
                                { Text(stringResource(R.string.private_dns_invalid_hostname)) }
                            } else null,
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Uri,
                                imeAction = ImeAction.Go
                            ),
                            keyboardActions = KeyboardActions(onGo = { onSaveHostname() }),
                            shape = RoundedCornerShape(12.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Button(
                            onClick = onSaveHostname,
                            modifier = Modifier.align(Alignment.End)
                        ) {
                            Text(stringResource(R.string.private_dns_save))
                        }
                    }
                }

                if (state.mode == null) {
                    Text(
                        text = stringResource(
                            R.string.private_dns_custom_notice,
                            "${protocolLabel(state.protocol)} · ${state.upstream}"
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ModeRow(
    selected: Boolean,
    title: String,
    description: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(selected = selected, onClick = null)
        Spacer(modifier = Modifier.width(4.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(1.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
        }
    }
}

@Composable
private fun DirectoryHeader(dotHostCount: Int) {
    val context = LocalContext.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.private_dns_directory_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = stringResource(R.string.private_dns_directory_desc),
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
            Text(
                text = stringResource(R.string.private_dns_updated, PrivateDnsCatalog.UPDATED) +
                    " · $dotHostCount DoT",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary.copy(alpha = 0.8f)
            )
        }
        TextButton(onClick = { openUrl(context, PrivateDnsCatalog.SOURCE_URL) }) {
            Text(stringResource(R.string.private_dns_open_source))
            Spacer(modifier = Modifier.width(4.dp))
            Icon(
                Icons.AutoMirrored.Filled.OpenInNew,
                contentDescription = null,
                modifier = Modifier.size(14.dp)
            )
        }
    }
}

@Composable
private fun FilterRow(
    selected: PrivateDnsFilter,
    onSelect: (PrivateDnsFilter) -> Unit
) {
    val options = listOf(
        PrivateDnsFilter.ALL to R.string.private_dns_filter_all,
        PrivateDnsFilter.NONE to R.string.private_dns_filter_none,
        PrivateDnsFilter.ADS to R.string.private_dns_filter_ads,
        PrivateDnsFilter.FAMILY to R.string.private_dns_filter_family,
        PrivateDnsFilter.MALWARE to R.string.private_dns_filter_malware
    )

    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(end = 8.dp)
    ) {
        items(options, key = { it.first.name }) { (filter, label) ->
            FilterChip(
                selected = selected == filter,
                onClick = { onSelect(filter) },
                label = { Text(stringResource(label)) }
            )
        }
    }
}

@Composable
private fun ProviderCard(
    provider: PrivateDnsProvider,
    savedHost: String?,
    onSelectHost: (String) -> Unit
) {
    val dividerColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.08f)
    val context = LocalContext.current

    SettingsCard {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 6.dp, top = 12.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = provider.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = privacyLabel(provider.privacy),
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }
                if (provider.website.isNotBlank()) {
                    IconButton(onClick = { openUrl(context, provider.website) }) {
                        Icon(
                            Icons.AutoMirrored.Filled.OpenInNew,
                            contentDescription = null,
                            tint = TextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            provider.hosts.forEachIndexed { index, host ->
                if (index > 0) {
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = dividerColor)
                }
                HostRow(
                    host = host,
                    isSelected = savedHost != null && savedHost.equals(host.host, ignoreCase = true),
                    onSelect = { onSelectHost(host.host) }
                )
            }
        }
    }
}

@Composable
private fun HostRow(
    host: PrivateDnsHost,
    isSelected: Boolean,
    onSelect: () -> Unit
) {
    val selectable = host.supportsDot

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (isSelected) {
                    Modifier.background(MaterialTheme.colorScheme.primary.copy(alpha = 0.06f))
                } else {
                    Modifier
                }
            )
            .then(if (selectable) Modifier.clickable(onClick = onSelect) else Modifier)
            .padding(horizontal = 16.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = host.label,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                color = if (selectable) {
                    if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                } else {
                    TextSecondary
                }
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = host.host,
                style = MaterialTheme.typography.bodySmall,
                fontFamily = FontFamily.Monospace,
                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = regionLabel(host.region) + " · " + protocolDescription(host),
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary
            )
            if (host.ipv4.isNotEmpty()) {
                Spacer(modifier = Modifier.height(1.dp))
                Text(
                    text = host.ipv4.joinToString(" · "),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary.copy(alpha = 0.75f)
                )
            }
            if (!selectable) {
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = stringResource(R.string.private_dns_doh_only),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error.copy(alpha = 0.8f)
                )
            }
        }

        Spacer(modifier = Modifier.width(8.dp))

        ProtocolBadge(host)

        if (isSelected) {
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                Icons.Default.CheckCircle,
                contentDescription = stringResource(R.string.private_dns_active),
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
private fun ProtocolBadge(host: PrivateDnsHost) {
    val (label, color) = if (host.supportsDot) {
        stringResource(R.string.private_dns_badge_dot) to Color(0xFF059669)
    } else {
        stringResource(R.string.private_dns_badge_doh) to Color(0xFF2563EB)
    }

    Surface(
        color = color.copy(alpha = 0.12f),
        shape = RoundedCornerShape(6.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = color,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

@Composable
private fun privacyLabel(privacy: String): String = when (privacy) {
    "no-log" -> stringResource(R.string.private_dns_privacy_nolog)
    "minimal-log" -> stringResource(R.string.private_dns_privacy_minimal)
    else -> stringResource(R.string.private_dns_privacy_unknown)
}

private fun protocolLabel(protocol: DnsProtocol): String = when (protocol) {
    DnsProtocol.DOH -> "DoH"
    DnsProtocol.DOH3 -> "DoH3"
    DnsProtocol.DOQ -> "DoQ"
    DnsProtocol.ODOH -> "ODoH"
    DnsProtocol.DOT -> "DoT"
    DnsProtocol.PLAIN -> "Plain DNS"
}

private fun protocolDescription(host: PrivateDnsHost): String = when {
    host.supportsDot && host.supportsDoh -> "DoT + DoH"
    host.supportsDot -> "DoT"
    else -> "DoH"
}

private fun regionLabel(region: String): String =
    region.replace('-', ' ').replaceFirstChar { it.uppercase() }
