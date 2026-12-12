package com.example.financialcontrolapp.ui.components

import android.content.Intent
import androidx.core.net.toUri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.financialcontrolapp.ui.theme.AppTheme

object LegalUrls {
    const val PRIVACY_POLICY = "https://galeinme.github.io/Financial_Control_App/privacy.html"
    const val TERMS_OF_SERVICE = "https://galeinme.github.io/Financial_Control_App/terms.html"
    const val DATA_DELETION = "https://galeinme.github.io/Financial_Control_App/data-deletion.html"
}

enum class LegalDocumentType(val title: String, val webUrl: String) {
    PRIVACY_POLICY("Privacy Policy & Google Limited Use", LegalUrls.PRIVACY_POLICY),
    TERMS_OF_SERVICE("Terms of Service & Disclaimers", LegalUrls.TERMS_OF_SERVICE),
    SECURITY_ISO_COMPLIANCE("Security, Protocols & ISO Controls", LegalUrls.DATA_DELETION),
}

@Composable
fun LegalDocumentDialog(
    documentType: LegalDocumentType,
    isHardwareEncrypted: Boolean = true,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val colors = AppTheme.colors

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(documentType.title) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                when (documentType) {
                    LegalDocumentType.PRIVACY_POLICY -> {
                        LegalSection(
                            heading = "1. Google API Limited Use Disclosure",
                            body = "LifeOS's use and transfer to any other app of information received from Google APIs adheres to the Google API Services User Data Policy, including the Limited Use requirements. LifeOS requests only drive.appdata (app-private backup file), userinfo.email, and userinfo.profile. LifeOS never sells Google data, never shows ads, and never trains generalized AI/ML models on Google user data.",
                        )
                        LegalSection(
                            heading = "2. Google Health Connect Limited Use",
                            body = "Health Connect records (Steps, Sleep, Heart Rate, Calories, Exercise, and Weight) are read only while you actively use the app to render your personal wellness dashboard and net calorie balance. Data stays locally on your device (and in your private Drive AppData backup if enabled). Summaries are sent to Google Gemini only when you manually tap an AI analysis button.",
                        )
                        LegalSection(
                            heading = "3. Notification Access (On-Device Only)",
                            body = "If granted, Notification Access reads only WhatsApp, WhatsApp Business, Messenger, Instagram, and user-enabled banking alerts strictly on-device. Message previews are excluded from Google Drive cloud backups and are never transmitted to any developer backend.",
                        )
                        LegalSection(
                            heading = "4. User-Initiated Gemini AI",
                            body = "Gemini AI API calls happen only when you tap an AI action (Parse Statement, Analyze Meal, Analyze Health, or Daily Brief) using your own encrypted API key. No background AI uploads occur.",
                        )
                        LegalSection(
                            heading = "5. Your Rights (GDPR / CCPA / PDPA)",
                            body = "You can export all data (JSON/CSV) or permanently erase all local data, encrypted keys, Google Drive AppData backups, and revoke Google OAuth tokens (RFC 7009) anytime in Settings → Legal, Privacy & Compliance.",
                        )
                    }

                    LegalDocumentType.TERMS_OF_SERVICE -> {
                        LegalSection(
                            heading = "1. Not Financial or Credit Bureau Advice",
                            body = "The Financial Power Index and Estimated Credit Health Score (300–850) are internal heuristic estimates computed only from your logged records. They are not official credit bureau scores (CTOS, CCRIS, Experian, FICO) and do not constitute financial, tax, or legal advice.",
                        )
                        LegalSection(
                            heading = "2. Not Medical Advice",
                            body = "Meal calorie/macro estimates, Health Connect summaries, and AI wellness suggestions are for general fitness and lifestyle tracking only. LifeOS is not a medical device and does not diagnose, treat, cure, or prevent any disease.",
                        )
                        LegalSection(
                            heading = "3. User Responsibility",
                            body = "You are responsible for safeguarding your device, Google Account, and Gemini API key, and for reviewing AI-extracted transactions or meal nutrition figures before saving.",
                        )
                        LegalSection(
                            heading = "4. Contact",
                            body = "Privacy, legal, or deletion inquiries: leawbk@gmail.com",
                        )
                    }

                    LegalDocumentType.SECURITY_ISO_COMPLIANCE -> {
                        LegalSection(
                            heading = "Transport Protocols (RFC 8446 / RFC 9110)",
                            body = "Cleartext HTTP is disabled app-wide via network_security_config.xml (system CAs only). All API calls enforce OkHttp RESTRICTED_TLS / MODERN_TLS (TLS 1.2+/1.3 AEAD ciphers) with SSL downgrade redirects disabled.",
                        )
                        LegalSection(
                            heading = "Storage & Screen Security (ISO/IEC 27001 & OWASP MASVS)",
                            body = "API Key Storage: ${if (isHardwareEncrypted) "Android Keystore Active (AES-256-GCM / AES-256-SIV)" else "Session-Only Memory (never written in plaintext)"}. Local app data lives inside Android's sandboxed storage with Android Auto Backup and Device-to-Device transfer explicitly excluded. Biometric Lock enforces FLAG_SECURE and automatically re-locks after backgrounding.",
                        )
                        LegalSection(
                            heading = "OAuth 2.0 Revocation (RFC 6749 & RFC 7009)",
                            body = "Deleting your account in Settings deletes your Google Drive AppData backup and sends an RFC 7009 token revocation request to oauth2.googleapis.com/revoke before wiping all local databases and keys.",
                        )
                    }
                }
                Text(
                    text = "Web URL: ${documentType.webUrl}",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textMuted,
                )
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) {
                Text("Close")
            }
        },
        dismissButton = {
            TextButton(
                onClick = {
                    runCatching {
                        context.startActivity(
                            Intent(Intent.ACTION_VIEW, documentType.webUrl.toUri()).apply {
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            },
                        )
                    }
                },
            ) {
                Text("Open Web Page")
            }
        },
    )
}

