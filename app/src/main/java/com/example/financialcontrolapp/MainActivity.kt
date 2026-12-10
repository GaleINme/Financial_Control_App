package com.example.financialcontrolapp

import android.graphics.Color as AndroidColor
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.view.WindowInsetsControllerCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.financialcontrolapp.data.sync.GoogleAuthStartResult
import com.example.financialcontrolapp.service.sync.DriveSyncWorker
import com.example.financialcontrolapp.ui.auth.GoogleSignInGateScreen
import com.example.financialcontrolapp.ui.components.BiometricLockScreen
import com.example.financialcontrolapp.ui.navigation.CommandCenterApp
import com.example.financialcontrolapp.ui.theme.AppTheme
import com.example.financialcontrolapp.ui.theme.ThemeMode
import com.example.financialcontrolapp.ui.theme.ThemeViewModel
import kotlinx.coroutines.launch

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
                val cloudSyncState by container.googleDriveSyncManager.syncState
                    .collectAsStateWithLifecycle()
                val scope = rememberCoroutineScope()

                // Enforce FLAG_SECURE when Biometric Lock is enabled (blocks Recents snapshots
                // and unauthorized screen capture of financial/health data — OWASP MASVS-PLATFORM).
                SideEffect {
                    if (settings?.biometricLockEnabled == true) {
                        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                    } else {
                        window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                    }
                }

                var isSigningIn by remember { mutableStateOf(false) }
                var signInError by remember { mutableStateOf<String?>(null) }

                var isUnlocked by remember { mutableStateOf(false) }
                var lockError by remember { mutableStateOf<String?>(null) }

                fun finishSignInWithToken(accessToken: String) {
                    scope.launch {
                        isSigningIn = true
                        signInError = null
                        container.googleDriveSyncManager.completeSignInAndInitialSync(accessToken)
                            .onFailure { err ->
                                signInError = err.message ?: "Unable to complete Google Drive sync."
                            }
                        isSigningIn = false
                    }
                }

                val googleConsentLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.StartIntentSenderForResult(),
                ) { activityResult ->
                    container.googleDriveSyncManager.extractAccessTokenFromIntent(
                        data = activityResult.data,
                        resultCode = activityResult.resultCode,
                    )
                        .onSuccess { token -> finishSignInWithToken(token) }
                        .onFailure { err ->
                            isSigningIn = false
                            signInError = err.message ?: "Google authorization failed."
                        }
                }

                val triggerGoogleSignIn: () -> Unit = {
                    if (!isSigningIn) {
                        scope.launch {
                            isSigningIn = true
                            signInError = null
                            when (val start = container.googleDriveSyncManager.beginGoogleSignIn()) {
                                is GoogleAuthStartResult.AlreadyAuthorized -> {
                                    finishSignInWithToken(start.accessToken)
                                }
                                is GoogleAuthStartResult.NeedsConsent -> {
                                    val request = IntentSenderRequest.Builder(start.pendingIntent).build()
                                    googleConsentLauncher.launch(request)
                                }
                                is GoogleAuthStartResult.Failed -> {
                                    isSigningIn = false
                                    signInError = start.message
                                }
                            }
                        }
                    }
                }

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

                LaunchedEffect(settings?.isSignedInWithGoogle, settings?.biometricLockEnabled) {
                    val current = settings ?: return@LaunchedEffect
                    if (!current.isSignedInWithGoogle) {
                        isUnlocked = false
                        return@LaunchedEffect
                    }
                    if (!current.biometricLockEnabled) {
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
                        !currentSettings.isSignedInWithGoogle -> {
                            GoogleSignInGateScreen(
                                isLoading = isSigningIn,
                                statusMessage = if (isSigningIn) cloudSyncState.message else null,
                                errorMessage = signInError,
                                onSignInClick = triggerGoogleSignIn,
                            )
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

    override fun onStop() {
        super.onStop()
        val container = (application as FinancialControlApplication).container
        lifecycleScope.launch {
            val settings = container.userPreferencesRepository.getSettingsOnce()
            if (settings.isSignedInWithGoogle && settings.autoDriveSyncEnabled) {
                DriveSyncWorker.enqueueImmediateSync(applicationContext)
            }
        }
    }
}
