package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.PaymentProvider
import com.example.data.parser.SmsPaymentParser
import com.example.ui.theme.LocalObsColors
import com.example.ui.theme.MonoAmountStyle
import com.example.ui.theme.MonoCodeStyle
import com.example.util.FormatUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ManualSmsBottomSheet(
    isGatewayOnline: Boolean,
    onDismiss: () -> Unit,
    onSubmitRaw: (sender: String, rawSms: String, forwardNow: Boolean) -> Unit,
    onSubmitStructured: (provider: PaymentProvider, amount: Double, trxId: String, sender: String, forwardNow: Boolean) -> Unit
) {
    val obs = LocalObsColors.current
    val clipboard = LocalClipboardManager.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var selectedTab by remember { mutableIntStateOf(0) }
    var rawSender by remember { mutableStateOf("") }
    var rawSms by remember { mutableStateOf("") }

    var selectedProvider by remember { mutableStateOf(PaymentProvider.BKASH) }
    var manualAmount by remember { mutableStateOf("") }
    var manualTrxId by remember { mutableStateOf("") }
    var manualSender by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val liveParsed by remember(rawSender, rawSms) {
        derivedStateOf {
            if (rawSms.isBlank()) null
            else SmsPaymentParser.parse(rawSender, rawSms, allowFallbackTrx = false)
        }
    }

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
                Text(
                    text = stringResource(R.string.manual_sms_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = obs.textPrimary,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.action_cancel),
                        tint = obs.textSecondary
                    )
                }
            }

            // Segmented mode toggle
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                val tabs = listOf(
                    stringResource(R.string.manual_tab_paste),
                    stringResource(R.string.manual_tab_form)
                )
                tabs.forEachIndexed { idx, title ->
                    val selected = selectedTab == idx
                    Surface(
                        onClick = {
                            selectedTab = idx
                            errorMsg = null
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) obs.cyanBg else obs.inputFill,
                        border = BorderStroke(
                            1.dp,
                            if (selected) obs.cyanGlow else obs.borderSubtle
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("manual_sms_tab_$idx")
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) obs.cyanGlow else obs.textSecondary,
                            modifier = Modifier
                                .padding(vertical = 11.dp)
                                .fillMaxWidth(),
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                }
            }

            if (selectedTab == 0) {
                ObsLabeledTextField(
                    label = stringResource(R.string.detail_sender),
                    value = rawSender,
                    onValueChange = { rawSender = it },
                    placeholder = stringResource(R.string.manual_sender_hint),
                    fieldTestTag = "manual_raw_sender_input"
                )
                ObsLabeledTextField(
                    label = stringResource(R.string.detail_raw_sms),
                    value = rawSms,
                    onValueChange = {
                        rawSms = it
                        errorMsg = null
                    },
                    placeholder = stringResource(R.string.manual_raw_hint),
                    singleLine = false,
                    minLines = 3,
                    maxLines = 5,
                    fieldTestTag = "manual_raw_body_input",
                    trailingIcon = {
                        IconButton(onClick = {
                            clipboard.getText()?.text?.let {
                                rawSms = it
                                errorMsg = null
                            }
                        }) {
                            Icon(
                                imageVector = Icons.Rounded.ContentPaste,
                                contentDescription = stringResource(R.string.cd_paste_clipboard),
                                tint = obs.cyanGlow
                            )
                        }
                    }
                )

                // Live auto-parse preview chip
                liveParsed?.let { parsed ->
                    ObsGlassCard(
                        cornerRadius = 14.dp,
                        glowAccent = if (parsed.amount > 0) obs.cyanGlow else obs.borderSubtle,
                        contentPadding = PaddingValues(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            ProviderLogoBadge(provider = parsed.provider, size = 34.dp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Detected: ${parsed.provider.displayName}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = obs.textPrimary
                                )
                                Text(
                                    text = if (parsed.trxId.isNotBlank()) "TrxID: ${parsed.trxId}" else "Auto-reference will be assigned",
                                    style = MonoCodeStyle.copy(fontSize = 11.5.sp),
                                    color = obs.textSecondary
                                )
                            }
                            Text(
                                text = if (parsed.amount > 0) FormatUtils.formatTaka(parsed.amount) else "No amount",
                                style = MonoAmountStyle.copy(fontSize = 14.sp),
                                color = if (parsed.amount > 0) obs.cyanGlow else obs.pending
                            )
                        }
                    }
                }
            } else {
                Text(
                    text = stringResource(R.string.detail_provider),
                    style = MaterialTheme.typography.titleSmall,
                    color = obs.textSecondary
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    PaymentProvider.entries.forEach { provider ->
                        val active = selectedProvider == provider
                        FilterChip(
                            selected = active,
                            onClick = { selectedProvider = provider },
                            label = {
                                Text(
                                    text = if (provider == PaymentProvider.OTHER) "Other" else provider.displayName,
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = provider.accentColor().copy(alpha = 0.22f),
                                selectedLabelColor = obs.textPrimary,
                                containerColor = obs.inputFill,
                                labelColor = obs.textSecondary
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = active,
                                borderColor = obs.borderSubtle,
                                selectedBorderColor = provider.accentColor()
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                ObsLabeledTextField(
                    label = stringResource(R.string.detail_amount),
                    value = manualAmount,
                    onValueChange = {
                        manualAmount = it.filter { ch -> ch.isDigit() || ch == '.' }
                        errorMsg = null
                    },
                    placeholder = stringResource(R.string.manual_amount_hint),
                    isMonospace = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    fieldTestTag = "manual_amount_input"
                )
                ObsLabeledTextField(
                    label = stringResource(R.string.detail_trx_id),
                    value = manualTrxId,
                    onValueChange = {
                        manualTrxId = it.uppercase().replace(" ", "")
                        errorMsg = null
                    },
                    placeholder = stringResource(R.string.manual_trx_hint),
                    isMonospace = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                    fieldTestTag = "manual_trx_input"
                )
                ObsLabeledTextField(
                    label = stringResource(R.string.detail_sender),
                    value = manualSender,
                    onValueChange = { manualSender = it },
                    placeholder = selectedProvider.defaultSender,
                    fieldTestTag = "manual_sender_input"
                )
            }

            if (!errorMsg.isNullOrBlank()) {
                Text(
                    text = errorMsg.orEmpty(),
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                    color = obs.dangerCoral,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(obs.dangerBg, RoundedCornerShape(10.dp))
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                ObsOutlinedGlowButton(
                    text = stringResource(R.string.manual_save_only_cta),
                    onClick = {
                        validateAndSubmit(
                            selectedTab, rawSender, rawSms, selectedProvider,
                            manualAmount, manualTrxId, manualSender,
                            forwardNow = false,
                            onError = { errorMsg = it },
                            onSubmitRaw = onSubmitRaw,
                            onSubmitStructured = onSubmitStructured
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("manual_save_queue_btn")
                )
                ObsGlowButton(
                    text = stringResource(if (isGatewayOnline) R.string.manual_save_cta else R.string.manual_save_only_cta),
                    onClick = {
                        validateAndSubmit(
                            selectedTab, rawSender, rawSms, selectedProvider,
                            manualAmount, manualTrxId, manualSender,
                            forwardNow = isGatewayOnline,
                            onError = { errorMsg = it },
                            onSubmitRaw = onSubmitRaw,
                            onSubmitStructured = onSubmitStructured
                        )
                    },
                    modifier = Modifier
                        .weight(1.15f)
                        .testTag("manual_save_forward_btn")
                )
            }
        }
    }
}

private fun validateAndSubmit(
    tab: Int,
    rawSender: String,
    rawSms: String,
    provider: PaymentProvider,
    manualAmount: String,
    manualTrxId: String,
    manualSender: String,
    forwardNow: Boolean,
    onError: (String) -> Unit,
    onSubmitRaw: (String, String, Boolean) -> Unit,
    onSubmitStructured: (PaymentProvider, Double, String, String, Boolean) -> Unit
) {
    if (tab == 0) {
        if (rawSms.isBlank()) {
            onError("Paste an SMS message to parse.")
            return
        }
        val parsed = SmsPaymentParser.parse(rawSender, rawSms, allowFallbackTrx = true)
        if (parsed.amount <= 0.0) {
            onError("Could not detect a Taka (Tk / ৳ / BDT) amount in this text.")
            return
        }
        onSubmitRaw(rawSender.trim(), rawSms.trim(), forwardNow)
    } else {
        val amount = manualAmount.toDoubleOrNull()
        if (amount == null || amount <= 0.0) {
            onError("Enter a valid Taka amount greater than 0.")
            return
        }
        if (manualTrxId.trim().length < 4) {
            onError("Enter a valid Transaction ID (at least 4 characters).")
            return
        }
        onSubmitStructured(provider, amount, manualTrxId.trim(), manualSender.trim(), forwardNow)
    }
}
