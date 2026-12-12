package com.example.financialcontrolapp.ui.food

import android.net.Uri
import androidx.core.net.toUri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.financialcontrolapp.data.local.entity.DishEstimate
import com.example.financialcontrolapp.data.local.entity.MealEntity
import com.example.financialcontrolapp.data.preferences.UserPreferencesRepository
import com.example.financialcontrolapp.data.repository.FoodRepository
import com.example.financialcontrolapp.data.repository.HealthRepository
import com.example.financialcontrolapp.di.AppContainer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalTime

data class PendingMealDraft(
    val title: String,
    val mealTag: String,
    val dishes: List<DishEstimate>,
    val totalCalories: Int,
    val proteinGrams: Double,
    val carbsGrams: Double,
    val fatGrams: Double,
    val localImageUri: String?,
    val notes: String,
)

data class FoodUiState(
    val todayMeals: List<MealEntity> = emptyList(),
    val allMeals: List<MealEntity> = emptyList(),
    val todayCaloriesIn: Int = 0,
    val todayProteinGrams: Double = 0.0,
    val todayCarbsGrams: Double = 0.0,
    val todayFatGrams: Double = 0.0,
    val calorieTarget: Int = 2100,
    val proteinTargetGrams: Int = 130,
    val carbsTargetGrams: Int = 230,
    val fatTargetGrams: Int = 70,
    val healthConnectActiveBurn: Int = 0,
    val healthConnectTotalBurn: Int = 0,
    val isAnalyzingPhoto: Boolean = false,
    val pendingDraft: PendingMealDraft? = null,
    val errorMessage: String? = null,
    val statusMessage: String? = null,
)

