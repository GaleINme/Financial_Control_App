package com.example.financialcontrolapp.ui.health

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.ImageSearch
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MonitorHeart
import androidx.compose.material.icons.rounded.Nightlight
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.health.connect.client.PermissionController
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.financialcontrolapp.data.local.entity.AiInsightEntity
import com.example.financialcontrolapp.data.local.entity.HealthSnapshotEntity
import com.example.financialcontrolapp.service.health.HealthConnectAvailability
import com.example.financialcontrolapp.ui.components.AiShimmerCard
import com.example.financialcontrolapp.ui.components.AppCard
import com.example.financialcontrolapp.ui.components.EmptyStateView
import com.example.financialcontrolapp.ui.components.HealthConnectDisclosureDialog
import com.example.financialcontrolapp.ui.components.InlineStatusBanner
import com.example.financialcontrolapp.ui.components.MetricRing
import com.example.financialcontrolapp.ui.components.SectionHeader
import com.example.financialcontrolapp.ui.components.StatusPill
import com.example.financialcontrolapp.ui.components.formatDurationMinutes
import com.example.financialcontrolapp.ui.components.formatRelativeTime
import com.example.financialcontrolapp.ui.theme.AppTheme
import com.example.financialcontrolapp.ui.theme.tabular
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun HealthScreen(viewModel: HealthViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var showManualDialog by remember { mutableStateOf(false) }
    var showHcDisclosureDialog by remember { mutableStateOf(false) }

    val hcPermissionLauncher = rememberLauncherForActivityResult(
        contract = PermissionController.createRequestPermissionResultContract(),
    ) { granted ->
        viewModel.refreshPermissionsStatus()
        if (granted.isNotEmpty()) {
            viewModel.syncNow(days = 30)
        }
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

    HealthContent(
        state = state,
        onSyncNow = { viewModel.syncNow(30) },
        onGrantPermissions = {
            when (state.availability) {
                HealthConnectAvailability.UPDATE_REQUIRED -> {
                    runCatching {
                        context.startActivity(
                            viewModel.healthRepository.healthConnectManager.buildHealthConnectInstallIntent(),
                        )
                    }
                }
                HealthConnectAvailability.AVAILABLE -> {
                    showHcDisclosureDialog = true
                }
                HealthConnectAvailability.UNAVAILABLE -> Unit
            }
        },
        onOpenHcSettings = {
            runCatching {
                context.startActivity(
                    viewModel.healthRepository.healthConnectManager.buildHealthConnectSettingsIntent(),
                )
            }
        },
        onUploadScreenshot = {
            screenshotPicker.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
            )
        },
        onOpenManualInput = { showManualDialog = true },
        onRunAiAnalysis = viewModel::runAiHealthAnalysis,
        onClearMessages = viewModel::clearMessages,
    )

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

    if (showHcDisclosureDialog) {
        HealthConnectDisclosureDialog(
            onAcceptAndContinue = {
                showHcDisclosureDialog = false
                hcPermissionLauncher.launch(
                    viewModel.healthRepository.healthConnectManager.requiredPermissions,
                )
            },
            onDismiss = { showHcDisclosureDialog = false },
        )
    }
}

