package com.example.financialcontrolapp.data.repository

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import com.example.financialcontrolapp.data.preferences.SecurePrefsManager
import com.example.financialcontrolapp.data.preferences.UserPreferencesRepository
import com.example.financialcontrolapp.data.remote.AiDailyBriefResponse
import com.example.financialcontrolapp.data.remote.AiFoodAnalysisResponse
import com.example.financialcontrolapp.data.remote.AiHealthAnalysisResponse
import com.example.financialcontrolapp.data.remote.AiHealthScreenshotResponse
import com.example.financialcontrolapp.data.remote.AiStatementParseResponse
import com.example.financialcontrolapp.data.remote.GeminiApiService
import com.example.financialcontrolapp.data.remote.GeminiContent
import com.example.financialcontrolapp.data.remote.GeminiGenerateRequest
import com.example.financialcontrolapp.data.remote.GeminiGenerateResponse
import com.example.financialcontrolapp.data.remote.GeminiGenerationConfig
import com.example.financialcontrolapp.data.remote.GeminiInlineData
import com.example.financialcontrolapp.data.remote.GeminiPart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.io.ByteArrayOutputStream
import java.util.concurrent.TimeUnit
import kotlin.math.max

class GeminiRepository(
    private val context: Context,
    private val securePrefsManager: SecurePrefsManager,
    private val preferencesRepository: UserPreferencesRepository,
) {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
        encodeDefaults = true
    }

    private val apiService: GeminiApiService by lazy {
        val client = OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(90, TimeUnit.SECONDS)
            .writeTimeout(60, TimeUnit.SECONDS)
            .build()

        Retrofit.Builder()
            .baseUrl(GeminiApiService.BASE_URL)
            .client(client)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(GeminiApiService::class.java)
    }

    suspend fun parseStatementMedia(
        uri: Uri,
        mimeType: String,
        defaultCurrency: String,
    ): Result<AiStatementParseResponse> = withContext(Dispatchers.IO) {
        runCatching {
            val inlineData = encodeUriToInlineData(uri, mimeType)
            val prompt = """
                You are a financial statement parser. Extract every transaction from the attached bank, credit card, or e-wallet statement (PDF or screenshot).
                Return STRICT JSON matching this exact schema (no markdown, no explanation):
                {
                  "accountName": "string (e.g., Maybank MAE, CIMB Visa, TNG eWallet)",
                  "currency": "string (default $defaultCurrency)",
                  "transactions": [
                    {
                      "date": "YYYY-MM-DD",
                      "merchant": "string",
                      "category": "one of: Food & Dining, Groceries, Transport, Utilities, Housing, Shopping, Health & Fitness, Subscriptions, Entertainment, Salary, Freelance & Business, Investments, Transfers, Other",
                      "amount": 12.50,
                      "type": "INCOME or EXPENSE",
                      "account": "string",
                      "currency": "$defaultCurrency",
                      "notes": "optional short reference"
                    }
                  ]
                }
                Rules:
                - amount must always be a positive number.
                - Use EXPENSE for debits/purchases/outgoing transfers, INCOME for credits/deposits/salary/refunds.
                - Ignore opening/closing balance summary rows.
            """.trimIndent()

            val raw = executePrompt(listOf(GeminiPart(text = prompt), GeminiPart(inlineData = inlineData)))
            json.decodeFromString<AiStatementParseResponse>(cleanJsonPayload(raw))
        }
    }

    suspend fun analyzeMealPhoto(uri: Uri): Result<AiFoodAnalysisResponse> = withContext(Dispatchers.IO) {
        runCatching {
            val inlineData = encodeUriToInlineData(uri, "image/jpeg")
            val prompt = """
                You are an expert nutritionist specializing in Asian/Malaysian/local dishes (e.g., Nasi Lemak, Char Kway Teow, Roti Canai, Economy Rice / Chap Fan, Chicken Rice, Dim Sum, Bubble Tea) as well as Western and international cuisines.
                Analyze the meal in this photo, identify every individual dish/drink, estimate realistic portion sizes, calories, and macros.
                Return STRICT JSON matching this exact schema:
                {
                  "mealTitle": "concise overall meal title",
                  "suggestedMealTag": "Breakfast or Lunch or Dinner or Snack",
                  "totalCalories": 650,
                  "proteinGrams": 32.0,
                  "carbsGrams": 75.0,
                  "fatGrams": 22.0,
                  "dishes": [
                    {
                      "name": "dish name",
                      "portion": "e.g., 1 plate / 200g / 1 cup",
                      "calories": 450,
                      "proteinGrams": 24.0,
                      "carbsGrams": 52.0,
                      "fatGrams": 15.0
                    }
                  ],
                  "nutritionNote": "one concise tip about macro balance"
                }
            """.trimIndent()

            val raw = executePrompt(listOf(GeminiPart(text = prompt), GeminiPart(inlineData = inlineData)))
            json.decodeFromString<AiFoodAnalysisResponse>(cleanJsonPayload(raw))
        }
    }

    suspend fun parseHealthScreenshot(uri: Uri): Result<AiHealthScreenshotResponse> =
        withContext(Dispatchers.IO) {
            runCatching {
                val inlineData = encodeUriToInlineData(uri, "image/jpeg")
                val prompt = """
                    Extract Samsung Health or wellness dashboard metrics visible in this screenshot, especially Stress score (0-100) and Energy Score (0-100), plus steps, sleep minutes, and resting heart rate if visible.
                    Use null for any metric not visible.
                    Return STRICT JSON:
                    {
                      "stressScore": 35,
                      "energyScore": 82,
                      "steps": null,
                      "sleepMinutes": null,
                      "restingHeartRateBpm": null,
                      "notes": "short summary of extracted values"
                    }
                """.trimIndent()

                val raw = executePrompt(listOf(GeminiPart(text = prompt), GeminiPart(inlineData = inlineData)))
                json.decodeFromString<AiHealthScreenshotResponse>(cleanJsonPayload(raw))
            }
        }

    suspend fun generateHealthAnalysis(contextSummary: String): Result<AiHealthAnalysisResponse> =
        withContext(Dispatchers.IO) {
            runCatching {
                val prompt = """
                    You are a personal wellness coach analyzing the last 7-14 days of Health Connect metrics and food logs.
                    User data:
                    $contextSummary

                    Return STRICT JSON matching this exact schema:
                    {
                      "title": "short headline",
                      "conditionSummary": "2-3 sentence summary of physical condition and overall trend",
                      "sleepConsistencyNote": "1-2 sentences on sleep duration and consistency",
                      "activityTrendNote": "1-2 sentences on steps, calories burned, and exercise trend",
                      "recommendations": [
                        "concrete actionable recommendation 1",
                        "concrete actionable recommendation 2",
                        "concrete actionable recommendation 3",
                        "concrete actionable recommendation 4"
                      ]
                    }
                    Provide 3 to 5 specific, actionable recommendations covering sleep schedule, recovery, activity targets, and nutrition balance. Do not give medical diagnoses.
                """.trimIndent()

                val raw = executePrompt(listOf(GeminiPart(text = prompt)))
                json.decodeFromString<AiHealthAnalysisResponse>(cleanJsonPayload(raw))
            }
        }

    suspend fun generateDailyBrief(crossModuleSummary: String): Result<AiDailyBriefResponse> =
        withContext(Dispatchers.IO) {
            runCatching {
                val prompt = """
                    You are a private executive lifestyle & financial command assistant.
                    Synthesize the user's recent Finance, Food, Health Connect, and Unread Communications data into a concise Daily Brief with 3 to 4 concrete cross-module action items.
                    Data:
                    $crossModuleSummary

                    Return STRICT JSON matching this exact schema:
                    {
                      "headline": "concise punchy daily headline",
                      "summary": "2-3 sentence synthesis connecting cashflow, nutrition/calorie balance, sleep/activity, and priorities",
                      "actionItems": [
                        "Action item 1",
                        "Action item 2",
                        "Action item 3"
                      ]
                    }
                """.trimIndent()

                val raw = executePrompt(listOf(GeminiPart(text = prompt)))
                json.decodeFromString<AiDailyBriefResponse>(cleanJsonPayload(raw))
            }
        }

    private suspend fun executePrompt(parts: List<GeminiPart>): String {
        val apiKey = securePrefsManager.getGeminiApiKey()
        if (apiKey.isBlank()) {
            error("Gemini API key is not configured. Add your API key in Settings first.")
        }
        val model = preferencesRepository.getSettingsOnce().geminiModel.trim()
        val request = GeminiGenerateRequest(
            contents = listOf(GeminiContent(parts = parts)),
            generationConfig = GeminiGenerationConfig(
                temperature = 0.2,
                responseMimeType = "application/json",
            ),
        )
        val response = try {
            apiService.generateContent(
                endpointUrl = GeminiApiService.resolveEndpointUrl(apiKey, model),
                apiKey = apiKey.trim(),
                request = request,
            )
        } catch (http: retrofit2.HttpException) {
            val detail = runCatching {
                val rawBody = http.response()?.errorBody()?.string().orEmpty()
                json.decodeFromString<GeminiGenerateResponse>(rawBody).error?.message
                    ?: rawBody.take(240)
            }.getOrNull().orEmpty()
            error(
                if (detail.isNotBlank()) "Gemini API HTTP ${http.code()}: $detail"
                else "Gemini API HTTP ${http.code()}",
            )
        }
        response.error?.let { err ->
            error("Gemini API error (${err.code ?: "?"}): ${err.message ?: "Unknown error"}")
        }
        val text = response.candidates.firstOrNull()?.content?.parts
            ?.mapNotNull { it.text }
            ?.joinToString("")
            .orEmpty()
        if (text.isBlank()) {
            error("Gemini returned an empty response. Check your model name and API quota.")
        }
        return text
    }

    private fun encodeUriToInlineData(uri: Uri, requestedMimeType: String): GeminiInlineData {
        val resolvedMime = context.contentResolver.getType(uri) ?: requestedMimeType
        if (resolvedMime.contains("pdf", ignoreCase = true)) {
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                ?: error("Could not read PDF file.")
            require(bytes.size <= MAX_PDF_BYTES) {
                "PDF exceeds 15 MB limit. Please upload a smaller statement or CSV."
            }
            return GeminiInlineData(
                mimeType = "application/pdf",
                data = Base64.encodeToString(bytes, Base64.NO_WRAP),
            )
        }

        // Compress image to max 1280px JPEG for fast, reliable multimodal upload
        val rawBytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: error("Could not read selected image.")
        val bitmap = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size)
            ?: error("Selected file is not a valid image.")
        val scaled = scaleBitmapIfNeeded(bitmap, maxDim = 1280)
        val out = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, 82, out)
        if (scaled !== bitmap) scaled.recycle()
        bitmap.recycle()
        return GeminiInlineData(
            mimeType = "image/jpeg",
            data = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP),
        )
    }

    private fun scaleBitmapIfNeeded(bitmap: Bitmap, maxDim: Int): Bitmap {
        val largest = max(bitmap.width, bitmap.height)
        if (largest <= maxDim) return bitmap
        val ratio = maxDim.toFloat() / largest.toFloat()
        val newW = (bitmap.width * ratio).toInt().coerceAtLeast(1)
        val newH = (bitmap.height * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, newW, newH, true)
    }

    private fun cleanJsonPayload(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.startsWith("```")) {
            return trimmed
                .removePrefix("```json")
                .removePrefix("```")
                .removeSuffix("```")
                .trim()
        }
        return trimmed
    }

    companion object {
        private const val MAX_PDF_BYTES = 15 * 1024 * 1024
    }
}
