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
 * Parses incoming, inbox, or manually entered SMS messages from Bangladeshi mobile financial services
 * (bKash, Nagad, Rocket) as well as Upay, CellFin, and bank credit SMS in BOTH English and Bengali.
 * - Converts Bengali numerals (০-৯) to ASCII digits (0-9) automatically.
 * - Extracts the real customer/payer phone number (01XXXXXXXXX) when present in the SMS body.
 * - Rejects outgoing sends, cash-outs, mobile recharges, OTPs, and promotional offer spam.
 */
object SmsPaymentParser {

    private val incomingKeywords = listOf(
        // English MFS & Bank incoming indicators
        "received", "money received", "cash in", "cash-in", "cashin",
        "payment received", "payment of", "credited", "credit", "cr:", "cr ",
        "deposit", "remittance", "add money", "added", "b2c", "disbursed",
        "collected", "paid you", "sent you", "transfer received", "external transfer",
        "trxid", "txnid", "txn id", "trx id",
        // Bengali MFS incoming indicators
        "পেয়েছেন", "পেয়েছেন", "প্রাপ্ত", "প্রাপ্তি", "ক্যাশ ইন", "ক্যাশ-ইন",
        "জমা হয়েছে", "জমা হয়েছে", "রেমিটেন্স", "অ্যাড মানি", "পেমেন্ট পেয়েছেন"
    )

    private val strictIncomingProof = listOf(
        "received", "cash in", "cash-in", "cashin", "credited", "deposit",
        "remittance", "add money", "paid you", "sent you", "cr:tk", "cr tk",
        "পেয়েছেন", "পেয়েছেন", "প্রাপ্তি", "ক্যাশ ইন", "ক্যাশ-ইন", "জমা"
    )

    private val outgoingOrNonPaymentKeywords = listOf(
        "cash out", "cash-out", "cashout", "you have sent", "send money to",
        "send money tk", "money sent", "paid tk", "payment to", "mobile recharge",
        "flexiload", "recharge successful", "bill paid", "bill payment", "debited",
        "otp", "one time password", "verification code", "verify code", "your pin",
        "secret code", "login code", "never share", "do not share",
        // Promo / marketing SMS exclusions
        "win up to", "cashback offer", "special offer", "dial *", "click here",
        "download app", "validity", "bonus offer", "limited offer",
        // Bengali outgoing / OTP exclusions
        "ক্যাশ আউট", "ক্যাশ-আউট", "পাঠিয়েছেন", "পাঠিয়েছেন", "রিচার্জ",
        "সেন্ড মানি সফল", "পিন কোড", "ওটিপি", "কাউকে দিবেন না", "শেয়ার করবেন না"
    )

    private val amountPatterns = listOf(
        // Matches: "received Tk 2,500.00", "Cash In Tk 5000", "Amount: Tk 1,250.50", "Cr:Tk500", "BDT 3,400.00"
        Regex(
            """(?:amount|amt|received|payment(?:\s+received)?|cash[\s-]?in|credited|cr|deposit|remittance|add\s+money)(?:\s+of)?\s*[:\-]?\s*(?:tk\.?|taka|bdt|৳)\s*([0-9][0-9,]*(?:\.[0-9]{1,2})?)""",
            RegexOption.IGNORE_CASE
        ),
        // Matches: "Tk 2,500.00", "Tk.1500", "BDT 800.50", "৳12,000"
        Regex(
            """(?:tk\.?|bdt|৳)\s*([0-9][0-9,]*(?:\.[0-9]{1,2})?)""",
            RegexOption.IGNORE_CASE
        ),
        // Matches: "2,500.00 Tk", "2500 BDT", "৫০০.০০ টাকা" (after Bengali digit normalization)
        Regex(
            """([0-9][0-9,]*(?:\.[0-9]{1,2})?)\s*(?:tk\.?|bdt|taka|৳|টাকা)\b""",
            RegexOption.IGNORE_CASE
        ),
        // Matches Bengali without word boundary after Unicode letter: "500.00 টাকা"
        Regex(
            """([0-9][0-9,]*(?:\.[0-9]{1,2})?)\s*টাকা"""
        )
    )

