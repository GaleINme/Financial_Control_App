package com.example.financialcontrolapp.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Serializable
data class DishEstimate(
    val name: String,
    val portion: String,
    val calories: Int,
    val proteinGrams: Double,
    val carbsGrams: Double,
    val fatGrams: Double,
)

@Serializable
@Entity(
    tableName = "meals",
    indices = [Index(value = ["timestamp"])],
)
data class MealEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val timestamp: Long,
    val mealTag: String, // "Breakfast", "Lunch", "Dinner", "Snack"
    val title: String,
    val dishesJson: String = "[]",
    val totalCalories: Int,
    val proteinGrams: Double,
    val carbsGrams: Double,
    val fatGrams: Double,
    val imageUri: String? = null,
    val notes: String = "",
) {
    companion object {
        val MEAL_TAGS = listOf("Breakfast", "Lunch", "Dinner", "Snack")
    }
}
