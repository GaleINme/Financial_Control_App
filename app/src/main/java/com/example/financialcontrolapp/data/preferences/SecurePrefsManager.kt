package com.example.financialcontrolapp.data.preferences

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Hardware-backed EncryptedSharedPreferences storage for sensitive secrets (e.g., Gemini API Key).
 * If Android Keystore is unavailable on a device, secrets are kept in memory for the active
 * session only and are never written to disk in plaintext.
 */
class SecurePrefsManager(context: Context) {

    private var hardwareEncrypted = false
    private val prefs: SharedPreferences? = createEncryptedPrefs(context.applicationContext)

    @Volatile
    private var memoryOnlyApiKey: String = ""

    val isHardwareEncrypted: Boolean
        get() = hardwareEncrypted

    private val _apiKeyFlow = MutableStateFlow(readStoredApiKey())
    val apiKeyFlow: StateFlow<String> = _apiKeyFlow.asStateFlow()

    fun getGeminiApiKey(): String = readStoredApiKey().trim()

    fun setGeminiApiKey(apiKey: String) {
        val cleaned = apiKey.trim()
        val encryptedPrefs = prefs
        if (encryptedPrefs != null) {
            encryptedPrefs.edit().putString(KEY_GEMINI_API_KEY, cleaned).apply()
        } else {
            memoryOnlyApiKey = cleaned
        }
        _apiKeyFlow.value = cleaned
    }

    fun clearAllSecrets() {
        prefs?.edit()?.clear()?.apply()
        memoryOnlyApiKey = ""
        _apiKeyFlow.value = ""
    }

    private fun readStoredApiKey(): String {
        return prefs?.getString(KEY_GEMINI_API_KEY, "").orEmpty().ifEmpty { memoryOnlyApiKey }
    }

    private fun createEncryptedPrefs(context: Context): SharedPreferences? {
        // Remove any legacy plaintext fallback file from earlier builds if present.
        runCatching { context.deleteSharedPreferences(LEGACY_FALLBACK_PREFS_NAME) }

        return runCatching { buildEncryptedPrefs(context) }
            .recoverCatching {
                // One-time recovery if Keystore entry was invalidated (e.g., after OS reset/restore).
                runCatching { context.deleteSharedPreferences(PREFS_NAME) }
                buildEncryptedPrefs(context)
            }
            .onSuccess { hardwareEncrypted = true }
            .onFailure { hardwareEncrypted = false }
            .getOrNull()
    }

    private fun buildEncryptedPrefs(context: Context): SharedPreferences {
        val masterKey = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
        return EncryptedSharedPreferences.create(
            context,
            PREFS_NAME,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
        )
    }

    companion object {
        private const val PREFS_NAME = "pulse_command_secure_prefs"
        private const val LEGACY_FALLBACK_PREFS_NAME = "pulse_command_secure_prefs_fallback"
        private const val KEY_GEMINI_API_KEY = "gemini_api_key"
    }
}
