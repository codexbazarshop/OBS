package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SimCard
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.DeviceSmsReader
import com.example.data.model.DeviceSmsMessage
import com.example.data.model.DeviceSmsThread
import com.example.data.model.PaymentProvider
import com.example.data.model.SmsBoxFilter
import com.example.data.parser.SmsPaymentParser
import com.example.ui.theme.LocalObsColors
import com.example.ui.theme.MonoCodeStyle
import com.example.util.FormatUtils
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

private val AVATAR_PALETTE = listOf(
    Color(0xFF0EA5E9),
    Color(0xFF8B5CF6),
    Color(0xFF10B981),
    Color(0xFFF59E0B),
    Color(0xFFEC4899),
    Color(0xFF06B6D4),
    Color(0xFF6366F1),
    Color(0xFFEF4444)
)

private fun senderAvatarColor(address: String, provider: PaymentProvider?): Color {
    return when (provider) {
        PaymentProvider.BKASH -> Color(0xFFE2136E)
        PaymentProvider.NAGAD -> Color(0xFFF26522)
        PaymentProvider.ROCKET -> Color(0xFF8C3494)
        else -> AVATAR_PALETTE[abs(address.lowercase(Locale.ROOT).hashCode()) % AVATAR_PALETTE.size]
    }
}

private fun formatSmsRowTime(timestampMs: Long): String {
    val now = System.currentTimeMillis()
    val todayStart = FormatUtils.startOfDayMillis(now)
    return when {
        timestampMs >= todayStart ->
            SimpleDateFormat("h:mm a", Locale.US).format(Date(timestampMs))
        timestampMs >= todayStart - FormatUtils.DAY_MS -> "Yesterday"
        timestampMs >= todayStart - 6L * FormatUtils.DAY_MS ->
            SimpleDateFormat("EEE", Locale.US).format(Date(timestampMs))
        else ->
            SimpleDateFormat("dd MMM", Locale.US).format(Date(timestampMs))
    }
}

private fun formatChatDayHeader(timestampMs: Long): String {
    val now = System.currentTimeMillis()
    val todayStart = FormatUtils.startOfDayMillis(now)
    return when {
        timestampMs >= todayStart -> "Today"
        timestampMs >= todayStart - FormatUtils.DAY_MS -> "Yesterday"
        else -> SimpleDateFormat("dd MMM yyyy", Locale.US).format(Date(timestampMs))
    }
}

private fun formatBubbleTime(timestampMs: Long): String =
    SimpleDateFormat("h:mm a", Locale.US).format(Date(timestampMs))

/**
 * Native Android Messages-style SIM SMS Inbox list inside History -> SMS tab.
 */
