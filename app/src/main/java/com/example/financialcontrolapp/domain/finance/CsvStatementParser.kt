package com.example.financialcontrolapp.domain.finance

import com.example.financialcontrolapp.data.local.entity.TransactionEntity
import java.security.MessageDigest
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

data class ParsedTransactionCandidate(
    val dateEpochMillis: Long,
    val merchant: String,
    val category: String,
    val amount: Double,
    val type: String,
    val account: String,
    val currency: String,
    val dedupeHash: String,
    val isPossibleDuplicate: Boolean = false,
    val source: String = TransactionEntity.SOURCE_CSV,
    val notes: String = "",
)

/**
 * Local CSV parser + SHA-256 deduplication helper for bank, credit card, and e-wallet statements.
 */
object CsvStatementParser {

    private val dateFormats = listOf(
        DateTimeFormatter.ISO_LOCAL_DATE,
        DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale.US),
        DateTimeFormatter.ofPattern("d/M/yyyy", Locale.US),
        DateTimeFormatter.ofPattern("MM/dd/yyyy", Locale.US),
        DateTimeFormatter.ofPattern("dd-MM-yyyy", Locale.US),
        DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH),
        DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH),
        DateTimeFormatter.ofPattern("yyyy/MM/dd", Locale.US),
    )

    fun computeDedupeHash(
        dateEpochMillis: Long,
        merchant: String,
        amount: Double,
        type: String,
        account: String,
    ): String {
        val localDay = java.time.Instant.ofEpochMilli(dateEpochMillis)
            .atZone(ZoneId.systemDefault())
            .toLocalDate()
            .toString()
        val normalizedMerchant = merchant.trim().lowercase(Locale.US)
            .replace(Regex("\\s+"), " ")
        val normalizedAmount = String.format(Locale.US, "%.2f", abs(amount))
        val normalizedAccount = account.trim().lowercase(Locale.US)
        val raw = "$localDay|$normalizedMerchant|$normalizedAmount|${type.uppercase(Locale.US)}|$normalizedAccount"
        val digest = MessageDigest.getInstance("SHA-256").digest(raw.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun parseCsv(
        csvContent: String,
        defaultCurrency: String = "MYR",
        defaultAccount: String = "Imported CSV",
        existingHashes: Set<String> = emptySet(),
    ): List<ParsedTransactionCandidate> {
        val lines = csvContent.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toList()
        if (lines.size < 2) return emptyList()

        val header = splitCsvLine(lines.first()).map { it.lowercase(Locale.US).trim() }
        val dateIdx = header.indexOfFirst { it.contains("date") || it.contains("time") }.takeIf { it >= 0 } ?: 0
        val merchantIdx = header.indexOfFirst {
            it.contains("merchant") || it.contains("description") || it.contains("detail") || it.contains("payee") || it.contains("name")
        }.takeIf { it >= 0 } ?: 1
        val categoryIdx = header.indexOfFirst { it.contains("category") }
        val amountIdx = header.indexOfFirst { it.contains("amount") || it.contains("value") }
        val debitIdx = header.indexOfFirst { it.contains("debit") || it.contains("withdrawal") || it.contains("out") }
        val creditIdx = header.indexOfFirst { it.contains("credit") || it.contains("deposit") || it.contains("in") }
        val typeIdx = header.indexOfFirst { it.contains("type") }
        val accountIdx = header.indexOfFirst { it.contains("account") || it.contains("card") || it.contains("wallet") }
        val currencyIdx = header.indexOfFirst { it.contains("currency") || it.contains("ccy") }

        val seenInBatch = mutableSetOf<String>()
        val results = mutableListOf<ParsedTransactionCandidate>()

        for (line in lines.drop(1)) {
            val cols = splitCsvLine(line)
            if (cols.size <= maxOf(dateIdx, merchantIdx)) continue

            val rawDate = cols.getOrNull(dateIdx).orEmpty()
            val merchant = cols.getOrNull(merchantIdx).orEmpty().ifBlank { "Unknown Merchant" }
            val dateMillis = parseDateToMillis(rawDate)

            val parsedAmountAndType: Pair<Double, String>? = when {
                amountIdx >= 0 -> {
                    val raw = parseMoney(cols.getOrNull(amountIdx))
                    if (raw == null || raw == 0.0) {
                        null
                    } else {
                        val explicitType = cols.getOrNull(typeIdx)?.uppercase(Locale.US).orEmpty()
                        val type = when {
                            explicitType.contains("INCOME") || explicitType.contains("CREDIT") || explicitType == "CR" ->
                                TransactionEntity.TYPE_INCOME
                            explicitType.contains("EXPENSE") || explicitType.contains("DEBIT") || explicitType == "DR" ->
                                TransactionEntity.TYPE_EXPENSE
                            raw > 0.0 && explicitType.isEmpty() -> TransactionEntity.TYPE_INCOME
                            else -> TransactionEntity.TYPE_EXPENSE
                        }
                        abs(raw) to type
                    }
                }
                debitIdx >= 0 || creditIdx >= 0 -> {
                    val debit = parseMoney(cols.getOrNull(debitIdx))?.let { abs(it) } ?: 0.0
                    val credit = parseMoney(cols.getOrNull(creditIdx))?.let { abs(it) } ?: 0.0
                    when {
                        debit > 0.0 -> debit to TransactionEntity.TYPE_EXPENSE
                        credit > 0.0 -> credit to TransactionEntity.TYPE_INCOME
                        else -> null
                    }
                }
                else -> {
                    val fallbackCol = cols.getOrNull(2)
                    val raw = parseMoney(fallbackCol)
                    if (raw == null || raw == 0.0) null
                    else abs(raw) to if (raw >= 0) TransactionEntity.TYPE_INCOME else TransactionEntity.TYPE_EXPENSE
                }
            }

            if (parsedAmountAndType == null) continue
            val (amount, type) = parsedAmountAndType
            val account = cols.getOrNull(accountIdx)?.takeIf { it.isNotBlank() } ?: defaultAccount
            val currency = cols.getOrNull(currencyIdx)?.takeIf { it.isNotBlank() }?.uppercase(Locale.US)
                ?: defaultCurrency
            val category = cols.getOrNull(categoryIdx)?.takeIf { it.isNotBlank() }
                ?: inferCategory(merchant, type)

            val hash = computeDedupeHash(dateMillis, merchant, amount, type, account)
            val isDuplicate = hash in existingHashes || !seenInBatch.add(hash)

            results += ParsedTransactionCandidate(
                dateEpochMillis = dateMillis,
                merchant = merchant,
                category = category,
                amount = amount,
                type = type,
                account = account,
                currency = currency,
                dedupeHash = hash,
                isPossibleDuplicate = isDuplicate,
                source = TransactionEntity.SOURCE_CSV,
            )
        }
        return results
    }

    fun exportTransactionsToCsv(transactions: List<TransactionEntity>): String {
        val sb = StringBuilder()
        sb.appendLine("date,merchant,category,amount,type,account,currency,notes")
        val zone = ZoneId.systemDefault()
        for (tx in transactions) {
            val dateStr = java.time.Instant.ofEpochMilli(tx.dateEpochMillis)
                .atZone(zone)
                .toLocalDate()
                .toString()
            sb.appendLine(
                listOf(
                    dateStr,
                    escapeCsv(tx.merchant),
                    escapeCsv(tx.category),
                    String.format(Locale.US, "%.2f", tx.amount),
                    tx.type,
                    escapeCsv(tx.account),
                    tx.currency,
                    escapeCsv(tx.notes),
                ).joinToString(","),
            )
        }
        return sb.toString()
    }

    fun parseDateToMillis(raw: String): Long {
        val cleaned = raw.trim().replace("\"", "")
        val zone = ZoneId.systemDefault()
        for (fmt in dateFormats) {
            try {
                val date = LocalDate.parse(cleaned.take(11).trim(), fmt)
                return date.atStartOfDay(zone).toInstant().toEpochMilli()
            } catch (_: Exception) {
                // try next format
            }
        }
        return LocalDate.now(zone).atStartOfDay(zone).toInstant().toEpochMilli()
    }

    fun inferCategory(merchant: String, type: String): String {
        if (type == TransactionEntity.TYPE_INCOME) {
            val lower = merchant.lowercase(Locale.US)
            return when {
                lower.contains("salary") || lower.contains("payroll") -> "Salary"
                lower.contains("dividend") || lower.contains("interest") -> "Investments"
                else -> "Freelance & Business"
            }
        }
        val m = merchant.lowercase(Locale.US)
        return when {
            listOf("grabfood", "foodpanda", "cafe", "coffee", "starbucks", "restaurant", "kopitiam", "mamak", "mcd", "kfc", "zus")
                .any { m.contains(it) } -> "Food & Dining"
            listOf("jaya grocer", "village grocer", "lotus", "aeon", "mydin", "99 speedmart", "mart", "grocer")
                .any { m.contains(it) } -> "Groceries"
            listOf("grab", "petronas", "shell", "tng", "toll", "rapidkl", "mrt", "parking", "fuel")
                .any { m.contains(it) } -> "Transport"
            listOf("tnb", "tenaga", "unifi", "maxis", "celcom", "digi", "time", "water", "indah water", "electric")
                .any { m.contains(it) } -> "Utilities"
            listOf("netflix", "spotify", "youtube", "icloud", "google one", "chatgpt", "subscription", "adobe")
                .any { m.contains(it) } -> "Subscriptions"
            listOf("rent", "mortgage", "condo", "maintenance", "housing")
                .any { m.contains(it) } -> "Housing"
            listOf("pharmacy", "clinic", "hospital", "watsons", "guardian", "gym", "fitness")
                .any { m.contains(it) } -> "Health & Fitness"
            listOf("shopee", "lazada", "uniqlo", "amazon", "apple", "mall", "ikea")
                .any { m.contains(it) } -> "Shopping"
            else -> "Other"
        }
    }

    private fun parseMoney(raw: String?): Double? {
        if (raw.isNullOrBlank()) return null
        val cleaned = raw
            .replace("RM", "", ignoreCase = true)
            .replace("MYR", "", ignoreCase = true)
            .replace("USD", "", ignoreCase = true)
            .replace("$", "")
            .replace(",", "")
            .replace("(", "-")
            .replace(")", "")
            .trim()
        return cleaned.toDoubleOrNull()
    }

    private fun splitCsvLine(line: String): List<String> {
        val result = mutableListOf<String>()
        val current = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val ch = line[i]
            when {
                ch == '"' -> {
                    if (inQuotes && i + 1 < line.length && line[i + 1] == '"') {
                        current.append('"')
                        i++
                    } else {
                        inQuotes = !inQuotes
                    }
                }
                ch == ',' && !inQuotes -> {
                    result.add(current.toString().trim())
                    current.clear()
                }
                else -> current.append(ch)
            }
            i++
        }
        result.add(current.toString().trim())
        return result
    }

    private fun escapeCsv(value: String): String {
        return if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
            "\"${value.replace("\"", "\"\"")}\""
        } else {
            value
        }
    }
}
