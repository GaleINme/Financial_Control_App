package com.example.financialcontrolapp.ui.settings

import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.health.connect.client.HealthConnectClient
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.VerifiedUser
import coil3.compose.AsyncImage
import com.example.financialcontrolapp.data.preferences.UserSettings
import com.example.financialcontrolapp.data.sync.CloudSyncStatus
import com.example.financialcontrolapp.service.notifications.CommandCenterNotificationListenerService
import com.example.financialcontrolapp.ui.components.AiShimmerCard
import com.example.financialcontrolapp.ui.components.AppCard
import com.example.financialcontrolapp.ui.components.InlineStatusBanner
import com.example.financialcontrolapp.ui.components.LegalDocumentDialog
import com.example.financialcontrolapp.ui.components.LegalDocumentType
import com.example.financialcontrolapp.ui.components.NotificationAccessDisclosureDialog
import com.example.financialcontrolapp.ui.components.StatusPill
import com.example.financialcontrolapp.ui.theme.AppTheme
import com.example.financialcontrolapp.ui.theme.ThemeMode
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    isConnectingGoogle: Boolean = false,
    googleConnectError: String? = null,
    onConnectGoogleClick: () -> Unit = {},
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var notifAccessEnabled by remember {
        mutableStateOf(CommandCenterNotificationListenerService.isNotificationAccessEnabled(context))
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                notifAccessEnabled = CommandCenterNotificationListenerService.isNotificationAccessEnabled(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val exportJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri -> if (uri != null) viewModel.exportJsonBackup(uri) }

    val importJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri -> if (uri != null) viewModel.importJsonBackup(uri) }

    val exportCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv"),
    ) { uri -> if (uri != null) viewModel.exportCsvTransactions(uri) }

    val importCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri -> if (uri != null) viewModel.importCsvTransactions(uri) }

    SettingsContent(
        state = state,
        notificationAccessEnabled = notifAccessEnabled,
        isConnectingGoogle = isConnectingGoogle,
        googleConnectError = googleConnectError,
        onConnectGoogleClick = onConnectGoogleClick,
        onAutoDriveSyncChange = { viewModel.setAutoDriveSync(context, it) },
        onSyncDriveNow = viewModel::syncToGoogleDriveNow,
        onRestoreDrive = viewModel::restoreFromGoogleDrive,
        onSignOutGoogle = viewModel::signOutGoogleAccount,
        onDeleteAccount = viewModel::deleteAccountAndAllData,
        onClearAppData = viewModel::clearAppData,
        onThemeModeChange = viewModel::setThemeMode,
        onBiometricLockChange = viewModel::setBiometricLock,
        onSaveAiConfig = viewModel::saveAiConfig,
        onOpenHealthConnectSettings = {
            runCatching {
                context.startActivity(
                    Intent(HealthConnectClient.ACTION_HEALTH_CONNECT_SETTINGS).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    },
                )
            }
        },
        onOpenNotificationAccessSettings = {
            runCatching {
                context.startActivity(
                    Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    },
                )
            }
        },
        onPaymentCaptureChange = viewModel::setPaymentCapture,
        onSaveWatchedPackages = viewModel::updateWatchedPaymentPackages,
        onSaveTargets = viewModel::saveCurrencyAndTargets,
        onExportJson = { exportJsonLauncher.launch("lifeos_backup.json") },
        onImportJson = { importJsonLauncher.launch(arrayOf("application/json", "*/*")) },
        onExportCsv = { exportCsvLauncher.launch("lifeos_transactions.csv") },
        onImportCsv = {
            importCsvLauncher.launch(
                arrayOf("text/csv", "text/comma-separated-values", "text/plain", "*/*"),
            )
        },
        onClearMessages = viewModel::clearMessages,
    )
}

