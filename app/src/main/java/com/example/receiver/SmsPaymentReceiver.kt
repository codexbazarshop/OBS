package com.example.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import com.example.ObsApplication
import com.example.data.model.SimSlot
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Quietly captures incoming payment SMS broadcasts guarded by android.permission.BROADCAST_SMS.
 * Never posts noisy system notifications; writes straight to the local SQLite queue and forwards
 * over HTTPS when the gateway is online and auto-forward is enabled.
 */
class SmsPaymentReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return

        val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent)
        if (messages.isNullOrEmpty()) return

        // Group multi-part SMS segments by originating address and assemble complete body
        val grouped = LinkedHashMap<String, StringBuilder>()
        var latestTimestamp = System.currentTimeMillis()
        for (sms in messages) {
            val sender = sms.displayOriginatingAddress ?: sms.originatingAddress ?: "Unknown"
            val builder = grouped.getOrPut(sender) { StringBuilder() }
            builder.append(sms.displayMessageBody ?: sms.messageBody.orEmpty())
            if (sms.timestampMillis > 0L) {
                latestTimestamp = sms.timestampMillis
            }
        }

        val simSlot = extractSimSlot(intent)
        val app = context.applicationContext as? ObsApplication ?: return
        val pendingResult = goAsync()

        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                for ((sender, bodyBuilder) in grouped) {
                    val body = bodyBuilder.toString().trim()
                    if (body.isNotEmpty()) {
                        app.repository.ingestIncomingSimSms(
                            sender = sender,
                            body = body,
                            timestamp = latestTimestamp,
                            detectedSimSlot = simSlot
                        )
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun extractSimSlot(intent: Intent): SimSlot {
        val extras = intent.extras ?: return SimSlot.ANY
        val slotKeys = listOf("slot", "simId", "simSlot", "phone", "android.telephony.extra.SLOT_INDEX")
        for (key in slotKeys) {
            if (extras.containsKey(key)) {
                val value = extras.getInt(key, -1)
                if (value == 0) return SimSlot.SIM_1
                if (value == 1) return SimSlot.SIM_2
            }
        }
        return SimSlot.ANY
    }
}
