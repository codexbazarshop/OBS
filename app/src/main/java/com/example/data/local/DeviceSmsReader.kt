package com.example.data.local

import android.content.Context
import android.database.Cursor
import android.provider.Telephony
import com.example.data.model.DeviceSmsMessage
import com.example.data.model.DeviceSmsThread
import com.example.data.model.PaymentProvider
import com.example.data.parser.SmsPaymentParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

/**
 * Reads ALL SIM card SMS messages (Inbox + Sent) from the device Telephony content provider
 * and groups them into native Messages-style conversation threads sorted by newest activity.
 * Requires the already-declared READ_SMS runtime permission.
 */
object DeviceSmsReader {

    private val OTP_PATTERN = Regex(
        """(?:otp|code|pin|verification|passcode|security)[^0-9]{0,20}\b([0-9]{4,8})\b|\b([0-9]{4,8})\b[^0-9]{0,20}(?:is your|otp|verification|code|pin)""",
        RegexOption.IGNORE_CASE
    )

    suspend fun loadThreads(context: Context, maxMessages: Int = 600): List<DeviceSmsThread> =
        withContext(Dispatchers.IO) {
            val rawRows = queryRawMessages(context, maxMessages)
            if (rawRows.isEmpty()) return@withContext emptyList()

            // Assign clean SIM 1 / SIM 2 labels from observed distinct positive sub_ids without needing READ_PHONE_STATE
            val distinctSubs = rawRows.mapNotNull { it.rawSubId }
                .filter { it >= 0 }
                .distinct()
                .sorted()
            val subLabelMap: Map<Int, String> = if (distinctSubs.size >= 2) {
                distinctSubs.mapIndexed { idx, subId ->
                    subId to "SIM ${idx + 1}"
                }.toMap()
            } else if (distinctSubs.size == 1) {
                mapOf(distinctSubs.first() to "SIM 1")
            } else {
                emptyMap()
            }

            val messages = rawRows.map { row ->
                DeviceSmsMessage(
                    id = row.id,
                    threadId = row.threadId,
                    address = row.address,
                    body = row.body,
                    dateMillis = row.dateMillis,
                    isOutgoing = row.isOutgoing,
                    isRead = row.isRead,
                    simLabel = row.rawSubId?.let { subLabelMap[it] }
                )
            }

            // Group by threadId when valid, otherwise normalized sender address
            val grouped = messages.groupBy { msg ->
                if (msg.threadId > 0L) "t_${msg.threadId}"
                else "a_${normalizeAddress(msg.address)}"
            }

            grouped.map { (key, list) ->
                val chronological = list.sortedBy { it.dateMillis }
                val latest = chronological.last()
                val displayAddress = chronological
                    .lastOrNull { it.address.isNotBlank() && it.address != "Unknown" }
                    ?.address
                    ?: "Unknown Sender"
                val unread = chronological.count { !it.isOutgoing && !it.isRead }
                val sims = chronological.mapNotNull { it.simLabel }.toSet()
                val detected = detectMfsProvider(displayAddress, latest.body)

                DeviceSmsThread(
                    threadKey = key,
                    threadId = latest.threadId,
                    address = displayAddress,
                    latestBody = latest.body,
                    latestDateMillis = latest.dateMillis,
                    latestIsOutgoing = latest.isOutgoing,
                    totalCount = chronological.size,
                    unreadCount = unread,
                    simLabels = sims,
                    primarySimLabel = latest.simLabel ?: sims.firstOrNull(),
                    detectedProvider = detected,
                    messages = chronological
                )
            }.sortedByDescending { it.latestDateMillis }
        }

    fun extractOtpCode(body: String): String? {
        val match = OTP_PATTERN.find(body) ?: return null
        return (match.groupValues[1].ifEmpty { match.groupValues[2] }).ifBlank { null }
    }

    private data class RawSmsRow(
        val id: Long,
        val threadId: Long,
        val address: String,
        val body: String,
        val dateMillis: Long,
        val isOutgoing: Boolean,
        val isRead: Boolean,
        val rawSubId: Int?
    )

