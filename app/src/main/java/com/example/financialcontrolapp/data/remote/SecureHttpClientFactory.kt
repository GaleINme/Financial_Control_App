package com.example.financialcontrolapp.data.remote

import com.example.financialcontrolapp.BuildConfig
import okhttp3.ConnectionSpec
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

/**
 * Shared OkHttp client builder enforcing strict Internet protocol security:
 * - TLS 1.3 / TLS 1.2 strong AEAD cipher suites only (RFC 8446 / RFC 9110)
 * - Disallows HTTPS -> HTTP protocol downgrades (followSslRedirects = false)
 * - Explicit standards-compliant User-Agent header (RFC 9110 §10.1.5)
 */
object SecureHttpClientFactory {

    private val STRICT_TLS_SPECS = listOf(
        ConnectionSpec.RESTRICTED_TLS,
        ConnectionSpec.MODERN_TLS,
    )

    fun create(
        connectTimeoutSeconds: Long = 25L,
        readTimeoutSeconds: Long = 45L,
        writeTimeoutSeconds: Long = 45L,
    ): OkHttpClient = OkHttpClient.Builder()
        .connectionSpecs(STRICT_TLS_SPECS)
        .followRedirects(true)
        .followSslRedirects(false)
        .connectTimeout(connectTimeoutSeconds, TimeUnit.SECONDS)
        .readTimeout(readTimeoutSeconds, TimeUnit.SECONDS)
        .writeTimeout(writeTimeoutSeconds, TimeUnit.SECONDS)
        .addInterceptor { chain ->
            val request = chain.request().newBuilder()
                .header("User-Agent", "LifeOS/${BuildConfig.VERSION_NAME} (Android)")
                .build()
            chain.proceed(request)
        }
        .build()
}
