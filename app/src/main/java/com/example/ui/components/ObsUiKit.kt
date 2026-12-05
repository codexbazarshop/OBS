package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import com.example.data.model.AppThemeColor
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.PaymentSmsEntity
import com.example.data.model.SyncStatus
import com.example.ui.theme.LocalObsColors
import com.example.ui.theme.MonoAmountStyle
import com.example.ui.theme.MonoCodeStyle
import com.example.util.FormatUtils

/**
 * Signature frosted dark-slate card matching the OBS dark navy mockup aesthetic.
 */
@Composable
fun ObsGlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 20.dp,
    glowAccent: Color? = null,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val obs = LocalObsColors.current
    val shape = RoundedCornerShape(cornerRadius)
    val isCustomGradient = obs.useCustomColors && obs.accentStops.size >= 2
    val isSemanticAccent = glowAccent != null && (
        glowAccent == obs.danger || glowAccent == obs.dangerCoral ||
            glowAccent == obs.success || glowAccent == obs.pending
        )
    val borderBrush = when {
        isCustomGradient && glowAccent != null && !isSemanticAccent -> {
            Brush.linearGradient(colors = obs.accentStops.map { it.copy(alpha = 0.88f) })
        }
        isCustomGradient && glowAccent == null -> {
            Brush.linearGradient(colors = obs.accentStops.map { it.copy(alpha = if (obs.isLightTheme) 0.44f else 0.42f) })
        }
        glowAccent != null -> {
            Brush.verticalGradient(
                colors = listOf(
                    glowAccent.copy(alpha = 0.72f),
                    glowAccent.copy(alpha = 0.30f),
                    glowAccent.copy(alpha = 0.52f)
                )
            )
        }
        else -> {
            Brush.verticalGradient(
                colors = listOf(
                    obs.borderSubtle.copy(alpha = 0.85f),
                    obs.borderMuted.copy(alpha = 0.55f),
                    obs.borderSubtle.copy(alpha = 0.70f)
                )
            )
        }
    }

    val bgBrush = when {
        isCustomGradient && obs.isLightTheme -> {
            Brush.linearGradient(
                colors = listOf(
                    obs.cardTop.copy(alpha = 0.96f),
                    obs.cardBottom.copy(alpha = 0.94f)
                )
            )
        }
        isCustomGradient -> {
            Brush.linearGradient(
                colors = listOf(
                    obs.cardTop.copy(alpha = 0.86f),
                    obs.cardBottom.copy(alpha = 0.91f)
                )
            )
        }
        obs.isLightTheme -> {
            Brush.verticalGradient(
                colors = listOf(
                    obs.cardTop.copy(alpha = 0.96f),
                    obs.cardBottom.copy(alpha = 0.94f)
                )
            )
        }
        else -> {
            Brush.verticalGradient(
                colors = listOf(
                    obs.cardTop.copy(alpha = 0.80f),
                    obs.cardBottom.copy(alpha = 0.88f)
                )
            )
        }
    }

    Column(
        modifier = modifier
            .then(
                if (glowAccent != null) {
                    Modifier.drawBehind {
                        drawRoundRect(
                            color = glowAccent.copy(alpha = 0.08f),
                            cornerRadius = CornerRadius(cornerRadius.toPx(), cornerRadius.toPx()),
                            style = Stroke(width = 6.dp.toPx())
                        )
                    }
                } else {
                    Modifier
                }
            )
            .clip(shape)
            .background(bgBrush)
            .border(width = if (glowAccent != null) 1.25.dp else 1.dp, brush = borderBrush, shape = shape)
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = ripple(color = obs.cyanGlow.copy(alpha = 0.25f)),
                        onClick = onClick
                    )
                } else {
                    Modifier
                }
            )
            .padding(contentPadding),
        content = content
    )
}

/**
 * Primary vibrant blue-to-cyan gradient pill button inspired by the Gateway Connect mockup.
 */
