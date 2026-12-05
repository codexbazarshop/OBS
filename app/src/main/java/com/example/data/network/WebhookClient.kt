package com.example.data.network

import android.net.Uri
import com.example.data.model.ExportBundle
import com.example.data.model.WebhookPayload
import com.example.data.model.WebhookPingPayload
import com.example.data.model.WebhookStatusSyncPayload
import com.squareup.moshi.Moshi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.Locale
import java.util.concurrent.TimeUnit

data class WebhookResult(
    val success: Boolean,
    val statusCode: Int? = null,
    val message: String,
    val latencyMs: Long = 0L,
    val alreadyUsedOnServer: Boolean = false
)

data class ClaimSyncHttpResult(
    val success: Boolean,
    val supported: Boolean = true,
    val statusCode: Int? = null,
    val usedTrxIds: Set<String> = emptySet(),
    val message: String = ""
)

class WebhookClient {

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    private val moshi: Moshi = Moshi.Builder().build()
    private val payloadAdapter = moshi.adapter(WebhookPayload::class.java)
    private val pingAdapter = moshi.adapter(WebhookPingPayload::class.java)
    private val statusSyncAdapter = moshi.adapter(WebhookStatusSyncPayload::class.java)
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
        executePost(trimmedUrl, apiKey.trim(), bodyJson, parseSingleUsedFlag = true)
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
        executePost(trimmedUrl, apiKey.trim(), pingJson, parseSingleUsedFlag = false)
    }

    /**
     * Queries the connected website's same HTTPS webhook with `event = "sync_status"`
     * and the list of currently unclaimed local TrxIDs so OBS automatically flips any
     * transactions already redeemed on the website to `Used / Claimed`.
     *
     * Supports multiple flexible JSON response formats:
     * 1) {"ok": true, "usedTrxIds": ["CG74K92MP1", ...]} (also `claimedTrxIds` / `used_trx_ids`)
     * 2) {"ok": true, "statuses": {"CG74K92MP1": true, "73AB12CD": "used"}}
     * 3) {"ok": true, "payments": [{"trxId": "CG74K92MP1", "isUsed": true}]} (also `records` / `data`)
     */
    suspend fun syncClaimedStatuses(
        webhookUrl: String,
        apiKey: String,
        projectName: String,
        trxIds: List<String>
    ): ClaimSyncHttpResult = withContext(Dispatchers.IO) {
        val trimmedUrl = webhookUrl.trim()
        if (!isValidHttpsUrl(trimmedUrl)) {
            return@withContext ClaimSyncHttpResult(
                success = false,
                message = "Invalid HTTPS webhook URL"
            )
        }
        val normalized = trxIds
            .map { it.trim().uppercase(Locale.ROOT) }
            .filter { it.isNotEmpty() && it != "N/A" }
            .distinct()
            .take(200)

        if (normalized.isEmpty()) {
            return@withContext ClaimSyncHttpResult(success = true, supported = true)
        }

        val reqJson = statusSyncAdapter.toJson(
            WebhookStatusSyncPayload(
                projectName = projectName.ifBlank { "OBS Gateway" },
                trxIds = normalized,
                timestamp = System.currentTimeMillis()
            )
        )

        val requestBuilder = Request.Builder()
            .url(trimmedUrl)
            .post(reqJson.toRequestBody(jsonMediaType))
            .header("Content-Type", "application/json")
            .header("Accept", "application/json")
            .header("User-Agent", "OBS-Gateway-Android")

        val cleanKey = apiKey.trim()
        if (cleanKey.isNotEmpty()) {
            requestBuilder.header("x-api-key", cleanKey)
        }

        return@withContext try {
            httpClient.newCall(requestBuilder.build()).execute().use { response ->
                val rawBody = response.body?.string().orEmpty().trim()
                if (!response.isSuccessful) {
                    val unsupported = response.code in listOf(400, 404, 405, 501)
                    return@use ClaimSyncHttpResult(
                        success = false,
                        supported = !unsupported,
                        statusCode = response.code,
                        message = "HTTP ${response.code} ${response.message.ifBlank { "Error" }}"
                    )
                }
                parseClaimSyncResponse(rawBody, response.code)
            }
        } catch (e: IOException) {
            ClaimSyncHttpResult(
                success = false,
                message = e.message?.take(80) ?: "Network error while checking status"
            )
        } catch (e: IllegalArgumentException) {
            ClaimSyncHttpResult(
                success = false,
                message = "Malformed webhook URL"
            )
        }
    }

    fun serializeExport(bundle: ExportBundle): String = exportAdapter.toJson(bundle)

    private fun executePost(
        url: String,
        apiKey: String,
        jsonBody: String,
        parseSingleUsedFlag: Boolean
    ): WebhookResult {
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
                val bodyText = if (parseSingleUsedFlag && response.isSuccessful) {
                    runCatching { response.body?.string().orEmpty() }.getOrDefault("")
                } else {
                    ""
                }
                if (response.isSuccessful) {
                    val alreadyUsed = parseSingleUsedFlag && detectUsedFlagInObject(bodyText)
                    WebhookResult(
                        success = true,
                        statusCode = response.code,
                        message = "HTTP ${response.code} OK (${elapsed}ms)",
                        latencyMs = elapsed,
                        alreadyUsedOnServer = alreadyUsed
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

    private fun detectUsedFlagInObject(rawJson: String): Boolean {
        if (rawJson.isBlank() || !rawJson.trimStart().startsWith("{")) return false
        return runCatching {
            val obj = JSONObject(rawJson)
            isJsonRecordMarkedUsed(obj) ||
                (obj.optJSONObject("payment")?.let { isJsonRecordMarkedUsed(it) } == true) ||
                (obj.optJSONObject("data")?.let { isJsonRecordMarkedUsed(it) } == true)
        }.getOrDefault(false)
    }

    private fun parseClaimSyncResponse(rawBody: String, statusCode: Int): ClaimSyncHttpResult {
        if (rawBody.isBlank()) {
            return ClaimSyncHttpResult(
                success = true,
                supported = false,
                statusCode = statusCode,
                message = "Website returned empty body — add sync_status handler"
            )
        }
        return runCatching {
            val used = linkedSetOf<String>()
            var recognizedSchema = false

            if (rawBody.startsWith("[")) {
                recognizedSchema = true
                collectFromArray(JSONArray(rawBody), used)
            } else if (rawBody.startsWith("{")) {
                val root = JSONObject(rawBody)

                // Shape 1: string arrays — usedTrxIds / claimedTrxIds / used_trx_ids / claimed_trx_ids
                for (key in listOf("usedTrxIds", "claimedTrxIds", "used_trx_ids", "claimed_trx_ids")) {
                    val arr = root.optJSONArray(key)
                    if (arr != null) {
                        recognizedSchema = true
                        for (i in 0 until arr.length()) {
                            val token = arr.optString(i, "").trim().uppercase(Locale.ROOT)
                            if (token.isNotEmpty() && token != "NULL") used.add(token)
                        }
                    }
                }

                // Shape 2: key-value map — statuses / results
                for (key in listOf("statuses", "trxStatuses", "claimed")) {
                    val map = root.optJSONObject(key)
                    if (map != null) {
                        recognizedSchema = true
                        val keys = map.keys()
                        while (keys.hasNext()) {
                            val trx = keys.next()
                            val value = map.opt(trx)
                            val marked = when (value) {
                                is Boolean -> value
                                is Number -> value.toInt() == 1
                                is String -> isUsedStatusWord(value)
                                is JSONObject -> isJsonRecordMarkedUsed(value)
                                else -> false
                            }
                            if (marked) {
                                val clean = trx.trim().uppercase(Locale.ROOT)
                                if (clean.isNotEmpty()) used.add(clean)
                            }
                        }
                    }
                }

                // Shape 3: array of payment objects — payments / records / items / data
                for (key in listOf("payments", "records", "items", "data")) {
                    val arr = root.optJSONArray(key)
                    if (arr != null) {
                        recognizedSchema = true
                        collectFromArray(arr, used)
                    }
                }
            }

            ClaimSyncHttpResult(
                success = true,
                supported = recognizedSchema,
                statusCode = statusCode,
                usedTrxIds = used,
                message = if (recognizedSchema) {
                    "HTTP $statusCode OK"
                } else {
                    "Website webhook hasn't enabled sync_status yet"
                }
            )
        }.getOrElse {
            ClaimSyncHttpResult(
                success = true,
                supported = false,
                statusCode = statusCode,
                message = "Website returned non-JSON response for sync_status"
            )
        }
    }

    private fun collectFromArray(arr: JSONArray, out: MutableSet<String>) {
        for (i in 0 until arr.length()) {
            val item = arr.opt(i)
            when (item) {
                is String -> {
                    val clean = item.trim().uppercase(Locale.ROOT)
                    if (clean.isNotEmpty()) out.add(clean)
                }
                is JSONObject -> {
                    if (isJsonRecordMarkedUsed(item)) {
                        val rawTrx = item.optString("trxId")
                            .ifBlank { item.optString("trx_id") }
                            .ifBlank { item.optString("txnId") }
                            .ifBlank { item.optString("transactionId") }
                            .trim()
                            .uppercase(Locale.ROOT)
                        if (rawTrx.isNotEmpty()) out.add(rawTrx)
                    }
                }
            }
        }
    }

    private fun isJsonRecordMarkedUsed(obj: JSONObject): Boolean {
        if (obj.optBoolean("isUsed", false)) return true
        if (obj.optBoolean("is_used", false)) return true
        if (obj.optBoolean("used", false)) return true
        if (obj.optBoolean("claimed", false)) return true
        if (obj.optBoolean("isClaimed", false)) return true
        if (obj.optInt("isUsed", 0) == 1 || obj.optInt("is_used", 0) == 1) return true
        val status = obj.optString("status", "")
        if (status.isNotBlank() && isUsedStatusWord(status)) return true
        return false
    }

    private fun isUsedStatusWord(raw: String): Boolean {
        val word = raw.trim().lowercase(Locale.ROOT)
        return word in setOf("used", "claimed", "verified", "completed", "paid", "approved", "redeemed", "true", "1")
    }
}
