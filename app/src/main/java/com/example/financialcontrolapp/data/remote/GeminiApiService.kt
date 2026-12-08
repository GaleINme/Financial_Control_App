package com.example.financialcontrolapp.data.remote

import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.Query
import retrofit2.http.Url

interface GeminiApiService {

    @POST
    suspend fun generateContent(
        @Url endpointUrl: String,
        @Query("key") apiKey: String,
        @Body request: GeminiGenerateRequest,
    ): GeminiGenerateResponse

    companion object {
        const val BASE_URL = "https://generativelanguage.googleapis.com/"

        fun resolveEndpointUrl(apiKey: String, model: String): String {
            val cleanModel = model.trim().removePrefix("models/")
            return if (apiKey.trim().startsWith("AQ.")) {
                "https://aiplatform.googleapis.com/v1/publishers/google/models/$cleanModel:generateContent"
            } else {
                "https://generativelanguage.googleapis.com/v1beta/models/$cleanModel:generateContent"
            }
        }
    }
}