@Composable
fun SettingsContent(
    state: SettingsUiState,
    notificationAccessEnabled: Boolean,
    isConnectingGoogle: Boolean = false,
    googleConnectError: String? = null,
    onConnectGoogleClick: () -> Unit = {},
    onAutoDriveSyncChange: (Boolean) -> Unit,
    onSyncDriveNow: () -> Unit,
    onRestoreDrive: () -> Unit,
    onSignOutGoogle: () -> Unit,
    onDeleteAccount: () -> Unit,
    onClearAppData: (alsoClearDriveBackup: Boolean) -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onBiometricLockChange: (Boolean) -> Unit,
    onSaveAiConfig: (String, String) -> Unit,
    onOpenHealthConnectSettings: () -> Unit,
    onOpenNotificationAccessSettings: () -> Unit,
    onPaymentCaptureChange: (Boolean) -> Unit,
    onSaveWatchedPackages: (String) -> Unit,
    onSaveTargets: (String, Int, Int, Int, Int, Int, Double, Double) -> Unit,
    onExportJson: () -> Unit,
    onImportJson: () -> Unit,
    onExportCsv: () -> Unit,
    onImportCsv: () -> Unit,
    onClearMessages: () -> Unit,
) {
    val colors = AppTheme.colors
    val haptic = LocalHapticFeedback.current

    var showRestoreDriveDialog by remember { mutableStateOf(false) }
    var showClearDataDialog by remember { mutableStateOf(false) }
    var showSignOutDialog by remember { mutableStateOf(false) }
    var showDeleteAccountDialog by remember { mutableStateOf(false) }
    var showNotifDisclosureDialog by remember { mutableStateOf(false) }
    var activeLegalDoc by remember { mutableStateOf<LegalDocumentType?>(null) }

    var apiKeyInput by remember { mutableStateOf(state.apiKey) }
    var showApiKey by remember { mutableStateOf(false) }
    var modelInput by remember { mutableStateOf(state.settings.geminiModel) }

    var currencyInput by remember { mutableStateOf(state.settings.currency) }
    var caloriesInput by remember { mutableStateOf(state.settings.dailyCalorieTarget.toString()) }
    var proteinInput by remember { mutableStateOf(state.settings.dailyProteinTargetGrams.toString()) }
    var carbsInput by remember { mutableStateOf(state.settings.dailyCarbsTargetGrams.toString()) }
    var fatInput by remember { mutableStateOf(state.settings.dailyFatTargetGrams.toString()) }
    var stepsInput by remember { mutableStateOf(state.settings.dailyStepTarget.toString()) }
    var sleepInput by remember { mutableStateOf(state.settings.dailySleepHoursTarget.toString()) }
    var liquidInput by remember { mutableStateOf(state.settings.liquidCashReserve.toInt().toString()) }
    var paymentPackagesInput by remember {
        mutableStateOf(state.settings.watchedPaymentPackages.sorted().joinToString("\n"))
    }

    LaunchedEffect(state.apiKey, state.settings) {
        if (apiKeyInput.isBlank() && state.apiKey.isNotBlank()) apiKeyInput = state.apiKey
        modelInput = state.settings.geminiModel
        currencyInput = state.settings.currency
        caloriesInput = state.settings.dailyCalorieTarget.toString()
        proteinInput = state.settings.dailyProteinTargetGrams.toString()
        carbsInput = state.settings.dailyCarbsTargetGrams.toString()
        fatInput = state.settings.dailyFatTargetGrams.toString()
        stepsInput = state.settings.dailyStepTarget.toString()
        sleepInput = state.settings.dailySleepHoursTarget.toString()
        liquidInput = state.settings.liquidCashReserve.toInt().toString()
        paymentPackagesInput = state.settings.watchedPaymentPackages.sorted().joinToString("\n")
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        if (state.isBusy) {
            item {
                AiShimmerCard(
                    label = state.cloudSyncState.message ?: "Syncing data…",
                    accentColor = colors.accent,
                )
            }
        }

        state.errorMessage?.let { err ->
            item {
                InlineStatusBanner(
                    icon = Icons.Rounded.Warning,
                    title = "Settings Error",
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
                    title = "Updated",
                    message = msg,
                    accent = colors.positive,
                    actionLabel = "OK",
                    onAction = onClearMessages,
                )
            }
        }

        // 0. Google Account & Cloud Drive Sync
        item {
            SettingsGroupHeader("GOOGLE ACCOUNT & DRIVE SYNC")
            Spacer(Modifier.size(6.dp))
            AppCard(verticalSpacing = 12.dp) {
                if (!state.settings.isSignedInWithGoogle) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            SectionCardTitle(
                                icon = Icons.Rounded.CloudDone,
                                title = "Offline Mode (Local Only)",
                                subtitle = "Connect Google anytime for optional private Drive AppData backup",
                                tint = colors.accent,
                            )
                        }
                        StatusPill(text = "Local", accentColor = colors.textMuted)
                    }

                    if (!googleConnectError.isNullOrBlank()) {
                        Text(
                            text = googleConnectError,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.negative,
                        )
                    }

                    Button(
                        onClick = onConnectGoogleClick,
                        enabled = !isConnectingGoogle && !state.isBusy,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CloudUpload,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            if (isConnectingGoogle) "Connecting to Google…" else "Connect Google Account",
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        val initials = (state.settings.googleDisplayName.ifBlank {
                            state.settings.googleAccountEmail
                        }).trim().firstOrNull()?.uppercase() ?: "G"

                        if (state.settings.googlePhotoUrl.isNotBlank()) {
                            AsyncImage(
                                model = state.settings.googlePhotoUrl,
                                contentDescription = "Google Profile Photo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(colors.accent.copy(alpha = 0.16f)),
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(colors.accent.copy(alpha = if (colors.isDark) 0.18f else 0.12f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = initials,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.accent,
                                )
                            }
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = state.settings.googleDisplayName.ifBlank { "Google Account" },
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.textPrimary,
                            )
                            Text(
                                text = state.settings.googleAccountEmail.ifBlank { "Signed in" },
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary,
                            )
                        }

                        val (pillText, pillTint) = when (state.cloudSyncState.status) {
                            CloudSyncStatus.SYNCING -> "Syncing…" to colors.accent
                            CloudSyncStatus.ERROR -> "Retry" to colors.negative
                            CloudSyncStatus.SYNCED -> "Synced" to colors.positive
                            CloudSyncStatus.IDLE -> if (state.settings.lastDriveSyncEpochMillis > 0L) {
                                "Backed Up" to colors.positive
                            } else {
                                "Ready" to colors.accent
                            }
                        }
                        StatusPill(text = pillText, accentColor = pillTint)
                    }

                    val lastSyncLabel = if (state.settings.lastDriveSyncEpochMillis > 0L) {
                        "Last Google Drive sync: ${formatSyncTimestamp(state.settings.lastDriveSyncEpochMillis)}"
                    } else {
                        "Not synced to Google Drive yet"
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CloudDone,
                            contentDescription = null,
                            tint = colors.accent,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = lastSyncLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary,
                        )
                    }

                    if (state.cloudSyncState.status == CloudSyncStatus.ERROR && !state.cloudSyncState.message.isNullOrBlank()) {
                        Text(
                            text = state.cloudSyncState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.negative,
                        )
                    }

                    ToggleRow(
                        title = "Auto-Sync with Google Drive",
                        subtitle = "Automatically back up to your private Drive AppData folder when leaving the app & periodically",
                        checked = state.settings.autoDriveSyncEnabled,
                        onCheckedChange = onAutoDriveSyncChange,
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Button(
                            onClick = onSyncDriveNow,
                            enabled = !state.isBusy,
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CloudUpload,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Sync Now")
                        }
                        OutlinedButton(
                            onClick = { showRestoreDriveDialog = true },
                            enabled = !state.isBusy,
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CloudDownload,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Restore")
                        }
                    }

                    OutlinedButton(
                        onClick = { showSignOutDialog = true },
                        enabled = !state.isBusy,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Logout,
                            contentDescription = null,
                            tint = colors.negative,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Sign Out of Google", color = colors.negative)
                    }
                }
            }
        }

        // 1. Appearance (3-way System | Light | Dark segmented selector)
        item {
            SettingsGroupHeader("APPEARANCE")
            Spacer(Modifier.size(6.dp))
            AppCard(verticalSpacing = 12.dp) {
                SectionCardTitle(
                    icon = Icons.Rounded.Palette,
                    title = "Theme Mode",
                    subtitle = "Smoothly adapts colors and system bars across all screens",
                    tint = colors.accent,
                )
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    ThemeMode.entries.forEachIndexed { index, mode ->
                        val selected = state.settings.themeMode == mode
                        val modeIcon = when (mode) {
                            ThemeMode.SYSTEM -> Icons.Rounded.BrightnessAuto
                            ThemeMode.LIGHT -> Icons.Rounded.LightMode
                            ThemeMode.DARK -> Icons.Rounded.DarkMode
                        }
                        SegmentedButton(
                            selected = selected,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onThemeModeChange(mode)
                            },
                            shape = SegmentedButtonDefaults.itemShape(
                                index = index,
                                count = ThemeMode.entries.size,
                            ),
                            colors = SegmentedButtonDefaults.colors(
                                activeContainerColor = colors.accent.copy(
                                    alpha = if (colors.isDark) 0.22f else 0.14f,
                                ),
                                activeContentColor = colors.accent,
                                activeBorderColor = colors.accent.copy(alpha = 0.55f),
                                inactiveContainerColor = colors.elevatedSurface,
                                inactiveContentColor = colors.textSecondary,
                                inactiveBorderColor = colors.border,
                            ),
                            icon = {
                                Icon(
                                    imageVector = modeIcon,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                            },
                            label = {
                                Text(
                                    text = mode.label,
                                    style = MaterialTheme.typography.labelMedium,
                                )
                            },
                        )
                    }
                }
            }
        }

        // 2. Security
        item {
            SettingsGroupHeader("SECURITY")
            Spacer(Modifier.size(6.dp))
            AppCard(verticalSpacing = 12.dp) {
                SectionCardTitle(
                    icon = Icons.Rounded.Fingerprint,
                    title = "Privacy & Biometrics",
                    subtitle = "Biometric prompt + screen privacy (FLAG_SECURE) for local app data",
                    tint = colors.positive,
                )
                ToggleRow(
                    title = "Biometric Lock on Launch",
                    subtitle = "Require fingerprint, face, or device PIN via BiometricPrompt.",
                    checked = state.settings.biometricLockEnabled,
                    onCheckedChange = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onBiometricLockChange(it)
                    },
                )
            }
        }

        // 3. AI Configuration
        item {
            SettingsGroupHeader("AI CONFIGURATION")
            Spacer(Modifier.size(6.dp))
            AppCard(verticalSpacing = 12.dp) {
                SectionCardTitle(
                    icon = Icons.Rounded.AutoAwesome,
                    title = "Google Gemini Engine",
                    subtitle = "API key stored in EncryptedSharedPreferences",
                    tint = colors.secondaryAccent,
                )
                OutlinedTextField(
                    value = apiKeyInput,
                    onValueChange = { apiKeyInput = it },
                    label = { Text("Gemini API Key") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    visualTransformation = if (showApiKey) {
                        VisualTransformation.None
                    } else {
                        PasswordVisualTransformation()
                    },
                    trailingIcon = {
                        IconButton(onClick = { showApiKey = !showApiKey }) {
                            Icon(
                                imageVector = if (showApiKey) {
                                    Icons.Rounded.VisibilityOff
                                } else {
                                    Icons.Rounded.Visibility
                                },
                                contentDescription = "Toggle Key Visibility",
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = modelInput,
                    onValueChange = { modelInput = it },
                    label = { Text("Model Name") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    UserSettings.PRESET_GEMINI_MODELS.forEach { preset ->
                        FilterChip(
                            selected = modelInput == preset,
                            onClick = { modelInput = preset },
                            shape = RoundedCornerShape(50),
                            label = {
                                Text(
                                    text = preset,
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = colors.secondaryAccent.copy(alpha = 0.18f),
                                selectedLabelColor = colors.secondaryAccent,
                            ),
                        )
                    }
                }
                Button(
                    onClick = { onSaveAiConfig(apiKeyInput, modelInput) },
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Save AI Configuration", style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        // 4. Integrations (Health Connect, Notification Access, Bank Auto-Capture)
        item {
            SettingsGroupHeader("INTEGRATIONS")
            Spacer(Modifier.size(6.dp))
            AppCard(verticalSpacing = 12.dp) {
                SectionCardTitle(
                    icon = Icons.Rounded.HealthAndSafety,
                    title = "Health Connect & Sensors",
                    subtitle = "Sync steps, sleep, heart rate, and calories from Health Connect while app is open",
                    tint = colors.health,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(colors.elevatedSurface)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Health Connect Permissions",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textPrimary,
                    )
                    TextButton(onClick = onOpenHealthConnectSettings) {
                        Text("Manage", color = colors.health)
                    }
                }

                HorizontalDivider(thickness = 1.dp, color = colors.border.copy(alpha = 0.7f))

                SectionCardTitle(
                    icon = Icons.Rounded.NotificationsActive,
                    title = "Notification Listener & Bank Capture",
                    subtitle = "Powers Comms Hub & real-time bank/e-wallet transaction detection",
                    tint = colors.food,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(colors.elevatedSurface)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "Notification Access",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textPrimary,
                        )
                        StatusPill(
                            text = if (notificationAccessEnabled) "Active" else "Off",
                            accentColor = if (notificationAccessEnabled) colors.positive else colors.negative,
                        )
                    }
                    TextButton(
                        onClick = {
                            if (notificationAccessEnabled) {
                                onOpenNotificationAccessSettings()
                            } else {
                                showNotifDisclosureDialog = true
                            }
                        },
                    ) {
                        Text("Configure", color = colors.accent)
                    }
                }
                ToggleRow(
                    title = "Bank & E-Wallet Auto-Capture",
                    subtitle = "Queue incoming banking notifications as pending transactions.",
                    checked = state.settings.paymentCaptureEnabled,
                    onCheckedChange = onPaymentCaptureChange,
                )
                OutlinedTextField(
                    value = paymentPackagesInput,
                    onValueChange = { paymentPackagesInput = it },
                    label = { Text("Watched Payment Packages (one per line)") },
                    minLines = 3,
                    maxLines = 5,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedButton(
                    onClick = { onSaveWatchedPackages(paymentPackagesInput) },
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Save Watched Packages")
                }
            }
        }

        // 5. Personal Targets
        item {
            SettingsGroupHeader("PERSONAL TARGETS")
            Spacer(Modifier.size(6.dp))
            AppCard(verticalSpacing = 12.dp) {
                SectionCardTitle(
                    icon = Icons.Rounded.Tune,
                    title = "Currency & Daily Goals",
                    subtitle = "Calibrates Financial Power, Calorie Balance & Step gauges",
                    tint = colors.accent,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = currencyInput,
                        onValueChange = { currencyInput = it.uppercase().take(4) },
                        label = { Text("Currency") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(0.9f),
                    )
                    OutlinedTextField(
                        value = liquidInput,
                        onValueChange = { liquidInput = it },
                        label = { Text("Liquid Cash Reserve") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1.4f),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = caloriesInput,
                        onValueChange = { caloriesInput = it },
                        label = { Text("Daily kcal") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = stepsInput,
                        onValueChange = { stepsInput = it },
                        label = { Text("Steps") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = sleepInput,
                        onValueChange = { sleepInput = it },
                        label = { Text("Sleep h") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = proteinInput,
                        onValueChange = { proteinInput = it },
                        label = { Text("Protein g") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = carbsInput,
                        onValueChange = { carbsInput = it },
                        label = { Text("Carbs g") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = fatInput,
                        onValueChange = { fatInput = it },
                        label = { Text("Fat g") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f),
                    )
                }
                Button(
                    onClick = {
                        onSaveTargets(
                            currencyInput,
                            caloriesInput.toIntOrNull() ?: 2100,
                            proteinInput.toIntOrNull() ?: 130,
                            carbsInput.toIntOrNull() ?: 230,
                            fatInput.toIntOrNull() ?: 70,
                            stepsInput.toIntOrNull() ?: 8000,
                            sleepInput.toDoubleOrNull() ?: 7.5,
                            liquidInput.toDoubleOrNull() ?: 10000.0,
                        )
                    },
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Save Targets", style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        // 6. Data (Export / Import JSON backup & CSV)
        item {
            SettingsGroupHeader("DATA & BACKUP")
            Spacer(Modifier.size(6.dp))
            AppCard(verticalSpacing = 12.dp) {
                SectionCardTitle(
                    icon = Icons.Rounded.Backup,
                    title = "Local Backup & Portability",
                    subtitle = "Export or restore full Room JSON backups and transaction CSVs",
                    tint = colors.positive,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = onExportJson,
                        enabled = !state.isBusy,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Export JSON")
                    }
                    OutlinedButton(
                        onClick = onImportJson,
                        enabled = !state.isBusy,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Restore JSON")
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = onExportCsv,
                        enabled = !state.isBusy,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Export CSV")
                    }
                    OutlinedButton(
                        onClick = onImportCsv,
                        enabled = !state.isBusy,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Import CSV")
                    }
                }

                HorizontalDivider(color = colors.border.copy(alpha = 0.65f))

                OutlinedButton(
                    onClick = { showClearDataDialog = true },
                    enabled = !state.isBusy,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteForever,
                        contentDescription = null,
                        tint = colors.negative,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Clear App Data (Start Fresh)", color = colors.negative)
                }
            }
        }

        // 7. Legal, Privacy & Compliance (Google Verification / ISO / GDPR / PDPA)
        item {
            SettingsGroupHeader("LEGAL, PRIVACY & COMPLIANCE")
            Spacer(Modifier.size(6.dp))
            AppCard(verticalSpacing = 12.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        SectionCardTitle(
                            icon = Icons.Rounded.VerifiedUser,
                            title = "Privacy & Security Controls",
                            subtitle = "TLS 1.3 · ${if (state.isHardwareEncrypted) "AES-256 Keystore" else "Session-Only Key"} · Google Limited Use",
                            tint = colors.positive,
                        )
                    }
                    StatusPill(text = "Compliant", accentColor = colors.positive)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = { activeLegalDoc = LegalDocumentType.PRIVACY_POLICY },
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Privacy Policy")
                    }
                    OutlinedButton(
                        onClick = { activeLegalDoc = LegalDocumentType.TERMS_OF_SERVICE },
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Terms")
                    }
                }

                OutlinedButton(
                    onClick = { activeLegalDoc = LegalDocumentType.SECURITY_ISO_COMPLIANCE },
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Gavel,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Security, Internet Protocols & ISO Controls")
                }

                HorizontalDivider(color = colors.border.copy(alpha = 0.65f))

                Button(
                    onClick = { showDeleteAccountDialog = true },
                    enabled = !state.isBusy,
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.negative.copy(alpha = if (colors.isDark) 0.22f else 0.14f),
                        contentColor = colors.negative,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteForever,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Delete Account & Erase All Data")
                }
            }
        }
    }

    if (showRestoreDriveDialog) {
        AlertDialog(
            onDismissRequest = { showRestoreDriveDialog = false },
            title = { Text("Restore from Google Drive?") },
            text = {
                Text("This replaces your current local transactions, meals, health snapshots, and settings with the latest backup stored in your Google Drive.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showRestoreDriveDialog = false
                        onRestoreDrive()
                    },
                ) {
                    Text("Restore")
                }
            },
            dismissButton = {
                TextButton(onClick = { showRestoreDriveDialog = false }) {
                    Text("Cancel")
                }
            },
        )
    }

    if (showSignOutDialog) {
        AlertDialog(
            onDismissRequest = { showSignOutDialog = false },
            title = { Text("Sign Out of Google?") },
            text = {
                Text("You'll return to the Google Sign-In screen and automatic Google Drive sync will pause until you sign in again.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showSignOutDialog = false
                        onSignOutGoogle()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.negative),
                ) {
                    Text("Sign Out")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSignOutDialog = false }) {
                    Text("Cancel")
                }
            },
        )
    }

    if (showClearDataDialog) {
        AlertDialog(
            onDismissRequest = { showClearDataDialog = false },
            title = { Text("Clear App Data") },
            text = {
                Text("Choose whether to wipe only this device's records or also delete your Google Drive backup so you can start completely fresh.")
            },
            confirmButton = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            showClearDataDialog = false
                            onClearAppData(true)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = colors.negative),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Clear Local & Drive Backup")
                    }
                    OutlinedButton(
                        onClick = {
                            showClearDataDialog = false
                            onClearAppData(false)
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Clear Local Only")
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDataDialog = false }) {
                    Text("Cancel")
                }
            },
        )
    }

    if (showDeleteAccountDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteAccountDialog = false },
            title = { Text("Delete Account & All Data?") },
            text = {
                Text(
                    "This permanently deletes your hidden Google Drive backup, revokes LifeOS's Google OAuth access token (RFC 7009), wipes all local database records, removes your encrypted Gemini API key, resets all preferences, and signs you out. This action cannot be undone.",
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteAccountDialog = false
                        onDeleteAccount()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.negative),
                ) {
                    Text("Permanently Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteAccountDialog = false }) {
                    Text("Cancel")
                }
            },
        )
    }

    if (showNotifDisclosureDialog) {
        NotificationAccessDisclosureDialog(
            onAcceptAndContinue = {
                showNotifDisclosureDialog = false
                onOpenNotificationAccessSettings()
            },
            onDismiss = { showNotifDisclosureDialog = false },
        )
    }

    activeLegalDoc?.let { doc ->
        LegalDocumentDialog(
            documentType = doc,
            isHardwareEncrypted = state.isHardwareEncrypted,
            onDismiss = { activeLegalDoc = null },
        )
    }
}

private fun formatSyncTimestamp(epochMillis: Long): String {
    return runCatching {
        Instant.ofEpochMilli(epochMillis)
            .atZone(ZoneId.systemDefault())
            .format(DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm", Locale.ENGLISH))
    }.getOrDefault("Just now")
}

@Composable
private fun SettingsGroupHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelSmall,
        color = AppTheme.colors.textMuted,
        modifier = Modifier.padding(horizontal = 4.dp),
    )
}

