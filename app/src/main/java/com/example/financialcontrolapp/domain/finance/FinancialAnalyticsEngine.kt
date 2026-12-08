package com.example.financialcontrolapp.domain.finance

import com.example.financialcontrolapp.data.local.entity.TransactionEntity
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

data class CategoryBreakdownItem(
    val category: String,
    val totalAmount: Double,
    val percentage: Float,
    val count: Int,
)

data class RecurringCommitment(
    val merchant: String,
    val category: String,
    val estimatedMonthlyAmount: Double,
    val occurrences: Int,
    val currency: String,
)

data class MonthlyCashflowPoint(
    val yearMonth: YearMonth,
    val income: Double,
    val expense: Double,
) {
    val net: Double get() = income - expense
}

data class FinancialAnalyticsSnapshot(
    val currency: String,
    val monthlyIncome: Double,
    val monthlyExpense: Double,
    val monthlyNetCashflow: Double,
    val savingsRatePercent: Double,
    val recurringMonthlyTotal: Double,
    val recurringExpenseRatioPercent: Double,
    val liquidRunwayMonths: Double,
    val financialPowerScore: Int, // 0..100
    val financialPowerTier: String,
    val estimatedCreditHealthScore: Int, // 300..850 internal estimate
    val creditHealthBand: String,
    val categoryBreakdown: List<CategoryBreakdownItem>,
    val recurringCommitments: List<RecurringCommitment>,
    val monthlyTrend: List<MonthlyCashflowPoint>,
)

object FinancialAnalyticsEngine {

    fun analyze(
        transactions: List<TransactionEntity>,
        liquidCashReserve: Double,
        currency: String,
    ): FinancialAnalyticsSnapshot {
        val zone = ZoneId.systemDefault()
        val currentMonth = YearMonth.now(zone)
        val confirmed = transactions.filterNot { it.isPending }

        val byMonth = confirmed.groupBy { tx ->
            YearMonth.from(Instant.ofEpochMilli(tx.dateEpochMillis).atZone(zone))
        }

        val currentMonthTxs = byMonth[currentMonth].orEmpty()
        val monthlyIncome = currentMonthTxs
            .filter { it.type == TransactionEntity.TYPE_INCOME }
            .sumOf { it.amount }
        val monthlyExpense = currentMonthTxs
            .filter { it.type == TransactionEntity.TYPE_EXPENSE }
            .sumOf { it.amount }
        val monthlyNet = monthlyIncome - monthlyExpense

        // Savings rate (clamped for stability)
        val savingsRate = if (monthlyIncome > 0.0) {
            ((monthlyIncome - monthlyExpense) / monthlyIncome * 100.0).coerceIn(-100.0, 100.0)
        } else {
            0.0
        }

        // Category breakdown (current month expenses; fall back to all-time if current month is empty)
        val expenseBasis = currentMonthTxs.filter { it.type == TransactionEntity.TYPE_EXPENSE }
            .ifEmpty { confirmed.filter { it.type == TransactionEntity.TYPE_EXPENSE } }
        val totalCategoryExpense = expenseBasis.sumOf { it.amount }.coerceAtLeast(0.01)
        val categoryBreakdown = expenseBasis
            .groupBy { it.category }
            .map { (cat, list) ->
                val sum = list.sumOf { it.amount }
                CategoryBreakdownItem(
                    category = cat,
                    totalAmount = sum,
                    percentage = (sum / totalCategoryExpense).toFloat().coerceIn(0f, 1f),
                    count = list.size,
                )
            }
            .sortedByDescending { it.totalAmount }

        // Recurring commitment detection:
        // Explicitly flagged OR same normalized merchant appearing in >= 2 distinct months with similar amounts
        val recurringCommitments = detectRecurringCommitments(confirmed, currency, zone)
        val recurringMonthlyTotal = recurringCommitments.sumOf { it.estimatedMonthlyAmount }

        val avgMonthlyExpense = computeAverageMonthlyExpense(byMonth, monthlyExpense)
        val recurringRatio = if (avgMonthlyExpense > 0.0) {
            (recurringMonthlyTotal / avgMonthlyExpense * 100.0).coerceIn(0.0, 100.0)
        } else {
            0.0
        }
        val runwayMonths = if (avgMonthlyExpense > 0.0) {
            (liquidCashReserve / avgMonthlyExpense).coerceIn(0.0, 36.0)
        } else if (liquidCashReserve > 0.0) {
            12.0
        } else {
            0.0
        }

        // --- Financial Power Index (0..100) ---
        // Weighted composite:
        // 30% Net monthly surplus / cashflow health
        // 25% Savings rate (target 25%+)
        // 25% Liquid buffer runway (target 6+ months)
        // 20% Low recurring commitment load (<= 40% ideal)
        val surplusComponent = when {
            monthlyIncome <= 0.0 && monthlyExpense <= 0.0 -> 50.0
            monthlyNet >= 0.0 -> (55.0 + (monthlyNet / monthlyIncome.coerceAtLeast(1.0) * 90.0)).coerceAtMost(100.0)
            else -> (45.0 - (abs(monthlyNet) / monthlyExpense.coerceAtLeast(1.0) * 45.0)).coerceAtLeast(0.0)
        }
        val savingsComponent = ((savingsRate + 10.0) / 40.0 * 100.0).coerceIn(0.0, 100.0)
        val runwayComponent = (runwayMonths / 6.0 * 100.0).coerceIn(0.0, 100.0)
        val recurringComponent = (100.0 - (recurringRatio - 20.0).coerceAtLeast(0.0) * 1.4).coerceIn(0.0, 100.0)

        val financialPower = (
            surplusComponent * 0.30 +
                savingsComponent * 0.25 +
                runwayComponent * 0.25 +
                recurringComponent * 0.20
            ).roundToInt().coerceIn(0, 100)

        val powerTier = when {
            financialPower >= 80 -> "Fortress"
            financialPower >= 65 -> "Strong"
            financialPower >= 45 -> "Balanced"
            financialPower >= 25 -> "Watchful"
            else -> "Fragile"
        }

        // --- Estimated Credit Health Score (300..850 Internal Proxy) ---
        // Derived from:
        // 1) Cashflow stability across recent months
        // 2) Spending-to-income ratio
        // 3) Consistent recurring/bill payment cadence & buffer coverage
        val recentMonths = (5 downTo 0).map { offset ->
            val ym = currentMonth.minusMonths(offset.toLong())
            val txs = byMonth[ym].orEmpty()
            MonthlyCashflowPoint(
                yearMonth = ym,
                income = txs.filter { it.type == TransactionEntity.TYPE_INCOME }.sumOf { it.amount },
                expense = txs.filter { it.type == TransactionEntity.TYPE_EXPENSE }.sumOf { it.amount },
            )
        }
        val activeMonths = recentMonths.filter { it.income > 0.0 || it.expense > 0.0 }
        val positiveMonthsRatio = if (activeMonths.isEmpty()) {
            0.5
        } else {
            activeMonths.count { it.net >= 0.0 }.toDouble() / activeMonths.size
        }
        val spendToIncomeRatio = if (monthlyIncome > 0.0) {
            (monthlyExpense / monthlyIncome).coerceIn(0.0, 2.0)
        } else {
            0.85
        }
        val spendScore = ((1.2 - spendToIncomeRatio) / 0.8).coerceIn(0.0, 1.0)
        val paymentConsistencyScore = if (confirmed.isEmpty()) {
            0.55
        } else {
            val hasRegularBillTracking = (recurringCommitments.size.coerceAtMost(5) / 5.0) * 0.5 +
                (runwayMonths.coerceAtMost(6.0) / 6.0) * 0.5
            hasRegularBillTracking.coerceIn(0.2, 1.0)
        }

        val compositeCreditRatio = (
            positiveMonthsRatio * 0.40 +
                spendScore * 0.35 +
                paymentConsistencyScore * 0.25
            ).coerceIn(0.0, 1.0)

        val creditScore = (300 + compositeCreditRatio * 550).roundToInt().coerceIn(300, 850)
        val creditBand = when {
            creditScore >= 750 -> "Excellent (Est.)"
            creditScore >= 700 -> "Good (Est.)"
            creditScore >= 640 -> "Fair (Est.)"
            else -> "Needs Attention (Est.)"
        }

        return FinancialAnalyticsSnapshot(
            currency = currency,
            monthlyIncome = monthlyIncome,
            monthlyExpense = monthlyExpense,
            monthlyNetCashflow = monthlyNet,
            savingsRatePercent = savingsRate,
            recurringMonthlyTotal = recurringMonthlyTotal,
            recurringExpenseRatioPercent = recurringRatio,
            liquidRunwayMonths = runwayMonths,
            financialPowerScore = financialPower,
            financialPowerTier = powerTier,
            estimatedCreditHealthScore = creditScore,
            creditHealthBand = creditBand,
            categoryBreakdown = categoryBreakdown,
            recurringCommitments = recurringCommitments,
            monthlyTrend = recentMonths,
        )
    }