@Composable
fun HealthContent(
    state: HealthUiState,
    onSyncNow: () -> Unit,
    onGrantPermissions: () -> Unit,
    onOpenHcSettings: () -> Unit,
    onUploadScreenshot: () -> Unit,
    onOpenManualInput: () -> Unit,
    onRunAiAnalysis: () -> Unit,
    onClearMessages: () -> Unit,
) {
    val colors = AppTheme.colors
    val haptic = LocalHapticFeedback.current

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // 1. Compact Sync Status Pill Header
        item {
            SyncStatusPillCard(
                state = state,
                onRefresh = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    if (state.allPermissionsGranted) onSyncNow() else onGrantPermissions()
                },
                onOpenSettings = onOpenHcSettings,
            )
        }

        if (state.isSyncing) {
            item {
                AiShimmerCard(
                    label = "Syncing wellness records via Health Connect…",
                    accentColor = colors.health,
                )
            }
        }
        if (state.isParsingScreenshot) {
            item {
                AiShimmerCard(
                    label = "Extracting Stress & Energy Score from screenshot…",
                    accentColor = colors.secondaryAccent,
                )
            }
        }

        state.errorMessage?.let { err ->
            item {
                InlineStatusBanner(
                    icon = Icons.Rounded.Warning,
                    title = "Health Notice",
                    message = err,
                    accent = colors.negative,
                    actionLabel = "OK",
                    onAction = onClearMessages,
                )
            }
        }
        state.statusMessage?.let { msg ->
            item {
                InlineStatusBanner(
                    icon = Icons.Rounded.Check,
                    title = "Health Synced",
                    message = msg,
                    accent = colors.positive,
                    actionLabel = "OK",
                    onAction = onClearMessages,
                )
            }
        }

        // 2. Metric 2x2 Bento Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    StepsBentoTile(
                        steps = state.latestSnapshot?.steps ?: 0L,
                        target = state.dailyStepTarget,
                        avg7d = state.avgSteps7d,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                    )
                    SleepBentoTile(
                        sleepMinutes = state.latestSnapshot?.sleepDurationMinutes ?: 0,
                        avg7dMinutes = state.avgSleepMinutes7d,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    RestingHrSparklineTile(
                        latestHr = state.latestSnapshot?.restingHeartRateBpm,
                        recentHrs = state.snapshots.take(7).reversed().mapNotNull { it.restingHeartRateBpm },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                    )
                    ActiveCaloriesBentoTile(
                        activeKcal = state.latestSnapshot?.activeCaloriesBurned ?: 0,
                        totalKcal = state.latestSnapshot?.totalCaloriesBurned ?: 0,
                        exerciseMinutes = state.latestSnapshot?.exerciseMinutes ?: 0,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                    )
                }
            }
        }

        // 3. AI Health Conclusion Card
        item {
            AiHealthConclusionCard(
                state = state,
                onAnalyze = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onRunAiAnalysis()
                },
                onUploadScreenshot = onUploadScreenshot,
                onManualInput = onOpenManualInput,
            )
        }

        // 4. Cached Daily History / Empty State
        item {
            SectionHeader(
                title = "Daily Recovery History",
                subtitle = "${state.snapshots.size} days cached locally",
            )
        }

        if (state.snapshots.isEmpty()) {
            item {
                EmptyStateView(
                    icon = Icons.Rounded.HealthAndSafety,
                    title = "Connect Health Connect",
                    description = "Grant Health Connect read access to sync steps, sleep, resting HR, and active burn locally.",
                    accentColor = colors.health,
                    actionLabel = "Connect Health Connect",
                    onAction = onGrantPermissions,
                )
            }
        } else {
            items(state.snapshots.take(14), key = { it.dateEpochDay }) { snap ->
                HealthHistoryRow(snap)
            }
        }
    }
}

@Composable
private fun SyncStatusPillCard(
    state: HealthUiState,
    onRefresh: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val colors = AppTheme.colors
    val connected = state.availability == HealthConnectAvailability.AVAILABLE && state.allPermissionsGranted
    val dotColor = when {
        connected -> colors.health
        state.availability == HealthConnectAvailability.UNAVAILABLE -> colors.negative
        else -> colors.food
    }
    val headline = when {
        connected -> "Synced with Health Connect"
        state.availability == HealthConnectAvailability.UPDATE_REQUIRED -> "Health Connect update required"
        state.availability == HealthConnectAvailability.UNAVAILABLE -> "Health Connect unavailable on device"
        else -> "Connect Health Connect (${state.grantedPermissionsCount}/${state.totalRequiredPermissions})"
    }
    val subline = state.latestSnapshot?.let {
        "Last synced ${formatRelativeTime(it.updatedAt)}"
    } ?: "Tap refresh to sync 30 days"

    AppCard(
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        cornerRadius = 18.dp,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(dotColor),
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = headline,
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subline,
                    style = MaterialTheme.typography.labelSmall.tabular(),
                    color = colors.textSecondary,
                )
            }
            if (!connected && state.availability == HealthConnectAvailability.AVAILABLE) {
                TextButton(onClick = onRefresh) {
                    Text("Connect", color = colors.health, style = MaterialTheme.typography.labelLarge)
                }
            } else {
                IconButton(
                    onClick = onRefresh,
                    enabled = !state.isSyncing && state.availability != HealthConnectAvailability.UNAVAILABLE,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(colors.elevatedSurface),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Sync now",
                        tint = colors.health,
                        modifier = Modifier.size(19.dp),
                    )
                }
            }
            if (state.availability == HealthConnectAvailability.AVAILABLE) {
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(colors.elevatedSurface),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.HealthAndSafety,
                        contentDescription = "Health Connect Settings",
                        tint = colors.textSecondary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun StepsBentoTile(
    steps: Long,
    target: Int,
    avg7d: Long,
    modifier: Modifier = Modifier,
) {
    val colors = AppTheme.colors
    val progress = (steps.toFloat() / target.coerceAtLeast(1)).coerceIn(0f, 1f)
    AppCard(modifier = modifier, verticalSpacing = 10.dp) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                Icons.AutoMirrored.Rounded.DirectionsWalk,
                contentDescription = null,
                tint = colors.health,
                modifier = Modifier.size(16.dp),
            )
            Text("Steps", style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
        }
        Text(
            text = String.format(Locale.US, "%,d", steps),
            style = MaterialTheme.typography.headlineMedium.tabular(),
            color = colors.textPrimary,
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(50))
                .background(colors.elevatedSurface),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(progress)
                    .height(6.dp)
                    .clip(RoundedCornerShape(50))
                    .background(colors.health),
            )
        }
        Text(
            text = "7d avg ${String.format(Locale.US, "%,d", avg7d)}",
            style = MaterialTheme.typography.labelSmall.tabular(),
            color = colors.textMuted,
        )
    }
}

