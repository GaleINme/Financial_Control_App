package com.example.financialcontrolapp.data.remote

import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface GeminiApiService {

    @POST("v1beta/models/{model}:generateContent")
    suspend fun generateContent(
        @Path("model") model: String,
        @Query("key") apiKey: String,
        @Body request: GeminiGenerateRequest,
    ): GeminiGenerateResponse

    companion object {
        const val BASE_URL = "https://generativelanguage.googleapis.com/"
    }
}
