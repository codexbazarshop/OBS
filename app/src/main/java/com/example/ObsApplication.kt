package com.example

import android.app.Application
import com.example.data.local.GatewayPreferences
import com.example.data.local.ObsDatabase
import com.example.data.network.WebhookClient
import com.example.data.repository.PaymentRepository

class ObsApplication : Application() {
    val database: ObsDatabase by lazy { ObsDatabase.getInstance(this) }
    val preferences: GatewayPreferences by lazy { GatewayPreferences(this) }
    val webhookClient: WebhookClient by lazy { WebhookClient() }
    val repository: PaymentRepository by lazy {
        PaymentRepository(
            context = this,
            dao = database.paymentSmsDao(),
            preferences = preferences,
            webhookClient = webhookClient
        )
    }
}
