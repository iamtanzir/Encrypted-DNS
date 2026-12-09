package com.encrypteddns.app.ui.privatedns

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.encrypteddns.app.R
import com.encrypteddns.app.data.entities.DnsProtocol
import com.encrypteddns.app.data.entities.PrivateDnsCatalog
import com.encrypteddns.app.data.entities.PrivateDnsHost
import com.encrypteddns.app.data.entities.PrivateDnsMode
import com.encrypteddns.app.ui.component.LocalFloatingBottomBarPadding
import com.encrypteddns.app.ui.settings.component.SettingsCard
import com.encrypteddns.app.ui.settings.component.SettingIconBadge
import com.encrypteddns.app.ui.theme.TextSecondary
import org.koin.androidx.compose.koinViewModel

private val GoodGreen = Color(0xFF22C55E)
private val DotGreen = Color(0xFF059669)
private val DohBlue = Color(0xFF2563EB)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrivateDnsScreen(
    modifier: Modifier = Modifier,
    viewModel: PrivateDnsViewModel = koinViewModel(),
    toolsViewModel: PrivateDnsToolsViewModel = koinViewModel(),
    showBackButton: Boolean = true,
    onNavigateBack: () -> Unit = {}
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val tab by toolsViewModel.tab.collectAsStateWithLifecycle()
    val diagnostics by toolsViewModel.diagnostics.collectAsStateWithLifecycle()
    val autoFix by toolsViewModel.autoFix.collectAsStateWithLifecycle()
    val activity by toolsViewModel.activity.collectAsStateWithLifecycle()
    val protection by toolsViewModel.protection.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LaunchedEffect(viewModel.messages) {
        viewModel.messages.collect { message ->
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        }
    }

    LaunchedEffect(toolsViewModel.messages) {
        toolsViewModel.messages.collect { message ->
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        }
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.refreshSystemState()
    }

    LaunchedEffect(tab) {
        if (tab == DnsDashboardTab.DIAGNOSTICS &&
            diagnostics.interference == null &&
            !diagnostics.running
        ) {
            toolsViewModel.runDiagnostics()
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
                    if (tab == DnsDashboardTab.SERVERS) {
                        IconButton(
                            onClick = viewModel::onRefreshDirectory,
                            enabled = !state.isRefreshing
                        ) {
                            if (state.isRefreshing) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(
                                    Icons.Default.Refresh,
                                    contentDescription = stringResource(R.string.private_dns_refresh),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            DnsDashboardTabs(
                selected = tab,
                onSelect = toolsViewModel::selectTab
            )

            when (tab) {
                DnsDashboardTab.SERVERS -> ServersTabContent(
                    state = state,
                    viewModel = viewModel
                )

                DnsDashboardTab.DIAGNOSTICS -> DiagnosticsTab(
                    state = diagnostics,
                    autoFix = autoFix,
                    onRunDiagnostics = toolsViewModel::runDiagnostics,
                    onRunAutoFix = toolsViewModel::runAutoFix
                )

                DnsDashboardTab.ACTIVITY -> ActivityTab(
                    state = activity,
                    onFilterChange = toolsViewModel::setActivityFilter
                )

                DnsDashboardTab.PROTECTION -> ProtectionTab(
                    state = protection,
                    onToggleList = toolsViewModel::toggleProtectionList,
                    onToggleGroup = toolsViewModel::setProtectionGroupEnabled,
                    onRecommended = toolsViewModel::applyRecommendedProtection,
                    onDisableAll = toolsViewModel::disableAllProtection
                )
            }
        }
    }
}

@Composable
private fun ServersTabContent(
    state: PrivateDnsUiState,
    viewModel: PrivateDnsViewModel
) {
    val context = LocalContext.current
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(bottom = 24.dp + LocalFloatingBottomBarPadding.current),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { Spacer(modifier = Modifier.height(2.dp)) }

        item {
            OverviewCard(
                state = state,
                onRunHealthCheck = viewModel::onRunHealthCheck
            )
        }

        item {
            ModeCard(
                state = state,
                onSelectMode = viewModel::onSelectMode,
                onHostInputChange = viewModel::onHostInputChange,
                onSaveHostname = viewModel::onSaveHostname
            )
        }

        item {
            Spacer(modifier = Modifier.height(4.dp))
            DirectoryHeader(
                updated = state.updated,
                dotHostCount = state.dotHostCount,
                isRefreshing = state.isRefreshing,
                isTestingAll = state.speed.testingAll,
                sortFastest = state.sortFastest,
                onRefresh = viewModel::onRefreshDirectory,
                onTestAll = viewModel::onTestAllSpeeds,
                onSortFastestChange = viewModel::onSortFastestChange
            )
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
                shape = RoundedCornerShape(14.dp)
            )
        }

        item {
            FilterTabs(
                selected = state.filter,
                onSelect = viewModel::onFilterChange
            )
        }

        val healthVisible = state.health.running || state.health.rows.any { it.status != HealthStatus.IDLE }

        if (state.servers.isEmpty()) {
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
            items(state.servers, key = { it.host.host.lowercase() }) { server ->
                ServerCard(
                    server = server,
                    isSelected = state.savedHost != null &&
                        state.savedHost.equals(server.host.host, ignoreCase = true),
                    systemActive = state.isSystemActive(server.host.host),
                    latencyMs = state.latencyOf(server.host.host),
                    failed = state.hasFailed(server.host.host),
                    testing = state.isTesting(server.host.host),
                    onSelect = { viewModel.onSelectServer(server.host.host) },
                    onTest = { viewModel.onTestHost(server.host.host) },
                    onCopy = { copyHostname(context, server.host.host) }
                )
            }
        }

        if (healthVisible) {
            item { Spacer(modifier = Modifier.height(6.dp)) }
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

private fun copyHostname(context: Context, host: String) {
    runCatching {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("Private DNS hostname", host))
        Toast.makeText(context, context.getString(R.string.private_dns_copied), Toast.LENGTH_SHORT).show()
    }
}

/* ------------------------------------------------------------------ */
/* Overview                                                            */
/* ------------------------------------------------------------------ */

@Composable
private fun OverviewCard(
    state: PrivateDnsUiState,
    onRunHealthCheck: () -> Unit
) {
    val context = LocalContext.current
    val selectedServer = state.servers.firstOrNull {
        state.savedHost != null && it.host.host.equals(state.savedHost, ignoreCase = true)
    }
    val selectedHost = state.savedHost
    val title = selectedServer?.provider?.name
        ?: selectedHost
        ?: stringResource(R.string.private_dns_title)
    val subtitle = selectedServer?.host?.label
        ?: stringResource(R.string.private_dns_overview_subtitle)

    val fastest = state.speed.latencies.minByOrNull { it.value }
    val modeLabel = when (state.mode) {
        PrivateDnsMode.OFF -> stringResource(R.string.private_dns_mode_off)
        PrivateDnsMode.AUTOMATIC -> stringResource(R.string.private_dns_mode_automatic)
        PrivateDnsMode.HOSTNAME -> stringResource(R.string.private_dns_mode_hostname)
        PrivateDnsMode.CUSTOM -> stringResource(R.string.private_dns_mode_custom)
        null -> stringResource(R.string.private_dns_mode_custom)
    }
    val systemLabel = when (state.system.mode) {
        SystemPrivateDnsMode.OFF -> stringResource(R.string.private_dns_system_off)
        SystemPrivateDnsMode.AUTOMATIC -> stringResource(R.string.private_dns_system_automatic)
        SystemPrivateDnsMode.HOSTNAME -> stringResource(R.string.private_dns_system_badge)
        SystemPrivateDnsMode.UNKNOWN -> stringResource(R.string.private_dns_system_unknown)
    }

    SettingsCard {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SettingIconBadge(
                    painter = painterResource(R.drawable.ic_settings_https),
                    tint = Color(0xFF0284C7)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                StatusPill(active = selectedHost != null)
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatTile(
                    modifier = Modifier.weight(1f),
                    label = stringResource(R.string.private_dns_stat_active),
                    value = selectedServer?.provider?.name
                        ?: selectedHost
                        ?: if (state.mode == PrivateDnsMode.OFF) modeLabel else "—",
                    caption = selectedHost ?: modeLabel
                )
                StatTile(
                    modifier = Modifier.weight(1f),
                    label = stringResource(R.string.private_dns_stat_fastest),
                    value = fastest?.let { "${it.value} ms" } ?: "—",
                    caption = fastest?.key ?: stringResource(R.string.private_dns_stat_untested)
                )
                StatTile(
                    modifier = Modifier.weight(1f),
                    label = stringResource(R.string.private_dns_stat_system),
                    value = systemLabel,
                    caption = state.system.hostname ?: modeLabel
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                FilledTonalButton(
                    onClick = onRunHealthCheck,
                    enabled = !state.health.running
                ) {
                    if (state.health.running) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(
                            Icons.Default.NetworkCheck,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (state.health.running) {
                            stringResource(R.string.private_dns_checking)
                        } else {
                            stringResource(R.string.private_dns_check_connection)
                        }
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
                TextButton(
                    onClick = { openSystemPrivateDnsSettings(context) },
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = stringResource(R.string.private_dns_system_settings),
                        style = MaterialTheme.typography.labelMedium
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Icon(
                        Icons.AutoMirrored.Filled.OpenInNew,
                        contentDescription = null,
                        modifier = Modifier.size(12.dp)
                    )
                }
            }

            if (state.health.running || state.health.rows.any { it.status != HealthStatus.IDLE }) {
                Spacer(modifier = Modifier.height(8.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.08f))
                Spacer(modifier = Modifier.height(6.dp))
                state.health.rows.forEach { row ->
                    HealthRow(row)
                }
            }
        }
    }
}

@Composable
private fun StatusPill(active: Boolean) {
    val color = if (active) GoodGreen else TextSecondary
    Surface(
        color = color.copy(alpha = 0.12f),
        shape = RoundedCornerShape(50)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .background(color, CircleShape)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = if (active) {
                    stringResource(R.string.private_dns_active)
                } else {
                    stringResource(R.string.private_dns_mode_off)
                },
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = color
            )
        }
    }
}

@Composable
private fun StatTile(
    label: String,
    value: String,
    caption: String,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary.copy(alpha = 0.75f),
            letterSpacing = 0.6.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = caption,
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun HealthRow(row: HealthCheckRow) {
    val color = when (row.status) {
        HealthStatus.OK -> GoodGreen
        HealthStatus.FAIL -> MaterialTheme.colorScheme.error
        HealthStatus.RUNNING -> MaterialTheme.colorScheme.primary
        else -> TextSecondary
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (row.status == HealthStatus.RUNNING) {
            CircularProgressIndicator(
                modifier = Modifier.size(10.dp),
                strokeWidth = 1.5.dp,
                color = color
            )
        } else {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .background(color, CircleShape)
            )
        }
        Spacer(modifier = Modifier.width(9.dp))
        Text(
            text = healthLabel(row.id),
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = healthValue(row),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = color
        )
    }
}

@Composable
private fun healthLabel(id: String): String = when (id) {
    "internet" -> stringResource(R.string.private_dns_health_internet)
    "dns" -> stringResource(R.string.private_dns_health_dns)
    "dot" -> stringResource(R.string.private_dns_health_dot)
    else -> stringResource(R.string.private_dns_health_system)
}

@Composable
private fun healthValue(row: HealthCheckRow): String = when (row.status) {
    HealthStatus.RUNNING -> stringResource(R.string.private_dns_checking)
    HealthStatus.OK -> row.latencyMs?.let {
        stringResource(R.string.private_dns_health_ok_ms, it)
    } ?: stringResource(R.string.private_dns_health_ok)
    HealthStatus.FAIL -> stringResource(R.string.private_dns_health_fail)
    HealthStatus.SKIP -> stringResource(R.string.private_dns_health_skip)
    HealthStatus.IDLE -> ""
}

/* ------------------------------------------------------------------ */
/* Mode selector                                                       */
/* ------------------------------------------------------------------ */

@Composable
private fun ModeCard(
    state: PrivateDnsUiState,
    onSelectMode: (PrivateDnsMode) -> Unit,
    onHostInputChange: (String) -> Unit,
    onSaveHostname: () -> Unit
) {
    val dividerColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.08f)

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
            .padding(horizontal = 12.dp, vertical = 11.dp),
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

/* ------------------------------------------------------------------ */
/* Directory header + filters                                          */
/* ------------------------------------------------------------------ */

@Composable
private fun DirectoryHeader(
    updated: String,
    dotHostCount: Int,
    isRefreshing: Boolean,
    isTestingAll: Boolean,
    sortFastest: Boolean,
    onRefresh: () -> Unit,
    onTestAll: () -> Unit,
    onSortFastestChange: (Boolean) -> Unit
) {
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.private_dns_directory_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = stringResource(R.string.private_dns_directory_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                Text(
                    text = stringResource(R.string.private_dns_updated, updated) + " · $dotHostCount DoT",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary.copy(alpha = 0.8f)
                )
            }
            IconButton(onClick = onRefresh, enabled = !isRefreshing) {
                if (isRefreshing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp
                    )
                } else {
                    Icon(
                        Icons.Default.Refresh,
                        contentDescription = stringResource(R.string.private_dns_refresh),
                        tint = TextSecondary
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilledTonalButton(
                onClick = onTestAll,
                enabled = !isTestingAll && !isRefreshing
            ) {
                if (isTestingAll) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp
                    )
                } else {
                    Icon(
                        Icons.Default.Speed,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (isTestingAll) {
                        stringResource(R.string.private_dns_testing)
                    } else {
                        stringResource(R.string.private_dns_test_all)
                    }
                )
            }
            FilterChip(
                selected = sortFastest,
                onClick = { onSortFastestChange(!sortFastest) },
                label = { Text(stringResource(R.string.private_dns_sort_fastest)) },
                leadingIcon = if (sortFastest) {
                    {
                        Icon(
                            Icons.Default.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                } else null
            )
            if (isRefreshing) {
                Text(
                    text = stringResource(R.string.private_dns_refreshing),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
            }
        }

        if (sortFastest) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.private_dns_sorted_speed),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                letterSpacing = 1.sp
            )
        }

        Text(
            text = stringResource(R.string.private_dns_speed_hint),
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary.copy(alpha = 0.75f),
            modifier = Modifier.padding(top = 6.dp)
        )
    }
}

@Composable
private fun FilterTabs(
    selected: PrivateDnsFilter,
    onSelect: (PrivateDnsFilter) -> Unit
) {
    val options = listOf(
        PrivateDnsFilter.ALL to R.string.private_dns_filter_all,
        PrivateDnsFilter.ENCRYPTED to R.string.private_dns_filter_encrypted,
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
            val isSelected = selected == filter
            Surface(
                color = if (isSelected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                },
                shape = RoundedCornerShape(50),
                modifier = Modifier.clickable { onSelect(filter) }
            ) {
                Text(
                    text = stringResource(label),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.onPrimary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                )
            }
        }
    }
}

/* ------------------------------------------------------------------ */
/* Server cards                                                        */
/* ------------------------------------------------------------------ */

@Composable
private fun ServerCard(
    server: PrivateDnsServer,
    isSelected: Boolean,
    systemActive: Boolean,
    latencyMs: Long?,
    failed: Boolean,
    testing: Boolean,
    onSelect: () -> Unit,
    onTest: () -> Unit,
    onCopy: () -> Unit
) {
    val provider = server.provider
    val host = server.host
    val selectable = host.supportsDot
    val brand = PrivateDnsVisuals.brandColor(provider.id)
    val shape = RoundedCornerShape(16.dp)

    Surface(
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.30f),
        border = if (isSelected) {
            BorderStroke(1.5.dp, GoodGreen)
        } else {
            BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.07f))
        },
        modifier = Modifier
            .fillMaxWidth()
            .then(if (selectable) Modifier.clickable(onClick = onSelect) else Modifier)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ProviderAvatar(
                name = provider.name,
                brand = brand,
                size = 42
            )

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = provider.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    MiniBadge(
                        text = if (host.supportsDot) {
                            stringResource(R.string.private_dns_badge_dot)
                        } else {
                            stringResource(R.string.private_dns_badge_doh)
                        },
                        color = if (host.supportsDot) DotGreen else DohBlue
                    )
                    if (systemActive) {
                        Spacer(modifier = Modifier.width(4.dp))
                        MiniBadge(
                            text = stringResource(R.string.private_dns_system_badge),
                            color = GoodGreen
                        )
                    }
                }

                Spacer(modifier = Modifier.height(1.dp))

                Text(
                    text = host.label,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(3.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = host.host,
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    IconButton(
                        onClick = onCopy,
                        modifier = Modifier.size(24.dp)
                    ) {
                        Icon(
                            Icons.Default.ContentCopy,
                            contentDescription = stringResource(R.string.private_dns_copy_hostname),
                            tint = TextSecondary,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }

                if (host.filters.isNotEmpty() && host.filters != listOf("none") || host.ipv4.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(3.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        host.filters.filter { it != "none" }.take(2).forEach { filter ->
                            MiniBadge(
                                text = filterTag(filter),
                                color = PrivateDnsVisuals.filterColor(filter)
                            )
                        }
                        host.ipv4.firstOrNull()?.let { ip ->
                            Text(
                                text = ip,
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary.copy(alpha = 0.8f),
                                maxLines = 1
                            )
                        }
                    }
                }

                if (!selectable) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.private_dns_doh_only),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error.copy(alpha = 0.8f)
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Column(
                horizontalAlignment = Alignment.End,
                modifier = Modifier
                    .clickable(enabled = selectable, onClick = onTest)
                    .padding(start = 4.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (isSelected) {
                        Icon(
                            Icons.Default.CheckCircle,
                            contentDescription = stringResource(R.string.private_dns_active),
                            tint = GoodGreen,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                    }
                    Text(
                        text = latencyLabel(latencyMs, failed, testing),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = when {
                            failed -> MaterialTheme.colorScheme.error
                            latencyMs != null -> PrivateDnsVisuals.latencyColor(latencyMs)
                            else -> TextSecondary
                        }
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                LatencyBars(
                    latencyMs = latencyMs,
                    failed = failed,
                    testing = testing
                )
            }
        }
    }
}

@Composable
private fun ProviderAvatar(
    name: String,
    brand: Color,
    size: Int
) {
    Box(
        modifier = Modifier
            .size(size.dp)
            .background(brand.copy(alpha = 0.16f), RoundedCornerShape(13.dp)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = PrivateDnsVisuals.monogram(name),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold,
            color = brand,
            letterSpacing = (-0.4).sp
        )
    }
}

@Composable
private fun MiniBadge(text: String, color: Color) {
    Surface(
        color = color.copy(alpha = 0.14f),
        shape = RoundedCornerShape(5.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = color,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
        )
    }
}

@Composable
private fun filterTag(filter: String): String = when (filter) {
    "adult" -> stringResource(R.string.private_dns_tag_family)
    "ads" -> stringResource(R.string.private_dns_tag_ads)
    "malware" -> stringResource(R.string.private_dns_tag_malware)
    "social" -> stringResource(R.string.private_dns_tag_social)
    "gambling" -> stringResource(R.string.private_dns_tag_gambling)
    else -> filter.replaceFirstChar { it.uppercase() }
}

@Composable
private fun latencyLabel(latencyMs: Long?, failed: Boolean, testing: Boolean): String = when {
    testing -> "…"
    failed -> stringResource(R.string.private_dns_latency_fail)
    latencyMs != null -> stringResource(R.string.private_dns_latency_ms, latencyMs)
    else -> stringResource(R.string.private_dns_latency_untested)
}

@Composable
private fun LatencyBars(
    latencyMs: Long?,
    failed: Boolean,
    testing: Boolean
) {
    val level = when {
        testing || failed || latencyMs == null -> 0
        latencyMs <= 50 -> 4
        latencyMs <= 100 -> 3
        latencyMs <= 200 -> 2
        else -> 1
    }
    val color = if (failed) {
        MaterialTheme.colorScheme.error
    } else {
        PrivateDnsVisuals.latencyColor(latencyMs)
    }

    Row(
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        repeat(4) { index ->
            val active = !testing && !failed && latencyMs != null && index < level
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height((5 + index * 3).dp)
                    .background(
                        color = if (active) color else MaterialTheme.colorScheme.outline.copy(alpha = 0.22f),
                        shape = RoundedCornerShape(1.dp)
                    )
            )
        }
    }
}

/* ------------------------------------------------------------------ */
/* Labels                                                              */
/* ------------------------------------------------------------------ */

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
