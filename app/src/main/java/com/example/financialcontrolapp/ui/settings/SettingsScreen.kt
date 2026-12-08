package com.example.financialcontrolapp.ui.settings

import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.financialcontrolapp.ui.components.CommandCard
import com.example.financialcontrolapp.ui.components.InlineStatusBanner
import com.example.financialcontrolapp.ui.components.LoadingChipRow
import com.example.financialcontrolapp.ui.theme.AmberAccent
import com.example.financialcontrolapp.ui.theme.CoralAccent
import com.example.financialcontrolapp.ui.theme.CyanAccent
import com.example.financialcontrolapp.ui.theme.EmeraldAccent
import com.example.financialcontrolapp.ui.theme.TextSecondary
import com.example.financialcontrolapp.ui.theme.VioletAccent

@Composable
fun SettingsScreen(viewModel: SettingsViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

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

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        if (state.isBusy) {
            item { CommandCard { LoadingChipRow("Processing local backup / restore...") } }
        }

        state.errorMessage?.let { err ->
            item {
                InlineStatusBanner(
                    icon = Icons.Rounded.Warning,
                    title = "Settings Error",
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
                    title = "Saved",
                    message = msg,
                    accent = EmeraldAccent,
                    actionLabel = "OK",
                    onAction = { viewModel.clearMessages() },
                )
            }
        }

        // 1. Gemini AI Configuration
        item {
            CommandCard {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = VioletAccent)
                    Text("Google Gemini AI Engine", style = MaterialTheme.typography.titleMedium)
                }
                Text(
                    text = "Your API key is stored locally inside EncryptedSharedPreferences and used for statement parsing, food vision, and lifestyle digests.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
                OutlinedTextField(
                    value = apiKeyInput,
                    onValueChange = { apiKeyInput = it },
                    label = { Text("Gemini API Key") },
                    singleLine = true,
                    visualTransformation = if (showApiKey) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showApiKey = !showApiKey }) {
                            Icon(
                                imageVector = if (showApiKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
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
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf("gemini-2.5-flash", "gemini-2.5-pro", "gemini-2.0-flash").forEach { preset ->
                        FilterChip(
                            selected = modelInput == preset,
                            onClick = { modelInput = preset },
                            label = {
                                Text(
                                    text = preset,
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            },
                        )
                    }
                }
                Button(
                    onClick = { viewModel.saveAiConfig(apiKeyInput, modelInput) },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Save AI Configuration")
                }
            }
        }

        // 2. Security & Privacy
        item {
            CommandCard {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Rounded.Fingerprint, contentDescription = null, tint = EmeraldAccent)
                    Text("Privacy & App Security", style = MaterialTheme.typography.titleMedium)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Biometric Lock on Launch", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            "Require fingerprint, face, or device PIN via BiometricPrompt when opening the app.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                    }
                    Switch(
                        checked = state.settings.biometricLockEnabled,
                        onCheckedChange = { viewModel.setBiometricLock(it) },
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Periodic Health Connect Sync", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            "Auto-sync Samsung Health data via WorkManager every 4 hours.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                    }
                    Switch(
                        checked = state.settings.backgroundHealthSyncEnabled,
                        onCheckedChange = { viewModel.setBackgroundHealthSync(context, it) },
                    )
                }
            }
        }

        // 3. Real-Time Payment Notification Capture
        item {
            CommandCard {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = AmberAccent)
                    Text("Real-Time Payment Capture", style = MaterialTheme.typography.titleMedium)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Auto-Parse Bank & E-Wallet Alerts", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            "Captures incoming payment alerts into Pending Transactions for one-tap approval.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                    }
                    Switch(
                        checked = state.settings.paymentCaptureEnabled,
                        onCheckedChange = { viewModel.setPaymentCapture(it) },
                    )
                }
                OutlinedTextField(
                    value = paymentPackagesInput,
                    onValueChange = { paymentPackagesInput = it },
                    label = { Text("Watched Banking / E-Wallet Packages (one per line)") },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = { viewModel.updateWatchedPaymentPackages(paymentPackagesInput) },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Save Packages")
                    }
                    OutlinedButton(
                        onClick = {
                            runCatching {
                                context.startActivity(
                                    Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    },
                                )
                            }
                        },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Listener Access")
                    }
                }
            }
        }

        // 4. Currency & Daily Personal Targets
        item {
            CommandCard {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Rounded.Tune, contentDescription = null, tint = CyanAccent)
                    Text("Currency & Personal Targets", style = MaterialTheme.typography.titleMedium)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = currencyInput,
                        onValueChange = { currencyInput = it.uppercase().take(4) },
                        label = { Text("Currency") },
                        singleLine = true,
                        modifier = Modifier.weight(0.9f),
                    )
                    OutlinedTextField(
                        value = liquidInput,
                        onValueChange = { liquidInput = it },
                        label = { Text("Liquid Cash Reserve") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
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
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = stepsInput,
                        onValueChange = { stepsInput = it },
                        label = { Text("Daily Steps") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = sleepInput,
                        onValueChange = { sleepInput = it },
                        label = { Text("Sleep (hrs)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = proteinInput,
                        onValueChange = { proteinInput = it },
                        label = { Text("Protein (g)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = carbsInput,
                        onValueChange = { carbsInput = it },
                        label = { Text("Carbs (g)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = fatInput,
                        onValueChange = { fatInput = it },
                        label = { Text("Fat (g)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }
                Button(
                    onClick = {
                        viewModel.saveCurrencyAndTargets(
                            currency = currencyInput,
                            dailyCalories = caloriesInput.toIntOrNull() ?: 2100,
                            dailyProtein = proteinInput.toIntOrNull() ?: 130,
                            dailyCarbs = carbsInput.toIntOrNull() ?: 230,
                            dailyFat = fatInput.toIntOrNull() ?: 70,
                            dailySteps = stepsInput.toIntOrNull() ?: 8000,
                            dailySleepHours = sleepInput.toDoubleOrNull() ?: 7.5,
                            liquidReserve = liquidInput.toDoubleOrNull() ?: 10000.0,
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Save Targets")
                }
            }
        }

        // 5. Local JSON / CSV Backup & Restore
        item {
            CommandCard {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Rounded.Backup, contentDescription = null, tint = EmeraldAccent)
                    Text("Local Data Backup & Restore", style = MaterialTheme.typography.titleMedium)
                }
                Text(
                    text = "Export or restore your complete local Room database (transactions, meals, health snapshots, comms rules, settings) as JSON, or export/import transactions as CSV.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = { exportJsonLauncher.launch("pulse_command_backup.json") },
                        enabled = !state.isBusy,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Export JSON")
                    }
                    OutlinedButton(
                        onClick = { importJsonLauncher.launch(arrayOf("application/json", "*/*")) },
                        enabled = !state.isBusy,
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
                        onClick = { exportCsvLauncher.launch("pulse_transactions.csv") },
                        enabled = !state.isBusy,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Export CSV")
                    }
                    OutlinedButton(
                        onClick = {
                            importCsvLauncher.launch(
                                arrayOf("text/csv", "text/comma-separated-values", "text/plain", "*/*"),
                            )
                        },
                        enabled = !state.isBusy,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Import CSV")
                    }
                }
            }
        }
    }
}
