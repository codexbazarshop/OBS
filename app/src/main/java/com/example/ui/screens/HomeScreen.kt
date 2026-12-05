package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.MarkEmailRead
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.CustomBgMediaType
import com.example.data.model.TimeFilter
import com.example.ui.components.CirclePlusButton
import com.example.ui.components.ObsBrandEmblem
import com.example.ui.components.ObsDashedActionButton
import com.example.ui.components.ObsGlassCard
import com.example.ui.components.ObsOutlinedGlowButton
import com.example.ui.components.OnlineStatusPillSwitch
import com.example.ui.components.PaymentSmsRowCard
import com.example.ui.theme.LocalObsColors
import com.example.ui.theme.MonoAmountStyle
import com.example.ui.viewmodel.ObsUiState
import com.example.util.FormatUtils
import com.example.util.WeekDayItem

@Composable
fun HomeScreen(
    state: ObsUiState,
    onToggleOnline: (Boolean) -> Unit,
    onAddManualSms: () -> Unit,
    onSelectTimeFilter: (TimeFilter) -> Unit,
    onToggleCumulative: (Boolean) -> Unit,
    onToggleWeekDay: (Int) -> Unit,
    onOpenRecordDetail: (Long) -> Unit,
    onRetryFailed: () -> Unit,
    onSyncUsedStatus: () -> Unit,
    onToggleVideoSound: (Boolean) -> Unit,
    onOpenUnclaimedHistory: () -> Unit,
    onOpenUsedHistory: () -> Unit,
    onInjectSample: () -> Unit,
    modifier: Modifier = Modifier
) {
    val obs = LocalObsColors.current
    val greeting = when (FormatUtils.greetingResType()) {
        0 -> stringResource(R.string.greeting_morning)
        1 -> stringResource(R.string.greeting_afternoon)
        2 -> stringResource(R.string.greeting_evening)
        else -> stringResource(R.string.greeting_night)
    }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = modifier.fillMaxSize()
    ) {
        // 1. Top Bar
        item(key = "home_top_bar") {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                ObsBrandEmblem(size = 44.dp, showOuterGlow = true)
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = greeting,
                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.5.sp),
                        color = obs.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(if (state.config.isOnline) obs.cyanGlow else obs.textMuted)
                        )
                        Text(
                            text = stringResource(
                                if (state.config.isOnline) R.string.gateway_status_online
                                else R.string.gateway_status_offline
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = if (state.config.isOnline) obs.cyanSoft else obs.textMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(modifier = Modifier.width(6.dp))
                if (state.config.customBgType == CustomBgMediaType.VIDEO && state.config.customBgPath.isNotBlank()) {
                    val soundOn = state.config.customBgVideoSoundEnabled && state.config.customBgVideoVolume > 0.01f
                    IconButton(
                        onClick = { onToggleVideoSound(!soundOn) },
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(if (soundOn) obs.cyanBg else obs.cardBottom.copy(alpha = 0.85f))
                            .border(
                                width = 1.dp,
                                color = if (soundOn) obs.cyanGlow.copy(alpha = 0.7f) else obs.borderSubtle,
                                shape = CircleShape
                            )
                            .testTag("home_video_sound_toggle")
                    ) {
                        Icon(
                            imageVector = if (soundOn) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                            contentDescription = stringResource(R.string.cd_toggle_video_sound),
                            tint = if (soundOn) obs.cyanGlow else obs.textMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                }
                OnlineStatusPillSwitch(
                    isOnline = state.config.isOnline,
                    onToggle = onToggleOnline,
                    modifier = Modifier.testTag("home_online_toggle")
                )
                Spacer(modifier = Modifier.width(8.dp))
                CirclePlusButton(
                    onClick = onAddManualSms,
                    modifier = Modifier.testTag("home_add_sms_button")
                )
            }
        }

        // 2. Top Summary Grid (Left Today's SMS circular ring + Right 2 stacked cards)
        item(key = "home_summary_grid") {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(194.dp)
            ) {
                TodaysSmsRingCard(
                    smsCount = state.todaySmsCount,
                    claimedPercent = state.todayClaimedPercent,
                    claimedCount = state.todayClaimedCount,
                    unclaimedCount = state.todayUnclaimedCount,
                    modifier = Modifier
                        .weight(0.95f)
                        .fillMaxHeight()
                        .testTag("home_todays_sms_card")
                )
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .weight(1.15f)
                        .fillMaxHeight()
                ) {
                    BalanceAccentCard(
                        title = stringResource(R.string.card_unclaimed),
                        amount = state.todayUnclaimedAmount,
                        subtitle = "${state.todayUnclaimedCount} unclaimed",
                        accent = obs.pending,
                        icon = Icons.Rounded.HourglassTop,
                        onClick = onOpenUnclaimedHistory,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .testTag("home_unclaimed_card")
                    )
                    BalanceAccentCard(
                        title = stringResource(R.string.card_total_received),
                        amount = state.todayReceivedAmount,
                        subtitle = "${state.todayClaimedCount} used",
                        accent = obs.cyanGlow,
                        icon = Icons.Rounded.CheckCircleOutline,
                        onClick = onOpenUsedHistory,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .testTag("home_total_received_card")
                    )
                }
            }
        }

        // 3. Time Filters + Exact / Cumulative Toggle + Compact Status Pill + Weekly Day Strip
        item(key = "home_filters_section") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (state.selectedWeekDayIndex != null) {
                            val d = state.weekDays.firstOrNull { it.index == state.selectedWeekDayIndex }
                            "Day: ${d?.label.orEmpty()} ${d?.dayOfMonth ?: ""}"
                        } else {
                            "Filter: ${state.selectedTimeFilter.label}"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = obs.textSecondary
                    )
                    ExactCumulativeToggle(
                        isCumulative = state.isCumulativeMode,
                        onToggle = onToggleCumulative
                    )
                }

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(TimeFilter.entries, key = { it.name }) { filter ->
                        val active = state.selectedWeekDayIndex == null && state.selectedTimeFilter == filter
                        Surface(
                            onClick = { onSelectTimeFilter(filter) },
                            shape = RoundedCornerShape(20.dp),
                            color = if (active) obs.cyanBg else obs.cardBottom.copy(alpha = 0.78f),
                            border = BorderStroke(
                                width = if (active) 1.2.dp else 0.9.dp,
                                color = if (active) obs.cyanGlow else obs.borderSubtle
                            ),
                            modifier = Modifier
                                .height(36.dp)
                                .testTag("time_filter_${filter.name.lowercase()}")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 13.dp)
                            ) {
                                Text(
                                    text = filter.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (active) obs.cyanGlow else obs.textSecondary,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                // Compact Status Pill: Claimed · Pending · Resets 12:00 AM
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = obs.cardTop.copy(alpha = 0.65f),
                    border = BorderStroke(0.9.dp, obs.borderSubtle.copy(alpha = 0.85f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_daily_status_pill")
                ) {
                    Text(
                        text = "Used: ${FormatUtils.formatTakaCompact(state.filteredClaimedAmount)} · Unclaimed: ${FormatUtils.formatTakaCompact(state.filteredPendingAmount)} · Resets 12:00 AM",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.5.sp,
                            fontFeatureSettings = "tnum"
                        ),
                        color = obs.textSecondary,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }

                // Compact Weekly Day Strip (Sat .. Fri)
                WeeklyDayStrip(
                    days = state.weekDays,
                    daysWithRecords = state.weekDayHasRecords,
                    selectedDayIndex = state.selectedWeekDayIndex,
                    onDayClick = onToggleWeekDay
                )
            }
        }

        // 4. Recent Payment SMS header
        item(key = "home_recent_header") {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.section_recent_sms),
                        style = MaterialTheme.typography.titleLarge,
                        color = obs.textPrimary
                    )
                    Surface(
                        shape = CircleShape,
                        color = obs.cyanBg,
                        border = BorderStroke(0.8.dp, obs.cyanGlow.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = state.homeFilteredPayments.size.toString(),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = obs.cyanGlow,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (state.config.isConfigured && state.config.isOnline && state.recentUnusedPayments.isNotEmpty()) {
                        Surface(
                            onClick = { if (!state.isSyncingClaims) onSyncUsedStatus() },
                            shape = RoundedCornerShape(16.dp),
                            color = obs.cyanBg,
                            border = BorderStroke(0.8.dp, obs.cyanGlow.copy(alpha = 0.5f)),
                            modifier = Modifier.testTag("home_sync_used_chip")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            ) {
                                if (state.isSyncingClaims) {
                                    CircularProgressIndicator(
                                        strokeWidth = 1.6.dp,
                                        color = obs.cyanGlow,
                                        modifier = Modifier.size(11.dp)
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.Sync,
                                        contentDescription = stringResource(R.string.cd_sync_used_status),
                                        tint = obs.cyanGlow,
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (state.isSyncingClaims) "Checking…" else stringResource(R.string.action_sync_used_short),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = obs.cyanGlow
                                )
                            }
                        }
                    }
                    if (state.unsentQueueCount > 0) {
                        Surface(
                            onClick = onRetryFailed,
                            shape = RoundedCornerShape(16.dp),
                            color = obs.dangerBg,
                            border = BorderStroke(0.8.dp, obs.dangerCoral.copy(alpha = 0.55f)),
                            modifier = Modifier.testTag("home_retry_queue_chip")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Sync,
                                    contentDescription = null,
                                    tint = obs.dangerCoral,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "${state.unsentQueueCount} queued",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = obs.dangerCoral
                                )
                            }
                        }
                    }
                }
            }
        }

        // 5. Recent Payment SMS list or clean empty state
        if (state.homeFilteredPayments.isEmpty()) {
            item(key = "home_empty_state") {
                ObsGlassCard(
                    cornerRadius = 20.dp,
                    contentPadding = PaddingValues(22.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(54.dp)
                                .clip(CircleShape)
                                .background(obs.cyanBg)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MarkEmailRead,
                                contentDescription = null,
                                tint = obs.cyanGlow,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = stringResource(R.string.empty_home_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = obs.textPrimary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = stringResource(R.string.empty_home_body),
                            style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
                            color = obs.textSecondary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            ObsDashedActionButton(
                                text = stringResource(R.string.settings_add_manual),
                                onClick = onAddManualSms,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("empty_add_manual_btn")
                            )
                            ObsOutlinedGlowButton(
                                text = "Sample SMS",
                                onClick = onInjectSample,
                                modifier = Modifier
                                    .weight(0.9f)
                                    .testTag("empty_inject_sample_btn")
                            )
                        }
                    }
                }
            }
        } else {
            items(
                items = state.homeFilteredPayments,
                key = { it.id }
            ) { record ->
                PaymentSmsRowCard(
                    record = record,
                    onClick = { onOpenRecordDetail(record.id) },
                    modifier = Modifier.testTag("home_sms_card_${record.id}")
                )
            }
        }
    }
}

