package com.example.financialcontrolapp.data.repository

import android.content.Context
import android.net.Uri
import androidx.core.net.toUri
import com.example.financialcontrolapp.data.local.dao.MealDao
import com.example.financialcontrolapp.data.local.entity.DishEstimate
import com.example.financialcontrolapp.data.local.entity.MealEntity
import com.example.financialcontrolapp.data.remote.AiFoodAnalysisResponse
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.File
import java.time.LocalDate
import java.time.ZoneId

class FoodRepository(
    private val context: Context,
    private val mealDao: MealDao,
    private val geminiRepository: GeminiRepository,
) {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun observeAllMeals(): Flow<List<MealEntity>> = mealDao.observeAllMeals()

    fun observeTodayMeals(): Flow<List<MealEntity>> {
        val zone = ZoneId.systemDefault()
        val startOfDay = LocalDate.now(zone).atStartOfDay(zone).toInstant().toEpochMilli()
        val endOfDay = LocalDate.now(zone).plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
        return mealDao.observeMealsInRange(startOfDay, endOfDay)
    }

    /**
     * Copies a picked or captured photo into app-private `files/meals/` so the URI never expires.
     */
    suspend fun persistMealImageLocally(sourceUri: Uri): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val mealsDir = File(context.filesDir, "meals").apply { mkdirs() }
            val destFile = File(mealsDir, "meal_${System.currentTimeMillis()}.jpg")
            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                destFile.outputStream().use { output -> input.copyTo(output) }
            } ?: error("Unable to copy meal image.")
            Uri.fromFile(destFile).toString()
        }
    }

    suspend fun analyzeMealImage(uri: Uri): Result<AiFoodAnalysisResponse> =
        geminiRepository.analyzeMealPhoto(uri)

    suspend fun saveMeal(
        title: String,
        mealTag: String,
        dishes: List<DishEstimate>,
        totalCalories: Int,
        proteinGrams: Double,
        carbsGrams: Double,
        fatGrams: Double,
        imageUri: String?,
        notes: String,
        timestamp: Long = System.currentTimeMillis(),
    ): Long {
        val entity = MealEntity(
            timestamp = timestamp,
            mealTag = mealTag,
            title = title.trim().ifBlank { "Logged Meal" },
            dishesJson = json.encodeToString(dishes),
            totalCalories = totalCalories.coerceAtLeast(0),
            proteinGrams = proteinGrams.coerceAtLeast(0.0),
            carbsGrams = carbsGrams.coerceAtLeast(0.0),
            fatGrams = fatGrams.coerceAtLeast(0.0),
            imageUri = imageUri,
            notes = notes.trim(),
        )
        return mealDao.insert(entity)
    }

    suspend fun deleteMeal(id: Long) = withContext(Dispatchers.IO) {
        val existing = mealDao.getMealById(id)
        mealDao.deleteById(id)
        deleteLocalMealImageIfOwned(existing?.imageUri)
    }

    fun cleanupTempCameraFile(uri: Uri) {
        if (uri.scheme != "file") return
        val path = uri.path ?: return
        runCatching {
            val file = File(path).canonicalFile
            val cameraCacheDir = File(context.cacheDir, "camera").canonicalFile
            if (file.path.startsWith(cameraCacheDir.path + File.separator) && file.exists()) {
                file.delete()
            }
        }
    }

    fun deleteLocalMealImageIfOwned(uriString: String?) {
        if (uriString.isNullOrBlank()) return
        runCatching {
            val uri = uriString.toUri()
            if (uri.scheme != "file") return@runCatching
            val path = uri.path ?: return@runCatching
            val file = File(path).canonicalFile
            val mealsDir = File(context.filesDir, "meals").canonicalFile
            if (file.path.startsWith(mealsDir.path + File.separator) && file.exists()) {
                file.delete()
            }
        }
    }

    fun decodeDishes(dishesJson: String): List<DishEstimate> {
        return runCatching {
            json.decodeFromString<List<DishEstimate>>(dishesJson)
        }.getOrDefault(emptyList())
    }
}
