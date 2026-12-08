package com.example.financialcontrolapp.data.repository

import com.example.financialcontrolapp.data.local.dao.AiInsightDao
import com.example.financialcontrolapp.data.local.dao.HealthSnapshotDao
import com.example.financialcontrolapp.data.local.dao.MealDao
import com.example.financialcontrolapp.data.local.dao.NotificationDao
import com.example.financialcontrolapp.data.local.dao.TransactionDao
import com.example.financialcontrolapp.data.local.entity.AiInsightEntity
import com.example.financialcontrolapp.data.preferences.UserPreferencesRepository
import com.example.financialcontrolapp.domain.finance.FinancialAnalyticsEngine
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.json.Json
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale

class DashboardRepository(
    private val transactionDao: TransactionDao,
    private val mealDao: MealDao,
    private val healthSnapshotDao: HealthSnapshotDao,
    private val notificationDao: NotificationDao,
    private val aiInsightDao: AiInsightDao,
    private val preferencesRepository: UserPreferencesRepository,
    private val geminiRepository: GeminiRepository,
) {
    private val json = Json { ignoreUnknownKeys = true }

    fun observeLatestDailyBrief(): Flow<AiInsightEntity?> =
        aiInsightDao.observeLatestForModule(AiInsightEntity.MODULE_DASHBOARD)

    fun decodeActionItems(actionItemsJson: String): List<String> =
        runCatching { json.decodeFromString<List<String>>(actionItemsJson) }.getOrDefault(emptyList())

    suspend fun generateTodaysBrief(): Result<AiInsightEntity> {
        val settings = preferencesRepository.getSettingsOnce()
        val transactions = transactionDao.getAllTransactionsOnce()
        val analytics = FinancialAnalyticsEngine.analyze(
            transactions = transactions,
            liquidCashReserve = settings.liquidCashReserve,
            currency = settings.currency,
        )
        val pendingCount = transactions.count { it.isPending }

        val zone = ZoneId.systemDefault()
        val todayStart = LocalDate.now(zone).atStartOfDay(zone).toInstant().toEpochMilli()
        val mealsToday = mealDao.getMealsSince(todayStart)
        val caloriesInToday = mealsToday.sumOf { it.totalCalories }
        val proteinToday = mealsToday.sumOf { it.proteinGrams }.toInt()

        val recentHealth = healthSnapshotDao.getRecentSnapshotsOnce(7)
        val todayHealth = recentHealth.firstOrNull()
        val caloriesBurnedToday = (todayHealth?.totalCaloriesBurned?.takeIf { it > 0 }
            ?: todayHealth?.activeCaloriesBurned ?: 0)
        val avgSteps7d = recentHealth.map { it.steps }.takeIf { it.isNotEmpty() }?.average()?.toLong() ?: 0L
        val avgSleep7d = recentHealth.map { it.sleepDurationMinutes }.filter { it > 0 }
            .takeIf { it.isNotEmpty() }?.average()?.div(60.0) ?: 0.0

        val unreadNotifs = notificationDao.getAllNotificationsOnce().filterNot { it.isRead }
        val prefs = notificationDao.getAllSenderPreferencesOnce().associateBy { it.senderKey }
        val activeUnread = unreadNotifs.filterNot { prefs[it.senderKey]?.isMuted == true }
        val vipUnread = activeUnread.count { prefs[it.senderKey]?.isVip == true }

        val summaryInput = buildString {
            appendLine("=== Finance (${settings.currency}) ===")
            appendLine("Monthly Income: ${String.format(Locale.US, "%.2f", analytics.monthlyIncome)}")
            appendLine("Monthly Expense: ${String.format(Locale.US, "%.2f", analytics.monthlyExpense)}")
            appendLine("Monthly Net Cashflow: ${String.format(Locale.US, "%.2f", analytics.monthlyNetCashflow)}")
            appendLine("Savings Rate: ${String.format(Locale.US, "%.1f", analytics.savingsRatePercent)}%")
            appendLine("Financial Power Score: ${analytics.financialPowerScore}/100 (${analytics.financialPowerTier})")
            appendLine("Estimated Credit Health: ${analytics.estimatedCreditHealthScore}/850")
            appendLine("Pending payment alerts awaiting review: $pendingCount")
            analytics.categoryBreakdown.take(3).forEach {
                appendLine("Top spend: ${it.category} = ${String.format(Locale.US, "%.2f", it.totalAmount)}")
            }
            appendLine()
            appendLine("=== Food & Calorie Balance Today ===")
            appendLine("Food Intake: $caloriesInToday kcal (Target: ${settings.dailyCalorieTarget} kcal), Protein: ${proteinToday}g")
            appendLine("Calories Burned (Health Connect): $caloriesBurnedToday kcal (Active: ${todayHealth?.activeCaloriesBurned ?: 0} kcal)")
            appendLine("Net Calorie Balance (In - Burned): ${caloriesInToday - caloriesBurnedToday} kcal")
            appendLine()
            appendLine("=== Health Connect (7-day snapshot) ===")
            appendLine("Today steps: ${todayHealth?.steps ?: 0} (7d avg: $avgSteps7d, target: ${settings.dailyStepTarget})")
            appendLine("Last sleep: ${String.format(Locale.US, "%.1f", (todayHealth?.sleepDurationMinutes ?: 0) / 60.0)}h (7d avg: ${String.format(Locale.US, "%.1f", avgSleep7d)}h)")
            appendLine("Resting HR: ${todayHealth?.restingHeartRateBpm ?: "N/A"} bpm, Stress: ${todayHealth?.stressScore ?: "N/A"}, Energy: ${todayHealth?.energyScore ?: "N/A"}")
            appendLine()
            appendLine("=== Communications Hub ===")
            appendLine("Unread messages: ${activeUnread.size} (VIP unread: $vipUnread)")
        }

        return geminiRepository.generateDailyBrief(summaryInput).map { resp ->
            val entity = AiInsightEntity(
                module = AiInsightEntity.MODULE_DASHBOARD,
                title = resp.headline.ifBlank { "Today's Command Brief" },
                summary = resp.summary.trim(),
                actionItemsJson = json.encodeToString(resp.actionItems.take(4)),
            )
            aiInsightDao.insert(entity)
            entity
        }
    }
}
