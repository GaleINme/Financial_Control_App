package com.example.financialcontrolapp.data.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.FormBody
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException

class GoogleAuthExpiredException(message: String) : IOException(message)

@Serializable
data class GoogleUserProfile(
    val sub: String = "",
    val email: String = "",
    val name: String = "",
    val picture: String = "",
)

@Serializable
data class DriveFileMetadata(
    val id: String = "",
    val name: String = "",
    val modifiedTime: String = "",
    val size: String = "",
)

@Serializable
private data class DriveFileListResponse(
    val files: List<DriveFileMetadata> = emptyList(),
)

@Serializable
private data class DriveErrorEnvelope(
    val error: DriveErrorDetail? = null,
)

@Serializable
private data class DriveErrorDetail(
    val code: Int? = null,
    val message: String? = null,
)

@Serializable
private data class DriveCreateMetadata(
    val name: String,
    val parents: List<String>,
    @SerialName("mimeType")
    val mimeType: String = "application/json",
)

/**
 * Lightweight Google OAuth UserInfo + Google Drive REST API v3 client targeting the
 * app-private `appDataFolder` space (no bloated Google Java Drive SDK required).
 */
class GoogleDriveRestClient(
    private val client: OkHttpClient = defaultClient(),
) {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        encodeDefaults = true
    }

    suspend fun fetchUserProfile(accessToken: String): GoogleUserProfile = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url(USERINFO_URL)
            .header("Authorization", "Bearer $accessToken")
            .get()
            .build()

        val body = executeForBody(request, "Google UserInfo")
        json.decodeFromString<GoogleUserProfile>(body)
    }

    suspend fun findBackupFile(
        accessToken: String,
        fileName: String = BACKUP_FILE_NAME,
    ): DriveFileMetadata? = withContext(Dispatchers.IO) {
        val primary = findExactFile(accessToken, fileName)
        if (primary != null || fileName != BACKUP_FILE_NAME) {
            primary
        } else {
            findExactFile(accessToken, LEGACY_BACKUP_FILE_NAME)
        }
    }

    private fun findExactFile(
        accessToken: String,
        fileName: String,
    ): DriveFileMetadata? {
        val url = DRIVE_FILES_URL.toHttpUrl().newBuilder()
            .addQueryParameter("spaces", "appDataFolder")
            .addQueryParameter("fields", "files(id,name,modifiedTime,size)")
            .addQueryParameter("q", "name='$fileName' and trashed=false")
            .addQueryParameter("orderBy", "modifiedTime desc")
            .addQueryParameter("pageSize", "5")
            .build()

        val request = Request.Builder()
            .url(url)
            .header("Authorization", "Bearer $accessToken")
            .get()
            .build()

        val body = executeForBody(request, "Drive list backup")
        return json.decodeFromString<DriveFileListResponse>(body).files.firstOrNull()
    }

    suspend fun uploadBackupJson(
        accessToken: String,
        jsonPayload: String,
        fileName: String = BACKUP_FILE_NAME,
    ): DriveFileMetadata = withContext(Dispatchers.IO) {
        val existing = findBackupFile(accessToken, fileName)
        if (existing != null && existing.id.isNotBlank()) {
            updateExistingFile(accessToken, existing.id, jsonPayload)
        } else {
            createNewFile(accessToken, fileName, jsonPayload)
        }
    }

    suspend fun downloadBackupJson(
        accessToken: String,
        fileId: String,
    ): String = withContext(Dispatchers.IO) {
        val url = "$DRIVE_FILES_URL/$fileId".toHttpUrl().newBuilder()
            .addQueryParameter("alt", "media")
            .build()

        val request = Request.Builder()
            .url(url)
            .header("Authorization", "Bearer $accessToken")
            .get()
            .build()

        executeForBody(request, "Drive download backup")
    }

    suspend fun deleteBackupFile(
        accessToken: String,
        fileName: String = BACKUP_FILE_NAME,
    ): Boolean = withContext(Dispatchers.IO) {
        val existing = findBackupFile(accessToken, fileName) ?: return@withContext false
        if (existing.id.isBlank()) return@withContext false

        val request = Request.Builder()
            .url("$DRIVE_FILES_URL/${existing.id}")
            .header("Authorization", "Bearer $accessToken")
            .delete()
            .build()

        client.newCall(request).execute().use { response ->
            if (response.code == 401) {
                throw GoogleAuthExpiredException("Google session expired (HTTP 401).")
            }
            if (!response.isSuccessful && response.code != 404) {
                val msg = extractErrorMessage(response.body?.string().orEmpty())
                throw IOException("Drive delete failed (HTTP ${response.code}): $msg")
            }
        }
        true
    }

    /**
     * Revokes the OAuth 2.0 token with Google's RFC 7009 revocation endpoint so
     * granted Drive/Profile permissions are terminated server-side upon account deletion.
     */
    suspend fun revokeOAuthToken(accessToken: String): Boolean = withContext(Dispatchers.IO) {
        if (accessToken.isBlank()) return@withContext false
        val body = FormBody.Builder()
            .add("token", accessToken)
            .build()
        val request = Request.Builder()
            .url(OAUTH_REVOKE_URL)
            .post(body)
            .build()
        runCatching {
            client.newCall(request).execute().use { response ->
                response.isSuccessful
            }
        }.getOrDefault(false)
    }

    private fun createNewFile(
        accessToken: String,
        fileName: String,
        jsonPayload: String,
    ): DriveFileMetadata {
        val boundary = "lifeos_drive_boundary_${System.currentTimeMillis()}"
        val metadataJson = json.encodeToString(
            DriveCreateMetadata.serializer(),
            DriveCreateMetadata(
                name = fileName,
                parents = listOf("appDataFolder"),
            ),
        )
        val multipartPayload = buildString {
            append("--").append(boundary).append("\r\n")
            append("Content-Type: application/json; charset=UTF-8\r\n\r\n")
            append(metadataJson).append("\r\n")
            append("--").append(boundary).append("\r\n")
            append("Content-Type: application/json; charset=UTF-8\r\n\r\n")
            append(jsonPayload).append("\r\n")
            append("--").append(boundary).append("--")
        }

        val url = DRIVE_UPLOAD_URL.toHttpUrl().newBuilder()
            .addQueryParameter("uploadType", "multipart")
            .addQueryParameter("fields", "id,name,modifiedTime,size")
            .build()

        val request = Request.Builder()
            .url(url)
            .header("Authorization", "Bearer $accessToken")
            .post(multipartPayload.toRequestBody("multipart/related; boundary=$boundary".toMediaType()))
            .build()

        val body = executeForBody(request, "Drive create backup")
        return json.decodeFromString<DriveFileMetadata>(body)
    }

    private fun updateExistingFile(
        accessToken: String,
        fileId: String,
        jsonPayload: String,
    ): DriveFileMetadata {
        val url = "$DRIVE_UPLOAD_URL/$fileId".toHttpUrl().newBuilder()
            .addQueryParameter("uploadType", "media")
            .addQueryParameter("fields", "id,name,modifiedTime,size")
            .build()

        val request = Request.Builder()
            .url(url)
            .header("Authorization", "Bearer $accessToken")
            .patch(jsonPayload.toRequestBody("application/json; charset=UTF-8".toMediaType()))
            .build()

        val body = executeForBody(request, "Drive update backup")
        return json.decodeFromString<DriveFileMetadata>(body)
    }

    private fun executeForBody(request: Request, label: String): String {
        client.newCall(request).execute().use { response ->
            val rawBody = response.body?.string().orEmpty()
            if (response.code == 401) {
                throw GoogleAuthExpiredException("$label unauthorized (HTTP 401).")
            }
            if (!response.isSuccessful) {
                val detail = extractErrorMessage(rawBody)
                throw IOException(
                    if (detail.isNotBlank()) "$label failed (HTTP ${response.code}): $detail"
                    else "$label failed (HTTP ${response.code})",
                )
            }
            return rawBody
        }
    }

    private fun extractErrorMessage(rawBody: String): String {
        if (rawBody.isBlank()) return ""
        val parsed = runCatching {
            json.decodeFromString<DriveErrorEnvelope>(rawBody).error?.message
        }.getOrNull()
        return parsed?.takeIf { it.isNotBlank() } ?: rawBody.take(240)
    }

    companion object {
        const val BACKUP_FILE_NAME = "lifeos_backup.json"
        private const val LEGACY_BACKUP_FILE_NAME = "pulse_command_backup.json"
        private const val USERINFO_URL = "https://www.googleapis.com/oauth2/v3/userinfo"
        private const val DRIVE_FILES_URL = "https://www.googleapis.com/drive/v3/files"
        private const val DRIVE_UPLOAD_URL = "https://www.googleapis.com/upload/drive/v3/files"
        private const val OAUTH_REVOKE_URL = "https://oauth2.googleapis.com/revoke"

        private fun defaultClient(): OkHttpClient = SecureHttpClientFactory.create(
            connectTimeoutSeconds = 25L,
            readTimeoutSeconds = 45L,
            writeTimeoutSeconds = 45L,
        )
    }
}