    private fun computeAverageMonthlyExpense(
        byMonth: Map<YearMonth, List<TransactionEntity>>,
        fallbackMonthlyExpense: Double,
    ): Double {
        val expenseMonths = byMonth.values
            .map { txs -> txs.filter { it.type == TransactionEntity.TYPE_EXPENSE }.sumOf { it.amount } }
            .filter { it > 0.0 }
        return if (expenseMonths.isNotEmpty()) expenseMonths.average() else fallbackMonthlyExpense
    }

    private fun detectRecurringCommitments(
        transactions: List<TransactionEntity>,
        defaultCurrency: String,
        zone: ZoneId,
    ): List<RecurringCommitment> {
        val expenses = transactions.filter { it.type == TransactionEntity.TYPE_EXPENSE }
        val grouped = expenses.groupBy {
            it.merchant.trim().lowercase(Locale.US).replace(Regex("\\s+"), " ")
        }

        val recurring = mutableListOf<RecurringCommitment>()
        for ((_, list) in grouped) {
            val distinctMonths = list.map {
                YearMonth.from(Instant.ofEpochMilli(it.dateEpochMillis).atZone(zone))
            }.distinct()
            val explicitRecurring = list.any { it.isRecurring }
            val avgAmount = list.map { it.amount }.average()
            val consistentAmount = list.all { abs(it.amount - avgAmount) <= avgAmount * 0.25 + 5.0 }
            val isSubCategory = list.any {
                it.category.equals("Subscriptions", ignoreCase = true) ||
                    it.category.equals("Utilities", ignoreCase = true) ||
                    it.category.equals("Housing", ignoreCase = true)
            }

            if (explicitRecurring || (distinctMonths.size >= 2 && consistentAmount) || (isSubCategory && list.size >= 2)) {
                val representative = list.maxBy { it.dateEpochMillis }
                recurring += RecurringCommitment(
                    merchant = representative.merchant,
                    category = representative.category,
                    estimatedMonthlyAmount = avgAmount,
                    occurrences = list.size,
                    currency = representative.currency.ifBlank { defaultCurrency },
                )
            }
        }
        return recurring.sortedByDescending { it.estimatedMonthlyAmount }
    }
}