@Composable
private fun TodaysSmsRingCard(
    smsCount: Int,
    claimedPercent: Int,
    claimedCount: Int,
    unclaimedCount: Int,
    modifier: Modifier = Modifier
) {
    val obs = LocalObsColors.current
    val animatedSweep by animateFloatAsState(
        targetValue = (claimedPercent / 100f) * 360f,
        animationSpec = tween(durationMillis = 600),
        label = "ring_sweep"
    )

    ObsGlassCard(
        cornerRadius = 20.dp,
        glowAccent = obs.cyanGlow,
        contentPadding = PaddingValues(14.dp),
        modifier = modifier
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxSize()
        ) {
            Text(
                text = stringResource(R.string.card_todays_sms),
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = obs.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(104.dp)
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val stroke = 9.dp.toPx()
                    val inset = stroke / 2f
                    val arcSize = Size(size.width - stroke, size.height - stroke)
                    val topLeft = Offset(inset, inset)

                    // Subtle background track
                    drawArc(
                        color = obs.ringTrack,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )

                    // Active claimed progress sweep
                    if (animatedSweep > 0.5f) {
                        val ringStops = if (obs.useCustomColors && obs.accentStops.size >= 2) {
                            obs.accentStops + obs.accentStops.first()
                        } else {
                            listOf(obs.gradientBlue, obs.cyanGlow, obs.success, obs.gradientBlue)
                        }
                        drawArc(
                            brush = Brush.sweepGradient(colors = ringStops),
                            startAngle = -90f,
                            sweepAngle = animatedSweep,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = stroke, cap = StrokeCap.Round)
                        )
                    } else if (smsCount > 0) {
                        // Tiny glowing indicator when SMS exist but 0% claimed yet
                        drawArc(
                            color = obs.pending.copy(alpha = 0.85f),
                            startAngle = -90f,
                            sweepAngle = 14f,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = stroke, cap = StrokeCap.Round)
                        )
                    }
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = smsCount.toString(),
                        style = MonoAmountStyle.copy(fontSize = 26.sp, lineHeight = 28.sp),
                        color = obs.textPrimary
                    )
                    Text(
                        text = "$claimedPercent%",
                        style = MonoAmountStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.Medium),
                        color = obs.cyanGlow
                    )
                }
            }

            Text(
                text = "$claimedCount used · $unclaimedCount unclaimed",
                style = MaterialTheme.typography.labelSmall,
                color = obs.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun BalanceAccentCard(
    title: String,
    amount: Double,
    subtitle: String,
    accent: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val obs = LocalObsColors.current
    ObsGlassCard(
        cornerRadius = 18.dp,
        glowAccent = accent.copy(alpha = 0.72f),
        contentPadding = PaddingValues(horizontal = 13.dp, vertical = 10.dp),
        onClick = onClick,
        modifier = modifier
    ) {
        Column(
            verticalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxSize()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = obs.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(15.dp)
                )
            }

            Text(
                text = FormatUtils.formatTaka(amount),
                style = MonoAmountStyle.copy(fontSize = 17.5.sp),
                color = obs.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = accent.copy(alpha = 0.92f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ExactCumulativeToggle(
    isCumulative: Boolean,
    onToggle: (Boolean) -> Unit
) {
    val obs = LocalObsColors.current
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(obs.inputFill)
            .border(0.9.dp, obs.borderSubtle, RoundedCornerShape(16.dp))
            .padding(2.dp)
    ) {
        ToggleSegment(
            label = stringResource(R.string.mode_exact),
            selected = !isCumulative,
            onClick = { onToggle(false) },
            modifier = Modifier.testTag("toggle_mode_exact")
        )
        ToggleSegment(
            label = stringResource(R.string.mode_cumulative),
            selected = isCumulative,
            onClick = { onToggle(true) },
            modifier = Modifier.testTag("toggle_mode_cumulative")
        )
    }
}

@Composable
private fun ToggleSegment(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val obs = LocalObsColors.current
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) obs.cyanBg else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            ),
            color = if (selected) obs.cyanGlow else obs.textMuted,
            maxLines = 1
        )
    }
}

