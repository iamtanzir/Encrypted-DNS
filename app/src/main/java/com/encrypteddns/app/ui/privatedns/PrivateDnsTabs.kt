package com.encrypteddns.app.ui.privatedns

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ListAlt
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.MonitorHeart
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.encrypteddns.app.R
import com.encrypteddns.app.data.entities.DnsLogEntry
import com.encrypteddns.app.data.entities.FilterList
import com.encrypteddns.app.ui.component.LocalFloatingBottomBarPadding
import com.encrypteddns.app.ui.logs.data.BlockSource
import com.encrypteddns.app.ui.settings.component.SettingIconBadge
import com.encrypteddns.app.ui.settings.component.SettingsCard
import com.encrypteddns.app.ui.theme.TextSecondary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val UiGreen = Color(0xFF22C55E)
private val UiAmber = Color(0xFFF59E0B)
private val UiRed = Color(0xFFEF4444)
private val UiPurple = Color(0xFF8B5CF6)
private val UiBlue = Color(0xFF3B82F6)

/* ------------------------------------------------------------------ */
/* Tab strip                                                           */
/* ------------------------------------------------------------------ */

@Composable
fun DnsDashboardTabs(
    selected: DnsDashboardTab,
    onSelect: (DnsDashboardTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val items = listOf(
        Triple(DnsDashboardTab.SERVERS, R.string.private_dns_tab_servers, Icons.Default.Dns),
        Triple(DnsDashboardTab.DIAGNOSTICS, R.string.private_dns_tab_diagnostics, Icons.Default.MonitorHeart),
        Triple(DnsDashboardTab.ACTIVITY, R.string.private_dns_tab_activity, Icons.AutoMirrored.Filled.ListAlt),
        Triple(DnsDashboardTab.PROTECTION, R.string.private_dns_tab_protection, Icons.Default.Shield)
    )

    LazyRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
    ) {
        items(items, key = { it.first.name }) { (tab, label, icon) ->
            val isSelected = tab == selected
            Surface(
                color = if (isSelected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                },
                shape = RoundedCornerShape(50),
                modifier = Modifier.clickable { onSelect(tab) }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = if (isSelected) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(label),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
            }
        }
    }
}

/* ------------------------------------------------------------------ */
/* Diagnostics                                                         */
/* ------------------------------------------------------------------ */