@Composable
fun DeviceSmsInboxList(
    threads: List<DeviceSmsThread>,
    allThreadsCount: Int,
    totalMessageCount: Int,
    hasDualSim: Boolean,
    boxFilter: SmsBoxFilter,
    isLoading: Boolean,
    hasSmsPermission: Boolean,
    onSelectBoxFilter: (SmsBoxFilter) -> Unit,
    onRefresh: () -> Unit,
    onRequestSmsPermission: () -> Unit,
    onOpenThread: (DeviceSmsThread) -> Unit,
    modifier: Modifier = Modifier
) {
    val obs = LocalObsColors.current

    if (!hasSmsPermission) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = modifier.fillMaxSize()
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
                            .size(54.dp)
                            .clip(CircleShape)
                            .background(obs.cyanBg)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Sms,
                            contentDescription = null,
                            tint = obs.cyanGlow,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = stringResource(R.string.sms_inbox_perm_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = obs.textPrimary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.sms_inbox_perm_body),
                        style = MaterialTheme.typography.bodySmall,
                        color = obs.textSecondary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    ObsOutlinedGlowButton(
                        text = stringResource(R.string.perm_grant_cta),
                        onClick = onRequestSmsPermission,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("sms_inbox_grant_perm_btn")
                    )
                }
            }
        }
        return
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Compact SIM / Box sub-filter bar + Refresh button
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            val availableFilters = remember(hasDualSim) {
                if (hasDualSim) SmsBoxFilter.entries
                else listOf(SmsBoxFilter.ALL, SmsBoxFilter.INBOX, SmsBoxFilter.SENT)
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState())
            ) {
                availableFilters.forEach { f ->
                    val selected = boxFilter == f
                    Surface(
                        onClick = { onSelectBoxFilter(f) },
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) obs.cyanBg else obs.inputFill.copy(alpha = 0.72f),
                        border = BorderStroke(
                            width = if (selected) 1.1.dp else 0.7.dp,
                            color = if (selected) obs.cyanGlow else obs.borderMuted
                        ),
                        modifier = Modifier
                            .height(30.dp)
                            .testTag("sms_box_filter_${f.name.lowercase()}")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp)
                        ) {
                            if (f == SmsBoxFilter.SIM_1 || f == SmsBoxFilter.SIM_2) {
                                Icon(
                                    imageVector = Icons.Rounded.SimCard,
                                    contentDescription = null,
                                    tint = if (selected) obs.cyanGlow else obs.textMuted,
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                            }
                            Text(
                                text = f.label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (selected) obs.cyanGlow else obs.textSecondary,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "$allThreadsCount chats",
                style = MaterialTheme.typography.labelSmall,
                color = obs.textMuted
            )
            IconButton(
                onClick = onRefresh,
                enabled = !isLoading,
                modifier = Modifier
                    .size(34.dp)
                    .testTag("sms_inbox_refresh_btn")
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        strokeWidth = 2.dp,
                        color = obs.cyanGlow,
                        modifier = Modifier.size(15.dp)
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = stringResource(R.string.cd_refresh_sms_inbox),
                        tint = obs.cyanSoft,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        if (totalMessageCount > 0) {
            Text(
                text = stringResource(R.string.sms_inbox_subtitle, totalMessageCount),
                style = MaterialTheme.typography.labelSmall,
                color = obs.textMuted,
                modifier = Modifier.padding(bottom = 8.dp)
            )
        } else {
            Spacer(modifier = Modifier.height(8.dp))
        }

        if (isLoading && threads.isEmpty()) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = obs.cyanGlow, strokeWidth = 2.6.dp)
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = stringResource(R.string.sms_inbox_loading),
                        style = MaterialTheme.typography.bodySmall,
                        color = obs.textSecondary
                    )
                }
            }
        } else if (threads.isEmpty()) {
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
                                imageVector = Icons.Rounded.Sms,
                                contentDescription = null,
                                tint = obs.cyanGlow,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = stringResource(R.string.sms_inbox_empty_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = obs.textPrimary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = stringResource(R.string.sms_inbox_empty_body),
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
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                items(
                    items = threads,
                    key = { it.threadKey }
                ) { thread ->
                    SmsConversationRowCard(
                        thread = thread,
                        onClick = { onOpenThread(thread) },
                        modifier = Modifier.testTag("sms_thread_card_${thread.threadKey}")
                    )
                }
            }
        }
    }
}

@Composable
private fun SmsSenderAvatar(
    address: String,
    provider: PaymentProvider?,
    size: Dp = 46.dp
) {
    val bgColor = remember(address, provider) { senderAvatarColor(address, provider) }
    val letters = remember(address, provider) {
        when (provider) {
            PaymentProvider.BKASH -> "bK"
            PaymentProvider.NAGAD -> "NG"
            PaymentProvider.ROCKET -> "RK"
            else -> {
                val clean = address.trim()
                val alphaOnly = clean.filter { it.isLetter() }
                if (alphaOnly.isNotEmpty()) alphaOnly.take(2).uppercase(Locale.ROOT)
                else ""
            }
        }
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        bgColor.copy(alpha = 0.92f),
                        bgColor.copy(alpha = 0.62f)
                    )
                )
            )
            .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape)
    ) {
        if (letters.isNotEmpty()) {
            Text(
                text = letters,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = if (size >= 44.dp) 14.sp else 12.sp
                ),
                color = Color.White,
                maxLines = 1
            )
        } else {
            Icon(
                imageVector = Icons.Rounded.Person,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(size * 0.54f)
            )
        }
    }
}

