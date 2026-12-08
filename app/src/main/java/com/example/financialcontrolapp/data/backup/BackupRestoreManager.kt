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

    suspend fun exportFullJsonBackup(targetUri: Uri): Result<BackupSummary> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = FullBackupPayload(
                settings = preferencesRepository.getSettingsOnce(),
                transactions = database.transactionDao().getAllTransactionsOnce(),
                meals = database.mealDao().getAllMealsOnce(),
                healthSnapshots = database.healthSnapshotDao().getAllSnapshotsOnce(),
                notifications = database.notificationDao().getAllNotificationsOnce(),
                senderPreferences = database.notificationDao().getAllSenderPreferencesOnce(),
                aiInsights = database.aiInsightDao().getAllInsightsOnce(),
            )
            val serialized = json.encodeToString(payload)
            context.contentResolver.openOutputStream(targetUri)?.use { stream ->
                stream.write(serialized.toByteArray(Charsets.UTF_8))
                stream.flush()
            } ?: error("Unable to open destination file for JSON export.")

            BackupSummary(
                transactionsCount = payload.transactions.size,
                mealsCount = payload.meals.size,
                healthDaysCount = payload.healthSnapshots.size,
                notificationsCount = payload.notifications.size,
            )
        }
    }

    suspend fun importFullJsonBackup(sourceUri: Uri): Result<BackupSummary> = withContext(Dispatchers.IO) {
        runCatching {
            val content = context.contentResolver.openInputStream(sourceUri)?.bufferedReader()?.use {
                it.readText()
            } ?: error("Unable to read selected JSON backup file.")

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
