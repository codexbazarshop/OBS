package com.example.data.parser

import com.example.data.model.PaymentProvider
import java.util.Locale

data class ParsedPaymentSms(
    val provider: PaymentProvider,
    val amount: Double,
    val trxId: String,
    val sender: String,
    val isPaymentMatch: Boolean
)

/**
 * Parses incoming or manually entered SMS messages from Bangladeshi mobile financial services
 * (bKash, Nagad, Rocket) as well as generic bank / other payment alerts.
 */
object SmsPaymentParser {

    private val incomingKeywords = listOf(
        "received", "cash in", "cash-in", "payment of", "credited", "credit",
        "deposit", "money received", "remittance", "added", "b2c", "disbursed",
        "collected", "paid you", "sent you", "trxid", "txnid"
    )

    private val outgoingOnlyKeywords = listOf(
        "cash out", "cash-out", "you have sent", "send money to", "paid tk",
        "mobile recharge", "debited", "otp", "verification code", "your pin"
    )

    private val amountPatterns = listOf(
        // Matches: "received Tk 2,500.00", "Cash In Tk 5000", "Amount: Tk 1,250.50", "BDT 3,400.00"
        Regex(
            """(?:amount|amt|received|cash[\s-]?in|credited|deposit|payment(?:\s+of)?)\s*[:\-]?\s*(?:tk\.?|bdt|৳)\s*([0-9][0-9,]*(?:\.[0-9]{1,2})?)""",
            RegexOption.IGNORE_CASE
        ),
        // Matches: "Tk 2,500.00", "Tk.1500", "BDT 800.50", "৳12,000"
        Regex(
            """(?:tk\.?|bdt|৳)\s*([0-9][0-9,]*(?:\.[0-9]{1,2})?)""",
            RegexOption.IGNORE_CASE
        ),
        // Matches: "2,500.00 Tk" or "2500 BDT"
        Regex(
            """([0-9][0-9,]*(?:\.[0-9]{1,2})?)\s*(?:tk\.?|bdt|taka|৳)\b""",
            RegexOption.IGNORE_CASE
        )
    )

    private val trxPatterns = listOf(
        // Matches TrxID / TxnID / Txn Id / Trans ID / TXN# / Transaction ID
        Regex(
            """(?:trx\s*id|txn\s*id|trans(?:action)?\s*id|txn\s*no|trx\s*no|txn#|trx)\s*[:#\-]?\s*([A-Z0-9]{5,24})\b""",
            RegexOption.IGNORE_CASE
        ),
        // Matches Ref / Reference ID
        Regex(
            """(?:ref(?:\s*(?:id|no))?|receipt(?:\s*no)?|voucher)\s*[:#\-]?\s*([A-Z0-9\-]{5,24})\b""",
            RegexOption.IGNORE_CASE
        )
    )

    fun detectProvider(sender: String, body: String): PaymentProvider {
        val s = sender.lowercase(Locale.ROOT).trim()
        val b = body.lowercase(Locale.ROOT)

        return when {
            s.contains("bkash") || s == "16247" || b.contains("bkash") -> PaymentProvider.BKASH
            s.contains("nagad") || s == "16167" || b.contains("nagad") -> PaymentProvider.NAGAD
            s.contains("rocket") || s == "16216" || s.contains("dbbl") && b.contains("rocket") || b.contains("rocket") ->
                PaymentProvider.ROCKET
            else -> PaymentProvider.OTHER
        }
    }

    fun parse(sender: String, rawBody: String, allowFallbackTrx: Boolean = true): ParsedPaymentSms {
        val normalizedBody = rawBody.replace('\n', ' ').replace(Regex("\\s+"), " ").trim()
        val lower = normalizedBody.lowercase(Locale.ROOT)
        val provider = detectProvider(sender, normalizedBody)

        val amount = extractAmount(normalizedBody)
        val extractedTrx = extractTrxId(normalizedBody)

        val hasIncomingSignal = incomingKeywords.any { lower.contains(it) }
        val isOtpOrOutgoing = outgoingOnlyKeywords.any { lower.contains(it) } &&
            !lower.contains("received") &&
            !lower.contains("cash in") &&
            !lower.contains("cash-in") &&
            !lower.contains("credited")

        val isPaymentMatch = when {
            amount <= 0.0 -> false
            isOtpOrOutgoing -> false
            provider != PaymentProvider.OTHER && (extractedTrx != null || hasIncomingSignal) -> true
            provider == PaymentProvider.OTHER && hasIncomingSignal && extractedTrx != null -> true
            provider == PaymentProvider.OTHER && lower.contains("credited") -> true
            else -> false
        }

        val resolvedTrx = extractedTrx ?: if (allowFallbackTrx) {
            generateFallbackRef(provider, sender, normalizedBody)
        } else {
            ""
        }

        val resolvedSender = sender.trim().ifEmpty { provider.defaultSender }

        return ParsedPaymentSms(
            provider = provider,
            amount = amount,
            trxId = resolvedTrx.uppercase(Locale.ROOT),
            sender = resolvedSender,
            isPaymentMatch = isPaymentMatch
        )
    }

    private fun extractAmount(text: String): Double {
        // Avoid matching account "Balance Tk 45,000.00" or "Fee Tk 0.00" as the transfer amount
        val primarySegment = text
            .split(Regex("""\b(?:balance|bal\.?|new\s+bal|curr\s+bal)\b""", RegexOption.IGNORE_CASE))
            .firstOrNull()
            .orEmpty()
            .ifBlank { text }

        for (pattern in amountPatterns) {
            val match = pattern.find(primarySegment) ?: pattern.find(text)
            if (match != null) {
                val raw = match.groupValues[1].replace(",", "")
                val parsed = raw.toDoubleOrNull()
                if (parsed != null && parsed > 0.0) {
                    return parsed
                }
            }
        }
        return 0.0
    }

    private fun extractTrxId(text: String): String? {
        for (pattern in trxPatterns) {
            val match = pattern.find(text)
            if (match != null) {
                val candidate = match.groupValues[1].trim()
                if (candidate.length >= 5 && !candidate.equals("balance", ignoreCase = true)) {
                    return candidate.uppercase(Locale.ROOT)
                }
            }
        }
        return null
    }

    private fun generateFallbackRef(provider: PaymentProvider, sender: String, body: String): String {
        val hash = (sender + "|" + body).hashCode().toUInt().toString(16).uppercase(Locale.ROOT)
        return "OBS-${provider.shortBadge.uppercase(Locale.ROOT)}-${hash.takeLast(6).padStart(6, '0')}"
    }
}