@Composable
private fun SmsConversationRowCard(
    thread: DeviceSmsThread,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val obs = LocalObsColors.current
    val hasUnread = thread.unreadCount > 0
    val previewText = remember(thread.latestBody, thread.latestIsOutgoing) {
        val compact = thread.latestBody.replace('\n', ' ').replace(Regex("\\s+"), " ").trim()
        if (thread.latestIsOutgoing) "You: $compact" else compact
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = if (hasUnread) obs.cardElevated.copy(alpha = 0.92f) else obs.cardBottom.copy(alpha = 0.84f),
        border = BorderStroke(
            width = if (hasUnread) 1.2.dp else 0.8.dp,
            color = if (hasUnread) obs.cyanGlow.copy(alpha = 0.60f) else obs.borderSubtle.copy(alpha = 0.72f)
        ),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 11.dp)
        ) {
            Box(contentAlignment = Alignment.TopEnd) {
                SmsSenderAvatar(
                    address = thread.address,
                    provider = thread.detectedProvider,
                    size = 46.dp
                )
                if (hasUnread) {
                    Box(
                        modifier = Modifier
                            .size(11.dp)
                            .clip(CircleShape)
                            .background(obs.cyanGlow)
                            .border(1.5.dp, obs.cardBottom, CircleShape)
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = thread.address,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 15.sp,
                            fontWeight = if (hasUnread) FontWeight.Bold else FontWeight.SemiBold
                        ),
                        color = obs.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    thread.primarySimLabel?.let { sim ->
                        Spacer(modifier = Modifier.width(6.dp))
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = obs.cyanBg.copy(alpha = 0.65f)
                        ) {
                            Text(
                                text = sim,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = obs.cyanSoft,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    Text(
                        text = formatSmsRowTime(thread.latestDateMillis),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (hasUnread) FontWeight.Bold else FontWeight.Normal
                        ),
                        color = if (hasUnread) obs.cyanGlow else obs.textMuted
                    )
                }

                Spacer(modifier = Modifier.height(3.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = previewText,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 13.sp,
                            lineHeight = 17.sp,
                            fontWeight = if (hasUnread) FontWeight.Medium else FontWeight.Normal
                        ),
                        color = if (hasUnread) obs.textPrimary.copy(alpha = 0.92f) else obs.textSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    if (hasUnread) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(obs.cyanGlow)
                        ) {
                            Text(
                                text = if (thread.unreadCount > 9) "9+" else thread.unreadCount.toString(),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = obs.onAccentButton
                            )
                        }
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (thread.totalCount > 1) {
                                Text(
                                    text = thread.totalCount.toString(),
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                                    color = obs.textMuted
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = null,
                                tint = obs.textMuted.copy(alpha = 0.7f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Full-screen SMS Conversation Chat Thread Reader styled like a native Android Messages screen.
 * Supports BackHandler, date dividers, incoming/outgoing bubbles, selectable text,
 * 1-tap OTP copy, TrxID copy, and importing a detected payment SMS into OBS history.
 */
@Composable
fun DeviceSmsThreadDetailView(
    thread: DeviceSmsThread,
    onBack: () -> Unit,
    onCopiedMessage: (String) -> Unit,
    onImportPaymentSms: (DeviceSmsMessage) -> Unit,
    modifier: Modifier = Modifier
) {
    val obs = LocalObsColors.current
    val clipboard = LocalClipboardManager.current
    val listState = rememberLazyListState()

    BackHandler(onBack = onBack)

    // Scroll straight to the latest message at the bottom just like the phone's Messages app
    val itemsWithHeaders = remember(thread.messages) {
        val out = ArrayList<ThreadTimelineItem>(thread.messages.size + 4)
        var lastDay = ""
        for (msg in thread.messages) {
            val dayLabel = formatChatDayHeader(msg.dateMillis)
            if (dayLabel != lastDay) {
                lastDay = dayLabel
                out.add(ThreadTimelineItem.DateDivider(dayLabel, "day_${msg.id}_$dayLabel"))
            }
            out.add(ThreadTimelineItem.Bubble(msg))
        }
        out
    }

    LaunchedEffect(thread.threadKey, itemsWithHeaders.size) {
        if (itemsWithHeaders.isNotEmpty()) {
            listState.scrollToItem(itemsWithHeaders.lastIndex)
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Native Messages-style Top Conversation Header
        Surface(
            color = obs.cardTop.copy(alpha = 0.90f),
            border = BorderStroke(0.8.dp, obs.borderSubtle.copy(alpha = 0.75f)),
            shape = RoundedCornerShape(bottomStart = 20.dp, bottomEnd = 20.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 10.dp)
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(44.dp)
                        .testTag("sms_thread_back_btn")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        tint = obs.textPrimary
                    )
                }
                SmsSenderAvatar(
                    address = thread.address,
                    provider = thread.detectedProvider,
                    size = 40.dp
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = thread.address,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = obs.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val simText = if (thread.simLabels.isNotEmpty()) {
                        " • ${thread.simLabels.sorted().joinToString("/")}"
                    } else ""
                    Text(
                        text = "${thread.totalCount} message${if (thread.totalCount == 1) "" else "s"}$simText",
                        style = MaterialTheme.typography.bodySmall,
                        color = obs.textMuted,
                        maxLines = 1
                    )
                }
                IconButton(
                    onClick = {
                        clipboard.setText(AnnotatedString(thread.address))
                        onCopiedMessage("Copied sender: ${thread.address}")
                    },
                    modifier = Modifier
                        .size(42.dp)
                        .testTag("sms_thread_copy_sender_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = stringResource(R.string.cd_copy_value),
                        tint = obs.cyanSoft,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        // Scrollable chat bubbles
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            items(
                items = itemsWithHeaders,
                key = { item ->
                    when (item) {
                        is ThreadTimelineItem.DateDivider -> item.key
                        is ThreadTimelineItem.Bubble -> "msg_${item.message.id}_${item.message.dateMillis}"
                    }
                }
            ) { item ->
                when (item) {
                    is ThreadTimelineItem.DateDivider -> {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = obs.inputFill.copy(alpha = 0.85f),
                                border = BorderStroke(0.6.dp, obs.borderMuted)
                            ) {
                                Text(
                                    text = item.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = obs.textMuted,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    is ThreadTimelineItem.Bubble -> {
                        SmsChatBubble(
                            message = item.message,
                            onCopyText = { text, label ->
                                clipboard.setText(AnnotatedString(text))
                                onCopiedMessage(label)
                            },
                            onImportPayment = { onImportPaymentSms(item.message) }
                        )
                    }
                }
            }
        }

        // Subtle read-only SIM SMS info footer
        HorizontalDivider(color = obs.borderMuted.copy(alpha = 0.5f), thickness = 0.7.dp)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxWidth()
                .background(obs.cardBottom.copy(alpha = 0.72f))
                .padding(horizontal = 16.dp, vertical = 9.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.SimCard,
                contentDescription = null,
                tint = obs.textMuted,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = stringResource(R.string.sms_thread_readonly_note),
                style = MaterialTheme.typography.labelSmall,
                color = obs.textMuted,
                textAlign = TextAlign.Center
            )
        }
    }
}

private sealed interface ThreadTimelineItem {
    data class DateDivider(val label: String, val key: String) : ThreadTimelineItem
    data class Bubble(val message: DeviceSmsMessage) : ThreadTimelineItem
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SmsChatBubble(
    message: DeviceSmsMessage,
    onCopyText: (String, String) -> Unit,
    onImportPayment: () -> Unit
) {
    val obs = LocalObsColors.current
    val isOutgoing = message.isOutgoing

    val parsedPayment = remember(message.id, message.body) {
        if (isOutgoing) null
        else SmsPaymentParser.parse(message.address, message.body, allowFallbackTrx = false)
            .takeIf { it.isPaymentMatch && it.amount > 0.0 }
    }
    val otpCode = remember(message.id, message.body, parsedPayment) {
        if (isOutgoing || parsedPayment != null) null
        else DeviceSmsReader.extractOtpCode(message.body)
    }

    val bubbleShape = if (isOutgoing) {
        RoundedCornerShape(topStart = 18.dp, topEnd = 6.dp, bottomStart = 18.dp, bottomEnd = 18.dp)
    } else {
        RoundedCornerShape(topStart = 6.dp, topEnd = 18.dp, bottomStart = 18.dp, bottomEnd = 18.dp)
    }

    val bubbleColor = if (isOutgoing) {
        obs.cyanBg.copy(alpha = 0.92f)
    } else {
        obs.cardTop.copy(alpha = 0.94f)
    }
    val bubbleBorder = if (isOutgoing) {
        obs.cyanGlow.copy(alpha = 0.55f)
    } else if (parsedPayment != null) {
        obs.success.copy(alpha = 0.48f)
    } else {
        obs.borderSubtle.copy(alpha = 0.80f)
    }

    Column(
        horizontalAlignment = if (isOutgoing) Alignment.End else Alignment.Start,
        modifier = Modifier.fillMaxWidth()
    ) {
        Surface(
            shape = bubbleShape,
            color = bubbleColor,
            border = BorderStroke(0.95.dp, bubbleBorder),
            modifier = Modifier.widthIn(min = 96.dp, max = 318.dp)
        ) {
            Column(modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp)) {
                if (parsedPayment != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(bottom = 6.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = obs.successBg
                        ) {
                            Text(
                                text = "${parsedPayment.provider.displayName} • ${FormatUtils.formatTakaCompact(parsedPayment.amount)}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = obs.success,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                        if (parsedPayment.trxId.isNotBlank()) {
                            Text(
                                text = parsedPayment.trxId,
                                style = MonoCodeStyle.copy(fontSize = 10.5.sp),
                                color = obs.cyanSoft,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                SelectionContainer {
                    Text(
                        text = message.body,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 14.sp,
                            lineHeight = 20.sp
                        ),
                        color = obs.textPrimary
                    )
                }

                // Helpful 1-tap smart action chips inside the bubble
                if (otpCode != null || parsedPayment != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        otpCode?.let { code ->
                            Surface(
                                onClick = { onCopyText(code, "Copied code: $code") },
                                shape = RoundedCornerShape(10.dp),
                                color = obs.cyanBg,
                                border = BorderStroke(0.8.dp, obs.cyanGlow.copy(alpha = 0.55f))
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.LockOpen,
                                        contentDescription = null,
                                        tint = obs.cyanGlow,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "Copy \"$code\"",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = obs.cyanGlow
                                    )
                                }
                            }
                        }

                        parsedPayment?.let { p ->
                            if (p.trxId.isNotBlank()) {
                                Surface(
                                    onClick = { onCopyText(p.trxId, "Copied TrxID: ${p.trxId}") },
                                    shape = RoundedCornerShape(10.dp),
                                    color = obs.inputFill,
                                    border = BorderStroke(0.8.dp, obs.borderSubtle)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.ContentCopy,
                                            contentDescription = null,
                                            tint = obs.cyanSoft,
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "Copy TrxID",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = obs.textPrimary
                                        )
                                    }
                                }
                            }
                            Surface(
                                onClick = onImportPayment,
                                shape = RoundedCornerShape(10.dp),
                                color = obs.successBg.copy(alpha = 0.85f),
                                border = BorderStroke(0.8.dp, obs.success.copy(alpha = 0.55f))
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AddCircleOutline,
                                        contentDescription = null,
                                        tint = obs.success,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "Import",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = obs.success
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.align(Alignment.End)
                ) {
                    message.simLabel?.let { sim ->
                        Text(
                            text = sim,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = obs.cyanSoft.copy(alpha = 0.85f)
                        )
                        Text(
                            text = "•",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = obs.textMuted
                        )
                    }
                    Text(
                        text = formatBubbleTime(message.dateMillis),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = obs.textMuted
                    )
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = stringResource(R.string.cd_copy_value),
                        tint = obs.textMuted.copy(alpha = 0.85f),
                        modifier = Modifier
                            .size(14.dp)
                            .clickable { onCopyText(message.body, "SMS text copied") }
                    )
                }
            }
        }
    }
}
