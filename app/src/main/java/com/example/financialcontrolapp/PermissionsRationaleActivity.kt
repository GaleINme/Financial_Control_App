package com.example.financialcontrolapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.financialcontrolapp.ui.components.AppCard
import com.example.financialcontrolapp.ui.theme.AppTheme
import com.example.financialcontrolapp.ui.theme.ThemeMode

/**
 * Mandatory Activity declared for both androidx.health.ACTION_SHOW_PERMISSIONS_RATIONALE
 * and android.intent.action.VIEW_PERMISSION_USAGE (Android 14+).
 */
class PermissionsRationaleActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT,
            ),
            navigationBarStyle = SystemBarStyle.auto(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT,
            ),
        )
        val container = (application as FinancialControlApplication).container
        setContent {
            val themeMode by container.userPreferencesRepository.themeModeFlow
                .collectAsStateWithLifecycle(initialValue = ThemeMode.SYSTEM)
            val isDark = when (themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.DARK -> true
                ThemeMode.LIGHT -> false
            }

            SideEffect {
                val controller = WindowInsetsControllerCompat(window, window.decorView)
                controller.isAppearanceLightStatusBars = !isDark
                controller.isAppearanceLightNavigationBars = !isDark
            }

            AppTheme(darkTheme = isDark) {
                val colors = AppTheme.colors
                Scaffold(containerColor = colors.background) { innerPadding ->
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding),
                        contentPadding = PaddingValues(20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        item {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.HealthAndSafety,
                                    contentDescription = null,
                                    tint = colors.health,
                                    modifier = Modifier.size(30.dp),
                                )
                                Text(
                                    text = "Health Connect Privacy & Usage",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = colors.textPrimary,
                                )
                            }
                        }

                        item {
                            AppCard {
                                Text(
                                    "Records Read (Read-Only)",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.textPrimary,
                                )
                                listOf(
                                    "Steps & daily activity trends",
                                    "Sleep sessions & duration consistency",
                                    "Heart rate & estimated resting HR",
                                    "Active & Total calories burned (synced with Food Intake)",
                                    "Exercise sessions & duration",
                                    "Weight history",
                                ).forEach { itemText ->
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(
                                            Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            tint = colors.positive,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Text(
                                            itemText,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.textSecondary,
                                        )
                                    }
                                }
                            }
                        }

                        item {
                            AppCard {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(Icons.Rounded.Lock, contentDescription = null, tint = colors.positive)
                                    Text(
                                        "Local-First Privacy Guarantee",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = colors.textPrimary,
                                    )
                                }
                                Text(
                                    text = "The use of information received from Health Connect adheres to the Health Connect Permissions Policy, including the Limited Use requirements. All synced Health Connect records are stored exclusively in your device's local Room database (and your private Google Drive AppData backup if enabled). LifeOS has no backend server and never sells or shares health data. Summaries are sent to Google Gemini only when you manually tap 'Analyze Last 14 Days' or 'Generate Today's Brief' using your own API key.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary,
                                )
                                Text(
                                    text = "Wellness insights are for general fitness and lifestyle tracking only and are not medical advice or diagnosis.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textMuted,
                                )
                            }
                        }

                        item {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Button(
                                    onClick = { finish() },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(14.dp),
                                ) {
                                    Text("Close")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