@Composable
fun DiagnosticsTab(
    state: DiagnosticsState,
    autoFix: AutoFixState,
    vpnRunning: Boolean,
    onRunDiagnostics: () -> Unit,
    onRunAutoFix: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 4.dp,
            bottom = 24.dp + LocalFloatingBottomBarPadding.current
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            InterferenceCard(
                state = state,
                onRunDiagnostics = onRunDiagnostics
            )
        }

        item {
            SettingsCard {
                Column(modifier = Modifier.padding(vertical = 6.dp)) {
                    state.checks.forEachIndexed { index, check ->
                        DiagnosticRow(check)
                        if (index != state.checks.lastIndex) {
                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.08f)
                            )
                        }
                    }
                }
            }
        }

        item {
            AutoFixCard(
                state = autoFix,
                vpnRunning = vpnRunning,
                onRunAutoFix = onRunAutoFix
            )
        }

        item {
            SettingsCard {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    SettingIconBadge(
                        icon = Icons.Default.Public,
                        tint = UiPurple
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.private_dns_diagnostics_note_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = stringResource(R.string.private_dns_diagnostics_note),
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun InterferenceCard(
    state: DiagnosticsState,
    onRunDiagnostics: () -> Unit
) {
    val score = state.interference
    val tone = when {
        score == null -> TextSecondary
        score <= 15 -> UiGreen
        score <= 45 -> UiAmber
        else -> UiRed
    }
    val verdict = when (DnsInterferenceScore.verdictKey(score ?: 0)) {
        "clean" -> stringResource(R.string.private_dns_score_clean)
        "minor" -> stringResource(R.string.private_dns_score_minor)
        else -> stringResource(R.string.private_dns_score_high)
    }
    val description = when {
        score == null -> stringResource(R.string.private_dns_diagnostics_desc)
        DnsInterferenceScore.verdictKey(score) == "clean" ->
            stringResource(R.string.private_dns_score_clean_desc)
        DnsInterferenceScore.verdictKey(score) == "minor" ->
            stringResource(R.string.private_dns_score_minor_desc)
        else -> stringResource(R.string.private_dns_score_high_desc)
    }

    SettingsCard {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(78.dp)
                        .background(tone.copy(alpha = 0.12f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    if (state.running) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(28.dp),
                            strokeWidth = 3.dp,
                            color = tone
                        )
                    } else {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = score?.toString() ?: "—",
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = tone
                            )
                            Text(
                                text = stringResource(R.string.private_dns_score_of_100),
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.private_dns_interference),
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary.copy(alpha = 0.8f),
                        letterSpacing = 0.6.sp
                    )
                    Text(
                        text = if (score == null && !state.running) {
                            stringResource(R.string.private_dns_diagnostics_title)
                        } else {
                            verdict
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = tone
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (state.running) {
                            stringResource(R.string.private_dns_running_checks)
                        } else {
                            description
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            FilledTonalButton(
                onClick = onRunDiagnostics,
                enabled = !state.running,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (state.running) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp
                    )
                } else {
                    Icon(
                        Icons.Default.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    if (state.running) {
                        stringResource(R.string.private_dns_checking)
                    } else {
                        stringResource(R.string.private_dns_run_diagnostics)
                    }
                )
            }
        }
    }
}

@Composable
private fun DiagnosticRow(check: DiagnosticCheck) {
    val (color, icon) = when (check.status) {
        CheckStatus.OK -> UiGreen to Icons.Default.CheckCircle
        CheckStatus.WARN -> UiAmber to Icons.Default.WarningAmber
        CheckStatus.FAIL -> UiRed to Icons.Default.ErrorOutline
        CheckStatus.RUNNING -> MaterialTheme.colorScheme.primary to Icons.Default.Speed
        CheckStatus.SKIP -> TextSecondary to Icons.Default.Dns
        CheckStatus.PENDING -> TextSecondary to Icons.Default.Dns
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (check.status == CheckStatus.RUNNING) {
            CircularProgressIndicator(
                modifier = Modifier.size(16.dp),
                strokeWidth = 2.dp,
                color = color
            )
        } else {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(18.dp)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = checkLabel(check.id),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = buildString {
                    append(checkValue(check))
                    check.tag?.let { tag ->
                        append(" · ")
                        append(tag)
                    }
                },
                style = MaterialTheme.typography.labelSmall,
                color = color
            )
        }
        if (check.latencyMs != null) {
            Text(
                text = stringResource(R.string.private_dns_latency_ms, check.latencyMs),
                style = MaterialTheme.typography.labelLarge,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                color = color
            )
        }
    }
}

@Composable
private fun checkLabel(id: String): String = when (id) {
    "internet" -> stringResource(R.string.private_dns_check_internet)
    "dns" -> stringResource(R.string.private_dns_check_dns)
    "dot" -> stringResource(R.string.private_dns_check_dot)
    "vpn" -> stringResource(R.string.private_dns_check_vpn)
    "system" -> stringResource(R.string.private_dns_check_system)
    else -> stringResource(R.string.private_dns_check_blocklist)
}

@Composable
private fun checkValue(check: DiagnosticCheck): String = when (check.status) {
    CheckStatus.PENDING -> stringResource(R.string.private_dns_check_pending)
    CheckStatus.RUNNING -> stringResource(R.string.private_dns_check_running)
    CheckStatus.OK -> stringResource(R.string.private_dns_check_ok)
    CheckStatus.WARN -> stringResource(R.string.private_dns_check_warn)
    CheckStatus.FAIL -> stringResource(R.string.private_dns_check_fail)
    CheckStatus.SKIP -> stringResource(R.string.private_dns_check_skip)
}

@Composable
private fun AutoFixCard(
    state: AutoFixState,
    vpnRunning: Boolean,
    onRunAutoFix: () -> Unit
) {
    SettingsCard {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SettingIconBadge(
                    icon = Icons.Default.AutoFixHigh,
                    tint = UiGreen
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.private_dns_autofix_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = stringResource(R.string.private_dns_autofix_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            state.steps.forEach { step ->
                AutoFixStepRow(step, vpnRunning)
            }

            if (state.attempts.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = stringResource(R.string.private_dns_autofix_attempts),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = TextSecondary,
                    letterSpacing = 0.6.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                state.attempts.forEach { attempt ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = attempt.provider,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = attempt.latencyMs?.let {
                                stringResource(R.string.private_dns_latency_ms, it)
                            } ?: stringResource(R.string.private_dns_latency_fail),
                            style = MaterialTheme.typography.labelMedium,
                            fontFamily = FontFamily.Monospace,
                            color = when {
                                attempt.latencyMs == null -> UiRed
                                attempt.latencyMs <= 80 -> UiGreen
                                attempt.latencyMs <= 200 -> UiBlue
                                else -> UiAmber
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            FilledTonalButton(
                onClick = onRunAutoFix,
                enabled = !state.running,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (state.running) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp
                    )
                } else {
                    Icon(
                        Icons.Default.AutoFixHigh,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    if (state.running) {
                        stringResource(R.string.private_dns_autofix_running)
                    } else {
                        stringResource(R.string.private_dns_autofix_run)
                    }
                )
            }

            if (state.finished) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = if (state.success) {
                        stringResource(
                            R.string.private_dns_autofix_done,
                            state.appliedHost.orEmpty(),
                            state.appliedLatencyMs ?: 0L
                        )
                    } else {
                        stringResource(R.string.private_dns_autofix_failed)
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = if (state.success) UiGreen else UiRed
                )
            }
        }
    }
}

@Composable
private fun AutoFixStepRow(step: AutoFixStep, vpnRunning: Boolean) {
    val color = when (step.state) {
        AutoFixStepState.DONE -> UiGreen
        AutoFixStepState.RUNNING -> MaterialTheme.colorScheme.primary
        AutoFixStepState.FAILED -> UiRed
        AutoFixStepState.SKIPPED -> UiAmber
        AutoFixStepState.PENDING -> TextSecondary.copy(alpha = 0.6f)
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        when (step.state) {
            AutoFixStepState.RUNNING -> CircularProgressIndicator(
                modifier = Modifier.size(13.dp),
                strokeWidth = 2.dp,
                color = color
            )
            AutoFixStepState.DONE -> Icon(
                Icons.Default.CheckCircle,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(14.dp)
            )
            AutoFixStepState.FAILED -> Icon(
                Icons.Default.ErrorOutline,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(14.dp)
            )
            else -> Box(
                modifier = Modifier
                    .size(8.dp)
                    .background(color, CircleShape)
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = autoFixStepLabel(step.id),
            style = MaterialTheme.typography.bodySmall,
            color = if (step.state == AutoFixStepState.PENDING) TextSecondary else {
                MaterialTheme.colorScheme.onSurface
            },
            modifier = Modifier.weight(1f)
        )
        Text(
            text = when (step.state) {
                AutoFixStepState.SKIPPED -> stringResource(R.string.private_dns_autofix_skipped_short)
                AutoFixStepState.PENDING -> ""
                else -> step.detail.orEmpty()
            },
            style = MaterialTheme.typography.labelSmall,
            fontFamily = FontFamily.Monospace,
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
    if (step.id == "protect" && step.state == AutoFixStepState.SKIPPED && !vpnRunning) {
        Text(
            text = stringResource(R.string.private_dns_autofix_skipped),
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary,
            modifier = Modifier.padding(start = 24.dp, bottom = 4.dp)
        )
    }
}

@Composable
private fun autoFixStepLabel(id: String): String = when (id) {
    "internet" -> stringResource(R.string.private_dns_autofix_step_internet)
    "scan" -> stringResource(R.string.private_dns_autofix_step_scan)
    "choose" -> stringResource(R.string.private_dns_autofix_step_choose)
    "apply" -> stringResource(R.string.private_dns_autofix_step_apply)
    "verify" -> stringResource(R.string.private_dns_autofix_step_verify)
    else -> stringResource(R.string.private_dns_autofix_step_protect)
}

/* ------------------------------------------------------------------ */
/* Activity                                                            */
/* ------------------------------------------------------------------ */

@Composable
fun ActivityTab(
    state: ActivityUiState,
    onFilterChange: (ActivityFilter) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 4.dp,
            bottom = 24.dp + LocalFloatingBottomBarPadding.current
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SettingsCard {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = stringResource(R.string.private_dns_activity_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = stringResource(R.string.private_dns_activity_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ActivityStat(
                            modifier = Modifier.weight(1f),
                            label = stringResource(R.string.private_dns_stat_queries),
                            value = state.counters.total.toString(),
                            color = UiBlue,
                            icon = Icons.Default.Wifi
                        )
                        ActivityStat(
                            modifier = Modifier.weight(1f),
                            label = stringResource(R.string.private_dns_stat_blocked),
                            value = state.counters.blocked.toString(),
                            color = UiRed,
                            icon = Icons.Default.Block
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ActivityStat(
                            modifier = Modifier.weight(1f),
                            label = stringResource(R.string.private_dns_stat_security),
                            value = state.counters.security.toString(),
                            color = UiPurple,
                            icon = Icons.Default.Security
                        )
                        ActivityStat(
                            modifier = Modifier.weight(1f),
                            label = stringResource(R.string.private_dns_stat_apps),
                            value = state.counters.apps.toString(),
                            color = UiGreen,
                            icon = Icons.Default.Apps
                        )
                    }
                }
            }
        }

        item {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(end = 8.dp)
            ) {
                val filters = listOf(
                    ActivityFilter.ALL to R.string.private_dns_activity_all,
                    ActivityFilter.BLOCKED to R.string.private_dns_activity_blocked,
                    ActivityFilter.ALLOWED to R.string.private_dns_activity_allowed,
                    ActivityFilter.SECURITY to R.string.private_dns_activity_security
                )
                items(filters, key = { it.first.name }) { (filter, label) ->
                    val selected = state.filter == filter
                    Surface(
                        color = if (selected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                        },
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.clickable { onFilterChange(filter) }
                    ) {
                        Text(
                            text = stringResource(label),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            color = if (selected) {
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

        if (state.entries.isEmpty()) {
            item {
                SettingsCard {
                    Text(
                        text = stringResource(R.string.private_dns_activity_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp)
                    )
                }
            }
        } else {
            item {
                SettingsCard {
                    Column {
                        state.entries.take(60).forEachIndexed { index, entry ->
                            ActivityRow(entry, state.securityFilterIds)
                            if (index != state.entries.take(60).lastIndex) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(start = 52.dp),
                                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.07f)
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = stringResource(R.string.private_dns_activity_footer),
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary.copy(alpha = 0.8f),
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }
    }
}

@Composable
private fun ActivityStat(
    label: String,
    value: String,
    color: Color,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    Surface(
        color = color.copy(alpha = 0.10f),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = color,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                color = color
            )
        }
    }
}

@Composable
private fun ActivityRow(entry: DnsLogEntry, securityFilterIds: Set<String>) {
    val blocked = entry.isBlocked
    val security = isSecurityBlock(entry, securityFilterIds)
    val color = when {
        security -> UiPurple
        blocked -> UiRed
        else -> UiGreen
    }
    val avatarColor = remember(entry.appName) {
        val palette = listOf(UiBlue, UiPurple, UiGreen, UiAmber, Color(0xFFDB2777), Color(0xFF0891B2))
        palette[(entry.appName.hashCode() and Int.MAX_VALUE) % palette.size]
    }
    val time = remember(entry.timestamp) {
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(entry.timestamp))
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .background(avatarColor.copy(alpha = 0.15f), RoundedCornerShape(9.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = entry.appName.trim().take(1).uppercase().ifEmpty { "?" },
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = avatarColor
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = entry.domain,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = entry.appName.ifBlank { stringResource(R.string.private_dns_activity_unknown_app) } + " · $time",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Surface(
            color = color.copy(alpha = 0.12f),
            shape = RoundedCornerShape(6.dp)
        ) {
            Text(
                text = if (blocked) {
                    reasonLabel(entry.blockedBy, securityFilterIds)
                } else {
                    stringResource(R.string.private_dns_activity_allowed)
                },
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = color,
                maxLines = 1,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
            )
        }
    }
}

@Composable
private fun reasonLabel(blockedBy: String, securityFilterIds: Set<String>): String {
    val sources = BlockSource.resolveSources(blockedBy, securityFilterIds)
    return when {
        BlockSource.SECURITY in sources -> stringResource(R.string.private_dns_reason_security)
        BlockSource.FIREWALL in sources -> stringResource(R.string.private_dns_reason_firewall)
        BlockSource.CUSTOM_RULE in sources -> stringResource(R.string.private_dns_reason_custom)
        BlockSource.UPSTREAM_DNS in sources -> stringResource(R.string.private_dns_reason_upstream)
        else -> stringResource(R.string.private_dns_reason_filter_list)
    }
}

/* ------------------------------------------------------------------ */
/* Protection                                                          */
/* ------------------------------------------------------------------ */

@Composable
fun ProtectionTab(
    state: ProtectionUiState,
    onToggleList: (FilterList) -> Unit,
    onToggleGroup: (ProtectionGroup, Boolean) -> Unit,
    onRecommended: () -> Unit,
    onDisableAll: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 4.dp,
            bottom = 24.dp + LocalFloatingBottomBarPadding.current
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SettingsCard {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = stringResource(R.string.private_dns_protection_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = stringResource(R.string.private_dns_protection_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ProtectionStat(
                            modifier = Modifier.weight(1f),
                            label = stringResource(R.string.private_dns_protection_active),
                            value = "${state.enabledCount}/${state.totalCount}",
                            color = UiBlue
                        )
                        ProtectionStat(
                            modifier = Modifier.weight(1f),
                            label = stringResource(R.string.private_dns_protection_domains),
                            value = compactCount(state.domainCount),
                            color = UiGreen
                        )
                        ProtectionStat(
                            modifier = Modifier.weight(1f),
                            label = stringResource(R.string.private_dns_protection_security),
                            value = "${state.securityEnabled}/${state.securityTotal}",
                            color = UiPurple
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilledTonalButton(
                            onClick = onRecommended,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(stringResource(R.string.private_dns_protection_recommended))
                        }
                        FilledTonalButton(
                            onClick = onDisableAll,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(stringResource(R.string.private_dns_protection_all_off))
                        }
                    }
                }
            }
        }

        if (state.groups.isEmpty()) {
            item {
                SettingsCard {
                    Text(
                        text = stringResource(R.string.private_dns_protection_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp)
                    )
                }
            }
        } else {
            items(state.groups, key = { it.id }) { group ->
                ProtectionGroupCard(
                    group = group,
                    onToggleList = onToggleList,
                    onToggleGroup = onToggleGroup
                )
            }
        }

        item {
            SourcesCard(state)
        }
    }
}

@Composable
private fun ProtectionStat(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary.copy(alpha = 0.75f),
            letterSpacing = 0.4.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = color
        )
    }
}

@Composable
private fun ProtectionGroupCard(
    group: ProtectionGroup,
    onToggleList: (FilterList) -> Unit,
    onToggleGroup: (ProtectionGroup, Boolean) -> Unit
) {
    var expanded by rememberSaveable(group.id) { mutableStateOf(false) }
    val color = groupColor(group.id)

    SettingsCard {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SettingIconBadge(
                    icon = groupIcon(group.id),
                    tint = color
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = protectionGroupLabel(group.id),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = stringResource(
                            R.string.private_dns_protection_lists,
                            group.enabledCount,
                            group.lists.size
                        ) + " · " + stringResource(
                            R.string.private_dns_protection_domain_count,
                            group.domainCount
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }
                Switch(
                    checked = group.isOn,
                    onCheckedChange = { onToggleGroup(group, it) }
                )
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                    imageVector = if (expanded) {
                        Icons.Default.KeyboardArrowUp
                    } else {
                        Icons.Default.KeyboardArrowDown
                    },
                    contentDescription = stringResource(
                        if (expanded) {
                            R.string.private_dns_protection_collapse
                        } else {
                            R.string.private_dns_protection_expand
                        }
                    ),
                    tint = TextSecondary,
                    modifier = Modifier.size(20.dp)
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column {
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.08f)
                    )
                    group.lists.forEachIndexed { index, list ->
                        ProtectionListRow(
                            list = list,
                            onToggle = { onToggleList(list) }
                        )
                        if (index != group.lists.lastIndex) {
                            HorizontalDivider(
                                modifier = Modifier.padding(start = 16.dp),
                                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.06f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProtectionListRow(
    list: FilterList,
    onToggle: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onToggle() }
            .padding(horizontal = 16.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = list.name,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (list.description.isNotBlank()) {
                Text(
                    text = list.description,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = stringResource(
                    R.string.private_dns_protection_domain_count,
                    list.domainCount.coerceAtLeast(list.ruleCount).toLong()
                ),
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary.copy(alpha = 0.8f)
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Switch(
            checked = list.isEnabled,
            onCheckedChange = null
        )
    }
}

@Composable
private fun SourcesCard(state: ProtectionUiState) {
    val enabled = state.groups
        .flatMap { it.lists }
        .filter { it.isEnabled }
        .sortedByDescending { it.domainCount }
        .take(6)

    SettingsCard {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SettingIconBadge(
                    icon = Icons.Default.FilterList,
                    tint = UiAmber
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = stringResource(R.string.private_dns_protection_sources),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = stringResource(R.string.private_dns_protection_sources_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }
            if (enabled.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                enabled.forEach { list ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(5.dp)
                                .background(UiGreen, CircleShape)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = list.name,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = compactCount(list.domainCount.toLong()),
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = FontFamily.Monospace,
                            color = TextSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun protectionGroupLabel(id: String): String = when (id) {
    "security" -> stringResource(R.string.private_dns_protection_group_security)
    "ads" -> stringResource(R.string.private_dns_protection_group_ads)
    "privacy" -> stringResource(R.string.private_dns_protection_group_privacy)
    "social" -> stringResource(R.string.private_dns_protection_group_social)
    "regional" -> stringResource(R.string.private_dns_protection_group_regional)
    "annoyances" -> stringResource(R.string.private_dns_protection_group_annoyances)
    else -> stringResource(R.string.private_dns_protection_group_other)
}

private fun groupColor(id: String): Color = when (id) {
    "security" -> UiPurple
    "ads" -> UiRed
    "privacy" -> UiBlue
    "social" -> Color(0xFFEC4899)
    "regional" -> UiGreen
    "annoyances" -> UiAmber
    else -> TextSecondary
}

private fun groupIcon(id: String): ImageVector = when (id) {
    "security" -> Icons.Default.Security
    "ads" -> Icons.Default.Block
    "privacy" -> Icons.Default.Shield
    "social" -> Icons.Default.Apps
    "regional" -> Icons.Default.Public
    else -> Icons.Default.FilterList
}

private fun compactCount(value: Long): String = when {
    value >= 1_000_000 -> String.format(Locale.US, "%.1fM", value / 1_000_000.0)
    value >= 1_000 -> String.format(Locale.US, "%.1fK", value / 1_000.0)
    else -> value.toString()
}
