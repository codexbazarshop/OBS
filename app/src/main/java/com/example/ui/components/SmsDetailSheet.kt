package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.PaymentSmsEntity
import com.example.data.model.SyncStatus
import com.example.ui.theme.LocalObsColors
import com.example.ui.theme.MonoAmountStyle
import com.example.ui.theme.MonoCodeStyle
import com.example.util.FormatUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SmsDetailBottomSheet(
    record: PaymentSmsEntity,
    isRetrying: Boolean,
    onDismiss: () -> Unit,
    onRetrySync: (Long) -> Unit,
    onMarkUsed: (Long) -> Unit,
    onDeleteConfirmed: (Long) -> Unit,
    onCopiedMessage: (String) -> Unit
) {
    val obs = LocalObsColors.current
    val clipboard = LocalClipboardManager.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showDeleteConfirm by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = obs.cardBottom,
        contentColor = obs.textPrimary,
        shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                ProviderLogoBadge(provider = record.provider, size = 44.dp)
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.detail_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = obs.textPrimary
                    )
                    Text(
                        text = "${record.provider.displayName} • ${record.source.label}",
                        style = MaterialTheme.typography.bodySmall,
                        color = obs.textSecondary
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.action_cancel),
                        tint = obs.textSecondary
                    )
                }
            }

            // Hero amount & status strip
            ObsGlassCard(
                cornerRadius = 18.dp,
                glowAccent = if (record.isUsed) obs.success else obs.cyanGlow,
                contentPadding = PaddingValues(16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        Text(
                            text = stringResource(R.string.detail_amount),
                            style = MaterialTheme.typography.labelMedium,
                            color = obs.textSecondary
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "+${FormatUtils.formatTaka(record.amount)}",
                            style = MonoAmountStyle.copy(fontSize = 26.sp),
                            color = if (record.isUsed) obs.success else obs.cyanGlow
                        )
                    }
                    Column(
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        UsageStatusPill(isUsed = record.isUsed)
                        SyncStatusPill(status = record.syncStatus)
                    }
                }
            }

            // Metadata key-value card
            ObsGlassCard(
                cornerRadius = 16.dp,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
            ) {
                DetailRow(
                    label = stringResource(R.string.detail_trx_id),
                    value = record.trxId,
                    isMono = true,
                    onCopy = {
                        clipboard.setText(AnnotatedString(record.trxId))
                        onCopiedMessage("Copied TrxID ${record.trxId}")
                    }
                )
                HorizontalDivider(color = obs.borderMuted.copy(alpha = 0.6f))
                DetailRow(
                    label = stringResource(R.string.detail_sender),
                    value = record.sender
                )
                HorizontalDivider(color = obs.borderMuted.copy(alpha = 0.6f))
                DetailRow(
                    label = stringResource(R.string.detail_sim_slot),
                    value = "${record.simSlot} (${record.source.label})"
                )
                HorizontalDivider(color = obs.borderMuted.copy(alpha = 0.6f))
                DetailRow(
                    label = stringResource(R.string.detail_received_at),
                    value = FormatUtils.formatFullTimestamp(record.timestamp)
                )
                HorizontalDivider(color = obs.borderMuted.copy(alpha = 0.6f))
                DetailRow(
                    label = stringResource(R.string.detail_usage_state),
                    value = if (record.isUsed) {
                        val usedTime = record.usedAt?.let { " • ${FormatUtils.formatTimestamp(it)}" }.orEmpty()
                        "Used (Locked)$usedTime"
                    } else {
                        "Unclaimed (Ready to use)"
                    }
                )
                if (!record.syncMessage.isNullOrBlank()) {
                    HorizontalDivider(color = obs.borderMuted.copy(alpha = 0.6f))
                    DetailRow(
                        label = stringResource(R.string.detail_sync_status),
                        value = "${record.syncStatus.label} — ${record.syncMessage}"
                    )
                }
            }

            // Full SMS text block
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(R.string.detail_raw_sms),
                        style = MaterialTheme.typography.titleSmall,
                        color = obs.textSecondary
                    )
                    TextButton(
                        onClick = {
                            clipboard.setText(AnnotatedString(record.rawSms))
                            onCopiedMessage("Full SMS text copied")
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = stringResource(R.string.cd_copy_value),
                            tint = obs.cyanGlow,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Copy", color = obs.cyanGlow)
                    }
                }
                Text(
                    text = record.rawSms,
                    style = MonoCodeStyle.copy(fontSize = 12.5.sp, lineHeight = 19.sp),
                    color = obs.textPrimary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(obs.inputFill)
                        .border(1.dp, obs.borderMuted, RoundedCornerShape(14.dp))
                        .padding(14.dp)
                )
            }

            // Actions row
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (record.syncStatus != SyncStatus.SYNCED) {
                    ObsOutlinedGlowButton(
                        text = if (isRetrying) "Syncing…" else stringResource(R.string.action_retry_sync),
                        enabled = !isRetrying,
                        onClick = { onRetrySync(record.id) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Sync,
                                contentDescription = null,
                                tint = obs.cyanGlow,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("detail_retry_sync_btn")
                    )
                }
                if (!record.isUsed) {
                    ObsGlowButton(
                        text = stringResource(R.string.action_mark_used),
                        onClick = { onMarkUsed(record.id) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Verified,
                                contentDescription = null,
                                tint = obs.onAccentButton,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("detail_mark_used_btn")
                    )
                }
            }

            TextButton(
                onClick = { showDeleteConfirm = true },
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .testTag("detail_delete_btn")
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = null,
                    tint = obs.dangerCoral,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.action_delete_sms),
                    color = obs.dangerCoral,
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }

    if (showDeleteConfirm) {
        ConfirmActionDialog(
            title = stringResource(R.string.confirm_delete_title),
            body = stringResource(R.string.confirm_delete_body),
            confirmLabel = stringResource(R.string.action_delete),
            onDismiss = { showDeleteConfirm = false },
            onConfirm = {
                showDeleteConfirm = false
                onDeleteConfirmed(record.id)
            }
        )
    }
}

@Composable
private fun DetailRow(
    label: String,
    value: String,
    isMono: Boolean = false,
    onCopy: (() -> Unit)? = null
) {
    val obs = LocalObsColors.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = obs.textMuted,
            modifier = Modifier.width(106.dp)
        )
        Text(
            text = value,
            style = if (isMono) {
                MonoCodeStyle.copy(fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            } else {
                MaterialTheme.typography.bodyMedium
            },
            color = obs.textPrimary,
            modifier = Modifier.weight(1f)
        )
        if (onCopy != null) {
            IconButton(
                onClick = onCopy,
                modifier = Modifier.size(30.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.ContentCopy,
                    contentDescription = stringResource(R.string.cd_copy_value),
                    tint = obs.cyanGlow,
                    modifier = Modifier.size(15.dp)
                )
            }
        }
    }
}

@Composable
fun ConfirmActionDialog(
    title: String,
    body: String,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val obs = LocalObsColors.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = obs.cardTop,
        titleContentColor = obs.textPrimary,
        textContentColor = obs.textSecondary,
        title = {
            Text(text = title, style = MaterialTheme.typography.titleLarge)
        },
        text = {
            Text(text = body, style = MaterialTheme.typography.bodyMedium)
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel), color = obs.textSecondary)
            }
        },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                modifier = Modifier.testTag("confirm_dialog_ok_btn")
            ) {
                Text(confirmLabel, color = obs.dangerCoral, fontWeight = FontWeight.Bold)
            }
        }
    )
}
