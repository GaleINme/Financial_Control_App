package com.example.financialcontrolapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.financialcontrolapp.ui.components.CommandCard
import com.example.financialcontrolapp.ui.theme.CyanAccent
import com.example.financialcontrolapp.ui.theme.EmeraldAccent
import com.example.financialcontrolapp.ui.theme.FinancialControlAppTheme
import com.example.financialcontrolapp.ui.theme.ObsidianBackground
import com.example.financialcontrolapp.ui.theme.TextMuted
import com.example.financialcontrolapp.ui.theme.TextSecondary

/**
 * Mandatory Activity declared for both androidx.health.ACTION_SHOW_PERMISSIONS_RATIONALE
 * and android.intent.action.VIEW_PERMISSION_USAGE (Android 14+).
 */
class PermissionsRationaleActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        setContent {
            FinancialControlAppTheme(darkTheme = true) {
                Scaffold(containerColor = ObsidianBackground) { innerPadding ->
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
                                    tint = CyanAccent,
                                    modifier = Modifier.size(30.dp),
                                )
                                Text(
                                    text = "Health Connect Privacy & Usage",
                                    style = MaterialTheme.typography.headlineSmall,
                                )
                            }
                        }

                        item {
                            CommandCard {
                                Text("Records Read (Read-Only)", style = MaterialTheme.typography.titleMedium)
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
                                            tint = EmeraldAccent,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Text(itemText, style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                        }

                        item {
                            CommandCard {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(Icons.Rounded.Lock, contentDescription = null, tint = EmeraldAccent)
                                    Text("Local-First Privacy Guarantee", style = MaterialTheme.typography.titleMedium)
                                }
                                Text(
                                    text = "All synced Health Connect records are stored exclusively in your device's local Room database. Pulse Command has no backend server and never sells or shares health data. Summaries are sent to Google Gemini only when you manually tap 'Analyze Last 14 Days' or 'Generate Today's Brief' using your own API key.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                )
                                Text(
                                    text = "Wellness insights are for general fitness and lifestyle tracking only and are not medical advice or diagnosis.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextMuted,
                                )
                            }
                        }

                        item {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Button(
                                    onClick = { finish() },
                                    modifier = Modifier.fillMaxWidth(),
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