@Composable
private fun SleepBentoTile(
    sleepMinutes: Int,
    avg7dMinutes: Int,
    modifier: Modifier = Modifier,
) {
    val colors = AppTheme.colors
    val sleepGoalMinutes = 480f // 8h visual benchmark
    val ratio = (sleepMinutes / sleepGoalMinutes).coerceIn(0f, 1f)
    AppCard(modifier = modifier, verticalSpacing = 10.dp) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                Icons.Rounded.Nightlight,
                contentDescription = null,
                tint = colors.secondaryAccent,
                modifier = Modifier.size(16.dp),
            )
            Text("Sleep", style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
        }
        Text(
            text = formatDurationMinutes(sleepMinutes),
            style = MaterialTheme.typography.headlineMedium.tabular(),
            color = colors.textPrimary,
        )
        // Sleep duration bar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(50))
                .background(colors.elevatedSurface),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(ratio)
                    .height(6.dp)
                    .clip(RoundedCornerShape(50))
                    .background(colors.secondaryAccent),
            )
        }
        Text(
            text = "7d avg ${formatDurationMinutes(avg7dMinutes)}",
            style = MaterialTheme.typography.labelSmall.tabular(),
            color = colors.textMuted,
        )
    }
}

@Composable
private fun RestingHrSparklineTile(
    latestHr: Int?,
    recentHrs: List<Int>,
    modifier: Modifier = Modifier,
) {
    val colors = AppTheme.colors
    AppCard(modifier = modifier, verticalSpacing = 8.dp) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                Icons.Rounded.MonitorHeart,
                contentDescription = null,
                tint = colors.negative,
                modifier = Modifier.size(16.dp),
            )
            Text("Resting HR", style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
        }
        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = latestHr?.toString() ?: "—",
                style = MaterialTheme.typography.headlineMedium.tabular(),
                color = colors.textPrimary,
            )
            if (latestHr != null) {
                Text(
                    text = "bpm",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textMuted,
                    modifier = Modifier.padding(bottom = 4.dp),
                )
            }
        }
        // Mini Sparkline
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(28.dp),
        ) {
            val pts = if (recentHrs.size >= 2) recentHrs else listOf(62, 60, 61, 59, 58)
            val minV = pts.min().toFloat()
            val maxV = pts.max().toFloat()
            val range = (maxV - minV).coerceAtLeast(4f)
            val stepX = size.width / (pts.size - 1).coerceAtLeast(1)
            val padY = 4.dp.toPx()
            val usableH = (size.height - padY * 2).coerceAtLeast(4f)

            val path = Path()
            pts.forEachIndexed { idx, hr ->
                val x = idx * stepX
                val norm = (hr - minV) / range
                val y = size.height - padY - norm * usableH
                if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            val lineColor = if (recentHrs.size >= 2) colors.negative else colors.border
            drawPath(
                path = path,
                color = lineColor,
                style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
            // Highlight last point
            val lastX = (pts.size - 1) * stepX
            val lastY = size.height - padY - ((pts.last() - minV) / range) * usableH
            drawCircle(color = lineColor, radius = 3.5.dp.toPx(), center = Offset(lastX, lastY))
        }
        Text(
            text = if (recentHrs.size >= 2) "7-day trend" else "Sync to plot trend",
            style = MaterialTheme.typography.labelSmall,
            color = colors.textMuted,
        )
    }
}

