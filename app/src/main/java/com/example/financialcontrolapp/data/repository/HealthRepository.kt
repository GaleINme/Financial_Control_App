package com.example.financialcontrolapp.data.repository

import android.net.Uri
import com.example.financialcontrolapp.data.local.dao.AiInsightDao
import com.example.financialcontrolapp.data.local.dao.HealthSnapshotDao
import com.example.financialcontrolapp.data.local.dao.MealDao
import com.example.financialcontrolapp.data.local.entity.AiInsightEntity
import com.example.financialcontrolapp.data.local.entity.HealthSnapshotEntity
import com.example.financialcontrolapp.service.health.HealthConnectAvailability
import com.example.financialcontrolapp.service.health.HealthConnectManager
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.json.Json
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale

class HealthRepository(
    private val healthSnapshotDao: HealthSnapshotDao,
    private val mealDao: MealDao,
    private val aiInsightDao: AiInsightDao,
    val healthConnectManager: HealthConnectManager,
    private val geminiRepository: GeminiRepository,
) {
    private val json = Json { ignoreUnknownKeys = true }

    fun observeRecentSnapshots(days: Int = 30): Flow<List<HealthSnapshotEntity>> =
        healthSnapshotDao.observeRecentSnapshots(days)

    fun observeTodaySnapshot(): Flow<HealthSnapshotEntity?> =
        healthSnapshotDao.observeSnapshotForDay(LocalDate.now(ZoneId.systemDefault()).toEpochDay())

    fun observeLatestHealthInsight(): Flow<AiInsightEntity?> =
        aiInsightDao.observeLatestForModule(AiInsightEntity.MODULE_HEALTH)

    fun checkAvailability(): HealthConnectAvailability = healthConnectManager.checkAvailability()

    suspend fun getGrantedPermissions(): Set<String> = healthConnectManager.getGrantedPermissions()

    suspend fun syncFromHealthConnect(days: Int = 30): Result<Int> =
        healthConnectManager.syncRecentDays(days)

    /**
     * Manual or screenshot-extracted fallback for metrics Samsung Health doesn't export to Health Connect
     * (such as Stress Score or Energy Score).
     */
    suspend fun updateManualWellnessMetrics(
        epochDay: Long = LocalDate.now(ZoneId.systemDefault()).toEpochDay(),
        stressScore: Int?,
        energyScore: Int?,
        stepsOverride: Long? = null,
        sleepMinutesOverride: Int? = null,
        restingHrOverride: Int? = null,
    ) {
        val existing = healthSnapshotDao.getSnapshotForDay(epochDay)
        val updated = (existing ?: HealthSnapshotEntity(dateEpochDay = epochDay)).copy(
            stressScore = stressScore ?: existing?.stressScore,
            energyScore = energyScore ?: existing?.energyScore,
            steps = stepsOverride ?: existing?.steps ?: 0L,
            sleepDurationMinutes = sleepMinutesOverride ?: existing?.sleepDurationMinutes ?: 0,
            restingHeartRateBpm = restingHrOverride ?: existing?.restingHeartRateBpm,
            source = if (existing == null) "MANUAL_FALLBACK" else "HEALTH_CONNECT+MANUAL",
            updatedAt = System.currentTimeMillis(),
        )
        healthSnapshotDao.upsert(updated)
    }

    suspend fun importFromSamsungHealthScreenshot(uri: Uri): Result<String> {
        return geminiRepository.parseHealthScreenshot(uri).map { parsed ->
            updateManualWellnessMetrics(
                stressScore = parsed.stressScore,
                energyScore = parsed.energyScore,
                stepsOverride = parsed.steps,
                sleepMinutesOverride = parsed.sleepMinutes,
                restingHrOverride = parsed.restingHeartRateBpm,
            )
            parsed.notes.ifBlank {
                "Updated Stress (${parsed.stressScore ?: "—"}) & Energy (${parsed.energyScore ?: "—"}) from screenshot."
            }
        }
    }

    suspend fun generateHealthAnalysis(): Result<AiInsightEntity> {
        val snapshots = healthSnapshotDao.getRecentSnapshotsOnce(14)
        val since14d = System.currentTimeMillis() - 14L * 24 * 60 * 60 * 1000
        val meals = mealDao.getMealsSince(since14d)

        val contextBuilder = StringBuilder()
        contextBuilder.appendLine("=== Last ${snapshots.size} Days Health Connect Snapshots ===")
        if (snapshots.isEmpty()) {
            contextBuilder.appendLine("No Health Connect snapshots synced yet.")
        } else {
            snapshots.forEach { s ->
                val date = LocalDate.ofEpochDay(s.dateEpochDay)
                val sleepHrs = String.format(Locale.US, "%.1f", s.sleepDurationMinutes / 60.0)
                contextBuilder.appendLine(
                    "$date: steps=${s.steps}, sleep=${sleepHrs}h, restingHR=${s.restingHeartRateBpm ?: "N/A"}, " +
                        "activeKcal=${s.activeCaloriesBurned}, totalKcal=${s.totalCaloriesBurned}, " +
                        "exerciseMin=${s.exerciseMinutes}, weightKg=${s.weightKg ?: "N/A"}, " +
                        "stress=${s.stressScore ?: "N/A"}, energy=${s.energyScore ?: "N/A"}",
                )
            }
        }
        contextBuilder.appendLine("=== Recent Food Logs (${meals.size} meals in last 14d) ===")
        if (meals.isEmpty()) {
            contextBuilder.appendLine("No meals logged in the past 14 days.")
        } else {
            val avgCal = meals.groupBy {
                java.time.Instant.ofEpochMilli(it.timestamp).atZone(ZoneId.systemDefault()).toLocalDate()
            }.values.map { dayMeals -> dayMeals.sumOf { it.totalCalories } }.average()
            val avgProtein = meals.map { it.proteinGrams }.average()
            contextBuilder.appendLine("Avg daily calories logged: ${avgCal.toInt()} kcal; Avg protein per meal: ${avgProtein.toInt()}g")
            meals.take(10).forEach { m ->
                contextBuilder.appendLine("- [${m.mealTag}] ${m.title}: ${m.totalCalories} kcal (P:${m.proteinGrams.toInt()}g C:${m.carbsGrams.toInt()}g F:${m.fatGrams.toInt()}g)")
            }
        }

        return geminiRepository.generateHealthAnalysis(contextBuilder.toString()).map { resp ->
            val combinedSummary = buildString {
                append(resp.conditionSummary.trim())
                if (resp.sleepConsistencyNote.isNotBlank()) {
                    append("\n\nSleep: ").append(resp.sleepConsistencyNote.trim())
                }
                if (resp.activityTrendNote.isNotBlank()) {
                    append("\n\nActivity: ").append(resp.activityTrendNote.trim())
                }
            }
            val entity = AiInsightEntity(
                module = AiInsightEntity.MODULE_HEALTH,
                title = resp.title.ifBlank { "Wellness & Recovery Analysis" },
                summary = combinedSummary,
                actionItemsJson = json.encodeToString(resp.recommendations),
            )
            aiInsightDao.insert(entity)
            entity
        }
    }

    fun decodeActionItems(actionItemsJson: String): List<String> =
        runCatching { json.decodeFromString<List<String>>(actionItemsJson) }.getOrDefault(emptyList())
}
