package com.example.financialcontrolapp

import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.financialcontrolapp.ui.components.BiometricLockScreen
import com.example.financialcontrolapp.ui.navigation.CommandCenterApp
import com.example.financialcontrolapp.ui.theme.FinancialControlAppTheme
import com.example.financialcontrolapp.ui.theme.ObsidianBackground

/**
 * Extends FragmentActivity (required by AndroidX BiometricPrompt).
 */
class MainActivity : FragmentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )

        val container = (application as FinancialControlApplication).container

        setContent {
            FinancialControlAppTheme(darkTheme = true) {
                val settings by container.userPreferencesRepository.settingsFlow
                    .collectAsStateWithLifecycle(initialValue = null)

                var isUnlocked by remember { mutableStateOf(false) }
                var lockError by remember { mutableStateOf<String?>(null) }

                val triggerBiometric: () -> Unit = {
                    lockError = null
                    container.biometricAuthManager.authenticate(
                        activity = this,
                        onSuccess = {
                            isUnlocked = true
                            lockError = null
                        },
                        onError = { err ->
                            lockError = err
                        },
                    )
                }

                LaunchedEffect(settings?.biometricLockEnabled) {
                    val lockEnabled = settings?.biometricLockEnabled ?: return@LaunchedEffect
                    if (!lockEnabled) {
                        isUnlocked = true
                    } else if (!isUnlocked) {
                        triggerBiometric()
                    }
                }

                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = ObsidianBackground,
                ) {
                    val currentSettings = settings
                    when {
                        currentSettings == null -> {
                            // Brief dark surface while DataStore loads initial preference
                        }
                        currentSettings.biometricLockEnabled && !isUnlocked -> {
                            BiometricLockScreen(
                                errorMessage = lockError,
                                onUnlockClick = triggerBiometric,
                            )
                        }
                        else -> {
                            CommandCenterApp(container = container)
                        }
                    }
                }
            }
        }
    }
}
