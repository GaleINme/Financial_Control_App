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
 */
class SecurePrefsManager(context: Context) {

    private var hardwareEncrypted = false
    private val prefs: SharedPreferences = createEncryptedPrefs(context.applicationContext)

    val isHardwareEncrypted: Boolean
        get() = hardwareEncrypted

    private val _apiKeyFlow = MutableStateFlow(prefs.getString(KEY_GEMINI_API_KEY, "").orEmpty())
    val apiKeyFlow: StateFlow<String> = _apiKeyFlow.asStateFlow()

    fun getGeminiApiKey(): String = prefs.getString(KEY_GEMINI_API_KEY, "").orEmpty().trim()

    fun setGeminiApiKey(apiKey: String) {
        val cleaned = apiKey.trim()
        prefs.edit().putString(KEY_GEMINI_API_KEY, cleaned).apply()
        _apiKeyFlow.value = cleaned
    }

    fun clearAllSecrets() {
        prefs.edit().clear().apply()
        _apiKeyFlow.value = ""
    }

    private fun createEncryptedPrefs(context: Context): SharedPreferences {
        return try {
            val masterKey = MasterKey.Builder(context)
                .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                .build()
            EncryptedSharedPreferences.create(
                context,
                PREFS_NAME,
                masterKey,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
            ).also {
                hardwareEncrypted = true
            }
        } catch (_: Exception) {
            hardwareEncrypted = false
            // Fallback only if Android Keystore is unavailable
            context.getSharedPreferences(FALLBACK_PREFS_NAME, Context.MODE_PRIVATE)
        }
    }

    companion object {
        private const val PREFS_NAME = "pulse_command_secure_prefs"
        private const val FALLBACK_PREFS_NAME = "pulse_command_secure_prefs_fallback"
        private const val KEY_GEMINI_API_KEY = "gemini_api_key"
    }
}
