package com.example.financialcontrolapp.data.repository

import android.content.Context
import android.net.Uri
import com.example.financialcontrolapp.data.local.dao.TransactionDao
import com.example.financialcontrolapp.data.local.entity.TransactionEntity
import com.example.financialcontrolapp.data.preferences.UserPreferencesRepository
import com.example.financialcontrolapp.domain.finance.CsvStatementParser
import com.example.financialcontrolapp.domain.finance.ParsedTransactionCandidate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import kotlin.math.abs

class FinanceRepository(
    private val context: Context,
    private val transactionDao: TransactionDao,
    private val preferencesRepository: UserPreferencesRepository,
    private val geminiRepository: GeminiRepository,
) {

    fun observeConfirmedTransactions(): Flow<List<TransactionEntity>> =
        transactionDao.observeConfirmedTransactions()

    fun observePendingTransactions(): Flow<List<TransactionEntity>> =
        transactionDao.observePendingTransactions()

    suspend fun addManualTransaction(
        dateEpochMillis: Long,
        merchant: String,
        category: String,
        amount: Double,
        type: String,
        account: String,
        currency: String,
        isRecurring: Boolean,
        notes: String,
    ) {
        val cleanedAmount = abs(amount)
        val hash = CsvStatementParser.computeDedupeHash(
            dateEpochMillis = dateEpochMillis,
            merchant = merchant,
            amount = cleanedAmount,
            type = type,
            account = account,
        )
        transactionDao.insert(
            TransactionEntity(
                dateEpochMillis = dateEpochMillis,
                merchant = merchant.trim(),
                category = category.trim().ifBlank { "Other" },
                amount = cleanedAmount,
                type = type,
                account = account.trim().ifBlank { "Main Account" },
                currency = currency.trim().uppercase().ifBlank { "MYR" },
                dedupeHash = hash,
                isPending = false,
                isRecurring = isRecurring,
                source = TransactionEntity.SOURCE_MANUAL,
                notes = notes.trim(),
            ),
        )
    }

    suspend fun approvePendingTransaction(id: Long) {
        transactionDao.approvePending(id)
    }

    suspend fun deleteTransaction(id: Long) {
        transactionDao.deleteById(id)
    }

    /**
     * Parses a CSV locally, or sends a PDF/image statement to Gemini for multimodal extraction,
     * and computes deduplication hashes against existing Room records.
     */
    suspend fun parseStatementUri(uri: Uri): Result<List<ParsedTransactionCandidate>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val settings = preferencesRepository.getSettingsOnce()
                val existingHashes = transactionDao.getAllDedupeHashes().toSet()
                val mimeType = context.contentResolver.getType(uri).orEmpty()
                val pathLower = uri.toString().lowercase()

                if (mimeType.contains("csv", ignoreCase = true) ||
                    mimeType.contains("text/plain", ignoreCase = true) ||
                    pathLower.endsWith(".csv")
                ) {
                    val content = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use {
                        it.readText()
                    } ?: error("Unable to read CSV statement.")
                    CsvStatementParser.parseCsv(
                        csvContent = content,
                        defaultCurrency = settings.currency,
                        existingHashes = existingHashes,
                    )
                } else {
                    val resolvedMime = when {
                        mimeType.isNotBlank() -> mimeType
                        pathLower.endsWith(".pdf") -> "application/pdf"
                        else -> "image/jpeg"
                    }
                    val aiResp = geminiRepository.parseStatementMedia(
                        uri = uri,
                        mimeType = resolvedMime,
                        defaultCurrency = settings.currency,
                    ).getOrThrow()

                    val seen = mutableSetOf<String>()
                    aiResp.transactions.mapNotNull { item ->
                        val amt = abs(item.amount)
                        if (amt <= 0.0) return@mapNotNull null
                        val dateMillis = CsvStatementParser.parseDateToMillis(item.date)
                        val type = if (item.type.equals("INCOME", ignoreCase = true)) {
                            TransactionEntity.TYPE_INCOME
                        } else {
                            TransactionEntity.TYPE_EXPENSE
                        }
                        val merchant = item.merchant.trim().ifBlank { "Unknown Merchant" }
                        val account = item.account.trim().ifBlank { aiResp.accountName.ifBlank { "Statement" } }
                        val currency = item.currency.trim().uppercase()
                            .ifBlank { aiResp.currency.ifBlank { settings.currency } }
                        val category = item.category.trim()
                            .ifBlank { CsvStatementParser.inferCategory(merchant, type) }
                        val hash = CsvStatementParser.computeDedupeHash(
                            dateEpochMillis = dateMillis,
                            merchant = merchant,
                            amount = amt,
                            type = type,
                            account = account,
                        )
                        val isDup = hash in existingHashes || !seen.add(hash)
                        ParsedTransactionCandidate(
                            dateEpochMillis = dateMillis,
                            merchant = merchant,
                            category = category,
                            amount = amt,
                            type = type,
                            account = account,
                            currency = currency,
                            dedupeHash = hash,
                            isPossibleDuplicate = isDup,
                            source = TransactionEntity.SOURCE_AI_STATEMENT,
                            notes = item.notes,
                        )
                    }
                }
            }
        }

    suspend fun saveReviewedCandidates(candidates: List<ParsedTransactionCandidate>): Int {
        if (candidates.isEmpty()) return 0
        val entities = candidates.map { c ->
            TransactionEntity(
                dateEpochMillis = c.dateEpochMillis,
                merchant = c.merchant,
                category = c.category,
                amount = abs(c.amount),
                type = c.type,
                account = c.account,
                currency = c.currency,
                dedupeHash = c.dedupeHash,
                isPending = false,
                source = c.source,
                notes = c.notes,
            )
        }
        transactionDao.insertAll(entities)
        return entities.size
    }
}
