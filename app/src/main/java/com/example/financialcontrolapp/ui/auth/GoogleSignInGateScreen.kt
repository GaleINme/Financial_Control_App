package com.example.financialcontrolapp.ui.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.example.financialcontrolapp.ui.components.AppCard
import com.example.financialcontrolapp.ui.components.LegalDocumentDialog
import com.example.financialcontrolapp.ui.components.LegalDocumentType
import com.example.financialcontrolapp.ui.theme.AppTheme

@Composable
fun GoogleSignInGateScreen(
    isLoading: Boolean,
    statusMessage: String?,
    errorMessage: String?,
    onSignInClick: () -> Unit,
    onContinueOfflineClick: () -> Unit,
) {
    val colors = AppTheme.colors
    var activeLegalDoc by remember { mutableStateOf<LegalDocumentType?>(null) }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 20.dp),
        contentAlignment = Alignment.Center,
    ) {
        AppCard(
            contentPadding = PaddingValues(24.dp),
            verticalSpacing = 18.dp,
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(80.dp)
                        .clip(CircleShape)
                        .background(colors.accent.copy(alpha = if (colors.isDark) 0.16f else 0.12f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CloudDone,
                        contentDescription = "Google Drive Sync",
                        tint = colors.accent,
                        modifier = Modifier.size(40.dp),
                    )
                }

                Text(
                    text = "Welcome to LifeOS",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary,
                    textAlign = TextAlign.Center,
                )

                Text(
                    text = "Sign in with your Google account to keep your finance, nutrition, health, and settings synced to your private Google Drive—or continue offline on this device.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary,
                    textAlign = TextAlign.Center,
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SignInFeatureRow(
                    icon = Icons.Rounded.Sync,
                    title = "Automatic Google Drive Backup",
                    subtitle = "Syncs quietly in the background and whenever you leave the app.",
                    tint = colors.accent,
                )
                SignInFeatureRow(
                    icon = Icons.Rounded.Lock,
                    title = "Private App-Only Drive Folder",
                    subtitle = "Stored in Google Drive's hidden AppData space—only LifeOS can access it.",
                    tint = colors.positive,
                )
                SignInFeatureRow(
                    icon = Icons.Rounded.AccountCircle,
                    title = "Instant Restore on Reinstall",
                    subtitle = "Sign in on a new or wiped device to restore your history automatically.",
                    tint = colors.secondaryAccent,
                )
            }

            if (!statusMessage.isNullOrBlank()) {
                Text(
                    text = statusMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.accent,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            if (!errorMessage.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.negative.copy(alpha = if (colors.isDark) 0.16f else 0.10f))
                        .padding(12.dp),
                ) {
                    Text(
                        text = errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.negative,
                    )
                }
            }

            Spacer(modifier = Modifier.height(2.dp))

            Button(
                onClick = onSignInClick,
                enabled = !isLoading,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.accent,
                    contentColor = if (colors.isDark) Color(0xFF04131D) else Color.White,
                ),
                contentPadding = PaddingValues(vertical = 15.dp),
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = if (colors.isDark) Color(0xFF04131D) else Color.White,
                    )
                    Spacer(modifier = Modifier.size(10.dp))
                    Text("Connecting to Google…", style = MaterialTheme.typography.labelLarge)
                } else {
                    Text("Continue with Google", style = MaterialTheme.typography.labelLarge)
                }
            }

            OutlinedButton(
                onClick = onContinueOfflineClick,
                enabled = !isLoading,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(vertical = 13.dp),
            ) {
                Text(
                    text = "Continue Offline (Local Only)",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.textPrimary,
                )
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = "Requests only Google Drive AppData (hidden backup) and basic profile/email, complying with Google API Limited Use requirements.",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textMuted,
                    textAlign = TextAlign.Center,
                )
                Row(
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(
                        onClick = { activeLegalDoc = LegalDocumentType.PRIVACY_POLICY },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                    ) {
                        Text("Privacy Policy", style = MaterialTheme.typography.labelMedium)
                    }
                    Text("·", color = colors.textMuted)
                    TextButton(
                        onClick = { activeLegalDoc = LegalDocumentType.TERMS_OF_SERVICE },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                    ) {
                        Text("Terms of Service", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }

    activeLegalDoc?.let { doc ->
        LegalDocumentDialog(
            documentType = doc,
            onDismiss = { activeLegalDoc = null },
        )
    }
}

@Composable
private fun SignInFeatureRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    tint: Color,
) {
    val colors = AppTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(tint.copy(alpha = if (colors.isDark) 0.16f else 0.12f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(18.dp),
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = colors.textPrimary,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun GoogleSignInGatePreview() {
    AppTheme {
        GoogleSignInGateScreen(
            isLoading = false,
            statusMessage = null,
            errorMessage = null,
            onSignInClick = {},
            onContinueOfflineClick = {},
        )
    }
}