@Composable
fun ObsGlowButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: (@Composable () -> Unit)? = null
) {
    val obs = LocalObsColors.current
    val shape = RoundedCornerShape(26.dp)
    val activeStops = if (obs.accentStops.size >= 2) obs.accentStops else listOf(obs.gradientBlue, obs.gradientCyan)
    val gradient = if (enabled) {
        Brush.horizontalGradient(activeStops)
    } else {
        Brush.horizontalGradient(
            listOf(obs.borderSubtle.copy(alpha = 0.5f), obs.borderMuted.copy(alpha = 0.5f))
        )
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .defaultMinSize(minHeight = 52.dp)
            .then(
                if (enabled) {
                    Modifier.drawBehind {
                        drawRoundRect(
                            brush = Brush.horizontalGradient(
                                activeStops.map { it.copy(alpha = 0.32f) }
                            ),
                            cornerRadius = CornerRadius(26.dp.toPx(), 26.dp.toPx()),
                            style = Stroke(width = 8.dp.toPx())
                        )
                    }
                } else {
                    Modifier
                }
            )
            .clip(shape)
            .background(gradient)
            .clickable(
                enabled = enabled,
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = Color.White.copy(alpha = 0.35f)),
                onClick = onClick
            )
            .padding(horizontal = 22.dp, vertical = 13.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (leadingIcon != null) {
                leadingIcon()
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                ),
                color = if (enabled) obs.onAccentButton else obs.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Glowing cyan outlined pill button ("Test Connection", "Test Ping").
 */
@Composable
fun ObsOutlinedGlowButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    accent: Color? = null,
    leadingIcon: (@Composable () -> Unit)? = null
) {
    val obs = LocalObsColors.current
    val resolvedAccent = accent ?: obs.cyanGlow
    val shape = RoundedCornerShape(26.dp)
    val useMultiBorder = enabled && accent == null && obs.useCustomColors && obs.accentStops.size >= 2
    val borderMod = if (useMultiBorder) {
        Modifier.border(
            width = 1.45.dp,
            brush = Brush.horizontalGradient(obs.accentStops.map { it.copy(alpha = 0.90f) }),
            shape = shape
        )
    } else {
        Modifier.border(
            width = 1.35.dp,
            color = if (enabled) resolvedAccent.copy(alpha = 0.78f) else obs.borderMuted,
            shape = shape
        )
    }
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .clip(shape)
            .background(
                if (useMultiBorder) {
                    Brush.horizontalGradient(obs.accentStops.map { it.copy(alpha = 0.13f) })
                } else {
                    Brush.horizontalGradient(
                        listOf(
                            resolvedAccent.copy(alpha = if (enabled) 0.08f else 0.03f),
                            resolvedAccent.copy(alpha = if (enabled) 0.08f else 0.03f)
                        )
                    )
                }
            )
            .then(borderMod)
            .clickable(
                enabled = enabled,
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = resolvedAccent.copy(alpha = 0.25f)),
                onClick = onClick
            )
            .padding(horizontal = 18.dp, vertical = 12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (leadingIcon != null) {
                leadingIcon()
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = if (enabled) resolvedAccent else obs.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Dashed-border pill button matching "+ Add Manual SMS" in Settings mockup.
 */
@Composable
fun ObsDashedActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val obs = LocalObsColors.current
    val shape = RoundedCornerShape(24.dp)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .clip(shape)
            .background(obs.cyanGlow.copy(alpha = 0.05f))
            .drawBehind {
                drawRoundRect(
                    color = obs.cyanSoft.copy(alpha = 0.65f),
                    cornerRadius = CornerRadius(24.dp.toPx(), 24.dp.toPx()),
                    style = Stroke(
                        width = 1.25.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 9f), 0f)
                    )
                )
            }
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 11.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium.copy(fontSize = 13.sp),
            color = obs.cyanGlow,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Prominent red danger pill button ("Disconnect Gateway").
 */
@Composable
fun ObsDangerButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val obs = LocalObsColors.current
    Button(
        onClick = onClick,
        shape = RoundedCornerShape(26.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = obs.danger,
            contentColor = Color.White
        ),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        modifier = modifier.defaultMinSize(minHeight = 50.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Circular glowing cyan "+" button for top bars.
 */
@Composable
fun CirclePlusButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val obs = LocalObsColors.current
    val isMulti = obs.useCustomColors && obs.accentStops.size >= 2
    IconButton(
        onClick = onClick,
        modifier = modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(obs.cyanGlow.copy(alpha = 0.12f))
            .then(
                if (isMulti) {
                    Modifier.border(1.5.dp, Brush.sweepGradient(obs.accentStops + obs.accentStops.first()), CircleShape)
                } else {
                    Modifier.border(1.25.dp, obs.cyanGlow.copy(alpha = 0.72f), CircleShape)
                }
            )
    ) {
        Icon(
            imageVector = Icons.Rounded.Add,
            contentDescription = stringResource(R.string.cd_add_manual_sms),
            tint = obs.cyanGlow,
            modifier = Modifier.size(22.dp)
        )
    }
}

/**
 * Compact Online / Offline pill toggle matching the mockup top bar.
 */
@Composable
fun OnlineStatusPillSwitch(
    isOnline: Boolean,
    onToggle: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val obs = LocalObsColors.current
    val dotColor by animateColorAsState(
        targetValue = if (isOnline) obs.cyanGlow else obs.textMuted,
        animationSpec = tween(200),
        label = "online_dot"
    )
    val borderColor by animateColorAsState(
        targetValue = if (isOnline) obs.cyanGlow.copy(alpha = 0.75f) else obs.borderSubtle,
        animationSpec = tween(200),
        label = "online_border"
    )

    val useMultiOnline = isOnline && obs.useCustomColors && obs.accentStops.size >= 2
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .height(40.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(obs.cardBottom.copy(alpha = 0.90f))
            .then(
                if (useMultiOnline) {
                    Modifier.border(1.35.dp, Brush.horizontalGradient(obs.accentStops), RoundedCornerShape(22.dp))
                } else {
                    Modifier.border(1.2.dp, borderColor, RoundedCornerShape(22.dp))
                }
            )
            .clickable { onToggle(!isOnline) }
            .padding(start = 10.dp, end = 6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(dotColor)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = stringResource(if (isOnline) R.string.status_online else R.string.status_offline),
            style = MaterialTheme.typography.labelMedium,
            color = if (isOnline) obs.textPrimary else obs.textSecondary,
            maxLines = 1
        )
        Spacer(modifier = Modifier.width(6.dp))
        // Compact pill track
        val trackColor by animateColorAsState(
            targetValue = if (isOnline) obs.cyanGlow else obs.borderSubtle,
            animationSpec = tween(180),
            label = "track_color"
        )
        Box(
            contentAlignment = if (isOnline) Alignment.CenterEnd else Alignment.CenterStart,
            modifier = Modifier
                .width(34.dp)
                .height(20.dp)
                .clip(CircleShape)
                .then(
                    if (useMultiOnline) {
                        Modifier.background(Brush.horizontalGradient(obs.accentStops))
                    } else {
                        Modifier.background(trackColor)
                    }
                )
                .padding(2.dp)
        ) {
            val activeThumb = if (obs.cyanGlow.luminance() > 0.55f || (obs.themeColor == AppThemeColor.BLACK && !obs.useCustomColors)) {
                obs.onAccentButton
            } else {
                Color.White
            }
            Box(
                modifier = Modifier
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(if (isOnline) activeThumb else Color.White)
            )
        }
    }
}

@Composable
fun ObsSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val obs = LocalObsColors.current
    val checkedThumb = if (obs.cyanGlow.luminance() > 0.55f || (obs.themeColor == AppThemeColor.BLACK && !obs.useCustomColors)) {
        obs.onAccentButton
    } else {
        Color.White
    }
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = modifier,
        colors = SwitchDefaults.colors(
            checkedThumbColor = checkedThumb,
            checkedTrackColor = obs.cyanGlow,
            checkedBorderColor = obs.cyanGlow,
            uncheckedThumbColor = obs.textSecondary,
            uncheckedTrackColor = obs.inputFill,
            uncheckedBorderColor = obs.borderSubtle
        )
    )
}

