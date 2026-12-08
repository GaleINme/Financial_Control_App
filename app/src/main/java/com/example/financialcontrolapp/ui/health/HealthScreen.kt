package com.example.financialcontrolapp.ui.health

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.ImageSearch
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.health.connect.client.PermissionController
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.financialcontrolapp.data.local.entity.HealthSnapshotEntity
import com.example.financialcontrolapp.service.health.HealthConnectAvailability
import com.example.financialcontrolapp.ui.components.CommandCard
import com.example.financialcontrolapp.ui.components.EmptyStateCard
import com.example.financialcontrolapp.ui.components.InlineStatusBanner
import com.example.financialcontrolapp.ui.components.LoadingChipRow
import com.example.financialcontrolapp.ui.components.SectionHeader
import com.example.financialcontrolapp.ui.components.formatDurationMinutes
import com.example.financialcontrolapp.ui.theme.AmberAccent
import com.example.financialcontrolapp.ui.theme.CoralAccent
import com.example.financialcontrolapp.ui.theme.CyanAccent
import com.example.financialcontrolapp.ui.theme.EmeraldAccent
import com.example.financialcontrolapp.ui.theme.TextMuted
import com.example.financialcontrolapp.ui.theme.TextSecondary
import com.example.financialcontrolapp.ui.theme.VioletAccent
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun HealthScreen(viewModel: HealthViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var showManualDialog by remember { mutableStateOf(false) }

    val hcPermissionLauncher = rememberLauncherForActivityResult(
        contract = PermissionController.createRequestPermissionResultContract(),
    ) {
        viewModel.refreshPermissionsStatus()
        viewModel.syncNow(days = 30)
    }

    val screenshotPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            viewModel.uploadHealthScreenshot(uri)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.refreshPermissionsStatus()
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Health Connect Availability & Permissions Banner
        item {
            when (state.availability) {
                HealthConnectAvailability.UNAVAILABLE -> {
                    InlineStatusBanner(
                        icon = Icons.Rounded.Warning,
                        title = "Health Connect Unavailable",
                        message = "This device does not support Health Connect. You can still upload Samsung Health screenshots or enter metrics manually below.",
                        accent = CoralAccent,
                    )
                }
                HealthConnectAvailability.UPDATE_REQUIRED -> {
                    InlineStatusBanner(
                        icon = Icons.Rounded.HealthAndSafety,
                        title = "Health Connect Update Required",
                        message = "Install or update Health Connect from Google Play to enable Samsung Health auto-sync.",
                        accent = AmberAccent,
                        actionLabel = "Install",
                        onAction = {
                            runCatching {
                                context.startActivity(
                                    viewModel.healthRepository.healthConnectManager.buildHealthConnectInstallIntent(),
                                )
                            }
                        },
                    )
                }
                HealthConnectAvailability.AVAILABLE -> {
                    if (!state.allPermissionsGranted) {
                        InlineStatusBanner(
                            icon = Icons.Rounded.HealthAndSafety,
                            title = "Connect Health Connect (${state.grantedPermissionsCount}/${state.totalRequiredPermissions})",
                            message = "Grant read access for Steps, Sleep, Heart Rate, Calories Burned, Exercise, and Weight.",
                            accent = CyanAccent,
                            actionLabel = "Grant",
                            onAction = {
                                hcPermissionLauncher.launch(
                                    viewModel.healthRepository.healthConnectManager.requiredPermissions,
                                )
                            },
                        )
                    } else {
                        InlineStatusBanner(
                            icon = Icons.Rounded.CheckCircle,
                            title = "Health Connect Connected",
                            message = "All 7 health permissions granted. Auto-syncs every 4 hours or on demand.",
                            accent = EmeraldAccent,
                            actionLabel = "Sync Now",
                            onAction = { viewModel.syncNow(30) },
                        )
                    }
                }
            }
        }

        // Samsung Health Setup Guide Card
        item {
            CommandCard {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Rounded.Info, contentDescription = null, tint = CyanAccent)
                    Text("Samsung Health Auto-Sync Guide", style = MaterialTheme.typography.titleMedium)
                }
                Text(
                    text = "1. Open Samsung Health → Menu (⋮) → Settings → Health Connect.\n" +
                        "2. Enable 'App permissions' for Samsung Health (Allow All).\n" +
                        "3. Return here and tap 'Sync 30 Days' to cache your trends locally.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = { viewModel.syncNow(30) },
                        enabled = !state.isSyncing && state.availability == HealthConnectAvailability.AVAILABLE,
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Sync 30 Days")
                    }
                    OutlinedButton(
                        onClick = {
                            runCatching {
                                context.startActivity(
                                    viewModel.healthRepository.healthConnectManager.buildHealthConnectSettingsIntent(),
                                )
                            }
                        },
                        modifier = Modifier.weight(0.9f),
                    ) {
                        Text("HC Settings")
                    }
                }
            }
        }

        if (state.isSyncing) {
            item { CommandCard { LoadingChipRow("Syncing last 30 days from Health Connect into Room...") } }
        }
        if (state.isParsingScreenshot) {
            item { CommandCard { LoadingChipRow("Extracting Stress & Energy Score from screenshot...") } }
        }

        state.errorMessage?.let { err ->
            item {
                InlineStatusBanner(
                    icon = Icons.Rounded.Warning,
                    title = "Health Notice",
                    message = err,
                    accent = CoralAccent,
                    actionLabel = "OK",
                    onAction = { viewModel.clearMessages() },
                )
            }
        }
        state.statusMessage?.let { msg ->
            item {
                InlineStatusBanner(
                    icon = Icons.Rounded.Check,
                    title = "Health Updated",
                    message = msg,
                    accent = EmeraldAccent,
                    actionLabel = "OK",
                    onAction = { viewModel.clearMessages() },
                )
            }
        }

        // Latest Metrics Summary Grid
        item {
            val latest = state.latestSnapshot
            CommandCard {
                SectionHeader(
                    title = "Latest Vitals & 7-Day Averages",
                    subtitle = "Steps target: ${state.dailyStepTarget}/day",
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    VitalTile("Today Steps", "${latest?.steps ?: 0}", CyanAccent)
                    VitalTile("7d Avg Steps", "${state.avgSteps7d}", EmeraldAccent)
                    VitalTile("Last Sleep", formatDurationMinutes(latest?.sleepDurationMinutes ?: 0), VioletAccent)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    VitalTile(
                        "Resting HR",
                        latest?.restingHeartRateBpm?.let { "$it bpm" } ?: "—",
                        CoralAccent,
                    )
                    VitalTile("Active Burn", "${latest?.activeCaloriesBurned ?: 0} kcal", AmberAccent)
                    VitalTile(
                        "Weight",
                        latest?.weightKg?.let { String.format(Locale.US, "%.1f kg", it) } ?: "—",
                        CyanAccent,
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    VitalTile("Stress (Manual)", latest?.stressScore?.let { "$it/100" } ?: "—", AmberAccent)
                    VitalTile("Energy (Manual)", latest?.energyScore?.let { "$it/100" } ?: "—", EmeraldAccent)
                    VitalTile("Exercise", "${latest?.exerciseMinutes ?: 0} min", CyanAccent)
                }
            }
        }

        // Samsung Health Fallback (Stress & Energy Score)
        item {
            CommandCard {
                Text("Samsung Health Fallback (Stress / Energy Score)", style = MaterialTheme.typography.titleMedium)
                Text(
                    text = "For metrics Samsung Health does not export to Health Connect, upload a screenshot for AI extraction or enter values directly.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = {
                            screenshotPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                            )
                        },
                        enabled = !state.isParsingScreenshot,
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Rounded.ImageSearch, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Screenshot", maxLines = 1, softWrap = false)
                    }
                    OutlinedButton(
                        onClick = { showManualDialog = true },
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Manual Input", maxLines = 1, softWrap = false)
                    }
                }
            }
        }

        // AI Health Analysis & Recommendations
        item {
            CommandCard(borderColor = VioletAccent.copy(alpha = 0.45f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = VioletAccent)
                    Text(
                        text = state.latestAnalysis?.title ?: "AI Wellness & Recovery Analysis",
                        style = MaterialTheme.typography.titleMedium,
                    )
                }

                if (state.isAnalyzing) {
                    LoadingChipRow("Analyzing 7–14 day Health Connect & nutrition trends...")
                } else if (state.latestAnalysis != null) {
                    Text(
                        text = state.latestAnalysis!!.summary,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    if (state.recommendations.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            state.recommendations.forEach { rec ->
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.Top,
                                ) {
                                    Icon(
                                        Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = CyanAccent,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Text(text = rec, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                } else {
                    Text(
                        text = "Generate a personalized physical condition summary and 3–5 concrete recommendations combining your Health Connect trends and meal logs.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                }

                Button(
                    onClick = { viewModel.runAiHealthAnalysis() },
                    enabled = !state.isAnalyzing,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = VioletAccent,
                        contentColor = Color(0xFF14072A),
                    ),
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Analyze Last 14 Days with AI")
                }

                Text(
                    text = "Disclaimer: Insights are generated for general wellness tracking only and do not constitute medical advice or diagnosis.",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted,
                )
            }
        }

        // Daily Cached History
        item {
            SectionHeader(
                title = "Cached Daily Snapshots",
                subtitle = "${state.snapshots.size} days stored locally",
            )
        }

        if (state.snapshots.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.Favorite,
                    title = "No Health Snapshots Cached",
                    description = "Grant Health Connect permissions and tap Sync 30 Days to pull Samsung Health data locally.",
                )
            }
        } else {
            items(state.snapshots.take(14), key = { it.dateEpochDay }) { snap ->
                HealthDayRow(snap)
            }
        }
    }

    if (showManualDialog) {
        ManualStressEnergyDialog(
            currentStress = state.latestSnapshot?.stressScore,
            currentEnergy = state.latestSnapshot?.energyScore,
            onDismiss = { showManualDialog = false },
            onSave = { stress, energy ->
                viewModel.saveManualStressAndEnergy(stress, energy)
                showManualDialog = false
            },
        )
    }
}

@Composable
private fun VitalTile(label: String, value: String, color: Color) {
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextMuted)
        Text(value, style = MaterialTheme.typography.titleMedium, color = color, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun HealthDayRow(snapshot: HealthSnapshotEntity) {
    val dateLabel = LocalDate.ofEpochDay(snapshot.dateEpochDay)
        .format(DateTimeFormatter.ofPattern("EEE, dd MMM", Locale.ENGLISH))
    CommandCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text(dateLabel, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = "Sleep ${formatDurationMinutes(snapshot.sleepDurationMinutes)} · HR ${snapshot.restingHeartRateBpm ?: "—"} bpm · ${snapshot.exerciseMinutes}m exercise",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "${snapshot.steps} steps",
                    style = MaterialTheme.typography.bodyMedium,
                    color = CyanAccent,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "${snapshot.activeCaloriesBurned} active kcal",
                    style = MaterialTheme.typography.labelSmall,
                    color = AmberAccent,
                )
            }
        }
    }
}

@Composable
private fun ManualStressEnergyDialog(
    currentStress: Int?,
    currentEnergy: Int?,
    onDismiss: () -> Unit,
    onSave: (Int?, Int?) -> Unit,
) {
    var stressText by remember { mutableStateOf(currentStress?.toString().orEmpty()) }
    var energyText by remember { mutableStateOf(currentEnergy?.toString().orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Today's Stress & Energy Score") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Enter optional Samsung Health metrics (0–100) that aren't exported to Health Connect.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
                OutlinedTextField(
                    value = stressText,
                    onValueChange = { stressText = it },
                    label = { Text("Stress Score (0–100)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = energyText,
                    onValueChange = { energyText = it },
                    label = { Text("Energy Score (0–100)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val s = stressText.toIntOrNull()?.coerceIn(0, 100)
                    val e = energyText.toIntOrNull()?.coerceIn(0, 100)
                    onSave(s, e)
                },
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}
