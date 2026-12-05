package com.example.data.model

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class WebhookPayload(
    val provider: String,
    val amount: Double,
    val trxId: String,
    val sender: String,
    val rawSms: String,
    val timestamp: Long,
    val isUsed: Boolean,
    val simSlot: String,
    val projectName: String
)

@JsonClass(generateAdapter = true)
data class WebhookPingPayload(
    val event: String = "ping",
    val projectName: String,
    val timestamp: Long
)

@JsonClass(generateAdapter = true)
data class WebhookStatusSyncPayload(
    val event: String = "sync_status",
    val projectName: String,
    val trxIds: List<String>,
    val timestamp: Long
)

@JsonClass(generateAdapter = true)
data class ExportLogItem(
    val id: Long,
    val provider: String,
    val amount: Double,
    val trxId: String,
    val sender: String,
    val rawSms: String,
    val timestamp: Long,
    val simSlot: String,
    val source: String,
    val syncStatus: String,
    val syncMessage: String?,
    val isUsed: Boolean,
    val usedAt: Long?
)

@JsonClass(generateAdapter = true)
data class ExportBundle(
    val exportedAt: Long,
    val projectName: String,
    val totalRecords: Int,
    val records: List<ExportLogItem>
)
