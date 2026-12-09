package com.example.financialcontrolapp

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.view.WindowInsetsControllerCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.financialcontrolapp.ui.components.BiometricLockScreen
import com.example.financialcontrolapp.ui.navigation.CommandCenterApp
import com.example.financialcontrolapp.ui.theme.AppTheme
import com.example.financialcontrolapp.ui.theme.ThemeMode
import com.example.financialcontrolapp.ui.theme.ThemeViewModel

/**
 * Extends FragmentActivity (required by AndroidX BiometricPrompt).
 */
class MainActivity : FragmentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(
                AndroidColor.TRANSPARENT,
                AndroidColor.TRANSPARENT,
            ),
            navigationBarStyle = SystemBarStyle.auto(
                AndroidColor.TRANSPARENT,
                AndroidColor.TRANSPARENT,
            ),
        )

        val container = (application as FinancialControlApplication).container

        setContent {
            val themeVm: ThemeViewModel = viewModel(factory = ThemeViewModel.factory(container))
            val themeMode by themeVm.themeMode.collectAsStateWithLifecycle()
            val systemDark = isSystemInDarkTheme()
            val isDark = when (themeMode) {
                ThemeMode.SYSTEM -> systemDark
                ThemeMode.DARK -> true
                ThemeMode.LIGHT -> false
            }

            SideEffect {
                val controller = WindowInsetsControllerCompat(window, window.decorView)
                controller.isAppearanceLightStatusBars = !isDark
                controller.isAppearanceLightNavigationBars = !isDark
            }

            AppTheme(darkTheme = isDark) {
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
                    color = AppTheme.colors.background,
                ) {
                    val currentSettings = settings
                    when {
                        currentSettings == null -> {
                            // Brief themed surface while DataStore loads initial preference
                        }
                        currentSettings.biometricLockEnabled && !isUnlocked -> {
                            BiometricLockScreen(
                                errorMessage = lockError,
                                onUnlockClick = triggerBiometric,
                            )
                        }
                        else -> {
                            CommandCenterApp(
                                container = container,
                                themeViewModel = themeVm,
                            )
                        }
                    }
                }
            }
        }
    }
}
