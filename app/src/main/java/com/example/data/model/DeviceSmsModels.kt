package com.example.data.model

import androidx.compose.runtime.Immutable

enum class SmsBoxFilter(val label: String) {
    ALL("All"),
    INBOX("Inbox"),
    SENT("Sent"),
    SIM_1("SIM 1"),
    SIM_2("SIM 2")
}

@Immutable
data class DeviceSmsMessage(
    val id: Long,
    val threadId: Long,
    val address: String,
    val body: String,
    val dateMillis: Long,
    val isOutgoing: Boolean,
    val isRead: Boolean,
    val simLabel: String? = null
)

@Immutable
data class DeviceSmsThread(
    val threadKey: String,
    val threadId: Long,
    val address: String,
    val latestBody: String,
    val latestDateMillis: Long,
    val latestIsOutgoing: Boolean,
    val totalCount: Int,
    val unreadCount: Int,
    val simLabels: Set<String>,
    val primarySimLabel: String?,
    val detectedProvider: PaymentProvider?,
    val messages: List<DeviceSmsMessage>
)
