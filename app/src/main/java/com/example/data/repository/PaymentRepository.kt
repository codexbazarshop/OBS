package com.example.data.repository

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.provider.Telephony
import com.example.data.local.DeviceSmsReader
import com.example.data.local.GatewayPreferences
import com.example.data.local.PaymentSmsDao
import com.example.data.local.PaymentSmsEntity
import com.example.data.model.AppIconVariant
import com.example.data.model.AppThemeColor
import com.example.data.model.BackgroundAnimStyle
import com.example.data.model.CustomBgMediaType
import com.example.data.model.DeviceSmsThread
import com.example.data.model.ExportBundle
import com.example.data.model.ExportLogItem
import com.example.data.model.GatewayConfig
import com.example.data.model.PaymentProvider
import com.example.data.model.SimSlot
import com.example.data.model.SmsSource
import com.example.data.model.SyncStatus
import com.example.data.model.WebhookPayload
import com.example.data.network.WebhookClient
import com.example.data.network.WebhookResult
import com.example.data.parser.SmsPaymentParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.random.Random

sealed interface SaveSmsOutcome {
    data class Saved(val entity: PaymentSmsEntity, val syncResult: WebhookResult?) : SaveSmsOutcome
    data class DuplicateBlocked(val trxId: String) : SaveSmsOutcome
    data class Ignored(val reason: String) : SaveSmsOutcome
}

sealed interface VerifyTrxOutcome {
    data class ValidUnused(val record: PaymentSmsEntity) : VerifyTrxOutcome
    data class NewlyMarkedUsed(val record: PaymentSmsEntity) : VerifyTrxOutcome
    data class AlreadyUsedBlocked(val record: PaymentSmsEntity) : VerifyTrxOutcome
    data class NotFound(val queryTrxId: String, val providerFilter: PaymentProvider?) : VerifyTrxOutcome
}

data class RetryBatchSummary(
    val attempted: Int,
    val succeeded: Int,
    val failed: Int
)

data class ClaimSyncOutcome(
    val attempted: Boolean,
    val checkedCount: Int = 0,
    val newlyClaimedCount: Int = 0,
    val supported: Boolean = true,
    val message: String = ""
)

