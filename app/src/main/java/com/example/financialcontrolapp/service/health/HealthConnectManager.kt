package com.example.financialcontrolapp.service.health

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.ActiveCaloriesBurnedRecord
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.HeartRateRecord
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.records.TotalCaloriesBurnedRecord
import androidx.health.connect.client.records.WeightRecord
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import com.example.financialcontrolapp.data.local.dao.HealthSnapshotDao
import com.example.financialcontrolapp.data.local.entity.HealthSnapshotEntity
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.roundToInt

enum class HealthConnectAvailability {
    AVAILABLE,
    UPDATE_REQUIRED,
    UNAVAILABLE,
}

class HealthConnectManager(
    private val context: Context,
    private val healthSnapshotDao: HealthSnapshotDao,
) {

    val requiredPermissions: Set<String> = setOf(
        HealthPermission.getReadPermission(StepsRecord::class),
        HealthPermission.getReadPermission(SleepSessionRecord::class),
        HealthPermission.getReadPermission(HeartRateRecord::class),
        HealthPermission.getReadPermission(TotalCaloriesBurnedRecord::class),
        HealthPermission.getReadPermission(ActiveCaloriesBurnedRecord::class),
        HealthPermission.getReadPermission(ExerciseSessionRecord::class),
        HealthPermission.getReadPermission(WeightRecord::class),
    )

    fun checkAvailability(): HealthConnectAvailability {
        return when (HealthConnectClient.getSdkStatus(context, HEALTH_CONNECT_PROVIDER_PACKAGE)) {
            HealthConnectClient.SDK_AVAILABLE -> HealthConnectAvailability.AVAILABLE
            HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED ->
                HealthConnectAvailability.UPDATE_REQUIRED
            else -> HealthConnectAvailability.UNAVAILABLE
        }
    }

    private fun getClientOrNull(): HealthConnectClient? {
        return if (checkAvailability() == HealthConnectAvailability.AVAILABLE) {
            HealthConnectClient.getOrCreate(context)
        } else {
            null
        }
    }

    suspend fun getGrantedPermissions(): Set<String> {
        val client = getClientOrNull() ?: return emptySet()
        return runCatching {
            client.permissionController.getGrantedPermissions()
        }.getOrDefault(emptySet())
    }

    suspend fun hasAllRequiredPermissions(): Boolean {
        val granted = getGrantedPermissions()
        return requiredPermissions.all { it in granted }
    }

    fun buildHealthConnectInstallIntent(): Intent {
        val uriString =
            "market://details?id=$HEALTH_CONNECT_PROVIDER_PACKAGE&url=healthconnect%3A%2F%2Fonboarding"
        return Intent(Intent.ACTION_VIEW).apply {
            setPackage("com.android.vending")
            data = Uri.parse(uriString)
            putExtra("overlay", true)
            putExtra("callerId", context.packageName)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun buildHealthConnectSettingsIntent(): Intent {
        return Intent("androidx.health.ACTION_HEALTH_CONNECT_SETTINGS").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    /**
     * Pulls the last [days] (default 30) of Health Connect records into local Room daily snapshots,
     * preserving any optional manually-captured Stress or Energy scores.
     */
    suspend fun syncRecentDays(days: Int = 30): Result<Int> = runCatching {
        val client = getClientOrNull()
            ?: error("Health Connect is not available on this device.")
        val granted = client.permissionController.getGrantedPermissions()
        if (granted.intersect(requiredPermissions).isEmpty()) {
            error("Health Connect permissions have not been granted yet.")
        }

        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val startDate = today.minusDays((days - 1).toLong().coerceAtLeast(0))
        val startInstant = startDate.atStartOfDay(zone).toInstant()
        val endInstant = Instant.now()
        val range = TimeRangeFilter.between(startInstant, endInstant)

        val stepsByDay = mutableMapOf<Long, Long>()
        val sleepMinutesByDay = mutableMapOf<Long, Int>()
        val heartRatesByDay = mutableMapOf<Long, MutableList<Long>>()
        val activeKcalByDay = mutableMapOf<Long, Double>()
        val totalKcalByDay = mutableMapOf<Long, Double>()
        val exerciseMinByDay = mutableMapOf<Long, Int>()
        val weightByDay = mutableMapOf<Long, Double>()

        if (HealthPermission.getReadPermission(StepsRecord::class) in granted) {
            runCatching {
                val resp = client.readRecords(ReadRecordsRequest(StepsRecord::class, range))
                resp.records.forEach { rec ->
                    val day = rec.endTime.atZone(zone).toLocalDate().toEpochDay()
                    stepsByDay[day] = (stepsByDay[day] ?: 0L) + rec.count
                }
            }
        }

        if (HealthPermission.getReadPermission(SleepSessionRecord::class) in granted) {
            runCatching {
                val resp = client.readRecords(ReadRecordsRequest(SleepSessionRecord::class, range))
                resp.records.forEach { rec ->
                    val day = rec.endTime.atZone(zone).toLocalDate().toEpochDay()
                    val mins = Duration.between(rec.startTime, rec.endTime).toMinutes().toInt()
                        .coerceAtLeast(0)
                    sleepMinutesByDay[day] = (sleepMinutesByDay[day] ?: 0) + mins
                }
            }
        }

        if (HealthPermission.getReadPermission(HeartRateRecord::class) in granted) {
            runCatching {
                val resp = client.readRecords(ReadRecordsRequest(HeartRateRecord::class, range))
                resp.records.forEach { rec ->
                    rec.samples.forEach { sample ->
                        val day = sample.time.atZone(zone).toLocalDate().toEpochDay()
                        heartRatesByDay.getOrPut(day) { mutableListOf() }.add(sample.beatsPerMinute)
                    }
                }
            }
        }

        if (HealthPermission.getReadPermission(ActiveCaloriesBurnedRecord::class) in granted) {
            runCatching {
                val resp = client.readRecords(
                    ReadRecordsRequest(ActiveCaloriesBurnedRecord::class, range),
                )
                resp.records.forEach { rec ->
                    val day = rec.endTime.atZone(zone).toLocalDate().toEpochDay()
                    activeKcalByDay[day] = (activeKcalByDay[day] ?: 0.0) + rec.energy.inKilocalories
                }
            }
        }

        if (HealthPermission.getReadPermission(TotalCaloriesBurnedRecord::class) in granted) {
            runCatching {
                val resp = client.readRecords(
                    ReadRecordsRequest(TotalCaloriesBurnedRecord::class, range),
                )
                resp.records.forEach { rec ->
                    val day = rec.endTime.atZone(zone).toLocalDate().toEpochDay()
                    totalKcalByDay[day] = (totalKcalByDay[day] ?: 0.0) + rec.energy.inKilocalories
                }
            }
        }

        if (HealthPermission.getReadPermission(ExerciseSessionRecord::class) in granted) {
            runCatching {
                val resp = client.readRecords(
                    ReadRecordsRequest(ExerciseSessionRecord::class, range),
                )
                resp.records.forEach { rec ->
                    val day = rec.endTime.atZone(zone).toLocalDate().toEpochDay()
                    val mins = Duration.between(rec.startTime, rec.endTime).toMinutes().toInt()
                        .coerceAtLeast(0)
                    exerciseMinByDay[day] = (exerciseMinByDay[day] ?: 0) + mins
                }
            }
        }

        if (HealthPermission.getReadPermission(WeightRecord::class) in granted) {
            runCatching {
                val resp = client.readRecords(ReadRecordsRequest(WeightRecord::class, range))
                resp.records.sortedBy { it.time }.forEach { rec ->
                    val day = rec.time.atZone(zone).toLocalDate().toEpochDay()
                    weightByDay[day] = rec.weight.inKilograms
                }
            }
        }

        val allDays = buildSet {
            addAll(stepsByDay.keys)
            addAll(sleepMinutesByDay.keys)
            addAll(heartRatesByDay.keys)
            addAll(activeKcalByDay.keys)
            addAll(totalKcalByDay.keys)
            addAll(exerciseMinByDay.keys)
            addAll(weightByDay.keys)
            add(today.toEpochDay())
        }

        val nowMillis = System.currentTimeMillis()
        val snapshots = allDays.map { epochDay ->
            val existing = healthSnapshotDao.getSnapshotForDay(epochDay)
            val hrSamples = heartRatesByDay[epochDay].orEmpty().sorted()
            val restingHr = if (hrSamples.isNotEmpty()) {
                // Estimate resting HR as 10th percentile of recorded heart rate samples
                val idx = ((hrSamples.size - 1) * 0.1).roundToInt().coerceIn(0, hrSamples.lastIndex)
                hrSamples[idx].toInt()
            } else {
                existing?.restingHeartRateBpm
            }
            val avgHr = if (hrSamples.isNotEmpty()) {
                hrSamples.average().roundToInt()
            } else {
                existing?.avgHeartRateBpm
            }

            val activeBurn = activeKcalByDay[epochDay]?.roundToInt() ?: existing?.activeCaloriesBurned ?: 0
            val totalBurn = totalKcalByDay[epochDay]?.roundToInt()
                ?: existing?.totalCaloriesBurned
                ?: activeBurn

            HealthSnapshotEntity(
                dateEpochDay = epochDay,
                steps = stepsByDay[epochDay] ?: existing?.steps ?: 0L,
                sleepDurationMinutes = sleepMinutesByDay[epochDay] ?: existing?.sleepDurationMinutes ?: 0,
                restingHeartRateBpm = restingHr,
                avgHeartRateBpm = avgHr,
                activeCaloriesBurned = activeBurn,
                totalCaloriesBurned = totalBurn,
                exerciseMinutes = exerciseMinByDay[epochDay] ?: existing?.exerciseMinutes ?: 0,
                weightKg = weightByDay[epochDay] ?: existing?.weightKg,
                stressScore = existing?.stressScore,
                energyScore = existing?.energyScore,
                source = "HEALTH_CONNECT",
                updatedAt = nowMillis,
            )
        }

        healthSnapshotDao.upsertAll(snapshots)
        snapshots.size
    }

    companion object {
        const val HEALTH_CONNECT_PROVIDER_PACKAGE = "com.google.android.apps.healthdata"
    }
}