    private val trxPatterns = listOf(
        // Matches TrxID / TxnID / Txn Id / Trans ID / TXN# / Transaction ID
        Regex(
            """(?:trx\s*id|txn\s*id|trans(?:action)?\s*id|txn\s*no|trx\s*no|txn#|trx)\s*[:#\-]?\s*([A-Z0-9]{5,24})\b""",
            RegexOption.IGNORE_CASE
        ),
        // Matches Ref / Reference ID / Receipt / Voucher (skips N/A)
        Regex(
            """(?:ref(?:\s*(?:id|no))?|receipt(?:\s*no)?|voucher)\s*[:#\-]?\s*([A-Z0-9\-]{5,24})\b""",
            RegexOption.IGNORE_CASE
        )
    )

    private val payerPhonePatterns = listOf(
        // Matches "from 01712345678", "Sender: 018...", "Customer: 019...", "Uddokta: 016...", "A/C: 017..."
        Regex(
            """(?:from|sender|customer|uddokta|agent|a/c|ac|account|mobile|number)\s*[:#\-]?\s*(?:\+?88)?(01[3-9][0-9]{8})\b""",
            RegexOption.IGNORE_CASE
        ),
        // Matches Bengali "01712345678 থেকে" / "01712345678 নম্বর থেকে"
        Regex("""(?:\+?88)?(01[3-9][0-9]{8})\s*(?:নম্বর\s*)?থেকে"""),
        // Rocket 12-digit account (11-digit BD number + 1 check digit)
        Regex(
            """(?:from|a/c|ac|sender)\s*[:#\-]?\s*(?:\+?88)?(01[3-9][0-9]{9})\b""",
            RegexOption.IGNORE_CASE
        )
    )

    private val balanceSplitRegex = Regex(
        """(?:\b(?:balance|bal\.?|new\s+bal|curr(?:ent)?\s+bal|available\s+bal|fee|comm(?:ission)?|charge)\b|ব্যালেন্স|ফি)""",
        RegexOption.IGNORE_CASE
    )

