package com.example.financialcontrolapp.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.financialcontrolapp.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable

private val Context.userSettingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "pulse_command_user_settings",
)

@Serializable
data class UserSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val geminiModel: String = DEFAULT_GEMINI_MODEL,
    val currency: String = DEFAULT_CURRENCY,
    val dailyCalorieTarget: Int = 2100,
    val dailyProteinTargetGrams: Int = 130,
    val dailyCarbsTargetGrams: Int = 230,
    val dailyFatTargetGrams: Int = 70,
    val dailyStepTarget: Int = 8000,
    val dailySleepHoursTarget: Double = 7.5,
    val liquidCashReserve: Double = 10000.0,
    val biometricLockEnabled: Boolean = false,
    val paymentCaptureEnabled: Boolean = false,
    val backgroundHealthSyncEnabled: Boolean = false,
    val watchedPaymentPackages: Set<String> = DEFAULT_PAYMENT_PACKAGES,
    val googleAccountEmail: String = "",
    val googleDisplayName: String = "",
    val googlePhotoUrl: String = "",
    val offlineModeEnabled: Boolean = false,
    val autoDriveSyncEnabled: Boolean = true,
    val lastDriveSyncEpochMillis: Long = 0L,
) {
    val isSignedInWithGoogle: Boolean
        get() = googleAccountEmail.isNotBlank()

    val hasAppAccess: Boolean
        get() = isSignedInWithGoogle || offlineModeEnabled
    companion object {
        const val DEFAULT_GEMINI_MODEL = "gemini-4-hydrogen"
        const val DEFAULT_CURRENCY = "MYR"

        val PRESET_GEMINI_MODELS = listOf(
            "gemini-4-hydrogen",
            "gemini-3.8-flash",
            "gemini-3.5-flash-lite",
            "gemini-4-carbon",
        )

        fun migrateDeprecatedModel(model: String?): String {
            val cleaned = model?.trim()?.removePrefix("models/").orEmpty()
            if (cleaned.isBlank()) return DEFAULT_GEMINI_MODEL
            return when (cleaned) {
                "gemini-2.5-flash" -> DEFAULT_GEMINI_MODEL
                "gemini-2.5-pro" -> "gemini-3.8-flash"
                "gemini-2.0-flash",
                "gemini-2.0-flash-001",
                "gemini-2.0-flash-lite",
                "gemini-2.0-flash-lite-001",
                -> "gemini-3.5-flash-lite"
                else -> cleaned
            }
        }

        val DEFAULT_PAYMENT_PACKAGES = setOf(
            "com.maybank2u.life", // Maybank MAE
            "my.com.tngdigital.ewallet", // Touch 'n Go eWallet
            "com.cimbmalaysia.octo", // CIMB OCTO
            "com.grabtaxi.passenger", // GrabPay
            "com.pbebank.engage", // PB engage MY
            "com.rhbgroup.rhbmobilebanking", // RHB Mobile
            "com.hongleong.hlbconnect", // HLB Connect
            "com.gx.bank", // GXBank
            "com.boost.my", // Boost
            "com.google.android.apps.walletnfcrel", // Google Wallet
        )
    }
}

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val GEMINI_MODEL = stringPreferencesKey("gemini_model")
        val CURRENCY = stringPreferencesKey("currency")
        val DAILY_CALORIE_TARGET = intPreferencesKey("daily_calorie_target")
        val DAILY_PROTEIN_TARGET = intPreferencesKey("daily_protein_target")
        val DAILY_CARBS_TARGET = intPreferencesKey("daily_carbs_target")
        val DAILY_FAT_TARGET = intPreferencesKey("daily_fat_target")
        val DAILY_STEP_TARGET = intPreferencesKey("daily_step_target")
        val DAILY_SLEEP_HOURS_TARGET = doublePreferencesKey("daily_sleep_hours_target")
        val LIQUID_CASH_RESERVE = doublePreferencesKey("liquid_cash_reserve")
        val BIOMETRIC_LOCK_ENABLED = booleanPreferencesKey("biometric_lock_enabled")
        val PAYMENT_CAPTURE_ENABLED = booleanPreferencesKey("payment_capture_enabled")
        val BACKGROUND_HEALTH_SYNC_ENABLED = booleanPreferencesKey("background_health_sync_enabled")
        val WATCHED_PAYMENT_PACKAGES = stringSetPreferencesKey("watched_payment_packages")
        val GOOGLE_ACCOUNT_EMAIL = stringPreferencesKey("google_account_email")
        val GOOGLE_DISPLAY_NAME = stringPreferencesKey("google_display_name")
        val GOOGLE_PHOTO_URL = stringPreferencesKey("google_photo_url")
        val OFFLINE_MODE_ENABLED = booleanPreferencesKey("offline_mode_enabled")
        val AUTO_DRIVE_SYNC_ENABLED = booleanPreferencesKey("auto_drive_sync_enabled")
        val LAST_DRIVE_SYNC_EPOCH_MILLIS = androidx.datastore.preferences.core.longPreferencesKey("last_drive_sync_epoch_millis")
    }

    val themeModeFlow: Flow<ThemeMode> = context.userSettingsDataStore.data.map { prefs ->
        ThemeMode.fromStored(prefs[Keys.THEME_MODE])
    }

    val settingsFlow: Flow<UserSettings> = context.userSettingsDataStore.data.map { prefs ->
        UserSettings(
            themeMode = ThemeMode.fromStored(prefs[Keys.THEME_MODE]),
            geminiModel = UserSettings.migrateDeprecatedModel(prefs[Keys.GEMINI_MODEL]),
            currency = prefs[Keys.CURRENCY] ?: UserSettings.DEFAULT_CURRENCY,
            dailyCalorieTarget = prefs[Keys.DAILY_CALORIE_TARGET] ?: 2100,
            dailyProteinTargetGrams = prefs[Keys.DAILY_PROTEIN_TARGET] ?: 130,
            dailyCarbsTargetGrams = prefs[Keys.DAILY_CARBS_TARGET] ?: 230,
            dailyFatTargetGrams = prefs[Keys.DAILY_FAT_TARGET] ?: 70,
            dailyStepTarget = prefs[Keys.DAILY_STEP_TARGET] ?: 8000,
            dailySleepHoursTarget = prefs[Keys.DAILY_SLEEP_HOURS_TARGET] ?: 7.5,
            liquidCashReserve = prefs[Keys.LIQUID_CASH_RESERVE] ?: 10000.0,
            biometricLockEnabled = prefs[Keys.BIOMETRIC_LOCK_ENABLED] ?: false,
            paymentCaptureEnabled = prefs[Keys.PAYMENT_CAPTURE_ENABLED] ?: false,
            backgroundHealthSyncEnabled = prefs[Keys.BACKGROUND_HEALTH_SYNC_ENABLED] ?: false,
            watchedPaymentPackages = prefs[Keys.WATCHED_PAYMENT_PACKAGES]
                ?: UserSettings.DEFAULT_PAYMENT_PACKAGES,
            googleAccountEmail = prefs[Keys.GOOGLE_ACCOUNT_EMAIL].orEmpty(),
            googleDisplayName = prefs[Keys.GOOGLE_DISPLAY_NAME].orEmpty(),
            googlePhotoUrl = prefs[Keys.GOOGLE_PHOTO_URL].orEmpty(),
            offlineModeEnabled = prefs[Keys.OFFLINE_MODE_ENABLED] ?: false,
            autoDriveSyncEnabled = prefs[Keys.AUTO_DRIVE_SYNC_ENABLED] ?: true,
            lastDriveSyncEpochMillis = prefs[Keys.LAST_DRIVE_SYNC_EPOCH_MILLIS] ?: 0L,
        )
    }

    suspend fun getSettingsOnce(): UserSettings = settingsFlow.first()

    suspend fun setThemeMode(mode: ThemeMode) {
        context.userSettingsDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun updateGeminiModel(model: String) {
        val cleaned = UserSettings.migrateDeprecatedModel(model)
        context.userSettingsDataStore.edit { it[Keys.GEMINI_MODEL] = cleaned }
    }

    suspend fun updateCurrency(currency: String) {
        val cleaned = currency.trim().uppercase().ifBlank { UserSettings.DEFAULT_CURRENCY }
        context.userSettingsDataStore.edit { it[Keys.CURRENCY] = cleaned }
    }

    suspend fun updateTargets(
        dailyCalories: Int,
        dailyProtein: Int,
        dailyCarbs: Int,
        dailyFat: Int,
        dailySteps: Int,
        dailySleepHours: Double,
        liquidCashReserve: Double,
    ) {
        context.userSettingsDataStore.edit { prefs ->
            prefs[Keys.DAILY_CALORIE_TARGET] = dailyCalories.coerceIn(800, 8000)
            prefs[Keys.DAILY_PROTEIN_TARGET] = dailyProtein.coerceIn(20, 500)
            prefs[Keys.DAILY_CARBS_TARGET] = dailyCarbs.coerceIn(20, 900)
            prefs[Keys.DAILY_FAT_TARGET] = dailyFat.coerceIn(15, 300)
            prefs[Keys.DAILY_STEP_TARGET] = dailySteps.coerceIn(1000, 50000)
            prefs[Keys.DAILY_SLEEP_HOURS_TARGET] = dailySleepHours.coerceIn(4.0, 12.0)
            prefs[Keys.LIQUID_CASH_RESERVE] = liquidCashReserve.coerceAtLeast(0.0)
        }
    }

    suspend fun setBiometricLockEnabled(enabled: Boolean) {
        context.userSettingsDataStore.edit { it[Keys.BIOMETRIC_LOCK_ENABLED] = enabled }
    }

    suspend fun setPaymentCaptureEnabled(enabled: Boolean) {
        context.userSettingsDataStore.edit { it[Keys.PAYMENT_CAPTURE_ENABLED] = enabled }
    }

    suspend fun setBackgroundHealthSyncEnabled(enabled: Boolean) {
        context.userSettingsDataStore.edit { it[Keys.BACKGROUND_HEALTH_SYNC_ENABLED] = enabled }
    }

    suspend fun updateWatchedPaymentPackages(packages: Set<String>) {
        val sanitized = packages.map { it.trim() }.filter { it.isNotBlank() }.toSet()
        context.userSettingsDataStore.edit { it[Keys.WATCHED_PAYMENT_PACKAGES] = sanitized }
    }

    suspend fun saveGoogleAccount(
        email: String,
        displayName: String,
        photoUrl: String,
    ) {
        context.userSettingsDataStore.edit { prefs ->
            prefs[Keys.GOOGLE_ACCOUNT_EMAIL] = email.trim()
            prefs[Keys.GOOGLE_DISPLAY_NAME] = displayName.trim()
            prefs[Keys.GOOGLE_PHOTO_URL] = photoUrl.trim()
            prefs[Keys.OFFLINE_MODE_ENABLED] = false
        }
    }

    suspend fun setOfflineModeEnabled(enabled: Boolean) {
        context.userSettingsDataStore.edit { prefs ->
            prefs[Keys.OFFLINE_MODE_ENABLED] = enabled
        }
    }

    suspend fun clearGoogleAccount() {
        context.userSettingsDataStore.edit { prefs ->
            prefs.remove(Keys.GOOGLE_ACCOUNT_EMAIL)
            prefs.remove(Keys.GOOGLE_DISPLAY_NAME)
            prefs.remove(Keys.GOOGLE_PHOTO_URL)
            prefs.remove(Keys.LAST_DRIVE_SYNC_EPOCH_MILLIS)
            prefs[Keys.OFFLINE_MODE_ENABLED] = false
        }
    }

    suspend fun setAutoDriveSyncEnabled(enabled: Boolean) {
        context.userSettingsDataStore.edit { it[Keys.AUTO_DRIVE_SYNC_ENABLED] = enabled }
    }

    suspend fun updateLastDriveSyncTimestamp(epochMillis: Long) {
        context.userSettingsDataStore.edit { it[Keys.LAST_DRIVE_SYNC_EPOCH_MILLIS] = epochMillis }
    }

    suspend fun restoreSettings(settings: UserSettings) {
        context.userSettingsDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = settings.themeMode.name
            prefs[Keys.GEMINI_MODEL] = UserSettings.migrateDeprecatedModel(settings.geminiModel)
            prefs[Keys.CURRENCY] = settings.currency
            prefs[Keys.DAILY_CALORIE_TARGET] = settings.dailyCalorieTarget
            prefs[Keys.DAILY_PROTEIN_TARGET] = settings.dailyProteinTargetGrams
            prefs[Keys.DAILY_CARBS_TARGET] = settings.dailyCarbsTargetGrams
            prefs[Keys.DAILY_FAT_TARGET] = settings.dailyFatTargetGrams
            prefs[Keys.DAILY_STEP_TARGET] = settings.dailyStepTarget
            prefs[Keys.DAILY_SLEEP_HOURS_TARGET] = settings.dailySleepHoursTarget
            prefs[Keys.LIQUID_CASH_RESERVE] = settings.liquidCashReserve
            prefs[Keys.BIOMETRIC_LOCK_ENABLED] = settings.biometricLockEnabled
            prefs[Keys.PAYMENT_CAPTURE_ENABLED] = settings.paymentCaptureEnabled
            prefs[Keys.BACKGROUND_HEALTH_SYNC_ENABLED] = settings.backgroundHealthSyncEnabled
            prefs[Keys.WATCHED_PAYMENT_PACKAGES] = settings.watchedPaymentPackages
            prefs[Keys.AUTO_DRIVE_SYNC_ENABLED] = settings.autoDriveSyncEnabled
        }
    }

    suspend fun clearAllPreferences() {
        context.userSettingsDataStore.edit { it.clear() }
    }
}
