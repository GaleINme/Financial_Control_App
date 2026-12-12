package com.example.financialcontrolapp.data.sync

import android.app.Activity
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import com.example.financialcontrolapp.BuildConfig
import com.example.financialcontrolapp.data.backup.BackupRestoreManager
import com.example.financialcontrolapp.data.backup.BackupSummary
import com.example.financialcontrolapp.data.preferences.SecurePrefsManager
import com.example.financialcontrolapp.data.preferences.UserPreferencesRepository
import com.example.financialcontrolapp.data.remote.GoogleAuthExpiredException
import com.example.financialcontrolapp.data.remote.GoogleDriveRestClient
import com.example.financialcontrolapp.service.health.HealthSyncWorker
import com.example.financialcontrolapp.service.notifications.NotificationActionCache
import com.example.financialcontrolapp.service.sync.DriveSyncWorker
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.AuthorizationResult
import com.google.android.gms.auth.api.identity.ClearTokenRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.Scope
import com.google.android.gms.tasks.Task
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.security.MessageDigest
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

sealed interface GoogleAuthStartResult {
    data class AlreadyAuthorized(val accessToken: String) : GoogleAuthStartResult
    data class NeedsConsent(val pendingIntent: PendingIntent) : GoogleAuthStartResult
    data class Failed(val message: String) : GoogleAuthStartResult
}

sealed interface DriveSyncOutcome {
    data class RestoredFromCloud(val summary: BackupSummary) : DriveSyncOutcome
    data class UploadedToCloud(val summary: BackupSummary) : DriveSyncOutcome
}

enum class CloudSyncStatus {
    IDLE,
    SYNCING,
    SYNCED,
    ERROR,
}

data class CloudSyncState(
    val status: CloudSyncStatus = CloudSyncStatus.IDLE,
    val message: String? = null,
)

