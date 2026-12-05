package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SimCardDownload
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.PaymentSmsEntity
import com.example.data.model.DeviceSmsMessage
import com.example.data.model.HistoryFilter
import com.example.data.model.PaymentProvider
import com.example.data.model.SmsBoxFilter
import com.example.data.model.SmsSource
import com.example.ui.components.CirclePlusButton
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.DeviceSmsInboxList
import com.example.ui.components.DeviceSmsThreadDetailView
import com.example.ui.components.ObsBrandEmblem
import com.example.ui.components.ObsGlassCard
import com.example.ui.components.PaymentSmsRowCard
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import com.example.ui.theme.LocalObsColors
import com.example.ui.viewmodel.ObsUiState
import com.example.ui.viewmodel.isMoneyPaymentRecord
import com.example.util.FormatUtils

@Composable
fun HistoryScreen(
    state: ObsUiState,
    hasSmsPermission: Boolean,
    onQueryChange: (String) -> Unit,
    onFilterChange: (HistoryFilter) -> Unit,
    onSelectSmsBoxFilter: (SmsBoxFilter) -> Unit,
    onRefreshDeviceSms: () -> Unit,
    onRequestSmsPermission: () -> Unit,
    onImportDeviceSms: (DeviceSmsMessage) -> Unit,
    onCopiedMessage: (String) -> Unit,
    onAddManualSms: () -> Unit,
    onScanSimInbox: () -> Unit,
    onOpenRecordDetail: (Long) -> Unit,
    onDeleteRecord: (Long) -> Unit,
    onClearUsedRecords: () -> Unit,
    modifier: Modifier = Modifier
) {
    val obs = LocalObsColors.current
    var pendingDelete by remember { mutableStateOf<PaymentSmsEntity?>(null) }
    var showClearUsedConfirm by remember { mutableStateOf(false) }
    var openThreadKey by rememberSaveable { mutableStateOf<String?>(null) }

    // Automatically load device SIM SMS threads when user visits SMS tab (or once permission is granted)
    LaunchedEffect(state.historyFilter, hasSmsPermission) {
        if (state.historyFilter == HistoryFilter.SMS && hasSmsPermission && !state.hasLoadedDeviceSms && !state.isLoadingDeviceSms) {
            onRefreshDeviceSms()
        }
        if (state.historyFilter != HistoryFilter.SMS && openThreadKey != null) {
            openThreadKey = null
        }
    }

    val activeThread = remember(openThreadKey, state.allDeviceSmsThreads) {
        openThreadKey?.let { key -> state.allDeviceSmsThreads.firstOrNull { it.threadKey == key } }
    }

    // Full-screen native Messages-style chat thread view when user taps an SMS conversation
    if (state.historyFilter == HistoryFilter.SMS && activeThread != null) {
        DeviceSmsThreadDetailView(
            thread = activeThread,
            onBack = { openThreadKey = null },
            onCopiedMessage = onCopiedMessage,
            onImportPaymentSms = onImportDeviceSms,
            modifier = modifier.fillMaxSize()
        )
        return
    }

    val isSmsTab = state.historyFilter == HistoryFilter.SMS
    val moneyPayments = remember(state.allPayments) {
        state.allPayments.filter { it.isMoneyPaymentRecord() }
    }
    val moneyPaymentsCount = moneyPayments.size
    val unclaimedPayments = remember(moneyPayments) { moneyPayments.filter { !it.isUsed } }
    val usedPayments = remember(moneyPayments) { moneyPayments.filter { it.isUsed } }
    val unclaimedTotal = remember(unclaimedPayments) { unclaimedPayments.sumOf { it.amount } }
    val usedTotal = remember(usedPayments) { usedPayments.sumOf { it.amount } }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
            .padding(top = 12.dp)
    ) {
        // Top Bar
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            ObsBrandEmblem(size = 40.dp, showOuterGlow = true)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isSmsTab) stringResource(R.string.history_sms_title) else stringResource(R.string.history_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = obs.textPrimary
                )
                Text(
                    text = if (isSmsTab) {
                        if (state.totalDeviceSmsCount > 0) "${state.totalDeviceSmsCount} SIM SMS • ${state.allDeviceSmsThreads.size} senders"
                        else stringResource(R.string.history_sms_header_sub)
                    } else {
                        "$moneyPaymentsCount payment records"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = obs.textMuted
                )
            }
            if (hasSmsPermission) {
                IconButton(
                    onClick = onScanSimInbox,
                    enabled = !state.isScanningInbox,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(obs.cardBottom.copy(alpha = 0.85f))
                        .border(1.dp, obs.borderSubtle, CircleShape)
                        .testTag("history_scan_inbox_button")
                ) {
                    if (state.isScanningInbox) {
                        CircularProgressIndicator(
                            strokeWidth = 2.dp,
                            color = obs.cyanGlow,
                            modifier = Modifier.size(18.dp)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.SimCardDownload,
                            contentDescription = stringResource(R.string.cd_sync_inbox),
                            tint = obs.cyanSoft,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
            }
            CirclePlusButton(
                onClick = onAddManualSms,
                modifier = Modifier.testTag("history_add_sms_button")
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Search Bar (searches either payment transactions OR all device SIM SMS threads/messages)
        OutlinedTextField(
            value = state.historyQuery,
            onValueChange = onQueryChange,
            singleLine = true,
            placeholder = {
                Text(
                    text = stringResource(
                        if (isSmsTab) R.string.history_sms_search_hint else R.string.history_search_hint
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = obs.textMuted
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = obs.cyanSoft,
                    modifier = Modifier.size(20.dp)
                )
            },
            trailingIcon = if (state.historyQuery.isNotEmpty()) {
                {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.cd_clear_search),
                            tint = obs.textSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            } else null,
            textStyle = MaterialTheme.typography.bodyLarge.copy(
                color = obs.textPrimary,
                fontSize = 14.5.sp
            ),
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = obs.inputFill.copy(alpha = 0.92f),
                unfocusedContainerColor = obs.inputFill.copy(alpha = 0.78f),
                focusedBorderColor = obs.cyanGlow,
                unfocusedBorderColor = obs.cyanSoft.copy(alpha = 0.48f),
                cursorColor = obs.cyanGlow
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("history_search_input")
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Filter Chips: All (money only), SMS (all phone SIM SMS), bKash, Nagad, Rocket, Unused, Used, SIM Paid
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(HistoryFilter.entries, key = { it.name }) { filter ->
                val selected = state.historyFilter == filter
                val count: Int? = when (filter) {
                    HistoryFilter.ALL -> moneyPaymentsCount
                    HistoryFilter.SMS -> if (state.hasLoadedDeviceSms) state.allDeviceSmsThreads.size else null
                    HistoryFilter.BKASH -> state.allPayments.count { it.provider == PaymentProvider.BKASH && it.amount > 0.0 }
                    HistoryFilter.NAGAD -> state.allPayments.count { it.provider == PaymentProvider.NAGAD && it.amount > 0.0 }
                    HistoryFilter.ROCKET -> state.allPayments.count { it.provider == PaymentProvider.ROCKET && it.amount > 0.0 }
                    HistoryFilter.UNUSED -> state.allPayments.count { it.isMoneyPaymentRecord() && !it.isUsed }
                    HistoryFilter.USED -> state.allPayments.count { it.isMoneyPaymentRecord() && it.isUsed }
                    HistoryFilter.SIM_SMS -> state.allPayments.count { it.source == SmsSource.SIM_SMS && it.isMoneyPaymentRecord() }
                }
                Surface(
                    onClick = { onFilterChange(filter) },
                    shape = RoundedCornerShape(20.dp),
                    color = if (selected) obs.cyanBg else obs.cardBottom.copy(alpha = 0.78f),
                    border = BorderStroke(
                        width = if (selected) 1.25.dp else 0.9.dp,
                        color = if (selected) obs.cyanGlow else obs.borderSubtle
                    ),
                    modifier = Modifier
                        .height(38.dp)
                        .testTag("history_filter_${filter.name.lowercase()}")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 14.dp)
                    ) {
                        if (filter == HistoryFilter.SMS) {
                            Icon(
                                imageVector = Icons.Rounded.Sms,
                                contentDescription = null,
                                tint = if (selected) obs.cyanGlow else obs.textSecondary,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                        }
                        Text(
                            text = filter.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) obs.cyanGlow else obs.textSecondary,
                            maxLines = 1
                        )
                        if (count != null) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = count.toString(),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) obs.textPrimary else obs.textMuted
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (!isSmsTab && moneyPaymentsCount > 0) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = obs.cardTop.copy(alpha = 0.72f),
                border = BorderStroke(0.85.dp, obs.borderSubtle.copy(alpha = 0.8f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("history_claim_summary_strip")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = "${unclaimedPayments.size} Unclaimed (${FormatUtils.formatTakaCompact(unclaimedTotal)})",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = obs.pending,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "•",
                        style = MaterialTheme.typography.labelSmall,
                        color = obs.textMuted
                    )
                    Text(
                        text = "${usedPayments.size} Used (${FormatUtils.formatTakaCompact(usedTotal)})",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = obs.success,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (usedPayments.isNotEmpty()) {
                        Surface(
                            onClick = { showClearUsedConfirm = true },
                            shape = RoundedCornerShape(12.dp),
                            color = obs.dangerBg.copy(alpha = 0.75f),
                            border = BorderStroke(0.75.dp, obs.dangerCoral.copy(alpha = 0.45f)),
                            modifier = Modifier.testTag("history_clear_used_btn")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteSweep,
                                    contentDescription = stringResource(R.string.action_clear_used),
                                    tint = obs.dangerCoral,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = stringResource(R.string.action_clear_used),
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                                    color = obs.dangerCoral,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
        }

        if (isSmsTab) {
            DeviceSmsInboxList(
                threads = state.filteredDeviceSmsThreads,
                allThreadsCount = state.allDeviceSmsThreads.size,
                totalMessageCount = state.totalDeviceSmsCount,
                hasDualSim = state.hasDualSimSms,
                boxFilter = state.smsBoxFilter,
                isLoading = state.isLoadingDeviceSms,
                hasSmsPermission = hasSmsPermission,
                onSelectBoxFilter = onSelectSmsBoxFilter,
                onRefresh = onRefreshDeviceSms,
                onRequestSmsPermission = onRequestSmsPermission,
                onOpenThread = { thread -> openThreadKey = thread.threadKey },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            )
        } else if (state.historyFilteredPayments.isEmpty()) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                ObsGlassCard(
                    cornerRadius = 20.dp,
                    contentPadding = PaddingValues(24.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(52.dp)
                                .clip(CircleShape)
                                .background(obs.cyanBg)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.History,
                                contentDescription = null,
                                tint = obs.cyanGlow,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = stringResource(R.string.empty_history_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = obs.textPrimary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = stringResource(R.string.empty_history_body),
                            style = MaterialTheme.typography.bodySmall,
                            color = obs.textSecondary,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                items(
                    items = state.historyFilteredPayments,
                    key = { it.id }
                ) { record ->
                    PaymentSmsRowCard(
                        record = record,
                        onClick = { onOpenRecordDetail(record.id) },
                        showDeleteAction = true,
                        onDeleteClick = { pendingDelete = record },
                        modifier = Modifier.testTag("history_sms_card_${record.id}")
                    )
                }
            }
        }
    }

    pendingDelete?.let { record ->
        ConfirmActionDialog(
            title = stringResource(R.string.confirm_delete_title),
            body = "Delete ${record.provider.displayName} (${record.trxId}) from OBS History? It won't auto-detect again, and your phone SIM SMS stays safe.",
            confirmLabel = stringResource(R.string.action_delete),
            onDismiss = { pendingDelete = null },
            onConfirm = {
                val id = record.id
                pendingDelete = null
                onDeleteRecord(id)
            }
        )
    }

    if (showClearUsedConfirm) {
        ConfirmActionDialog(
            title = stringResource(R.string.confirm_clear_used_title),
            body = stringResource(R.string.confirm_clear_used_body),
            confirmLabel = stringResource(R.string.action_clear_used),
            onDismiss = { showClearUsedConfirm = false },
            onConfirm = {
                showClearUsedConfirm = false
                onClearUsedRecords()
            }
        )
    }
}