@Composable
private fun SectionCardTitle(
    icon: ImageVector,
    title: String,
    subtitle: String,
    tint: Color,
) {
    val colors = AppTheme.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(tint.copy(alpha = if (colors.isDark) 0.16f else 0.12f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
        }
    }
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val colors = AppTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(text = title, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
        }
        Spacer(Modifier.width(12.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@PreviewLightDark
@Composable
private fun SettingsScreenPreview() {
    AppTheme {
        SettingsContent(
            state = SettingsUiState(
                apiKey = "AIzaSyExampleKey123456",
                settings = UserSettings(
                    googleAccountEmail = "alex@gmail.com",
                    googleDisplayName = "Alex Tan",
                ),
            ),
            notificationAccessEnabled = true,
            onAutoDriveSyncChange = {},
            onSyncDriveNow = {},
            onRestoreDrive = {},
            onSignOutGoogle = {},
            onDeleteAccount = {},
            onClearAppData = {},
            onThemeModeChange = {},
            onBiometricLockChange = {},
            onSaveAiConfig = { _, _ -> },
            onOpenHealthConnectSettings = {},
            onOpenNotificationAccessSettings = {},
            onPaymentCaptureChange = {},
            onSaveWatchedPackages = {},
            onSaveTargets = { _, _, _, _, _, _, _, _ -> },
            onExportJson = {},
            onImportJson = {},
            onExportCsv = {},
            onImportCsv = {},
            onClearMessages = {},
        )
    }
}