class GoogleDriveSyncManager(
    private val context: Context,
    private val preferencesRepository: UserPreferencesRepository,
    private val backupRestoreManager: BackupRestoreManager,
    private val securePrefsManager: SecurePrefsManager,
    private val driveClient: GoogleDriveRestClient = GoogleDriveRestClient(),
) {
    private val authClient = Identity.getAuthorizationClient(context.applicationContext)

    private val _syncState = MutableStateFlow(CloudSyncState())
    val syncState: StateFlow<CloudSyncState> = _syncState.asStateFlow()

    @Volatile
    private var lastAccessToken: String? = null

    suspend fun beginGoogleSignIn(): GoogleAuthStartResult = withContext(Dispatchers.IO) {
        try {
            val result = authClient.authorize(buildAuthRequest()).awaitResult()
            if (result.hasResolution()) {
                val intent = result.pendingIntent
                    ?: return@withContext GoogleAuthStartResult.Failed(
                        "Google Sign-In consent intent was unavailable. Check Google Play Services.",
                    )
                GoogleAuthStartResult.NeedsConsent(intent)
            } else {
                val token = result.accessToken
                if (token.isNullOrBlank()) {
                    GoogleAuthStartResult.Failed("Google authorization succeeded without an access token.")
                } else {
                    lastAccessToken = token
                    GoogleAuthStartResult.AlreadyAuthorized(token)
                }
            }
        } catch (e: ApiException) {
            if (BuildConfig.DEBUG) {
                Log.w(TAG, "beginGoogleSignIn ApiException code=${e.statusCode}: ${e.status.statusMessage}", e)
            }
            GoogleAuthStartResult.Failed(formatAuthError(e))
        } catch (e: Exception) {
            if (BuildConfig.DEBUG) {
                Log.w(TAG, "beginGoogleSignIn failed", e)
            }
            GoogleAuthStartResult.Failed(e.message ?: "Unable to start Google Sign-In.")
        }
    }

    fun extractAccessTokenFromIntent(
        data: Intent?,
        resultCode: Int = Activity.RESULT_OK,
    ): Result<String> {
        if (BuildConfig.DEBUG) {
            Log.d(TAG, "extractAccessTokenFromIntent resultCode=$resultCode hasData=${data != null} extras=${data?.extras?.keySet()}")
        }
        if (data == null) {
            val message = if (resultCode != Activity.RESULT_OK) {
                "Google Sign-In was cancelled. You can retry or continue offline."
            } else {
                "Google Sign-In returned no authorization data."
            }
            return Result.failure(IllegalStateException(message))
        }
        return try {
            val result: AuthorizationResult = authClient.getAuthorizationResultFromIntent(data)
            val token = result.accessToken
            if (token.isNullOrBlank()) {
                Result.failure(
                    IllegalStateException("Google Sign-In did not return a Drive access token."),
                )
            } else {
                lastAccessToken = token
                Result.success(token)
            }
        } catch (e: ApiException) {
            if (BuildConfig.DEBUG) {
                Log.w(TAG, "getAuthorizationResultFromIntent ApiException code=${e.statusCode}: ${e.status.statusMessage}", e)
            }
            Result.failure(IllegalStateException(formatAuthError(e), e))
        } catch (e: Exception) {
            if (BuildConfig.DEBUG) {
                Log.w(TAG, "getAuthorizationResultFromIntent failed", e)
            }
            Result.failure(IllegalStateException(e.message ?: "Google authorization failed.", e))
        }
    }

    /**
     * Completes sign-in by fetching the user's Google profile, persisting session state,
     * and running a smart initial sync:
     * - If a cloud backup exists on Google Drive AND local Room data is empty, automatically restores from Drive.
     * - Otherwise uploads the current local snapshot to Google Drive.
     */
    suspend fun completeSignInAndInitialSync(accessToken: String): Result<DriveSyncOutcome> =
        withContext(Dispatchers.IO) {
            _syncState.value = CloudSyncState(CloudSyncStatus.SYNCING, "Signing in and checking Google Drive…")
            runCatching {
                val profile = executeWithTokenRetry(initialToken = accessToken) { token ->
                    driveClient.fetchUserProfile(token)
                }
                val resolvedEmail = profile.email.ifBlank { "Google Account" }
                val resolvedName = profile.name.ifBlank { resolvedEmail.substringBefore("@") }

                preferencesRepository.saveGoogleAccount(
                    email = resolvedEmail,
                    displayName = resolvedName,
                    photoUrl = profile.picture,
                )

                val currentSettings = preferencesRepository.getSettingsOnce()
                if (currentSettings.autoDriveSyncEnabled) {
                    DriveSyncWorker.schedulePeriodicSync(context)
                }

                val hasLocalData = backupRestoreManager.hasAnyLocalData()
                val existingCloudBackup = executeWithTokenRetry(initialToken = lastAccessToken ?: accessToken) { token ->
                    driveClient.findBackupFile(token)
                }

                val outcome = if (!hasLocalData && existingCloudBackup != null && existingCloudBackup.id.isNotBlank()) {
                    _syncState.value = CloudSyncState(CloudSyncStatus.SYNCING, "Restoring your backup from Google Drive…")
                    val jsonContent = executeWithTokenRetry(initialToken = lastAccessToken ?: accessToken) { token ->
                        driveClient.downloadBackupJson(token, existingCloudBackup.id)
                    }
                    val restored = backupRestoreManager.restoreFromBackupJson(jsonContent)
                    preferencesRepository.updateLastDriveSyncTimestamp(System.currentTimeMillis())
                    DriveSyncOutcome.RestoredFromCloud(restored)
                } else {
                    _syncState.value = CloudSyncState(CloudSyncStatus.SYNCING, "Syncing your data to Google Drive…")
                    val (serialized, summary) = backupRestoreManager.serializeBackupJson(includeNotifications = false)
                    executeWithTokenRetry(initialToken = lastAccessToken ?: accessToken) { token ->
                        driveClient.uploadBackupJson(token, serialized)
                    }
                    preferencesRepository.updateLastDriveSyncTimestamp(System.currentTimeMillis())
                    DriveSyncOutcome.UploadedToCloud(summary)
                }

                _syncState.value = CloudSyncState(
                    CloudSyncStatus.SYNCED,
                    when (outcome) {
                        is DriveSyncOutcome.RestoredFromCloud ->
                            "Restored ${outcome.summary.transactionsCount} tx & ${outcome.summary.mealsCount} meals from Google Drive"
                        is DriveSyncOutcome.UploadedToCloud ->
                            "Synced to Google Drive"
                    },
                )
                outcome
            }.onFailure { err ->
                _syncState.value = CloudSyncState(
                    CloudSyncStatus.ERROR,
                    err.message ?: "Google Drive sign-in sync failed.",
                )
            }
        }

    suspend fun syncNow(interactive: Boolean = true): Result<DriveSyncOutcome.UploadedToCloud> =
        withContext(Dispatchers.IO) {
            if (interactive) {
                _syncState.value = CloudSyncState(CloudSyncStatus.SYNCING, "Backing up to Google Drive…")
            }
            runCatching {
                val (serialized, summary) = backupRestoreManager.serializeBackupJson(includeNotifications = false)
                executeWithTokenRetry(initialToken = null) { token ->
                    driveClient.uploadBackupJson(token, serialized)
                }
                preferencesRepository.updateLastDriveSyncTimestamp(System.currentTimeMillis())
                _syncState.value = CloudSyncState(CloudSyncStatus.SYNCED, "Backed up to Google Drive")
                DriveSyncOutcome.UploadedToCloud(summary)
            }.onFailure { err ->
                _syncState.value = CloudSyncState(
                    CloudSyncStatus.ERROR,
                    err.message ?: "Google Drive backup failed.",
                )
            }
        }

    suspend fun restoreFromDrive(): Result<BackupSummary> = withContext(Dispatchers.IO) {
        _syncState.value = CloudSyncState(CloudSyncStatus.SYNCING, "Downloading backup from Google Drive…")
        runCatching {
            val remoteFile = executeWithTokenRetry(initialToken = null) { token ->
                driveClient.findBackupFile(token)
            } ?: error("No LifeOS backup found in your Google Drive yet.")

            val jsonContent = executeWithTokenRetry(initialToken = null) { token ->
                driveClient.downloadBackupJson(token, remoteFile.id)
            }
            val summary = backupRestoreManager.restoreFromBackupJson(jsonContent)
            preferencesRepository.updateLastDriveSyncTimestamp(System.currentTimeMillis())
            _syncState.value = CloudSyncState(CloudSyncStatus.SYNCED, "Restored from Google Drive")
            summary
        }.onFailure { err ->
            _syncState.value = CloudSyncState(
                CloudSyncStatus.ERROR,
                err.message ?: "Google Drive restore failed.",
            )
        }
    }

    suspend fun deleteCloudBackup(): Result<Boolean> = withContext(Dispatchers.IO) {
        runCatching {
            executeWithTokenRetry(initialToken = null) { token ->
                driveClient.deleteBackupFile(token)
            }
        }
    }

    suspend fun signOut(): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            DriveSyncWorker.cancelAllSync(context)
            NotificationActionCache.clearAll()
            lastAccessToken?.let { token ->
                runCatching {
                    authClient.clearToken(ClearTokenRequest.builder().setToken(token).build()).awaitResult()
                }
            }
            lastAccessToken = null
            preferencesRepository.clearGoogleAccount()
            _syncState.value = CloudSyncState(CloudSyncStatus.IDLE, null)
        }
    }

    /**
     * Full account & data erasure (Google Play Account Deletion Policy, GDPR Art. 17,
     * ISO/IEC 27701 §7.3.6, RFC 7009 OAuth Token Revocation):
     * 1. Cancels background Drive & Health sync workers.
     * 2. Deletes the Google Drive AppData backup file (best-effort if online).
     * 3. Revokes the Google OAuth 2.0 token server-side via RFC 7009 and clears cached tokens.
     * 4. Wipes all local Room DB tables, encrypted API keys, DataStore settings, and cached intents.
     */
    suspend fun deleteAccountAndAllData(): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            DriveSyncWorker.cancelAllSync(context)
            HealthSyncWorker.cancelPeriodicSync(context)
            NotificationActionCache.clearAll()

            val tokenForCleanup = lastAccessToken ?: runCatching { acquireSilentAccessToken() }.getOrNull()
            if (!tokenForCleanup.isNullOrBlank()) {
                runCatching { driveClient.deleteBackupFile(tokenForCleanup) }
                runCatching { driveClient.revokeOAuthToken(tokenForCleanup) }
                runCatching {
                    authClient.clearToken(ClearTokenRequest.builder().setToken(tokenForCleanup).build()).awaitResult()
                }
            }
            lastAccessToken = null

            backupRestoreManager.clearAllLocalData().getOrThrow()
            securePrefsManager.clearAllSecrets()
            preferencesRepository.clearAllPreferences()
            _syncState.value = CloudSyncState(CloudSyncStatus.IDLE, null)
        }
    }

    fun requestBackgroundSyncIfEnabled() {
        DriveSyncWorker.enqueueImmediateSync(context)
    }

    private suspend fun <T> executeWithTokenRetry(
        initialToken: String?,
        block: suspend (String) -> T,
    ): T {
        val firstToken = initialToken ?: acquireSilentAccessToken()
        return try {
            block(firstToken)
        } catch (_: GoogleAuthExpiredException) {
            runCatching {
                authClient.clearToken(ClearTokenRequest.builder().setToken(firstToken).build()).awaitResult()
            }
            val refreshedToken = acquireSilentAccessToken()
            block(refreshedToken)
        }
    }

    private suspend fun acquireSilentAccessToken(): String {
        val result = try {
            authClient.authorize(buildAuthRequest()).awaitResult()
        } catch (e: ApiException) {
            throw IllegalStateException(formatAuthError(e), e)
        }
        if (result.hasResolution()) {
            error("Google Drive authorization expired. Please sign out and sign in with Google again.")
        }
        val token = result.accessToken
            ?: error("Unable to obtain Google Drive access token.")
        lastAccessToken = token
        return token
    }

    private fun buildAuthRequest(): AuthorizationRequest =
        AuthorizationRequest.builder()
            .setRequestedScopes(REQUIRED_SCOPES)
            .build()

    private fun formatAuthError(e: ApiException): String {
        return when (e.statusCode) {
            8, 10 -> if (BuildConfig.DEBUG) {
                val sha1 = getAppSigningSha1()
                val pkg = context.packageName
                buildString {
                    append("Google Sign-In is not registered in Google Cloud Console (code ${e.statusCode}). ")
                    append("Create an Android OAuth 2.0 Client ID for package \"$pkg\"")
                    if (!sha1.isNullOrBlank()) {
                        append(" with SHA-1 $sha1")
                    }
                    append(", enable the Google Drive API, and add your Google email as a Test user on the OAuth consent screen.")
                }
            } else {
                "Google Sign-In is currently unavailable. You can continue offline and connect Google Drive later in Settings."
            }
            7 -> "Network error while contacting Google. Check your internet connection and retry."
            16, 12501 -> "Google Sign-In was cancelled. You can retry or continue offline."
            else -> if (BuildConfig.DEBUG) {
                "Google Sign-In failed (code ${e.statusCode}): ${e.status.statusMessage ?: e.localizedMessage ?: "Unknown error"}"
            } else {
                "Unable to sign in with Google right now. Please try again or continue offline."
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun getAppSigningSha1(): String? = runCatching {
        val pm = context.packageManager
        val signatures = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val info = pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNING_CERTIFICATES)
            val signingInfo = info.signingInfo ?: return@runCatching null
            if (signingInfo.hasMultipleSigners()) signingInfo.apkContentsSigners
            else signingInfo.signingCertificateHistory
        } else {
            pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNATURES).signatures
        }
        val certBytes = signatures?.firstOrNull()?.toByteArray() ?: return@runCatching null
        val digest = MessageDigest.getInstance("SHA-1").digest(certBytes)
        digest.joinToString(":") { byte -> "%02X".format(byte) }
    }.getOrNull()

    private suspend fun <T> Task<T>.awaitResult(): T = suspendCancellableCoroutine { cont ->
        addOnSuccessListener { result ->
            if (cont.isActive) cont.resume(result)
        }
        addOnFailureListener { exception ->
            if (cont.isActive) cont.resumeWithException(exception)
        }
        addOnCanceledListener {
            cont.cancel()
        }
    }

    companion object {
        private const val TAG = "GoogleDriveSync"
        const val SCOPE_DRIVE_APPDATA = "https://www.googleapis.com/auth/drive.appdata"
        const val SCOPE_EMAIL = "https://www.googleapis.com/auth/userinfo.email"
        const val SCOPE_PROFILE = "https://www.googleapis.com/auth/userinfo.profile"

        val REQUIRED_SCOPES: List<Scope> = listOf(
            Scope(SCOPE_DRIVE_APPDATA),
            Scope(SCOPE_EMAIL),
            Scope(SCOPE_PROFILE),
        )
    }
}
