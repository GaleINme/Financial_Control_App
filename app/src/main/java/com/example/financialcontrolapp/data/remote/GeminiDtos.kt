package com.example.financialcontrolapp.data.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// --- Gemini REST API Request / Response DTOs ---

@Serializable
data class GeminiGenerateRequest(
    val contents: List<GeminiContent>,
    val generationConfig: GeminiGenerationConfig? = null,
)

@Serializable
data class GeminiContent(
    val role: String = "user",
    val parts: List<GeminiPart>,
)

@Serializable
data class GeminiPart(
    val text: String? = null,
    @SerialName("inline_data")
    val inlineData: GeminiInlineData? = null,
)

@Serializable
data class GeminiInlineData(
    @SerialName("mime_type")
    val mimeType: String,
    val data: String,
)

@Serializable
data class GeminiGenerationConfig(
    val temperature: Double = 0.2,
    val responseMimeType: String = "application/json",
)

@Serializable
data class GeminiGenerateResponse(
    val candidates: List<GeminiCandidate> = emptyList(),
    val error: GeminiApiError? = null,
)

@Serializable
data class GeminiCandidate(
    val content: GeminiResponseContent? = null,
)

@Serializable
data class GeminiResponseContent(
    val parts: List<GeminiResponsePart> = emptyList(),
)

@Serializable
data class GeminiResponsePart(
    val text: String? = null,
)

@Serializable
data class GeminiApiError(
    val code: Int? = null,
    val message: String? = null,
    val status: String? = null,
)

// --- Strict Structured JSON Output Schemas ---

@Serializable
data class AiStatementParseResponse(
    val accountName: String = "Bank Statement",
    val currency: String = "MYR",
    val transactions: List<AiParsedTransaction> = emptyList(),
)

@Serializable
data class AiParsedTransaction(
    val date: String = "", // YYYY-MM-DD
    val merchant: String = "",
    val category: String = "Other",
    val amount: Double = 0.0,
    val type: String = "EXPENSE", // INCOME or EXPENSE
    val account: String = "",
    val currency: String = "",
    val notes: String = "",
)

@Serializable
data class AiFoodAnalysisResponse(
    val mealTitle: String = "Logged Meal",
    val suggestedMealTag: String = "Lunch",
    val totalCalories: Int = 0,
    val proteinGrams: Double = 0.0,
    val carbsGrams: Double = 0.0,
    val fatGrams: Double = 0.0,
    val dishes: List<AiDishItem> = emptyList(),
    val nutritionNote: String = "",
)

@Serializable
data class AiDishItem(
    val name: String = "",
    val portion: String = "1 serving",
    val calories: Int = 0,
    val proteinGrams: Double = 0.0,
    val carbsGrams: Double = 0.0,
    val fatGrams: Double = 0.0,
)

@Serializable
data class AiHealthAnalysisResponse(
    val title: String = "Wellness Trend Summary",
    val conditionSummary: String = "",
    val sleepConsistencyNote: String = "",
    val activityTrendNote: String = "",
    val recommendations: List<String> = emptyList(),
)

@Serializable
data class AiHealthScreenshotResponse(
    val stressScore: Int? = null,
    val energyScore: Int? = null,
    val steps: Long? = null,
    val sleepMinutes: Int? = null,
    val restingHeartRateBpm: Int? = null,
    val notes: String = "",
)

@Serializable
data class AiDailyBriefResponse(
    val headline: String = "Today's Command Brief",
    val summary: String = "",
    val actionItems: List<String> = emptyList(),
)
