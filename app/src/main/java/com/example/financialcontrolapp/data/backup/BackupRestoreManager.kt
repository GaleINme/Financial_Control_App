package com.example.financialcontrolapp.data.backup

import android.content.Context
import android.net.Uri
import com.example.financialcontrolapp.data.local.AppDatabase
import com.example.financialcontrolapp.data.local.entity.AiInsightEntity
import com.example.financialcontrolapp.data.local.entity.CachedNotificationEntity
import com.example.financialcontrolapp.data.local.entity.HealthSnapshotEntity
import com.example.financialcontrolapp.data.local.entity.MealEntity
import com.example.financialcontrolapp.data.local.entity.SenderPreferenceEntity
import com.example.financialcontrolapp.data.local.entity.TransactionEntity
import com.example.financialcontrolapp.data.preferences.UserPreferencesRepository
import com.example.financialcontrolapp.data.preferences.UserSettings
import com.example.financialcontrolapp.domain.finance.CsvStatementParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

@Serializable
data class FullBackupPayload(
    val version: Int = 1,
    val exportedAt: Long = System.currentTimeMillis(),
    val settings: UserSettings,
    val transactions: List<TransactionEntity>,
    val meals: List<MealEntity>,
    val healthSnapshots: List<HealthSnapshotEntity>,
    val notifications: List<CachedNotificationEntity>,
    val senderPreferences: List<SenderPreferenceEntity>,
    val aiInsights: List<AiInsightEntity>,
)

data class BackupSummary(
    val transactionsCount: Int,
    val mealsCount: Int,
    val healthDaysCount: Int,
    val notificationsCount: Int,
)

class BackupRestoreManager(
    private val context: Context,
    private val database: AppDatabase,
    private val preferencesRepository: UserPreferencesRepository,
) {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    /**
     * Serializes local data for backup.
     * For cloud sync (Google Drive), [includeNotifications] defaults to false so third-party
     * messaging notification previews stay strictly on-device as stated in the Privacy Policy.
     */
    suspend fun serializeBackupJson(
        includeNotifications: Boolean = false,
    ): Pair<String, BackupSummary> = withContext(Dispatchers.IO) {
        val notifications = if (includeNotifications) {
            database.notificationDao().getAllNotificationsOnce()
        } else {
            emptyList()
        }
        val payload = FullBackupPayload(
            settings = preferencesRepository.getSettingsOnce(),
            transactions = database.transactionDao().getAllTransactionsOnce(),
            meals = database.mealDao().getAllMealsOnce(),
            healthSnapshots = database.healthSnapshotDao().getAllSnapshotsOnce(),
            notifications = notifications,
            senderPreferences = database.notificationDao().getAllSenderPreferencesOnce(),
            aiInsights = database.aiInsightDao().getAllInsightsOnce(),
        )
        val serialized = json.encodeToString(payload)
        val summary = BackupSummary(
            transactionsCount = payload.transactions.size,
            mealsCount = payload.meals.size,
            healthDaysCount = payload.healthSnapshots.size,
            notificationsCount = payload.notifications.size,
        )
        serialized to summary
    }

    suspend fun restoreFromBackupJson(content: String): BackupSummary = withContext(Dispatchers.IO) {
        val payload = json.decodeFromString<FullBackupPayload>(content)
        preferencesRepository.restoreSettings(payload.settings)
        database.transactionDao().replaceAll(payload.transactions)
        database.mealDao().replaceAll(payload.meals)
        database.healthSnapshotDao().replaceAll(payload.healthSnapshots)
        database.notificationDao().replaceAllNotifications(
            notifications = payload.notifications,
            preferences = payload.senderPreferences,
        )
        database.aiInsightDao().replaceAll(payload.aiInsights)

        BackupSummary(
            transactionsCount = payload.transactions.size,
            mealsCount = payload.meals.size,
            healthDaysCount = payload.healthSnapshots.size,
            notificationsCount = payload.notifications.size,
        )
    }

    suspend fun hasAnyLocalData(): Boolean = withContext(Dispatchers.IO) {
        database.transactionDao().getAllTransactionsOnce().isNotEmpty() ||
            database.mealDao().getAllMealsOnce().isNotEmpty() ||
            database.healthSnapshotDao().getAllSnapshotsOnce().isNotEmpty() ||
            database.notificationDao().getAllNotificationsOnce().isNotEmpty() ||
            database.aiInsightDao().getAllInsightsOnce().isNotEmpty()
    }

    suspend fun clearAllLocalData(): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            database.transactionDao().replaceAll(emptyList())
            database.mealDao().replaceAll(emptyList())
            database.healthSnapshotDao().replaceAll(emptyList())
            database.notificationDao().replaceAllNotifications(
                notifications = emptyList(),
                preferences = emptyList(),
            )
            database.aiInsightDao().replaceAll(emptyList())
            // Permanently remove all captured meal photos, camera caches, and temp backups on disk
            File(context.filesDir, "meals").deleteRecursively()
            File(context.filesDir, "backups").deleteRecursively()
            File(context.cacheDir, "camera").deleteRecursively()
            Unit
        }
    }

    suspend fun exportFullJsonBackup(targetUri: Uri): Result<BackupSummary> = withContext(Dispatchers.IO) {
        runCatching {
            val (serialized, summary) = serializeBackupJson()
            context.contentResolver.openOutputStream(targetUri)?.use { stream ->
                stream.write(serialized.toByteArray(Charsets.UTF_8))
                stream.flush()
            } ?: error("Unable to open destination file for JSON export.")
            summary
        }
    }

    suspend fun importFullJsonBackup(sourceUri: Uri): Result<BackupSummary> = withContext(Dispatchers.IO) {
        runCatching {
            val content = context.contentResolver.openInputStream(sourceUri)?.bufferedReader()?.use {
                it.readText()
            } ?: error("Unable to read selected JSON backup file.")
            restoreFromBackupJson(content)
        }
    }

    suspend fun exportTransactionsCsv(targetUri: Uri): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val transactions = database.transactionDao().getAllTransactionsOnce()
            val csv = CsvStatementParser.exportTransactionsToCsv(transactions)
            context.contentResolver.openOutputStream(targetUri)?.use { stream ->
                stream.write(csv.toByteArray(Charsets.UTF_8))
                stream.flush()
            } ?: error("Unable to open destination file for CSV export.")
            transactions.size
        }
    }

    suspend fun importTransactionsCsv(sourceUri: Uri): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val content = context.contentResolver.openInputStream(sourceUri)?.bufferedReader()?.use {
                it.readText()
            } ?: error("Unable to read selected CSV file.")
            val settings = preferencesRepository.getSettingsOnce()
            val existingHashes = database.transactionDao().getAllDedupeHashes().toSet()
            val candidates = CsvStatementParser.parseCsv(
                csvContent = content,
                defaultCurrency = settings.currency,
                existingHashes = existingHashes,
            )
            val newEntities = candidates
                .filterNot { it.isPossibleDuplicate }
                .map { c ->
                    TransactionEntity(
                        dateEpochMillis = c.dateEpochMillis,
                        merchant = c.merchant,
                        category = c.category,
                        amount = c.amount,
                        type = c.type,
                        account = c.account,
                        currency = c.currency,
                        dedupeHash = c.dedupeHash,
                        isPending = false,
                        source = TransactionEntity.SOURCE_CSV,
                        notes = c.notes,
                    )
                }
            if (newEntities.isNotEmpty()) {
                database.transactionDao().insertAll(newEntities)
            }
            newEntities.size
        }
    }
}
