package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.PaymentSmsEntity
import com.example.data.model.PaymentProvider
import com.example.data.repository.VerifyTrxOutcome
import com.example.ui.components.ObsBrandEmblem
import com.example.ui.components.ObsGlassCard
import com.example.ui.components.ObsGlowButton
import com.example.ui.components.ObsLabeledTextField
import com.example.ui.components.ObsOutlinedGlowButton
import com.example.ui.components.ProviderLogoBadge
import com.example.ui.components.UsageStatusPill
import com.example.ui.components.accentColor
import com.example.ui.theme.LocalObsColors
import com.example.ui.theme.MonoAmountStyle
import com.example.ui.theme.MonoCodeStyle
import com.example.ui.viewmodel.ObsUiState
import com.example.util.FormatUtils

@Composable
fun VerifyScreen(
    state: ObsUiState,
    onVerify: (trxId: String, provider: PaymentProvider?, markAsUsed: Boolean) -> Unit,
    onClearOutcome: () -> Unit,
    onOpenRecordDetail: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val obs = LocalObsColors.current
    val clipboard = LocalClipboardManager.current

    var trxInput by rememberSaveable { mutableStateOf("") }
    var selectedProviderCode by rememberSaveable { mutableStateOf<String?>(null) }
    val selectedProvider = selectedProviderCode?.let { PaymentProvider.fromCode(it) }

    val selectableProviders = listOf<PaymentProvider?>(
        null,
        PaymentProvider.BKASH,
        PaymentProvider.NAGAD,
        PaymentProvider.ROCKET,
        PaymentProvider.OTHER
    )

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = modifier.fillMaxSize()
    ) {
        // Top Bar
        item(key = "verify_top_bar") {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                ObsBrandEmblem(size = 40.dp, showOuterGlow = true)
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.verify_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = obs.textPrimary
                    )
                    Text(
                        text = stringResource(R.string.verify_lock_badge),
                        style = MaterialTheme.typography.bodySmall,
                        color = obs.success
                    )
                }
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = obs.successBg,
                    border = BorderStroke(0.9.dp, obs.success.copy(alpha = 0.5f))
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = obs.success,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "1x Lock",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = obs.success
                        )
                    }
                }
            }
        }

        // Verify Form Card
        item(key = "verify_form_card") {
            ObsGlassCard(
                cornerRadius = 22.dp,
                glowAccent = obs.cyanGlow.copy(alpha = 0.65f),
                contentPadding = PaddingValues(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = stringResource(R.string.verify_subtitle),
                    style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
                    color = obs.textSecondary
                )

                Spacer(modifier = Modifier.height(14.dp))

                ObsLabeledTextField(
                    label = stringResource(R.string.verify_input_label),
                    value = trxInput,
                    onValueChange = {
                        trxInput = it.uppercase().replace(" ", "")
                        if (state.verifyOutcome != null) onClearOutcome()
                    },
                    placeholder = stringResource(R.string.verify_input_hint),
                    isMonospace = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                    fieldTestTag = "verify_trx_input",
                    trailingIcon = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (trxInput.isNotEmpty()) {
                                IconButton(
                                    onClick = {
                                        trxInput = ""
                                        onClearOutcome()
                                    },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = stringResource(R.string.cd_clear_search),
                                        tint = obs.textSecondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            IconButton(
                                onClick = {
                                    clipboard.getText()?.text?.trim()?.let {
                                        trxInput = it.uppercase().replace(" ", "")
                                        onClearOutcome()
                                    }
                                },
                                modifier = Modifier
                                    .size(36.dp)
                                    .testTag("verify_paste_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentPaste,
                                    contentDescription = stringResource(R.string.cd_paste_clipboard),
                                    tint = obs.cyanGlow,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                )

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = stringResource(R.string.verify_provider_label),
                    style = MaterialTheme.typography.titleSmall,
                    color = obs.textSecondary
                )
                Spacer(modifier = Modifier.height(8.dp))

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(selectableProviders, key = { it?.code ?: "any" }) { provider ->
                        val active = selectedProvider == provider
                        val accent = provider?.accentColor() ?: obs.cyanGlow
                        Surface(
                            onClick = {
                                selectedProviderCode = provider?.code
                                if (state.verifyOutcome != null) onClearOutcome()
                            },
                            shape = RoundedCornerShape(18.dp),
                            color = if (active) accent.copy(alpha = 0.22f) else obs.inputFill,
                            border = BorderStroke(
                                width = if (active) 1.25.dp else 0.9.dp,
                                color = if (active) accent else obs.borderSubtle
                            ),
                            modifier = Modifier
                                .height(38.dp)
                                .testTag("verify_provider_${provider?.code ?: "any"}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 12.dp)
                            ) {
                                if (provider != null) {
                                    ProviderLogoBadge(provider = provider, size = 20.dp)
                                    Spacer(modifier = Modifier.width(6.dp))
                                }
                                Text(
                                    text = provider?.displayName ?: "Any",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (active) obs.textPrimary else obs.textSecondary,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                ObsGlowButton(
                    text = stringResource(R.string.verify_check_and_mark),
                    enabled = trxInput.isNotBlank(),
                    onClick = { onVerify(trxInput, selectedProvider, true) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.VerifiedUser,
                            contentDescription = null,
                            tint = obs.onAccentButton,
                            modifier = Modifier.size(19.dp)
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("verify_check_mark_button")
                )

                Spacer(modifier = Modifier.height(10.dp))

                ObsOutlinedGlowButton(
                    text = stringResource(R.string.verify_check_only),
                    enabled = trxInput.isNotBlank(),
                    onClick = { onVerify(trxInput, selectedProvider, false) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("verify_check_only_button")
                )
            }
        }

        // Animated Result Status Card
        item(key = "verify_result_card") {
            AnimatedContent(
                targetState = state.verifyOutcome,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "verify_outcome_anim"
            ) { outcome ->
                if (outcome != null) {
                    VerifyOutcomeCard(
                        outcome = outcome,
                        onMarkUsedNow = { rec ->
                            onVerify(rec.trxId, rec.provider, true)
                        },
                        onInspect = { id -> onOpenRecordDetail(id) }
                    )
                }
            }
        }

        // Quick-tap list of recent Unused TrxIDs waiting to be claimed
        if (state.recentUnusedPayments.isNotEmpty()) {
            item(key = "verify_unused_header") {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(R.string.verify_quick_unused),
                        style = MaterialTheme.typography.titleMedium,
                        color = obs.textPrimary
                    )
                    Text(
                        text = "Tap to fill",
                        style = MaterialTheme.typography.bodySmall,
                        color = obs.textMuted
                    )
                }
            }

            items(state.recentUnusedPayments, key = { "unused_${it.id}" }) { rec ->
                ObsGlassCard(
                    cornerRadius = 15.dp,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 11.dp),
                    onClick = {
                        trxInput = rec.trxId
                        selectedProviderCode = rec.provider.code
                        onClearOutcome()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("verify_quick_item_${rec.id}")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        ProviderLogoBadge(provider = rec.provider, size = 34.dp)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = rec.trxId,
                                style = MonoCodeStyle.copy(fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold),
                                color = obs.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${rec.provider.displayName} • ${FormatUtils.formatTimestamp(rec.timestamp)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = obs.textMuted
                            )
                        }
                        Text(
                            text = FormatUtils.formatTaka(rec.amount),
                            style = MonoAmountStyle.copy(fontSize = 14.sp),
                            color = obs.pending
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VerifyOutcomeCard(
    outcome: VerifyTrxOutcome,
    onMarkUsedNow: (PaymentSmsEntity) -> Unit,
    onInspect: (Long) -> Unit
) {
    val obs = LocalObsColors.current
    when (outcome) {
        is VerifyTrxOutcome.NewlyMarkedUsed -> {
            OutcomeCardFrame(
                accent = obs.success,
                badgeBg = obs.successBg,
                icon = Icons.Rounded.CheckCircle,
                title = "Verified & Marked Used",
                subtitle = "Moved from Unclaimed to Total Received. Locked against reuse.",
                record = outcome.record,
                footer = {
                    Text(
                        text = "Locked at ${FormatUtils.formatFullTimestamp(outcome.record.usedAt ?: System.currentTimeMillis())}",
                        style = MaterialTheme.typography.bodySmall,
                        color = obs.success
                    )
                },
                onClick = { onInspect(outcome.record.id) },
                testTag = "verify_result_newly_used"
            )
        }

        is VerifyTrxOutcome.ValidUnused -> {
            OutcomeCardFrame(
                accent = obs.cyanGlow,
                badgeBg = obs.cyanBg,
                icon = Icons.Rounded.HourglassTop,
                title = "Valid — Unused TrxID",
                subtitle = "Genuine incoming payment awaiting claim.",
                record = outcome.record,
                footer = {
                    ObsGlowButton(
                        text = stringResource(R.string.action_mark_used),
                        onClick = { onMarkUsedNow(outcome.record) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("verify_inline_mark_used_btn")
                    )
                },
                onClick = { onInspect(outcome.record.id) },
                testTag = "verify_result_valid_unused"
            )
        }

        is VerifyTrxOutcome.AlreadyUsedBlocked -> {
            OutcomeCardFrame(
                accent = obs.dangerCoral,
                badgeBg = obs.dangerBg,
                icon = Icons.Rounded.Block,
                title = "Already Used — Blocked",
                subtitle = "One-time TrxID lock prevented double-claiming this payment.",
                record = outcome.record,
                footer = {
                    Text(
                        text = "Previously claimed: ${outcome.record.usedAt?.let { FormatUtils.formatFullTimestamp(it) } ?: "Earlier"}",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                        color = obs.dangerCoral
                    )
                },
                onClick = { onInspect(outcome.record.id) },
                testTag = "verify_result_already_used"
            )
        }

        is VerifyTrxOutcome.NotFound -> {
            ObsGlassCard(
                cornerRadius = 20.dp,
                glowAccent = obs.borderSubtle,
                contentPadding = PaddingValues(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("verify_result_not_found")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(obs.cardElevated)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SearchOff,
                            contentDescription = null,
                            tint = obs.textSecondary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "TrxID Not Found",
                            style = MaterialTheme.typography.titleMedium,
                            color = obs.textPrimary
                        )
                        Text(
                            text = "No record matched \"${outcome.queryTrxId}\"" +
                                (outcome.providerFilter?.let { " for ${it.displayName}" }.orEmpty()) +
                                ". Check the provider chip or scan your SIM inbox.",
                            style = MaterialTheme.typography.bodySmall,
                            color = obs.textSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OutcomeCardFrame(
    accent: Color,
    badgeBg: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    record: PaymentSmsEntity,
    footer: @Composable () -> Unit,
    onClick: () -> Unit,
    testTag: String
) {
    val obs = LocalObsColors.current
    ObsGlassCard(
        cornerRadius = 20.dp,
        glowAccent = accent,
        contentPadding = PaddingValues(18.dp),
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(badgeBg)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(24.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = accent
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = obs.textSecondary
                )
            }
            UsageStatusPill(isUsed = record.isUsed)
        }

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(obs.inputFill)
                .padding(12.dp)
        ) {
            ProviderLogoBadge(provider = record.provider, size = 38.dp)
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = record.trxId,
                    style = MonoCodeStyle.copy(fontSize = 14.sp, fontWeight = FontWeight.Bold),
                    color = obs.textPrimary
                )
                Text(
                    text = FormatUtils.formatFullTimestamp(record.timestamp),
                    style = MaterialTheme.typography.bodySmall,
                    color = obs.textMuted
                )
            }
            Text(
                text = FormatUtils.formatTaka(record.amount),
                style = MonoAmountStyle.copy(fontSize = 18.sp),
                color = accent
            )
        }

        Spacer(modifier = Modifier.height(12.dp))
        footer()
    }
}