class PaymentRepository(
    private val context: Context,
    private val dao: PaymentSmsDao,
    private val preferences: GatewayPreferences,
    private val webhookClient: WebhookClient
) {
    val allPaymentsFlow: Flow<List<PaymentSmsEntity>> = dao.observeAll()
    val configFlow: Flow<GatewayConfig> = preferences.configFlow
    val manualModeBypassFlow: Flow<Boolean> = preferences.manualModeBypassFlow

    fun isValidWebhookUrl(url: String): Boolean = webhookClient.isValidHttpsUrl(url)

    suspend fun getConfigSnapshot(): GatewayConfig = preferences.getConfigSnapshot()

    suspend fun saveGatewayConnection(
        projectName: String,
        webhookUrl: String,
        secretApiKey: String,
        simSlot: SimSlot,
        enableBkash: Boolean,
        enableNagad: Boolean,
        enableRocket: Boolean,
        enableAllSms: Boolean
    ) {
        preferences.saveGatewayConnection(
            projectName = projectName,
            webhookUrl = webhookUrl,
            secretApiKey = secretApiKey,
            simSlot = simSlot,
            enableBkash = enableBkash,
            enableNagad = enableNagad,
            enableRocket = enableRocket,
            enableAllSms = enableAllSms
        )
    }

    suspend fun updateApiCredentials(projectName: String, webhookUrl: String, secretApiKey: String) {
        preferences.updateApiCredentials(projectName, webhookUrl, secretApiKey)
    }

    suspend fun setOnline(online: Boolean) = preferences.setOnline(online)
    suspend fun setAutoForward(enabled: Boolean) = preferences.setAutoForward(enabled)
    suspend fun setAutoSyncUsedStatus(enabled: Boolean) = preferences.setAutoSyncUsedStatus(enabled)
    suspend fun setDuplicateTrxLock(enabled: Boolean) = preferences.setDuplicateTrxLock(enabled)
    suspend fun setSimSlot(slot: SimSlot) = preferences.setSimSlot(slot)
    suspend fun setProviderEnabled(
        bkash: Boolean? = null,
        nagad: Boolean? = null,
        rocket: Boolean? = null,
        allSms: Boolean? = null
    ) = preferences.setProviderEnabled(bkash, nagad, rocket, allSms)

    suspend fun getManualModeBypassSnapshot(): Boolean = preferences.getManualModeBypassSnapshot()

    suspend fun setManualModeBypass(bypass: Boolean) = preferences.setManualModeBypass(bypass)
    suspend fun setThemeColor(color: AppThemeColor) = preferences.setThemeColor(color)
    suspend fun setIconColor(icon: AppIconVariant) = preferences.setIconColor(icon)
    suspend fun setCustomPalette(enabled: Boolean, isLight: Boolean, colorsHex: List<Long>) =
        preferences.setCustomPalette(enabled, isLight, colorsHex)
    suspend fun setBackgroundAnim(style: BackgroundAnimStyle) = preferences.setBackgroundAnim(style)
    suspend fun setCustomLogoPath(path: String) = preferences.setCustomLogoPath(path)
    suspend fun setCustomBackgroundMedia(path: String, type: CustomBgMediaType) =
        preferences.setCustomBackgroundMedia(path, type)
    suspend fun setCustomBgDim(dim: Float) = preferences.setCustomBgDim(dim)
    suspend fun disconnectGateway() = preferences.disconnectGateway()

    suspend fun loadDeviceSmsThreads(maxMessages: Int = 600): List<DeviceSmsThread> =
        DeviceSmsReader.loadThreads(context, maxMessages)

    suspend fun importDeviceSmsMessage(
        sender: String,
        rawBody: String,
        timestamp: Long,
        simLabel: String?,
        forwardNow: Boolean
    ): SaveSmsOutcome = withContext(Dispatchers.IO) {
        val parsed = SmsPaymentParser.parse(sender, rawBody, allowFallbackTrx = true)
        if (parsed.amount <= 0.0) {
            return@withContext SaveSmsOutcome.Ignored("No Taka amount detected in this SMS")
        }
        if (dao.existsExactMessage(parsed.sender, rawBody.trim(), timestamp)) {
            return@withContext SaveSmsOutcome.DuplicateBlocked(parsed.trxId)
        }
        persistAndOptionallyForward(
            provider = parsed.provider,
            amount = parsed.amount,
            trxId = parsed.trxId,
            sender = parsed.sender,
            rawSms = rawBody.trim(),
            timestamp = timestamp,
            simSlot = simLabel ?: "SIM Inbox",
            source = SmsSource.SIM_SMS,
            forwardNow = forwardNow
        )
    }

    suspend fun testConnection(webhookUrl: String, apiKey: String, projectName: String): WebhookResult {
        if (!hasActiveNetwork()) {
            return WebhookResult(success = false, message = "Device is offline — check internet connection")
        }
        return webhookClient.testConnection(webhookUrl, apiKey, projectName)
    }

    /**
     * Handles an incoming live SMS captured by SmsPaymentReceiver.
     */
    suspend fun ingestIncomingSimSms(
        sender: String,
        body: String,
        timestamp: Long,
        detectedSimSlot: SimSlot
    ): SaveSmsOutcome = withContext(Dispatchers.IO) {
        val config = preferences.getConfigSnapshot()
        if (config.simSlot != SimSlot.ANY && detectedSimSlot != SimSlot.ANY && config.simSlot != detectedSimSlot) {
            return@withContext SaveSmsOutcome.Ignored("Filtered out by SIM slot setting")
        }

        val parsed = SmsPaymentParser.parse(sender = sender, rawBody = body, allowFallbackTrx = true)
        if (!config.isProviderEnabled(parsed.provider)) {
            return@withContext SaveSmsOutcome.Ignored("${parsed.provider.displayName} reader is OFF")
        }

        // Only auto-capture SMS that look like payment alerts unless "All SMS" is on and has an amount
        if (!parsed.isPaymentMatch) {
            if (!(config.enableAllSms && parsed.amount > 0.0)) {
                return@withContext SaveSmsOutcome.Ignored("Non-payment SMS skipped")
            }
        }

        if (dao.existsExactMessage(parsed.sender, body.trim(), timestamp)) {
            return@withContext SaveSmsOutcome.DuplicateBlocked(parsed.trxId)
        }

        persistAndOptionallyForward(
            provider = parsed.provider,
            amount = parsed.amount,
            trxId = parsed.trxId,
            sender = parsed.sender,
            rawSms = body.trim(),
            timestamp = timestamp,
            simSlot = detectedSimSlot.label,
            source = SmsSource.SIM_SMS,
            forwardNow = config.isOnline && config.autoForward
        )
    }

    /**
     * Reads recent SMS from the Android SIM Inbox when READ_SMS permission is granted.
     */
    suspend fun scanSimInbox(limit: Int = 80): Int = withContext(Dispatchers.IO) {
        val config = preferences.getConfigSnapshot()
        var imported = 0
        val projection = arrayOf(
            Telephony.Sms.ADDRESS,
            Telephony.Sms.BODY,
            Telephony.Sms.DATE
        )
        val sortOrder = "${Telephony.Sms.DATE} DESC"
        runCatching {
            context.contentResolver.query(
                Telephony.Sms.Inbox.CONTENT_URI,
                projection,
                null,
                null,
                sortOrder
            )?.use { cursor ->
                val addrIdx = cursor.getColumnIndex(Telephony.Sms.ADDRESS)
                val bodyIdx = cursor.getColumnIndex(Telephony.Sms.BODY)
                val dateIdx = cursor.getColumnIndex(Telephony.Sms.DATE)
                var checked = 0
                while (cursor.moveToNext() && checked < limit) {
                    checked++
                    val addr = if (addrIdx >= 0) cursor.getString(addrIdx).orEmpty() else ""
                    val body = if (bodyIdx >= 0) cursor.getString(bodyIdx).orEmpty() else ""
                    val date = if (dateIdx >= 0) cursor.getLong(dateIdx) else System.currentTimeMillis()
                    val parsed = SmsPaymentParser.parse(addr, body, allowFallbackTrx = false)
                    if (!parsed.isPaymentMatch || parsed.trxId.isBlank()) continue
                    if (!config.isProviderEnabled(parsed.provider)) continue
                    if (dao.existsExactMessage(parsed.sender, body.trim(), date)) continue

                    val outcome = persistAndOptionallyForward(
                        provider = parsed.provider,
                        amount = parsed.amount,
                        trxId = parsed.trxId,
                        sender = parsed.sender,
                        rawSms = body.trim(),
                        timestamp = date,
                        simSlot = "SIM Inbox",
                        source = SmsSource.SIM_SMS,
                        forwardNow = false // Queue quietly without flooding historical webhooks
                    )
                    if (outcome is SaveSmsOutcome.Saved) imported++
                }
            }
        }
        imported
    }

    suspend fun addRawManualSms(
        sender: String,
        rawSms: String,
        shouldForward: Boolean
    ): SaveSmsOutcome = withContext(Dispatchers.IO) {
        val parsed = SmsPaymentParser.parse(sender, rawSms, allowFallbackTrx = true)
        if (parsed.amount <= 0.0) {
            return@withContext SaveSmsOutcome.Ignored("Could not detect a valid Taka amount in the SMS")
        }
        persistAndOptionallyForward(
            provider = parsed.provider,
            amount = parsed.amount,
            trxId = parsed.trxId,
            sender = parsed.sender,
            rawSms = rawSms.trim(),
            timestamp = System.currentTimeMillis(),
            simSlot = "Manual",
            source = SmsSource.MANUAL,
            forwardNow = shouldForward
        )
    }

    suspend fun addStructuredManualSms(
        provider: PaymentProvider,
        amount: Double,
        trxId: String,
        sender: String,
        rawSms: String?,
        shouldForward: Boolean
    ): SaveSmsOutcome = withContext(Dispatchers.IO) {
        val cleanTrx = trxId.trim().uppercase(Locale.ROOT)
        val cleanSender = sender.trim().ifEmpty { provider.defaultSender }
        val builtRaw = rawSms?.trim().orEmpty().ifEmpty {
            when (provider) {
                PaymentProvider.BKASH -> "You have received Tk ${"%.2f".format(Locale.US, amount)} from $cleanSender. Fee Tk 0.00. TrxID $cleanTrx"
                PaymentProvider.NAGAD -> "Money Received. Amount: Tk ${"%.2f".format(Locale.US, amount)} Sender: $cleanSender TxnID: $cleanTrx"
                PaymentProvider.ROCKET -> "Cash-In from $cleanSender Tk${"%.2f".format(Locale.US, amount)} success. TxnId: $cleanTrx"
                PaymentProvider.OTHER -> "Account credited with BDT ${"%.2f".format(Locale.US, amount)} from $cleanSender. Ref: $cleanTrx"
            }
        }
        persistAndOptionallyForward(
            provider = provider,
            amount = amount,
            trxId = cleanTrx,
            sender = cleanSender,
            rawSms = builtRaw,
            timestamp = System.currentTimeMillis(),
            simSlot = "Manual",
            source = SmsSource.MANUAL,
            forwardNow = shouldForward
        )
    }

    /**
     * Explicit user-triggered Demo / Sample SMS Injector requested in Settings.
     */
    suspend fun injectSamplePayment(provider: PaymentProvider? = null): SaveSmsOutcome =
        withContext(Dispatchers.IO) {
            val chosen = provider ?: PaymentProvider.entries[Random.nextInt(PaymentProvider.entries.size)]
            val randomAmounts = listOf(500.0, 1200.0, 1550.0, 2500.0, 3200.0, 4800.0, 6500.0, 8000.0)
            val amount = randomAmounts[Random.nextInt(randomAmounts.size)]
            val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
            val randomTrx = when (chosen) {
                PaymentProvider.BKASH -> "CG" + (1..8).map { chars[Random.nextInt(chars.length)] }.joinToString("")
                PaymentProvider.NAGAD -> "73" + (1..6).map { chars[Random.nextInt(chars.length)] }.joinToString("")
                PaymentProvider.ROCKET -> (1..10).map { Random.nextInt(0, 10) }.joinToString("")
                PaymentProvider.OTHER -> "BNK" + (1..7).map { chars[Random.nextInt(chars.length)] }.joinToString("")
            }
            val phone = "01" + listOf("7", "8", "9", "6", "3").random() +
                (1..8).map { Random.nextInt(0, 10) }.joinToString("")
            val rawSms = when (chosen) {
                PaymentProvider.BKASH ->
                    "You have received Tk ${"%,.2f".format(Locale.US, amount)} from $phone. Fee Tk 0.00. Balance Tk 28,450.00. TrxID $randomTrx at ${formatShortTime()}"
                PaymentProvider.NAGAD ->
                    "Money Received. Amount: Tk ${"%,.2f".format(Locale.US, amount)} Sender: $phone Ref: N/A TxnID: $randomTrx"
                PaymentProvider.ROCKET ->
                    "Cash-In from $phone Tk${"%,.2f".format(Locale.US, amount)} Comm:Tk0.00 Your A/C Balance: Tk19,200.00 TxnId: $randomTrx"
                PaymentProvider.OTHER ->
                    "Your A/C credited by BDT ${"%,.2f".format(Locale.US, amount)} via NPSB transfer from $phone. Ref: $randomTrx"
            }
            val parsed = SmsPaymentParser.parse(chosen.defaultSender, rawSms, allowFallbackTrx = true)
            val config = preferences.getConfigSnapshot()
            persistAndOptionallyForward(
                provider = parsed.provider,
                amount = parsed.amount,
                trxId = parsed.trxId,
                sender = parsed.sender,
                rawSms = rawSms,
                timestamp = System.currentTimeMillis(),
                simSlot = "SIM 1",
                source = SmsSource.SAMPLE,
                forwardNow = config.isOnline && config.autoForward && config.webhookUrl.isNotBlank()
            )
        }

    suspend fun retrySingleSync(id: Long): WebhookResult = withContext(Dispatchers.IO) {
        val entity = dao.findById(id) ?: return@withContext WebhookResult(false, message = "Record not found")
        val config = preferences.getConfigSnapshot()
        if (!config.isOnline) {
            return@withContext WebhookResult(false, message = "Gateway is switched Offline")
        }
        if (!hasActiveNetwork()) {
            val result = WebhookResult(false, message = "Offline — retained in SQLite queue")
            dao.updateSyncStatus(entity.id, SyncStatus.FAILED.code, result.message, entity.retryCount + 1)
            return@withContext result
        }
        sendEntityToWebhook(entity, config)
    }

    suspend fun retryFailedQueue(): RetryBatchSummary = withContext(Dispatchers.IO) {
        val config = preferences.getConfigSnapshot()
        val queue = dao.getUnsentQueue()
        if (queue.isEmpty()) return@withContext RetryBatchSummary(0, 0, 0)
        if (!config.isOnline || !hasActiveNetwork()) {
            return@withContext RetryBatchSummary(queue.size, 0, queue.size)
        }

        var succeeded = 0
        var failed = 0
        for (item in queue) {
            val res = sendEntityToWebhook(item, config)
            if (res.success) succeeded++ else failed++
        }
        RetryBatchSummary(queue.size, succeeded, failed)
    }

    suspend fun verifyTrxId(
        rawTrxId: String,
        providerFilter: PaymentProvider?,
        markAsUsed: Boolean
    ): VerifyTrxOutcome = withContext(Dispatchers.IO) {
        val cleanTrx = rawTrxId.trim().uppercase(Locale.ROOT)
        val record = if (providerFilter != null) {
            dao.findByTrxIdAndProvider(cleanTrx, providerFilter.code)
        } else {
            dao.findByTrxId(cleanTrx)
        } ?: return@withContext VerifyTrxOutcome.NotFound(cleanTrx, providerFilter)

        if (record.isUsed) {
            return@withContext VerifyTrxOutcome.AlreadyUsedBlocked(record)
        }

        if (!markAsUsed) {
            return@withContext VerifyTrxOutcome.ValidUnused(record)
        }

        val now = System.currentTimeMillis()
        val updatedRows = dao.markUsedAtomic(record.id, now)
        val refreshed = dao.findById(record.id) ?: record.copy(isUsed = true, usedAt = now)
        if (updatedRows > 0) {
            // Also notify webhook silently if online & configured so backend receives isUsed=true state
            val config = preferences.getConfigSnapshot()
            if (config.isOnline && config.autoForward && hasActiveNetwork() && webhookClient.isValidHttpsUrl(config.webhookUrl)) {
                runCatching { sendEntityToWebhook(refreshed, config) }
            }
            VerifyTrxOutcome.NewlyMarkedUsed(refreshed)
        } else {
            VerifyTrxOutcome.AlreadyUsedBlocked(refreshed)
        }
    }

    suspend fun markRecordUsedById(id: Long): Boolean = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val updated = dao.markUsedAtomic(id, now) > 0
        if (updated) {
            val config = preferences.getConfigSnapshot()
            val refreshed = dao.findById(id)
            if (refreshed != null && config.isOnline && config.autoForward && hasActiveNetwork() &&
                webhookClient.isValidHttpsUrl(config.webhookUrl)
            ) {
                runCatching { sendEntityToWebhook(refreshed, config) }
            }
        }
        updated
    }

    /**
     * Asks the connected website webhook (`event = "sync_status"`) which of OBS's
     * currently unused/unclaimed TrxIDs have already been used/claimed by customers,
     * and atomically flips them to `isUsed = true` in local Room SQLite.
     */
    suspend fun syncClaimedStatusFromServer(): ClaimSyncOutcome = withContext(Dispatchers.IO) {
        val config = preferences.getConfigSnapshot()
        if (!config.isConfigured || !webhookClient.isValidHttpsUrl(config.webhookUrl)) {
            return@withContext ClaimSyncOutcome(
                attempted = false,
                message = "Webhook URL is not configured"
            )
        }
        if (!hasActiveNetwork()) {
            return@withContext ClaimSyncOutcome(
                attempted = false,
                message = "Device is offline"
            )
        }
        val unusedTrx = dao.getUnusedTrxIds(limit = 200)
            .map { it.trim().uppercase(Locale.ROOT) }
            .filter { it.isNotEmpty() && it != "N/A" }
            .distinct()

        if (unusedTrx.isEmpty()) {
            return@withContext ClaimSyncOutcome(
                attempted = false,
                checkedCount = 0,
                newlyClaimedCount = 0,
                supported = true,
                message = "All payments are already claimed"
            )
        }

        val http = webhookClient.syncClaimedStatuses(
            webhookUrl = config.webhookUrl,
            apiKey = config.secretApiKey,
            projectName = config.projectName,
            trxIds = unusedTrx
        )

        if (!http.success) {
            return@withContext ClaimSyncOutcome(
                attempted = true,
                checkedCount = unusedTrx.size,
                supported = http.supported,
                message = http.message
            )
        }

        if (!http.supported) {
            return@withContext ClaimSyncOutcome(
                attempted = true,
                checkedCount = unusedTrx.size,
                supported = false,
                message = http.message
            )
        }

        val usedList = http.usedTrxIds.toList()
        val updatedCount = if (usedList.isNotEmpty()) {
            dao.markManyUsedByTrxIds(
                upperTrxIds = usedList,
                usedAt = System.currentTimeMillis()
            )
        } else {
            0
        }

        ClaimSyncOutcome(
            attempted = true,
            checkedCount = unusedTrx.size,
            newlyClaimedCount = updatedCount,
            supported = true,
            message = if (updatedCount > 0) {
                "Auto-claimed $updatedCount payment${if (updatedCount == 1) "" else "s"} from website"
            } else {
                "Checked ${unusedTrx.size} unclaimed — none used yet"
            }
        )
    }

    suspend fun deleteSms(id: Long) = dao.deleteById(id)

    suspend fun clearAllHistory() = dao.clearAll()

    suspend fun buildExportJson(): String = withContext(Dispatchers.IO) {
        val config = preferences.getConfigSnapshot()
        val records = dao.getAllSnapshot().map { e ->
            ExportLogItem(
                id = e.id,
                provider = e.provider.displayName,
                amount = e.amount,
                trxId = e.trxId,
                sender = e.sender,
                rawSms = e.rawSms,
                timestamp = e.timestamp,
                simSlot = e.simSlot,
                source = e.source.label,
                syncStatus = e.syncStatus.label,
                syncMessage = e.syncMessage,
                isUsed = e.isUsed,
                usedAt = e.usedAt
            )
        }
        webhookClient.serializeExport(
            ExportBundle(
                exportedAt = System.currentTimeMillis(),
                projectName = config.projectName.ifBlank { "OBS" },
                totalRecords = records.size,
                records = records
            )
        )
    }

    private suspend fun persistAndOptionallyForward(
        provider: PaymentProvider,
        amount: Double,
        trxId: String,
        sender: String,
        rawSms: String,
        timestamp: Long,
        simSlot: String,
        source: SmsSource,
        forwardNow: Boolean
    ): SaveSmsOutcome {
        val config = preferences.getConfigSnapshot()
        if (config.duplicateTrxLock && trxId.isNotBlank()) {
            val existing = dao.findByTrxId(trxId)
            if (existing != null) {
                return SaveSmsOutcome.DuplicateBlocked(trxId)
            }
        }

        val initialStatus = if (forwardNow && webhookClient.isValidHttpsUrl(config.webhookUrl)) {
            SyncStatus.PENDING
        } else if (forwardNow) {
            SyncStatus.FAILED
        } else {
            SyncStatus.PENDING
        }

        val initialMessage = when {
            !forwardNow && !config.isOnline -> "Gateway offline — queued in SQLite"
            !forwardNow -> "Saved to offline queue"
            !webhookClient.isValidHttpsUrl(config.webhookUrl) -> "Webhook URL not configured"
            else -> "Queued for forwarding"
        }

        val insertedId = dao.insert(
            PaymentSmsEntity(
                providerCode = provider.code,
                amount = amount,
                trxId = trxId,
                sender = sender,
                rawSms = rawSms,
                timestamp = timestamp,
                simSlot = simSlot,
                sourceCode = source.code,
                syncStatusCode = initialStatus.code,
                syncMessage = initialMessage,
                isUsed = false
            )
        )

        val savedEntity = dao.findById(insertedId)!!

        if (!forwardNow || !config.isOnline) {
            return SaveSmsOutcome.Saved(savedEntity, null)
        }

        if (!hasActiveNetwork()) {
            val offlineResult = WebhookResult(false, message = "Offline — queued in SQLite")
            dao.updateSyncStatus(insertedId, SyncStatus.FAILED.code, offlineResult.message, 1)
            return SaveSmsOutcome.Saved(
                savedEntity.copy(syncStatusCode = SyncStatus.FAILED.code, syncMessage = offlineResult.message),
                offlineResult
            )
        }

        val syncResult = sendEntityToWebhook(savedEntity, config)
        val refreshed = dao.findById(insertedId) ?: savedEntity
        return SaveSmsOutcome.Saved(refreshed, syncResult)
    }

    private suspend fun sendEntityToWebhook(entity: PaymentSmsEntity, config: GatewayConfig): WebhookResult {
        val payload = WebhookPayload(
            provider = entity.provider.displayName,
            amount = entity.amount,
            trxId = entity.trxId,
            sender = entity.sender,
            rawSms = entity.rawSms,
            timestamp = entity.timestamp,
            isUsed = entity.isUsed,
            simSlot = entity.simSlot,
            projectName = config.projectName.ifBlank { "OBS" }
        )
        val result = webhookClient.postPayment(
            webhookUrl = config.webhookUrl,
            apiKey = config.secretApiKey,
            payload = payload
        )
        val newStatus = if (result.success) SyncStatus.SYNCED else SyncStatus.FAILED
        dao.updateSyncStatus(
            id = entity.id,
            statusCode = newStatus.code,
            message = result.message,
            retryCount = if (result.success) entity.retryCount else entity.retryCount + 1
        )
        if (result.success && result.alreadyUsedOnServer && !entity.isUsed) {
            dao.markUsedAtomic(entity.id, System.currentTimeMillis())
        }
        return result
    }

    private fun hasActiveNetwork(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false
        val active = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(active) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    private fun formatShortTime(): String {
        val sdf = java.text.SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.US)
        return sdf.format(java.util.Date())
    }
}
