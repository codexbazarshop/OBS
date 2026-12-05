package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.security.MessageDigest
import java.util.Locale

/**
 * Stores permanent fingerprints of SMS payment records that the user deleted from OBS History.
 * Auto-detect (broadcast receiver, live ContentObserver, and SIM inbox scanner) skips any SMS
 * whose TrxID or normalized body hash is listed here, while the phone's actual SIM inbox remains
 * completely untouched.
 */
@Entity(
    tableName = "dismissed_sms",
    indices = [Index(value = ["trxIdUpper"])]
)
data class DismissedSmsEntity(
    @PrimaryKey val fingerprint: String,
    val trxIdUpper: String = "",
    val dismissedAt: Long = System.currentTimeMillis()
)

object DismissedSmsKey {
    private val multiWhitespace = Regex("\\s+")

    fun forTrxId(trxId: String?): String? {
        val clean = trxId?.trim()?.uppercase(Locale.ROOT).orEmpty()
        if (clean.isEmpty() || clean == "N/A") return null
        return "trx:$clean"
    }

    fun forRawSms(rawSms: String?): String? {
        val normalized = rawSms?.trim()?.replace(multiWhitespace, " ").orEmpty()
        if (normalized.isEmpty()) return null
        return "body:${sha256Hex(normalized)}"
    }

    fun buildKeys(trxId: String?, rawSms: String?): List<String> = buildList(2) {
        forTrxId(trxId)?.let { add(it) }
        forRawSms(rawSms)?.let { add(it) }
    }

    fun buildEntities(
        trxId: String?,
        rawSms: String?,
        dismissedAt: Long = System.currentTimeMillis()
    ): List<DismissedSmsEntity> {
        val cleanTrx = trxId?.trim()?.uppercase(Locale.ROOT).orEmpty()
            .takeUnless { it == "N/A" }
            .orEmpty()
        return buildKeys(trxId, rawSms).map { fp ->
            DismissedSmsEntity(
                fingerprint = fp,
                trxIdUpper = if (fp.startsWith("trx:")) cleanTrx else cleanTrx,
                dismissedAt = dismissedAt
            )
        }
    }

    private fun sha256Hex(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(input.toByteArray(Charsets.UTF_8))
        val sb = StringBuilder(digest.size * 2)
        for (b in digest) {
            sb.append(String.format(Locale.US, "%02x", b))
        }
        return sb.toString()
    }
}
