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
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SimCardDownload
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import com.example.data.model.HistoryFilter
import com.example.data.model.SmsSource
import com.example.ui.components.CirclePlusButton
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.ObsBrandEmblem
import com.example.ui.components.ObsGlassCard
import com.example.ui.components.PaymentSmsRowCard
import com.example.ui.theme.LocalObsColors
import com.example.ui.viewmodel.ObsUiState

@Composable
fun HistoryScreen(
    state: ObsUiState,
    hasSmsPermission: Boolean,
    onQueryChange: (String) -> Unit,
    onFilterChange: (HistoryFilter) -> Unit,
    onAddManualSms: () -> Unit,
    onScanSimInbox: () -> Unit,
    onOpenRecordDetail: (Long) -> Unit,
    onDeleteRecord: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val obs = LocalObsColors.current
    var pendingDelete by remember { mutableStateOf<PaymentSmsEntity?>(null) }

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
                    text = stringResource(R.string.history_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = obs.textPrimary
                )
                Text(
                    text = "${state.allPayments.size} stored in SQLite",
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

        // Search Bar with subtle cyan border matching mockup
        OutlinedTextField(
            value = state.historyQuery,
            onValueChange = onQueryChange,
            singleLine = true,
            placeholder = {
                Text(
                    text = stringResource(R.string.history_search_hint),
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

        // Filter Chips: All, SIM SMS, Unused TrxID, Used TrxID
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(HistoryFilter.entries, key = { it.name }) { filter ->
                val selected = state.historyFilter == filter
                val count = when (filter) {
                    HistoryFilter.ALL -> state.allPayments.size
                    HistoryFilter.SIM_SMS -> state.allPayments.count { it.source == SmsSource.SIM_SMS }
                    HistoryFilter.UNUSED -> state.allPayments.count { !it.isUsed }
                    HistoryFilter.USED -> state.allPayments.count { it.isUsed }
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
                        Text(
                            text = filter.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) obs.cyanGlow else obs.textSecondary,
                            maxLines = 1
                        )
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

        Spacer(modifier = Modifier.height(12.dp))

        // Transaction List
        if (state.historyFilteredPayments.isEmpty()) {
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
            body = "Delete ${record.provider.displayName} (${record.trxId}) permanently from local history?",
            confirmLabel = stringResource(R.string.action_delete),
            onDismiss = { pendingDelete = null },
            onConfirm = {
                val id = record.id
                pendingDelete = null
                onDeleteRecord(id)
            }
        )
    }
}
