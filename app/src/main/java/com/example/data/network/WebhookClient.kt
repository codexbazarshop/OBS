package com.example.data.network

import android.net.Uri
import com.example.data.model.ExportBundle
import com.example.data.model.WebhookPayload
import com.example.data.model.WebhookPingPayload
import com.squareup.moshi.Moshi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.util.concurrent.TimeUnit

data class WebhookResult(
    val success: Boolean,
    val statusCode: Int? = null,
    val message: String,
    val latencyMs: Long = 0L
)

class WebhookClient {

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    private val moshi: Moshi = Moshi.Builder().build()
    private val payloadAdapter = moshi.adapter(WebhookPayload::class.java)
    private val pingAdapter = moshi.adapter(WebhookPingPayload::class.java)
    private val exportAdapter = moshi.adapter(ExportBundle::class.java).indent("  ")

    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .writeTimeout(12, TimeUnit.SECONDS)
        .followRedirects(false)
        .followSslRedirects(false)
        .build()

    fun isValidHttpsUrl(rawUrl: String): Boolean {
        val trimmed = rawUrl.trim()
        if (!trimmed.startsWith("https://", ignoreCase = true)) return false
        val uri = runCatching { Uri.parse(trimmed) }.getOrNull() ?: return false
        val host = uri.host?.trim().orEmpty()
        return uri.scheme.equals("https", ignoreCase = true) && host.contains('.') && host.length >= 4
    }

    suspend fun postPayment(
        webhookUrl: String,
        apiKey: String,
        payload: WebhookPayload
    ): WebhookResult = withContext(Dispatchers.IO) {
        val trimmedUrl = webhookUrl.trim()
        if (!isValidHttpsUrl(trimmedUrl)) {
            return@withContext WebhookResult(
                success = false,
                message = "Invalid HTTPS webhook URL"
            )
        }
        val bodyJson = payloadAdapter.toJson(payload)
        executePost(trimmedUrl, apiKey.trim(), bodyJson)
    }

    suspend fun testConnection(
        webhookUrl: String,
        apiKey: String,
        projectName: String
    ): WebhookResult = withContext(Dispatchers.IO) {
        val trimmedUrl = webhookUrl.trim()
        if (!isValidHttpsUrl(trimmedUrl)) {
            return@withContext WebhookResult(
                success = false,
                message = "Webhook URL must start with https://"
            )
        }
        val pingJson = pingAdapter.toJson(
            WebhookPingPayload(
                projectName = projectName.ifBlank { "OBS Gateway" },
                timestamp = System.currentTimeMillis()
            )
        )
        executePost(trimmedUrl, apiKey.trim(), pingJson)
    }

    fun serializeExport(bundle: ExportBundle): String = exportAdapter.toJson(bundle)

    private fun executePost(url: String, apiKey: String, jsonBody: String): WebhookResult {
        val startMs = System.currentTimeMillis()
        val requestBuilder = Request.Builder()
            .url(url)
            .post(jsonBody.toRequestBody(jsonMediaType))
            .header("Content-Type", "application/json")
            .header("Accept", "application/json")
            .header("User-Agent", "OBS-Gateway-Android")

        if (apiKey.isNotEmpty()) {
            requestBuilder.header("x-api-key", apiKey)
        }

        return try {
            httpClient.newCall(requestBuilder.build()).execute().use { response ->
                val elapsed = (System.currentTimeMillis() - startMs).coerceAtLeast(1L)
                if (response.isSuccessful) {
                    WebhookResult(
                        success = true,
                        statusCode = response.code,
                        message = "HTTP ${response.code} OK (${elapsed}ms)",
                        latencyMs = elapsed
                    )
                } else {
                    WebhookResult(
                        success = false,
                        statusCode = response.code,
                        message = "HTTP ${response.code} ${response.message.ifBlank { "Error" }}",
                        latencyMs = elapsed
                    )
                }
            }
        } catch (e: IOException) {
            val elapsed = (System.currentTimeMillis() - startMs).coerceAtLeast(1L)
            WebhookResult(
                success = false,
                message = e.message?.take(90) ?: "Network error — queued offline",
                latencyMs = elapsed
            )
        } catch (e: IllegalArgumentException) {
            WebhookResult(
                success = false,
                message = "Malformed webhook URL"
            )
        }
    }
}