    private fun queryRawMessages(context: Context, maxMessages: Int): List<RawSmsRow> {
        val baseCols = arrayOf(
            Telephony.Sms._ID,
            Telephony.Sms.THREAD_ID,
            Telephony.Sms.ADDRESS,
            Telephony.Sms.BODY,
            Telephony.Sms.DATE,
            Telephony.Sms.TYPE,
            Telephony.Sms.READ
        )
        val withSubCols = baseCols + arrayOf("sub_id")
        val sortOrder = "${Telephony.Sms.DATE} DESC"

        val cursor: Cursor? = runCatching {
            context.contentResolver.query(
                Telephony.Sms.CONTENT_URI,
                withSubCols,
                null,
                null,
                sortOrder
            )
        }.getOrElse {
            runCatching {
                context.contentResolver.query(
                    Telephony.Sms.CONTENT_URI,
                    baseCols,
                    null,
                    null,
                    sortOrder
                )
            }.getOrNull()
        }

        if (cursor == null) return emptyList()

        val result = ArrayList<RawSmsRow>(minOf(maxMessages, 128))
        cursor.use { c ->
            val idIdx = c.getColumnIndex(Telephony.Sms._ID)
            val threadIdx = c.getColumnIndex(Telephony.Sms.THREAD_ID)
            val addrIdx = c.getColumnIndex(Telephony.Sms.ADDRESS)
            val bodyIdx = c.getColumnIndex(Telephony.Sms.BODY)
            val dateIdx = c.getColumnIndex(Telephony.Sms.DATE)
            val typeIdx = c.getColumnIndex(Telephony.Sms.TYPE)
            val readIdx = c.getColumnIndex(Telephony.Sms.READ)
            val subIdx = c.getColumnIndex("sub_id")

            var count = 0
            while (c.moveToNext() && count < maxMessages) {
                val type = if (typeIdx >= 0) c.getInt(typeIdx) else Telephony.Sms.MESSAGE_TYPE_INBOX
                // Skip drafts/queued failed ghosts; include Inbox (1) and Sent (2) + Outbox (4)
                if (type == Telephony.Sms.MESSAGE_TYPE_DRAFT) continue
                val body = if (bodyIdx >= 0) c.getString(bodyIdx).orEmpty().trim() else ""
                if (body.isEmpty()) continue

                val id = if (idIdx >= 0) c.getLong(idIdx) else count.toLong()
                val threadId = if (threadIdx >= 0) c.getLong(threadIdx) else -1L
                val address = (if (addrIdx >= 0) c.getString(addrIdx) else null)?.trim().orEmpty()
                    .ifEmpty { "Unknown" }
                val date = if (dateIdx >= 0) c.getLong(dateIdx) else System.currentTimeMillis()
                val isRead = if (readIdx >= 0) c.getInt(readIdx) != 0 else true
                val isOutgoing = type == Telephony.Sms.MESSAGE_TYPE_SENT ||
                    type == Telephony.Sms.MESSAGE_TYPE_OUTBOX ||
                    type == Telephony.Sms.MESSAGE_TYPE_QUEUED
                val rawSubId = if (subIdx >= 0 && !c.isNull(subIdx)) c.getInt(subIdx) else null

                result.add(
                    RawSmsRow(
                        id = id,
                        threadId = threadId,
                        address = address,
                        body = body,
                        dateMillis = date,
                        isOutgoing = isOutgoing,
                        isRead = isRead,
                        rawSubId = rawSubId
                    )
                )
                count++
            }
        }
        return result
    }

    private fun normalizeAddress(address: String): String {
        val trimmed = address.trim().lowercase(Locale.ROOT)
        val digits = trimmed.filter { it.isDigit() }
        return if (digits.length >= 10) digits.takeLast(10) else trimmed
    }

    private fun detectMfsProvider(sender: String, body: String): PaymentProvider? {
        val detected = SmsPaymentParser.detectProvider(sender, body)
        return if (detected == PaymentProvider.OTHER) null else detected
    }
}
