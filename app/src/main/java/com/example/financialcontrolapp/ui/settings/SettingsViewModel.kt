package com.example.financialcontrolapp.ui.settings

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.financialcontrolapp.data.backup.BackupRestoreManager
import com.example.financialcontrolapp.data.preferences.SecurePrefsManager
import com.example.financialcontrolapp.data.preferences.UserPreferencesRepository
import com.example.financialcontrolapp.data.preferences.UserSettings
import com.example.financialcontrolapp.data.sync.CloudSyncState
import com.example.financialcontrolapp.data.sync.GoogleDriveSyncManager
import com.example.financialcontrolapp.di.AppContainer
import com.example.financialcontrolapp.service.health.HealthSyncWorker
import com.example.financialcontrolapp.service.sync.DriveSyncWorker
import com.example.financialcontrolapp.ui.theme.ThemeMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SettingsUiState(
    val apiKey: String = "",
    val isHardwareEncrypted: Boolean = true,
    val settings: UserSettings = UserSettings(),
    val cloudSyncState: CloudSyncState = CloudSyncState(),
    val isBusy: Boolean = false,
    val statusMessage: String? = null,
    val errorMessage: String? = null,
)

class SettingsViewModel(
    private val securePrefsManager: SecurePrefsManager,
    private val preferencesRepository: UserPreferencesRepository,
    private val backupRestoreManager: BackupRestoreManager,
    private val googleDriveSyncManager: GoogleDriveSyncManager,
) : ViewModel() {

    private val isBusy = MutableStateFlow(false)
    private val statusMessage = MutableStateFlow<String?>(null)
    private val errorMessage = MutableStateFlow<String?>(null)

    private val persistentState = combine(
        securePrefsManager.apiKeyFlow,
        preferencesRepository.settingsFlow,
        googleDriveSyncManager.syncState,
    ) { key, settings, syncState ->
        Triple(key, settings, syncState)
    }

    val uiState: StateFlow<SettingsUiState> = combine(
        persistentState,
        isBusy,
        statusMessage,
        errorMessage,
    ) { (key, settings, syncState), busy, status, err ->
        SettingsUiState(
            apiKey = key,
            isHardwareEncrypted = securePrefsManager.isHardwareEncrypted,
            settings = settings,
            cloudSyncState = syncState,
            isBusy = busy,
            statusMessage = status,
            errorMessage = err,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SettingsUiState(),
    )

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            preferencesRepository.setThemeMode(mode)
        }
    }

    fun setAutoDriveSync(context: Context, enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setAutoDriveSyncEnabled(enabled)
            if (enabled) {
                DriveSyncWorker.schedulePeriodicSync(context)
                statusMessage.value = "Automatic Google Drive sync enabled."
            } else {
                DriveSyncWorker.cancelAllSync(context)
                statusMessage.value = "Automatic Google Drive sync paused."
            }
        }
    }

    fun syncToGoogleDriveNow() {
        runIoTask {
            googleDriveSyncManager.syncNow(interactive = true)
                .onSuccess { uploaded ->
                    val s = uploaded.summary
                    statusMessage.value =
                        "Synced to Google Drive (${s.transactionsCount} tx, ${s.mealsCount} meals, ${s.healthDaysCount} health days)."
                }
                .onFailure { err ->
                    errorMessage.value = err.message ?: "Google Drive sync failed."
                }
        }
    }

    fun restoreFromGoogleDrive() {
        runIoTask {
            googleDriveSyncManager.restoreFromDrive()
                .onSuccess { s ->
                    statusMessage.value =
                        "Restored from Google Drive (${s.transactionsCount} tx, ${s.mealsCount} meals, ${s.healthDaysCount} health days)."
                }
                .onFailure { err ->
                    errorMessage.value = err.message ?: "Google Drive restore failed."
                }
        }
    }

    fun signOutGoogleAccount() {
        runIoTask {
            googleDriveSyncManager.signOut()
                .onFailure { err ->
                    errorMessage.value = err.message ?: "Unable to sign out."
                }
        }
    }

    fun deleteAccountAndAllData() {
        runIoTask {
            googleDriveSyncManager.deleteAccountAndAllData()
                .onFailure { err ->
                    errorMessage.value = err.message ?: "Unable to complete account & data deletion."
                }
        }
    }

    fun clearAppData(alsoClearDriveBackup: Boolean) {
        runIoTask {
            backupRestoreManager.clearAllLocalData()
                .onSuccess {
                    if (alsoClearDriveBackup) {
                        googleDriveSyncManager.deleteCloudBackup()
                            .onSuccess {
                                statusMessage.value =
                                    "Cleared all local app data and removed Google Drive backup."
                            }
                            .onFailure { err ->
                                errorMessage.value =
                                    "Local data cleared, but could not delete Drive backup: ${err.message}"
                            }
                    } else {
                        statusMessage.value =
                            "Cleared all local app data. Your Google Drive backup was left untouched."
                    }
                }
                .onFailure { err ->
                    errorMessage.value = err.message ?: "Failed to clear local app data."
                }
        }
    }

    fun saveAiConfig(apiKey: String, modelName: String) {
        viewModelScope.launch {
            securePrefsManager.setGeminiApiKey(apiKey)
            preferencesRepository.updateGeminiModel(modelName)
            val resolved = UserSettings.migrateDeprecatedModel(modelName)
            statusMessage.value = if (securePrefsManager.isHardwareEncrypted) {
                "Saved Gemini API key (Keystore encrypted) and model ($resolved)."
            } else {
                "Gemini API key stored in memory for this session only (Keystore unavailable); model set to $resolved."
            }
        }
    }

    fun saveCurrencyAndTargets(
        currency: String,
        dailyCalories: Int,
        dailyProtein: Int,
        dailyCarbs: Int,
        dailyFat: Int,
        dailySteps: Int,
        dailySleepHours: Double,
        liquidReserve: Double,
    ) {
        viewModelScope.launch {
            preferencesRepository.updateCurrency(currency)
            preferencesRepository.updateTargets(
                dailyCalories = dailyCalories,
                dailyProtein = dailyProtein,
                dailyCarbs = dailyCarbs,
                dailyFat = dailyFat,
                dailySteps = dailySteps,
                dailySleepHours = dailySleepHours,
                liquidCashReserve = liquidReserve,
            )
            statusMessage.value = "Updated currency and daily personal targets."
        }
    }

    fun setBiometricLock(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setBiometricLockEnabled(enabled)
            statusMessage.value = if (enabled) "Biometric app lock enabled." else "Biometric app lock disabled."
        }
    }

    fun setPaymentCapture(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setPaymentCaptureEnabled(enabled)
            statusMessage.value = if (enabled) {
                "Real-time banking notification capture enabled."
            } else {
                "Real-time payment capture disabled."
            }
        }
    }

    fun updateWatchedPaymentPackages(rawMultiline: String) {
        viewModelScope.launch {
            val pkgs = rawMultiline.split("\n", ",")
                .map { it.trim() }
                .filter { it.isNotBlank() }
                .toSet()
            preferencesRepository.updateWatchedPaymentPackages(pkgs)
            statusMessage.value = "Updated ${pkgs.size} watched banking/e-wallet packages."
        }
    }

    fun setBackgroundHealthSync(context: Context, enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setBackgroundHealthSyncEnabled(enabled)
            if (enabled) {
                HealthSyncWorker.schedulePeriodicSync(context)
                statusMessage.value = "Scheduled periodic Health Connect background sync."
            } else {
                HealthSyncWorker.cancelPeriodicSync(context)
                statusMessage.value = "Cancelled periodic background sync."
            }
        }
    }

    fun exportJsonBackup(uri: Uri) {
        runIoTask {
            backupRestoreManager.exportFullJsonBackup(uri)
                .onSuccess { summary ->
                    statusMessage.value =
                        "Exported JSON backup (${summary.transactionsCount} tx, ${summary.mealsCount} meals, ${summary.healthDaysCount} health days)."
                }
                .onFailure { err -> errorMessage.value = err.message ?: "JSON export failed." }
        }
    }

    fun importJsonBackup(uri: Uri) {
        runIoTask {
            backupRestoreManager.importFullJsonBackup(uri)
                .onSuccess { summary ->
                    statusMessage.value =
                        "Restored backup (${summary.transactionsCount} tx, ${summary.mealsCount} meals, ${summary.healthDaysCount} health days)."
                }
                .onFailure { err -> errorMessage.value = err.message ?: "JSON restore failed." }
        }
    }

    fun exportCsvTransactions(uri: Uri) {
        runIoTask {
            backupRestoreManager.exportTransactionsCsv(uri)
                .onSuccess { count -> statusMessage.value = "Exported $count transactions to CSV." }
                .onFailure { err -> errorMessage.value = err.message ?: "CSV export failed." }
        }
    }

    fun importCsvTransactions(uri: Uri) {
        runIoTask {
            backupRestoreManager.importTransactionsCsv(uri)
                .onSuccess { count -> statusMessage.value = "Imported $count new transactions from CSV." }
                .onFailure { err -> errorMessage.value = err.message ?: "CSV import failed." }
        }
    }

    fun clearMessages() {
        statusMessage.value = null
        errorMessage.value = null
    }

    private fun runIoTask(block: suspend () -> Unit) {
        if (isBusy.value) return
        viewModelScope.launch {
            isBusy.value = true
            statusMessage.value = null
            errorMessage.value = null
            block()
            isBusy.value = false
        }
    }

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return SettingsViewModel(
                        securePrefsManager = container.securePrefsManager,
                        preferencesRepository = container.userPreferencesRepository,
                        backupRestoreManager = container.backupRestoreManager,
                        googleDriveSyncManager = container.googleDriveSyncManager,
                    ) as T
                }
            }
    }
}
