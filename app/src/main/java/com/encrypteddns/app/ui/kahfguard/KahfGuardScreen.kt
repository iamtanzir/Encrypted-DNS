package com.encrypteddns.app.ui.kahfguard

import android.app.TimePickerDialog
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.encrypteddns.app.data.entities.BedtimeWindow
import com.encrypteddns.app.data.entities.KahfContentFilter
import com.encrypteddns.app.data.entities.KahfGuardLevel
import com.encrypteddns.app.ui.component.LiquidGlassSwitch
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel

/**
 * Family protection hub: applies the Kahf Guard DNS tiers and reproduces the
 * router's content, schedule and PIN controls with on-device settings.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KahfGuardScreen(
    onNavigateBack: () -> Unit,
    onNavigateToApps: () -> Unit = {},
    onNavigateToActivity: () -> Unit = {},
    showBackButton: Boolean = true,
    viewModel: KahfGuardViewModel = koinViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    var unlocked by remember(state.pinEnabled) { mutableStateOf(!state.pinEnabled) }
    var pendingAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    var showPinSetup by remember { mutableStateOf(false) }
    var showPinRemove by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { snackbar.showSnackbar(it) }
    }

    fun guarded(action: () -> Unit) {
        if (unlocked || !state.pinEnabled) action() else pendingAction = action
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(
                title = { Text("Kahf Guard") },
                windowInsets = if (showBackButton) TopAppBarDefaults.windowInsets else androidx.compose.foundation.layout.WindowInsets(0, 0, 0, 0),
                navigationIcon = {
                    if (showBackButton) {
                        IconButton(onClick = onNavigateBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back"
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    StatusCard(
                        state = state,
                        onEnableFamily = { guarded { viewModel.enableFamilyDefaults() } }
                    )
                }

                item {
                    SectionCard(
                        icon = Icons.Outlined.Shield,
                        title = "Protection level",
                        subtitle = "The Kahf Guard DNS address does the filtering on the server."
                    ) {
                        KahfGuardLevel.entries.forEach { level ->
                            LevelRow(
                                level = level,
                                selected = state.level == level,
                                applied = state.activeLevel == level,
                                onClick = { guarded { viewModel.applyLevel(level) } }
                            )
                        }
                    }
                }

                item {
                    SectionCard(
                        icon = Icons.Outlined.Lock,
                        title = "Safe search",
                        subtitle = "Force safe results on search engines and YouTube."
                    ) {
                        ToggleRow(
                            title = "SafeSearch",
                            description = "Bing, Google and DuckDuckGo safe results.",
                            checked = state.safeSearch,
                            onCheckedChange = { guarded { viewModel.setSafeSearch(it) } }
                        )
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                        )
                        ToggleRow(
                            title = "YouTube Restricted Mode",
                            description = "Hides mature videos on YouTube.",
                            checked = state.youtubeRestricted,
                            onCheckedChange = { guarded { viewModel.setYoutubeRestricted(it) } }
                        )
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                        )
                        ToggleRow(
                            title = "Block VPN / Tor / DoH bypass",
                            description = "Apps cannot skip filtering with their own DNS.",
                            checked = state.blockDohBypass,
                            onCheckedChange = { guarded { viewModel.setBlockDohBypass(it) } }
                        )
                    }
                }

                item {
                    SectionCard(
                        icon = Icons.Outlined.Block,
                        title = "Content filters",
                        subtitle = "Block categories on this device, even without the router."
                    ) {
                        KahfContentFilter.CONTENT_FILTERS.forEachIndexed { index, filter ->
                            if (index > 0) {
                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                )
                            }
                            ToggleRow(
                                title = filter.title,
                                description = filter.description,
                                checked = state.contentFilters[filter] == true,
                                onCheckedChange = { enabled ->
                                    guarded { viewModel.setContentFilter(filter, enabled) }
                                }
                            )
                        }
                    }
                }

                item {
                    SectionCard(
                        icon = Icons.Outlined.Shield,
                        title = "Extra protection",
                        subtitle = "Lists that run inside the app's DNS engine."
                    ) {
                        KahfContentFilter.PROTECTION_FILTERS.forEachIndexed { index, filter ->
                            if (index > 0) {
                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                )
                            }
                            ToggleRow(
                                title = filter.title,
                                description = filter.description,
                                checked = state.contentFilters[filter] == true,
                                onCheckedChange = { enabled ->
                                    guarded { viewModel.setContentFilter(filter, enabled) }
                                }
                            )
                        }
                    }
                }

                item {
                    SectionCard(
                        icon = Icons.Outlined.AccessTime,
                        title = "Bedtime",
                        subtitle = "Pause internet for every app inside the window."
                    ) {
                        ToggleRow(
                            title = if (state.bedtimeActive) "Bedtime active now" else "Automatic off-time",
                            description = if (state.bedtimeActive) {
                                "Internet is paused until ${BedtimeWindow.format(state.bedtime.endMinute)}"
                            } else {
                                "Every day ${BedtimeWindow.format(state.bedtime.startMinute)} – ${
                                    BedtimeWindow.format(state.bedtime.endMinute)
                                }"
                            },
                            checked = state.bedtime.enabled,
                            onCheckedChange = { enabled ->
                                guarded { viewModel.setBedtime(state.bedtime.copy(enabled = enabled)) }
                            }
                        )
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    showTimePicker(context, state.bedtime.startMinute) { minute ->
                                        guarded {
                                            viewModel.setBedtime(state.bedtime.copy(startMinute = minute))
                                        }
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Start ${BedtimeWindow.format(state.bedtime.startMinute)}")
                            }
                            OutlinedButton(
                                onClick = {
                                    showTimePicker(context, state.bedtime.endMinute) { minute ->
                                        guarded {
                                            viewModel.setBedtime(state.bedtime.copy(endMinute = minute))
                                        }
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("End ${BedtimeWindow.format(state.bedtime.endMinute)}")
                            }
                        }
                    }
                }

                item {
                    SectionCard(
                        icon = Icons.Outlined.Lock,
                        title = "Parental PIN",
                        subtitle = "Protect level, filter and bedtime changes from children."
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (state.pinEnabled) "PIN is enabled" else "No PIN set",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = if (state.pinEnabled) {
                                        "Settings stay locked until the PIN is entered."
                                    } else {
                                        "Set a 4–8 digit PIN for this device."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            if (state.pinEnabled) {
                                OutlinedButton(onClick = { showPinRemove = true }) {
                                    Text("Remove")
                                }
                            } else {
                                Button(onClick = { showPinSetup = true }) {
                                    Text("Set PIN")
                                }
                            }
                        }
                    }
                }

                item {
                    SectionCard(
                        icon = Icons.Outlined.Apps,
                        title = "Apps & time limits",
                        subtitle = "${state.protectedApps} app(s) currently blocked with their own schedule."
                    ) {
                        CardRow(
                            title = "Manage app control",
                            description = "Block apps, set per-app time windows.",
                            onClick = onNavigateToApps
                        )
                    }
                }

                item {
                    SectionCard(
                        icon = Icons.Outlined.BarChart,
                        title = "Activity",
                        subtitle = "${state.blockedToday} request(s) blocked since midnight."
                    ) {
                        CardRow(
                            title = "Open activity dashboard",
                            description = "Blocked domains, per-app usage and history.",
                            onClick = onNavigateToActivity
                        )
                    }
                }

                item {
                    Text(
                        text = "Kahf Guard filters traffic on the DNS server itself, " +
                            "so it protects every browser and app on this phone. " +
                            "The lists above add the same categories locally when " +
                            "the resolver is not reachable.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }
            }
        }
    }

    if (showPinSetup) {
        PinDialog(
            title = "Set parental PIN",
            confirmLabel = "Save",
            onDismiss = { showPinSetup = false },
            onConfirm = { pin ->
                viewModel.setPin(pin)
                showPinSetup = false
            }
        )
    }

    if (showPinRemove) {
        PinDialog(
            title = "Enter current PIN",
            confirmLabel = "Remove",
            onDismiss = { showPinRemove = false },
            onConfirm = { pin ->
                viewModel.removePin(pin)
                showPinRemove = false
            }
        )
    }

    pendingAction?.let { action ->
        PinDialog(
            title = "Parental PIN required",
            confirmLabel = "Unlock",
            onDismiss = { pendingAction = null },
            onConfirm = { pin ->
                scope.launch {
                    if (viewModel.verifyPin(pin)) {
                        unlocked = true
                        pendingAction = null
                        action()
                    } else {
                        snackbar.showSnackbar("Wrong PIN")
                    }
                }
            }
        )
    }
}

@Composable
private fun StatusCard(state: KahfGuardUiState, onEnableFamily: () -> Unit) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.Shield,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (state.applied) {
                            "Kahf Guard ${state.level.id} is applied"
                        } else {
                            "Kahf Guard is not applied"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = when {
                            !state.applied ->
                                "Apply a level to route this phone through the Kahf Guard resolver."
                            state.protectionOn ->
                                "${state.blockedToday} request(s) blocked since midnight."
                            else ->
                                "Configured, but the protection tunnel is stopped."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = onEnableFamily,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (state.applied) "Re-apply family defaults" else "Enable family protection")
            }
        }
    }
}

@Composable
private fun SectionCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    content: @Composable () -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            content()
        }
    }
}

@Composable
private fun LevelRow(
    level: KahfGuardLevel,
    selected: Boolean,
    applied: Boolean,
    onClick: () -> Unit
) {
    val description = when (level) {
        KahfGuardLevel.LOW -> "Low — adult, gambling, dating and harmful sites."
        KahfGuardLevel.MEDIUM -> "Medium — Low plus enforced SafeSearch."
        KahfGuardLevel.HIGH -> "High — Medium plus YouTube Restricted Mode."
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 2.dp)
    ) {
        RadioButton(selected = selected, onClick = onClick)
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(vertical = 8.dp)
        ) {
            Text(
                text = level.id.replaceFirstChar { it.uppercase() },
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (applied) {
                Text(
                    text = "Active",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun ToggleRow(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        LiquidGlassSwitch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun CardRow(title: String, description: String, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.5f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun PinDialog(
    title: String,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var pin by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = pin,
                onValueChange = { value ->
                    if (value.length <= 8 && value.all { it.isDigit() }) pin = value
                },
                label = { Text("PIN") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                visualTransformation = PasswordVisualTransformation()
            )
        },
        confirmButton = {
            TextButton(
                enabled = pin.length >= 4,
                onClick = { onConfirm(pin) }
            ) { Text(confirmLabel) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

private fun showTimePicker(
    context: android.content.Context,
    minuteOfDay: Int,
    onPicked: (Int) -> Unit
) {
    TimePickerDialog(
        context,
        { _, hour, minute -> onPicked(hour * 60 + minute) },
        minuteOfDay / 60,
        minuteOfDay % 60,
        true
    ).show()
}