    fun normalizeBengaliDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            sb.append(
                when (ch) {
                    '০' -> '0'
                    '১' -> '1'
                    '২' -> '2'
                    '৩' -> '3'
                    '৪' -> '4'
                    '৫' -> '5'
                    '৬' -> '6'
                    '৭' -> '7'
                    '৮' -> '8'
                    '৯' -> '9'
                    else -> ch
                }
            )
        }
        return sb.toString()
    }

    fun detectProvider(sender: String, body: String): PaymentProvider {
        val s = sender.lowercase(Locale.ROOT).trim()
        val b = body.lowercase(Locale.ROOT)

        return when {
            s.contains("bkash") || s == "16247" || s == "+88016247" ||
                b.contains("bkash") || body.contains("বিকাশ") -> PaymentProvider.BKASH

            s.contains("nagad") || s == "16167" || s == "+88016167" ||
                b.contains("nagad") || body.contains("নগদ") -> PaymentProvider.NAGAD

            s.contains("rocket") || s == "16216" || s == "+88016216" ||
                (s.contains("dbbl") && (b.contains("rocket") || b.contains("txnid") || b.contains("cash"))) ||
                b.contains("rocket") || body.contains("রকেট") -> PaymentProvider.ROCKET

            else -> PaymentProvider.OTHER
        }
    }

    fun parse(sender: String, rawBody: String, allowFallbackTrx: Boolean = true): ParsedPaymentSms {
        val asciiDigitsBody = normalizeBengaliDigits(rawBody)
        val normalizedBody = asciiDigitsBody.replace('\n', ' ').replace(Regex("\\s+"), " ").trim()
        val lower = normalizedBody.lowercase(Locale.ROOT)
        val provider = detectProvider(sender, normalizedBody)

        val amount = extractAmount(normalizedBody)
        val extractedTrx = extractTrxId(normalizedBody)

        val hasIncomingSignal = incomingKeywords.any { lower.contains(it) || normalizedBody.contains(it) }
        val hasStrongIncoming = strictIncomingProof.any { lower.contains(it) || normalizedBody.contains(it) }
        val looksOutgoingOrSpam = outgoingOrNonPaymentKeywords.any {
            lower.contains(it) || normalizedBody.contains(it)
        }

        val isBlockedOutgoing = looksOutgoingOrSpam && !hasStrongIncoming
        // Special guard: never accept OTP / verification / promo even if "received" appears
        val isHardOtpOrPromo = lower.contains("otp") ||
            lower.contains("verification code") ||
            lower.contains("do not share") ||
            lower.contains("never share") ||
            lower.contains("dial *") ||
            lower.contains("win up to") ||
            normalizedBody.contains("ওটিপি") ||
            normalizedBody.contains("কাউকে দিবেন না")

        // Real official MFS received alerts always mention incoming proof (or have a TrxID and are not outgoing/promo)
        val isPaymentMatch = when {
            amount <= 0.0 -> false
            isHardOtpOrPromo -> false
            isBlockedOutgoing -> false
            provider != PaymentProvider.OTHER && hasStrongIncoming -> true
            provider != PaymentProvider.OTHER && extractedTrx != null && hasIncomingSignal -> true
            provider == PaymentProvider.OTHER && hasStrongIncoming && extractedTrx != null -> true
            provider == PaymentProvider.OTHER && (lower.contains("credited") || normalizedBody.contains("জমা হয়েছে") || normalizedBody.contains("জমা হয়েছে")) -> true
            else -> false
        }

        val resolvedTrx = extractedTrx ?: if (allowFallbackTrx) {
            generateFallbackRef(provider, sender, normalizedBody)
        } else {
            ""
        }

        // Prefer the actual payer phone number inside the SMS body (e.g. 01712345678); fall back to header sender
        val extractedPayer = extractPayerPhone(normalizedBody)
        val resolvedSender = extractedPayer ?: sender.trim().ifEmpty { provider.defaultSender }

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
            .split(balanceSplitRegex)
            .firstOrNull()
            .orEmpty()
            .ifBlank { text }

        for (pattern in amountPatterns) {
            val match = pattern.find(primarySegment)
            if (match != null) {
                val raw = match.groupValues[1].replace(",", "")
                val parsed = raw.toDoubleOrNull()
                if (parsed != null && parsed > 0.0) {
                    return parsed
                }
            }
        }
        // Fallback across full text only if primary segment had no match (excluding explicit balance/fee matches)
        for (pattern in amountPatterns) {
            val match = pattern.find(text)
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
                if (
                    candidate.length >= 5 &&
                    !candidate.equals("balance", ignoreCase = true) &&
                    !candidate.equals("amount", ignoreCase = true) &&
                    !candidate.equals("sender", ignoreCase = true) &&
                    !candidate.equals("successful", ignoreCase = true)
                ) {
                    return candidate.uppercase(Locale.ROOT)
                }
            }
        }
        return null
    }

    private fun extractPayerPhone(text: String): String? {
        for (pattern in payerPhonePatterns) {
            val match = pattern.find(text)
            if (match != null) {
                val num = match.groupValues[1].trim()
                if (num.length in 11..12) return num
            }
        }
        return null
    }

    private fun generateFallbackRef(provider: PaymentProvider, sender: String, body: String): String {
        val hash = (sender + "|" + body).hashCode().toUInt().toString(16).uppercase(Locale.ROOT)
        return "OBS-${provider.shortBadge.uppercase(Locale.ROOT)}-${hash.takeLast(6).padStart(6, '0')}"
    }
}
