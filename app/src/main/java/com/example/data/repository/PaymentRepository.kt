package com.example.data.repository

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.provider.Telephony
import androidx.core.content.ContextCompat
import com.example.data.local.DeviceSmsReader
import com.example.data.local.DismissedSmsKey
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
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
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

data class AutoDetectSummary(
    val importedCount: Int = 0,
    val forwardedCount: Int = 0,
    val providersFound: Set<PaymentProvider> = emptySet()
)

class PaymentRepository(
    private val context: Context,
    private val dao: PaymentSmsDao,
    private val preferences: GatewayPreferences,
    private val webhookClient: WebhookClient
) {
    private val ingestMutex = Mutex()
    val allPaymentsFlow: Flow<List<PaymentSmsEntity>> = dao.observeAll()
    val dismissedCountFlow: Flow<Int> = dao.observeDismissedMessageCount()
    val configFlow: Flow<GatewayConfig> = preferences.configFlow
    val manualModeBypassFlow: Flow<Boolean> = preferences.manualModeBypassFlow

    fun hasReadSmsPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_SMS) ==
            PackageManager.PERMISSION_GRANTED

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
    suspend fun setAutoDetectSimPayments(enabled: Boolean) = preferences.setAutoDetectSimPayments(enabled)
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
    suspend fun setCustomBgVideoSoundEnabled(enabled: Boolean) =
        preferences.setCustomBgVideoSoundEnabled(enabled)
    suspend fun setCustomBgVideoVolume(volume: Float) =
        preferences.setCustomBgVideoVolume(volume)
    suspend fun setCustomBgVideoSpeed(speed: Float) =
        preferences.setCustomBgVideoSpeed(speed)
    suspend fun setCustomBgVideoPaused(paused: Boolean) =
        preferences.setCustomBgVideoPaused(paused)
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
        val trimmedBody = rawBody.trim()
        if (dao.existsExactMessage(parsed.sender, trimmedBody, timestamp)) {
            return@withContext SaveSmsOutcome.DuplicateBlocked(parsed.trxId)
        }
        // Intentional user import from History -> SMS unblocks this SMS if it was previously deleted
        val unblockKeys = DismissedSmsKey.buildKeys(parsed.trxId, trimmedBody)
        if (unblockKeys.isNotEmpty()) {
            dao.removeDismissed(unblockKeys)
        }
        persistAndOptionallyForward(
            provider = parsed.provider,
            amount = parsed.amount,
            trxId = parsed.trxId,
            sender = parsed.sender,
            rawSms = trimmedBody,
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
     * Serialized with [ingestMutex] so concurrent broadcast + ContentObserver triggers never duplicate.
     */
    suspend fun ingestIncomingSimSms(
        sender: String,
        body: String,
        timestamp: Long,
        detectedSimSlot: SimSlot
    ): SaveSmsOutcome = withContext(Dispatchers.IO) {
        ingestMutex.withLock {
            val config = preferences.getConfigSnapshot()
            if (!config.autoDetectSimPayments) {
                return@withLock SaveSmsOutcome.Ignored("Auto-detect is paused in Settings")
            }
            if (config.simSlot != SimSlot.ANY && detectedSimSlot != SimSlot.ANY && config.simSlot != detectedSimSlot) {
                return@withLock SaveSmsOutcome.Ignored("Filtered out by SIM slot setting")
            }

            val parsed = SmsPaymentParser.parse(sender = sender, rawBody = body, allowFallbackTrx = true)
            if (!config.isProviderEnabled(parsed.provider)) {
                return@withLock SaveSmsOutcome.Ignored("${parsed.provider.displayName} reader is OFF")
            }

            if (!parsed.isPaymentMatch) {
                return@withLock SaveSmsOutcome.Ignored("Non-payment SMS skipped")
            }

            val trimmedBody = body.trim()
            if (isDismissedByUser(parsed.trxId, trimmedBody)) {
                return@withLock SaveSmsOutcome.Ignored("Previously deleted from OBS History")
            }
            if (dao.existsExactMessage(parsed.sender, trimmedBody, timestamp)) {
                return@withLock SaveSmsOutcome.DuplicateBlocked(parsed.trxId)
            }
            if (parsed.trxId.isNotBlank() && dao.findByTrxId(parsed.trxId) != null) {
                return@withLock SaveSmsOutcome.DuplicateBlocked(parsed.trxId)
            }

            persistAndOptionallyForward(
                provider = parsed.provider,
                amount = parsed.amount,
                trxId = parsed.trxId,
                sender = parsed.sender,
                rawSms = trimmedBody,
                timestamp = timestamp,
                simSlot = detectedSimSlot.label,
                source = SmsSource.SIM_SMS,
                forwardNow = config.isOnline && config.autoForward
            )
        }
    }

    /**
     * Reads recent SMS from the Android SIM Inbox when READ_SMS permission is granted,
     * automatically detects bKash / Nagad / Rocket / Bank payment messages, and stores them
     * in OBS's main payment dashboard (leaving the phone's SMS inbox completely untouched).
     *
     * When [autoForwardRecentMinutes] > 0, freshly arrived payment SMS within that window
     * are also auto-forwarded to the configured HTTPS webhook if Online & Auto-Forward are ON.
     */
    suspend fun scanSimInboxDetailed(
        limit: Int = 100,
        autoForwardRecentMinutes: Long = 0L
    ): AutoDetectSummary = withContext(Dispatchers.IO) {
        if (!hasReadSmsPermission()) return@withContext AutoDetectSummary()

        ingestMutex.withLock {
            val config = preferences.getConfigSnapshot()
            val nowMs = System.currentTimeMillis()
            val forwardCutoffMs = if (autoForwardRecentMinutes > 0L) {
                nowMs - (autoForwardRecentMinutes * 60_000L)
            } else {
                Long.MAX_VALUE
            }

            var imported = 0
            var forwarded = 0
            val foundProviders = LinkedHashSet<PaymentProvider>()

            val baseProjection = arrayOf(
                Telephony.Sms.ADDRESS,
                Telephony.Sms.BODY,
                Telephony.Sms.DATE
            )
            val withSubProjection = baseProjection + arrayOf("sub_id")
            val sortOrder = "${Telephony.Sms.DATE} DESC"

            val cursor = runCatching {
                context.contentResolver.query(
                    Telephony.Sms.Inbox.CONTENT_URI,
                    withSubProjection,
                    null,
                    null,
                    sortOrder
                )
            }.getOrElse {
                runCatching {
                    context.contentResolver.query(
                        Telephony.Sms.Inbox.CONTENT_URI,
                        baseProjection,
                        null,
                        null,
                        sortOrder
                    )
                }.getOrNull()
            }

            data class InboxItem(val addr: String, val body: String, val date: Long, val rawSubId: Int?)
            val rows = ArrayList<InboxItem>(minOf(limit, 64))
            cursor?.use { c ->
                val addrIdx = c.getColumnIndex(Telephony.Sms.ADDRESS)
                val bodyIdx = c.getColumnIndex(Telephony.Sms.BODY)
                val dateIdx = c.getColumnIndex(Telephony.Sms.DATE)
                val subIdx = c.getColumnIndex("sub_id")
                var checked = 0
                while (c.moveToNext() && checked < limit) {
                    checked++
                    val addr = if (addrIdx >= 0) c.getString(addrIdx).orEmpty() else ""
                    val body = if (bodyIdx >= 0) c.getString(bodyIdx).orEmpty().trim() else ""
                    if (body.isEmpty()) continue
                    val date = if (dateIdx >= 0) c.getLong(dateIdx) else nowMs
                    val rawSub = if (subIdx >= 0 && !c.isNull(subIdx)) c.getInt(subIdx) else null
                    rows.add(InboxItem(addr, body, date, rawSub))
                }
            }

            val distinctSubs = rows.mapNotNull { it.rawSubId }.filter { it >= 0 }.distinct().sorted()
            val subToSlot = distinctSubs.mapIndexed { idx, sub ->
                sub to when (idx) {
                    0 -> SimSlot.SIM_1
                    1 -> SimSlot.SIM_2
                    else -> SimSlot.ANY
                }
            }.toMap()

            // Process oldest-to-newest within slice so webhook order matches arrival order
            for (row in rows.asReversed()) {
                val detectedSlot = row.rawSubId?.let { subToSlot[it] } ?: SimSlot.ANY
                if (config.simSlot != SimSlot.ANY && detectedSlot != SimSlot.ANY && config.simSlot != detectedSlot) {
                    continue
                }

                // Require explicit TrxID for generic OTHER bank alerts; allow deterministic ref for official bKash/Nagad/Rocket received SMS
                val strictParsed = SmsPaymentParser.parse(row.addr, row.body, allowFallbackTrx = false)
                if (!strictParsed.isPaymentMatch) continue
                if (!config.isProviderEnabled(strictParsed.provider)) continue

                val parsed = if (strictParsed.trxId.isNotBlank()) {
                    strictParsed
                } else if (strictParsed.provider != PaymentProvider.OTHER) {
                    SmsPaymentParser.parse(row.addr, row.body, allowFallbackTrx = true)
                } else {
                    continue
                }

                if (isDismissedByUser(parsed.trxId, row.body)) continue
                if (parsed.trxId.isNotBlank() && dao.findByTrxId(parsed.trxId) != null) continue
                if (dao.existsExactMessage(parsed.sender, row.body, row.date)) continue

                val shouldForwardNow = config.isConfigured &&
                    config.isOnline &&
                    config.autoForward &&
                    row.date >= forwardCutoffMs

                val outcome = persistAndOptionallyForward(
                    provider = parsed.provider,
                    amount = parsed.amount,
                    trxId = parsed.trxId,
                    sender = parsed.sender,
                    rawSms = row.body,
                    timestamp = row.date,
                    simSlot = if (detectedSlot == SimSlot.ANY) "SIM Inbox" else detectedSlot.label,
                    source = SmsSource.SIM_SMS,
                    forwardNow = shouldForwardNow
                )
                if (outcome is SaveSmsOutcome.Saved) {
                    imported++
                    foundProviders.add(parsed.provider)
                    if (outcome.syncResult?.success == true) forwarded++
                }
            }

            AutoDetectSummary(
                importedCount = imported,
                forwardedCount = forwarded,
                providersFound = foundProviders
            )
        }
    }

    suspend fun scanSimInbox(limit: Int = 100): Int =
        scanSimInboxDetailed(limit = limit, autoForwardRecentMinutes = 0L).importedCount

    suspend fun addRawManualSms(
        sender: String,
        rawSms: String,
        shouldForward: Boolean
    ): SaveSmsOutcome = withContext(Dispatchers.IO) {
        val parsed = SmsPaymentParser.parse(sender, rawSms, allowFallbackTrx = true)
        if (parsed.amount <= 0.0) {
            return@withContext SaveSmsOutcome.Ignored("Could not detect a valid Taka amount in the SMS")
        }
        val trimmedRaw = rawSms.trim()
        val unblockKeys = DismissedSmsKey.buildKeys(parsed.trxId, trimmedRaw)
        if (unblockKeys.isNotEmpty()) dao.removeDismissed(unblockKeys)
        persistAndOptionallyForward(
            provider = parsed.provider,
            amount = parsed.amount,
            trxId = parsed.trxId,
            sender = parsed.sender,
            rawSms = trimmedRaw,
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
        val unblockKeys = DismissedSmsKey.buildKeys(cleanTrx, builtRaw)
        if (unblockKeys.isNotEmpty()) dao.removeDismissed(unblockKeys)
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

    /**
     * Permanently deletes a record from OBS local History and registers its TrxID & normalized
     * SMS body hash in `dismissed_sms` so auto-detect NEVER re-imports it again.
     * The phone's native SIM SMS inbox remains untouched.
     * Returns the deleted entity so the UI can offer a 1-tap Undo snackbar.
     */
    suspend fun deleteSms(id: Long): PaymentSmsEntity? = withContext(Dispatchers.IO) {
        ingestMutex.withLock {
            val entity = dao.findById(id) ?: return@withLock null
            val keys = DismissedSmsKey.buildEntities(entity.trxId, entity.rawSms)
            if (keys.isNotEmpty()) {
                dao.insertDismissed(keys)
            }
            dao.deleteById(id)
            entity
        }
    }

    /**
     * Restores a just-deleted record (Undo action) and removes its blocklist fingerprint.
     */
    suspend fun restoreDeletedSms(entity: PaymentSmsEntity): Boolean = withContext(Dispatchers.IO) {
        ingestMutex.withLock {
            val keys = DismissedSmsKey.buildKeys(entity.trxId, entity.rawSms)
            if (keys.isNotEmpty()) {
                dao.removeDismissed(keys)
            }
            if (entity.trxId.isNotBlank() && dao.findByTrxId(entity.trxId) != null) {
                return@withLock false
            }
            dao.insert(entity.copy(id = 0))
            true
        }
    }

    /**
     * Deletes all already-used/claimed transactions from OBS History and permanently
     * blocklists them so auto-detect never adds old cleared payments back.
     */
    suspend fun clearUsedHistory(): Int = withContext(Dispatchers.IO) {
        ingestMutex.withLock {
            val used = dao.getAllUsedSnapshot()
            if (used.isEmpty()) return@withLock 0
            val now = System.currentTimeMillis()
            val dismissed = used.flatMap { DismissedSmsKey.buildEntities(it.trxId, it.rawSms, now) }
            if (dismissed.isNotEmpty()) {
                dismissed.chunked(200).forEach { chunk -> dao.insertDismissed(chunk) }
            }
            dao.deleteAllUsed()
        }
    }

    /**
     * Clears all OBS local History records AND remembers their fingerprints in `dismissed_sms`
     * so auto-detect does not immediately re-import the cleared SIM SMS messages.
     */
    suspend fun clearAllHistory() = withContext(Dispatchers.IO) {
        ingestMutex.withLock {
            val all = dao.getAllSnapshot()
            if (all.isNotEmpty()) {
                val now = System.currentTimeMillis()
                val dismissed = all.flatMap { DismissedSmsKey.buildEntities(it.trxId, it.rawSms, now) }
                if (dismissed.isNotEmpty()) {
                    dismissed.chunked(200).forEach { chunk -> dao.insertDismissed(chunk) }
                }
            }
            dao.clearAll()
        }
    }

    /**
     * Clears the permanent deleted-SMS blocklist if the user explicitly wants to allow
     * previously deleted SIM SMS to be scanned again.
     */
    suspend fun resetDismissedBlocklist(): Int = withContext(Dispatchers.IO) {
        ingestMutex.withLock {
            dao.clearAllDismissed()
        }
    }

    private suspend fun isDismissedByUser(trxId: String?, rawSms: String?): Boolean {
        val keys = DismissedSmsKey.buildKeys(trxId, rawSms)
        if (keys.isEmpty()) return false
        return dao.isAnyDismissed(keys)
    }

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