@Composable
private fun WeeklyDayStrip(
    days: List<WeekDayItem>,
    daysWithRecords: Set<Int>,
    selectedDayIndex: Int?,
    onDayClick: (Int) -> Unit
) {
    val obs = LocalObsColors.current
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        days.forEach { day ->
            val isSelected = selectedDayIndex == day.index
            val isHighlighted = isSelected || (selectedDayIndex == null && day.isToday)
            val hasData = day.index in daysWithRecords

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(
                        when {
                            isSelected -> obs.cyanBg
                            isHighlighted -> obs.cardElevated.copy(alpha = 0.85f)
                            else -> obs.cardBottom.copy(alpha = 0.55f)
                        }
                    )
                    .border(
                        width = if (isHighlighted) 1.15.dp else 0.75.dp,
                        color = when {
                            isSelected -> obs.cyanGlow
                            isHighlighted -> obs.cyanSoft.copy(alpha = 0.65f)
                            else -> obs.borderMuted.copy(alpha = 0.75f)
                        },
                        shape = RoundedCornerShape(13.dp)
                    )
                    .clickable { onDayClick(day.index) }
                    .testTag("week_day_${day.label.lowercase()}")
            ) {
                Text(
                    text = day.label,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = if (isHighlighted) obs.cyanGlow else obs.textMuted,
                    maxLines = 1
                )
                Text(
                    text = day.dayOfMonth.toString(),
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = if (isHighlighted) FontWeight.Bold else FontWeight.Medium,
                        fontFeatureSettings = "tnum"
                    ),
                    color = if (isHighlighted) obs.textPrimary else obs.textSecondary,
                    maxLines = 1
                )
                Box(
                    modifier = Modifier
                        .size(4.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                isHighlighted -> obs.cyanGlow
                                hasData -> obs.success.copy(alpha = 0.75f)
                                else -> Color.Transparent
                            }
                        )
                )
            }
        }
    }
}