@Composable
fun ObsLabeledTextField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    fieldTestTag: String = "",
    isError: Boolean = false,
    errorText: String? = null,
    singleLine: Boolean = true,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else 5,
    isMonospace: Boolean = false,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null
) {
    val obs = LocalObsColors.current
    Column(modifier = modifier.fillMaxWidth()) {
        if (label.isNotEmpty()) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                color = obs.textSecondary,
                modifier = Modifier.padding(bottom = 6.dp)
            )
        }
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = {
                Text(
                    text = placeholder,
                    style = MaterialTheme.typography.bodyMedium,
                    color = obs.textMuted,
                    maxLines = if (singleLine) 1 else 2,
                    overflow = TextOverflow.Ellipsis
                )
            },
            textStyle = if (isMonospace) {
                MonoCodeStyle.copy(color = obs.textPrimary, fontSize = 14.sp)
            } else {
                MaterialTheme.typography.bodyLarge.copy(color = obs.textPrimary, fontSize = 14.5.sp)
            },
            singleLine = singleLine,
            minLines = minLines,
            maxLines = maxLines,
            isError = isError,
            keyboardOptions = keyboardOptions,
            visualTransformation = visualTransformation,
            leadingIcon = leadingIcon,
            trailingIcon = trailingIcon,
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = obs.inputFill.copy(alpha = 0.92f),
                unfocusedContainerColor = obs.inputFill.copy(alpha = 0.72f),
                errorContainerColor = obs.dangerBg.copy(alpha = 0.45f),
                focusedBorderColor = obs.cyanGlow,
                unfocusedBorderColor = obs.borderSubtle,
                errorBorderColor = obs.dangerCoral,
                cursorColor = obs.cyanGlow
            ),
            modifier = Modifier
                .fillMaxWidth()
                .then(if (fieldTestTag.isNotEmpty()) Modifier.testTag(fieldTestTag) else Modifier)
        )
        if (isError && !errorText.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = errorText,
                style = MaterialTheme.typography.bodySmall,
                color = obs.dangerCoral
            )
        }
    }
}

