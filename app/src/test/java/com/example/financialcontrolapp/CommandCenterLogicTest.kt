package com.example.financialcontrolapp

import com.example.financialcontrolapp.data.local.entity.TransactionEntity
import com.example.financialcontrolapp.domain.finance.CsvStatementParser
import com.example.financialcontrolapp.domain.finance.FinancialAnalyticsEngine
import com.example.financialcontrolapp.service.notifications.PaymentNotificationParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class CommandCenterLogicTest {

    @Test
    fun csvStatementParser_parsesTransactionsAndFlagsDuplicates() {
        val csv = """
            Date,Merchant,Amount,Type,Account,Currency
            2026-12-01,Monthly Salary,8500.00,INCOME,Maybank,MYR
            2026-12-02,Zus Coffee,-14.90,EXPENSE,TNG eWallet,MYR
            2026-12-02,Zus Coffee,-14.90,EXPENSE,TNG eWallet,MYR
        """.trimIndent()

        val parsed = CsvStatementParser.parseCsv(csv, defaultCurrency = "MYR")
        assertEquals(3, parsed.size)
        assertEquals(TransactionEntity.TYPE_INCOME, parsed[0].type)
        assertEquals(8500.0, parsed[0].amount, 0.001)
        assertFalse(parsed[1].isPossibleDuplicate)
        assertTrue(parsed[2].isPossibleDuplicate)
        assertEquals("Food & Dining", parsed[1].category)
    }

    @Test
    fun financialAnalyticsEngine_computesPowerAndCreditEstimateInRange() {
        val zone = ZoneId.systemDefault()
        val nowMillis = LocalDate.now(zone).atStartOfDay(zone).toInstant().toEpochMilli()
        val lastMonthMillis = LocalDate.now(zone).minusMonths(1).atStartOfDay(zone).toInstant().toEpochMilli()

        val txs = listOf(
            TransactionEntity(
                dateEpochMillis = nowMillis,
                merchant = "Tech Corp Payroll",
                category = "Salary",
                amount = 10000.0,
                type = TransactionEntity.TYPE_INCOME,
                account = "Maybank",
                currency = "MYR",
                dedupeHash = "h1",
            ),
            TransactionEntity(
                dateEpochMillis = nowMillis,
                merchant = "Netflix",
                category = "Subscriptions",
                amount = 55.0,
                type = TransactionEntity.TYPE_EXPENSE,
                account = "Visa",
                currency = "MYR",
                dedupeHash = "h2",
            ),
            TransactionEntity(
                dateEpochMillis = lastMonthMillis,
                merchant = "Netflix",
                category = "Subscriptions",
                amount = 55.0,
                type = TransactionEntity.TYPE_EXPENSE,
                account = "Visa",
                currency = "MYR",
                dedupeHash = "h3",
            ),
            TransactionEntity(
                dateEpochMillis = nowMillis,
                merchant = "Jaya Grocer",
                category = "Groceries",
                amount = 420.0,
                type = TransactionEntity.TYPE_EXPENSE,
                account = "Maybank",
                currency = "MYR",
                dedupeHash = "h4",
            ),
        )

        val snapshot = FinancialAnalyticsEngine.analyze(
            transactions = txs,
            liquidCashReserve = 25000.0,
            currency = "MYR",
        )

        assertEquals(10000.0, snapshot.monthlyIncome, 0.01)
        assertEquals(475.0, snapshot.monthlyExpense, 0.01)
        assertEquals(9525.0, snapshot.monthlyNetCashflow, 0.01)
        assertTrue(snapshot.financialPowerScore in 70..100)
        assertTrue(snapshot.estimatedCreditHealthScore in 300..850)
        assertEquals(1, snapshot.recurringCommitments.size)
        assertEquals("Netflix", snapshot.recurringCommitments.first().merchant)
    }

    @Test
    fun paymentNotificationParser_extractsPaymentAndIgnoresOtp() {
        val paid = PaymentNotificationParser.parsePaymentNotification(
            packageName = "com.maybank2u.life",
            title = "MAE Payment Successful",
            body = "You paid RM 24.50 to Village Park Nasi Lemak via DuitNow QR.",
            timestamp = 1765200000000L,
            defaultCurrency = "MYR",
        )
        assertNotNull(paid)
        assertEquals(24.50, paid!!.amount, 0.001)
        assertEquals(TransactionEntity.TYPE_EXPENSE, paid.type)
        assertEquals("Maybank MAE", paid.account)
        assertTrue(paid.isPending)

        val otp = PaymentNotificationParser.parsePaymentNotification(
            packageName = "com.maybank2u.life",
            title = "TAC Code",
            body = "Your OTP verification code for RM 100.00 is 482910.",
            timestamp = 1765200000000L,
            defaultCurrency = "MYR",
        )
        assertNull(otp)
    }
}
