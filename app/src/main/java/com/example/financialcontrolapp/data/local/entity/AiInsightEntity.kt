package com.example.financialcontrolapp.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Serializable
@Entity(
    tableName = "ai_insights",
    indices = [Index(value = ["module", "createdAt"])],
)
data class AiInsightEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val module: String, // "DASHBOARD", "HEALTH", "FINANCE"
    val title: String,
    val summary: String,
    val actionItemsJson: String = "[]",
    val createdAt: Long = System.currentTimeMillis(),
) {
    companion object {
        const val MODULE_DASHBOARD = "DASHBOARD"
        const val MODULE_HEALTH = "HEALTH"
        const val MODULE_FINANCE = "FINANCE"
    }
}
