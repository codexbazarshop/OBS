package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.data.model.PaymentProvider
import com.example.data.model.SmsSource
import com.example.data.model.SyncStatus

@Entity(
    tableName = "payment_sms",
    indices = [
        Index(value = ["trxId"]),
        Index(value = ["timestamp"]),
        Index(value = ["syncStatusCode"]),
        Index(value = ["isUsed"])
    ]
)
data class PaymentSmsEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val providerCode: String,
    val amount: Double,
    val trxId: String,
    val sender: String,
    val rawSms: String,
    val timestamp: Long,
    val simSlot: String,
    val sourceCode: String,
    val syncStatusCode: String,
    val syncMessage: String? = null,
    val isUsed: Boolean = false,
    val usedAt: Long? = null,
    val retryCount: Int = 0
) {
    val provider: PaymentProvider get() = PaymentProvider.fromCode(providerCode)
    val syncStatus: SyncStatus get() = SyncStatus.fromCode(syncStatusCode)
    val source: SmsSource get() = SmsSource.fromCode(sourceCode)
}