/**
 * Google Play Prominent Disclosure displayed BEFORE redirecting the user to Android's
 * Notification Listener Settings.
 */
@Composable
fun NotificationAccessDisclosureDialog(
    onAcceptAndContinue: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Notification Access Disclosure") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "To power the Unified Communications Hub and optional Real-Time Payment Capture, LifeOS requests Android Notification Access to read:",
                    style = MaterialTheme.typography.bodySmall,
                )
                Text(
                    text = "• Message previews & reply actions strictly from WhatsApp, WhatsApp Business, Facebook Messenger, and Instagram.\n• Optional transaction alert text only from banking/e-wallet apps you explicitly enable in Settings.",
                    style = MaterialTheme.typography.bodySmall,
                )
                Text(
                    text = "Privacy Guarantee: All notification data is processed 100% locally on your device, is never sold or shared with third parties, and can be revoked anytime in Android Settings.",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                )
            }
        },
        confirmButton = {
            Button(onClick = onAcceptAndContinue) {
                Text("Agree & Open Settings")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Not Now")
            }
        },
    )
}

/**
 * Google Play Prominent Disclosure displayed BEFORE launching the Health Connect
 * runtime permission sheet.
 */
@Composable
fun HealthConnectDisclosureDialog(
    onAcceptAndContinue: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Health Connect Data Disclosure") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "To display your personal wellness dashboard and daily net calorie balance, LifeOS requests read-only Health Connect access to:",
                    style = MaterialTheme.typography.bodySmall,
                )
                Text(
                    text = "• Steps, Sleep Sessions, Heart Rate, Active & Total Calories Burned, Exercise Sessions, and Weight.",
                    style = MaterialTheme.typography.bodySmall,
                )
                Text(
                    text = "Privacy & Limited Use: Data is read only in the foreground, stored locally on your device (and backed up to your private Google Drive AppData folder if you enable Drive sync), and never sold or used for ads. Aggregated wellness summaries are sent to Google Gemini only when you manually tap an AI analysis action using your own API key.",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                )
            }
        },
        confirmButton = {
            Button(onClick = onAcceptAndContinue) {
                Text("Agree & Continue")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Not Now")
            }
        },
    )
}

@Composable
private fun LegalSection(
    heading: String,
    body: String,
) {
    val colors = AppTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = heading,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = colors.textPrimary,
        )
        Text(
            text = body,
            style = MaterialTheme.typography.bodySmall,
            color = colors.textSecondary,
        )
    }
}