@Composable
private fun ActiveCaloriesBentoTile(
    activeKcal: Int,
    totalKcal: Int,
    exerciseMinutes: Int,
    modifier: Modifier = Modifier,
) {
    val colors = AppTheme.colors
    AppCard(modifier = modifier, verticalSpacing = 8.dp) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                Icons.Rounded.LocalFireDepartment,
                contentDescription = null,
                tint = colors.food,
                modifier = Modifier.size(16.dp),
            )
            Text("Active Burn", style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
        }
        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = String.format(Locale.US, "%,d", activeKcal),
                style = MaterialTheme.typography.headlineMedium.tabular(),
                color = colors.textPrimary,
            )
            Text(
                text = "kcal",
                style = MaterialTheme.typography.labelSmall,
                color = colors.textMuted,
                modifier = Modifier.padding(bottom = 4.dp),
            )
        }
        StatusPill(
            text = "${exerciseMinutes}m exercise",
            accentColor = colors.food,
            tabular = true,
        )
        Text(
            text = "Total ${String.format(Locale.US, "%,d", totalKcal)} kcal",
            style = MaterialTheme.typography.labelSmall.tabular(),
            color = colors.textMuted,
        )
    }
}

@Composable
private fun AiHealthConclusionCard(
    state: HealthUiState,
    onAnalyze: () -> Unit,
    onUploadScreenshot: () -> Unit,
    onManualInput: () -> Unit,
) {
    val colors = AppTheme.colors
    val wellnessScore = computeWellnessScore(state)
    val (statusLabel, statusColor) = when {
        wellnessScore >= 78 -> "OPTIMAL" to colors.health
        wellnessScore >= 55 -> "STEADY" to colors.food
        else -> "NEEDS ATTENTION" to colors.negative
    }

    if (state.isAnalyzing) {
        AiShimmerCard(
            label = "Gemini AI evaluating 14-day sleep, HR & activity recovery…",
            accentColor = colors.health,
        )
        return
    }

    AppCard(
        borderBrush = Brush.linearGradient(
            listOf(
                statusColor.copy(alpha = 0.6f),
                colors.secondaryAccent.copy(alpha = 0.45f),
            ),
        ),
        verticalSpacing = 14.dp,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                StatusPill(
                    text = statusLabel,
                    accentColor = statusColor,
                    leadingIcon = Icons.Rounded.Favorite,
                )
                Text(
                    text = state.latestAnalysis?.title ?: "AI Health Conclusion",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                )
                Text(
                    text = state.latestAnalysis?.let { "Analyzed ${formatRelativeTime(it.createdAt)}" }
                        ?: "Combines Health Connect & nutrition",
                    style = MaterialTheme.typography.labelSmall.tabular(),
                    color = colors.textMuted,
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            MetricRing(
                progress = wellnessScore / 100f,
                color = statusColor,
                size = 76.dp,
                strokeWidth = 7.5.dp,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "$wellnessScore",
                        style = MaterialTheme.typography.titleLarge.tabular(),
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary,
                    )
                    Text(
                        text = "SCORE",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textMuted,
                    )
                }
            }
        }

        if (state.latestAnalysis != null) {
            Text(
                text = state.latestAnalysis.summary,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary,
            )
            if (state.recommendations.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    state.recommendations.forEachIndexed { index, rec ->
                        val (priorityLabel, priorityColor) = when (index) {
                            0 -> "HIGH" to colors.negative
                            1, 2 -> "MEDIUM" to colors.food
                            else -> "LOW" to colors.health
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(colors.elevatedSurface)
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Top,
                        ) {
                            StatusPill(text = priorityLabel, accentColor = priorityColor)
                            Text(
                                text = rec,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textPrimary,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        } else {
            Text(
                text = "Generate a concise physical readiness conclusion and prioritized action cards based on your 14-day sleep, activity, heart rate, and meals.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
            )
        }

        Button(
            onClick = onAnalyze,
            shape = RoundedCornerShape(50),
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(
                containerColor = colors.health,
                contentColor = if (colors.isDark) Color(0xFF042420) else Color.White,
            ),
            contentPadding = PaddingValues(vertical = 12.dp),
        ) {
            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(17.dp))
            Spacer(Modifier.width(8.dp))
            Text("Analyze Last 14 Days", style = MaterialTheme.typography.labelLarge)
        }

        // Secondary optional fallback buttons (Screenshot + Manual Stress/Energy)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedButton(
                onClick = onUploadScreenshot,
                enabled = !state.isParsingScreenshot,
                shape = RoundedCornerShape(50),
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
            ) {
                Icon(Icons.Rounded.ImageSearch, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(5.dp))
                Text("Screenshot Fallback", style = MaterialTheme.typography.labelSmall, maxLines = 1)
            }
            OutlinedButton(
                onClick = onManualInput,
                shape = RoundedCornerShape(50),
                modifier = Modifier.weight(0.85f),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
            ) {
                Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(5.dp))
                Text("Stress / Energy", style = MaterialTheme.typography.labelSmall, maxLines = 1)
            }
        }

        Text(
            text = "General wellness tracking only — not medical advice or diagnosis.",
            style = MaterialTheme.typography.labelSmall,
            color = colors.textMuted,
        )
    }
}

