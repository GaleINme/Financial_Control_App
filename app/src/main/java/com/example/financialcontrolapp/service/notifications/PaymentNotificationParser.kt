package com.example.financialcontrolapp.service.notifications

import com.example.financialcontrolapp.data.local.entity.TransactionEntity
import com.example.financialcontrolapp.domain.finance.CsvStatementParser
import java.util.Locale

/**
 * Lightweight local parser for incoming banking & e-wallet notifications (e.g., Maybank MAE,
 * Touch 'n Go eWallet, CIMB OCTO, GrabPay, DuitNow, Google Wallet).
 */
object PaymentNotificationParser {

    private val amountRegex = Regex(
        """(?i)(RM|MYR|USD|SGD|\$)\s*([0-9]{1,3}(?:,[0-9]{3})*(?:\.[0-9]{1,2})?|[0-9]+(?:\.[0-9]{1,2})?)""",
    )

    private val merchantPatterns = listOf(
        Regex("""(?i)(?:at|to|from|merchant[:\s])\s+([A-Za-z0-9 &'.\-/]{2,45}?)(?:\s+(?:on|via|using|ref|for|with|was|has|is)|[.,!]|$)"""),
        Regex("""(?i)(?:paid|spent|transfer(?:red)?)\s+(?:RM|MYR|USD|SGD|\$)?\s*[0-9.,]+\s+(?:to|at)\s+([A-Za-z0-9 &'.\-/]{2,45})"""),
    )

    private val incomeKeywords = listOf(
        "received",
        "credited",
        "incoming",
        "refund",
        "cashback",
        "salary",
        "deposit",
        "top up received",
        "duitnow received",
    )

    private val expenseKeywords = listOf(
        "paid",
        "spent",
        "payment",
        "debited",
        "purchase",
        "charged",
        "transfer to",
        "transferred",
        "deducted",
        "transaction",
        "qr pay",
        "duitnow qr",
    )

    private val ignoreKeywords = listOf(
        "otp",
        "tac",
        "verification code",
        "one-time",
        "promo",
        "voucher",
        "win ",
        "lucky draw",
        "login alert",
        "new device",
    )

    fun parsePaymentNotification(
        packageName: String,
        title: String,
        body: String,
        timestamp: Long,
        defaultCurrency: String,
    ): TransactionEntity? {
        val combined = "$title $body".trim()
        if (combined.isBlank()) return null

        val lower = combined.lowercase(Locale.US)
        if (ignoreKeywords.any { lower.contains(it) }) return null

        val match = amountRegex.find(combined) ?: return null
        val rawCurrency = match.groupValues[1].uppercase(Locale.US)
        val currency = when (rawCurrency) {
            "RM", "MYR" -> "MYR"
            "$" -> defaultCurrency
            else -> rawCurrency
        }
        val amount = match.groupValues[2].replace(",", "").toDoubleOrNull() ?: return null
        if (amount <= 0.0) return null

        val isIncome = incomeKeywords.any { lower.contains(it) } &&
            !lower.contains("payment to") &&
            !lower.contains("paid to")
        val isExpense = expenseKeywords.any { lower.contains(it) }
        if (!isIncome && !isExpense) return null

        val type = if (isIncome) TransactionEntity.TYPE_INCOME else TransactionEntity.TYPE_EXPENSE
        val merchant = extractMerchant(combined, title)
        val account = friendlyAccountName(packageName)
        val category = CsvStatementParser.inferCategory(merchant, type)
        val dedupeHash = CsvStatementParser.computeDedupeHash(
            dateEpochMillis = timestamp,
            merchant = merchant,
            amount = amount,
            type = type,
            account = account,
        )

        return TransactionEntity(
            dateEpochMillis = timestamp,
            merchant = merchant,
            category = category,
            amount = amount,
            type = type,
            account = account,
            currency = currency,
            dedupeHash = dedupeHash,
            isPending = true,
            source = TransactionEntity.SOURCE_NOTIFICATION,
            notes = body.take(180),
        )
    }

    private fun extractMerchant(combined: String, title: String): String {
        for (pattern in merchantPatterns) {
            val found = pattern.find(combined)?.groupValues?.getOrNull(1)?.trim()
            if (!found.isNullOrBlank() && found.length >= 2) {
                return found.trimEnd('.', ',', '-', ':')
            }
        }
        return title.takeIf { it.isNotBlank() && it.length <= 45 } ?: "Captured Payment"
    }

    fun friendlyAccountName(packageName: String): String {
        return when (packageName) {
            "com.maybank2u.life" -> "Maybank MAE"
            "my.com.tngdigital.ewallet" -> "Touch 'n Go eWallet"
            "com.cimbmalaysia.octo" -> "CIMB OCTO"
            "com.grabtaxi.passenger" -> "GrabPay"
            "com.pbebank.engage" -> "PB engage"
            "com.rhbgroup.rhbmobilebanking" -> "RHB Mobile"
            "com.hongleong.hlbconnect" -> "HLB Connect"
            "com.gx.bank" -> "GXBank"
            "com.boost.my" -> "Boost"
            "com.google.android.apps.walletnfcrel" -> "Google Wallet"
            else -> packageName.substringAfterLast('.').replaceFirstChar { it.uppercase() }
        }
    }
}
