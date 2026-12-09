package com.example.financialcontrolapp.data.remote

import retrofit2.http.Body
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Url

enum class GeminiEndpointGateway {
    AI_STUDIO,
    VERTEX_EXPRESS,
}

interface GeminiApiService {

    @POST
    suspend fun generateContent(
        @Url endpointUrl: String,
        @Header("x-goog-api-key") apiKey: String,
        @Body request: GeminiGenerateRequest,
    ): GeminiGenerateResponse

    companion object {
        const val BASE_URL = "https://generativelanguage.googleapis.com/"

        fun buildEndpointUrl(gateway: GeminiEndpointGateway, model: String): String {
            val cleanModel = model.trim().removePrefix("models/")
            return when (gateway) {
                GeminiEndpointGateway.AI_STUDIO ->
                    "https://generativelanguage.googleapis.com/v1beta/models/$cleanModel:generateContent"
                GeminiEndpointGateway.VERTEX_EXPRESS ->
                    "https://aiplatform.googleapis.com/v1/publishers/google/models/$cleanModel:generateContent"
            }
        }

        /**
         * Google issues `AQ.`-prefixed Authorization keys for both Google AI Studio
         * (Gemini Developer API) and Vertex AI Express Mode. Default to Google AI Studio
         * first and allow falling back to Vertex Express for `AQ.` keys when needed.
         */
        fun candidateGateways(
            apiKey: String,
            preferredGateway: GeminiEndpointGateway? = null,
        ): List<GeminiEndpointGateway> {
            val cleanedKey = apiKey.trim()
            if (!cleanedKey.startsWith("AQ.")) {
                return listOf(GeminiEndpointGateway.AI_STUDIO)
            }
            return when (preferredGateway) {
                GeminiEndpointGateway.VERTEX_EXPRESS -> listOf(
                    GeminiEndpointGateway.VERTEX_EXPRESS,
                    GeminiEndpointGateway.AI_STUDIO,
                )
                else -> listOf(
                    GeminiEndpointGateway.AI_STUDIO,
                    GeminiEndpointGateway.VERTEX_EXPRESS,
                )
            }
        }

        fun resolveEndpointUrl(apiKey: String, model: String): String =
            buildEndpointUrl(candidateGateways(apiKey).first(), model)

        fun isGatewayMismatchError(httpCode: Int, detail: String): Boolean =
            when (httpCode) {
                401, 403 -> true
                400 -> detail.contains("API_KEY_INVALID", ignoreCase = true) ||
                    detail.contains("API key not valid", ignoreCase = true)
                else -> false
            }
    }
}