private fun computeWellnessScore(state: HealthUiState): Int {
    val latest = state.latestSnapshot ?: return 50
    val stepRatio = (latest.steps.toFloat() / state.dailyStepTarget.coerceAtLeast(1)).coerceIn(0f, 1.1f)
    val sleepRatio = (latest.sleepDurationMinutes / 450f).coerceIn(0f, 1.1f)
    val hrBonus = latest.restingHeartRateBpm?.let { hr ->
        when {
            hr in 48..65 -> 1.0f
            hr in 66..75 -> 0.8f
            else -> 0.6f
        }
    } ?: 0.75f
    val energyBonus = latest.energyScore?.let { it / 100f } ?: 0.75f
    val raw = (stepRatio * 30f + sleepRatio * 35f + hrBonus * 20f + energyBonus * 15f)
    return raw.toInt().coerceIn(20, 100)
}

@Composable
private fun HealthHistoryRow(snapshot: HealthSnapshotEntity) {
    val colors = AppTheme.colors
    val dateLabel = LocalDate.ofEpochDay(snapshot.dateEpochDay)
        .format(DateTimeFormatter.ofPattern("EEE, dd MMM", Locale.ENGLISH))
    AppCard(
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        cornerRadius = 16.dp,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = dateLabel,
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.textPrimary,
                )
                Text(
                    text = "Sleep ${formatDurationMinutes(snapshot.sleepDurationMinutes)} · HR ${snapshot.restingHeartRateBpm ?: "—"} bpm · ${snapshot.exerciseMinutes}m",
                    style = MaterialTheme.typography.labelSmall.tabular(),
                    color = colors.textSecondary,
                )
            }
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "${String.format(Locale.US, "%,d", snapshot.steps)} steps",
                    style = MaterialTheme.typography.labelLarge.tabular(),
                    color = colors.health,
                )
                Text(
                    text = "${snapshot.activeCaloriesBurned} active kcal",
                    style = MaterialTheme.typography.labelSmall.tabular(),
                    color = colors.food,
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
    val colors = AppTheme.colors
    var stressText by remember { mutableStateOf(currentStress?.toString().orEmpty()) }
    var energyText by remember { mutableStateOf(currentEnergy?.toString().orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        title = { Text("Today's Stress & Energy Score", color = colors.textPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Optional wellness metrics (0–100) not exported to Health Connect.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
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

@PreviewLightDark
@Composable
private fun HealthScreenPreview() {
    val today = LocalDate.now().toEpochDay()
    val snaps = (0..6).map { i ->
        HealthSnapshotEntity(
            dateEpochDay = today - i,
            steps = 8420L - i * 420L,
            sleepDurationMinutes = 456 - i * 12,
            restingHeartRateBpm = 57 + (i % 4),
            activeCaloriesBurned = 480 - i * 25,
            totalCaloriesBurned = 2240 - i * 30,
            exerciseMinutes = 42,
            energyScore = 84,
        )
    }
    AppTheme {
        HealthContent(
            state = HealthUiState(
                availability = HealthConnectAvailability.AVAILABLE,
                grantedPermissionsCount = 7,
                totalRequiredPermissions = 7,
                allPermissionsGranted = true,
                snapshots = snaps,
                latestSnapshot = snaps.first(),
                avgSteps7d = 7680L,
                avgSleepMinutes7d = 438,
                latestAnalysis = AiInsightEntity(
                    module = AiInsightEntity.MODULE_HEALTH,
                    title = "Strong Recovery & Aerobic Readiness",
                    summary = "Resting HR stabilized at 57 bpm with consistent 7.5h sleep across the past week.",
                    actionItemsJson = "[]",
                ),
                recommendations = listOf(
                    "Maintain bedtime within 30 minutes of 11:00 PM to preserve deep sleep.",
                    "Add 15 minutes of Zone 2 brisk walking after lunch to hit 9,000 steps.",
                    "Hydrate with electrolytes after evening exercise sessions.",
                ),
            ),
            onSyncNow = {},
            onGrantPermissions = {},
            onOpenHcSettings = {},
            onUploadScreenshot = {},
            onOpenManualInput = {},
            onRunAiAnalysis = {},
            onClearMessages = {},
        )
    }
}
