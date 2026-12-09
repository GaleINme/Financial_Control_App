package com.example.financialcontrolapp.data.remote

import com.example.financialcontrolapp.data.preferences.UserSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GeminiApiServiceTest {

    @Test
    fun aqKeyDefaultsToAiStudioWithVertexFallback() {
        val gateways = GeminiApiService.candidateGateways("AQ.dummy-test-key")
        assertEquals(
            listOf(GeminiEndpointGateway.AI_STUDIO, GeminiEndpointGateway.VERTEX_EXPRESS),
            gateways,
        )
        assertEquals(
            "https://generativelanguage.googleapis.com/v1beta/models/gemini-4-hydrogen:generateContent",
            GeminiApiService.resolveEndpointUrl("AQ.dummy-test-key", "gemini-4-hydrogen"),
        )
    }

    @Test
    fun aqKeyRespectsCachedVertexPreferenceWithAiStudioFallback() {
        val gateways = GeminiApiService.candidateGateways(
            apiKey = "AQ.dummy-vertex-key",
            preferredGateway = GeminiEndpointGateway.VERTEX_EXPRESS,
        )
        assertEquals(
            listOf(GeminiEndpointGateway.VERTEX_EXPRESS, GeminiEndpointGateway.AI_STUDIO),
            gateways,
        )
    }

    @Test
    fun legacyKeyUsesAiStudioOnly() {
        val gateways = GeminiApiService.candidateGateways("AIzaDummyTestKey")
        assertEquals(listOf(GeminiEndpointGateway.AI_STUDIO), gateways)
    }

    @Test
    fun buildEndpointUrlSanitizesModelPrefix() {
        assertEquals(
            "https://generativelanguage.googleapis.com/v1beta/models/gemini-3.8-flash:generateContent",
            GeminiApiService.buildEndpointUrl(GeminiEndpointGateway.AI_STUDIO, " models/gemini-3.8-flash "),
        )
        assertEquals(
            "https://aiplatform.googleapis.com/v1/publishers/google/models/gemini-3.5-flash-lite:generateContent",
            GeminiApiService.buildEndpointUrl(GeminiEndpointGateway.VERTEX_EXPRESS, "models/gemini-3.5-flash-lite"),
        )
    }

    @Test
    fun detectsGatewayMismatchHttpErrors() {
        assertTrue(GeminiApiService.isGatewayMismatchError(403, "Requests to this API aiplatform.googleapis.com are blocked."))
        assertTrue(GeminiApiService.isGatewayMismatchError(401, "API keys are not supported by this API"))
        assertTrue(GeminiApiService.isGatewayMismatchError(400, "API key not valid. Please pass a valid API key."))
        assertFalse(GeminiApiService.isGatewayMismatchError(400, "Invalid JSON payload received."))
        assertFalse(GeminiApiService.isGatewayMismatchError(429, "Quota exceeded"))
        assertFalse(GeminiApiService.isGatewayMismatchError(500, "Internal error"))
    }

    @Test
    fun migratesDeprecatedGemini2ModelsToCurrentModels() {
        assertEquals("gemini-4-hydrogen", UserSettings.migrateDeprecatedModel(null))
        assertEquals("gemini-4-hydrogen", UserSettings.migrateDeprecatedModel("gemini-2.5-flash"))
        assertEquals("gemini-3.8-flash", UserSettings.migrateDeprecatedModel("gemini-2.5-pro"))
        assertEquals("gemini-3.5-flash-lite", UserSettings.migrateDeprecatedModel("gemini-2.0-flash"))
        assertEquals("gemini-4-carbon", UserSettings.migrateDeprecatedModel("gemini-4-carbon"))
    }
}