@Composable
fun UsageStatusPill(
    isUsed: Boolean,
    modifier: Modifier = Modifier
) {
    val obs = LocalObsColors.current
    val textColor = if (isUsed) obs.success else obs.pending
    val bgColor = if (isUsed) obs.successBg else obs.pendingBg
    Surface(
        color = bgColor,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(0.8.dp, textColor.copy(alpha = 0.45f)),
        modifier = modifier
    ) {
        Text(
            text = stringResource(if (isUsed) R.string.status_used else R.string.status_unused),
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = textColor,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.5.dp)
        )
    }
}

@Composable
fun SyncStatusPill(
    status: SyncStatus,
    modifier: Modifier = Modifier
) {
    val obs = LocalObsColors.current
    val (color, bg, icon, labelRes) = when (status) {
        SyncStatus.SYNCED -> Quad(obs.cyanGlow, obs.cyanBg, Icons.Rounded.CheckCircle, R.string.status_synced)
        SyncStatus.FAILED -> Quad(obs.dangerCoral, obs.dangerBg, Icons.Rounded.ErrorOutline, R.string.status_failed)
        SyncStatus.PENDING -> Quad(obs.textSecondary, obs.cardElevated, Icons.Rounded.Schedule, R.string.status_pending)
    }
    Surface(
        color = bg,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(0.75.dp, color.copy(alpha = 0.4f)),
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(11.dp)
            )
            Spacer(modifier = Modifier.width(3.dp))
            Text(
                text = stringResource(labelRes),
                style = MaterialTheme.typography.labelSmall,
                color = color,
                maxLines = 1
            )
        }
    }
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

/**
 * Payment SMS transaction card shared between Home and History screens.
 */
@Composable
fun PaymentSmsRowCard(
    record: PaymentSmsEntity,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    showDeleteAction: Boolean = false,
    onDeleteClick: (() -> Unit)? = null
) {
    val obs = LocalObsColors.current
    ObsGlassCard(
        cornerRadius = 18.dp,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        onClick = onClick,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            ProviderLogoBadge(
                provider = record.provider,
                size = 44.dp
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = record.provider.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        color = obs.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (record.sender.isNotBlank() && !record.sender.equals(record.provider.displayName, ignoreCase = true)) {
                        Text(
                            text = "• ${record.sender}",
                            style = MaterialTheme.typography.bodySmall,
                            color = obs.textMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Text(
                    text = "TrxID: ${record.trxId}",
                    style = MonoCodeStyle.copy(fontSize = 11.5.sp),
                    color = obs.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = FormatUtils.formatTimestamp(record.timestamp),
                    style = MaterialTheme.typography.bodySmall,
                    color = obs.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    text = "+${FormatUtils.formatTaka(record.amount)}",
                    style = MonoAmountStyle.copy(fontSize = 14.5.sp),
                    color = if (record.isUsed) obs.success else obs.cyanGlow,
                    maxLines = 1
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    UsageStatusPill(isUsed = record.isUsed)
                    if (record.syncStatus == SyncStatus.FAILED || showDeleteAction) {
                        SyncStatusPill(status = record.syncStatus)
                    }
                }
            }

            if (showDeleteAction && onDeleteClick != null) {
                Spacer(modifier = Modifier.width(2.dp))
                IconButton(
                    onClick = onDeleteClick,
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("delete_sms_${record.id}")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = stringResource(R.string.cd_delete_sms),
                        tint = obs.textMuted,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }
    }
}