class FoodViewModel(
    private val foodRepository: FoodRepository,
    healthRepository: HealthRepository,
    preferencesRepository: UserPreferencesRepository,
) : ViewModel() {

    private val isAnalyzing = MutableStateFlow(false)
    private val pendingDraft = MutableStateFlow<PendingMealDraft?>(null)
    private val errorMessage = MutableStateFlow<String?>(null)
    private val statusMessage = MutableStateFlow<String?>(null)

    private val dataFlow = combine(
        foodRepository.observeTodayMeals(),
        foodRepository.observeAllMeals(),
        healthRepository.observeTodaySnapshot(),
        preferencesRepository.settingsFlow,
    ) { todayMeals, allMeals, todayHealth, settings ->
        FoodDataSlice(
            todayMeals = todayMeals,
            allMeals = allMeals,
            activeBurn = todayHealth?.activeCaloriesBurned ?: 0,
            totalBurn = todayHealth?.totalCaloriesBurned ?: 0,
            calorieTarget = settings.dailyCalorieTarget,
            proteinTarget = settings.dailyProteinTargetGrams,
            carbsTarget = settings.dailyCarbsTargetGrams,
            fatTarget = settings.dailyFatTargetGrams,
        )
    }

    private val transientFlow = combine(
        isAnalyzing,
        pendingDraft,
        errorMessage,
        statusMessage,
    ) { analyzing, draft, err, status ->
        FoodTransientSlice(analyzing, draft, err, status)
    }

    val uiState: StateFlow<FoodUiState> = combine(dataFlow, transientFlow) { data, trans ->
        FoodUiState(
            todayMeals = data.todayMeals,
            allMeals = data.allMeals,
            todayCaloriesIn = data.todayMeals.sumOf { it.totalCalories },
            todayProteinGrams = data.todayMeals.sumOf { it.proteinGrams },
            todayCarbsGrams = data.todayMeals.sumOf { it.carbsGrams },
            todayFatGrams = data.todayMeals.sumOf { it.fatGrams },
            calorieTarget = data.calorieTarget,
            proteinTargetGrams = data.proteinTarget,
            carbsTargetGrams = data.carbsTarget,
            fatTargetGrams = data.fatTarget,
            healthConnectActiveBurn = data.activeBurn,
            healthConnectTotalBurn = data.totalBurn,
            isAnalyzingPhoto = trans.analyzing,
            pendingDraft = trans.draft,
            errorMessage = trans.error,
            statusMessage = trans.status,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = FoodUiState(),
    )

    fun processMealPhoto(sourceUri: Uri) {
        if (isAnalyzing.value) return
        viewModelScope.launch {
            isAnalyzing.value = true
            errorMessage.value = null
            statusMessage.value = null

            val persistedResult = foodRepository.persistMealImageLocally(sourceUri)
            val persistedUri = persistedResult.getOrNull() ?: sourceUri.toString()
            val analysisUri = if (persistedResult.isSuccess) {
                foodRepository.cleanupTempCameraFile(sourceUri)
                persistedUri.toUri()
            } else {
                sourceUri
            }

            foodRepository.analyzeMealImage(analysisUri)
                .onSuccess { analysis ->
                    val dishes = analysis.dishes.map { d ->
                        DishEstimate(
                            name = d.name,
                            portion = d.portion,
                            calories = d.calories,
                            proteinGrams = d.proteinGrams,
                            carbsGrams = d.carbsGrams,
                            fatGrams = d.fatGrams,
                        )
                    }
                    val totalCal = analysis.totalCalories.takeIf { it > 0 }
                        ?: dishes.sumOf { it.calories }
                    val tag = analysis.suggestedMealTag.takeIf { it in MealEntity.MEAL_TAGS }
                        ?: defaultMealTagForNow()

                    pendingDraft.value = PendingMealDraft(
                        title = analysis.mealTitle.ifBlank { "Analyzed Meal" },
                        mealTag = tag,
                        dishes = dishes,
                        totalCalories = totalCal,
                        proteinGrams = analysis.proteinGrams.takeIf { it > 0.0 }
                            ?: dishes.sumOf { it.proteinGrams },
                        carbsGrams = analysis.carbsGrams.takeIf { it > 0.0 }
                            ?: dishes.sumOf { it.carbsGrams },
                        fatGrams = analysis.fatGrams.takeIf { it > 0.0 }
                            ?: dishes.sumOf { it.fatGrams },
                        localImageUri = persistedUri,
                        notes = analysis.nutritionNote,
                    )
                }
                .onFailure { err ->
                    // Still allow manual review/logging with the captured image!
                    errorMessage.value =
                        "${err.message ?: "AI vision unavailable."} You can edit calories manually below."
                    pendingDraft.value = PendingMealDraft(
                        title = "",
                        mealTag = defaultMealTagForNow(),
                        dishes = emptyList(),
                        totalCalories = 500,
                        proteinGrams = 25.0,
                        carbsGrams = 55.0,
                        fatGrams = 18.0,
                        localImageUri = persistedUri,
                        notes = "",
                    )
                }
            isAnalyzing.value = false
        }
    }

    fun openManualDraft() {
        pendingDraft.value = PendingMealDraft(
            title = "",
            mealTag = defaultMealTagForNow(),
            dishes = emptyList(),
            totalCalories = 450,
            proteinGrams = 25.0,
            carbsGrams = 50.0,
            fatGrams = 15.0,
            localImageUri = null,
            notes = "",
        )
    }

    fun saveReviewedMeal(draft: PendingMealDraft) {
        viewModelScope.launch {
            foodRepository.saveMeal(
                title = draft.title,
                mealTag = draft.mealTag,
                dishes = draft.dishes,
                totalCalories = draft.totalCalories,
                proteinGrams = draft.proteinGrams,
                carbsGrams = draft.carbsGrams,
                fatGrams = draft.fatGrams,
                imageUri = draft.localImageUri,
                notes = draft.notes,
            )
            pendingDraft.value = null
            statusMessage.value = "Logged ${draft.title} (${draft.totalCalories} kcal)."
        }
    }

    fun dismissDraft() {
        val orphanUri = pendingDraft.value?.localImageUri
        pendingDraft.value = null
        foodRepository.deleteLocalMealImageIfOwned(orphanUri)
    }

    fun deleteMeal(id: Long) {
        viewModelScope.launch {
            foodRepository.deleteMeal(id)
        }
    }

    fun decodeDishes(dishesJson: String): List<DishEstimate> = foodRepository.decodeDishes(dishesJson)

    fun clearMessages() {
        errorMessage.value = null
        statusMessage.value = null
    }

    private fun defaultMealTagForNow(): String {
        val hour = LocalTime.now().hour
        return when (hour) {
            in 5..10 -> "Breakfast"
            in 11..15 -> "Lunch"
            in 17..22 -> "Dinner"
            else -> "Snack"
        }
    }

    private data class FoodDataSlice(
        val todayMeals: List<MealEntity>,
        val allMeals: List<MealEntity>,
        val activeBurn: Int,
        val totalBurn: Int,
        val calorieTarget: Int,
        val proteinTarget: Int,
        val carbsTarget: Int,
        val fatTarget: Int,
    )

    private data class FoodTransientSlice(
        val analyzing: Boolean,
        val draft: PendingMealDraft?,
        val error: String?,
        val status: String?,
    )

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return FoodViewModel(
                        foodRepository = container.foodRepository,
                        healthRepository = container.healthRepository,
                        preferencesRepository = container.userPreferencesRepository,
                    ) as T
                }
            }
    }
}
