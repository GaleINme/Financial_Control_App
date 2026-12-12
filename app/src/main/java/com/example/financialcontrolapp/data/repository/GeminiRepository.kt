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
import com.example.financialcontrolapp.data.remote.GeminiEndpointGateway
import com.example.financialcontrolapp.data.remote.GeminiGenerateRequest
import com.example.financialcontrolapp.data.remote.GeminiGenerateResponse
import com.example.financialcontrolapp.data.remote.GeminiGenerationConfig
import com.example.financialcontrolapp.data.remote.GeminiInlineData
import com.example.financialcontrolapp.data.remote.GeminiPart
import com.example.financialcontrolapp.data.remote.SecureHttpClientFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.io.ByteArrayOutputStream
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
        explicitNulls = false
    }

    @Volatile
    private var cachedGateway: Pair<Int, GeminiEndpointGateway>? = null

    private val apiService: GeminiApiService by lazy {
        val client = SecureHttpClientFactory.create(
            connectTimeoutSeconds = 30L,
            readTimeoutSeconds = 90L,
            writeTimeoutSeconds = 60L,
        )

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
        val apiKey = securePrefsManager.getGeminiApiKey().trim()
        if (apiKey.isBlank()) {
            error("Gemini API key is not configured. Add your API key in Settings first.")
        }
        val model = preferencesRepository.getSettingsOnce().geminiModel.trim()
        val request = GeminiGenerateRequest(
            contents = listOf(GeminiContent(parts = parts)),
            generationConfig = GeminiGenerationConfig(
                responseMimeType = "application/json",
            ),
        )
        val keyHash = apiKey.hashCode()
        val preferredGateway = cachedGateway?.takeIf { it.first == keyHash }?.second
        val gateways = GeminiApiService.candidateGateways(apiKey, preferredGateway)

        var response: GeminiGenerateResponse? = null
        var firstGatewayError: Pair<Int, String>? = null

        for ((index, gateway) in gateways.withIndex()) {
            try {
                response = apiService.generateContent(
                    endpointUrl = GeminiApiService.buildEndpointUrl(gateway, model),
                    apiKey = apiKey,
                    request = request,
                )
                cachedGateway = keyHash to gateway
                break
            } catch (http: retrofit2.HttpException) {
                val detail = extractHttpErrorDetail(http)
                val isMismatch = GeminiApiService.isGatewayMismatchError(http.code(), detail)
                if (isMismatch && index < gateways.lastIndex) {
                    if (firstGatewayError == null) {
                        firstGatewayError = http.code() to detail
                    }
                    continue
                }
                val (reportCode, reportDetail) = if (firstGatewayError != null && isMismatch) {
                    firstGatewayError
                } else {
                    http.code() to detail
                }
                val hint = if (firstGatewayError != null && isMismatch) {
                    " Verify that your key is enabled for the Gemini Developer API (Google AI Studio) or Vertex AI Express Mode."
                } else {
                    ""
                }
                error(
                    if (reportDetail.isNotBlank()) "Gemini API HTTP $reportCode: $reportDetail$hint"
                    else "Gemini API HTTP $reportCode$hint",
                )
            }
        }

        val resolvedResponse = response
            ?: error("Gemini request failed without a response.")
        resolvedResponse.error?.let { err ->
            error("Gemini API error (${err.code ?: "?"}): ${err.message ?: "Unknown error"}")
        }
        val text = resolvedResponse.candidates.firstOrNull()?.content?.parts
            ?.mapNotNull { it.text }
            ?.joinToString("")
            .orEmpty()
        if (text.isBlank()) {
            error("Gemini returned an empty response. Check your model name and API quota.")
        }
        return text
    }

    private fun extractHttpErrorDetail(http: retrofit2.HttpException): String {
        val rawBody = runCatching { http.response()?.errorBody()?.string().orEmpty() }.getOrDefault("")
        val parsedMessage = runCatching {
            json.decodeFromString<GeminiGenerateResponse>(rawBody).error?.message
        }.getOrNull()
        return parsedMessage?.takeIf { it.isNotBlank() } ?: rawBody.take(240)
    }

    private fun encodeUriToInlineData(uri: Uri, requestedMimeType: String): GeminiInlineData {
        val resolvedMime = context.contentResolver.getType(uri) ?: requestedMimeType
        if (resolvedMime.contains("pdf", ignoreCase = true)) {
            val bytes = readBoundedBytes(uri, MAX_PDF_BYTES)
            return GeminiInlineData(
                mimeType = "application/pdf",
                data = Base64.encodeToString(bytes, Base64.NO_WRAP),
            )
        }

        // Decode image bounds first and subsample so high-resolution photos never cause OOM
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, boundsOpts)
        } ?: error("Could not read selected image.")

        val sampleSize = calculateInSampleSize(
            width = boundsOpts.outWidth,
            height = boundsOpts.outHeight,
            maxDim = MAX_IMAGE_DIM,
        )
        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.RGB_565
        }
        val bitmap = context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)
        } ?: error("Selected file is not a valid image.")

        val scaled = scaleBitmapIfNeeded(bitmap, maxDim = MAX_IMAGE_DIM)
        val jpegBytes = try {
            val out = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, 82, out)
            out.toByteArray()
        } finally {
            if (scaled !== bitmap) scaled.recycle()
            bitmap.recycle()
        }
        return GeminiInlineData(
            mimeType = "image/jpeg",
            data = Base64.encodeToString(jpegBytes, Base64.NO_WRAP),
        )
    }

    private fun readBoundedBytes(uri: Uri, maxBytes: Int): ByteArray {
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(16 * 1024)
        var total = 0
        context.contentResolver.openInputStream(uri)?.use { input ->
            while (true) {
                val read = input.read(buffer)
                if (read <= 0) break
                total += read
                require(total <= maxBytes) {
                    "PDF exceeds 15 MB limit. Please upload a smaller statement or CSV."
                }
                out.write(buffer, 0, read)
            }
        } ?: error("Could not read PDF file.")
        return out.toByteArray()
    }

    private fun calculateInSampleSize(width: Int, height: Int, maxDim: Int): Int {
        if (width <= 0 || height <= 0) return 1
        var sampleSize = 1
        while ((width / sampleSize) > maxDim * 2 || (height / sampleSize) > maxDim * 2) {
            sampleSize *= 2
        }
        return sampleSize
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
        private const val MAX_IMAGE_DIM = 1280
    }
}
