package com.example.financialcontrolapp.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Serializable
@Entity(tableName = "health_snapshots")
data class HealthSnapshotEntity(
    @PrimaryKey
    val dateEpochDay: Long,
    val steps: Long = 0L,
    val sleepDurationMinutes: Int = 0,
    val restingHeartRateBpm: Int? = null,
    val avgHeartRateBpm: Int? = null,
    val activeCaloriesBurned: Int = 0,
    val totalCaloriesBurned: Int = 0,
    val exerciseMinutes: Int = 0,
    val weightKg: Double? = null,
    val stressScore: Int? = null,
    val energyScore: Int? = null,
    val source: String = "HEALTH_CONNECT",
    val updatedAt: Long = System.currentTimeMillis(),
)
